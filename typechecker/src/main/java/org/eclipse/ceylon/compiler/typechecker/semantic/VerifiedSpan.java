package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Checked source sites and dispatch identities for the pinned integer Span specialization. */
public record VerifiedSpan(CheckedUnit unit, CheckedUnit rangeUnit, Class range, Tree.ClassDefinition rangeSyntax,
                           Tree.ClassDefinition span, Tree.MethodDeclaration factory,
                           Declaration first, Declaration last, Declaration iterator,
                           Tree.SpecifierStatement increasing, Tree.AttributeDeclaration recursive,
                           Tree.MethodDeclaration step, Tree.MethodDeclaration open, Tree.ObjectExpression cursor,
                           Tree.AttributeDeclaration firstTime, Tree.AttributeDeclaration element,
                           Tree.MethodDefinition pull, Tree.StaticMemberOrTypeExpression offsetCheck,
                           VerifiedMeasure measure) {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Span.ceylon";
    static final List<VerifiedNativeNumbers.Pin> PINS = List.of(
            new VerifiedNativeNumbers.Pin("Range", 3251, "ccb24c4f45cb43bc1203a216d5844a6a7f0ddc835852223c3e51355cc842ff96"),
            new VerifiedNativeNumbers.Pin("Span", 13119, "fdd1e73d14ef18ea8cea3d82ea9147c66121ac8fb4861b6e12e3b400caac9998"),
            new VerifiedNativeNumbers.Pin("Measure", 7092, "268cfe12995881b941c458e1ab452dec90024e4edf1c4f13f1bda06e705728ac"),
            new VerifiedNativeNumbers.Pin("Enumerable", 3399, "8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb"));

    public boolean integerRange(Type type) {
        return integerApplication(type, range);
    }

    public static VerifiedSpan verifiedExport(VerifiedLanguageSourceSet.Result selection) {
        var units = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList();
        var source = selection.graph().unit("language/src/ceylon/language/Span.ceylon").unit();
        var module = source.compilationUnit().getUnit().getPackage().getModule();
        return verified(units, VerifiedNativeNumbers.verified(units, module));
    }

    private boolean integerApplication(Type type, Class declaration) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        return resolved.getDeclaration() == declaration && resolved.getVarianceOverrides().isEmpty()
                && resolved.getTypeArgumentList().size() == 1
                && resolved.getTypeArgumentList().getFirst().isExactly(range.getUnit().getIntegerType());
    }

    public boolean integerRangeOrEmpty(Type type) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        return resolved.isUnion() && resolved.getCaseTypes().size() == 2
                && resolved.getCaseTypes().stream().anyMatch(this::integerRange)
                && resolved.getCaseTypes().stream().anyMatch(caseType -> caseType.isExactly(range.getUnit().getEmptyType()));
    }

    /** Recognizes the checker's sealed-case expansion of Range after an Empty guard. */
    public boolean expandedIntegerRange(Type type) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        return resolved.isUnion() && resolved.getCaseTypes().size() == 2
                && resolved.getCaseTypes().stream().anyMatch(c -> integerApplication(c, span.getDeclarationModel()))
                && resolved.getCaseTypes().stream().anyMatch(c -> integerApplication(c, measure.owner().getDeclarationModel()));
    }

    public boolean iteratorSlot(Declaration declaration) {
        return declaration != null && refines(declaration, iterator);
    }

    public Declaration endpointSlot(Declaration declaration) {
        if (declaration == null) return null;
        var root = declaration.getRefinedDeclaration();
        if (root == first.getRefinedDeclaration()) return first;
        return root == last.getRefinedDeclaration() ? last : null;
    }

    public Tree.Statement spanBody(String name) {
        return member(span, name);
    }

    public static Node collectionSite(Tree.Statement body, String operation, int occurrence) {
        var sites = new ArrayList<Node>();
        body.visit(new Visitor() {
            @Override public void visit(Tree.StaticMemberOrTypeExpression node) {
                if (node.getDeclaration() != null && node.getDeclaration().getName().equals(operation)) sites.add(node);
                super.visit(node);
            }
            @Override public void visit(Tree.Throw node) {
                if (operation.equals("throw")) sites.add(node);
                super.visit(node);
            }
            @Override public void visit(Tree.Assertion node) {
                if (operation.equals("assert")) sites.add(node);
                super.visit(node);
            }
        });
        return sites.get(occurrence);
    }

    /** Identifies only the checked inherited slots exposed by the bounded integer Range. */
    public boolean collectionSlot(Declaration declaration) {
        if (declaration == null || !List.of("size", "get", "getFromFirst", "reversed",
                "span", "spanFrom", "spanTo", "measure").contains(declaration.getName())) return false;
        var inherited = range.getMember(declaration.getName(), null, false);
        return inherited != null && refines(declaration, inherited);
    }

    static VerifiedSpan verified(List<CheckedUnit> units, VerifiedNativeNumbers numbers) {
        var source = units.stream().filter(u -> VerifiedLanguageSourceSet.matchesSource(u, SOURCE)).findFirst().orElseThrow();
        var declarations = source.compilationUnit().getDeclarations();
        require(declarations.size() == 2);
        var span = (Tree.ClassDefinition) declarations.getFirst();
        var factory = (Tree.MethodDeclaration) declarations.getLast();
        var unit = span.getUnit();
        var range = unit.getRangeDeclaration();
        var rangeUnit = units.stream().filter(u -> u.compilationUnit().getUnit() == range.getUnit()).findFirst().orElseThrow();
        var rangeSyntax = (Tree.ClassDefinition) rangeUnit.compilationUnit().getDeclarations().stream()
                .filter(d -> d.getDeclarationModel() == range).findFirst().orElseThrow();
        var model = span.getDeclarationModel();
        var elementType = model.getTypeParameters().getFirst().getType();
        require(range.isSealed() && model.isFinal() && model.getExtendedType().isExactly(unit.getSpanType(elementType)));
        require(factory.getDeclarationModel() == unit.getLanguageModuleDeclaration("span")
                && factory.getDeclarationModel().getType().isExactly(unit.getSpanType(factory.getDeclarationModel().getTypeParameters().getFirst().getType())));
        var construction = (Tree.InvocationExpression) factory.getSpecifierExpression().getExpression().getTerm();
        require(construction.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == model);
        var arguments = construction.getPositionalArgumentList().getPositionalArguments();
        var parameters = factory.getDeclarationModel().getFirstParameterList().getParameters();
        require(arguments.size() == 2 && parameters.size() == 2);
        for (int i = 0; i < arguments.size(); i++) {
            require(((Tree.ListedArgument) arguments.get(i)).getExpression().getTerm() instanceof Tree.BaseMemberExpression argument
                    && argument.getDeclaration() == parameters.get(i).getModel());
        }

        var first = range.getMember("first", null, false);
        var last = range.getMember("last", null, false);
        var iterator = unit.getIterableDeclaration().getDirectMember("iterator", null, false);
        var spanFirst = model.getDirectMember("first", null, false);
        var spanLast = model.getDirectMember("last", null, false);
        var endpoints = model.getParameterList().getParameters();
        require(endpoints.size() == 2 && endpoints.getFirst().getModel() == spanFirst && endpoints.getLast().getModel() == spanLast);
        require(refines(spanFirst, first) && refines(spanLast, last));
        var increasing = (Tree.SpecifierStatement) member(span, "increasing");
        var recursive = (Tree.AttributeDeclaration) member(span, "recursive");
        var step = (Tree.MethodDeclaration) member(span, "next");
        var open = (Tree.MethodDeclaration) member(span, "iterator");
        require(refines(open.getDeclarationModel(), iterator)
                && open.getDeclarationModel().getType().isExactly(unit.getIteratorType(elementType)));
        var cursor = (Tree.ObjectExpression) open.getSpecifierExpression().getExpression().getTerm();
        require(cursor.getAnonymousClass().getType().getSupertype(unit.getIteratorDeclaration()).isExactly(unit.getIteratorType(elementType)));
        var state = cursor.getClassBody().getStatements();
        require(state.size() == 4);
        var firstTime = (Tree.AttributeDeclaration) state.getFirst();
        var element = (Tree.AttributeDeclaration) state.get(1);
        var pull = (Tree.MethodDefinition) state.get(2);
        require(firstTime.getDeclarationModel().isVariable() && element.getDeclarationModel().isVariable()
                && refines(pull.getDeclarationModel(), unit.getIteratorDeclaration().getDirectMember("next", null, false)));

        var enumerable = unit.getEnumerableDeclaration();
        var offsetSign = enumerable.getDirectMember("offsetSign", null, false);
        var offset = enumerable.getDirectMember("offset", null, false);
        var successor = enumerable.getDirectMember("successor", null, false);
        var predecessor = enumerable.getDirectMember("predecessor", null, false);
        require(reads(increasing, offsetSign) && reads(recursive, offsetSign) && reads(recursive, successor)
                && reads(recursive, predecessor) && reads(step, successor) && reads(step, predecessor)
                && reads(element, spanFirst) && reads(pull, step.getDeclarationModel())
                && reads(pull, unit.getLanguageModuleDeclaration("finished")));
        var offsetCheck = reference(pull, offset);
        require(offsetCheck instanceof Tree.QualifiedMemberExpression);
        for (var slot : List.of(offsetSign, offset, successor, predecessor)) {
            var nativeMember = numbers.integer().getDirectMember(slot.getName(), null, false);
            require(nativeMember.isNative() && refines(nativeMember, slot));
        }
        return new VerifiedSpan(source, rangeUnit, range, rangeSyntax, span, factory, first, last, iterator,
                increasing, recursive, step, open, cursor, firstTime, element, pull, offsetCheck,
                VerifiedMeasure.verified(units, numbers, first, last, iterator));
    }

    static Tree.Statement member(Tree.ClassDefinition type, String name) {
        var declaration = type.getDeclarationModel().getDirectMember(name, null, false);
        return type.getClassBody().getStatements().stream().filter(s -> s instanceof Tree.Declaration d
                && d.getDeclarationModel() == declaration || s instanceof Tree.SpecifierStatement spec
                && spec.getDeclaration() == declaration).findFirst().orElseThrow();
    }

    static boolean refines(Declaration member, Declaration slot) {
        return member == slot || member.isActual() && member.getRefinedDeclaration() == slot.getRefinedDeclaration();
    }

    private static boolean reads(Tree.Statement body, Declaration declaration) {
        return reference(body, declaration) != null;
    }

    static Tree.StaticMemberOrTypeExpression reference(Tree.Statement body, Declaration declaration) {
        Tree.StaticMemberOrTypeExpression[] found = {null};
        body.visit(new Visitor() {
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                if (member.getDeclaration() == declaration) found[0] = member;
                super.visit(member);
            }
        });
        return found[0];
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected checked Span declaration or body");
    }
}
