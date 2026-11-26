package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.ContextualRuntimeProduct.*;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.PlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedResourceProtocols;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Lowers the checked JVM Contextual body, including its narrowed local references. */
final class ContextualBodyEmitter {
    private static final String THREAD_LOCAL = "java.lang.ThreadLocal";
    private final ContextualRuntimeProduct product;
    private final Code code;
    private final UnitResult checked;
    private final Tree.ClassDefinition contextual;
    private final Map<Tree.MemberOrTypeExpression, PlatformUse> platform = new IdentityHashMap<>();
    private final Set<PlatformUse> emitted = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, String> locals = new IdentityHashMap<>();
    private final Set<Declaration> factories = Collections.newSetFromMap(new IdentityHashMap<>());
    private Type elementType;
    private String element;
    private Value threadLocal;
    private Value newValue;
    private Value previous;
    private int localIndex;
    private int indent = 1;

    ContextualBodyEmitter(ContextualRuntimeProduct product, Code code, UnitResult checked, Tree.ClassDefinition contextual) {
        this.product = product;
        this.code = code;
        this.checked = checked;
        this.contextual = contextual;
        checked.selectedPlatformUses().forEach(site -> platform.put(site.expression(), site.use()));
    }

    Set<PlatformUse> emittedUses() { return emitted; }

