package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class TupleCompilerTest extends StreamCompilerTestSupport {
    @Test void tupleLetEvaluatesOnceAndBindsCheckedPositionsWithoutReadingHalves() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer cut) {
                    print("rhs");
                    return xs.slice(cut);
                }
                Integer[][2] pair(Integer[] first, Integer[] second) => [first,second];
                Integer[] firstBinding(Integer[][2] p) { let ([a,b] = p); return a; }
                Integer[] secondBinding(Integer[][2] p) { let ([a,b] = p); return b; }
                void show(Integer[] xs) { for (x in xs) { print(x); } }
                shared void run() {
                    value terminal = {2,3}.sequence().append({4,5}.sequence());
                    let ([before,after] = split([0,1,*terminal],2));
                    show(before);
                    show(after);
                    let ([number,word] = [7,"tag"]);
                    print(number+1);
                    print(word);
                    Integer? missing = null;
                    let ([maybe,tail] = [missing,9]);
                    print(maybe else -1);
                    print(tail);
                    value tagged = ["tag",1,2].slice(1);
                    let ([head,rest] = tagged);
                    if (is String label = head.first) { print(label); }
                    if (is Integer n = rest.first) { print(n); }
                }
                """;
        var output = temp.resolve("tuple-let");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                rhs
                0
                1
                2
                3
                4
                5
                8
                tag
                -1
                9
                tag
                1
                """, run.output());
    }

    @Test void tupleLetStopsFollowingStatementsWhenTheRightHandSideThrows() throws Exception {
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", """
                [Integer,String] make(Integer divisor) {
                    print("rhs");
                    return [1/divisor,"tag"];
                }
                shared void run() {
                    print("before");
                    let ([number,word] = make(0));
                    print(word);
                }
                """)), RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("tuple-let-failure")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().startsWith("before\nrhs\n"), run.output());
        assertTrue(run.output().contains("ArithmeticException"), run.output());
        assertFalse(run.output().lines().anyMatch(line -> line.equals("tag")), run.output());
    }

    @Test void tupleSplitUsesOriginalPairOrderAndPreservesPhysicalHalves() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [] vacant() => [];
                [Integer,Integer] closed() => [7,8];
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer?+] nullableTail(Integer? item) => {item,3}.sequence();
                Integer[][2] splitWide(Integer[] xs, Integer cut) => xs.slice(cut);
                Integer[][2] splitExact([Integer,Integer,Integer+] xs, Integer cut) => xs.slice(cut);
                Integer?[][2] splitNullable(Integer?[] xs) => xs.slice(1);
                Integer[] before(Integer[][2] pair) => pair.first;
                Integer[] after(Integer[][2] pair) => pair[1];
                void show(Integer[] xs) { for (item in xs) { print(item); } }
                void showBoth(Integer[][2] pair) {
                    show(before(pair));
                    show(after(pair));
                }
                <String|Integer>[][2] tagged([String,Integer,Integer] xs) => xs.slice(1);
                void showTagged(<String|Integer>[][2] pair) {
                    if (is String label = pair.first.first) { print(label); }
                    if (is Integer n = pair[1].first) { print(n); }
                }
                shared void run() {
                    value joined = left().append(right());
                    value opened = pack(joined);
                    showBoth(splitWide(opened,2));
                    showBoth(splitExact(opened,2));
                    showBoth(splitWide(closed(),0));
                    showBoth(closed().slice(0));
                    showBoth(splitWide(left(),0));
                    showBoth(splitWide(joined,2));
                    print(before(splitWide([],0)).size);
                    print(after(splitWide([],0)).size);
                    showTagged(tagged(["tag",1,2]));
                    value nullable = [0,null];
                    value parts = nullable.slice(1);
                    for (item in parts.first) { print(item else -9); }
                    for (item in parts[1]) { print(item else -9); }
                    value openNullable = splitNullable([0,*nullableTail(null)]);
                    for (item in openNullable.first) { print(item else -9); }
                    for (item in openNullable[1]) { print(item else -9); }
                    showBoth(splitWide(packMaybe([]),2));
                }
                """;
        var output = temp.resolve("tuple-split");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                0
                1
                2
                3
                4
                5
                0
                1
                2
                3
                4
                5
                7
                8
                7
                8
                2
                3
                2
                3
                4
                5
                0
                0
                tag
                1
                0
                -9
                0
                -9
                3
                0
                1
                """, run.output());
    }

    @Test void openTupleMeasureDispatchesAtAndAcrossThePrefixBoundary() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [] vacant() => [];
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer?+] nullableTail(Integer? item) => {item,3}.sequence();
                Integer[] bracket([Integer,Integer,Integer+] xs, Integer from, Integer length) => xs[from:length];
                Integer[] direct([Integer,Integer,Integer+] xs, Integer from, Integer length) => xs.measure(from,length);
                void show(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = pack(left().append(right()));
                    show(bracket(xs,2,2));
                    show(direct(xs,1,3));
                    show(bracket(xs,4,99));
                    show(direct(xs,0,2));
                    show(packMaybe([])[0:99]);
                    show(pack(left())[3:1]);
                    value nullable = [0,1,*nullableTail(null)];
                    for (item in nullable[1:3]) { print(item else -9); }
                    show(bracket(xs,-1,-9223372036854775808));
                    print(direct(xs,2,0).size);
                }
                """;
        var output = temp.resolve("open-tuple-measure");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                3
                1
                2
                3
                4
                5
                0
                1
                0
                1
                3
                1
                -9
                3
                0
                1
                2
                3
                4
                5
                0
                """, run.output());
    }

    @Test void openTupleMeasureUsesJoinCreatedByNativeAppend() throws Exception {
        objects.execute("""
                shared void run() {
                    value source = [0,1,*{2,3}.sequence()];
                    value extended = source.append({4,5}.sequence());
                    for (item in extended[1:3]) { print(item); }
                }
                """, "1\n2\n3\n");
    }

    @Test void openTupleSpansDispatchToTheTerminalAndReverseAfterCrossing() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer,Integer] closed() => [6,7];
                Integer[] full([Integer,Integer] items) => items[0..1];
                Integer[] bracket([Integer,Integer,Integer+] items, Integer low, Integer high) => items[low..high];
                Integer[] direct([Integer,Integer,Integer+] items, Integer low, Integer high) => items.span(low,high);
                [Integer+] suffix([Integer,Integer,Integer+] items) => items[2...];
                [Integer+] narrowerSuffix([Integer?,Integer,Integer+] items) => items[2...];
                [Integer,Integer+] exact([Integer,Integer,Integer+] items) => items[1...];
                Integer[] directSuffix([Integer,Integer,Integer+] items) => items.spanFrom(2);
                Integer[] prefix([Integer,Integer,Integer+] items) => items[...3];
                Integer[] directPrefix([Integer,Integer,Integer+] items) => items.spanTo(3);
                Integer[] emptyTerminal(Integer[] tail) => packMaybe(tail)[1..7];
                [Integer?+] nullableTail(Integer? n) => {n,3}.sequence();
                void show(Integer[] items) { for (x in items) { print(x); } }
                shared void run() {
                    value joined = left().append(right());
                    value xs = pack(joined);
                    show(bracket(xs,2,3));
                    show(direct(xs,5,4));
                    show(bracket(xs,1,3));
                    show(direct(xs,3,1));
                    print(suffix(xs).first);
                    print(exact(xs).first);
                    print(narrowerSuffix([null,1,*left()]).first);
                    show(directSuffix(xs));
                    show(prefix(xs));
                    show(directPrefix(xs));
                    show(emptyTerminal([]));
                    show(pack(left())[3..1]);
                    value nullable = [0,1,*nullableTail(null)];
                    for (x in nullable[3..1]) { print(x else -9); }
                    show([1,2].append({3}.sequence()).spanFrom(1));
                }
                """;
        var output = temp.resolve("open-tuple-span");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                3
                5
                4
                1
                2
                3
                3
                2
                1
                2
                1
                2
                2
                3
                4
                5
                0
                1
                2
                3
                0
                1
                2
                3
                1
                3
                2
                1
                3
                -9
                1
                2
                3
                """, run.output());
    }

    @Test void openTupleSpanFollowsJoinCreatedByNativeAppend() throws Exception {
        objects.execute("""
                shared void run() {
                    value source = [0,1,*{2,3}.sequence()];
                    value extended = source.append({4,5}.sequence());
                    for (item in extended[3..1]) { print(item); }
                }
                """, "3\n2\n1\n");
    }

    @Test void tupleReversalUsesOriginalViewAndDefersTerminalReads() throws Exception {
        String fixture = """
                [Integer,Integer?*] pack(Integer?[] terminal) => [0,*terminal];
                [Integer?+] reverseTuple([Integer,Integer?*] items) => items.reversed;
                [Integer?+] reverseView([Integer?+] items) => items.reversed;
                Iterator<Integer?> openView([Integer?+] items) => items.iterator();
                Integer? pullView(Iterator<Integer?> cursor) {
                    if (!is Finished next = cursor.next()) { return next; }
                    return -8;
                }
                [Integer?+] nullableTail(Integer? n) => {n}.sequence();
                void showView([Integer?+] items) {
                    print(items.first else -9);
                    print(items.last else -9);
                    print(items[1] else -9);
                    print(items.size);
                    for (item in items) { print(item else -9); }
                }
                shared void run() {
                    value closed = [0,1].reversed;
                    for (item in closed) { print(item); }
                    value closedNullable = [0,null].reversed;
                    showView(closedNullable);
                    showView(reverseTuple(pack([])));
                    value tail = nullableTail(2).append({null,3}.sequence());
                    value reversed = reverseTuple(pack(tail));
                    showView(reversed);
                    showView(reversed);
                    showView(reverseView(reversed));
                }
                """;
        var output = temp.resolve("tuple-reversal");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                0
                -9
                0
                0
                2
                -9
                0
                0
                0
                -9
                1
                0
                3
                0
                -9
                4
                3
                -9
                2
                0
                3
                0
                -9
                4
                3
                -9
                2
                0
                0
                3
                2
                4
                0
                2
                -9
                3
                """, run.output());
    }

    @Test void nativeTupleAppendCopiesOrDelegatesThroughTheCheckedSlot() throws Exception {
        String fixture = """
                [String,<String|Integer|Null>*] addTagged([String,Integer*] left, Integer?[] right) => left.append(right);
                [Integer+] addWidened([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] ordinary() => {1,2}.sequence();
                [Integer+] converted() => {1,2}.sequence().tuple();
                [Integer+] joined() => {1}.sequence().append({2}.sequence());
                [String] tag() => ["tag"];
                [String,Integer*] openOrdinary() => ["tag", *ordinary()];
                [String,Integer*] openJoined() => ["tag", *joined()];
                [String,Integer*] packed(Integer[] values) => ["packed", *values];
                [String,Integer*] leadingPack(Integer[] values) => values.withLeading("leading");
                [] canonical() => [];
                Integer? optional(Integer item) => item;
                void tagged([String,<String|Integer|Null>*] items) {
                    String head = items.first;
                    print(head);
                    for (item in items.rest) {
                        if (is String item) { print(item); } else { print(item else -9); }
                    }
                }
                shared void run() {
                    tagged(addTagged(tag(), {3,null,4}.sequence()));
                    tagged(addTagged(openOrdinary(), {optional(5),6}.sequence()));
                    tagged(addTagged(openJoined(), {optional(7),8}.sequence()));
                    for (item in addWidened(converted(), {9}.sequence())) { print(item); }
                    for (item in addWidened(ordinary(), {9}.sequence())) { print(item); }
                    for (item in openJoined().rest) { print(item); }
                    value copied = tag().append(joined());
                    print(copied.first);
                    for (item in copied.rest) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    for (item in [1].append({null,4}.sequence())) { print(item else -9); }
                    value saved = ordinary();
                    print(packed(saved.reversed).first);
                    tagged(packed(saved).append({3}.sequence()));
                    print(leadingPack(saved.reversed).first);
                    tagged(leadingPack(saved).append({4}.sequence()));
                }
                """;
        var output = temp.resolve("native-tuple-append");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                tag
                3
                -9
                4
                tag
                1
                2
                5
                6
                tag
                1
                2
                7
                8
                1
                2
                9
                1
                2
                9
                1
                2
                tag
                1
                2
                1
                -9
                4
                packed
                packed
                1
                2
                3
                leading
                leading
                1
                2
                4
                """, run.output());
    }

    @Test void tupleConversionUsesCheckedOwnerAndNativeCopyRules() throws Exception {
        String fixture = """
                class Point() {}
                Point point() => Point();
                [] canonical() => [];
                [Point?+] snapshot(Point left, Point right) => {left,null,right}.sequence();
                [Point?+] reverse([Point?+] items) => items.reversed;
                [Point?+] convert([Point?+] items) => items.tuple();
                [Point?+] pass([Point?+] items) => items;
                Point?[] tail([Point?+] items) => items.rest;
                Point?[] skip([Point?+] items) => let (tag=0) tail(pass(items));
                [String,Point?*] repack([Point?+] items) => ["tag",*skip(items)];
                Point? first([Point?+] items) => items.first;
                Integer read([Integer+] items, Integer index) => items[index] else 0;
                [Integer+] convertIntegers([Integer+] items) => items.tuple();
                [Integer+] fromRange(Integer start, Integer count) {
                    if (is Range<Integer> range = start:count) {
                        if (nonempty tail = range.spanFrom(0)) { return convertIntegers(tail); }
                    }
                    return {0}.sequence().tuple();
                }
                [Integer+] fromOpen(Integer start, Integer count) {
                    if (is Range<Integer> range = start:count) {
                        if (nonempty tail = range.spanFrom(0)) { return [-1,*tail].tuple(); }
                    }
                    return {0}.sequence().tuple();
                }
                [Integer+] convertFixed([Integer,Integer] items) => items.tuple();
                [Integer,Integer] fixed() => [1,2];
                shared void run() {
                    value values = snapshot(point(), point());
                    value converted = pass(convert(reverse(values)));
                    print(converted.size);
                    value saved = skip(converted);
                    for (item in saved) {
                        if (exists item) { print("point"); } else { print("null"); }
                    }
                    for (item in saved) {
                        if (exists item) { print("point"); } else { print("null"); }
                    }
                    if (nonempty saved) { print(saved.rest.size); }
                    print(values[1..2].size);
                }
                """;
        var output = temp.resolve("tuple-conversion");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.runJava("-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("3\nnull\npoint\nnull\npoint\n1\n2\n", run.output());
    }

    @Test void fixedTupleTraversalOnlyDemandsSlotsAndCanonicalSentinels() throws Exception {
        String fixture = """
                [Integer, Null] make() => [9, null];
                [Null] tail([Integer, Null] pair) => pair.rest;
                [] emptyTail([Null] one) => one.rest;
                [] canonical() => [];
                Iterator<Integer|Null> open([Integer, Null] pair) => pair.iterator();
                Integer[] widen([Integer,Integer] pair) => pair;
                Integer[] through(Integer[] items) => items;
                Iterator<Integer> widened({Integer*} input) => input.iterator();
                Iterator<Null> emptyCursor() => [].iterator();
                shared void run() {
                    value pair = make();
                    for (item in pair) {
                        if (exists item) { print(item); }
                        else { print("null"); }
                    }
                    value only = [4, 5];
                    value it = widened(through(widen(only)));
                    if (!is Finished item = it.next()) { print(item); }
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("tuple-traversal")));
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.runJava("-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("9\nnull\n4\n", run.output());
    }

    @Test void closedTupleMeasurePreservesNativeWraparoundAndTerminalEffects() throws Exception {
        String fixture = """
                [Integer,Integer,Integer] input() => [7,8,9];
                [Integer?,Integer,Integer] nullableInput() => [null,8,9];
                [] vacant() => [];
                Integer[] bracket([Integer,Integer,Integer] xs, Integer start, Integer count) => xs[start:count];
                Integer[] direct([Integer,Integer,Integer] xs, Integer start, Integer count) => xs.measure(start,count);
                Integer?[] nullableMeasure([Integer?,Integer,Integer] xs) => xs[0:2];
                void showMeasure(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = input();
                    showMeasure(bracket(xs,-1,3));
                    showMeasure(bracket(xs,1,99));
                    print(bracket(xs,7,1).size);
                    showMeasure(direct(xs,-1,-9223372036854775808));
                    print(direct(xs,2147483648,1).size);
                    value nullable = nullableMeasure(nullableInput());
                    print(nullable[0] else -1);
                    print(nullable[1] else -1);
                    value tagged = ["tag",8,9];
                    for (part in tagged[0:2]) {
                        if (is String part) { print(part); } else { print(part); }
                    }
                }
                """;
        var output = temp.resolve("closed-tuple-measure");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                7
                8
                8
                9
                0
                7
                8
                9
                0
                -1
                8
                tag
                8
                """, run.output());
    }

    @Test void closedTupleDirectionalSpansPreserveTypedSuffixAndGuardOrder() throws Exception {
        String fixture = """
                [String,Integer,Integer] tagged() => ["tag",1,2];
                [] vacant() => [];
                [Integer,Integer] exactSuffix([String,Integer,Integer] xs) => xs[1...];
                [String,Integer,Integer] zeroSuffix([String,Integer,Integer] xs) => xs[0...];
                Integer firstSuffix([Integer,Integer] suffix) => suffix.first;
                <String|Integer>[] suffixBracket([String,Integer,Integer] xs, Integer bound) => xs[bound...];
                <String|Integer>[] suffixMethod([String,Integer,Integer] xs, Integer bound) => xs.spanFrom(bound);
                <String|Integer>[] prefixBracket([String,Integer,Integer] xs, Integer bound) => xs[...bound];
                <String|Integer>[] prefixMethod([String,Integer,Integer] xs, Integer bound) => xs.spanTo(bound);
                void showParts(<String|Integer>[] xs) {
                    for (item in xs) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                }
                shared void run() {
                    value xs = tagged();
                    [Integer,Integer] saved = xs[1...];
                    Integer n = saved.first;
                    print(n);
                    print(firstSuffix(exactSuffix(xs)));
                    showParts(prefixBracket(xs,1));
                    showParts(prefixMethod(xs,1));
                    showParts(suffixBracket(xs,2));
                    showParts(suffixMethod(xs,2));
                    [] beyond = xs[2147483648...];
                    print(beyond.size);
                }
                """;
        var output = temp.resolve("directional-tuple");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                1
                tag
                1
                tag
                1
                2
                2
                0
                """, run.output());
    }

    @Test void closedTupleInclusiveSpansPreserveNativeCopyAndFailureOrder() throws Exception {
        String fixture = """
                [Integer,Integer,Integer] input() => [1,2,3];
                [Integer?,Integer,Integer] nullableInput() => [null,2,3];
                [] vacant() => [];
                Integer[] bracket([Integer,Integer,Integer] xs, Integer low, Integer high) => xs[low..high];
                Integer[] direct([Integer,Integer,Integer] xs, Integer low, Integer high) => xs.span(low,high);
                Integer?[] nullableSpan([Integer?,Integer,Integer] xs) => xs[2..0];
                [Integer,Integer,Integer] observe([Integer,Integer,Integer] xs) {
                    print("receiver");
                    return xs;
                }
                Integer bound(String name, Integer n) {
                    print(name);
                    return n;
                }
                void showSpan(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = input();
                    showSpan(observe(xs)[bound("first",0)..bound("last",2147483648)]);
                    showSpan(direct(xs,1,0));
                    print(bracket(xs,7,9).size);
                    value tag = ["tag",1,2];
                    for (item in tag[2..0]) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    for (item in tag[-2..0]) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    value reversed = nullableSpan(nullableInput());
                    print(reversed[0] else -1);
                    print(reversed[2] else -1);
                }
                """;
        var output = temp.resolve("closed-tuple-span");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                first
                last
                1
                2
                3
                2
                1
                0
                2
                1
                tag
                tag
                3
                -1
                """, run.output());
    }

}
