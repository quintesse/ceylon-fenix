package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Capabilities for the complete checked JVM bodies of the two platform leaves. */
public final class VerifiedJvmLeaves {
    public enum Leaf {
        IDENTITY_HASH("identityHash", 1265, "205c97ad1aad4da6177c4206dc8cca1f876e8b0ed6afd8cd4f91d1e8c9f6c51e",
                new Key("java.lang.System", "identityHashCode", "(Ljava/lang/Object;)I"), "(Ljava/lang/Object;)J"),
        INFINITY("infinity", 1299, "50fad09e21e61fe8ceb923865c7b09a91ebb62d857bea5dadd159bb02d7800fa",
                new Key("java.lang.Double", "POSITIVE_INFINITY", "D"), "()D");

        final int bytes;
        final String sha256;
        final Key platform;
        private final String name;
        private final String descriptor;

        Leaf(String name, int bytes, String sha256, Key platform, String descriptor) {
            this.name = name;
            this.bytes = bytes;
            this.sha256 = sha256;
            this.platform = platform;
            this.descriptor = descriptor;
        }

        public String source() { return LanguageBootstrap.ROOT + "ceylon/language/" + name + ".ceylon"; }
        public String upstream() { return "language/src/" + source().substring(LanguageBootstrap.ROOT.length()); }
        public String digest() { return sha256; }
        public String owner() { return "ceylon.language." + name + "_"; }
        public String member() { return this == IDENTITY_HASH ? name : "get_"; }
        public String descriptor() { return descriptor; }
        public Declaration declaration(Unit unit) { return unit.getLanguageModuleDeclaration(name); }
    }

    public record Body(Leaf leaf, Key platform, Tree.Declaration header, Tree.Declaration implementation,
                       Tree.Return result, Tree.BaseMemberExpression argument, Tree.QualifiedMemberExpression member) {}
    public record Publication(CheckedUnit unit, Leaf leaf, Tree.Declaration implementation,
                              Map<Declaration, PlatformJavaMembers.Member> symbols) {}

    public static boolean ownsHeader(Declaration declaration) {
        if (!declaration.isNative()) return false;
        var header = declaration.isNativeImplementation() ? ModelUtil.getNativeHeader(declaration) : declaration;
        return Arrays.stream(Leaf.values()).anyMatch(leaf -> leaf.declaration(declaration.getUnit()) == header);
    }

    private record Binding(org.eclipse.ceylon.model.typechecker.model.Class owner, Declaration member,
                           PlatformJavaMembers.Member target) {
        Key key() { return target.key(); }
    }

    private final Map<Leaf, Binding> bindings = new EnumMap<>(Leaf.class);

    private VerifiedJvmLeaves() {}

    static Optional<Leaf> selection(String source) {
        return Arrays.stream(Leaf.values()).filter(leaf -> leaf.source().equals(source)).findFirst();
    }

    static VerifiedJvmLeaves attach(Module language, Map<Key, PlatformJavaMembers.Member> members) {
        return attach(new TrustedPlatformModel(language, members), members);
    }

    static VerifiedJvmLeaves attach(TrustedPlatformModel model, Map<Key, PlatformJavaMembers.Member> members) {
        var leaves = new VerifiedJvmLeaves();
        for (var leaf : Leaf.values()) {
            var fact = members.get(leaf.platform);
            var member = model.declaration(leaf.platform);
            if (member != null)
                leaves.bindings.put(leaf, new Binding((org.eclipse.ceylon.model.typechecker.model.Class) member.getContainer(),
                        member, fact));
        }
        return leaves;
    }

    List<Body> verify(List<CheckedUnit> units, SemanticDiagnostics diagnostics) {
        return Arrays.stream(Leaf.values()).map(leaf -> {
            var unit = units.stream().filter(u -> u.sourceName().equals(leaf.source())).findFirst().orElseThrow();
            return verify(leaf, unit, diagnostics);
        }).filter(Objects::nonNull).toList();
    }

    List<Publication> select(List<CheckedUnit> units) {
        var symbols = new IdentityHashMap<Declaration, PlatformJavaMembers.Member>();
        bindings.values().forEach(binding -> symbols.put(binding.member(), binding.target()));
        var detached = Collections.unmodifiableMap(symbols);
        return Arrays.stream(Leaf.values()).map(leaf -> {
            var unit = units.stream().filter(candidate -> candidate.sourceName().equals(leaf.source()))
                    .findFirst().orElseThrow();
            var root = unit.compilationUnit();
            var header = leaf.declaration(root.getUnit());
            if (header == null || !header.isNativeHeader() || !header.isShared())
                throw new IllegalStateException("Missing checked native header of " + leaf.upstream());
            var implementation = ModelUtil.getNativeDeclaration(header, Backend.Java);
            var site = syntax(root, implementation);
            if (site == null || !implementation.getNativeBackends().equals(Backend.Java.asSet())
                    || ModelUtil.getNativeHeader(implementation) != header)
                throw new IllegalStateException("Missing checked JVM realization of " + leaf.upstream());
            return new Publication(unit, leaf, site, detached);
        }).toList();
    }

