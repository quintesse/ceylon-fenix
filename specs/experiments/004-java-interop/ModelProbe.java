// New investigation code. Mapping references and limits are recorded in README.md.
package org.eclipse.ceylon.fenix.experiments;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.TypeKind;
import javax.tools.*;
import com.sun.source.util.JavacTask;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.loader.model.LazyElement;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;

public final class ModelProbe {
    static void require(boolean ok, Object message) { if (!ok) throw new AssertionError(message); }
    // Eager real binary model, not a LazyClass/AbstractModelLoader stub.
    static final class JavaClass extends org.eclipse.ceylon.model.typechecker.model.Class implements LazyElement {
        @Override public boolean isJava() { return true; }
        @Override public boolean isCeylon() { return false; }
        @Override public boolean isLoaded() { return true; }
        @Override public boolean isLocal() { return false; }
        @Override public void setLocal(boolean local) { if (local) throw new IllegalArgumentException(); }
        @Override public boolean isErasedTypeArguments() { return true; }
    }
    static final class JavaFunction extends Function {
        @Override public boolean isJava() { return true; }
    }
    static final class JavaParameter extends Value {
        @Override public boolean isJava() { return true; }
    }
    record Target(String owner, String name, String descriptor) {}
    record MethodFacts(String name, TypeKind result, List<TypeKind> parameters, String descriptor) {}
    record ClassFacts(String binaryName, List<MethodFacts> methods) {}
    static JavaFileObject source(String name, String code) {
        return new SimpleJavaFileObject(URI.create("string:///" + name + ".java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return code; }
        };
    }
    static String descriptor(TypeKind kind) {
        return switch (kind) { case LONG -> "J"; case BOOLEAN -> "Z";
            default -> throw new IllegalArgumentException("Unsupported signature: " + kind); };
    }
    // Caller has supplied ordinary nonmodular fixture roots, validated by BoundaryProbe separately.
    static List<ClassFacts> read(Path root, List<String> names) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of(root));
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            var task = (JavacTask) compiler.getTask(null, fm, diagnostics,
                    List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    List.of(source("Anchor", "class Anchor {}")));
            task.parse(); task.analyze();
            var elements = task.getElements();
            var object = elements.getTypeElement("java.lang.Object");
            require(elements.getModuleOf(object).getQualifiedName().contentEquals("java.base"), "Object module");
            var result = new ArrayList<ClassFacts>();
            for (var name : names) {
                var cls = elements.getTypeElement(name);
                require(cls != null, "Missing explicit binary " + name);
                require(cls.getKind() == ElementKind.CLASS && cls.getNestingKind() == NestingKind.TOP_LEVEL
                        && cls.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.FINAL))
                        && cls.getTypeParameters().isEmpty() && cls.getInterfaces().isEmpty()
                        && task.getTypes().isSameType(cls.getSuperclass(), object.asType()), "Unsupported owner: " + cls);
                var methods = new ArrayList<MethodFacts>();
                var seen = new HashSet<String>();
                for (var member : cls.getEnclosedElements()) {
                    if (member.getKind() == ElementKind.CONSTRUCTOR) continue;
                    if (!member.getModifiers().contains(Modifier.PUBLIC)
                            && !member.getModifiers().contains(Modifier.PROTECTED)) continue;
                    require(member instanceof ExecutableElement && member.getKind() == ElementKind.METHOD,
                            "Unsupported public member " + member);
                    var method = (ExecutableElement) member;
                    require(method.getModifiers().containsAll(Set.of(Modifier.PUBLIC, Modifier.STATIC))
                            && method.getTypeParameters().isEmpty() && !method.isVarArgs()
                            && method.getThrownTypes().isEmpty(), "Unsupported method " + method);
                    require(seen.add(method.getSimpleName().toString()), "Overload: " + method);
                    var params = method.getParameters().stream().map(p -> p.asType().getKind()).toList();
                    String desc = "(" + String.join("", params.stream().map(ModelProbe::descriptor).toList())
                            + ")" + descriptor(method.getReturnType().getKind());
                    methods.add(new MethodFacts(method.getSimpleName().toString(), method.getReturnType().getKind(), params, desc));
                }
                result.add(new ClassFacts(elements.getBinaryName(cls).toString(), List.copyOf(methods)));
            }
            require(diagnostics.getDiagnostics().stream().noneMatch(d -> d.getKind() == Diagnostic.Kind.ERROR), diagnostics.getDiagnostics());
            return List.copyOf(result); // No javac elements/file-manager resources escape.
        }
    }
    static Type primitive(Unit unit, TypeKind kind) {
        // Legacy getUnderlyingType returns null for canonical long/boolean (not for int/short).
        return switch (kind) { case LONG -> unit.getIntegerType(); case BOOLEAN -> unit.getBooleanType();
            default -> throw new IllegalArgumentException("Unsupported " + kind); };
    }
    static void initialize(Declaration d, String name, Scope container, Unit unit) {
        d.setName(name); d.setContainer(container); d.setScope(container); d.setUnit(unit);
    }
    static void attach(List<CheckedUnit> units, List<ClassFacts> facts, IdentityHashMap<Declaration, Target> targets) {
        Module source = units.getFirst().compilationUnit().getUnit().getPackage().getModule();
        var dependency = new Module();
        dependency.setName(List.of("fenix", "java", "classpath")); dependency.setVersion("unversioned");
        dependency.setAvailable(true); dependency.setLanguageModule(source.getLanguageModule());
        source.addImport(new ModuleImport(null, dependency, false, false));
        var packages = new HashMap<String, Package>();
        for (var fact : facts) {
            int split = fact.binaryName().lastIndexOf('.');
            String packageName = fact.binaryName().substring(0, split);
            var pkg = packages.computeIfAbsent(packageName, key -> {
                var p = new Package(); p.setName(List.of(key.split("\\."))); p.setModule(dependency);
                p.setShared(true); dependency.getPackages().add(p); return p;
            });
            var unit = new ExternalUnit(); unit.setPackage(pkg); unit.setFilename(fact.binaryName() + ".class");
            unit.setFullPath(unit.getFilename()); unit.setRelativePath(unit.getFilename()); pkg.addUnit(unit);
            var cls = new JavaClass(); initialize(cls, fact.binaryName().substring(split + 1), pkg, unit);
            cls.setShared(true); cls.setFinal(true);
            cls.setExtendedType(unit.getBasicType()); // Established Java Object unerasure, verified against reader facts.
            ModelUtil.setVisibleScope(cls); unit.addDeclaration(cls); pkg.addMember(cls);
            require(!ModelUtil.isCeylonDeclaration(cls), "Java class misclassified as Ceylon");
            require(cls.getExtendedType().getDeclaration() == unit.getBasicDeclaration()
                    && cls.getType().isSubtypeOf(unit.getObjectType()), "Incorrect Java superclass mapping");
            for (var mf : fact.methods()) {
                var method = new JavaFunction(); initialize(method, mf.name(), cls, unit);
                method.setShared(true); method.setStatic(true); method.setUnboxed(true);
                method.setType(primitive(unit, mf.result())); method.setRefinedDeclaration(method);
                var params = new ParameterList(); params.setFirst(true); params.setNamedParametersSupported(false);
                method.addParameterList(params);
                int n = 0;
                for (var kind : mf.parameters()) {
                    String name = "arg" + n++;
                    var value = new JavaParameter(); initialize(value, name, method, unit);
                    value.setType(primitive(unit, kind)); value.setUnboxed(true);
                    var parameter = new Parameter(); parameter.setName(name); parameter.setDeclaration(method);
                    parameter.setModel(value); value.setInitializerParameter(parameter);
                    method.addMember(value); params.getParameters().add(parameter); ModelUtil.setVisibleScope(value);
                }
                cls.addMember(method); unit.addDeclaration(method); ModelUtil.setVisibleScope(method);
                targets.put(method, new Target(fact.binaryName(), mf.name(), mf.descriptor()));
                require(method.getType().getUnderlyingType() == null, "Unexpected primitive underlying type");
            }
        }
    }
    static TypecheckResult check(String text, List<ClassFacts> facts, IdentityHashMap<Declaration, Target> targets) {
        return SemanticBridge.check(List.of(new SourceUnit("probe.ceylon", "", text)), units -> attach(units, facts, targets));
    }
    static void inspectGate(List<ClassFacts> facts) {
        var bindings = new IdentityHashMap<Declaration, Target>();
        String code = "import demo { N=Numbers } void consume(N? n) {} "
                + "shared void run() { value n=N(); value f=N.twice; print(N.twice(21)); }";
        SemanticBridge.inspectAfterImports(List.of(new SourceUnit("gate.ceylon", "", code)),
                units -> attach(units, facts, bindings), units -> {
            var owners = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            bindings.keySet().forEach(method -> owners.add((Declaration) method.getContainer()));
            int[] counts = {0, 0};
            var ancestors = new ArrayList<Node>();
            units.getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visitAny(Node node) {
                    Tree.Identifier id = node instanceof Tree.BaseType t ? t.getIdentifier()
                            : node instanceof Tree.BaseTypeExpression e ? e.getIdentifier() : null;
                    if (id != null) {
                        var declaration = node.getScope().getMemberOrParameter(node.getUnit(), id.getText(), null, false);
                        if (owners.contains(declaration)) {
                            counts[0]++;
                            Node parent = ancestors.isEmpty() ? null : ancestors.getLast();
                            Node grand = ancestors.size() < 2 ? null : ancestors.get(ancestors.size() - 2);
                            boolean direct = node instanceof Tree.BaseTypeExpression
                                    && parent instanceof Tree.QualifiedMemberExpression member && member.getPrimary() == node
                                    && grand instanceof Tree.InvocationExpression call && call.getPrimary() == member;
                            if (direct) counts[1]++;
                        }
                    }
                    ancestors.add(node); super.visitAny(node); ancestors.removeLast();
                }
            }.setExceptionHandler((failure, node) -> { throw new IllegalStateException("Gate inspection", failure); }));
            require(counts[0] == 4 && counts[1] == 1, "Early identity/parent gate counts: " + Arrays.toString(counts));
            System.out.println("before type/expression visitors: alias resolves by scope to real owner; 1 direct-call qualifier / 4 owner uses");
        });
    }
    // Deliberately tiny experimental lowering: only run's print statements, literal and nested external calls.
    // It consumes REAL checked AST bindings; it is not hand-written equivalent Java or a production emitter.
    static String expression(Tree.Term term, IdentityHashMap<Declaration, Target> targets) {
        if (term instanceof Tree.NaturalLiteral n) return n.getText() + "L";
        if (term instanceof Tree.BaseMemberExpression b) {
            var unit = b.getUnit();
            if (b.getDeclaration() == unit.getTrueValueDeclaration()) return "true";
            if (b.getDeclaration() == unit.getFalseValueDeclaration()) return "false";
        }
        if (term instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            Target target = targets.get(member.getDeclaration());
            require(target != null && member.getStaticMethodReference(), "Not a resolved admitted static target");
            require(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier
                    && qualifier.getDeclaration() == member.getDeclaration().getContainer(), "Wrong owner identity");
            var args = invocation.getPositionalArgumentList().getPositionalArguments().stream()
                    .map(a -> expression(((Tree.ListedArgument)a).getExpression().getTerm(), targets)).toList();
            System.out.println("resolved " + target.owner() + "." + target.name() + target.descriptor());
            return target.owner() + "." + target.name() + "(" + String.join(", ", args) + ")";
        }
        throw new AssertionError("Outside experiment lowering: " + term.getNodeType());
    }
    static void emit(TypecheckResult checked, IdentityHashMap<Declaration, Target> targets, Path root, Path out) throws Exception {
        StringBuilder code = new StringBuilder("public class ProbeApplication { public static void main(String[] args) {\n");
        var run = (Tree.MethodDefinition) checked.units().getFirst().compilationUnit().getDeclarations().getFirst();
        for (var statement : run.getBlock().getStatements()) {
            var call = (Tree.InvocationExpression) ((Tree.ExpressionStatement)statement).getExpression().getTerm();
            require(call.getPrimary() instanceof Tree.BaseMemberExpression b
                    && b.getDeclaration() == b.getUnit().getLanguageModuleDeclaration("print"), "Not intrinsic print");
            var argument = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst();
            code.append("java.lang.System.out.println(").append(expression(argument.getExpression().getTerm(), targets)).append(");\n");
        }
        code.append("} }\n"); Files.createDirectories(out); Files.writeString(out.resolve("ProbeApplication.java"), code);
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var fm = compiler.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of(root));
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(out));
            require(compiler.getTask(null, fm, null, List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    fm.getJavaFileObjects(out.resolve("ProbeApplication.java"))).call(), "Generated javac failed");
        }
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]); Path source = Path.of(args[1]); Path out = Path.of(args[2]);
        var facts = read(root, List.of("demo.Numbers", "demo.Logic", "demo.Order", "demo.Bomb"));
        inspectGate(facts);
        var targets = new IdentityHashMap<Declaration, Target>();
        var result = check(Files.readString(source), facts, targets);
        require(result.successful(), result.diagnostics());
        emit(result, targets, root, out);
        System.out.println("semantic success; real Java class -> Basic -> Object; long/boolean types; emitted " + out);
        var second = new IdentityHashMap<Declaration, Target>();
        var bomb = check("import demo { Bomb } shared void run() { print(Bomb.twice(21)); }", facts, second);
        require(bomb.successful(), bomb.diagnostics());
        require(second.keySet().stream().noneMatch(targets::containsKey), "Shared declaration identity");
        System.out.println("throwing initializer not executed; second invocation has distinct declarations");
        for (String invalid : List.of(
                "import demo { Numbers } shared void run() { print(Numbers.twice(true)); }",
                "import demo { Numbers } shared void run() { print(Numbers.twice { arg0=21; }); }",
                "import java.lang { Object } shared void run() {}")) {
            var failed = check(invalid, facts, new IdentityHashMap<>());
            require(!failed.successful(), "Unexpected semantic success: " + invalid);
            System.out.println("expected semantic rejection: " + failed.diagnostics());
        }
        // Determine why a separate Java-use admission pass is required. These are observations,
        // not promises to expose constructors/types from the deliberately incomplete Java surface.
        for (String outside : List.of(
                "import demo { Numbers } shared void run() { value n=Numbers(); }",
                "import demo { Numbers } void consume(Numbers? n) {} shared void run() {}",
                "import demo { Numbers } shared void run() { value f=Numbers.twice; }")) {
            var observed = check(outside, facts, new IdentityHashMap<>());
            System.out.println("outside-boundary observation: success=" + observed.successful()
                    + " source=" + outside + " diagnostics=" + observed.diagnostics());
        }
    }
}