    void emit(VerifiedResourceProtocols protocols, String obtainable) {
        var outer = owner(contextual);
        var outerModel = contextual.getDeclarationModel();
        var typeParameter = contextual.getTypeParameterList().getTypeParameterDeclarations().getFirst();
        element = name(typeParameter);
        elementType = typeParameter.getDeclarationModel().getType();
        require(outerModel.getTypeParameters().equals(java.util.List.of(typeParameter.getDeclarationModel()))
                && outerModel.getParameterList().getParameters().isEmpty(), contextual, "unexpected type or constructor parameters");
        var statements = contextual.getClassBody().getStatements();
        require(statements.size() == 3
                && statements.get(0) instanceof Tree.AttributeDeclaration
                && statements.get(1) instanceof Tree.MethodDefinition
                && statements.get(2) instanceof Tree.ClassDefinition, contextual, "unexpected class members");
        var field = (Tree.AttributeDeclaration) statements.get(0);
        var getter = (Tree.MethodDefinition) statements.get(1);
        var using = (Tree.ClassDefinition) statements.get(2);
        require(field.getDeclarationModel().getContainer() == outerModel && getter.getDeclarationModel().getContainer() == outerModel
                && using.getDeclarationModel().getContainer() == outerModel
                && getter.getDeclarationModel().getType().isExactly(elementType)
                && getter.getDeclarationModel().getFirstParameterList().getParameters().isEmpty(),
                contextual, "unexpected enclosing or element types");

        threadLocal = field.getDeclarationModel();
        code.line("import org.eclipse.ceylon.compiler.java.language.AbstractCallable;");
        code.line("import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;");
        product.bind(checked, contextual, new Binding(outer, "<init>", "(" + DESCRIPTOR + ")V"));
        product.bind(checked, typeParameter, new Binding(outer, element, "T" + element + ";"));
        code.point(typeParameter, typeParameter.getNodeType());
        code.line("public class " + name(contextual) + "<" + element + "> {", contextual);
        product.bind(checked, field, new Binding(outer, name(field), "Ljava/lang/ThreadLocal;"));
        var initializer = field.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(initializer instanceof Tree.InvocationExpression, initializer, "expected ThreadLocal constructor invocation");
        var call = (Tree.InvocationExpression) initializer;
        require(call.getPrimary() instanceof Tree.BaseTypeExpression && arguments(call).isEmpty()
                && initializer.getTypeModel().isExactly(threadLocal.getType()) && !threadLocal.isVariable()
                && threadLocal.getType().getTypeArgumentList().size() == 1
                && threadLocal.getType().getTypeArgumentList().getFirst().isExactly(elementType),
                initializer, "expected ThreadLocal applied to the enclosing type parameter");
        var constructor = (Tree.BaseTypeExpression) call.getPrimary();
        var imports = contextual.getClassBody().getImportList().getImports();
        require(imports.size() == 1 && imports.getFirst().getImportPath().getModel() == constructor.getDeclaration().getContainer()
                && imports.getFirst().getImportMemberOrTypeList().getImportMemberOrTypes().size() == 1
                && imports.getFirst().getImportMemberOrTypeList().getImportMemberOrTypes().getFirst().getDeclarationModel()
                   == constructor.getDeclaration(), constructor, "expected the checked scoped ThreadLocal import");
        var binding = javaUse(constructor, "<init>", "()V");
        line("private final " + binding.key().owner() + "<" + element + "> " + name(field)
                + " = new " + binding.key().owner() + "<>();", field);
        locals.put(threadLocal, name(contextual) + ".this." + name(field));
        code.line(descriptorSupport(name(contextual), element));
        product.bind(checked, getter, new Binding(outer, name(getter), "()" + OBJECT));
        method(getter, "public " + element, "");

        var usingModel = using.getDeclarationModel();
        require(usingModel.getSatisfiedTypes().size() == 1 && usingModel.getSatisfiedTypes().getFirst().getDeclaration()
                == protocols.obtain().getContainer() && usingModel.getParameterList().getParameters().size() == 1,
                using, "unexpected resource protocol or constructor");
        var parameter = (Tree.ParameterDeclaration) using.getParameterList().getParameters().getFirst();
        var input = (Tree.AttributeDeclaration) parameter.getTypedDeclaration();
        newValue = input.getDeclarationModel();
        require(newValue == usingModel.getParameterList().getParameters().getFirst().getModel()
                && newValue.getType().isUnion() && newValue.getType().getCaseTypes().size() == 2
                && newValue.getType().getCaseTypes().stream().anyMatch(type -> type.isExactly(elementType))
                && newValue.getType().getCaseTypes().stream().anyMatch(this::elementFactory),
                input, "expected the checked Element|Element() argument");
        var inner = using.getClassBody().getStatements();
        require(inner.size() == 3 && inner.get(0) instanceof Tree.AttributeDeclaration
                && inner.get(1) instanceof Tree.MethodDefinition && inner.get(2) instanceof Tree.MethodDefinition,
                using, "unexpected resource members");
        var saved = (Tree.AttributeDeclaration) inner.get(0);
        var obtain = (Tree.MethodDefinition) inner.get(1);
        var release = (Tree.MethodDefinition) inner.get(2);
        previous = saved.getDeclarationModel();
        require(previous.isVariable() && previous.getContainer() == usingModel
                && previous.getType().isExactly(unit().getOptionalType(elementType))
                && obtain.getDeclarationModel().getContainer() == usingModel && release.getDeclarationModel().getContainer() == usingModel
                && obtain.getDeclarationModel().getRefinedDeclaration() == protocols.obtain()
                && release.getDeclarationModel().getRefinedDeclaration() == protocols.release(),
                using, "unexpected saved binding or resource refinement");
        var nested = outer + "$" + name(using);
        product.bind(checked, using, new Binding(nested, "<init>", "(L" + outer.replace('.', '/') + ";" + OBJECT + ")V"));
        product.bind(checked, input, new Binding(nested, name(input), OBJECT));
        product.bind(checked, saved, new Binding(nested, name(saved), OBJECT));
        line("public final class " + name(using) + " implements " + obtainable + " {", using);
        indent++;
        line("private final java.lang.Object " + name(input) + ";", input);
        line("private " + element + " " + name(saved) + " = "
                + expression(saved.getSpecifierOrInitializerExpression().getExpression().getTerm()) + ";", saved);
        line("public " + name(using) + "(java.lang.Object " + name(input) + ") {");
        indent++;
        line("this." + name(input) + " = " + name(input) + ";");
        indent--;
        line("}");
        locals.put(newValue, "this." + name(input));
        locals.put(previous, "this." + name(saved));
        product.bind(checked, obtain, new Binding(nested, name(obtain), "()V"));
        product.bind(checked, release, new Binding(nested, name(release), "(Ljava/lang/Throwable;)V"));
        method(obtain, "@Override public void", "");
        method(release, "@Override public void", throwableParameter(release, "(Ljava/lang/Throwable;)V"));
        indent--;
        line("}");
        code.line("}");
        require(emitted.size() == platform.size() && emitted.size() == 7, contextual, "incomplete ThreadLocal emission");
    }

