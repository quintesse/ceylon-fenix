package org.eclipse.ceylon.fenix.jvm;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.SourceVersion;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Lowers checked unguarded Iterable projections and their source refinements. */
final class CheckedPredicateBody {
    private static final Reference ELEMENT = new Reference("Element");
    private static final Reference INPUT = new Reference(LanguageRuntime.ITERABLE,
            List.of(ELEMENT, new Reference("java.lang.Object")));
    private static final Reference CURSOR = new Reference(LanguageRuntime.ITERATOR, List.of(ELEMENT));
    private static final Reference DESCRIPTOR = new Reference(LanguageRuntime.TYPE_DESCRIPTOR);
    private static final Reference FINISHED = new Reference(LanguageRuntime.FINISHED);

    private final Tree.MethodDeclaration root;
    private final Unit unit;
    private final Parameter receiver;
    private final Map<Declaration, Parameter> bindings = new IdentityHashMap<>();
    private final Parameter resultDescriptor = new Parameter(DESCRIPTOR, "resultType");

    record Projection(String element, String absent, String result, List<Parameter> callbacks,
                      Expr open, Expr pull, Expr finished, Expr yielded) {}

    private CheckedPredicateBody(Tree.MethodDeclaration root, Parameter receiver, Declaration captured) {
        this.root = root;
        this.receiver = receiver;
        unit = root.getUnit();
        var model = root.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var applied = owner.getType().getSupertype(unit.getIterableDeclaration());
        require(applied != null && !applied.isUnknown() && model.isShared() && !model.isFormal()
                && !model.isNative() && !model.isDeclaredVoid() && model.getTypeParameters().size() == 1
                && model.getParameterLists().size() == 1 && root.getSpecifierExpression() != null,
                root, "one checked reified Iterable specifier");
        var result = model.getTypeParameters().getFirst().getType();
        int ordinal = 0;
        for (var formal : model.getFirstParameterList().getParameters()) {
            require(!formal.isDefaulted() && !formal.isSequenced()
                    && formal.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                    && unaryProjectionFormal((org.eclipse.ceylon.model.typechecker.model.Function) formal.getModel(),
                            applied.getTypeArgumentList().getFirst(), result), root, "one required unary callback shape");
            var name = formal.getModel().getType().getDeclaration().getName();
            bindings.put(formal.getModel(), new Parameter(new Reference(LanguageRuntime.CALLABLE,
                    List.of(new Reference(name))), projectionBinding(formal.getName(), ordinal++)));
        }
        if (captured != null)
            bindings.put(captured, new Parameter(Kind.ERASED, captured.getName()));
    }

    static String projectionBinding(String name, int ordinal) {
        return SourceVersion.isIdentifier(name) && !SourceVersion.isKeyword(name)
                && !Set.of("receiver", "resultType", "source", "element", "exhausted").contains(name)
                ? name : "$callback" + ordinal;
    }

    private static boolean unaryProjectionFormal(org.eclipse.ceylon.model.typechecker.model.Function callback, Type element, Type result) {
        if (callback.isDeclaredVoid() || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size() != 1
                || callback.getFirstParameterList().getParameters().size() != 1) return false;
        var input = callback.getFirstParameterList().getParameters().getFirst();
        return !input.isDefaulted() && !input.isSequenced() && input.getType().isExactly(element)
                && (callback.getType().isExactly(element) || callback.getType().isExactly(result));
    }

    static Projection lowerProjection(Tree.MethodDeclaration syntax) {
        var model = syntax.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var lowerer = new CheckedPredicateBody(syntax, new Parameter(INPUT, "source"), null);
        var iterable = owner.getType().getSupertype(lowerer.unit.getIterableDeclaration());
        var element = iterable.getTypeArgumentList().getFirst();
        var absent = iterable.getTypeArgumentList().getLast();
        var result = model.getTypeParameters().getFirst().getType();
        require(syntax.getSpecifierExpression().getExpression().getTerm() instanceof Tree.SequenceEnumeration listing
                && listing.getTypeModel().isExactly(model.getType())
                && model.getType().isExactly(lowerer.unit.getIterableDeclaration().appliedType(null, List.of(result, absent))),
                syntax, "a checked Iterable result comprehension");
        var listing = (Tree.SequenceEnumeration) syntax.getSpecifierExpression().getExpression().getTerm();
        var generator = CheckedProducerSyntax.from(listing);
        require(generator != null && generator.guard() == null, listing, "one unguarded checked generator");
        var source = generator.iterator().getSpecifierExpression().getExpression();
        require(source.getTerm() instanceof Tree.This && source.getTypeModel().isExactly(owner.getType()),
                source, "the checked Iterable receiver");
        var open = new RuntimeMemberCall(CURSOR, lowerer.expression(source), "iterator", List.of(), at(source));
        var cursor = new LocalRead(CURSOR, "source", at(generator.iterator()));
        var pull = new RuntimeMemberCall(Kind.ERASED, cursor, "next", List.of(), at(generator.generator()));
        var item = generatorElement(generator, element, result);
        lowerer.bindings.put(item, new Parameter(Kind.ERASED, "element"));
        var yielded = lowerer.expression(generator.yield().getExpression());
        var callbacks = model.getFirstParameterList().getParameters().stream()
                .map(formal -> lowerer.bindings.get(formal.getModel())).toList();
        return new Projection(element.getDeclaration().getName(), absent.getDeclaration().getName(),
                result.getDeclaration().getName(), callbacks, open, pull, finished(listing), yielded);
    }

