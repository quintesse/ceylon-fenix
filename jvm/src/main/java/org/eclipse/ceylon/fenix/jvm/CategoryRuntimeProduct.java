package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Projects the selected Category default and records its native String call edge. */
final class CategoryRuntimeProduct {
    static final String SOURCE = "language/src/ceylon/language/Category.ceylon";
    static final String STRING_SOURCE = "language/src/ceylon/language/String.ceylon";
    static final String NATIVE = "language/runtime/" + StringRuntimeProduct.SOURCE;
    static final String OWNER = "ceylon.language.Category";
    static final String COMPANION = OWNER + "$impl";
    static final String BINDINGS = "category-bindings.tsv";
    static final String ACCESSOR = "$ceylon$language$Category$impl";
    static final String ITERABLE_PREDICATE = "(Lceylon/language/Iterable;)Z";
    static final String OMISSIONS = """
            Category outside contains and containsEvery	This projection admits the selected default through native String
            Category companion reification	The checked loop dispatches on its receiver and uses Object erasure
            String.containsEvery application inputs	This lowering admits exact String operands as Character iterables
            """;

    record Emission(Map<Branch, Binding> branches, String bindings) {}

    private CategoryRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Map<String, String> generated) {
        var categoryUnit = unit(selection, SOURCE);
        var category = (Tree.InterfaceDefinition) categoryUnit.unit().compilationUnit().getDeclarations().getFirst();
        var model = category.getDeclarationModel();
        var unit = category.getUnit();
        var typeParameter = model.getTypeParameters().getFirst();
        var element = typeParameter.getType();
        require(model == unit.getCategoryDeclaration() && model.isShared()
                && model.getTypeParameters().size() == 1 && typeParameter.isContravariant()
                && typeParameter.getSatisfiedTypes().size() == 1
                && typeParameter.getSatisfiedTypes().getFirst().isExactly(unit.getObjectType()), "Category Element bound");
        var formal = (Function) model.getDirectMember("contains", null, false);
        var defaultMethod = (Function) model.getDirectMember("containsEvery", null, false);
        require(formal.isShared() && formal.isFormal() && formal.getType().isExactly(unit.getBooleanType())
                && parameter(formal, element), "formal membership contract");
        require(defaultMethod.isShared() && defaultMethod.isDefault() && defaultMethod.getType().isExactly(unit.getBooleanType())
                && parameter(defaultMethod, unit.getIterableType(element)), "default membership contract");
        var definition = (Tree.MethodDefinition) site(categoryUnit, defaultMethod).declaration();

        var stringUnit = unit(selection, STRING_SOURCE);
        var string = stringUnit.unit().compilationUnit().getUnit().getStringDeclaration();
        var applied = string.getType().getSupertype(model);
        var refinement = (Function) string.getDirectMember(formal.getName(), null, false);
        require(stringUnit.javaCounterparts().equals(List.of(NATIVE))
                && applied != null && applied.isExactly(model.appliedType(null, List.of(unit.getObjectType())))
                && string.getMember(defaultMethod.getName(), null, false) == defaultMethod
                && refinement.isShared() && refinement.isNative() && refinement.isActual()
                && refinement.getRefinedDeclaration() == formal && parameter(refinement, unit.getObjectType()),
                "native String refinement and inherited Category<Object> slot");

        var loop = loop(definition, formal);
        var owner = model.getName();
        String generic = typeParameter.getName();
        String elements = defaultMethod.getFirstParameterList().getParameters().getFirst().getName();
        String argument = formal.getFirstParameterList().getParameters().getFirst().getName();
        String iterator = unit.getIterableDeclaration().getMember("iterator", null, false).getName();
        String next = unit.getIteratorDeclaration().getDirectMember("next", null, false).getName();
        generated.put("ceylon/language/" + owner + ".java", """
                package ceylon.language;
                public interface %s<%s> {
                    boolean %s(%s %s);
                    boolean %s(Iterable<? extends %s, ?> %s);
                    %s$impl<%s> %s();
                }
                """.formatted(owner, generic, formal.getName(), generic, argument,
                defaultMethod.getName(), generic, elements, owner, generic, ACCESSOR));
        generated.put("ceylon/language/" + owner + "$impl.java", """
                package ceylon.language;
                public final class %1$s$impl<%2$s> {
                    private final %1$s<%2$s> receiver;
                    public %1$s$impl(%1$s<%2$s> receiver) { this.receiver = receiver; }
                    @SuppressWarnings("unchecked")
                    public boolean %3$s(Iterable<? extends %2$s, ?> %4$s) {
                        var cursor = %4$s.%5$s();
                        for (;;) {
                            var %6$s = cursor.%7$s();
                            if (%6$s == finished_.get_()) return %8$s;
                            if (!receiver.%9$s((%2$s) %6$s)) return %10$s;
                        }
                    }
                }
                """.formatted(owner, generic, defaultMethod.getName(), elements, iterator,
                loop.variable(), next, loop.exhausted(), formal.getName(), loop.early()));

        var outputs = new IdentityHashMap<Branch, Binding>();
        var records = new StringBuilder("source\tline\towner\tmember\tdescriptor\tcontribution\n");
        link(outputs, records, categoryUnit, model, OWNER, "<type>", "Lceylon/language/Category;", "generated interface");
        link(outputs, records, categoryUnit, typeParameter, OWNER, generic, "T" + generic + ";", "contravariant source parameter with Object erasure");
        link(outputs, records, categoryUnit, formal, OWNER, formal.getName(), "(Ljava/lang/Object;)Z", "virtual membership slot");
        link(outputs, records, categoryUnit, defaultMethod, COMPANION, defaultMethod.getName(), ITERABLE_PREDICATE, "generated for/else default");
        link(outputs, records, stringUnit, refinement, LanguageRuntime.STRING, refinement.getName(), "(Ljava/lang/Object;)Z", "verified native counterpart");
        row(records, STRING_SOURCE, site(stringUnit, string).branch().line(), LanguageRuntime.STRING, defaultMethod.getName(),
                ITERABLE_PREDICATE, "inherits " + OWNER + "." + defaultMethod.getName());
        row(records, SOURCE, loop.callLine(), COMPANION, defaultMethod.getName(), ITERABLE_PREDICATE,
                "dispatches " + OWNER + "." + formal.getName() + "(Ljava/lang/Object;)Z");
        row(records, NATIVE, "1195-1198", LanguageRuntime.STRING, formal.getName(), "(Ljava/lang/Object;)Z", "boxed native membership");
        row(records, NATIVE, "1200-1212", LanguageRuntime.STRING, formal.getName(), "(Ljava/lang/String;Ljava/lang/Object;)Z",
                "native membership for boxed String and Character");
        row(records, NATIVE, "1268-1273", LanguageRuntime.STRING, defaultMethod.getName(), "(Ljava/lang/String;Lceylon/language/Iterable;)Z",
                "native scalar bridge boxes receiver");
        row(records, NATIVE, "3340-3343", LanguageRuntime.STRING, ACCESSOR, "()Lceylon/language/Category$impl;",
                "native accessor with exact Object and receiver-only constructor");
        row(records, NATIVE, "3350-3353", LanguageRuntime.STRING, defaultMethod.getName(), ITERABLE_PREDICATE,
                "native instance bridge calls generated companion");
        return new Emission(outputs, records.toString());
    }

    private record Loop(String variable, boolean early, boolean exhausted, int callLine) {}

    private static Loop loop(Tree.MethodDefinition definition, Function formal) {
        require(definition.getBlock().getStatements().size() == 1
                && definition.getBlock().getStatements().getFirst() instanceof Tree.ForStatement, "single for/else body");
        var statement = (Tree.ForStatement) definition.getBlock().getStatements().getFirst();
        var forClause = statement.getForClause();
        require(forClause.getForIterator() instanceof Tree.ValueIterator, "value iterator");
        var iterator = (Tree.ValueIterator) forClause.getForIterator();
        var variable = iterator.getVariable();
        var parameter = definition.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        require(iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == parameter && !statement.getExits()
                && variable.getDeclarationModel().getType().isExactly(formal.getFirstParameterList().getParameters().getFirst().getType()),
                "for over the checked elements argument");
        require(forClause.getBlock().getStatements().size() == 1
                && forClause.getBlock().getStatements().getFirst() instanceof Tree.IfStatement, "one predicate branch");
        var condition = (Tree.IfStatement) forClause.getBlock().getStatements().getFirst();
        var conditions = condition.getIfClause().getConditionList().getConditions();
        require(condition.getElseClause() == null && conditions.size() == 1
                && conditions.getFirst() instanceof Tree.BooleanCondition test
                && test.getExpression().getTerm() instanceof Tree.NotOp, "negated membership");
        var negation = (Tree.NotOp) ((Tree.BooleanCondition) conditions.getFirst()).getExpression().getTerm();
        require(negation.getTerm() instanceof Tree.InvocationExpression, "predicate invocation");
        var invocation = (Tree.InvocationExpression) negation.getTerm();
        require(invocation.getPrimary() instanceof Tree.BaseMemberExpression target && target.getDeclaration() == formal
                && invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null
                && invocation.getPositionalArgumentList().getPositionalArguments().size() == 1
                && invocation.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument
                && argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == variable.getDeclarationModel(), "formal virtual call on the current element");
        return new Loop(variable.getDeclarationModel().getName(), boolReturn(condition.getIfClause().getBlock()),
                boolReturn(statement.getElseClause().getBlock()), invocation.getToken().getLine());
    }

    private static boolean boolReturn(Tree.Block block) {
        require(block.getStatements().size() == 1 && block.getStatements().getFirst() instanceof Tree.Return,
                "original Boolean return");
        var result = (Tree.Return) block.getStatements().getFirst();
        require(result.getExpression().getTerm() instanceof Tree.BaseMemberExpression, "language Boolean literal");
        var read = (Tree.BaseMemberExpression) result.getExpression().getTerm();
        if (read.getDeclaration() == read.getUnit().getTrueValueDeclaration()) return true;
        require(read.getDeclaration() == read.getUnit().getFalseValueDeclaration(), "language false literal");
        return false;
    }

    private static boolean parameter(Function method, org.eclipse.ceylon.model.typechecker.model.Type expected) {
        if (method.getParameterLists().size() != 1) return false;
        var parameters = method.getFirstParameterList().getParameters();
        return parameters.size() == 1 && !parameters.getFirst().isSequenced() && !parameters.getFirst().isDefaulted()
                && parameters.getFirst().getType().isExactly(expected);
    }

    private static UnitResult unit(VerifiedLanguageSourceSet.Result result, String name) {
        return result.units().stream().filter(unit -> unit.unit().sourceName().equals(name)).findFirst().orElseThrow();
    }

    private static SelectedDeclaration site(UnitResult unit, Declaration declaration) {
        return unit.selectedDeclarations().stream().filter(site -> site.declaration().getDeclarationModel() == declaration)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing Category linkage selection: " + declaration));
    }

    private static void link(Map<Branch, Binding> outputs, StringBuilder records, UnitResult unit,
                             Declaration declaration, String owner, String member, String descriptor, String contribution) {
        var branch = site(unit, declaration).branch();
        outputs.put(branch, new Binding(owner, member, descriptor));
        row(records, unit.unit().sourceName(), branch.line(), owner, member, descriptor, contribution);
    }

    private static void row(StringBuilder report, Object... fields) {
        report.append(String.join("\t", java.util.Arrays.stream(fields).map(Object::toString).toList())).append('\n');
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var category = loader.loadClass(OWNER);
        var companion = loader.loadClass(COMPANION);
        var string = loader.loadClass(LanguageRuntime.STRING);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var lookup = MethodHandles.publicLookup();
        require(category.isInterface() && category.isAssignableFrom(string), "String implements generated Category");
        lookup.findVirtual(category, "contains", MethodType.methodType(boolean.class, Object.class));
        lookup.findVirtual(category, "containsEvery", MethodType.methodType(boolean.class, iterable));
        lookup.findVirtual(companion, "containsEvery", MethodType.methodType(boolean.class, iterable));
        lookup.findVirtual(string, ACCESSOR, MethodType.methodType(companion));
        lookup.findStatic(string, "containsEvery", MethodType.methodType(boolean.class, String.class, iterable));
        lookup.findVirtual(string, "containsEvery", MethodType.methodType(boolean.class, iterable));
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected checked Category binding: " + subject);
    }
}
