package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StreamProtocolTest {
    private static VerifiedStreamChain checkedChain(TypecheckResult checked) {
        var iterable = checked.executableStreamUnits().getLast();
        var declaration = iterable.declaration().getDirectMember("chain", null, false);
        var syntax = (Tree.MethodDeclaration) iterable.syntax().getInterfaceBody().getStatements().stream()
                .filter(statement -> VerifiedSequences.declaration(statement) == declaration).findFirst().orElseThrow();
        var sequences = checked.executableSequences();
        var empty = sequences.empty();
        var refinement = empty.declaration().getDirectMember("chain", null, false);
        var emptySyntax = (Tree.MethodDeclaration) ((Tree.InterfaceDefinition) empty.syntax())
                .getInterfaceBody().getStatements().stream()
                .filter(statement -> VerifiedSequences.declaration(statement) == refinement).findFirst().orElseThrow();
        VerifiedStreamChain.verifyEmpty(emptySyntax, iterable.declaration());
        VerifiedStreamChain.verifyPredicateRefinements(iterable.declaration(), empty, sequences.arraySequence(),
                checked.executableArray());
        return VerifiedStreamChain.verify(iterable.unit(), syntax, iterable.declaration(), iterable.classSources());
    }

    @Test void forPairCarriesTheCheckedTypeOfEachPositionalBinding() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("for-pair.ceylon", "", """
                shared void run() {
                    for ([label,n] in zipPairs({"a"}, {1})) { print(label); print(n); }
                    {Integer?*} numbers = {null,2};
                    for ([head,tip] in numbers.paired) { print(head); print(tip); }
                }
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var loops = ((Tree.MethodDefinition) tree.getDeclarations().getFirst()).getBlock().getStatements()
                .stream().filter(Tree.ForStatement.class::isInstance).map(Tree.ForStatement.class::cast).toList();
        var nullable = unit.getOptionalType(unit.getIntegerType());
        var expected = List.of(List.of(unit.getStringType(), unit.getIntegerType()), List.of(nullable, nullable));
        assertEquals(expected.size(), loops.size());
        for (int index = 0; index < loops.size(); index++) {
            var iterator = (Tree.PatternIterator) loops.get(index).getForClause().getForIterator();
            var pattern = (Tree.TuplePattern) iterator.getPattern();
            var positions = pattern.getPatterns().stream().map(Tree.VariablePattern.class::cast)
                    .map(Tree.VariablePattern::getVariable).map(Tree.Variable::getDeclarationModel).toList();
            assertEquals(2, positions.size());
            for (int position = 0; position < positions.size(); position++) {
                assertFalse(positions.get(position).isVariable());
                assertTrue(positions.get(position).getType().isExactly(expected.get(index).get(position)));
            }
        }
    }

    @Test void iterablePairedChecksTwoExactPositionsAndPossiblyEmptyResults() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("adjacent.ceylon", "", """
                {[Integer,Integer]*} integers({Integer+} input) => input.paired;
                {[Integer?,Integer?]*} nullable({Integer?*} input) => input.paired;
                [] canonical() => empty.paired;
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var iterable = checked.executableStreamUnits().getLast().paired();
        var empty = checked.executableSequences().emptyPaired();
        for (int index = 0; index < tree.getDeclarations().size(); index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var access = (Tree.QualifiedMemberExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertSame(index == 2 ? empty.getDeclarationModel() : iterable.root(), access.getDeclaration());
            assertTrue(access.getTypeModel().isExactly(method.getType().getTypeModel()));
            if (index == 2) continue;
            var arguments = access.getTypeModel().getTypeArgumentList();
            var slot = index == 0 ? unit.getIntegerType() : unit.getOptionalType(unit.getIntegerType());
            assertEquals(List.of(slot, slot), unit.getTupleElementTypes(arguments.getFirst()));
            assertTrue(arguments.getLast().isExactly(unit.getNullType()));
        }
        var falsePromise = CeylonTypechecker.check(List.of(new SourceUnit("false-promise.ceylon", "", """
                {[Integer,Integer]+} bad({Integer+} input) => input.paired;
                """)));
        assertFalse(falsePromise.successful());
    }

    @Test void zipPairsKeepsTheCheckedPairAndAbsenceTypes() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("zip-shape.ceylon", "", """
                {[String,Integer]+} exact({String+} left, {Integer+} right) => zipPairs(left, right);
                {[String,Integer]*} maybe({String*} left, {Integer+} right) => zipPairs(left, right);
                {[Integer,Integer]+} numbers({Integer+} left, {Integer+} right) => zipPairs(left, right);
                {<String->Integer>+} records({String+} keys, {Integer+} items) => zipEntries(keys, items);
                {<String->Integer>*} maybeKeys({String*} keys, {Integer+} items) => zipEntries(keys, items);
                {<String->Integer>*} maybeItems({String+} keys, {Integer*} items) => zipEntries(keys, items);
                {<String->Integer>*} maybeBoth({String*} keys, {Integer*} items) => zipEntries(keys, items);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        for (int index = 0; index < tree.getDeclarations().size(); index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(call.getTypeModel().isExactly(method.getType().getTypeModel()));
            var iterable = call.getTypeModel().getSupertype(unit.getIterableDeclaration()).getTypeArgumentList();
            if (index < 3) {
                assertEquals(List.of(index == 2 ? unit.getIntegerType() : unit.getStringType(), unit.getIntegerType()),
                        unit.getTupleElementTypes(iterable.getFirst()));
            } else {
                assertTrue(iterable.getFirst().isExactly(unit.getEntryType(unit.getStringType(), unit.getIntegerType())));
            }
            assertTrue(iterable.getLast().isExactly(index == 1 || index >= 4 ? unit.getNullType() : unit.getNothingType()));
        }
    }

    @Test void fixedPairStreamTraversalKeepsTheOrderedPositionTypes() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("fixed-pair-stream.ceylon", "", """
                {[String,Integer]+} forward({[String,Integer]+} pairs) => pairs;
                shared void run() {
                    for (pair in forward({["a",1],["b",2]})) {
                        let ([word,n] = pair);
                        print(word); print(n);
                    }
                }
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var method = (Tree.MethodDefinition) checked.units().getFirst().compilationUnit().getDeclarations().getLast();
        var loop = (Tree.ForStatement) method.getBlock().getStatements().getFirst();
        var clause = loop.getForClause();
        var iterator = (Tree.ValueIterator) clause.getForIterator();
        var unit = method.getUnit();
        assertEquals(List.of(unit.getStringType(), unit.getIntegerType()),
                unit.getTupleElementTypes(iterator.getVariable().getDeclarationModel().getType()));
        var let = (Tree.LetStatement) clause.getBlock().getStatements().getFirst();
        var tuple = (Tree.TuplePattern) ((Tree.Destructure) let.getVariables().getFirst()).getPattern();
        assertEquals(List.of(unit.getStringType(), unit.getIntegerType()), tuple.getPatterns().stream()
                .map(pattern -> ((Tree.VariablePattern) pattern).getVariable().getDeclarationModel().getType()).toList());
    }

    @Test void mapPairsChecksTheUnionOfBothInputAbsences() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("map-absence.ceylon", "", """
                {Integer+} both({Integer+} left, {Integer+} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                {Integer*} leftMaybe({Integer*} left, {Integer+} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                {Integer*} rightMaybe({Integer+} left, {Integer*} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                {Integer*} bothMaybe({Integer*} left, {Integer*} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var absence = List.of(List.of(true, true), List.of(false, true), List.of(true, false), List.of(false, false));
        for (int index = 0; index < absence.size(); index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            var target = (Tree.BaseMemberExpression) call.getPrimary();
            var types = target.getTarget().getTypeArgumentList();
            for (int side = 0; side < 2; side++)
                assertTrue(types.get(side + 3).isExactly(absence.get(index).get(side) ? unit.getNothingType() : unit.getNullType()));
            assertTrue(call.getTypeModel().isExactly(index == 0 ? unit.getNonemptyIterableType(unit.getIntegerType())
                    : unit.getIterableType(unit.getIntegerType())));
        }
        var rejected = CeylonTypechecker.check(List.of(new SourceUnit("false-absence.ceylon", "", """
                {Integer+} leftMaybe({Integer*} left, {Integer+} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                {Integer+} rightMaybe({Integer+} left, {Integer*} right) => mapPairs(left, right, (Integer x, Integer y) => x+y);
                """)));
        assertFalse(rejected.successful(), rejected.diagnostics().toString());
        assertEquals(List.of(1, 2), rejected.diagnostics().stream()
                .filter(d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.column() > 0)
                .map(Diagnostic::line).toList(), rejected.diagnostics().toString());
    }

    @Test void orderedCursorConditionBindingsStayInTheirSuccessBlock() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("ordered-scope.ceylon", "", """
                void pair(Iterator<Integer> left, Iterator<Integer> right) {
                    if (!is Finished x = left.next(), !is Finished y = right.next()) {
                        print(x + y);
                    } else { print(y); }
                    while (!is Finished a = left.next(), !is Finished b = right.next()) {
                        print(a + b);
                    }
                    print(a);
                }
                """)));
        assertFalse(checked.successful(), checked.diagnostics().toString());
        assertEquals(List.of(4, 8), checked.diagnostics().stream()
                .filter(d -> d.origin() == Diagnostic.Origin.SEMANTIC)
                .map(Diagnostic::line).toList(), checked.diagnostics().toString());
    }

    @Test void immutableTupleLetKeepsCheckedPositionTypes() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-let.ceylon", "", """
                shared void run() {
                    let ([number,word] = [7,"tag"]);
                    let ([maybe,items] = [null,{1,2}.sequence()]);
                    print(number); print(word); print(maybe); print(items.first);
                }
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var method = (Tree.MethodDefinition) checked.units().getFirst().compilationUnit().getDeclarations().getFirst();
        var unit = method.getUnit();
        var first = (Tree.LetStatement) method.getBlock().getStatements().getFirst();
        var destructure = (Tree.Destructure) first.getVariables().getFirst();
        var pattern = (Tree.TuplePattern) destructure.getPattern();
        assertTrue(((Tree.VariablePattern) pattern.getPatterns().getFirst()).getVariable()
                .getDeclarationModel().getType().isExactly(unit.getIntegerType()));
        assertTrue(((Tree.VariablePattern) pattern.getPatterns().getLast()).getVariable()
                .getDeclarationModel().getType().isExactly(unit.getStringType()));
    }

    @Test void tupleSliceKeepsTheTaggedSequencePairType() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-split.ceylon", "", """
                <String|Integer>[][2] split([String,Integer,Integer] xs) => xs.slice(1);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var method = (Tree.MethodDeclaration) checked.units().getFirst().compilationUnit().getDeclarations().getFirst();
        var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
        assertTrue(call.getTypeModel().isExactly(method.getType().getTypeModel()));
        var split = checked.executableSequences().split();
        assertSame(split.sequence().getDeclarationModel(), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
    }

    @Test void variadicTupleMeasureKeepsItsSequentialResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-open-measure.ceylon", "", """
                Integer?[] bracket([Integer,Integer?+] xs, Integer from, Integer length) => xs[from:length];
                Integer?[] direct([Integer,Integer?+] xs, Integer from, Integer length) => xs.measure(from,length);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        for (var declaration : declarations) {
            var method = (Tree.MethodDeclaration) declaration;
            var result = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(method.getType().getTypeModel()));
        }
        var direct = (Tree.MethodDeclaration) declarations.getLast();
        var call = (Tree.InvocationExpression) direct.getSpecifierExpression().getExpression().getTerm();
        assertSame(checked.executableSequences().tupleMeasure(), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
    }

    @Test void variadicTupleSuffixKeepsItsNonemptyTerminalType() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-open-span.ceylon", "", """
                [Integer+] suffix([Integer,Integer,Integer+] xs) => xs[2...];
                [Integer,Integer+] crossing([Integer,Integer,Integer+] xs) => xs[1...];
                Integer?[] direct([Integer?,Integer,Integer+] xs) => xs.spanFrom(2);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        for (var declaration : declarations) {
            var method = (Tree.MethodDeclaration) declaration;
            var result = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(method.getType().getTypeModel()));
        }
    }

    @Test void tupleReversedResolvesToTheOriginalSequenceDefault() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-reversed.ceylon", "", """
                [Integer?+] reverse([Integer,Integer?*] xs) => xs.reversed;
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var method = (Tree.MethodDeclaration) checked.units().getFirst().compilationUnit().getDeclarations().getFirst();
        var member = (Tree.QualifiedMemberExpression) method.getSpecifierExpression().getExpression().getTerm();
        var reversal = checked.executableSequences().reversal();
        assertSame(reversal.sequenceReverse(), member.getDeclaration());
        assertSame(reversal.slot().getRefinedDeclaration(), reversal.sequenceReverse().getRefinedDeclaration());
        assertTrue(member.getTypeModel().isExactly(method.getType().getTypeModel()));
    }

    @Test void closedTupleMeasureUsesTheNativeSlotAndWidenedResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-measure.ceylon", "", """
                Integer?[] bracket([Integer?,Integer,Integer] xs, Integer start, Integer count) => xs[start:count];
                Integer?[] direct([Integer?,Integer,Integer] xs) => xs.measure(0,2);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        var bracket = (Tree.MethodDeclaration) declarations.getFirst();
        var index = (Tree.IndexExpression) bracket.getSpecifierExpression().getExpression().getTerm();
        assertTrue(index.getTypeModel().isExactly(bracket.getType().getTypeModel()));
        var direct = (Tree.MethodDeclaration) declarations.getLast();
        var call = (Tree.InvocationExpression) direct.getSpecifierExpression().getExpression().getTerm();
        assertTrue(call.getTypeModel().isExactly(direct.getType().getTypeModel()));
        var sequences = checked.executableSequences();
        assertSame(sequences.tupleMeasure(), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
        assertSame(sequences.measure().root(), sequences.tupleMeasure().getRefinedDeclaration());
        assertTrue(sequences.tupleMeasure().isNative());
    }

    @Test void onlyLiteralTupleSuffixBracketsRefinePositions() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-directional.ceylon", "", """
                [Integer,Integer] literal([String,Integer,Integer] xs) => xs[1...];
                [] beyond([String,Integer,Integer] xs) => xs[2147483648...];
                <String|Integer>[] dynamicCut([String,Integer,Integer] xs, Integer low) => xs[low...];
                <String|Integer>[] directFrom([String,Integer,Integer] xs) => xs.spanFrom(1);
                <String|Integer>[] bracketTo([String,Integer,Integer] xs) => xs[...1];
                <String|Integer>[] directTo([String,Integer,Integer] xs) => xs.spanTo(1);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        for (var declaration : declarations) {
            var method = (Tree.MethodDeclaration) declaration;
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(method.getType().getTypeModel()), method.getDeclarationModel().getName());
        }
        var from = (Tree.MethodDeclaration) declarations.get(3);
        var to = (Tree.MethodDeclaration) declarations.getLast();
        for (var method : List.of(from, to)) {
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            var slot = (Tree.QualifiedMemberExpression) call.getPrimary();
            var nativeMember = method == from ? sequences.tupleSpanFrom() : sequences.tupleSpanTo();
            assertSame(nativeMember, slot.getDeclaration());
            assertTrue(nativeMember.isNative());
            assertSame((method == from ? sequences.spanFrom() : sequences.spanTo()).root(), nativeMember.getRefinedDeclaration());
        }
    }

    @Test void inclusiveTupleSpansKeepTheCheckedSequentialResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tuple-span.ceylon", "", """
                <String|Integer>[] bracket([String,Integer,Integer] xs, Integer low, Integer high) => xs[low..high];
                Integer?[] direct([Integer?,Integer,Integer] xs, Integer low, Integer high) => xs.span(low,high);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var seq = checked.executableSequences();
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        var bracket = (Tree.MethodDeclaration) declarations.getFirst();
        var direct = (Tree.MethodDeclaration) declarations.getLast();
        var index = (Tree.IndexExpression) bracket.getSpecifierExpression().getExpression().getTerm();
        assertTrue(index.getTypeModel().isExactly(bracket.getType().getTypeModel()));
        var call = (Tree.InvocationExpression) direct.getSpecifierExpression().getExpression().getTerm();
        assertTrue(call.getTypeModel().isExactly(direct.getType().getTypeModel()));
        assertSame(seq.tupleSpan(), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
        assertSame(seq.span().root(), seq.tupleSpan().getRefinedDeclaration());
        assertTrue(seq.tupleSpan().isNative());
    }

    @Test void joinedSplitBindsTheCapturesAndLexicalDefault() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("joined-split.ceylon", "", """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[][2] exact([Integer+] a, [Integer+] b) => a.append(b).slice(a.size);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var joins = sequences.joins();
        var split = joins.split();
        assertSame(sequences.split().root(), split.method().getDeclaration().getRefinedDeclaration());
        var condition = (Tree.BooleanCondition) split.choice().getIfClause().getConditionList().getConditions().getFirst();
        var equal = (Tree.EqualOp) condition.getExpression().getTerm();
        var size = (Tree.QualifiedMemberExpression) equal.getRightTerm();
        assertSame(joins.firstCapture(), ((Tree.BaseMemberExpression) size.getPrimary()).getDeclaration());
        var arguments = split.pair().getSequencedArgument().getPositionalArguments();
        var captures = List.of(joins.firstCapture(), joins.secondCapture());
        for (int index = 0; index < captures.size(); index++) {
            var term = ((Tree.ListedArgument) arguments.get(index)).getExpression().getTerm();
            assertSame(captures.get(index), ((Tree.BaseMemberExpression) term).getDeclaration());
        }
        var lexical = (Tree.QualifiedMemberExpression) split.fallback().getPrimary();
        assertInstanceOf(Tree.Super.class, lexical.getPrimary());
        assertSame(sequences.split().sequence().getDeclarationModel(), lexical.getDeclaration());
    }

    @Test void sequenceSplitBindsListRefinementsAndExactResults() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("slice.ceylon", "", """
                List<Integer>[2] list(List<Integer> xs) => xs.slice(0);
                Integer[][2] widened(Integer[] xs) => xs.slice(0);
                Integer[][2] exactSequence([Integer+] xs) => xs.slice(0);
                [][2] emptyOnly() => [].slice(0);
                Integer?[][2] nullable(Integer?[] xs) => xs.slice(0);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var split = checked.executableSequences().split();
        var slots = List.of(split.root(), split.sequential(), split.sequence().getDeclarationModel(),
                split.empty().getDeclarationModel(), split.sequential());
        var declarations = checked.units().getFirst().compilationUnit().getDeclarations();
        for (int index = 0; index < slots.size(); index++) {
            var method = (Tree.MethodDeclaration) declarations.get(index);
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertSame(slots.get(index), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
            assertSame(split.root(), slots.get(index).getRefinedDeclaration());
            assertTrue(call.getTypeModel().isExactly(method.getType().getTypeModel()));
        }
    }

    @Test void sequencePairSpellingsRetainCheckedPositions() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("pairs.ceylon", "", """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                Integer[] first([Integer[],Integer[]] pair) => pair.first;
                Integer[] atZero(Integer[][2] pair) => pair[0];
                Integer[] tail(Integer[][2] pair) => pair[1];
                [Integer+] exactHead([Integer+] left) {
                    value pair = [left,[]];
                    [] emptyPosition = pair[1];
                    return pair.first;
                }
                [][2] exactEmpty() => [[],[]];
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var declarations = tree.getDeclarations();
        var boxes = (Tree.MethodDeclaration) declarations.getFirst();
        var first = (Tree.MethodDeclaration) declarations.get(1);
        var spacedPair = first.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getType();
        assertTrue(boxes.getType().getTypeModel().isExactly(spacedPair));
        var sequential = unit.getSequentialType(unit.getIntegerType());
        for (var declaration : declarations.subList(1, 4)) {
            var result = ((Tree.MethodDeclaration) declaration).getSpecifierExpression().getExpression().getTypeModel();
            assertTrue(result.isExactly(sequential));
        }
        var exact = (Tree.MethodDefinition) declarations.get(4);
        var empty = (Tree.AttributeDeclaration) exact.getBlock().getStatements().get(1);
        assertTrue(empty.getSpecifierOrInitializerExpression().getExpression().getTypeModel().isExactly(unit.getEmptyType()));
        var head = (Tree.Return) exact.getBlock().getStatements().getLast();
        assertTrue(head.getExpression().getTypeModel().isExactly(unit.getSequenceType(unit.getIntegerType())));
    }

    @Test void nativeTupleAppendRetainsItsHeadAndWidenedTail() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("append.ceylon", "", """
                [String,<String|Integer>*] exact([String,Integer*] tuple, Integer[] values) => tuple.append(values);
                [Integer+] widened([Integer+] items, Integer[] values) => items.append(values);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var joins = checked.executableSequences().joins();
        var exact = (Tree.MethodDeclaration) tree.getDeclarations().getFirst();
        var result = (Tree.InvocationExpression) exact.getSpecifierExpression().getExpression().getTerm();
        assertSame(joins.tupleAppend(), ((Tree.QualifiedMemberExpression) result.getPrimary()).getDeclaration());
        var arguments = result.getTypeModel().getTypeArgumentList();
        assertTrue(arguments.get(1).isExactly(unit.getStringType()));
        var union = ModelUtil.unionType(unit.getStringType(), unit.getIntegerType(), unit);
        assertTrue(arguments.getLast().isExactly(unit.getSequentialType(union)));
        var widened = (Tree.MethodDeclaration) tree.getDeclarations().getLast();
        var invocation = (Tree.InvocationExpression) widened.getSpecifierExpression().getExpression().getTerm();
        assertSame(joins.append().sequence().getDeclarationModel(), ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getDeclaration());
        assertTrue(invocation.getTypeModel().isExactly(unit.getSequenceType(unit.getIntegerType())));
    }

    @Test void sequenceJoinsRetainCheckedSlotsAndResults() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("joins.ceylon", "", """
                [Integer+] required([Integer+] a, Integer[] b) => a.append(b);
                Integer[] possible(Integer[] a, Integer[] b) => a.prepend(b);
                Integer?[] identity(Integer?[] b) => [].append(b);
                [Integer?+] nullable([Integer?+] a, Integer?[] b) => a.prepend(b);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var joins = checked.executableSequences().joins();
        var slots = List.of(joins.append().sequence().getDeclarationModel(), joins.prepend().root(),
                joins.append().empty().getDeclarationModel(), joins.prepend().sequence().getDeclarationModel());
        for (int index = 0; index < slots.size(); index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var invocation = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertSame(slots.get(index), ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getDeclaration());
            var element = index < 2 ? unit.getIntegerType() : unit.getOptionalType(unit.getIntegerType());
            var expected = index == 0 || index == 3 ? unit.getSequenceType(element) : unit.getSequentialType(element);
            assertTrue(invocation.getTypeModel().isExactly(expected), invocation.getTypeModel().asString());
        }
        assertEquals("JoinedSequence", joins.joined().getDeclarationModel().getName());
        assertSame(checkedChain(checked).cursor().owner().getDeclarationModel(),
                ((Tree.BaseTypeExpression) ((Tree.InvocationExpression) joins.iterator().getSpecifierExpression()
                        .getExpression().getTerm()).getPrimary()).getDeclaration());
    }

    @Test void joinedSequenceViewsRetainCheckedDefaultsAndEmptyRefinements() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("join-views.ceylon", "", """
                Integer?[] cut([Integer?+] xs, Integer from, Integer to) => xs.sublist(from,to);
                Integer?[] widenedCut(Integer?[] xs, Integer from, Integer to) => xs.sublist(from,to);
                [] emptyCut([] xs, Integer from, Integer to) => xs.sublist(from,to);
                [Integer?+] reverse([Integer?+] xs) => xs.reversed;
                Integer?[] widenedReverse(Integer?[] xs) => xs.reversed;
                [] emptyReverse([] xs) => xs.reversed;
                Array<Integer?> copy([Integer?+] xs) => Array(xs.sublist(0,1).reversed);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var joins = checked.executableSequences().joins();
        var views = joins.views();
        var sublist = views.sublist();
        var targets = List.of(sublist.sequence(), sublist.sequential(), sublist.empty(),
                views.sequenceReversed(), views.reversed(), views.emptyReversed());
        var element = unit.getOptionalType(unit.getIntegerType());
        var expectedTypes = List.of(unit.getSequentialType(element), unit.getSequentialType(element), unit.getEmptyType(),
                unit.getSequenceType(element), unit.getSequentialType(element), unit.getEmptyType());
        var methods = tree.getDeclarations().stream().map(Tree.MethodDeclaration.class::cast).toList();
        for (int i = 0; i < targets.size(); i++) {
            var result = methods.get(i).getSpecifierExpression().getExpression().getTerm();
            var member = result instanceof Tree.InvocationExpression call ? call.getPrimary() : result;
            assertSame(targets.get(i), ((Tree.QualifiedMemberExpression) member).getDeclaration());
            assertTrue(result.getTypeModel().isExactly(expectedTypes.get(i)), result.getTypeModel().asString());
        }
        var physical = joins.joined().getDeclarationModel();
        assertSame(sublist.sequence(), physical.getMember("sublist", null, false));
        assertSame(views.sequenceReversed(), physical.getMember("reversed", null, false));
        var copy = (Tree.InvocationExpression) methods.getLast().getSpecifierExpression().getExpression().getTerm();
        assertSame(checked.executableArray().declaration(), ((Tree.BaseTypeExpression) copy.getPrimary()).getDeclaration());
        assertTrue(copy.getTypeModel().getTypeArgumentList().getFirst().isExactly(element));
    }


    @Test void joinedSequenceSpanBindsBothBoundsAndLexicalFallback() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("join-span.ceylon", "", """
                Integer?[] index([Integer?+] xs, Integer from, Integer to) => xs[from..to];
                Integer?[] direct(Integer?[] xs, Integer from, Integer to) => xs.span(from,to);
                [] empty([] xs, Integer from, Integer to) => xs.span(from,to);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var sequences = checked.executableSequences();
        var joined = sequences.joins().span();
        var expression = ((Tree.MethodDeclaration) tree.getDeclarations().getFirst()).getSpecifierExpression().getExpression().getTerm();
        var bounds = (Tree.ElementRange) ((Tree.IndexExpression) expression).getElementOrRange();
        assertTrue(bounds.getLowerBound().getTypeModel().isExactly(unit.getIntegerType()));
        assertTrue(bounds.getUpperBound().getTypeModel().isExactly(unit.getIntegerType()));
        assertNull(bounds.getLength());
        assertTrue(expression.getTypeModel().isExactly(unit.getSequentialType(unit.getOptionalType(unit.getIntegerType()))));
        for (int i = 1; i < tree.getDeclarations().size(); i++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var invocation = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            var selected = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            assertSame(sequences.span().root(), selected.getDeclaration().getRefinedDeclaration());
            if (i == 2) {
                assertSame(sequences.span().empty(), selected.getDeclaration());
                assertTrue(invocation.getTypeModel().isExactly(unit.getEmptyType()));
            }
        }
        var lexical = (Tree.QualifiedMemberExpression) joined.fallback().getPrimary();
        assertInstanceOf(Tree.Super.class, lexical.getPrimary());
        assertSame(sequences.spanBody().method().getDeclarationModel(), lexical.getDeclaration());
        assertSame(sequences.span().root(), joined.method().getDeclarationModel().getRefinedDeclaration());
        for (var copy : sequences.spanBody().copies()) {
            assertSame(sequences.arraySequence().declaration(), ((Tree.BaseTypeExpression) copy.wrap().getPrimary()).getDeclaration());
            assertSame(checked.executableArray().declaration(), ((Tree.BaseTypeExpression) copy.array().getPrimary()).getDeclaration());
        }
    }


    @Test void joinedDirectionalSlicesBindTheCheckedDefaults() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("joined-directional.ceylon", "", """
                Integer?[] prefix(Integer?[] xs, Integer to) => xs[...to];
                Integer?[] suffix(Integer?[] xs, Integer from) => xs[from...];
                Integer?[] measure(Integer?[] xs, Integer from, Integer length) => xs[from:length];
                Integer?[] directPrefix(Integer?[] xs, Integer to) => xs.spanTo(to);
                Integer?[] directSuffix(Integer?[] xs, Integer from) => xs.spanFrom(from);
                Integer?[] directMeasure(Integer?[] xs, Integer from, Integer length) => xs.measure(from,length);
                [] empty([] xs) => xs.measure(0,1);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sources = checked.units().getFirst().compilationUnit();
        var unit = sources.getUnit();
        var sequences = checked.executableSequences();
        var slots = List.of(sequences.spanTo(), sequences.spanFrom(), sequences.measure());
        var expected = unit.getSequentialType(unit.getOptionalType(unit.getIntegerType()));
        var methods = sources.getDeclarations().stream().map(Tree.MethodDeclaration.class::cast).toList();
        var overrides = sequences.joins().span().directional();
        for (int i = 0; i < slots.size(); i++) {
            var indexed = (Tree.IndexExpression) methods.get(i).getSpecifierExpression().getExpression().getTerm();
            var range = (Tree.ElementRange) indexed.getElementOrRange();
            assertEquals(i != 0, range.getLowerBound() != null);
            assertEquals(i == 0, range.getUpperBound() != null);
            assertEquals(i == 2, range.getLength() != null);
            assertTrue(indexed.getTypeModel().isExactly(expected));
            var direct = (Tree.InvocationExpression) methods.get(i + 3).getSpecifierExpression().getExpression().getTerm();
            var selected = (Tree.QualifiedMemberExpression) direct.getPrimary();
            assertSame(slots.get(i).root(), selected.getDeclaration().getRefinedDeclaration());
            assertTrue(direct.getTypeModel().isExactly(expected));
            var verified = overrides.get(i);
            assertSame(slots.get(i), verified.slot());
            assertSame(slots.get(i).root(), VerifiedSequences.declaration(verified.body()).getRefinedDeclaration());
            var fallback = (Tree.QualifiedMemberExpression) verified.fallback().getPrimary();
            assertInstanceOf(Tree.Super.class, fallback.getPrimary());
            assertSame(slots.get(i).sequence(), fallback.getDeclaration());
        }
        var empty = (Tree.InvocationExpression) methods.getLast().getSpecifierExpression().getExpression().getTerm();
        assertSame(sequences.measure().empty(), ((Tree.QualifiedMemberExpression) empty.getPrimary()).getDeclaration());
        assertTrue(empty.getTypeModel().isExactly(unit.getEmptyType()));
    }


    @Test void chainRetainsCheckedAbsenceAndEmptyRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("chain.ceylon", "", """
                {Integer?*} maybe({Integer?*} a, {Integer?*} b) => a.chain(b);
                {Integer?+} left({Integer?+} a, {Integer?*} b) => a.chain(b);
                {Integer+} right({Integer*} a, {Integer+} b) => a.chain(b);
                {Integer+} identity({Integer+} a) => [].chain(a);
                {Integer+} rightEmpty({Integer+} a) => a.chain([]);
                {Nothing*} bothEmpty() => [].chain([]);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var iterable = checked.executableStreamUnits().getLast();
        var chain = checkedChain(checked);
        var emptyChain = checked.executableSequences().empty().declaration().getDirectMember("chain", null, false);
        var methods = tree.getDeclarations().stream().map(Tree.MethodDeclaration.class::cast).toList();
        for (int index = 0; index < methods.size(); index++) {
            var invocation = (Tree.InvocationExpression) methods.get(index).getSpecifierExpression().getExpression().getTerm();
            var selected = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            assertSame(index == 3 || index == 5 ? emptyChain : chain.root(), selected.getDeclaration());
            var actual = invocation.getTypeModel().getSupertype(iterable.declaration());
            var parameters = actual.getTypeArgumentList();
            var element = index < 2 ? unit.getOptionalType(unit.getIntegerType()) : index == 5 ? unit.getNothingType() : unit.getIntegerType();
            assertTrue(parameters.getFirst().isExactly(element));
            assertTrue(index == 0 || index == 5 ? parameters.getLast().isExactly(unit.getNullType()) : parameters.getLast().isNothing());
        }
        assertEquals("ChainedIterator", chain.cursor().owner().getDeclarationModel().getName());
    }

    @Test void chainRetainsCheckedCardinalitySlots() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("cardinality.ceylon", "", """
                {Integer?*} together({Integer?*} a, {Integer?*} b) => a.chain(b);
                Boolean empty({Integer?*} a, {Integer?*} b) => together(a,b).empty;
                Integer size({Integer?*} a, {Integer?*} b) => together(a,b).size;
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var iterable = checked.executableStreamUnits().getLast();
        var chain = checkedChain(checked);
        var tree = checked.units().getFirst().compilationUnit();
        var queries = List.of(chain.empty(), chain.size());
        var types = List.of(tree.getUnit().getBooleanType(), tree.getUnit().getIntegerType());
        for (int i = 0; i < queries.size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i + 1);
            var read = (Tree.QualifiedMemberExpression) declaration.getSpecifierExpression().getExpression().getTerm();
            assertSame(queries.get(i).getDeclaration().getRefinedDeclaration(), read.getDeclaration());
            assertTrue(read.getTypeModel().isExactly(types.get(i)));
        }
    }

    @Test void chainRetainsCheckedPredicateSlots() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("predicates.ceylon", "", """
                {Integer?*} together({Integer?*} a, {Integer?*} b) => a.chain(b);
                Boolean anyQuery({Integer?*} items, Boolean(Integer?) test) => items.any(test);
                Integer countQuery({Integer?*} items, Boolean(Integer?) test) => items.count(test);
                Boolean everyQuery({Integer?*} items, Boolean(Integer?) test) => items.every(test);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var queries = checkedChain(checked).predicates();
        var results = List.of(unit.getBooleanType(), unit.getIntegerType(), unit.getBooleanType());
        for (int i = 0; i < queries.size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i + 1);
            var invocation = (Tree.InvocationExpression) declaration.getSpecifierExpression().getExpression().getTerm();
            var read = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            var slot = (org.eclipse.ceylon.model.typechecker.model.Function) queries.get(i).getDeclaration().getRefinedDeclaration();
            assertSame(slot, read.getDeclaration());
            assertTrue(invocation.getTypeModel().isExactly(results.get(i)));
            var callback = read.getTarget().getTypedParameter(slot.getFirstParameterList().getParameters().getFirst()).getFullType();
            var inputs = unit.getCallableArgumentTypes(callback);
            assertEquals(1, inputs.size());
            assertTrue(inputs.getFirst().isExactly(unit.getOptionalType(unit.getIntegerType())));
            assertTrue(unit.getCallableReturnType(callback).isExactly(unit.getBooleanType()));
        }
    }

    @Test void chainRetainsCheckedSearchSlots() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("searches.ceylon", "", """
                {Integer?*} together({Integer?*} a, {Integer?*} b) => a.chain(b);
                Integer? forward({Integer?*} items, Boolean(Integer) test) => items.find(test);
                Integer? backward({Integer?*} items, Boolean(Integer) test) => items.findLast(test);
                """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var searches = checkedChain(checked).searches();
        for (int i = 0; i < searches.size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i + 1);
            var invocation = (Tree.InvocationExpression) declaration.getSpecifierExpression().getExpression().getTerm();
            var read = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            var search = searches.get(i);
            var slot = (org.eclipse.ceylon.model.typechecker.model.Function) search.syntax().getDeclaration().getRefinedDeclaration();
            assertSame(slot, read.getDeclaration());
            assertEquals(i == 1, search.rightFirst());
            assertTrue(invocation.getTypeModel().isExactly(unit.getOptionalType(unit.getIntegerType())));
            var callback = read.getTarget().getTypedParameter(slot.getFirstParameterList().getParameters().getFirst()).getFullType();
            var inputs = unit.getCallableArgumentTypes(callback);
            assertEquals(1, inputs.size());
            assertTrue(inputs.getFirst().isExactly(unit.getIntegerType()));
            assertTrue(unit.getCallableReturnType(callback).isExactly(unit.getBooleanType()));
        }
    }

    @Test void listedStreamsRetainCheckedAbsenceThroughCallableTransport() {
        var checked=CeylonTypechecker.check(List.of(new SourceUnit("streams.ceylon","","""
            {Integer?+} produce()=>{null,2};
            {Integer?+} pass({Integer?+} stream)=>stream;
            {Integer?+} transport({Integer?+}({Integer?+}) relay)=>relay(produce());
            {Integer?*} widen({Integer?+} stream)=>stream;
            shared void run() {
                {Integer?+} exact=transport(pass);
                for(element in widen(exact)) {}
            }
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var tree=checked.units().getFirst().compilationUnit();
        var unit=tree.getUnit();
        var iterable=unit.getIterableDeclaration();
        var functions=tree.getDeclarations().stream().limit(4).map(Tree.MethodDeclaration.class::cast).toList();
        for(var method:functions) {
            var result=method.getDeclarationModel().getType().getSupertype(iterable);
            assertTrue(result.getTypeArgumentList().getFirst().isExactly(unit.getOptionalType(unit.getIntegerType())));
            var absent=result.getTypeArgumentList().getLast();
            assertTrue(method.getIdentifier().getText().equals("widen") ? absent.isExactly(unit.getNullType()) : absent.isNothing());
        }
        var listed=functions.getFirst().getSpecifierExpression().getExpression().getTypeModel();
        assertTrue(listed.getSupertype(iterable).getTypeArgumentList().getLast().isNothing());
        var relay=functions.get(2).getDeclarationModel().getFirstParameterList().getParameters().getFirst().getType();
        for(var stream:List.of(unit.getCallableArgumentTypes(relay).getFirst(),unit.getCallableReturnType(relay))) {
            assertTrue(stream.getSupertype(iterable).getTypeArgumentList().getLast().isNothing());
        }
    }
    @Test void inheritedFirstUsesTheCheckedProducerAbsence() {
        var checked=CeylonTypechecker.check(List.of(new SourceUnit("streams.ceylon","","""
            class Cursor() satisfies Iterator<Integer> {
                shared actual Integer|Finished next() => finished;
            }
            interface Exact satisfies {Integer+} {}
            class Producer() satisfies Exact {
                shared actual Iterator<Integer> iterator() => Cursor();
            }
            Integer exact(Producer input) => input.first;
            Integer inherited(Exact input) => input.first;
            Integer? widened({Integer*} input) => input.first;
            Integer? nullable({Integer?+} input) => input.first;
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var tree=checked.units().getFirst().compilationUnit();
        var unit=tree.getUnit();
        var original=checked.executableStreamUnits().getLast().declaration().getDirectMember("first",null,false);
        var functions=tree.getDeclarations().stream().skip(3).map(Tree.MethodDeclaration.class::cast).toList();
        for(int index=0;index<functions.size();index++) {
            var read=(Tree.QualifiedMemberExpression)functions.get(index).getSpecifierExpression().getExpression().getTerm();
            assertSame(original,read.getDeclaration());
            assertTrue(read.getTypeModel().isExactly(index<2?unit.getIntegerType():unit.getOptionalType(unit.getIntegerType())));
        }
    }
    @Test void reduceSubstitutesReceiverAbsenceAndCallbackSeparately() {
        var checked=CeylonTypechecker.check(List.of(new SourceUnit("streams.ceylon","","""
            Integer exact({Integer+} input) => input.reduce<Integer>((Integer a,Integer b)=>a+b);
            Integer|String retained({Integer+} input) {
                value reduce=input.reduce<String>;
                return reduce((Integer|String a,Integer b)=>b.string);
            }
            Integer|String|Null widened({Integer*} input) => input.reduce<String>((Integer|String a,Integer b)=>b.string);
            String? nullable({String?+} input) => input.reduce<String?>((String? a,String? b)=>b);
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var tree=checked.units().getFirst().compilationUnit();
        var unit=tree.getUnit();
        var original=checked.executableStreamUnits().getLast().declaration().getDirectMember("reduce",null,false);
        var members=new ArrayList<Tree.QualifiedMemberExpression>();
        tree.visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if(member.getDeclaration()==original)members.add(member);
                super.visit(member);
            }
        });
        assertEquals(4,members.size());
        var integer=unit.getIntegerType();
        var string=unit.getStringType();
        var distinct=ModelUtil.unionType(integer,string,unit);
        var nullable=unit.getOptionalType(string);
        var results=List.of(integer,distinct,unit.getOptionalType(distinct),nullable);
        var partials=List.of(integer,distinct,distinct,nullable);
        var elements=List.of(integer,integer,integer,nullable);
        var callbackResults=List.of(integer,string,string,nullable);
        for(int index=0;index<members.size();index++) {
            var method=members.get(index).getTypeModel();
            assertTrue(unit.getCallableReturnType(method).isExactly(results.get(index)));
            var callback=unit.getCallableArgumentTypes(method).getFirst();
            assertTrue(unit.getCallableReturnType(callback).isExactly(callbackResults.get(index)));
            var parameters=unit.getCallableArgumentTypes(callback);
            assertTrue(parameters.getFirst().isExactly(partials.get(index)));
            assertTrue(parameters.getLast().isExactly(elements.get(index)));
        }
    }
    @Test void mapPreservesReceiverAbsenceIndependentlyOfNullableResult() {
        var checked=CeylonTypechecker.check(List.of(new SourceUnit("streams.ceylon","","""
            String? project(Integer n) => if (n==1) then null else n.string;
            [String?+] direct({Integer+} input) => input.map(project).sequence();
            [String?+] retained({Integer+} input) {
                value map=input.map<String?>;
                return map(project).sequence();
            }
            String?[] maybe({Integer*} input) => input.map(project).sequence();
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var tree=checked.units().getFirst().compilationUnit();
        var unit=tree.getUnit();
        var iterable=checked.executableStreamUnits().getLast().declaration();
        var original=iterable.getDirectMember("map",null,false);
        var projections=new ArrayList<Tree.QualifiedMemberExpression>();
        tree.visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if(member.getDeclaration()==original)projections.add(member);
                super.visit(member);
            }
        });
        assertEquals(3,projections.size());
        for(int i=0;i<projections.size();i++) {
            var method=projections.get(i).getTypeModel();
            var result=unit.getCallableReturnType(method).getSupertype(iterable).getTypeArgumentList();
            var nullable=unit.getOptionalType(unit.getStringType());
            assertTrue(result.getFirst().isExactly(nullable));
            assertTrue(i==2 ? result.getLast().isExactly(unit.getNullType()) : result.getLast().isNothing());
            var callback=unit.getCallableArgumentTypes(method).getFirst();
            assertTrue(unit.getCallableReturnType(callback).isExactly(nullable));
            assertTrue(unit.getCallableArgumentTypes(callback).getFirst().isExactly(unit.getIntegerType()));
        }
    }
    @Test void checkedProtocolOwnersAreFreshIntactAndDetachedResultsCannotGrantTrust() {
        VerifiedStreamUnit previous=null;
        for(int invocation=0;invocation<2;invocation++) {
            var checked=CeylonTypechecker.check(List.of(new SourceUnit("run.ceylon","","shared void run(){}")));
            assertTrue(checked.successful(),checked.diagnostics().toString());
            assertEquals(2,checked.executableStreamUnits().size());
            var iterator=checked.executableStreamUnits().getFirst();var iterable=checked.executableStreamUnits().getLast();
            assertNotSame(previous,iterator);if(previous!=null)assertNotSame(previous.declaration(),iterator.declaration());previous=iterator;
            var unit=checked.units().getFirst().compilationUnit().getUnit();
            assertSame(unit.getLanguageModuleDeclaration("Iterator"),iterator.declaration());
            assertSame(unit.getLanguageModuleDeclaration("Iterable"),iterable.declaration());
            assertEquals(1,iterator.declaration().getTypeParameters().size());assertTrue(iterator.declaration().getTypeParameters().getFirst().isCovariant());
            assertEquals(2,iterable.declaration().getTypeParameters().size());
            assertSame(unit.getLanguageModuleDeclaration("Category"),iterable.declaration().getSatisfiedTypes().getFirst().getDeclaration());
            var chainMember = iterable.declaration().getDirectMember("chain", null, false);
            var owners = new ArrayList<>(iterable.owners());
            owners.add((Tree.Declaration) iterable.syntax().getInterfaceBody().getStatements().stream()
                    .filter(statement -> VerifiedSequences.declaration(statement) == chainMember).findFirst().orElseThrow());
            var indexedMember = iterable.declaration().getDirectMember("indexed", null, false);
            var indexedSyntax = (Tree.AttributeDeclaration) iterable.syntax().getInterfaceBody().getStatements().stream()
                    .filter(statement -> VerifiedSequences.declaration(statement) == indexedMember).findFirst().orElseThrow();
            var indexed = VerifiedIndexed.verify(indexedSyntax, iterable.declaration());
            owners.add(indexedSyntax);
            assertEquals(29,owners.size());
            assertTrue(owners.contains(checkedChain(checked).method()));
            assertTrue(iterable.owners().contains(iterable.paired().getter()));
            assertTrue(owners.contains(indexed.getter()));
            assertSame(iterable.declaration().getDirectMember("indexed", null, false), indexed.root());
            assertInstanceOf(Tree.PostfixIncrementOp.class, indexed.yielded().getLeftTerm());
            assertSame(iterator.declaration().getDirectMember("next", null, false),
                    ((Tree.QualifiedMemberExpression) indexed.pull().getPrimary()).getDeclaration());
            assertTrue(iterable.syntax().getInterfaceBody().getStatements().size()>40);
            var element=iterable.declaration().getTypeParameters().getFirst();
            var absent=iterable.declaration().getTypeParameters().getLast();
            for(var name:List.of("first","last","getFromFirst","find","findLast")) {
                var selected=iterable.owners().stream().filter(o->o.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
                var model=(org.eclipse.ceylon.model.typechecker.model.TypedDeclaration)selected.getDeclarationModel();
                assertSame(iterable.declaration().getDirectMember(name,null,false),model);
                boolean getter=name.equals("first") || name.equals("last");
                assertTrue(model.getType().isUnion());
                assertEquals(Set.of(element,getter?absent:unit.getNullDeclaration()),
                    new HashSet<>(model.getType().getCaseTypes().stream().map(t->t.getDeclaration()).toList()));
                if(getter) assertInstanceOf(Tree.AttributeGetterDefinition.class,selected);
                else assertInstanceOf(Tree.MethodDefinition.class,selected);
                if(name.startsWith("find")) {
                    var parameter=((org.eclipse.ceylon.model.typechecker.model.Function)model).getFirstParameterList().getParameters().getFirst();
                    var predicate=(org.eclipse.ceylon.model.typechecker.model.Function)parameter.getModel();
                    var input=predicate.getFirstParameterList().getParameters().getFirst().getType();
                    assertTrue(input.isIntersection());
                    assertEquals(Set.of(element,unit.getObjectDeclaration()),
                        new HashSet<>(input.getSatisfiedTypes().stream().map(t->t.getDeclaration()).toList()));
                }
            }
            var assertion=(Tree.IsCondition)iterable.firstAssertion().getConditionList().getConditions().getFirst();
            assertSame(absent,assertion.getType().getTypeModel().getDeclaration());
            var bound=(Tree.Variable)assertion.getVariable();
            var read=(Tree.BaseMemberExpression)bound.getSpecifierExpression().getExpression().getTerm();
            assertSame(unit.getNullValueDeclaration(),read.getDeclaration());
            assertTrue(iterable.firstAssertion().getAnnotationList().getAnonymousAnnotation().getStringLiteral()
                .getText().startsWith("iterator for nonempty iterable must produce at"));
            var fold=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember("fold",null,false);
            assertTrue(iterable.owns(fold));assertEquals(1,fold.getTypeParameters().size());
            assertSame(fold.getTypeParameters().getFirst(),fold.getType().getDeclaration());
            var callback=(org.eclipse.ceylon.model.typechecker.model.Function)fold.getFirstParameterList().getParameters().getLast().getModel();
            assertSame(fold.getTypeParameters().getFirst(),callback.getType().getDeclaration());
            assertSame(iterable.declaration().getTypeParameters().getFirst(),callback.getFirstParameterList().getParameters().getLast().getType().getDeclaration());
            var reduce=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember("reduce",null,false);
            assertTrue(iterable.owns(reduce));assertTrue(reduce.isDefault());
            var resultParameter=reduce.getTypeParameters().getFirst();
            assertEquals(Set.of(resultParameter,element,absent),
                new HashSet<>(reduce.getType().getCaseTypes().stream().map(t->t.getDeclaration()).toList()));
            var reduction=(Tree.MethodDefinition)iterable.owners().stream().filter(o->o.getDeclarationModel()==reduce).findFirst().orElseThrow();
            var accumulating=(org.eclipse.ceylon.model.typechecker.model.Function)reduce.getFirstParameterList().getParameters().getFirst().getModel();
            assertSame(resultParameter,accumulating.getType().getDeclaration());
            var reductionArgs=accumulating.getFirstParameterList().getParameters();
            assertEquals(Set.of(resultParameter,element),
                new HashSet<>(reductionArgs.getFirst().getType().getCaseTypes().stream().map(t->t.getDeclaration()).toList()));
            assertSame(element,reductionArgs.getLast().getType().getDeclaration());
            var reduceBranch=(Tree.IfStatement)reduction.getBlock().getStatements().getLast();
            assertSame(iterable.reduceAssertion(),reduceBranch.getElseClause().getBlock().getStatements().getFirst());
            assertTrue(iterable.metadata().contains(iterable.reduceAssertion()));
            assertSame(absent,((Tree.IsCondition)iterable.reduceAssertion().getConditionList().getConditions().getFirst())
                .getType().getTypeModel().getDeclaration());
            assertEquals("iterable must be empty",iterable.reduceAssertion().getAnnotationList().getAnonymousAnnotation()
                .getStringLiteral().getText());
            var filter=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember("filter",null,false);
            assertTrue(iterable.owns(filter));assertTrue(filter.isDefault());assertTrue(filter.getTypeParameters().isEmpty());
            assertSame(iterable.declaration(),filter.getType().getDeclaration());
            assertSame(iterable.declaration().getTypeParameters().getFirst(),filter.getType().getTypeArgumentList().getFirst().getDeclaration());
            assertTrue(filter.getType().getTypeArgumentList().getLast().isExactly(unit.getNullType()));
            var selecting=(org.eclipse.ceylon.model.typechecker.model.Function)filter.getFirstParameterList().getParameters().getFirst().getModel();
            assertTrue(selecting.getType().isExactly(unit.getBooleanType()));
            assertSame(iterable.declaration().getTypeParameters().getFirst(),selecting.getFirstParameterList().getParameters().getFirst().getType().getDeclaration());
            var filterSyntax=(Tree.MethodDeclaration)iterable.owners().stream().filter(o->o.getDeclarationModel()==filter).findFirst().orElseThrow();
            assertEquals(445,filterSyntax.getToken().getLine());
            var enumeration=(Tree.SequenceEnumeration)filterSyntax.getSpecifierExpression().getExpression().getTerm();
            var comprehension=(Tree.Comprehension)enumeration.getSequencedArgument().getPositionalArguments().getFirst();
            var generator=(Tree.ForComprehensionClause)comprehension.getInitialComprehensionClause();
            var binding=((Tree.ValueIterator)generator.getForIterator()).getVariable().getDeclarationModel();
            var guard=(Tree.IfComprehensionClause)generator.getComprehensionClause();
            var call=(Tree.InvocationExpression)((Tree.BooleanCondition)guard.getConditionList().getConditions().getFirst()).getExpression().getTerm();
            assertSame(selecting,((Tree.BaseMemberExpression)call.getPrimary()).getDeclaration());
            assertSame(binding,((Tree.BaseMemberExpression)((Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression().getTerm()).getDeclaration());
            assertSame(binding,((Tree.BaseMemberExpression)((Tree.ExpressionComprehensionClause)guard.getComprehensionClause()).getExpression().getTerm()).getDeclaration());
            var map=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember("map",null,false);
            assertTrue(iterable.owns(map));assertTrue(map.isDefault());assertEquals(1,map.getTypeParameters().size());
            assertSame(iterable.declaration(),map.getType().getDeclaration());
            assertSame(map.getTypeParameters().getFirst(),map.getType().getTypeArgumentList().getFirst().getDeclaration());
            assertSame(iterable.declaration().getTypeParameters().getLast(),map.getType().getTypeArgumentList().getLast().getDeclaration());
            var mapper=(org.eclipse.ceylon.model.typechecker.model.Function)map.getFirstParameterList().getParameters().getFirst().getModel();
            assertSame(map.getTypeParameters().getFirst(),mapper.getType().getDeclaration());
            assertSame(iterable.declaration().getTypeParameters().getFirst(),mapper.getFirstParameterList().getParameters().getFirst().getType().getDeclaration());
            var mapSyntax=(Tree.MethodDeclaration)iterable.owners().stream().filter(o->o.getDeclarationModel()==map).findFirst().orElseThrow();
            assertEquals(379,mapSyntax.getToken().getLine());
            var mapBody=(Tree.SequenceEnumeration)mapSyntax.getSpecifierExpression().getExpression().getTerm();
            assertEquals(409,mapBody.getToken().getLine());assertTrue(mapBody.getTypeModel().isExactly(map.getType()));
            var replacement=iterable.declaration().getDirectMember("defaultNullElements",null,false);
            assertTrue(iterable.owns(replacement));assertTrue(replacement.isDefault());
            var replacementSyntax=(Tree.MethodDeclaration)iterable.owners().stream()
                .filter(o->o.getDeclarationModel()==replacement).findFirst().orElseThrow();
            var replacementModel=replacementSyntax.getDeclarationModel();
            var fallback=replacementModel.getTypeParameters().getFirst();
            assertTrue(fallback.getSatisfiedTypes().getFirst().isExactly(unit.getObjectType()));
            var projected=(Tree.InvocationExpression)replacementSyntax.getSpecifierExpression().getExpression().getTerm();
            assertSame(map,((Tree.BaseMemberExpression)projected.getPrimary()).getDeclaration());
            var replacementArg=(Tree.ListedArgument)projected.getPositionalArgumentList().getPositionalArguments().getFirst();
            var replacementLambda=(Tree.FunctionArgument)replacementArg.getExpression().getTerm();
            var replacementBody=(Tree.DefaultOp)replacementLambda.getExpression().getTerm();
            assertSame(replacementLambda.getParameterLists().getFirst().getModel().getParameters().getFirst().getModel(),
                ((Tree.BaseMemberExpression)replacementBody.getLeftTerm()).getDeclaration());
            assertSame(replacementModel.getFirstParameterList().getParameters().getFirst().getModel(),
                ((Tree.BaseMemberExpression)replacementBody.getRightTerm()).getDeclaration());
            var coalesced=iterable.declaration().getDirectMember("coalesced",null,false);
            assertTrue(iterable.owns(coalesced));assertTrue(coalesced.isDefault());
            var getter=(Tree.AttributeDeclaration)iterable.owners().stream().filter(o->o.getDeclarationModel()==coalesced).findFirst().orElseThrow();
            var result=getter.getDeclarationModel().getType();
            assertSame(iterable.declaration(),result.getDeclaration());
            assertTrue(result.getTypeArgumentList().getLast().isExactly(unit.getNullType()));
            var present=result.getTypeArgumentList().getFirst();
            assertTrue(present.isIntersection());
            assertEquals(Set.of(element,unit.getObjectDeclaration()),
                new HashSet<>(present.getSatisfiedTypes().stream().map(t->t.getDeclaration()).toList()));
            var coalescedBody=(Tree.SequenceEnumeration)getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
            var producer=(Tree.Comprehension)coalescedBody.getSequencedArgument().getPositionalArguments().getFirst();
            var loop=(Tree.ForComprehensionClause)producer.getInitialComprehensionClause();
            var input=(Tree.ValueIterator)loop.getForIterator();
            assertInstanceOf(Tree.This.class,input.getSpecifierExpression().getExpression().getTerm());
            var selection=(Tree.IfComprehensionClause)loop.getComprehensionClause();
            var exists=(Tree.ExistsCondition)selection.getConditionList().getConditions().getFirst();
            assertFalse(exists.getNot());
            var narrowed=(Tree.Variable)exists.getVariable();
            assertSame(input.getVariable().getDeclarationModel(),
                ((Tree.BaseMemberExpression)narrowed.getSpecifierExpression().getExpression().getTerm()).getDeclaration());
            var yielded=(Tree.ExpressionComprehensionClause)selection.getComprehensionClause();
            assertSame(narrowed.getDeclarationModel(),((Tree.BaseMemberExpression)yielded.getExpression().getTerm()).getDeclaration());
            assertTrue(yielded.getExpression().getTypeModel().isExactly(present));
            for(var method:List.of("longerThan","shorterThan")) {
                var length=(org.eclipse.ceylon.model.typechecker.model.Function)iterable.declaration().getDirectMember(method,null,false);
                assertTrue(iterable.owns(length));assertTrue(length.isDefault());assertTrue(length.getType().isExactly(unit.getBooleanType()));
                assertTrue(length.getFirstParameterList().getParameters().getFirst().getType().isExactly(unit.getIntegerType()));
                var body=iterable.owners().stream().filter(o->o.getDeclarationModel()==length).findFirst().orElseThrow();
                assertInstanceOf(Tree.MethodDefinition.class,body);
            }
            assertNotNull(iterable.declaration().getDirectMember("contains",null,false));
            assertFalse(iterable.owns(iterable.declaration().getDirectMember("contains",null,false)));
            for(var owner:owners) assertNotNull(owner.getAnnotationList().getAnonymousAnnotation());
            for(var name:List.of("any","every","count")) {
                var original=checked.executableLanguageFunctions().stream().filter(f->f.declaration().getName().equals(name)).findFirst().orElseThrow();
                assertSame(unit.getLanguageModuleDeclaration(name),original.declaration());assertInstanceOf(Tree.MethodDefinition.class,original.method());
            }
            assertTrue(new TypecheckResult(checked.units(),checked.diagnostics(),true,checked.javaBindings()).executableStreamUnits().isEmpty());
        }
    }
    @Test void everyWholeStreamPinRejectsMissingChangedAndSwappedResources() {
        var loader=getClass().getClassLoader();
        var sources = new ArrayList<>(VerifiedStreamUnit.RESOURCES.stream().map(VerifiedStreamUnit.Resource::source).toList());
        sources.add(VerifiedArray.SOURCE);
        sources.addAll(VerifiedSequences.PINS.stream().map(VerifiedSequences.Pin::source).toList());
        for(var source:sources) for(var mode:List.of("missing","changed","swapped")) {
            var error=assertThrows(BootstrapException.class,()->LanguageBootstrap.load(name->{
                if(!name.equals(source))return loader.getResourceAsStream(name);
                if(mode.equals("missing"))return null;
                if(mode.equals("swapped"))return loader.getResourceAsStream(VerifiedStreamUnit.RESOURCES.getFirst().source().equals(name)?VerifiedStreamUnit.RESOURCES.getLast().source():VerifiedStreamUnit.RESOURCES.getFirst().source());
                try(var in=loader.getResourceAsStream(name)){var bytes=in.readAllBytes();bytes[0]^=1;return new ByteArrayInputStream(bytes);}
            }));
            assertTrue(error.getMessage().contains(source),error.toString());
        }
    }

    @Test void defaultArrayConstructorSubstitutesItsInvariantElement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("arrays.ceylon", "", """
            Array<Integer?> freeze({Integer?+} input) => Array(input);
            shared void run() {}
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var verified = checked.executableArray();
        var tree = checked.units().getFirst().compilationUnit();
        var freeze = (Tree.MethodDeclaration) tree.getDeclarations().getFirst();
        var call = (Tree.InvocationExpression) freeze.getSpecifierExpression().getExpression().getTerm();
        var primary = (Tree.BaseTypeExpression) call.getPrimary();
        assertSame(verified.declaration(), primary.getDeclaration());
        assertSame(verified.declaration().getDefaultConstructor(), verified.constructor().getConstructor());
        var parameter = verified.constructor().getConstructor().getParameterList().getParameters().getFirst();
        var applied = primary.getTarget().getTypedParameter(parameter).getFullType();
        assertSame(tree.getUnit().getIterableDeclaration(), applied.getDeclaration());
        assertTrue(applied.getTypeArgumentList().getFirst().isExactly(tree.getUnit().getOptionalType(tree.getUnit().getIntegerType())));
        assertTrue(applied.getTypeArgumentList().getLast().isExactly(tree.getUnit().getNullType()));
        assertTrue(call.getTypeModel().isExactly(freeze.getDeclarationModel().getType()));
        assertNull(new TypecheckResult(checked.units(), checked.diagnostics(), true, checked.javaBindings()).executableArray());
    }

    @Test void checkedSequenceShapesAndRefinementsRetainTheirOwners() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("sequences.ceylon", "", """
            Integer[] snapshot({Integer*} input) => Array(input).sequence();
            [] emptyCase() => [];
            Iterator<Nothing> emptyCursor() => empty.iterator();
            shared void run() {}
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var snapshot = (Tree.MethodDeclaration) tree.getDeclarations().getFirst();
        var call = (Tree.InvocationExpression) snapshot.getSpecifierExpression().getExpression().getTerm();
        assertSame(sequences.arraySequenceMethod(), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
        assertTrue(call.getTypeModel().isSubtypeOf(unit.getSequentialType(unit.getIntegerType())));
        assertTrue(unit.getSequentialElementType(call.getTypeModel()).isExactly(unit.getIntegerType()));
        assertSame(unit.getSequenceDeclaration(), sequences.sequence().declaration());
        assertSame(unit.getEmptyDeclaration(), sequences.empty().declaration());
        var empty = (Tree.MethodDeclaration) tree.getDeclarations().get(1);
        assertSame(sequences.empty().declaration(), empty.getSpecifierExpression().getExpression().getTypeModel().getDeclaration());
        assertSame(sequences.list().declaration(), sequences.empty().declaration().getMember("findLast",null,false).getContainer());
        assertSame(sequences.sequence().declaration(), sequences.arraySequence().declaration().getMember("shorterThan",null,false).getContainer());
        assertSame(sequences.arraySequence().declaration(), sequences.arraySequence().declaration().getMember("first",null,false).getContainer());
        assertNull(new TypecheckResult(checked.units(), checked.diagnostics(), true, checked.javaBindings()).executableSequences());
    }

    @Test void inheritedSequenceSubstitutesTheClosedReceiver() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("inherited.ceylon", "", """
            [Integer+] freeze({Integer+} source) => source.sequence();
            Integer[] freezeMaybe({Integer*} source) => source.sequence();
            [String?+] freezeNull({String?+} source) => source.sequence();
            shared void run() {}
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var trusted = checked.executableStreamUnits().getLast().sequence();
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        assertSame(unit.getIterableDeclaration().getDirectMember("sequence",null,false),trusted.method().getDeclarationModel());
        assertSame(trusted.empty(),((Tree.IfStatement) trusted.method().getBlock().getStatements().getLast())
                .getIfClause().getBlock().getStatements().getFirst());
        for (int index = 0; index < 3; index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var invocation = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            var target = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            assertSame(trusted.method().getDeclarationModel(),target.getDeclaration());
            var result = invocation.getTypeModel();
            var element = index == 2 ? unit.getOptionalType(unit.getStringType()) : unit.getIntegerType();
            assertTrue(unit.getSequentialElementType(result).isExactly(element));
            assertEquals(index != 1,result.isSubtypeOf(unit.getSequenceType(element)),result.asString());
        }
    }

    @Test void sequenceIndexRefinementUsesFullWidthLiteralKeys() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("indices.ceylon", "", """
            String fixed([Integer,String] pair) => pair[$1];
            Null fixedMiss([Integer,String] pair) => pair[4294967296];
            Null fixedNegative([Integer,String] pair) => pair[-9223372036854775808];
            Integer first([Integer+] xs) => xs[+0];
            Integer radixFirst([Integer+] xs) => xs[-#0];
            Null radixMiss([Integer+] xs) => xs[#FFFF_FFFF_FFFF_FFFF];
            Integer? tail([Integer+] xs) => xs[#1_0000_0000];
            Integer? magnitude([Integer+] xs) => xs[1T];
            Integer? indexed(Integer[] xs, Integer i) => xs[i];
            Null emptyRead([] xs, Integer i) => xs[i];
            Integer? direct([Integer+] xs) => xs.get(0);
            Integer?(Integer) retained(Integer[] xs) => xs.get;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var optional = unit.getOptionalType(unit.getIntegerType());
        var types = List.of(unit.getStringType(), unit.getNullType(), unit.getNullType(), unit.getIntegerType(),
                unit.getIntegerType(), unit.getNullType(), optional, optional, optional, unit.getNullType(), optional);
        var declaration = checked.executableSequences().listGet().getDeclarationModel();
        for (int index = 0; index < types.size(); index++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(index);
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(types.get(index)), method.getIdentifier().getText());
            if (term instanceof Tree.InvocationExpression call)
                assertSame(declaration, ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
        }
        var retained = (Tree.MethodDeclaration) tree.getDeclarations().getLast();
        var ref = (Tree.QualifiedMemberExpression) retained.getSpecifierExpression().getExpression().getTerm();
        assertSame(declaration, ref.getDeclaration());
        assertTrue(ref.getTypeModel().isExactly(retained.getDeclarationModel().getType()));
    }

    @Test void selectSubstitutesTheElementAndKeepsTheEmptyRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("eager.ceylon", "", """
            Integer?[] selectMaybe({Integer?+} source, Boolean(Integer?) keep) => source.select(keep);
            [] selectEmpty([] source, Boolean(Integer?) keep) => source.select(keep);
            """)));
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var syntax = checked.units().getFirst().compilationUnit();
        var unit = syntax.getUnit();
        var pinned = checked.executableStreamUnits().getLast();
        var select = pinned.select();
        var filter = (Tree.InvocationExpression) select.sequence().getPrimary();
        var calls = List.of(select.method(),checked.executableSequences().emptySelect());
        assertSame(pinned.sequence().method().getDeclarationModel(),select.sequence().getDeclaration());
        assertSame(pinned.declaration().getDirectMember("filter",null,false),select.filter().getDeclaration());
        assertTrue(filter.getTypeModel().getTypeArgumentList().getLast().isExactly(unit.getNullType()));
        for (int index = 0; index < calls.size(); index++) {
            var method = (Tree.MethodDeclaration) syntax.getDeclarations().get(index);
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertSame(calls.get(index).getDeclarationModel(),((Tree.QualifiedMemberExpression)call.getPrimary()).getDeclaration());
            assertTrue(call.getTypeModel().isExactly(method.getDeclarationModel().getType()));
        }
    }

    @Test void oneEndedSlicesKeepFullWidthTupleInferenceAndCheckedSlots() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("slices.ceylon", "", """
            [String] fixedRadix([Integer,String] pair) => pair[#1...];
            [] fixedWide([Integer,String] pair) => pair[4294967296...];
            [Integer,String] fixedMinimum([Integer,String] pair) => pair[-9223372036854775808...];
            [Integer,String] fixedBits([Integer,String] pair) => pair[#FFFF_FFFF_FFFF_FFFF...];
            Integer?[] suffix(Integer?[] xs, Integer from) => xs.spanFrom(from);
            Integer?[] prefix([Integer?+] xs, Integer to) => xs.spanTo(to);
            [] emptyPrefix([] xs, Integer to) => xs.spanTo(to);
            Integer?[](Integer) retained(Integer?[] xs) => xs.spanTo;
            Integer?[] union([Integer?+]|[] xs, Integer to) => xs[...to];
            List<Integer?> unionMethod([Integer?+]|[] xs, Integer to) => xs.spanTo(to);
            List<Integer?>(Integer) unionRetained([Integer?+]|[] xs) => xs.spanFrom;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var verified = checked.executableSequences();
        var declarations = tree.getDeclarations();
        for (var node : declarations) {
            var method = (Tree.MethodDeclaration) node;
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(method.getDeclarationModel().getType()), method.getIdentifier().getText());
        }
        var targets = List.of(verified.spanFrom().root(), verified.spanTo().sequence(), verified.spanTo().empty());
        for (int i = 0; i < targets.size(); i++) {
            var method = (Tree.MethodDeclaration) declarations.get(4 + i);
            var call = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
            assertSame(targets.get(i), ((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration());
        }
        var retained = (Tree.MethodDeclaration) declarations.get(7);
        var reference = (Tree.QualifiedMemberExpression) retained.getSpecifierExpression().getExpression().getTerm();
        assertSame(verified.spanTo().root(), reference.getDeclaration());
        var unionMethod = (Tree.MethodDeclaration) declarations.get(9);
        var unionCall = (Tree.InvocationExpression) unionMethod.getSpecifierExpression().getExpression().getTerm();
        assertSame(verified.spanTo().list(), ((Tree.QualifiedMemberExpression) unionCall.getPrimary()).getDeclaration());
        var unionRetained = (Tree.MethodDeclaration) declarations.getLast();
        var unionReference = (Tree.QualifiedMemberExpression) unionRetained.getSpecifierExpression().getExpression().getTerm();
        assertSame(verified.spanFrom().list(), unionReference.getDeclaration());
        assertSame(tree.getUnit().getRangedDeclaration(), verified.spanFrom().root().getContainer());
        assertSame(verified.list().declaration(), verified.lastIndex().root().getContainer());
    }

    @Test void sequenceSortKeepsAppliedBinaryComparatorAndRefinedResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("sorting.ceylon", "", """
            [Integer?+] sortExact([Integer?+] xs, Comparison(Integer?,Integer?) compare) => xs.sort(compare);
            [Integer?+]|[] sortMaybe(Integer?[] xs, Comparison(Integer?,Integer?) compare) => xs.sort(compare);
            [] sortEmpty([] xs, Comparison(Integer?,Integer?) compare) => xs.sort(compare);
            [](Comparison(Nothing,Nothing)) retainEmpty([] xs) => xs.sort;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var sort = checked.executableSequences().sort();
        assertSame(sort.root(), checked.executableArray().sort().getRefinedDeclaration());
        var defaultSort = sort.sequence();
        assertSame(checked.executableArray().sortInPlace(),
                ((Tree.QualifiedMemberExpression) ((Tree.InvocationExpression)
                        defaultSort.sortInPlace().getExpression().getTerm()).getPrimary()).getDeclaration());
        var targets = List.of(defaultSort.method().getDeclarationModel(), sort.root(), sort.empty().getDeclarationModel(),
                sort.empty().getDeclarationModel());
        for (int i = 0; i < targets.size(); i++) {
            var syntax = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = syntax.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(syntax.getDeclarationModel().getType()), syntax.getIdentifier().getText());
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var expected = targets.get(i);
            assertSame(expected, member.getDeclaration());
            var comparator = member.getTarget().getTypedParameter(expected.getFirstParameterList().getParameters().getFirst()).getFullType();
            assertSame(unit.getLanguageModuleDeclaration("Comparison"), unit.getCallableReturnType(comparator).getDeclaration());
            var inputs = unit.getCallableArgumentTypes(comparator);
            assertEquals(2, inputs.size());
            var inputType = i < 2 ? unit.getOptionalType(unit.getIntegerType()) : unit.getNothingType();
            assertTrue(inputs.stream().allMatch(type -> type.isExactly(inputType)), comparator.asString());
        }
    }

    @Test void twoEndedTrimKeepsCheckedSuperCallAndDirectionalRanges() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("trim.ceylon", "", """
            Integer?[] trim([Integer?+] xs, Boolean(Integer) test) => xs.trim(test);
            Integer?[](Boolean(Integer)) retained(Integer?[] xs) => xs.trim;
            [] emptyTrim([] xs, Boolean(Integer) test) => xs.trim(test);
            [](Boolean(Nothing)) retainedEmpty([] xs) => xs.trim;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var trim = checked.executableSequences().trim();
        assertSame(trim.root(), ((Tree.QualifiedMemberExpression) trim.superCall().getPrimary()).getDeclaration());
        assertEquals(List.of(false, true), trim.ranges().stream().map(VerifiedSequences.TrimRange::reverse).toList());
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var syntax = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = syntax.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(syntax.getDeclarationModel().getType()));
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var expected = i < 2 ? trim.sequential().getDeclarationModel() : trim.empty().getDeclarationModel();
            assertSame(expected, member.getDeclaration());
            var predicate = member.getTarget().getTypedParameter(expected.getFirstParameterList().getParameters().getFirst()).getFullType();
            var input = unit.getCallableArgumentTypes(predicate).getFirst();
            assertTrue(i < 2 ? input.isExactly(unit.getIntegerType()) : input.isNothing());
        }
    }

    @Test void oneSidedTrimsKeepCheckedSuperCallsAndExactEmpty() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("trim.ceylon", "", """
            Integer?[] leading([Integer?+] xs, Boolean(Integer) test) => xs.trimLeading(test);
            Integer?[](Boolean(Integer)) trailing(Integer?[] xs) => xs.trimTrailing;
            [] emptyLeading([] xs, Boolean(Integer) test) => xs.trimLeading(test);
            [](Boolean(Nothing)) emptyTrailing([] xs) => xs.trimTrailing;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var verified = checked.executableSequences();
        var leading = verified.trimLeading();
        var trailing = verified.trimTrailing();
        assertSame(leading.root(), ((Tree.QualifiedMemberExpression) leading.superCall().getPrimary()).getDeclaration());
        assertSame(trailing.root(), ((Tree.QualifiedMemberExpression) trailing.superCall().getPrimary()).getDeclaration());
        assertFalse(leading.ranges().getFirst().reverse());
        assertTrue(trailing.ranges().getFirst().reverse());
        var members = List.of(leading.sequential().getDeclarationModel(), trailing.sequential().getDeclarationModel(),
                leading.empty().getDeclarationModel(), trailing.empty().getDeclarationModel());
        for (int i = 0; i < members.size(); i++) {
            var syntax = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = syntax.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(syntax.getDeclarationModel().getType()));
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var expected = members.get(i);
            assertSame(expected, member.getDeclaration());
            var predicate = member.getTarget().getTypedParameter(expected.getFirstParameterList().getParameters().getFirst()).getFullType();
            var input = unit.getCallableArgumentTypes(predicate).getFirst();
            assertTrue(i < 2 ? input.isExactly(unit.getIntegerType()) : input.isNothing());
        }
    }

    @Test void lazyIndexQueryKeepsCheckedRangeAndEmptyRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("index-search.ceylon", "", """
            {Integer*} indexes([Integer?+] xs, Boolean(Integer) test) => xs.indexesWhere(test);
            Callable<{Integer*},[Boolean(Integer)]> retain(Integer?[] xs) => xs.indexesWhere;
            [] emptyIndexes([] xs, Boolean(Integer) test) => xs.indexesWhere(test);
            [](Boolean(Nothing)) retainEmpty([] xs) => xs.indexesWhere;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var verified = checked.executableSequences().indexesWhere();
        var comprehension = (Tree.Comprehension) verified.comprehension().getSequencedArgument().getPositionalArguments().getFirst();
        var generator = (Tree.ForComprehensionClause) comprehension.getInitialComprehensionClause();
        var iterator = (Tree.ValueIterator) generator.getForIterator();
        var segment = (Tree.SegmentOp) iterator.getSpecifierExpression().getExpression().getTerm();
        assertSame(verified.size(), segment.getRightTerm());
        assertTrue(segment.getTypeModel().getSupertype(unit.getIterableDeclaration()).isExactly(unit.getIterableType(unit.getIntegerType())));
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var syntax = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = syntax.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(syntax.getDeclarationModel().getType()));
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var expected = i < 2 ? verified.root() : verified.empty().getDeclarationModel();
            assertSame(expected, member.getDeclaration());
            var predicate = member.getTarget().getTypedParameter(expected.getFirstParameterList().getParameters().getFirst()).getFullType();
            var input = unit.getCallableArgumentTypes(predicate).getFirst();
            assertTrue(i < 2 ? input.isExactly(unit.getIntegerType()) : input.isNothing());
        }
    }

    @Test void matchingIndexQueriesKeepPresentAndNothingPredicateInputs() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("index-search.ceylon", "", """
            Integer? first([Integer?+] xs, Boolean(Integer) test) => xs.firstIndexWhere(test);
            Integer?(Boolean(Integer)) retainLast(Integer?[] xs) => xs.lastIndexWhere;
            Null emptyFirst([] xs, Boolean(Integer) test) => xs.firstIndexWhere(test);
            Null(Boolean(Nothing)) retainEmpty([] xs) => xs.lastIndexWhere;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var verified = checked.executableSequences();
        var first = verified.firstIndexWhere();
        var last = verified.lastIndexWhere();
        var members = List.of(first.root(), last.root(), first.empty().getDeclarationModel(), last.empty().getDeclarationModel());
        for (int i = 0; i < members.size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = declaration.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(declaration.getDeclarationModel().getType()));
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var expected = members.get(i);
            assertSame(expected, member.getDeclaration());
            var parameter = expected.getFirstParameterList().getParameters().getFirst();
            var predicate = member.getTarget().getTypedParameter(parameter).getFullType();
            assertTrue(unit.getCallableReturnType(predicate).isExactly(unit.getBooleanType()));
            var input = unit.getCallableArgumentTypes(predicate).getFirst();
            assertTrue(i<2 ? input.isExactly(unit.getIntegerType()) : input.isNothing());
        }
    }

    @Test void sequenceBoundariesAndWindowsPreserveCheckedRefinements() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("windows.ceylon", "", """
            Integer exact([Integer?+] xs) => xs.lastIndex;
            Integer? maybe(Integer?[] xs) => xs.lastIndex;
            Null absent([] xs) => xs.lastIndex;
            Integer?[] initial([Integer?+] xs, Integer length) => xs.initial(length);
            Integer?[](Integer) boundTerminal(Integer?[] xs) => xs.terminal;
            [] exactEmpty([] xs, Integer length) => xs.terminal(length);
            [](Integer) boundEmpty([] xs) => xs.initial;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var verified = checked.executableSequences();
        var index = verified.lastIndex();
        var initial = verified.initial();
        var terminal = verified.terminal();
        assertSame(verified.spanTo(), initial.delegate());
        assertSame(verified.spanFrom(), terminal.delegate());
        var members = List.of(index.sequence().getDeclarationModel(), index.root(), index.empty().getDeclarationModel(),
                initial.sequential().getDeclarationModel(), terminal.sequential().getDeclarationModel(),
                terminal.empty().getDeclarationModel(), initial.empty().getDeclarationModel());
        for (int i = 0; i < members.size(); i++) {
            var syntax = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = syntax.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(syntax.getDeclarationModel().getType()), syntax.getIdentifier().getText());
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            assertSame(members.get(i), member.getDeclaration(), syntax.getIdentifier().getText());
        }
    }

    @Test void twoEndedSpansKeepTheirCheckedResultAndRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("spans.ceylon", "", """
            Integer?[] bracket([Integer?+]|[] xs) => xs[-9223372036854775808 .. #7FFF_FFFF_FFFF_FFFF];
            Integer?[] widened(Integer?[] xs, Integer from, Integer to) => xs.span(from,to);
            Integer?[] exact([Integer?+] xs, Integer from, Integer to) => xs.span(from,to);
            [] emptyResult([] xs, Integer from, Integer to) => xs.span(from,to);
            List<Integer?> unionResult([Integer?+]|[] xs, Integer from, Integer to) => xs.span(from,to);
            List<Integer?>(Integer,Integer) unionRetained([Integer?+]|[] xs) => xs.span;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var span = checked.executableSequences().span();
        var targets = List.of(span.root(), span.sequence(), span.empty(), span.list());
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(method.getDeclarationModel().getType()), method.getIdentifier().getText());
            if (term instanceof Tree.InvocationExpression invocation)
                assertSame(targets.get(i - 1), ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getDeclaration());
            if (term instanceof Tree.QualifiedMemberExpression reference)
                assertSame(span.list(), reference.getDeclaration());
        }
        assertEquals(2, span.copies().size());
        assertNotSame(span.copies().getFirst().backingRange(), span.copies().getLast().backingRange());
        assertSame(tree.getUnit().getRangedDeclaration(), span.root().getContainer());
    }

    @Test void measuredSlicesKeepTheirCheckedResultAndRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("measure.ceylon", "", """
            Integer?[] bracket([Integer?+]|[] xs, Integer from, Integer length) => xs[from:length];
            Integer?[] widened(Integer?[] xs, Integer from, Integer length) => xs.measure(from,length);
            Integer?[] exact([Integer?+] xs, Integer from, Integer length) => xs.measure(from,length);
            [] emptyResult([] xs, Integer from, Integer length) => xs.measure(from,length);
            List<Integer?> unionResult([Integer?+]|[] xs, Integer from, Integer length) => xs.measure(from,length);
            List<Integer?>(Integer,Integer) unionRetained([Integer?+]|[] xs) => xs.measure;
            Sequential<Integer|String> fixed([Integer,String] pair) => pair[0:2];
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var measure = checked.executableSequences().measure();
        var targets = List.of(measure.root(), measure.sequence(), measure.empty(), measure.list());
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(method.getDeclarationModel().getType()), method.getIdentifier().getText());
            if (term instanceof Tree.InvocationExpression invocation)
                assertSame(targets.get(i - 1), ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getDeclaration());
            if (term instanceof Tree.QualifiedMemberExpression reference)
                assertSame(measure.list(), reference.getDeclaration());
        }
        assertEquals(1, measure.copies().size());
        assertSame(tree.getUnit().getRangedDeclaration(), measure.root().getContainer());
    }

    @Test void sequencePositionQueriesKeepTheirCheckedResultAndRefinement() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("positions.ceylon", "", """
            Boolean defined(Integer?[] xs, Integer index) => xs.defines(index);
            Integer?(Integer) retainBack([Integer?+] xs) => xs.getFromLast;
            Boolean emptyDefined([] xs, Integer index) => xs.defines(index);
            Null emptyBack([] xs, Integer index) => xs.getFromLast(index);
            Null(Integer) emptyRetained([] xs) => xs.getFromLast;
            Integer? unionBack([Integer?+]|[] xs, Integer index) => xs.getFromLast(index);
            Boolean bounded(Integer index, Integer length) => 0 <= index < length;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var verified = checked.executableSequences();
        var defines = verified.defines();
        var reverse = verified.getFromLast();
        var targets = List.of(defines.list(), reverse.list(), defines.empty(), reverse.empty(), reverse.empty(), reverse.list());
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var method = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var term = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(term.getTypeModel().isExactly(method.getDeclarationModel().getType()), method.getIdentifier().getText());
            if (term instanceof Tree.InvocationExpression invocation)
                assertSame(targets.get(i), ((Tree.QualifiedMemberExpression) invocation.getPrimary()).getDeclaration());
            if (term instanceof Tree.QualifiedMemberExpression reference)
                assertSame(targets.get(i), reference.getDeclaration());
            if (term instanceof Tree.WithinOp within) {
                assertInstanceOf(Tree.ClosedBound.class, within.getLowerBound());
                assertInstanceOf(Tree.OpenBound.class, within.getUpperBound());
            }
        }
        assertSame(tree.getUnit().getCorrespondenceDeclaration(), defines.root().getContainer());
        assertSame(reverse.list(), reverse.root());
    }

    @Test void inheritedArrayCollectKeepsTheAppliedCallbackAndMaybeEmptyResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("collect.ceylon", "", """
            [String?+]|[] direct(Array<Integer> xs, String?(Integer) project) => xs.collect<String?>(project);
            [String+]|[] inferred(Array<Integer?> xs, String(Integer?) project) => xs.collect(project);
            Callable<[String?+]|[],[String?(Integer)]> retain(Array<Integer> xs) => xs.collect<String?>;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var verified = checked.executableSequences().collect();
        var onArray = checked.executableArray().collect();
        assertSame(onArray, verified.method().getDeclarationModel());
        assertSame(verified.root(), onArray.getRefinedDeclaration());
        for (var declaration : tree.getDeclarations()) {
            var method = (Tree.MethodDeclaration) declaration;
            var result = method.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(method.getDeclarationModel().getType()));
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            assertSame(onArray, member.getDeclaration());
            var callback = member.getTarget().getTypedParameter(onArray.getFirstParameterList().getParameters().getFirst()).getFullType();
            var unit = tree.getUnit();
            var resultType = member.getTarget().getTypeArgumentList().getFirst();
            var input = member.getPrimary().getTypeModel().getTypeArgumentList().getFirst();
            assertTrue(unit.getCallableReturnType(callback).isExactly(resultType));
            assertTrue(unit.getCallableArgumentTypes(callback).getFirst().isExactly(input));
        }
    }

    @Test void sequenceCollectKeepsTheStaticRefinementAndItsAppliedResult() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("collect.ceylon", "", """
            [String?+] exact([Integer+] xs, String?(Integer) f) => xs.collect<String?>(f);
            [String?+]|[] maybe(Integer[] xs, String?(Integer) f) => xs.collect(f);
            [String?+]|[] combined([Integer+]|[] xs, String?(Integer) f) => xs.collect(f);
            Callable<[String?+]|[],[String?(Integer)]> measured([Integer+]|[] xs) => xs[1:2].collect<String?>;
            [] emptyResult([] xs, String?(Integer) f) => xs.collect(f);
            Callable<[],[String?(Nothing)]> retainedEmpty([] xs) => xs.collect<String?>;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var tree = checked.units().getFirst().compilationUnit();
        var verified = checked.executableSequences();
        var refinements = verified.collectRefinements();
        var emptyModel = refinements.empty().getDeclarationModel();
        var listModel = verified.collect().method().getDeclarationModel();
        var sequenceBody = refinements.sequence();
        var indexedRead = (Tree.QualifiedMemberExpression) sequenceBody.projection().outerRead().getPrimary();
        assertSame(verified.reversal().getElement().getDeclarationModel(), indexedRead.getDeclaration());
        assertInstanceOf(Tree.LazySpecifierExpression.class, sequenceBody.projection().lastIndex().getSpecifierExpression());
        assertNotSame(indexedRead.getDeclaration(), verified.collect().read().method().getDeclarationModel());
        var targets = List.of(sequenceBody.method().getDeclarationModel(), listModel, listModel, listModel, emptyModel, emptyModel);
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = declaration.getSpecifierExpression().getExpression().getTerm();
            assertTrue(result.getTypeModel().isExactly(declaration.getDeclarationModel().getType()), declaration.getIdentifier().getText());
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            assertSame(targets.get(i), member.getDeclaration());
            var applied = member.getTarget();
            var callback = applied.getTypedParameter(targets.get(i).getFirstParameterList().getParameters().getFirst()).getFullType();
            assertTrue(tree.getUnit().getCallableReturnType(callback).isExactly(applied.getTypeArgumentList().getFirst()));
            if (i >= 4) assertTrue(tree.getUnit().getCallableArgumentTypes(callback).getFirst().isNothing());
        }
    }

    @Test void lazySlicesUseTheOriginalIterableSlotsAndEmptyRefinements() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("lazy-slices.ceylon", "", """
            {Integer?*} taken([Integer?+] xs) => xs.take(3);
            {Integer?*}(Integer) retained({Integer?+} xs) => xs.skip;
            [] emptyTake([] xs) => xs.take(3);
            [](Integer) emptySkip([] xs) => xs.skip;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var slices = checked.executableStreamUnits().getLast().slices();
        var roots = slices.stream().collect(java.util.stream.Collectors.toMap(slice -> slice.root().getName(), slice -> slice.root()));
        var empty = checked.executableSequences().empty().declaration();
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var logical = unit.getIterableType(unit.getOptionalType(unit.getIntegerType()));
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = declaration.getSpecifierExpression().getExpression().getTerm();
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            var root = roots.get(i % 2 == 0 ? "take" : "skip");
            assertSame(i < 2 ? root : empty.getDirectMember(root.getName(), null, false), member.getDeclaration());
            assertSame(root, member.getDeclaration().getRefinedDeclaration());
            var type = i % 2 == 0 ? result.getTypeModel() : unit.getCallableReturnType(result.getTypeModel());
            assertTrue(type.isExactly(i < 2 ? logical : unit.getEmptyType()));
        }
    }

    @Test void sequenceTailsUseTheOriginalOwnersAndPreserveNullableElements() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("tails.ceylon", "", """
            Integer?[] rest([Integer?+] xs) => xs.rest;
            Integer?[] cut(Integer?[] xs) => xs.exceptLast;
            [] emptyRest([] xs) => xs.rest;
            [] emptyCut([] xs) => xs.exceptLast;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var tails = sequences.tails();
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var nullable = unit.getOptionalType(unit.getIntegerType());
        var owners = List.of(sequences.sequence().declaration(), sequences.sequential().declaration(),
                sequences.empty().declaration(), sequences.empty().declaration());
        for (int i = 0; i < owners.size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var member = (Tree.QualifiedMemberExpression) declaration.getSpecifierExpression().getExpression().getTerm();
            var root = i % 2 == 0 ? tails.rest() : tails.exceptLast();
            assertSame(owners.get(i).getDirectMember(root.getName(), null, false), member.getDeclaration());
            assertTrue(member.getTypeModel().isExactly(i < 2 ? unit.getSequentialType(nullable) : unit.getEmptyType()));
        }
        assertSame(sequences.sequence().declaration(), tails.subsequence().declaration().getContainer());
        assertEquals(List.of("first", "last", "size", "rest", "exceptLast", "getFromFirst", "iterator"),
                tails.subsequence().bodies().subList(0, 7).stream().map(VerifiedSequences::declaration).map(d -> d.getName()).toList());
        assertEquals(2, tails.nullAssertions().size());
        var iterator = (Tree.SpecifierStatement) tails.subsequence().bodies().get(6);
        var term = iterator.getSpecifierExpression().getExpression().getTerm();
        for (var name : List.of("iterator", "skip", "take")) {
            var call = (Tree.InvocationExpression) term;
            var member = (Tree.QualifiedMemberExpression) call.getPrimary();
            assertSame(unit.getIterableDeclaration().getDirectMember(name, null, false), member.getDeclaration());
            term = member.getPrimary();
        }
        assertInstanceOf(Tree.Outer.class, term);
    }

    @Test void subsequenceNavigationKeepsCheckedBoundsAndVirtualTargets() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("views.ceylon", "", """
            Integer?[] cut(Integer?[] xs) => xs.rest.sublist(0, 1);
            Integer?[] span(Integer?[] xs) => xs.rest[2..0];
            [] emptyCut([] xs) => xs.sublistTo(1);
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var navigation = sequences.viewNavigation();
        var sublist = navigation.sublists().getFirst();
        var view = sequences.tails().subsequence().declaration();
        assertSame(sublist.subsequence(), view.getDirectMember("sublist", null, false));
        assertSame(sequences.span().root(), view.getDirectMember("span", null, false).getRefinedDeclaration());
        for (var slice : List.of(sequences.spanFrom(), sequences.spanTo(), sequences.measure()))
            assertSame(slice.sequence(), view.getMember(slice.root().getName(), null, false));
        var targets = navigation.namedBounds().keySet().stream()
                .map(call -> ((Tree.StaticMemberOrTypeExpression) call.getPrimary()).getDeclaration()).toList();
        assertEquals(1, targets.stream().filter(target -> target == view).count());
        assertEquals(1, targets.stream().filter(target -> target == sublist.sequence()).count());
        assertEquals(2, targets.stream().filter(target -> target == sequences.span().sequence()).count());
        for (var args : navigation.namedBounds().values()) {
            assertEquals(List.of("from", "to"), args.stream().map(arg -> arg.getParameter().getName()).toList());
            for (var argument : args) {
                var expression = argument.getSpecifierExpression().getExpression();
                var clamp = (Tree.InvocationExpression) expression.getTerm();
                var primary = (Tree.QualifiedMemberExpression) clamp.getPrimary();
                assertSame(navigation.integerClamps().declaration(), primary.getDeclaration().getContainer());
                assertTrue(primary.getStaticMethodReference());
            }
        }
    }

    @Test void reversalUsesCheckedOwnersAndTheOriginalPrivateRead() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("reverse.ceylon", "", """
            [Integer?+] exact([Integer?+] xs) => xs.reversed;
            Integer?[] widened(Integer?[] xs) => xs.reversed;
            [] exactEmpty([] xs) => xs.reversed;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var reversal = sequences.reversal();
        var decls = checked.units().getFirst().compilationUnit().getDeclarations();
        var owners = List.of(sequences.sequence(), sequences.sequential(), sequences.empty());
        for (int i = 0; i < decls.size(); i++) {
            var body = ((Tree.MethodDeclaration) decls.get(i)).getSpecifierExpression().getExpression().getTerm();
            assertSame(owners.get(i).declaration().getDirectMember("reversed", null, false),
                    assertInstanceOf(Tree.QualifiedMemberExpression.class, body).getDeclaration());
        }
        assertSame(sequences.sequence().declaration(), reversal.reverse().declaration().getContainer());
        var pull = assertInstanceOf(Tree.InvocationExpression.class, reversal.nextChoice().getRightTerm());
        assertSame(reversal.getElement().getDeclarationModel(),
                assertInstanceOf(Tree.QualifiedMemberExpression.class, pull.getPrimary()).getDeclaration());
        var argument = assertInstanceOf(Tree.ListedArgument.class, pull.getPositionalArgumentList().getPositionalArguments().getFirst());
        assertInstanceOf(Tree.PostfixDecrementOp.class, argument.getExpression().getTerm());
        assertInstanceOf(Tree.IsCondition.class, reversal.nullAssertion().getConditionList().getConditions().getFirst());
    }

    @Test void reverseSpanUsesOriginalTranslationsAndVirtualSlot() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("reverse-span.ceylon", "", """
            Integer?[] bounds(Integer?[] xs, Integer from, Integer to) => xs.reversed[from..to];
            Integer?[](Integer,Integer) retain(Integer?[] xs) => xs.reversed.span;
            Integer?[] trim(Integer?[] xs) => xs.reversed.trim((Integer n) => n == 0);
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var sequences = checked.executableSequences();
        var reverse = sequences.reversal();
        assertSame(sequences.span().root(), reverse.span().getRefinedDeclaration());
        var span = (Tree.SpecifierStatement) reverse.reverse().bodies().stream()
                .filter(body -> VerifiedSequences.declaration(body) == reverse.span()).findFirst().orElseThrow();
        var index = assertInstanceOf(Tree.IndexExpression.class, span.getSpecifierExpression().getExpression().getTerm());
        assertInstanceOf(Tree.Outer.class, index.getPrimary());
        var range = assertInstanceOf(Tree.ElementRange.class, index.getElementOrRange());
        var bounds = List.of(range.getLowerBound(), range.getUpperBound());
        for (int i = 0; i < bounds.size(); i++) {
            var call = assertInstanceOf(Tree.InvocationExpression.class, bounds.get(i).getTerm());
            assertSame(reverse.outerIndex().getDeclarationModel(),
                    assertInstanceOf(Tree.BaseMemberExpression.class, call.getPrimary()).getDeclaration());
            var argument = assertInstanceOf(Tree.ListedArgument.class, call.getPositionalArgumentList().getPositionalArguments().getFirst());
            assertSame(reverse.span().getFirstParameterList().getParameters().get(i).getModel(),
                    assertInstanceOf(Tree.BaseMemberExpression.class, argument.getExpression().getTerm()).getDeclaration());
        }
        assertSame(sequences.trim().sequential().getDeclarationModel(),
                reverse.reverse().declaration().getMember("trim", null, false));
        assertSame(sequences.tails().rest().getRefinedDeclaration(),
                reverse.reverse().declaration().getMember("rest", null, false).getRefinedDeclaration());
    }

    @Test void iterableCollectAppliesTheVerifiedMapAndSequenceContract() {
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("collect.ceylon", "", """
            [String?+] exact({Integer+} xs, String?(Integer) f) => xs.collect(f);
            String?[] maybe({Integer*} xs, String?(Integer) f) => xs.collect(f);
            Callable<[String?+],[String?(Integer)]> retainExact({Integer+} xs) => xs.collect<String?>;
            Callable<String?[],[String?(Integer)]> retainMaybe({Integer*} xs) => xs.collect<String?>;
            """)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var iterable = checked.executableStreamUnits().getLast();
        var collect = iterable.collect();
        var model = collect.method().getDeclarationModel();
        assertSame(checked.executableSequences().collect().root(), model);
        assertSame(iterable.declaration().getDirectMember("map", null, false),
                ((Tree.BaseMemberExpression) collect.map().getPrimary()).getDeclaration());
        assertSame(iterable.sequence().method().getDeclarationModel(),
                ((Tree.QualifiedMemberExpression) collect.sequence().getPrimary()).getDeclaration());
        assertEquals(936, collect.sequence().getToken().getLine());
        var tree = checked.units().getFirst().compilationUnit();
        var unit = tree.getUnit();
        var element = unit.getOptionalType(unit.getStringType());
        var nonempty = unit.getSequenceType(element);
        var maybe = unit.getSequentialType(element);
        for (int i = 0; i < tree.getDeclarations().size(); i++) {
            var declaration = (Tree.MethodDeclaration) tree.getDeclarations().get(i);
            var result = declaration.getSpecifierExpression().getExpression().getTerm();
            var type = i < 2 ? result.getTypeModel() : unit.getCallableReturnType(result.getTypeModel());
            if (i % 2 == 0) {
                assertTrue(type.isExactly(nonempty));
            } else {
                assertTrue(type.isSubtypeOf(maybe));
                assertFalse(type.isSubtypeOf(nonempty));
            }
            var member = (Tree.QualifiedMemberExpression) (result instanceof Tree.InvocationExpression call ? call.getPrimary() : result);
            assertSame(model, member.getDeclaration());
        }
    }
}