    Body verify(Leaf leaf, CheckedUnit checked, SemanticDiagnostics diagnostics) {
        var root = checked.compilationUnit();
        var unit = root.getUnit();
        var header = leaf.declaration(unit);
        var headerSite = syntax(root, header);
        if (headerSite == null || !header.isNativeHeader() || !header.isShared()
                || !header.isToplevel() || !headerType(leaf, unit, header, headerSite))
            return mismatch(checked, diagnostics, root, "Expected pinned native header for " + leaf.name);
        var declaration = ModelUtil.getNativeDeclaration(header, Backend.Java);
        var site = syntax(root, declaration);
        Tree.Block body = switch (site) {
            case Tree.MethodDefinition method -> leaf == Leaf.IDENTITY_HASH ? method.getBlock() : null;
            case Tree.AttributeGetterDefinition getter -> leaf == Leaf.INFINITY ? getter.getBlock() : null;
            case null, default -> null;
        };
        if (body == null || !declaration.getNativeBackends().equals(Backend.Java.asSet())
                || ModelUtil.getNativeHeader(declaration) != header)
            return mismatch(checked, diagnostics, headerSite, "Expected matching JVM implementation for " + leaf.name);
        var binding = bindings.get(leaf);
        var imports = body.getImportList();
        if (binding == null || imports == null || imports.getImports().size() != 1
                || !importedOwner(imports.getImports().getFirst(), binding))
            return mismatch(checked, diagnostics, body, "Expected scoped java.base import for " + leaf.platform);
        if (!body.getDefinitelyReturns() || body.getStatements().size() != 1
                || !(body.getStatements().getFirst() instanceof Tree.Return result) || result.getExpression() == null)
            return mismatch(checked, diagnostics, body, "Expected one return in the JVM implementation of " + leaf.name);
        var term = result.getExpression().getTerm();
        Tree.BaseMemberExpression argument = null;
        if (leaf == Leaf.IDENTITY_HASH) {
            var parameter = ((Function) declaration).getFirstParameterList().getParameters().getFirst();
            if (!(term instanceof Tree.InvocationExpression call)
                    || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                    || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                    || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg)
                    || !(arg.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                    || read.getDeclaration() != parameter.getModel())
                return mismatch(checked, diagnostics, term, "Expected the original Identifiable parameter at the platform call");
            argument = read;
            term = call.getPrimary();
        }
        if (!(term instanceof Tree.QualifiedMemberExpression member) || member.getDeclaration() != binding.member()
                || !member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || qualifier.getDeclaration() != binding.owner())
            return mismatch(checked, diagnostics, term, "Expected checked JVM member " + leaf.platform);
        return new Body(leaf, binding.key(), headerSite, site, result, argument, member);
    }

    private static boolean headerType(Leaf leaf, Unit unit, Declaration header, Tree.Declaration syntax) {
        if (leaf == Leaf.INFINITY)
            return syntax instanceof Tree.AttributeDeclaration attribute && attribute.getSpecifierOrInitializerExpression() == null
                    && header instanceof Value value && !value.isVariable() && value.getType().isExactly(unit.getFloatType());
        if (!(syntax instanceof Tree.MethodDeclaration method) || method.getSpecifierExpression() != null
                || !(header instanceof Function function) || !function.getType().isExactly(unit.getIntegerType())
                || !function.getTypeParameters().isEmpty() || function.getParameterLists().size() != 1
                || function.getFirstParameterList().getParameters().size() != 1) return false;
        var parameter = function.getFirstParameterList().getParameters().getFirst();
        return parameter.getType().isExactly(unit.getIdentifiableType()) && !parameter.isDefaulted() && !parameter.isSequenced();
    }

    private static boolean importedOwner(Tree.Import syntax, Binding binding) {
        var list = syntax.getImportMemberOrTypeList();
        return syntax.getImportPath().getModel() == binding.owner().getContainer()
                && list.getImportWildcard() == null && list.getImportMemberOrTypes().size() == 1
                && list.getImportMemberOrTypes().getFirst().getDeclarationModel() == binding.owner()
                && list.getImportMemberOrTypes().getFirst().getAlias() == null
                && list.getImportMemberOrTypes().getFirst().getImportMemberOrTypeList() == null;
    }

    private static Tree.Declaration syntax(Tree.CompilationUnit root, Declaration model) {
        return model == null ? null : root.getDeclarations().stream()
                .filter(d -> d.getDeclarationModel() == model).findFirst().orElse(null);
    }

    private static Body mismatch(CheckedUnit unit, SemanticDiagnostics diagnostics, Node site, String message) {
        site.addError(message);
        diagnostics.collect(List.of(unit));
        return null;
    }
}
