package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.IOException;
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

    public record Body(Leaf leaf, Key platform, String parameter, Tree.Declaration implementation,
                       Tree.Return result, Tree.QualifiedMemberExpression member) {}

    private record Binding(org.eclipse.ceylon.model.typechecker.model.Class owner, Declaration member, Key key) {}

    private final Map<Leaf, Binding> bindings = new EnumMap<>(Leaf.class);

    private VerifiedJvmLeaves() {}

    static Optional<Leaf> selection(String source) {
        return Arrays.stream(Leaf.values()).filter(leaf -> leaf.source().equals(source)).findFirst();
    }

    static VerifiedJvmLeaves attach(Module language) throws IOException {
        return attach(language, PlatformJavaMembers.resolve(Arrays.stream(Leaf.values()).map(l -> l.platform).toList()));
    }

    static VerifiedJvmLeaves attach(Module language, Map<Key, PlatformJavaMembers.Member> members) {
        var leaves = new VerifiedJvmLeaves();
        var javaBase = new Module();
        javaBase.setName(List.of("java", "base"));
        javaBase.setVersion("25");
        javaBase.setAvailable(true);
        javaBase.setLanguageModule(language);
        language.addImport(new ModuleImport(null, javaBase, false, false, Backend.Java.asSet()));
        var pkg = LanguageBootstrap.newPackage(javaBase, "java.lang");
        for (var leaf : Leaf.values()) {
            var fact = members.get(leaf.platform);
            if (fact == null) continue;
            var key = fact.key();
            var ownerName = key.owner().substring("java.lang.".length());
            var unit = new ExternalUnit();
            unit.setPackage(pkg);
            unit.setFilename(ownerName + ".class");
            unit.setFullPath("jrt:/java.base/java/lang/" + unit.getFilename());
            unit.setRelativePath("java/lang/" + unit.getFilename());
            unit.setSupportedBackends(Backend.Java.asSet());
            var owner = new org.eclipse.ceylon.model.typechecker.model.Class() {
                @Override public boolean isJava() { return true; }
            };
            bind(owner, ownerName, pkg, unit);
            owner.setExtendedType(unit.getBasicType());
            unit.addDeclaration(owner);
            var member = leaf == Leaf.IDENTITY_HASH ? method(unit, owner, fact.ceylonName())
                    : field(unit, owner, fact.ceylonName());
            member.setStatic(true);
            owner.addMember(member);
            unit.addDeclaration(member);
            pkg.addUnit(unit);
            leaves.bindings.put(leaf, new Binding(owner, member, key));
        }
        return leaves;
    }

    private static void bind(Declaration declaration, String name, Scope scope, Unit unit) {
        declaration.setName(name);
        declaration.setScope(scope);
        declaration.setContainer(scope);
        declaration.setUnit(unit);
        declaration.setShared(true);
        ModelUtil.setVisibleScope(declaration);
    }

    private static Declaration method(Unit unit, Scope owner, String name) {
        var method = new Function() { @Override public boolean isJava() { return true; } };
        bind(method, name, owner, unit);
        method.setType(unit.getIntegerType());
        method.setUnboxed(true);
        method.setRefinedDeclaration(method);
        var value = new Value() { @Override public boolean isJava() { return true; } };
        // The imported Object carrier accepts every non-null Ceylon Object, including Identifiable.
        bind(value, "arg0", method, unit);
        value.setShared(false);
        value.setType(unit.getObjectType());
        var parameter = new Parameter();
        parameter.setName(value.getName());
        parameter.setModel(value);
        parameter.setDeclaration(method);
        value.setInitializerParameter(parameter);
        method.addMember(value);
        var list = new ParameterList();
        list.setFirst(true);
        list.setNamedParametersSupported(false);
        list.getParameters().add(parameter);
        method.addParameterList(list);
        return method;
    }

    private static Declaration field(Unit unit, Scope owner, String name) {
        var field = new Value() { @Override public boolean isJava() { return true; } };
        bind(field, name, owner, unit);
        field.setType(unit.getFloatType());
        field.setUnboxed(true);
        field.setRefinedDeclaration(field);
        return field;
    }

    List<Body> verify(List<CheckedUnit> units, SemanticDiagnostics diagnostics) {
        return Arrays.stream(Leaf.values()).map(leaf -> {
            var unit = units.stream().filter(u -> u.sourceName().equals(leaf.source())).findFirst().orElseThrow();
            return verify(leaf, unit, diagnostics);
        }).filter(Objects::nonNull).toList();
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
        String parameterName = null;
        if (leaf == Leaf.IDENTITY_HASH) {
            var parameter = ((Function) declaration).getFirstParameterList().getParameters().getFirst();
            if (!(term instanceof Tree.InvocationExpression call)
                    || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                    || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                    || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg)
                    || !(arg.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                    || read.getDeclaration() != parameter.getModel())
                return mismatch(checked, diagnostics, term, "Expected the original Identifiable parameter at the platform call");
            parameterName = parameter.getName();
            term = call.getPrimary();
        }
        if (!(term instanceof Tree.QualifiedMemberExpression member) || member.getDeclaration() != binding.member()
                || !member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || qualifier.getDeclaration() != binding.owner())
            return mismatch(checked, diagnostics, term, "Expected checked JVM member " + leaf.platform);
        return new Body(leaf, binding.key(), parameterName, site, result, member);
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