    private void method(Tree.MethodDefinition method, String modifiers, String parameters) {
        line(modifiers + " " + name(method) + "(" + parameters + ") {", method);
        block(method.getBlock());
        line("}");
    }

    private void block(Tree.Block block) {
        indent++;
        for (var statement : block.getStatements()) {
            switch (statement) {
                case Tree.IfStatement condition -> conditional(condition);
                case Tree.Assertion assertion -> assertion(assertion);
                case Tree.Return result -> line("return " + expression(result.getExpression().getTerm()) + ";", result);
                case Tree.SpecifierStatement assignment -> {
                    require(assignment.getDeclaration() == previous, assignment, "expected resource-owned assignment");
                    line(expression(assignment.getBaseMemberExpression()) + " = "
                            + expression(assignment.getSpecifierExpression().getExpression().getTerm()) + ";", assignment);
                }
                case Tree.ExpressionStatement effect -> line(expression(effect.getExpression().getTerm()) + ";", effect);
                default -> throw failure(statement, statement.getNodeType());
            }
        }
        indent--;
    }

    private void conditional(Tree.IfStatement statement) {
        var branch = statement.getIfClause();
        var otherwise = statement.getElseClause();
        var condition = condition(branch.getConditionList());
        var temp = "$value" + localIndex++;
        Tree.Variable positive;
        var negative = otherwise.getVariable();
        String test;
        switch (condition) {
            case Tree.ExistsCondition exists when !exists.getNot() && exists.getVariable() instanceof Tree.Variable variable -> {
                positive = variable;
                var subject = subject(variable);
                require(subject.getTypeModel().isSubtypeOf(unit().getOptionalType(elementType))
                        && variable.getDeclarationModel().getType().isSubtypeOf(elementType)
                        && negative == null, condition, "expected a checked non-null Element binding");
                line("var " + temp + " = " + expression(subject) + ";", condition);
                test = temp + " != null";
            }
            case Tree.IsCondition is when !is.getNot() && elementFactory(is.getType().getTypeModel()) -> {
                positive = is.getVariable();
                require(negative != null && negative.getDeclarationModel() != positive.getDeclarationModel()
                        && positive.getDeclarationModel().getOriginalDeclaration() == newValue
                        && negative.getDeclarationModel().getOriginalDeclaration() == newValue
                        && elementFactory(positive.getDeclarationModel().getType())
                        && negative.getDeclarationModel().getType().isExactly(elementType), condition,
                        "expected two distinct checked refinements of the constructor input");
                line("var " + temp + " = " + expression(subject(positive)) + ";", condition);
                factories.add(positive.getDeclarationModel());
                test = "isFactory(" + temp + ")";
            }
            default -> throw failure(condition, "unexpected condition");
        }
        locals.put(positive.getDeclarationModel(), temp);
        line("if (" + test + ") {", condition);
        block(branch.getBlock());
        locals.remove(positive.getDeclarationModel());
        factories.remove(positive.getDeclarationModel());
        if (negative != null) locals.put(negative.getDeclarationModel(), "(" + element + ") " + temp);
        line("} else {");
        block(otherwise.getBlock());
        if (negative != null) locals.remove(negative.getDeclarationModel());
        line("}");
    }

