package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.PlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedResourceProtocols;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** JVM projection of the selected Contextual and resource protocol declarations. */
final class ContextualRuntimeProduct {
    static final String SOURCE = "language/src/ceylon/language/Contextual.ceylon";
    static final String SOURCE_MAP = "contextual-source-map.tsv";
    static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    static final String OBJECT = "Ljava/lang/Object;";
    static final Set<String> ENTRIES = Set.of(
            "ceylon/language/Contextual.class", "ceylon/language/Contextual$Using.class",
            "ceylon/language/Usable.class", "ceylon/language/Obtainable.class",
            "META-INF/ceylon-fenix/" + SOURCE_MAP);
    static final String OMISSIONS = """
            Destroyable case of Usable	Verified source declaration, outside the selected execution slice
            Contextual descriptor applications	Only Integer, Integer|Null and Integer() are projected
            Contextual application lowering	The JVM build exposes Java linkage for the selected resource protocol
            """;

    record Emission(Map<Branch, Binding> branches, Set<PlatformUse> platformUses, Map<String, String> sources,
                    String sourceMap) {}
    record Binding(String owner, String member, String descriptor) {}

    private final Map<Branch, Binding> branches = new IdentityHashMap<>();
    private final StringBuilder map = new StringBuilder("java_source\tgenerated_line\tupstream_path\tsource_line\tcolumn\tkind\n");

