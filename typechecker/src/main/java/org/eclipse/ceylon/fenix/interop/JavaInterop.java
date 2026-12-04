package org.eclipse.ceylon.fenix.interop;

import java.io.IOException;
import java.util.*;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.loader.model.LazyElement;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;

/** Internal phase bridge. Each instance is used by exactly one checker invocation. */
public final class JavaInterop {
    private final PreparedJavaDependencies inputs;
    private final Map<String, JavaSymbolReader.Owner> facts;
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private record Requested(CheckedUnit unit, Tree.ImportMemberOrType node, String name) {}
    public JavaInterop(PreparedJavaDependencies inputs, List<CheckedUnit> units) throws IOException {
        this.inputs = inputs;
        var requested = new ArrayList<Requested>();
        for (var unit : units) walk(unit.compilationUnit(), new Visitor() {
            @Override public void visit(Tree.Import node) {
                String pkg = String.join(".", node.getImportPath().getIdentifiers().stream().map(Tree.Identifier::getText).toList());
                if (inputs.packages().contains(pkg)) {
                    var list = node.getImportMemberOrTypeList();
                    boolean top = unit.compilationUnit().getImportList() != null
                            && unit.compilationUnit().getImportList().getImports().contains(node);
                    if (!top || list.getImportWildcard() != null)
                        error(unit, node, Diagnostic.Origin.UNSUPPORTED, "Java dependencies require explicit top-level class imports; wildcard/block imports are unsupported");
                    for (var imported : list.getImportMemberOrTypes()) {
                        if (imported.getImportMemberOrTypeList() != null)
                            error(unit, imported, Diagnostic.Origin.UNSUPPORTED, "Java nested/static imports are unsupported");
                        String name = pkg + "." + imported.getIdentifier().getText();
                        if (inputs.entries.containsKey(name)) requested.add(new Requested(unit, imported, name));
                    }
                }
                super.visit(node);
            }
        });
        var names = new TreeSet<String>(); requested.forEach(r -> names.add(r.name()));
        facts = JavaSymbolReader.read(inputs, names);
        for (var r : requested) {
            var fact = facts.get(r.name());
            if (fact.problem() != null) error(r.unit(), r.node(), fact.missing() ? Diagnostic.Origin.DEPENDENCY : Diagnostic.Origin.UNSUPPORTED,
                    fact.problem() + " in " + fact.origin());
        }
    }
    public List<Diagnostic> diagnostics() { return List.copyOf(diagnostics); }
    private static final class JavaClass extends org.eclipse.ceylon.model.typechecker.model.Class implements LazyElement {
        @Override public boolean isJava() { return true; }
        @Override public boolean isCeylon() { return false; }
        @Override public boolean isLoaded() { return true; }
        @Override public boolean isLocal() { return false; }
        @Override public void setLocal(boolean local) { if (local) throw new IllegalArgumentException("External Java owner is not local"); }
        @Override public boolean isErasedTypeArguments() { return true; }
        @Override protected java.lang.Class<?> getModelClass() { return org.eclipse.ceylon.model.typechecker.model.Class.class; }
    }
    private static final class JavaFunction extends Function { @Override public boolean isJava() { return true; } }
    private static final class JavaParameter extends Value { @Override public boolean isJava() { return true; } }
    private static void initialize(Declaration d, String name, Scope container, Unit unit) {
        d.setName(name); d.setContainer(container); d.setScope(container); d.setUnit(unit);
    }
    private static Type parameterType(Unit unit, JavaParameterKind kind) {
        return switch (kind) {
            case LONG -> unit.getIntegerType(); case BOOLEAN -> unit.getBooleanType();
            case STRING -> {
                // getOptionalType builds an invocation-owned union. Never mutate a cached type.
                var type = unit.getOptionalType(unit.getStringType());
                type.setUnderlyingType("java.lang.String");
                yield type;
            }
        };
    }
    private static Type resultType(Unit unit, JavaResultKind kind) {
        return switch (kind) {
            case LONG -> unit.getIntegerType(); case BOOLEAN -> unit.getBooleanType();
            case VOID -> unit.getAnythingType();
            case STRING -> {
                var type = unit.getStringType().clone();
                type.setUnderlyingType("java.lang.String");
                yield type;
            }
        };
    }
    public JavaBindings attach(List<CheckedUnit> units) {
        if (!diagnostics.isEmpty()) throw new IllegalStateException("Cannot attach rejected Java owners");
        if (inputs.classPath().isEmpty()) return JavaBindings.empty();
        Module source = units.getFirst().compilationUnit().getUnit().getPackage().getModule();
        var dependency = new Module(); dependency.setName(List.of("fenix", "java", "classpath"));
        dependency.setVersion("unversioned"); dependency.setAvailable(true); dependency.setLanguageModule(source.getLanguageModule());
        var sourcePackages = new HashMap<String, Package>();
        var sourceModules = Collections.newSetFromMap(new IdentityHashMap<Module, Boolean>());
        for (var checked : units) {
            var pkg = checked.compilationUnit().getUnit().getPackage();
            sourcePackages.put(pkg.getNameAsString(), pkg); sourceModules.add(pkg.getModule());
        }
        for (var module : sourceModules) module.addImport(new ModuleImport(null, dependency, false, false));
        var packages = new TreeMap<String, Package>();
        for (var name : new TreeSet<>(inputs.packages())) {
            var p = sourcePackages.get(name);
            if (p == null) {
                p = new Package(); p.setName(name.isEmpty() ? List.of() : List.of(name.split("\\.")));
                p.setModule(dependency); p.setShared(true); dependency.getPackages().add(p);
            }
            packages.put(name, p);
        }
        var owners = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var targets = new IdentityHashMap<Declaration, JavaStaticTarget>();
        for (var name : new TreeSet<>(facts.keySet())) {
            var fact = facts.get(name); var pkg = packages.get(PreparedJavaDependencies.packageName(name));
            var unit = new ExternalUnit(); unit.setPackage(pkg); unit.setFilename(name.substring(name.lastIndexOf('.') + 1) + ".class");
            unit.setFullPath(fact.origin()); unit.setRelativePath(name.replace('.', '/') + ".class"); unit.setSupportedBackends(Backends.ANY);
            var cls = new JavaClass(); initialize(cls, name.substring(name.lastIndexOf('.') + 1), pkg, unit);
            cls.setShared(true); cls.setFinal(true); cls.setExtendedType(unit.getBasicType());
            ModelUtil.setVisibleScope(cls); unit.addDeclaration(cls); owners.add(cls);
            for (var target : fact.methods()) {
                var method = new JavaFunction(); initialize(method, target.methodName(), cls, unit);
                method.setShared(true); method.setStatic(true); method.setUnboxed(true); method.setRefinedDeclaration(method);
                method.setType(resultType(unit, target.result()));
                method.setDeclaredVoid(target.result() == JavaResultKind.VOID);
                method.setUncheckedNullType(target.result() == JavaResultKind.STRING);
                var params = new ParameterList(); params.setFirst(true); params.setNamedParametersSupported(false); method.addParameterList(params);
                int index = 0;
                for (var kind : target.parameters()) {
                    String parameterName = "arg" + index++;
                    var value = new JavaParameter(); initialize(value, parameterName, method, unit);
                    value.setType(parameterType(unit, kind)); value.setUnboxed(true);
                    var parameter = new Parameter(); parameter.setName(parameterName); parameter.setDeclaration(method);
                    parameter.setModel(value); value.setInitializerParameter(parameter);
                    method.addMember(value); params.getParameters().add(parameter); ModelUtil.setVisibleScope(value);
                }
                cls.addMember(method); unit.addDeclaration(method); ModelUtil.setVisibleScope(method); targets.put(method, target);
            }
            pkg.addUnit(unit); // Invalidates package members after declarations have been registered.
        }
        return new JavaBindings(inputs.classPath(), owners, targets);
    }
    public List<Diagnostic> admit(List<CheckedUnit> units, JavaBindings bindings) {
        if (facts.isEmpty()) return diagnostics();
        for (var unit : units) {
            var ancestors = new ArrayList<Node>();
            walk(unit.compilationUnit(), new Visitor() {
                @Override public void visitAny(Node node) {
                    Tree.Identifier id = node instanceof Tree.BaseType t ? t.getIdentifier()
                            : node instanceof Tree.BaseTypeExpression t ? t.getIdentifier() : null;
                    if (id != null && node.getScope() != null) {
                        boolean packageQualified = node instanceof Tree.BaseType t && t.getPackageQualified();
                        var declaration = findOwner(node, id.getText(), packageQualified);
                        if (bindings.isOwner(declaration)) {
                            Node parent = ancestors.isEmpty() ? null : ancestors.getLast();
                            Node grand = ancestors.size() < 2 ? null : ancestors.get(ancestors.size() - 2);
                            boolean direct = node instanceof Tree.BaseTypeExpression qualifier
                                    && !packageQualified && !(qualifier.getTypeArguments() instanceof Tree.TypeArgumentList)
                                    && parent instanceof Tree.QualifiedMemberExpression member && member.getPrimary() == node
                                    && member.getMemberOperator() instanceof Tree.MemberOp
                                    && !(member.getTypeArguments() instanceof Tree.TypeArgumentList)
                                    && grand instanceof Tree.InvocationExpression call && call.getPrimary() == member
                                    && call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null
                                    && call.getPositionalArgumentList().getPositionalArguments().stream().allMatch(a -> a instanceof Tree.ListedArgument);
                            if (!direct) error(unit, node, Diagnostic.Origin.UNSUPPORTED,
                                    "Unsupported Java owner use: " + declaration.getName() + "; only explicit imports and direct static calls are supported (" + declaration.getUnit().getFullPath() + ")");
                        }
                    }
                    ancestors.add(node); super.visitAny(node); ancestors.removeLast();
                }
            });
        }
        return diagnostics();
    }
    private static Declaration findOwner(Node node, String name, boolean packageQualified) {
        try {
            return packageQualified ? node.getUnit().getPackage().getMember(name, null, false)
                    : node.getScope().getMemberOrParameter(node.getUnit(), name, null, false);
        } catch (DecidabilityException cyclicSupertypes) {
            // The semantic supertype pass reports cycles at the responsible source declaration.
            return null;
        }
    }
    public void validateResolved(List<CheckedUnit> units, JavaBindings bindings) {
        for (var unit : units) walk(unit.compilationUnit(), new Visitor() {
            @Override public void visit(Tree.InvocationExpression call) {
                if (call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                        && member.getPrimary() instanceof Tree.BaseTypeExpression qualifier && bindings.isOwner(qualifier.getDeclaration())) {
                    var target = bindings.staticTarget(member.getDeclaration());
                    if (target.isEmpty() || !member.getStaticMethodReference() || member.getDeclaration().getContainer() != qualifier.getDeclaration())
                        error(unit, call, Diagnostic.Origin.UNSUPPORTED, "Java call is not an admitted resolved static target");
                }
                super.visit(call);
            }
        });
    }
    private void error(CheckedUnit unit, Node node, Diagnostic.Origin origin, String text) {
        var token = node.getToken();
        diagnostics.add(new Diagnostic(unit.sourceName(), Diagnostic.Severity.ERROR, origin,
                token == null ? 0 : token.getLine(), token == null ? 0 : token.getCharPositionInLine() + 1, text, 0));
    }
    private static void walk(Tree.CompilationUnit root, Visitor visitor) {
        root.visit(visitor.setExceptionHandler((e, n) -> { throw new IllegalStateException("Java admission failed at " + n.getLocation(), e); }));
    }
}