    private void assertion(Tree.Assertion assertion) {
        var condition = condition(assertion.getConditionList());
        require(condition instanceof Tree.IsCondition, condition, "expected assertion about the type parameter");
        var is = (Tree.IsCondition) condition;
        var variable = is.getVariable();
        var subject = subject(variable);
        require(!is.getNot() && is.getType().getTypeModel().isExactly(elementType)
                && variable.getDeclarationModel().getOriginalDeclaration() == unit().getNullValueDeclaration()
                && expression(subject).equals("null"), condition, "expected checked assertion admitting null");
        var message = assertion.getAnnotationList().getAnonymousAnnotation().getStringLiteral().getText();
        line("if (!acceptsNull()) throw new ceylon.language.AssertionError(" + JavaEmitter.quote(message) + ");", assertion);
        locals.put(variable.getDeclarationModel(), "null");
    }

    private String expression(Tree.Term term) {
        return switch (term) {
            case Tree.BaseMemberExpression read -> {
                var declaration = read.getDeclaration();
                if (declaration == unit().getNullValueDeclaration()) yield "null";
                var value = locals.get(declaration);
                require(value != null, read, "reference outside the checked binding");
                yield value;
            }
            case Tree.InvocationExpression call -> invocation(call);
            default -> throw failure(term, term.getNodeType());
        };
    }

    private String invocation(Tree.InvocationExpression call) {
        var arguments = arguments(call);
        var primary = call.getPrimary();
        if (primary instanceof Tree.BaseMemberExpression callback) {
            require(factories.contains(callback.getDeclaration()) && arguments.isEmpty()
                    && call.getTypeModel().isExactly(elementType), call, "expected a narrowed nullary factory");
            return "checkedElement(((ceylon.language.Callable<?>) " + expression(callback) + ").$call$())";
        }
        require(primary instanceof Tree.QualifiedMemberExpression, call, "expected a selected instance call");
        var member = (Tree.QualifiedMemberExpression) primary;
        require(member.getPrimary() instanceof Tree.BaseMemberExpression receiver && receiver.getDeclaration() == threadLocal
                && receiver.getTypeModel().isExactly(threadLocal.getType()) && member.getMemberOperator() instanceof Tree.MemberOp
                && !member.getStaticMethodReference(), member, "wrong checked ThreadLocal receiver");
        var site = platform.get(member);
        require(site != null, member, "missing selected platform member");
        var key = site.member().key();
        switch (key.name()) {
            case "get" -> {
                require(arguments.isEmpty() && call.getTypeModel().isExactly(elementType), call, "wrong checked get result");
                javaUse(member, "get", "()" + OBJECT);
            }
            case "set" -> {
                require(arguments.size() == 1 && arguments.getFirst().getTypeModel().isSubtypeOf(elementType),
                        call, "wrong checked set argument");
                javaUse(member, "set", "(" + OBJECT + ")V");
            }
            case "remove" -> {
                require(arguments.isEmpty(), call, "unexpected remove argument");
                javaUse(member, "remove", "()V");
            }
            default -> throw failure(member, "unexpected ThreadLocal member");
        }
        return expression(member.getPrimary()) + "." + key.name() + "("
                + String.join(", ", arguments.stream().map(this::expression).toList()) + ")";
    }

    private org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member javaUse(Tree.MemberOrTypeExpression expression,
                                                                             String name, String descriptor) {
        var site = platform.get(expression);
        require(site != null && site.member().key().owner().equals(THREAD_LOCAL)
                && site.member().declaringOwner().equals(THREAD_LOCAL) && site.member().key().name().equals(name)
                && site.member().key().descriptor().equals(descriptor) && !site.member().field() && !site.member().isStatic()
                && site.classLocation().equals("jrt:/java.base/java/lang/ThreadLocal.class") && emitted.add(site),
                expression, "unexpected or duplicate checked platform use");
        code.point(expression, "java.lang.ThreadLocal." + name + descriptor);
        return site.member();
    }

