package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class SequenceCompilerTest extends StreamCompilerTestSupport {
    @Test void joinedSequenceRetainsOperandsAndExecutesOriginalReads() throws Exception {
        String fixture = """
                [Integer+] appendRequired([Integer+] left, Integer[] right) => left.append(right);
                Integer[] appendMaybe(Integer[] left, Integer[] right) => left.append(right);
                Integer[] prependMaybe(Integer[] left, Integer[] right) => left.prepend(right);
                Integer?[] exactAppend(Integer?[] values) => [].append(values);
                Integer?[] exactPrepend(Integer?[] values) => [].prepend(values);
                [Integer?+] appendNullable([Integer?+] left, Integer?[] right) => left.append(right);
                [Integer+] leftItems() => {1,2}.sequence();
                [Integer+] rightItems() => {3,4}.sequence();
                [Integer?+] nullableItems() => {7,null}.sequence();
                [] canonical() => [];
                Integer sizeOf(Integer[] values) => values.size;
                Iterator<Integer> cursorOf(Integer[] values) => values.iterator();
                Integer? indexOf(Integer[] values, Integer index) => values.getFromFirst(index);
                void replay(Integer[] values) { for (item in values) { print(item); } }
                [Integer+] observed([Integer+] values, String label) {
                    print(label);
                    return values;
                }
                shared void run() {
                    value left = leftItems();
                    value right = rightItems();
                    [].append([]);
                    [].prepend([]);
                    value appended = observed(left, "left").append(observed(right, "right"));
                    value prepended = prependMaybe(right, left);
                    print(appended.size);
                    print(appended.first);
                    print(appended.last);
                    print(appended[-1] else -9);
                    print(appended[1] else -9);
                    print(indexOf(appended, 2) else -9);
                    print(appended[4] else -9);
                    replay(appended);
                    replay(prepended);
                    if (nonempty trusted = prepended) {
                        replay(appendRequired(trusted, {5}.sequence()));
                    }
                    value nullable = appendNullable(nullableItems(), {null,8}.sequence());
                    for (item in nullable) { print(item else -9); }
                    print(nullable[1] else -9);
                    print(nullable[2] else -9);
                    print(leftItems()[0..1].size);
                }
                """;
        var output = temp.resolve("joined-sequence");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                4
                1
                4
                -9
                2
                3
                -9
                1
                2
                3
                4
                1
                2
                3
                4
                1
                2
                3
                4
                5
                7
                -9
                -9
                8
                -9
                -9
                2
                """, run.output());
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
    }

    @Test void joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls() throws Exception {
        String fixture = """
                [Integer+] joinViews([Integer+] left, Integer[] right) => left.append(right);
                Integer[] cutViews(Integer[] items, Integer from, Integer to) => items.sublist(from,to);
                Integer[] reverseViews(Integer[] items) => items.reversed;
                Iterator<Integer> cursorViews(Integer[] items) => items.iterator();
                Integer?[] nullableViews(Integer?[] items) => items.sublist(1,2).reversed;
                Array<Integer> copyViews(Integer[] items) => Array(items);
                Array<Integer?> copyNullableViews(Integer?[] items) => Array(items);
                [] viewEmpty() => [];
                [Integer+] viewLeft() => {1,2}.sequence();
                [Integer+] viewRight() => {3,4}.sequence();
                void showViews(Integer[] items) {
                    for (item in items) { print(item); }
                }
                Integer[] observeViewReceiver(Integer[] items) {
                    print("receiver");
                    return items;
                }
                Integer viewBound(String name, Integer bound) {
                    print(name);
                    return bound;
                }
                Integer[] cutWithEffects(Integer[] items, Integer() from, Integer() to)
                    => observeViewReceiver(items).sublist(from(),to());
                shared void run() {
                    value joined = joinViews(viewLeft(),viewRight());
                    value nested = joinViews(joined,{5}.sequence());
                    value cut = cutWithEffects(joined, () => viewBound("from",1), () => viewBound("to",2));
                    print(cut.size);
                    print(cut[0] else -1);
                    print(cut[1] else -1);
                    print(cut[2] else -1);
                    showViews(cut);
                    showViews(cut);
                    value reverseJoin = reverseViews(joined);
                    showViews(reverseJoin);
                    showViews(reverseViews(reverseJoin));
                    showViews(cutViews(nested,2,4));
                    if (nonempty cut) {
                        for (item in copyViews(cut.reversed)) { print(item); }
                    }
                    value reverseCut = reverseViews(cut);
                    for (item in copyViews(reverseViews(reverseCut))) { print(item); }
                    for (item in copyViews(reverseViews(viewLeft()))) { print(item); }
                    for (item in copyViews(viewRight())) { print(item); }
                    print(copyViews(cutViews(joined,7,8)).size);
                    print(reverseViews([]).size);
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (item in copyNullableViews(nullableViews(nullable))) { print(item else -9); }
                }
                """;
        var output = temp.resolve("joined-views");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                from
                to
                2
                2
                3
                -1
                2
                3
                2
                3
                4
                3
                2
                1
                1
                2
                3
                4
                3
                4
                5
                3
                2
                2
                3
                2
                1
                3
                4
                0
                0
                8
                -9
                """, run.output());
    }

    @Test void joinedSequenceSpanRetainsSeamsAndExecutesOriginalFallback() throws Exception {
        String fixture = """
                [Integer+] joinSpan([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] leftSpan() => {1,2}.sequence();
                [Integer+] rightSpan() => {3,4}.sequence();
                [Integer+] ordinarySpan() => {1,2,3,4}.sequence();
                [] emptySpan() => [];
                Integer[] indexedSpan(Integer[] items, Integer from, Integer to) => items[from..to];
                Integer[] directSpan(Integer[] items, Integer from, Integer to) => items.span(from,to);
                Integer?[] nullableSpan(Integer?[] items, Integer from, Integer to) => items[from..to];
                Integer[](Integer,Integer) retainedSpan(Integer[] items) => items.span;
                Integer[] observeSpan(Integer[] items, String label) {
                    print(label);
                    return items;
                }
                Integer markSpan(String label, Integer bound) {
                    print(label);
                    return bound;
                }
                void showSpan(Integer[] items) {
                    print(items.size);
                    if (nonempty items) {
                        print(items[0]);
                        for (item in items) { print(item); }
                    }
                }
                shared void run() {
                    value original = joinSpan(leftSpan(),rightSpan());
                    value forward = observeSpan(original,"index")[markSpan("from",1)..markSpan("to",2)];
                    value backward = observeSpan(original,"direct").span(markSpan("from",2),markSpan("to",1));
                    showSpan(forward);
                    showSpan(backward);
                    showSpan(forward);
                    showSpan(indexedSpan(original,-4,1));
                    showSpan(indexedSpan(original,2,8));
                    showSpan(directSpan(original,0,3));
                    showSpan(directSpan(original,3,0));
                    showSpan(indexedSpan(original,-5,-2));
                    showSpan(directSpan(original,8,6));
                    showSpan(indexedSpan(original,1,1));
                    showSpan(directSpan(ordinarySpan(),0,3));
                    showSpan(retainedSpan(ordinarySpan())(1,2));
                    showSpan(original);
                    value nested = joinSpan(joinSpan(joinSpan(leftSpan(),rightSpan()),{5}.sequence()),{6}.sequence());
                    value across = indexedSpan(nested,3,5);
                    print(across[1] else -1);
                    showSpan(across);
                    showSpan(indexedSpan(nested,4,2));
                    for (item in Array(backward.sublist(0,1))) { print(item); }
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (item in nullableSpan(nullable,1,2)) { print(item else -9); }
                }
                """;
        var output = temp.resolve("joined-span");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                index
                from
                to
                direct
                from
                to
                2
                2
                2
                3
                2
                3
                3
                2
                2
                2
                2
                3
                2
                1
                1
                2
                2
                3
                3
                4
                4
                1
                1
                2
                3
                4
                4
                4
                4
                3
                2
                1
                0
                0
                1
                2
                2
                4
                1
                1
                2
                3
                4
                2
                2
                2
                3
                4
                1
                1
                2
                3
                4
                5
                3
                4
                4
                5
                6
                3
                5
                5
                4
                3
                3
                2
                -9
                8
                """, run.output());
    }

    private static Object spanOperand(ClassLoader loader, Class<?> type, String sizeSlot,
                                      String side, List<String> trace, RuntimeException failure) {
        return java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{type}, (proxy, method, args) -> {
            assertEquals(sizeSlot, method.getName());
            trace.add(side);
            if (failure != null) throw failure;
            return 2L;
        });
    }

    @Test void joinedDirectionalSlicesPreserveCutoverAndVirtualSpan() throws Exception {
        String fixture = """
                [Integer+] joinDirectional([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] leftDirectional() => {1,2}.sequence();
                [Integer+] rightDirectional() => {3,4}.sequence();
                [Integer+] ordinaryDirectional() => {1,2,3,4}.sequence();
                [] emptyDirectional() => [];
                Integer[] prefix(Integer[] xs, Integer to) => xs[...to];
                Integer[] suffix(Integer[] xs, Integer from) => xs[from...];
                Integer[] measureIndex(Integer[] xs, Integer from, Integer length) => xs[from:length];
                Integer[] prefixDirect(Integer[] xs, Integer to) => xs.spanTo(to);
                Integer[] suffixDirect(Integer[] xs, Integer from) => xs.spanFrom(from);
                Integer[] measureDirect(Integer[] xs, Integer from, Integer length) => xs.measure(from,length);
                Integer[] observedDirectional(Integer[] xs, String name) {
                    print(name);
                    return xs;
                }
                Integer directionalBound(String name, Integer endpoint) {
                    print(name);
                    return endpoint;
                }
                void showDirectional(String name, Integer[] xs) {
                    print(name);
                    for (x in xs) { print(x); }
                }
                Integer? readDirectional(Integer[] xs, Integer index) => xs[index];
                shared void run() {
                    value left = leftDirectional();
                    value xs = joinDirectional(left,rightDirectional());
                    value cutover = left.size;
                    showDirectional("prefix", observedDirectional(xs,"prefix receiver")[...directionalBound("to",cutover-1)]);
                    showDirectional("suffix", observedDirectional(xs,"suffix receiver").spanFrom(directionalBound("from",cutover)));
                    value across = observedDirectional(xs,"measure receiver")
                        [directionalBound("from",cutover-1):directionalBound("length",cutover)];
                    showDirectional("across", across);
                    print(readDirectional(across,1) else -1);
                    showDirectional("prefix miss", prefixDirect(xs,2));
                    showDirectional("suffix miss", suffix(xs,1));
                    showDirectional("redispatch", measureDirect(xs,-1,3));
                    print(prefix(xs,-1).size);
                    print(suffixDirect(xs,4).size);
                    print(measureIndex(xs,1,0).size);
                    print(measureDirect(xs,1,-1).size);
                    print(measureIndex([],0,1).size);
                    showDirectional("wrapped", measureIndex(xs,3,9223372036854775807));
                    showDirectional("native", measureIndex(ordinaryDirectional(),3,9223372036854775807));
                    value nested = joinDirectional(xs,{5}.sequence());
                    showDirectional("nested", prefixDirect(nested,xs.size-1));
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (x in nullable.measure(1,2)) { print(x else -9); }
                }
                """;
        var output = temp.resolve("joined-directional");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                prefix receiver
                to
                prefix
                1
                2
                suffix receiver
                from
                suffix
                3
                4
                measure receiver
                from
                length
                across
                2
                3
                3
                prefix miss
                1
                2
                3
                suffix miss
                2
                3
                4
                redispatch
                1
                2
                0
                0
                0
                0
                0
                wrapped
                4
                3
                2
                1
                native
                nested
                1
                2
                3
                4
                -9
                8
                """, run.output());
    }

    @Test void joinedSplitPreservesSeamAndRedispatchesThroughTheOriginalDefault() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[][2] exactSplit([Integer+] xs, Integer index) => xs.slice(index);
                Integer?[][2] nullableSplit(Integer?[] xs, Integer index) => xs.slice(index);
                [Integer+] joinForSplit([Integer+] a, [Integer+] b) => a.append(b);
                [Integer+] leftInput() => {1,2}.sequence();
                [Integer+] rightInput() => {3,4}.sequence();
                [] vacantInput() => [];
                Integer[] splitHead(Integer[][2] pair) => pair.first;
                Integer[] splitTail(Integer[][2] pair) => pair[1];
                void showSplit(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value joined = joinForSplit(leftInput(),rightInput());
                    value seam = split(joined,2);
                    showSplit(splitHead(seam));
                    showSplit(splitTail(seam));
                    value off = leftInput().append(rightInput()).slice(1);
                    showSplit(off[0]);
                    showSplit(off[1]);
                    value nested = joinForSplit(joined,{5,6}.sequence());
                    showSplit(splitHead(exactSplit(nested,4)));
                    value nullable = nullableSplit({null,8}.sequence().append({9,null}.sequence()),1);
                    print(nullable.first[0] else -1);
                    print(nullable[1][0] else -1);
                    print(nullable[1][1] else -1);
                    print(nullable[1][2] else -1);
                    print(split(split(joined,0)[1],2).first.size);
                    print(split(leftInput(),1).first.size);
                    print(split([],0)[1].size);
                }
                """;
        var output = temp.resolve("joined-split");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                2
                3
                4
                1
                2
                3
                4
                1
                2
                3
                4
                -1
                8
                9
                -1
                2
                1
                0
                """, run.output());
    }

    @Test void checkedJoinSplitKeepsItsOriginalSeamAndOperands() throws Exception {
        String fixture = """
                Integer? optional(Integer n) => n;
                Integer? missing() => null;
                [Integer?+] leftInputs() => {optional(7),missing()}.sequence();
                [Integer?+] rightInputs() => {optional(11),optional(13)}.sequence();
                [] noInputs() => [];
                [Integer?+] marked(String label, [Integer?+] input) {
                    print(label);
                    return input;
                }
                Integer markedCut(Integer index) {
                    print("cut");
                    return index;
                }
                [Integer?+] combine([Integer?+] left, Integer?[] right)
                        => left.append { elements=right; };
                Integer?[] before(Integer?[] left, Integer?[] right) => left.prepend(right);
                Integer?[][2] divide(Integer?[] input, Integer key) => input.slice { index=key; };
                shared void run() {
                    value left = leftInputs();
                    value right = rightInputs();
                    value joined = combine(marked("left",left),marked("right",right));
                    value seam = divide(joined,markedCut(2));
                    for (n in seam.first) { print(n else -1); }
                    for (n in seam[1]) { print(n else -1); }
                    value within = divide(joined,1);
                    for (n in within[1]) { print(n else -1); }
                    print(combine(left,noInputs()).size);
                    print(before(noInputs(),right).size);
                }
                """;
        var output = temp.resolve("checked-join-split");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("left\nright\ncut\n7\n-1\n11\n13\n-1\n11\n13\n2\n2\n", run.output());
    }

    @Test void ordinarySequenceSplitExecutesOriginalBodiesInOrder() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
                Integer[][2] splitExact([Integer+] xs, Integer cut) => xs.slice(cut);
                Integer?[][2] splitNullable(Integer?[] xs, Integer cut) => xs.slice(cut);
                [][2] splitEmpty(Integer cut) => [].slice(cut);
                [Integer+] input() => {1,2,3,4}.sequence();
                [] emptyInput() => [];
                Integer[] observedReceiver(Integer[] xs) {
                    print("receiver");
                    return xs;
                }
                Integer observedCut(Integer cut) {
                    print("cut");
                    return cut;
                }
                Integer[][2] observedSplit(Integer[] xs, Integer cut) => observedReceiver(xs).slice(observedCut(cut));
                void showSplitHalf(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value halves = observedSplit(input(), 2);
                    showSplitHalf(halves.first);
                    showSplitHalf(halves[1]);
                    value atMin = split(input(), -9223372036854775808);
                    print(atMin[0].size);
                    print(atMin[1].size);
                    value nullable = splitNullable({null,8,9}.sequence(), 2);
                    print(nullable.first.size);
                    print(nullable.first[0] else -1);
                    print(nullable[0][1] else -1);
                    print(nullable[1][0] else -1);
                    value vacant = splitEmpty(4);
                    [] left = vacant.first;
                    [] right = vacant[1];
                    print(left.size);
                    print(right.size);
                }
                """;
        var output = temp.resolve("ordinary-split");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                cut
                1
                2
                3
                4
                4
                4
                2
                -1
                8
                9
                0
                0
                """, run.output());
    }

    @Test void sequencePairsPreservePositionsAndOwnersThroughHelpers() throws Exception {
        String fixture = """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                [Integer[],Integer[]] relay([Integer[],Integer[]] pair) => pair;
                Integer[] head(Integer[][02] pair) => pair.first;
                Integer[] atZero([Integer[],Integer[]] pair) => pair[0];
                Integer[] tail(Integer[][0_002] pair) => pair[1];
                [Integer+] ordinary() => {1,2}.sequence();
                [Integer+] nested() => ordinary().append({3}.sequence()).append({4}.sequence());
                [] emptyPosition() => [];
                [Integer+] exactHead([Integer+] left) {
                    value pair = [left,[]];
                    [] empty = pair[1];
                    print(empty.size);
                    return pair.first;
                }
                [][2] emptyPair() => [[],[]];
                Integer?[][2] nullablePair([Integer?+] left) => [left,[]];
                [Integer?+] nullableInput() => {null,8}.sequence();
                Integer? nullableAt(Integer?[][2] pair, Integer i) => pair[0][i];
                Integer[] observedPairOperand(Integer[] xs, String label) {
                    print(label);
                    return xs;
                }
                Integer[] checkedPairOperand(Integer[] xs) {
                    if (xs.size > 0) { return xs; }
                    return [];
                }
                Integer[][2] orderedPair(Integer[] first, Integer[] second)
                        => [checkedPairOperand(first), checkedPairOperand(second)];
                void showPairPosition(Integer[] xs) {
                    for (x in xs) { print(x); }
                }
                shared void run() {
                    value pair = relay(boxes(observedPairOperand(nested(),"left"),observedPairOperand([],"right")));
                    showPairPosition(head(pair));
                    print(tail(pair).size);
                    print(atZero(relay(boxes(ordinary(),nested())))[1] else -1);
                    print(tail(relay(boxes([],nested()))).size);
                    print(exactHead(ordinary()).size);
                    value empty = emptyPair();
                    print(empty.first.size);
                    print(empty[1].size);
                    value nullable = nullablePair(nullableInput());
                    print(nullableAt(nullable,0) else -1);
                    print(nullableAt(nullable,1) else -1);
                }
                """;
        var source = new SourceUnit("test.ceylon", "", fixture);
        var output = temp.resolve("sequence-pairs");
        var compiled = CeylonJvmCompiler.compile(List.of(source), RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                1
                2
                3
                4
                0
                2
                4
                0
                2
                0
                0
                -1
                8
                """, run.output());
    }

    @Test void nativeArrayHelpersUseHistoricalSlicesSortAndCopy() throws Exception {
        var result = objects.helper.compile("""
            Array<Integer> suffix(Array<Integer> xs) => xs[1...];
            Array<Integer> span(Array<Integer> xs) => xs[0..1];
            Array<Integer> measure(Array<Integer> xs) => xs[0:1];
            Array<Integer> namedTo(Array<Integer> xs) => xs.spanTo(1);
            Integer bound(Integer n) { print(n); return n; }
            Array<Integer> namedSpan(Array<Integer> xs) => xs.span { to=bound(1); from=bound(0); };
            Array<Integer> namedMeasure(Array<Integer> xs) => xs.measure(0,1);
            Integer[] sorted(Array<Integer> xs) => xs.sort((Integer x,Integer y)=>x<=>y);
            void change(Array<Integer> xs) { xs.sortInPlace((Integer x,Integer y)=>x<=>y); }
            Array<Integer?> widened({Integer*} input) => Array<Integer?>(input);
            Array<Integer> copy(Array<Integer> input) => Array(input);
            {Integer*} exposed(Array<Integer> input) => input;
            {Integer*} firstOnly(Array<Integer> input) => input.take(1);
            Integer? lookup(Array<Integer> input) => input[0];
            shared void run() {
                value source = Array({3,1,2});
                print(suffix(source)[0] else -1);
                print(span(source)[1] else -1);
                print(measure(source)[1] else -1);
                print(namedTo(source)[1] else -1);
                print(namedSpan(source)[1] else -1);
                print(namedMeasure(source)[1] else -1);
                print(sorted(source)[0] else -1);
                print(source[0] else -1);
                value old = copy(source);
                change(source);
                print(source[0] else -1);
                print(old[0] else -1);
                value optional = widened({42});
                print(optional[0] else -1);
                print(optional[1] else -1);
                for (item in exposed(old)) { print(item); }
                for (item in firstOnly(old)) { print(item); }
                print(lookup(old) else -1);
            }
            """);
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("1\n1\n-1\n1\n1\n0\n1\n-1\n1\n3\n1\n3\n42\n-1\n3\n1\n2\n3\n3\n", run.output());
        var array = "ceylon/language/Array";
        var integer = "Lceylon/language/Integer;";
        var callable = "Lceylon/language/Callable;";
        var arrayReturn = "L" + array + ";";
    }

    @Test void nativeArraySlicesAndCheckedSequenceRefinementsKeepTheirOwners() throws Exception {
        String fixture = """
            Integer?[] items() => {4,null,9}.sequence();
            [] canonical() => [];
            Integer?[] same(Integer?[] input) => input.spanFrom(0);
            Integer?[] fresh(Integer?[] input) => input[2..0];
            Integer?[] below(Integer?[] input) => input.spanTo(-9223372036854775808);
            Integer mark(Integer argument) { print(argument); return argument; }
            Array<Integer?> stored = Array<Integer?>({4,null,9});
            Array<Integer?> receiver() {
                print("receiver");
                return stored;
            }
            shared void run() {
                value adjacent = [99,101];
                print(adjacent[0]);
                value input = items();
                print(same(input).size);
                for (n in fresh(input)) { print(n else -9); }
                print(below(input).empty);
                for (n in input.measure { length=mark(3); from=mark(-1); }) { print(n else -9); }
                for (n in receiver()[...-9223372036854775808]) { print(n else -9); }
                value singleton = {9}.sequence().measure(-1,2);
                for (n in singleton) { print(n); }
            }
            """;
        var output = temp.resolve("array-slices");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                99
                3
                9
                -9
                4
                true
                3
                -1
                4
                -9
                receiver
                4
                9
                """, run.output());
    }

    @Test void bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls() throws Exception {
        var source = new SourceUnit("measure.ceylon", "", """
            shared void run() {
                Integer[] xs = {4,7,9}.sequence();
                for (n in xs[-1:3]) { print(n); }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("measure")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n", run.output());
    }

    @Test void positionQueriesRetainBoundReceiversAndKeepEmptyDemandLocal() throws Exception {
        objects.execute("""
                class UnusedCursor() satisfies Iterator<Integer?> {
                    shared actual Integer?|Finished next() { print("unused pull"); return finished; }
                }
                class Source() satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unused open"); return UnusedCursor(); }
                    shared actual [Integer?+]|[] sequence() { print("override"); return {4,null,9}.sequence(); }
                }
                class LocalQuery() {
                    shared Boolean defines(Integer index) => index == 9;
                    shared Integer getFromLast(Integer index) => 70 + index;
                }
                Integer?[] make() {
                    print("receiver");
                    {Integer?*} source = Source();
                    return source.sequence();
                }
                Integer at(String label, Integer index) { print(label); return index; }
                shared void run() {
                    value tag = [1,"mixed Tuple"];
                    print(tag[1]);
                    value backwards = make().getFromLast;
                    value contains = make().defines;
                    print(contains(at("null position", 1)));
                    print(backwards(at("null read", 1)) else -1);
                    print(contains(at("absent position", 8)));
                    print(backwards(at("last", 0)) else -1);
                    print(backwards(-1) else -2);
                    print(backwards(-9223372036854775808) else -3);
                    print(contains(9223372036854775807));
                    print(LocalQuery().defines(9));
                    print(LocalQuery().getFromLast(2));
                }
                """, "mixed Tuple\nreceiver\noverride\nreceiver\noverride\nnull position\ntrue\nnull read\n-1\n"
                        + "absent position\nfalse\nlast\n9\n-2\n-3\nfalse\ntrue\n72\n");

        var narrow = objects.execute("""
                shared void run() {
                    Integer?[] values = {4, null, 9}.sequence();
                    [] absent = [];
                    print(values.size);
                    print(absent.getFromLast(0) else -1);
                    value lookup = absent.get;
                    print(lookup(0) else -2);
                }
                """, "3\n-1\n-2\n");

        var known = objects.execute("""
                shared void run() {
                    [Integer?+] values = {4, null, 9}.sequence();
                    print(values.defines(1));
                    print(values.getFromLast(0) else -1);
                    print(values.lastIndex);
                    [] absent = [];
                    print(absent.get(0) else -2);
                    print(values.get(0) else -3);
                }
                """, "true\n9\n2\n-2\n4\n");

        objects.execute("""
                Integer? reverse([Integer?+] values) => values.getFromLast(0);
                shared void run() {
                    value pair = [7, 8];
                    print(pair[1]);
                    Integer?[] maybe = {4, null, 9}.sequence();
                    if (nonempty maybe) {
                        print(reverse(maybe) else -2);
                        print(maybe.lastIndex);
                    }
                    [] absent = [];
                    print(absent.getFromLast(0) else -3);
                    print(absent.lastIndex else -4);
                }
                """, "8\n9\n2\n-3\n-4\n");
    }

    @Test void unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication() throws Exception {
        var positive = objects.helper.compile("""
            Integer readBound(Integer end) {
                for (index in 0..end) { print(index); }
                return end;
            }
            {Integer*} indexes(Integer size) => {for (index in 0:size) index};
            class Source() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() => {1}.iterator();
                shared actual {Integer*} skip(Integer count) {
                    print(count);
                    return this;
                }
            }
            {Integer*} first(Source xs) => xs.take(1);
            shared void run() {
                for (item in first(Source())) { print(item); }
                for (item in Source().skip(5)) { print(item); }
                for (item in indexes(2)) { print(item); }
                print(readBound(2));
            }
            """);
        var classes = objects.helper.classes(positive);
        var execution = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), positive.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("1\n5\n1\n0\n1\n0\n1\n2\n2\n", execution.output());
        DiagnosticBatch.reject(temp.resolve("position-operand-types"), List.of(
                "Boolean unused(Integer[] xs) => xs.defines(false);",
                "Integer? unused(Integer[] xs) => xs.getFromLast(\"key\");",
                "Integer? unused(Integer[] xs) { value back = xs.getFromLast; return back(false); }",
                "Integer unused(Integer[] xs) => xs.lastIndex;",
                "Integer[] unused(Integer[] xs) => xs.initial(false);",
                "Integer[] unused(Integer[] xs) { value terminal = xs.terminal; return terminal(false); }",
                "Integer? unused(Integer?[] xs) => xs.firstIndexWhere((String text)=>true);",
                "Integer? unused(Integer?[] xs) { value last=xs.lastIndexWhere; return last((String text)=>true); }",
                "{Integer*} unused(Integer?[] xs) => xs.indexesWhere((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.trimLeading((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.trim((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.sort((String x,String y)=>equal);"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        DiagnosticBatch.reject(temp.resolve("chained-operand-types"), List.of(
                "Boolean unused(Boolean condition) => 0 <= condition < 1;"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("must be comparable"));
    }

    @Test void checkedViewTrimComposesWithNativeListProjection() throws Exception {
        var fixture = """
                String render(Integer item) => item.string;
                Boolean zero(Integer item) => item == 0;
                shared void run() {
                    value reversed = {0,2,7,0}.sequence().reversed;
                    for (n in reversed.trim(zero)) { print(n); }
                    value items = Array({8,9});
                    for (text in items.collect(render)) { print(text); }
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("trim-list.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("trim-list")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("7\n2\n8\n9\n", run.output());
    }

    @Test void checkedSubsequenceRetainsNullableReadsAndReplay() throws Exception {
        var fixture = """
                void show(Integer?[] values) { for (item in values) { print(item else -1); } }
                shared void run() {
                    value source = {null,6,null,8}.sequence();
                    value view = source.sublist(1,2);
                    show(view);
                    show(view);
                    value taken = source.take(3).sequence();
                    value skipped = source.skip(2).sequence();
                    print(taken.first else -2);
                    print(skipped.first else -3);
                    show(taken);
                    show(skipped);
                    print(source.take(-9223372036854775808).empty);
                    print(source.skip(9223372036854775807).empty);
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("checked-subsequence.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-subsequence")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("6\n-1\n6\n-1\n-2\n-3\n-1\n6\n-1\n-1\n8\ntrue\ntrue\n", run.output());
    }

    @Test void checkedReverseRetainsItsSequenceAndRoutesDirectAndBoundSpans() throws Exception {
        var fixture = """
                Integer?[](Integer,Integer) spanOf(Integer?[] source) => source.span;
                void show(Integer?[] source) { for (item in source) { print(item else -1); } }
                Integer mark(Integer position) { print(position); return position; }
                shared void run() {
                    value left = {9,null,7,5}.sequence();
                    value right = {6,null,2}.sequence();
                    value reversed = left.reversed;
                    value adjacent = right.reversed;
                    print(reversed.first else -2);
                    print(adjacent.last else -2);
                    show(reversed);
                    show(adjacent);
                    show(reversed.reversed);
                    show(spanOf(reversed)(1,2));
                    show(reversed.span { to=mark(2); from=mark(1); });
                    print(reversed[-9223372036854775807-1 .. 9223372036854775807].empty);
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("checked-reverse.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-reverse")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("5\n6\n5\n7\n-1\n9\n2\n-1\n6\n9\n-1\n7\n5\n7\n-1\n2\n1\n7\n-1\ntrue\n", run.output());
        assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
    }

    @Test void reverseSlicesWorkWithoutSubsequenceProducers() throws Exception {
        var source = new SourceUnit("reverse-slices.ceylon", "", """
            Integer[](Integer,Integer) retainSpan(Integer[] xs) => xs.span;
            Boolean zero(Integer n) => n==0;
            void show(Integer[] xs) { print(xs.size); for (n in xs) { print(n); } }
            shared void run() {
                value r = {0,2,5,0}.sequence().reversed;
                show((retainSpan(r))(1,2));
                show(r.trim(zero));
                show(r.initial(2));
                show(r.terminal(2));
                show(r[1:2].sort((Integer a,Integer b)=>a<=>b));
                show(r[-9223372036854775807-1 .. 9223372036854775807]);
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("reverse-slices")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("2\n5\n2\n2\n5\n2\n2\n0\n5\n2\n2\n0\n2\n2\n5\n0\n", run.output());
    }

    @Test void originalViewSortPreservesStableTiesAndOwnerAfterFailure() throws Exception {
        var fixture = """
            class Item(shared Integer key, shared String name) {}
            Comparison compare(Item a, Item b) => a.key <=> b.key;
            Comparison fail(Item a, Item b) {
                if (a.name=="a" || b.name=="a") {
                    value zero = a.key - a.key;
                    return a.key / zero <=> b.key;
                }
                return compare(a,b);
            }
            [Item+] makeOwner() => {Item(2, "a"), Item(1, "b"), Item(2, "c"), Item(0, "d")}.sequence();
            [Item+] makeView([Item+] xs) => xs.reversed;
            [Item+] sorted([Item+] xs) => xs.sort(compare);
            [Item+] failing([Item+] xs) => xs.sort(fail);
            Item? itemAt([Item+] xs, Integer i) => xs[i];
            [Integer+] receiver() {
                print("receiver");
                return {3, 1, 2}.sequence().reversed;
            }
            Comparison(Integer?, Integer?) factory() {
                print("factory");
                return (Integer? a, Integer? b) {
                    print("compare");
                    return (a else -1) <=> (b else -1);
                };
            }
            Integer?[] redirected({Integer?*} xs, Comparison(Integer?,Integer?) compare) => xs.sequence().sort(compare);
            Integer? readRedirected(Integer?[] xs) => xs[0];
            [Integer+] requiredOwner() => {3,2}.sequence();
            Integer[] requiredTail([Integer+] xs) => xs.rest;
            void show(Integer?[] xs) {
                for (n in xs) { if (exists n) { print(n); } else { print("null"); } }
            }
            shared void run() {
                assert (requiredTail(requiredOwner()).size == 1);
                value physical = makeOwner();
                value view = makeView(physical);
                for (item in sorted(view)) { print(item.name); }
                value direct = receiver().sort(factory());
                print("direct result");
                for (n in direct) { print(n); }
                value retained = receiver().sort;
                print("bound");
                value again = retained(factory());
                print("retained result");
                for (n in again) { print(n); }
                value nullable = {4,null,3}.sequence().reversed;
                show(redirected(nullable, (Integer? a, Integer? b) => (a else -1) <=> (b else -1)));
                show(nullable);
            }
            """;
        var source = new SourceUnit("test.ceylon", "", fixture);
        var out = temp.resolve("view-sort");
        var result = CeylonJvmCompiler.compile(List.of(source), RuntimeTestInputs.options(new EntryPoint("", "run"), out));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertTrue(run.output().matches(
                "d\nb\nc\na\nreceiver\nfactory\n(compare\n)+direct result\n1\n2\n3\n"
                + "receiver\nbound\nfactory\n(compare\n)+retained result\n1\n2\n3\nnull\n3\n4\n3\nnull\n4\n"),
                run.output());
        long site = fixture.lines().takeWhile(line -> !line.contains("value direct = receiver().sort")).count() + 1;
    }

    @Test void arrayCopyPreservesTheActualStorageAndIsolatesMutation() throws Exception {
        var source = new SourceUnit("array-copy.ceylon", "", """
                shared void run() {
                    value original = Array<Integer?>({4,null,2});
                    value copy = Array(original);
                    original.sortInPlace((Integer? left, Integer? right) => (left else -1) <=> (right else -1));
                    for (n in original) { print(n else -1); }
                    for (n in copy) { print(n else -1); }
                }
                """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("array-copy")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("-1\n2\n4\n4\n-1\n2\n", run.output());
    }

    @Test void checkedListProjectionUsesActualRefinementsAndReplaysNullableResults() throws Exception {
        var source = new SourceUnit("projection.ceylon", "", """
                Integer? transform(Integer n) {
                    print(n);
                    return n!=5 then n*10;
                }
                Integer?[] through({Integer*} source) => source.collect(transform);
                void read(Integer?[] values) {
                    for (n in values) { print(n else -1); }
                }
                shared void run() {
                    value fromArray = Array({4,5}).collect(transform);
                    print("native copied");
                    read(fromArray);
                    read(fromArray);
                    value actual = {7,5}.sequence();
                    value checked = through(actual);
                    print("sequence copied");
                    read(checked);
                    value absent = empty.collect<Integer?>(transform);
                    print(absent.empty);
                    value plain = through({1,5});
                    print("ordinary copied");
                    read(plain);
                }
                """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-list-projection")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n5\nnative copied\n40\n-1\n40\n-1\n7\n5\nsequence copied\n70\n-1\ntrue\n"
                + "1\n5\nordinary copied\n10\n-1\n", run.output());
    }

    @Test void collectOnlyDemandsTheOriginalListAndCursorBodies() throws Exception {
        var source = new SourceUnit("collect.ceylon", "", """
            Boolean project(Integer n) { print(n); return n==7; }
            shared void run() {
                value projected = Array({4,7}).collect(project);
                print("returned");
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\nreturned\n", run.output());
        assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
    }

    @Test void collectMaterializesOriginalSequenceViewsThroughTypedHelpers() throws Exception {
        var source = new SourceUnit("view-collect.ceylon", "", """
            [Integer?+] receiver() {
                print("receiver");
                value middle = {9,0,4,null,7,0,8}.sequence().rest.exceptLast;
                if (nonempty middle) { return middle.reversed; }
                return {null,0}.sequence();
            }
            String?(Integer?) factory() {
                print("factory");
                return (Integer? n) {
                    if (exists n) {
                        print(n);
                        if (n!=0) { return n.string; }
                    } else { print("null"); }
                    return null;
                };
            }
            String?[] widenedMaybe({Integer?*} xs, String?(Integer?) projecting) => xs.collect(projecting);
            [String?+](String?(Integer?)) retained({Integer?+} xs) => xs.collect<String?>;
            void show(String?[] xs) { for (n in xs) { if (exists n) { print(n); } else { print("null"); } } }
            shared void run() {
                value view = receiver();
                value project = retained(view);
                print("bound");
                value saved = project(factory());
                print("saved");
                show(saved);
                show(saved);
                print("widened");
                show(widenedMaybe(view, factory()));
                value plain = {3,1,2}.sequence().sort((Integer a,Integer b)=>a<=>b);
                print(plain.first);
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("view-collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                bound
                factory
                0
                7
                null
                4
                0
                saved
                null
                7
                null
                4
                null
                null
                7
                null
                4
                null
                widened
                factory
                0
                7
                null
                4
                0
                null
                7
                null
                4
                null
                1
                """, run.output());
    }

    @Test void tailCollectDemandsSequenceGetElementWithoutReversal() throws Exception {
        var source = new SourceUnit("tail-collect.ceylon", "", """
            String? project(Integer? n) => if (exists n) then n.string else null;
            shared void run() {
                value tail = {2,null,5}.sequence().rest;
                value saved = tail.collect(project);
                for (n in saved) { if (exists n) { print(n); } else { print("null"); } }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("tail-collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("null\n5\n", run.output());
    }

    @Test void arrayCollectRejectsWrongCallbacksAndUnverifiedReceiversBeforePublication() throws Exception {
        DiagnosticBatch.reject(temp.resolve("collect-frontend"), List.of(
                "void unused(Array<Integer> xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Array<Integer> xs) => xs.collect((Integer n) => n.string);",
                "void unused(Integer[] xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Integer[] xs) => xs.collect((Integer n) => n.string);",
                "void unused({Integer+} xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused({Integer*} xs) => xs.collect((Integer n) => n.string);"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        objects.execute("""
                class Producer() satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                    shared actual [Result+] collect<Result>(Result collecting(Integer item)) {
                        print("actual");
                        return {collecting(1)}.sequence();
                    }
                }
                shared void run() {
                    for (word in Producer().collect((Integer n) { print(n); return n.string; })) { print(word); }
                }
                """, "actual\n1\n1\n");
    }

    @Test void sequenceCollectDemandsItsOriginalOverrideAndAssertedDelegate() throws Exception {
        var source = new SourceUnit("collect.ceylon", "", """
            String? project(Integer n) { print(n); return null; }
            String?[] widened({Integer*} xs) => xs.collect(project);
            shared void run() {
                [Integer+] nums = {4,7}.sequence();
                [String?+] projected = nums.collect<String?>(project);
                [] absent = empty.collect<String?>(project);
                [String?+] literal = {2,5}.collect(project);
                print(literal.size);
                print(widened(nums).size);
                print(widened([]).size);
                print("returned");
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n2\n5\n2\n4\n7\n2\n0\nreturned\n", run.output());
    }

    @Test void nativeArrayOrderingUsesCheckedCasesAndKeepsTheOriginalCopy() throws Exception {
        var observer = temp.resolve("array-sort-observer");
        objects.helper.javac(observer, "demo.ArraySortFailure", """
                package demo;
                public final class ArraySortFailure {
                    private static final ceylon.language.AssertionError MARKER = new ceylon.language.AssertionError("marker");
                    public static void raise() { throw MARKER; }
                }
                """);
        var fixture = """
            import demo { ArraySortFailure }
            class Label(shared Integer rank, shared String text) {}
            Integer rank(Label? label) {
                if (exists label) { return label.rank; }
                return 0;
            }
            Comparison compare(Label? left, Label? right) => rank(left) <=> rank(right);
            Comparison fail(Label? left, Label? right) {
                print("compare");
                throw AssertionError("marker");
            }
            Array<Label?> receiver(Array<Label?> input) {
                print("receiver");
                return input;
            }
            Comparison(Label?,Label?) comparator() {
                print("comparator");
                return compare;
            }
            Comparison nativeFailure(Integer left, Integer right) {
                if (left != right) { ArraySortFailure.raise(); }
                return equal;
            }
            void verifyFailureIdentity() {
                value values = Array<Integer>({2,1});
                values.sort(nativeFailure);
            }
            shared void run() {
                value a = Label(3,"a");
                value b = Label(1,"b");
                value c = Label(3,"c");
                value stored = Array<Label?>({a,null,b,c});
                value ordered = receiver(stored).sort { comparing = comparator(); };
                for (item in ordered) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                try { stored.sort(fail); } catch (AssertionError fault) { print("caught"); }
                for (item in stored) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                stored.sortInPlace(compare);
                for (item in stored) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                value vacant = Array<Integer>({ for (n in {1}) if (n>9) n });
                print(vacant.sort((Integer x,Integer y) { print("unexpected"); return x<=>y; }).empty);
            }
            """;
        var output = temp.resolve("array-ordering");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(observer))));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes + java.io.File.pathSeparator + observer, compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("receiver\ncomparator\nnull\nb\na\nc\ncompare\ncaught\na\nnull\nb\nc\nnull\nb\na\nc\ntrue\n",
                run.output());
        try (var loader = RuntimeTestInputs.loader(classes, observer)) {
            var program = loader.loadClass(compiled.mainClass());
            var marker = loader.loadClass("demo.ArraySortFailure").getDeclaredField("MARKER");
            marker.setAccessible(true);
            var verify = loader.loadClass("verifyFailureIdentity_").getDeclaredMethod("verifyFailureIdentity");
            verify.setAccessible(true);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> verify.invoke(null));
            assertSame(marker.get(null), failure.getCause());
            RuntimeTestInputs.assertLanguageOrigin(failure.getCause().getClass());
        }
    }
    @Test void positionQueriesDemandTheirOriginalDelegates() throws Exception {
        record Query(String expression, String output, int listExpression) {}
        for (var query : List.of(new Query("xs.defines(1)", "true\n", 126),
                new Query("xs.getFromLast(0) else -1", "9\n", 100))) {
            var source = new SourceUnit("position.ceylon", "", """
                shared void run() {
                    Integer?[] xs = {4,null,9}.sequence();
                    print(%s);
                }
                """.formatted(query.expression()));
            var result = CeylonJvmCompiler.compile(List.of(source),
                    RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("position-" + query.listExpression())));
            var classes = objects.helper.classes(result);
            var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals(query.output(), run.output());
            assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
        }
    }
}