    private ContextualRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Map<String, String> generated) {
        var product = new ContextualRuntimeProduct();
        var protocols = VerifiedResourceProtocols.from(selection);
        var usable = protocols.protocols().getFirst();
        var obtainable = protocols.protocols().stream()
                .filter(protocol -> protocol.syntax().getDeclarationModel() == protocols.obtain().getContainer())
                .findFirst().orElseThrow();
        var usableOwner = owner(usable.syntax());
        var obtainableOwner = owner(obtainable.syntax());
        var usableUnit = unit(selection, usable.unit().sourceName());
        var obtainableUnit = unit(selection, obtainable.unit().sourceName());
        var code = product.code(usableOwner, usableUnit);
        product.bindType(usableUnit, usable.syntax(), usableOwner);
        code.line("public interface " + name(usable.syntax()) + " {}", usable.syntax());
        generated.put(code.path, code.source.toString());
        code = product.code(obtainableOwner, obtainableUnit);
        product.bindType(obtainableUnit, obtainable.syntax(), obtainableOwner);
        code.line("public interface " + name(obtainable.syntax()) + " extends " + usableOwner + " {", obtainable.syntax());
        for (var statement : obtainable.syntax().getInterfaceBody().getStatements()) {
            var method = (Tree.MethodDeclaration) statement;
            var slot = method.getDeclarationModel();
            var descriptor = slot == protocols.obtain() ? "()V" : "(Ljava/lang/Throwable;)V";
            require(slot == protocols.obtain() || slot == protocols.release(), method, "unexpected resource slot");
            product.bind(obtainableUnit, method, new Binding(obtainableOwner, name(method), descriptor));
            code.line("    void " + name(method) + "(" + throwableParameter(method, descriptor) + ");", method);
        }
        code.line("}");
        generated.put(code.path, code.source.toString());

        var checked = unit(selection, SOURCE);
        var contextual = checked.selectedDeclarations().stream().filter(site -> site.branch().topLevel()).findFirst().orElseThrow();
        var syntax = (Tree.ClassDefinition) contextual.declaration();
        code = product.code(owner(syntax), checked);
        var body = new ContextualBodyEmitter(product, code, checked, syntax);
        body.emit(protocols, obtainableOwner);
        require(product.branches.size() == checked.selectedDeclarations().size()
                + usableUnit.selectedDeclarations().size() + obtainableUnit.selectedDeclarations().size(),
                syntax, "incomplete declaration emission");
        generated.put(code.path, code.source.toString());
        var sources = new java.util.TreeMap<String, String>();
        sources.put(SOURCE, selection.sourceDigests().get(SOURCE));
        for (var protocol : protocols.protocols()) {
            var path = protocol.unit().sourceName();
            sources.put(path, selection.sourceDigests().get(path));
        }
        return new Emission(product.branches, body.emittedUses(), sources, product.map.toString());
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass("ceylon.language.Contextual");
        var using = loader.loadClass("ceylon.language.Contextual$Using");
        var usable = loader.loadClass("ceylon.language.Usable");
        var obtainable = loader.loadClass("ceylon.language.Obtainable");
        owner.getConstructor(loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR));
        using.getConstructor(owner, Object.class);
        var get = owner.getMethod("get");
        var obtain = obtainable.getDeclaredMethod("obtain");
        var release = obtainable.getDeclaredMethod("release", Throwable.class);
        if (!usable.isInterface() || !List.of(obtainable.getInterfaces()).equals(List.of(usable))
                || !List.of(using.getInterfaces()).equals(List.of(obtainable))
                || using.getEnclosingClass() != owner || Modifier.isStatic(using.getModifiers())
                || owner.getTypeParameters().length != 1 || !owner.getTypeParameters()[0].equals(get.getGenericReturnType())
                || obtain.getReturnType() != void.class || release.getReturnType() != void.class)
            throw new IllegalStateException("Unexpected generated Contextual resource linkage");
    }

    private static UnitResult unit(VerifiedLanguageSourceSet.Result selection, String path) {
        return selection.units().stream().filter(unit -> unit.unit().sourceName().equals(path)).findFirst().orElseThrow();
    }

    void bindType(UnitResult unit, Tree.Declaration node, String owner) {
        bind(unit, node, new Binding(owner, "<type>", "L" + owner.replace('.', '/') + ";"));
    }

    void bind(UnitResult unit, Tree.Declaration node, Binding binding) {
        var selected = unit.selectedDeclarations().stream().filter(site -> site.declaration() == node)
                .findFirst().orElseThrow(() -> failure(node, "declaration is outside the verified selection"));
        require(!node.getDeclarationModel().isNative() || selected.header() != null,
                node, "missing native header link");
        require(branches.put(selected.branch(), binding) == null, node, "duplicate declaration emission");
    }

    static String name(Tree.Declaration node) { return node.getIdentifier().getText(); }
    static String owner(Tree.Declaration node) { return "ceylon.language." + name(node); }

    static String throwableParameter(Tree.AnyMethod method, String descriptor) {
        return descriptor.equals("()V") ? "" : "java.lang.Throwable "
                + method.getParameterLists().getFirst().getParameters().getFirst().getParameterModel().getName();
    }

    static IllegalStateException failure(Node node, String detail) {
        return new IllegalStateException("Unsupported checked Contextual projection at line "
                + node.getToken().getLine() + ": " + detail);
    }

    static void require(boolean condition, Node node, String detail) {
        if (!condition) throw failure(node, detail);
    }

    private Code code(String owner, UnitResult unit) {
        var code = new Code(owner.replace('.', '/') + ".java", unit.unit().sourceName(), map);
        code.line("package ceylon.language;");
        return code;
    }

    static final class Code {
        final String path;
        final StringBuilder source = new StringBuilder();
        private final String upstream;
        private final StringBuilder map;
        private int nextLine = 1;

        private Code(String path, String upstream, StringBuilder map) {
            this.path = path;
            this.upstream = upstream;
            this.map = map;
        }

        void line(String text) { line(text, null); }
        void line(String text, Node node) {
            if (node != null) point(node, node.getNodeType());
            source.append(text).append('\n');
            nextLine += (int) text.chars().filter(character -> character == '\n').count() + 1;
        }

        void point(Node node, String kind) {
            var token = node instanceof Tree.Declaration declaration ? declaration.getIdentifier().getToken() : node.getToken();
            map.append(path).append('\t').append(nextLine).append('\t').append(upstream)
                    .append('\t').append(token.getLine()).append('\t').append(token.getCharPositionInLine() + 1)
                    .append('\t').append(kind).append('\n');
        }
    }
}