    static Expr lowerProjectionSpecifier(Tree.MethodDeclaration syntax, Declaration captured) {
        var model = syntax.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var lowerer = new CheckedPredicateBody(syntax,
                new Parameter(new Reference("ceylon.language." + owner.getName()), "this"), captured);
        require(model.isActual() && model.getRefinedDeclaration() == lowerer.unit.getIterableDeclaration()
                .getDirectMember(model.getName(), null, false), syntax, "the checked Iterable refinement");
        var term = syntax.getSpecifierExpression().getExpression();
        require(term.getTypeModel().isExactly(model.getType()), term, "the checked refinement result");
        return lowerer.expression(term);
    }

    private Expr expression(Tree.Term term) {
        return switch (term) {
            case Tree.Expression wrapper -> expression(wrapper.getTerm());
            case Tree.This ignored -> read(receiver, term);
            case Tree.BaseMemberExpression member -> read(member);
            case Tree.InvocationExpression invocation -> invocation(invocation);
            default -> throw failure(term, "a checked receiver, binding or invocation");
        };
    }

    private Expr read(Tree.BaseMemberExpression member) {
        var declaration = member.getDeclaration();
        var binding = bindings.get(declaration);
        if (binding != null) return read(binding, member);
        if (declaration == unit.getNullValueDeclaration()) return new NullLiteral(at(member));
        throw failure(member, "a checked local or callback binding");
    }

    private static Expr read(Parameter parameter, Node site) {
        return new LocalRead(parameter.type(), parameter.binding(), at(site));
    }

    private Expr invocation(Tree.InvocationExpression call) {
        require(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression, call, "one resolved checked call");
        var primary = (Tree.StaticMemberOrTypeExpression) call.getPrimary();
        var target = primary.getDeclaration();
        if (target instanceof org.eclipse.ceylon.model.typechecker.model.Class constructor)
            return projectionConstructor(call, primary, constructor);
        require(target instanceof org.eclipse.ceylon.model.typechecker.model.Function && bindings.containsKey(target),
                call, "a bound checked callback");
        var function = (org.eclipse.ceylon.model.typechecker.model.Function) target;
        var arguments = CheckedArguments.written(call, function);
        require(arguments != null && arguments.size() == 1 && call.getTypeModel().isExactly(function.getType()),
                call, "one checked unary callback application");
        var argument = arguments.values().iterator().next();
        require(argument.getTypeModel().isSubtypeOf(function.getFirstParameterList().getParameters().getFirst().getType()),
                argument, "the checked callback argument type");
        return new RuntimeMemberCall(Kind.ERASED, read(bindings.get(target), call), "$call$",
                List.of(expression(argument)), at(call));
    }

    private Expr projectionConstructor(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression primary,
            org.eclipse.ceylon.model.typechecker.model.Class constructor) {
        var model = root.getDeclarationModel();
        var result = model.getTypeParameters().getFirst().getType();
        var applied = primary.getTarget().getTypeArgumentList();
        var arguments = CheckedArguments.written(call, constructor.getParameterList().getParameters());
        require(constructor == model.getType().getDeclaration() && applied.size() == 1
                && applied.getFirst().isExactly(result) && arguments != null && arguments.size() == 1
                && call.getTypeModel().isExactly(model.getType()), call, "the checked covariant result constructor");
        var owner = "ceylon.language." + constructor.getName();
        return new ConstructExpr(new Reference(owner), owner + "<>",
                List.of(read(resultDescriptor, call), expression(arguments.values().iterator().next())), at(call));
    }

    private static Expr finished(Node site) {
        return new RuntimeCall(FINISHED, LanguageRuntime.SINGLETON, "get_", List.of(), at(site));
    }

    private static Declaration generatorElement(CheckedProducerSyntax checked, Type input, Type output) {
        var declaration = checked.iterator().getVariable().getDeclarationModel();
        require(!declaration.isVariable() && declaration.getType().isExactly(input)
                && checked.yield().getExpression().getTypeModel().isExactly(output), checked.iterator(),
                "the checked generator and yielded element types");
        return declaration;
    }

    private static Location at(Node node) {
        var token = node.getToken();
        return new Location(node.getUnit().getFilename(), token.getLine(), token.getCharPositionInLine() + 1);
    }

    private static void require(boolean condition, Node node, String expected) {
        if (!condition) throw failure(node, expected);
    }

    private static IllegalStateException failure(Node source, String expected) {
        return new IllegalStateException(at(source) + ": expected " + expected + " in checked Iterable projection");
    }
}
