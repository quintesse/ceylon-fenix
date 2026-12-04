package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PairedStreamCompilerTest extends StreamCompilerTestSupport {
    @Test void iterableIndexedKeepsIndependentCountersAndOriginalPullOrder() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/indexed-entries.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("indexed-entries")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("homonym", "0", "left", "1", "missing", "2", "right", "0", "text",
                "0", "direct", "1", "missing", "0", "widened", "1", "missing", "built", "open", "open", "opened",
                "pull", "0", "left", "pull", "0", "left",
                "pull", "1", "missing", "pull", "2", "right", "pull",
                "pull", "1", "missing", "pull", "2", "right", "pull",
                "built empty", "open empty", "pull", "empty end"), run.output().lines().toList());
    }

    @Test void boundSingletonSelectorsAndStreamOverridesUseCheckedValues() throws Exception {
        objects.execute("""
                import ceylon.language { stop=finished }
                class Parcel(shared Integer number) {}
                Parcel|Finished pick(Boolean available) {
                    print("select once");
                    if (available) { return Parcel(17); }
                    return finished;
                }
                class Label(Boolean present) {
                    shared String reading => switch (selected = pick(present))
                        case (stop) "done"
                        else "parcel ``selected.number``";
                }
                void see(Boolean available) {
                    switch (selected = pick(available))
                    case (finished) { print("none"); }
                    else { print(selected.number); }
                }
                {<Integer->String>*} substitute() {
                    print("actual getter");
                    return {9->"override"};
                }
                class Source() satisfies {String*} {
                    shared actual Iterator<String> iterator() => {"default would pull"}.iterator();
                    shared actual {<Integer->String>*} indexed => substitute();
                }
                void dump({String*} source) {
                    for (key->text in source.indexed) { print(key); print(text); }
                }
                shared void run() {
                    print(Label(true).reading);
                    print(Label(false).reading);
                    see(true); see(false);
                    dump(Source());
                }
                """, "select once\nparcel 17\nselect once\ndone\nselect once\n17\nselect once\nnone\n"
                        + "actual getter\n9\noverride\n");
    }

    @Test void indexedDispatchRunsTheOriginalEmptyAndSingletonOwners() throws Exception {
        String source = """
                import ceylon.language { One=Singleton }
                String? item(String label, String? result) { print(label); return result; }
                {String?*} widen({String?*} input) => input;
                {<Integer->String?>*} indexed({String?*} input) => input.indexed;
                {String?*} emptyOwner() => [];
                [] directEmpty() => [].indexed;
                shared void run() {
                    print([].indexed.empty);
                    value direct = One<String?>(item("direct input", "tag"));
                    value directView = direct.indexed;
                    print("direct ready");
                    for (index->entry in directView) { print(index); print(entry else "missing"); }
                    for (index->entry in directView) { print(index); print(entry else "missing"); }
                    value widened = widen(One<String?>(item("null input", null)));
                    value widenedView = indexed(widened);
                    print("widened ready");
                    value left = widenedView.iterator();
                    value right = widenedView.iterator();
                    if (!is Finished e = left.next()) { print(e.key); print(e.item else "missing"); }
                    if (!is Finished e = right.next()) { print(e.key); print(e.item else "missing"); }
                    if (is Finished e = left.next()) { print("finished"); }
                    for (index->entry in indexed(widen([]))) { print(index); }
                    else { print("empty"); }
                    for (index->entry in One(42).indexed) { print(index); print(entry); }
                    {String+} present = One("word");
                    for (index->entry in present.indexed) { print(index); print(entry); }
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("indexed-owners")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("true", "direct input", "direct ready", "0", "tag", "0", "tag",
                "null input", "widened ready", "0", "missing", "0", "missing", "finished", "empty", "0", "42", "0", "word"),
                run.output().lines().toList());
    }

    @Test void forPairBindsInOrderAndUsesOrdinaryLoopControl() throws Exception {
        var compiled = objects.helper.compile("""
                String named(String label) { print("name " + label); return label; }
                Integer counted(Integer n) { print(n); return n; }
                {[String,Integer]*} keep({[String,Integer]*} pairs) => pairs;
                shared void run() {
                    value outside = "outer";
                    value saved = keep({[named("a"),counted(1)],[named("b"),counted(2)],[named("c"),counted(3)]});
                    print("built");
                    for ([label,n] in saved) {
                        print(label);
                        if (n==1) { continue; }
                        print(n*10);
                    } else { print(outside); }
                    print("break");
                    for ([label,n] in saved) {
                        print(label);
                        break;
                    } else { print("unexpected else"); }
                    print(outside);
                    for ([label,n] in keep(empty)) { print("unexpected pair"); }
                    else { print("empty else"); }

                    value adjacent = {1,2,3}.paired;
                    for ([head,tip] in adjacent) { print(tip-head); }
                    else { print("paired else"); }
                    value iterator = adjacent.iterator();
                    while (!is Finished pair = iterator.next()) {
                        let ([head,tip] = pair);
                        print(tip-head);
                    }
                    {Integer?*} nullable = {null,2};
                    for ([head,tip] in nullable.paired) {
                        print(head else -1);
                        print(tip else -1);
                    }
                }
                """);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "name a", "1", "a", "name b", "2", "b", "20", "name c", "3", "c", "30",
                "outer", "break", "name a", "1", "a", "outer", "empty else", "1", "1", "paired else",
                "1", "1", "-1", "2"), run.output().lines().toList());
    }

    @Test void iterablePairedSeedsEachCursorAndReusesItsOriginalStateTransition() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/adjacent-pairs.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("adjacent-pairs")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "open source", "source", "first opened", "open source", "source", "second opened",
                "source", "12", "source", "23", "source", "12", "source", "finished", "source", "finished",
                "source", "23", "direct", "12", "23", "nullable", "-1", "2", "2", "-1", "single", "empty",
                "after exhaustion", "raw 1", "raw 2", "finished", "raw 3", "12", "raw 4", "finished",
                "after empty seed", "raw 1", "finished", "finished"), run.output().lines().toList());
    }

    @Test void genericLocalCursorBuildsTuplePositionsInAnOrdinaryShortcut() throws Exception {
        var result = objects.helper.compile("""
                {[Item,Item]*} duplicate<Item>({Item*} input) => object satisfies {[Item,Item]*} {
                    iterator() => let (source = input.iterator()) object satisfies Iterator<[Item,Item]> {
                        shared actual [Item,Item]|Finished next() {
                            if (!is Finished item = source.next()) {
                                return [item,item];
                            }
                            return finished;
                        }
                    };
                };
                shared void run() {
                    for ([left,right] in duplicate<Integer>({3,5})) {
                        print(left);
                        print(right);
                    }
                    for ([left,right] in duplicate<Integer?>({null,7})) {
                        print(left else -1);
                        print(right else -2);
                    }
                }
                """);
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("3\n3\n5\n5\n-1\n-2\n7\n7\n", run.output());
    }

    @Test void zipPairsUsesOriginalMapPairsForFreshTypedPairsAndReplay() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/zip-pairs.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("zip-pair-streams")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("zipped", "source a", "a", "1", "source b", "b", "2",
                "replay", "source a", "a", "1", "source b", "b", "2", "11", "22", "10", "40",
                "empty left", "empty right"), run.output().lines().toList());
    }

    @Test void appliedCallablesRetainTheOrderAndNullabilityOfFixedTupleResults() throws Exception {
        var source = """
                Result invoke<Result,Item>({Item*} input, Item fallback, Result(Item) callback) {
                    for (item in input) {
                        value retained = () => callback(item);
                        return retained();
                    }
                    return callback(fallback);
                }
                {[Integer,Integer]*} pairValues(Integer start, [Integer,Integer](Integer) pair) {
                    object source satisfies {[Integer,Integer]*} {
                        shared actual Iterator<[Integer,Integer]> iterator() => object satisfies Iterator<[Integer,Integer]> {
                            variable Integer index = start;
                            shared actual [Integer,Integer]|Finished next() {
                                if (index > start + 1) { return finished; }
                                value item = index;
                                index = index + 1;
                                return pair(item);
                            }
                        };
                    }
                    return source;
                }
                void emitPairs({[Integer,Integer]*} pairs) {
                    for (pair in pairs) {
                        let ([first, second] = pair);
                        print(first);
                        print(second);
                    }
                }
                shared void run() {
                    value left = invoke({2}, 0, (Integer n) => ["left", n]);
                    value right = invoke({3}, 0, (Integer n) => [n, "right"]);
                    value absent = invoke({null,4}, 0, (Integer? n) => [n, "nullable"]);
                    let ([text1, number1] = left);
                    let ([number2, text2] = right);
                    let ([number3, text3] = absent);
                    print(text1);
                    print(number1);
                    print(number2);
                    print(text2);
                    print(number3 else -1);
                    print(text3);
                    value check = ([Integer,String] pair) => pair[0] == 3 && pair[1] == "right";
                    value examined = () => check(right);
                    print(examined());
                    value fallback = invoke<[Integer?,String],Integer?>(empty, 7, (Integer? n) => [n, "fallback"]);
                    let ([number4, text4] = fallback);
                    print(number4 else -1);
                    print(text4);
                    value pairs = pairValues(4, (Integer n) => [n, n * 10]);
                    emitPairs(pairs);
                    emitPairs(pairs);
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("tuple-callables")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("left\n2\n3\nright\n-1\nnullable\ntrue\n7\nfallback\n4\n40\n5\n50\n4\n40\n5\n50\n", run.output());
    }

    @Test void zipEntriesUsesOriginalMapPairsAndOrderedShortestInputTraversal() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/zip-entries.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("zip-entry-streams")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of(
                "built", "keys open", "items open", "keys pull", "items pull", "a", "1",
                "keys pull", "items pull", "b", "2", "keys pull", "left end",
                "replay", "keys open", "items open", "keys pull", "items pull", "a", "1",
                "keys pull", "items pull", "b", "2", "keys pull", "left end",
                "right short", "keys open", "items open", "keys pull", "items pull", "a", "1",
                "keys pull", "items pull", "b", "2", "keys pull", "items pull", "right end",
                "left empty", "items open", "empty left end", "right empty", "keys open", "keys pull",
                "empty right end", "both empty", "both end", "d", "4"), run.output().lines().toList());
    }

    @Test void fixedPairStreamsKeepLazyCheckedPositionsAcrossDirectHelpers() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/fixed-pair-streams.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "label a", "100", "a", "1",
                "replay", "label a", "100", "a", "1", "label b", "200", "b", "2",
                "opened", "label a", "100", "a", "1",
                "7", "7", "19", "13", "33"), run.output().lines().toList());
    }

    @Test void originalMapProjectsFixedPairsLazilyThroughIndependentCursors() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/fixed-pair-map.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("fixed-pair-map")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "opened",
                "label pull first", "reading pull", "first", "label pull first", "reading pull", "1",
                "label pull chosen", "reading pull", "chosen", "label pull chosen", "reading pull", "2",
                "labels end", "readings end",
                "replay labels", "label pull first", "reading pull", "first", "label pull chosen", "reading pull", "chosen",
                "replay readings", "label pull first", "reading pull", "1", "label pull chosen", "reading pull", "2",
                "possibly empty constructed", "no labels", "no readings", "no rows"), run.output().lines().toList());
    }

    @Test void checkedProjectionPreservesVirtualResultsAndEmptyIdentity() throws Exception {
        String source = """
                interface Recipe {
                    shared formal {Result*} show<Result>(Result convert([String,Integer] row));
                }
                class Choice() satisfies Recipe {
                    shared actual {Value*} show<Value>(Value encode([String,Integer] row)) {
                        print("chosen");
                        return {encode(["other",4])};
                    }
                }
                {[String,Integer]*} views() {
                    return object satisfies {[String,Integer]*} {
                        shared actual Iterator<[String,Integer]> iterator() => emptyIterator;
                        shared actual {Result*} map<Result>(Result collecting([String,Integer] row)) {
                            print("actual");
                            return {for (item in {7}) collecting(["independent",item])};
                        }
                    };
                }
                String? render([String,Integer] row) { print("apply"); return row[0]; }
                {String?*} selected() {
                    value retained = ([String,Integer] row) => render(row);
                    return views().map(retained);
                }
                {String?+} nullable() => {["present",1],["absent",2]}.map<String?>(([String,Integer] row) =>
                        if (row[1] == 1) then row[0] else null);
                {String+} nonnull() => {["definite",2]}.map(([String,Integer] row) => row[0]);
                {String?*} listedNullable() {
                    Recipe recipe = Choice();
                    return recipe.show<String?>(([String,Integer] row) => row[0]);
                }
                {[String,Integer]*} relay({[String,Integer]*} input) => input;
                {String*} projectedEmpty() => relay([]).map(([String,Integer] row) => row[0]);
                shared void run() {
                    value view = selected();
                    Recipe recipe = Choice();
                    value additional = recipe.show(([String,Integer] row) { print("encode"); return row[0]; });
                    print("ready");
                    for (word in view) { print(word else "missing"); }
                    for (word in view) { print(word else "missing"); }
                    for (word in additional) { print(word); }
                    for (word in nullable()) { print(word else "missing"); }
                    for (word in listedNullable()) { print(word else "missing"); }
                    for (word in nonnull()) { print(word); }
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("private-projection")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("actual", "chosen", "ready", "apply", "independent", "apply", "independent",
                "encode", "other", "present", "missing", "chosen", "other", "definite"), run.output().lines().toList());
    }

    @Test void appliedTupleResultsKeepTypesAndAbsenceByPosition() throws Exception {
        objects.execute("""
                [Right,Left] reversed<Left,Right>(Left left, Right right) => [right,left];
                [Iterable<Right,RightEmpty>,Iterable<Left,LeftEmpty>]
                exchange<Left,Right,LeftEmpty,RightEmpty>(
                        Iterable<Left,LeftEmpty> left, Iterable<Right,RightEmpty> right)
                        given LeftEmpty satisfies Null
                        given RightEmpty satisfies Null
                        => [right,left];
                [Iterable<Right,RightEmpty>,Iterable<Left,LeftEmpty>]
                relay<Left,Right,LeftEmpty,RightEmpty>(
                        [Iterable<Left,LeftEmpty>,Iterable<Right,RightEmpty>] sides)
                        given LeftEmpty satisfies Null
                        given RightEmpty satisfies Null
                        => exchange { right=sides[1]; left=sides[0]; };
                {Integer*} numbers(Boolean present) {
                    print("numbers");
                    if (present) { return {5,6}; }
                    return empty;
                }
                {String?+} words() {
                    print("words");
                    return {null,"tag"};
                }
                shared void run() {
                    let ([name, scalarNumber] = reversed<Integer?,String>(17,"scalar"));
                    print(name); print(scalarNumber else -1);
                    let ([missing, tag] = reversed<String,Integer?>("named",null));
                    print(missing else -2); print(tag);
                    value columns = relay<Integer,String?,Null,Nothing>([numbers(false),words()]);
                    print("assembled");
                    let ([right,left] = columns);
                    for (word in right) { print(word else "missing"); }
                    for (number in left) { print(number); } else { print("empty first"); }
                    for (word in right) { print(word else "missing"); }
                    value inverse = exchange(words(),numbers(true));
                    for (number in inverse[0]) { print(number); }
                    for (word in inverse[1]) { print(word else "missing"); }
                }
                """, "scalar\n17\n-2\nnamed\nnumbers\nwords\nassembled\nmissing\ntag\nempty first\n"
                        + "missing\ntag\nwords\nnumbers\n5\n6\nmissing\ntag\n");
    }

    @Test void originalUnzipPairsReplaysColumnsIndependentlyWithCheckedAbsence() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/unzip-pairs.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("argument", "ready",
                "labels first", "label first", "reading pull", "first", "label chosen", "reading pull", "chosen",
                "labels replay", "label first", "reading pull", "first", "label chosen", "reading pull", "chosen",
                "readings first", "label first", "reading pull", "1", "label chosen", "reading pull", "2",
                "empty ready", "no labels", "no readings", "listed", "7"), run.output().lines().toList());
    }

    @Test void optionalFixedPairsKeepOuterAbsenceAndNullablePositionsDistinct() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/optional-fixed-pairs.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("label evaluated", "chosen", "2", "reading evaluated", "2", "missing reading", "no pair"),
                run.output().lines().toList());
    }

    @Test void findPairExecutesOriginalSearchAndStopsAtMatchOrExhaustion() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/find-pair.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("nullable listed", "2", "missing reading", "heterogeneous", "chosen", "2",
                "early match", "left argument", "right argument", "left open", "right open",
                "left pull", "right pull", "match predicate", "left pull", "right pull", "match predicate", "2", "missing reading",
                "left shorter", "left open", "right open", "left pull", "right pull", "miss predicate", "left pull", "no pair",
                "right shorter", "left open", "right open", "left pull", "right pull", "miss predicate", "left pull", "right pull", "no pair",
                "left empty", "left open", "right open", "left pull", "no pair",
                "right empty", "left open", "right open", "left pull", "right pull", "no pair",
                "listed miss", "miss predicate", "miss predicate", "no pair", "canonical empty", "no pair"), run.output().lines().toList());
    }

    @Test void localObjectsConstructFreshCursorsWithLexicalCaptures() throws Exception {
        objects.execute("""
                {Integer*} make(Integer start, Integer(Integer) step) {
                    object source satisfies {Integer*} {
                        print("source built");
                        shared Integer origin => start;
                        shared actual Iterator<Integer> iterator() {
                            print("open");
                            Integer seed = origin;
                            return object satisfies Iterator<Integer> {
                                variable Integer current = seed;
                                shared actual Integer|Finished next() {
                                    print(outer.origin);
                                    if (current > seed + 2) { return finished; }
                                    value result = current;
                                    current = step(current);
                                    return result;
                                }
                            };
                        }
                    }
                    return source;
                }
                void pull(Iterator<Integer> cursor) {
                    value item = cursor.next();
                    if (!is Finished item) { print(item); }
                    else { print("finished"); }
                }
                shared void run() {
                    value left = make(4, (Integer n) => n + 2);
                    value right = make(10, (Integer n) => n + 1);
                    value first = left.iterator();
                    value second = left.iterator();
                    value third = right.iterator();
                    pull(first);
                    pull(first);
                    pull(second);
                    pull(third);
                    pull(first);
                }
                """, "source built\nsource built\nopen\nopen\nopen\n4\n4\n4\n6\n4\n4\n10\n10\n4\nfinished\n");

        objects.execute("""
                class Box(Integer seed) {
                    shared Integer offset => seed + 1;
                    shared Integer add(Integer number) => seed + number;
                    shared Iterator<Integer> cursor() {
                        object middle {
                            shared Integer saved => seed;
                            shared Iterator<Integer> open() => object satisfies Iterator<Integer> {
                                shared actual Integer|Finished next() {
                                    value read = () => add(offset) + saved;
                                    return read();
                                }
                            };
                        }
                        return middle.open();
                    }
                }
                Integer mark(Integer number) { print(number); return number; }
                interface Counter {
                    shared formal Counter same;
                    shared formal Integer increment();
                }
                Counter counter(Integer start) {
                    object item satisfies Counter {
                        variable Integer current = start;
                        shared actual Counter same => item;
                        shared actual Integer increment() {
                            current = current + 1;
                            return current;
                        }
                    }
                    return item;
                }
                Integer initialize(Integer(Integer) read, Boolean fail) {
                    object local {
                        value first = read(1);
                        assert (!fail);
                        value last = read(2);
                        shared Integer result => first + last;
                    }
                    return local.result;
                }
                [Integer+]|[] firstSequence() => {1,2}.sequence();
                [Integer+]|[] secondSequence() => {3,4}.sequence();
                shared void run() {
                    value item = Box(5).cursor().next();
                    if (!is Finished item) { print(item); }
                    try { print(initialize(mark, true)); }
                    catch (AssertionError failure) { print("initialization failed"); }
                    print(initialize(mark, false));
                    value original = counter(9);
                    value retained = original.same;
                    print(original.increment());
                    print(retained.increment());
                    print(firstSequence().last else -1);
                    print(secondSequence().last else -1);
                }
                """, "16\n1\ninitialization failed\n1\n2\n3\n10\n11\n2\n4\n");
    }

    @Test void mapPairsTransportsCheckedAbsenceWithoutOpeningEitherInput() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/map-pairs-absence.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("map-pair-absence")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of(
                "listed built", "forwarded", "map", "11", "map", "22",
                "exact built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull",
                "left built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull",
                "right built", "left open", "right open", "left pull", "right pull",
                "both built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull"),
                run.output().lines().toList());
    }

    @Test void mapPairsReplaysTheOriginalLazyBodyWithIndependentCursors() throws Exception {
        var dependency = temp.resolve("map-pair-trace");
        objects.helper.javac(dependency, "demo.StreamFailure", """
                package demo;
                public final class StreamFailure {
                    public static long mode() { return Long.getLong("mode", 0); }
                    public static void hit(String stage) {
                        System.out.println(stage);
                        if (stage.equals(System.getProperty("fail")))
                            throw new IllegalStateException(stage, new ArithmeticException("cause"));
                    }
                }
                """);
        var source = Files.readString(Path.of("src/test/resources/programs/streams/map-pairs.ceylon"));
        var result = objects.helper.compile(source, dependency);
        var classes = objects.helper.classes(result);
        var cp = classes + java.io.File.pathSeparator + dependency;
        var run = objects.helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of(
                "left source", "right source", "mapper factory", "constructed",
                "left open", "right open", "first opened", "left pull", "right pull", "mapper", "11",
                "left open", "right open", "second opened", "left pull", "right pull", "mapper", "11",
                "left pull", "right pull", "mapper", "22",
                "left pull", "right pull", "true", "left pull", "true", "left pull", "true",
                "left pull", "right pull", "mapper", "22", "left pull", "right pull", "true",
                "left open", "right open", "left pull", "right pull", "mapper", "11",
                "left pull", "right pull", "mapper", "22", "left pull", "right pull", "after pulls"),
                run.output().lines().toList());
        var empty = objects.helper.runJava("-Dmode=2", "-cp", cp, result.mainClass());
        assertEquals(0, empty.exit(), empty.output());
        assertEquals(List.of("left source", "right source", "mapper factory", "constructed", "left open", "right open",
                "first opened", "left pull", "after pulls"), empty.output().lines().toList());

        var effects = List.of("left source", "right source", "mapper factory", "constructed",
                "left open", "right open", "first opened", "left pull", "right pull", "mapper");
        assertStageFailures(result, cp, 1, effects, List.of(
                "left source", "right source", "mapper factory", "left open", "right open", "left pull", "right pull", "mapper"));
    }

    @Test void nullablePairedInputsKeepTheirExactSignaturesAndTreatNullAsData() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/nullable-pairs.ceylon"));
        var expected = List.of("true", "-1", "10", "true", "false", "10", "-2", "20", "2", "true",
                "left open", "right open", "left pull", "right pull", "-3", "-4",
                "left pull", "right pull", "2", "2", "left pull", "false",
                "a", "1", "b", "2", "true", "true", "7", "22", "21");
        var output = temp.resolve("linked-pairs");
        var options = RuntimeTestInputs.options(new EntryPoint("", "run"), output);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("nullable-pairs.ceylon", "", source)), options);
        var cp = objects.helper.classes(result).toString();
        var run = objects.helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(expected, run.output().lines().toList());
    }

    @Test void foldPairsThreadsItsOriginalIntegerAccumulatorInOrder() throws Exception {
        var dependency = temp.resolve("pair-mode");
        objects.helper.javac(dependency, "demo.PairMode", """
                package demo;
                public final class PairMode {
                    public static boolean fail() { return Boolean.getBoolean("fail"); }
                }
                """);
        var source = Files.readString(Path.of("src/test/resources/programs/streams/fold-pairs.ceylon"));
        var result = objects.helper.compile(source, dependency);
        var classes = objects.helper.classes(result);
        var cp = classes + java.io.File.pathSeparator + dependency;
        var run = objects.helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("33",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1", "10",
                "left pull", "right pull", "720", "2", "20", "left pull", "right pull", "72040",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "7",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1703"), run.output().lines().toList());

        var failing = objects.helper.runJava("-Dfail=true", "-cp", cp, result.mainClass());
        assertEquals(1, failing.exit(), failing.output());
        var lines = failing.output().lines().toList();
        var trace = List.of("left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1", "10");
        assertEquals(trace, lines.subList(0, trace.size()), failing.output());
        assertTrue(lines.get(trace.size()).contains("java.lang.ArithmeticException: / by zero"), failing.output());
        assertFalse(lines.contains("after callback"), failing.output());
    }

    @Test void eachPairExecutesTheOriginalEffectBodyAndStopsOnFailure() throws Exception {
        var dependency = temp.resolve("pair-mode");
        objects.helper.javac(dependency, "demo.PairMode", """
                package demo;
                public final class PairMode {
                    public static boolean fail() { return Boolean.getBoolean("fail"); }
                }
                """);
        var source = Files.readString(Path.of("src/test/resources/programs/streams/each-pair.ceylon"));
        var result = objects.helper.compile(source, dependency);
        var classes = objects.helper.classes(result);
        var cp = classes + java.io.File.pathSeparator + dependency;
        var run = objects.helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("11", "22",
                "left argument", "right argument", "left open", "right open",
                "left pull", "right pull", "11", "left pull", "right pull", "22", "left pull", "right pull",
                "left open", "right open", "left pull", "right pull", "11", "left pull", "right pull", "22", "left pull",
                "left open", "right open", "left pull",
                "left open", "right open", "left pull", "right pull", "done"), run.output().lines().toList());

        var failing = objects.helper.runJava("-Dfail=true", "-cp", cp, result.mainClass());
        assertEquals(1, failing.exit(), failing.output());
        var lines = failing.output().lines().toList();
        var trace = List.of("left argument", "right argument", "left open", "right open", "left pull", "right pull", "11");
        assertEquals(trace, lines.subList(0, trace.size()), failing.output());
        assertTrue(lines.get(trace.size()).contains("java.lang.ArithmeticException: / by zero"), failing.output());
        assertFalse(lines.contains("after callback"), failing.output());
    }

    @Test void pairedPredicatesExecuteOriginalBodiesAndStopOnDecision() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/paired-predicates.ceylon"));
        var result = objects.helper.compile(source);
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("true",
                "left open", "right open", "left pull", "right pull", "1", "10",
                "left pull", "right pull", "2", "20", "true",
                "left open", "right open", "left pull", "right pull", "1", "10", "false",
                "left open", "right open", "left pull", "false",
                "left open", "right open", "left pull", "right pull", "true",
                "false", "true"), run.output().lines().toList());
    }

    @Test void pairedPredicatesKeepExactIntegerAndCallbackBoundaries() throws Exception {
        objects.execute("""
                Boolean anyPair(Integer first, Integer second) => first == second;
                Boolean everyPair(Integer first, Integer second) => first != second;
                shared void run() {
                    print(anyPair(1, 1));
                    print(everyPair(1, 2));
                }
                """, "true\ntrue\n");
    }

    @Test void orderedCursorConditionsPullInOrderAndShortCircuit() throws Exception {
        var dependency = temp.resolve("trace");
        objects.helper.javac(dependency, "demo.CursorTrace", """
                package demo;
                public final class CursorTrace {
                    public static long mode() { return Long.getLong("mode", 0); }
                    public static void hit(String stage) {
                        System.out.println(stage);
                        if (stage.equals(System.getProperty("fail")))
                            throw new IllegalStateException(stage, new ArithmeticException("cause"));
                    }
                }
                """);
        var source = Files.readString(Path.of("src/test/resources/programs/streams/ordered-cursors.ceylon"));
        var result = objects.helper.compile(source, dependency);
        var cp = objects.helper.classes(result) + java.io.File.pathSeparator + dependency;
        var run = objects.helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("33",
                "left open", "right open", "left pull", "right pull", "left pull", "right pull",
                "left pull", "right pull", "33",
                "left open", "right open", "left pull", "right pull", "left pull", "right pull",
                "left pull", "33",
                "left open", "right open", "left pull", "1", "right pull", "11",
                "left open", "right open", "left pull", "1", "right pull", "unpaired",
                "left open", "right open", "left pull", "unpaired"), run.output().lines().toList());

        var stages = List.of("left open", "right open", "left pull", "right pull");
        assertStageFailures(result, cp, 1, stages, stages);
        assertStageFailures(result, cp, 2, List.of("left open", "right open", "left pull", "1", "right pull"), stages);

        var exhausted = objects.helper.runJava("-Dmode=3", "-Dfail=right pull", "-cp", cp, result.mainClass());
        assertEquals(0, exhausted.exit(), exhausted.output());
        assertEquals(List.of("left open", "right open", "left pull", "0",
                "left open", "right open", "left pull", "unpaired"), exhausted.output().lines().toList());
    }

}