    private static java.util.List<Tree.Term> arguments(Tree.InvocationExpression call) {
        require(call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null, call, "expected positional arguments");
        return call.getPositionalArgumentList().getPositionalArguments().stream().map(argument -> {
            require(argument instanceof Tree.ListedArgument, argument, "expected listed argument");
            return ((Tree.ListedArgument) argument).getExpression().getTerm();
        }).toList();
    }

    private boolean elementFactory(Type type) {
        var unit = unit();
        return type.getDeclaration() == unit.getCallableDeclaration()
                && unit.getCallableArgumentTypes(type).isEmpty() && unit.getCallableReturnType(type).isExactly(elementType);
    }

    private org.eclipse.ceylon.model.typechecker.model.Unit unit() { return contextual.getUnit(); }
    private static Tree.Term subject(Tree.Variable variable) { return variable.getSpecifierExpression().getExpression().getTerm(); }
    private static Tree.Condition condition(Tree.ConditionList list) {
        require(list.getConditions().size() == 1, list, "expected one checked condition");
        return list.getConditions().getFirst();
    }

    private void line(String text) { line(text, null); }
    private void line(String text, Node site) { code.line("    ".repeat(indent) + text, site); }

    private static String descriptorSupport(String owner, String element) {
        return """
                private static final TypeDescriptor INTEGER = TypeDescriptor.klass(ceylon.language.Integer.class);
                private static final TypeDescriptor NULL = TypeDescriptor.klass(ceylon.language.Null.class);
                private static final TypeDescriptor EMPTY = TypeDescriptor.klass(ceylon.language.Empty.class);
                private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, NULL);
                private static final TypeDescriptor INTEGER_CALLABLE = nullary(INTEGER);
                private final TypeDescriptor elementType;

                public %s(TypeDescriptor elementType) {
                    if (!INTEGER.equals(elementType) && !OPTIONAL.equals(elementType) && !INTEGER_CALLABLE.equals(elementType))
                        throw new IllegalArgumentException("Unsupported Contextual element descriptor");
                    this.elementType = elementType;
                }

                private static TypeDescriptor nullary(TypeDescriptor result) {
                    return TypeDescriptor.klass(AbstractCallable.class, result, EMPTY);
                }

                private boolean acceptsNull() {
                    return OPTIONAL.equals(elementType);
                }

                private boolean isFactory(java.lang.Object value) {
                    if (value instanceof ceylon.language.Callable<?>) {
                        var shape = callableDescriptor(value);
                        if (INTEGER_CALLABLE.equals(elementType) && INTEGER_CALLABLE.equals(shape)) return false;
                        if (nullary(elementType).equals(shape)
                                || acceptsNull() && (INTEGER_CALLABLE.equals(shape) || nullary(NULL).equals(shape))) return true;
                        throw new IllegalArgumentException("Unsupported Contextual callable shape");
                    }
                    checkedElement(value);
                    return false;
                }

                private static TypeDescriptor callableDescriptor(java.lang.Object value) {
                    if (value instanceof AbstractCallable<?> callable && callable.$getVariadicParameterIndex$() == -1) {
                        try {
                            return callable.$getType$();
                        } catch (IllegalArgumentException | IllegalStateException | NullPointerException failure) {
                            throw new IllegalArgumentException("Unsupported Contextual callable shape", failure);
                        }
                    }
                    throw new IllegalArgumentException("Unsupported Contextual callable shape");
                }

                @SuppressWarnings("unchecked")
                private %s checkedElement(java.lang.Object value) {
                    if (INTEGER_CALLABLE.equals(elementType) ? INTEGER_CALLABLE.equals(callableDescriptor(value))
                            : value instanceof ceylon.language.Integer || value == null && acceptsNull())
                        return (%s) value;
                    throw new IllegalArgumentException("Unsupported Contextual element value");
                }
                """.formatted(owner, element, element).indent(4).stripTrailing();
    }
}
