package org.eclipse.ceylon.fenix.jvm;

import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PairedStreamCompilerTest extends StreamCompilerTestSupport {
    @Test void iterableIndexedKeepsIndependentCountersAndOriginalPullOrder() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/indexed-entries.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("indexed-entries")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("homonym", "0", "left", "1", "missing", "2", "right", "0", "text",
                "0", "direct", "1", "missing", "0", "widened", "1", "missing", "built", "open", "open", "opened",
                "pull", "0", "left", "pull", "0", "left",
                "pull", "1", "missing", "pull", "2", "right", "pull",
                "pull", "1", "missing", "pull", "2", "right", "pull",
                "built empty", "open empty", "pull", "empty end"), run.output().lines().toList());

        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(1259, 1261, 1262, 1263, 1264))
            assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/Iterable.ceylon\t" + line + "\t")),
                    "Missing original indexed source line " + line);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var view = sourceMethod(program, ir[0], source, " failing(").invoke(null);
            var cursor = sourceMethod(program, ir[0], source, " open(").invoke(null, view);
            var pull = sourceMethod(program, ir[0], source, " pull(");
            var counter = Arrays.stream(cursor.getClass().getDeclaredFields())
                    .filter(field -> field.getType() == long.class).findFirst().orElseThrow();
            counter.setAccessible(true);
            assertEquals(0, counter.getLong(cursor));
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> pull.invoke(null, cursor));
            assertInstanceOf(ArithmeticException.class, failure.getCause());
            assertEquals(0, counter.getLong(cursor));
            var entry = pull.invoke(null, cursor);
            assertEquals(0L, sourceMethod(program, ir[0], source, " entryIndex(").invoke(null, entry));
            assertEquals(21L, sourceMethod(program, ir[0], source, " entryItem(").invoke(null, entry));
            assertEquals(1, counter.getLong(cursor));
            var finished = pull.invoke(null, cursor);
            assertSame(finished, pull.invoke(null, cursor));
            assertEquals(1, counter.getLong(cursor));
        }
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

    @Test void wideningRequiresTheActualCheckedSequenceRefinement() throws Exception {
        RejectionBatch.reject(temp.resolve("partial-sequence-widening"), List.of(
                """
                {Integer+} keep({Integer+} source) => source;
                shared void run() {
                    value range = -9223372036854775808..9223372036854775807;
                    value widened = keep(range);
                    print(widened.sequence().first);
                }
                """,
                """
                {Integer+} keep({Integer+} source) => source;
                shared void run() {
                    value widened = keep(Singleton(73));
                    value stored = widened.sequence;
                    print(stored().first);
                }
                """), diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void iterableIndexedRequiresTheAdmittedDefaultAndExactElement() throws Exception {
        RejectionBatch.reject(temp.resolve("indexed-boundaries"), List.of(
                "void bad() { value entries = {true}.indexed; }",
                "void bad({Integer?*} source) { value entries = source.indexed; }",
                "void bad() { value entries = Singleton<Integer?>(null).indexed; }",
                "void bad() { value entries = Singleton(true).indexed; }",
                "void bad({String*} source) { source.indexed.sequence(); }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
        String override = """
                import ceylon.language { emptyEntries=empty }
                class Override() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => {17}.iterator();
                    shared actual {<Integer->Integer>*} indexed => emptyEntries;
                }
                void dump({Integer*} source) {
                    for (key->item in source.indexed) { print(key); print(item); }
                    else { print("complete"); }
                }
                shared void run() { dump(Override()); }
                """;
        RejectionBatch.reject(temp.resolve("indexed-source-overrides"), List.of(
                override, override.replace("indexed => emptyEntries", "indexed = emptyEntries")),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && diagnostic.message().equals("Source-defined Iterable.indexed refinements are unsupported"));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("indexed-owners")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("true", "direct input", "direct ready", "0", "tag", "0", "tag",
                "null input", "widened ready", "0", "missing", "0", "missing", "finished", "empty", "0", "42", "0", "word"),
                run.output().lines().toList());
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (String original : List.of("Empty.ceylon\t89\t", "Singleton.ceylon\t14\t",
                "Singleton.ceylon\t60\t", "Singleton.ceylon\t209\t"))
            assertTrue(mappings.contains("/" + original), mappings);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var empty = sourceMethod(program, ir[0], source, " emptyOwner(").invoke(null);
            assertSame(empty, sourceMethod(program, ir[0], source, " directEmpty(").invoke(null));
            assertSame(empty, sourceMethod(program, ir[0], source, " indexed(").invoke(null, empty));
        }
        RejectionBatch.reject(temp.resolve("singleton-owner-boundaries"), List.of(
                """
                {String*} asIterable({String*} source) => source;
                void bad() {
                    value singleton = asIterable(Singleton("item"));
                    for (mapped in singleton.map((String s) => s)) { print(mapped); }
                }
                """), diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                && diagnostic.message().startsWith("A Singleton indexed receiver requires direct indexed access"));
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "name a", "1", "a", "name b", "2", "b", "20", "name c", "3", "c", "30",
                "outer", "break", "name a", "1", "a", "outer", "empty else", "1", "1", "paired else",
                "1", "1", "-1", "2"), run.output().lines().toList());
    }

    @Test void forPairSeparatesCheckerArityAndJvmPatternBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("for-pair-checker"), List.of(
                "void bad() { for ([a,b,c] in {[1,2]}) { print(a); } }",
                "void bad() { for ([a,b] in {[1,2]}) { print(a); } else { print(a); } }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.SEMANTIC);
        RejectionBatch.reject(temp.resolve("for-pair-boundaries"), List.of(
                "void bad() { for ([[a,b],c] in {[[1,2],3]}) { print(a); } }",
                "void bad() { for ([a,*rest] in {[1,2]}) { print(a); } }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("for-pair-elements"), List.of(
                "void bad() { for ([a,b,c] in {[1,2,3]}) { print(a); } }",
                "void bad() { for ([a,b] in {[true,false]}) { print(a); } }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void iterablePairedSeedsEachCursorAndReusesItsOriginalStateTransition() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/adjacent-pairs.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("adjacent-pairs")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "open source", "source", "first opened", "open source", "source", "second opened",
                "source", "12", "source", "23", "source", "12", "source", "finished", "source", "finished",
                "source", "23", "direct", "12", "23", "nullable", "-1", "2", "2", "-1", "single", "empty",
                "after exhaustion", "raw 1", "raw 2", "finished", "raw 3", "12", "raw 4", "finished",
                "after empty seed", "raw 1", "finished", "finished"), run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(1306, 1308, 1310, 1311, 1312, 1313))
            assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/Iterable.ceylon\t" + line + "\t")),
                    "Missing original Iterable.ceylon line " + line);
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/Empty.ceylon\t98\t")), "Missing original Empty.paired");

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var empty = sourceMethod(program, ir[0], source, " emptyValue(").invoke(null);
            assertSame(empty, sourceMethod(program, ir[0], source, " exactEmpty(").invoke(null));
            assertSame(empty, sourceMethod(program, ir[0], source, " widenedEmpty(").invoke(null));
            for (var entry : List.of(" failOpen(", " failSeed(")) {
                var method = sourceMethod(program, ir[0], source, entry);
                var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(null));
                assertInstanceOf(ArithmeticException.class, failure.getCause());
            }
        }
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("3\n3\n5\n5\n-1\n-2\n7\n7\n", run.output());
    }

    @Test void adjacentTupleNullabilityFollowsTheCheckedProducer() throws Exception {
        var source = """
                [Integer,Integer]|Finished present() => {1,2}.paired.iterator().next();
                [Integer?,Integer?]|Finished nullable() {
                    {Integer?*} input = {null,22};
                    return input.paired.iterator().next();
                }
                shared void run() {}
                """;
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("adjacent-nullability")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(result.mainClass());
            for (var name : List.of("present", "nullable")) {
                var pair = sourceMethod(program, ir[0], source, " " + name + "(").invoke(null);
                var nullability = pair.getClass().getMethod(ScalarIr.SEQUENCE_ADMITS_NULL);
                nullability.setAccessible(true);
                assertEquals(name.equals("nullable"), nullability.invoke(pair), name);
            }
        }
    }

    @Test void iterablePairedRequiresControlledElementsOwnersAndTraversal() throws Exception {
        RejectionBatch.reject(temp.resolve("adjacent-rejections"), List.of(
                "void bad() { value ignored = {\"a\",\"b\"}.paired; }",
                "Integer bad({Integer*} source) => source.paired.size;",
                "Boolean bad() { value copied = empty.paired; return copied.empty; }",
                "void bad() { for (pair in Singleton(1).paired) {} }",
                "class Values() satisfies {Integer*} { shared actual Iterator<Integer> iterator() => {1}.iterator(); shared actual {Integer[2]*} paired => {[1,2]}; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().contains("Iterable.paired") || diagnostic.message().contains("fixed-pair stream")
                            || diagnostic.message().equals("Unsupported JVM scalar expression: QualifiedMemberExpression")));
    }

    @Test void zipPairsUsesOriginalMapPairsForFreshTypedPairsAndReplay() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/zip-pairs.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("zip-pair-streams")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("zipped", "source a", "a", "1", "source b", "b", "2",
                "replay", "source a", "a", "1", "source b", "b", "2", "11", "22", "10", "40",
                "empty left", "empty right"), run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/zip.ceylon\t56\t")), mappings.toString());
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t50\t")), mappings.toString());

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var stream = sourceMethod(program, ir[0], source, " make(").invoke(null);
            var open = sourceMethod(program, ir[0], source, " open(");
            var pull = sourceMethod(program, ir[0], source, " pull(");
            var first = open.invoke(null, stream);
            var second = open.invoke(null, stream);
            assertNotSame(first, second);
            var a = pull.invoke(null, first);
            var b = pull.invoke(null, first);
            var replay = pull.invoke(null, second);
            assertNotSame(a, b);
            assertNotSame(a, replay);
            assertNotSame(b, pull.invoke(null, second));
            assertSame(pull.invoke(null, first), pull.invoke(null, second));
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tuple-callables")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-Xverify:all", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("left\n2\n3\nright\n-1\nnullable\ntrue\n7\nfallback\n4\n40\n5\n50\n4\n40\n5\n50\n", run.output());
        var shapes = new HashSet<List<ScalarIr.Kind>>();
        for (var signature : ir[0].signatures()) {
            if (signature.parameters().size() == 1 && signature.result().carrier().equals(ScalarIr.FIXED_TUPLE))
                shapes.add(signature.result().arguments().stream().map(ScalarIr.Logical::carrier).toList());
        }
        assertEquals(Set.of(List.of(ScalarIr.Kind.STRING, ScalarIr.Kind.INTEGER),
                List.of(ScalarIr.Kind.INTEGER, ScalarIr.Kind.STRING),
                List.of(ScalarIr.Kind.INTEGER, ScalarIr.Kind.INTEGER),
                List.of(new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER), ScalarIr.Kind.STRING)), shapes);
    }

    @Test void zipEntriesUsesOriginalMapPairsAndOrderedShortestInputTraversal() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/zip-entries.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("zip-entry-streams")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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

        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/zip.ceylon\t32\t34")), mappings.toString());
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t50\t")), mappings.toString());

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var stream = sourceMethod(program, ir[0], source, " make(").invoke(null);
            var open = sourceMethod(program, ir[0], source, " open(");
            var pull = sourceMethod(program, ir[0], source, " pull(");
            var first = open.invoke(null, stream);
            var second = open.invoke(null, stream);
            assertNotSame(first, second);
            var a = pull.invoke(null, first);
            var replay = pull.invoke(null, second);
            assertNotSame(a, replay);
            assertEquals(a.getClass(), replay.getClass());
            var b = pull.invoke(null, first);
            assertNotSame(b, pull.invoke(null, second));
            assertSame(pull.invoke(null, first), pull.invoke(null, second));
        }
    }

    @Test void zipPairsAdmitsOnlyTheVerifiedTupleCallbackAndOrderedDomains() throws Exception {
        RejectionBatch.reject(temp.resolve("zip-pair-rejections"), List.of(
                "void bad() { zipPairs({1}, {\"a\"}); }",
                "void bad({Integer?*} left) { zipPairs(left, {1}); }",
                "void bad() { mapPairs({\"a\"}, {1}, (String x, Integer y) => [x,y]); }",
                "void bad() { zipEntries({1}, {2}); }",
                "void bad() { mapPairs({\"a\"}, {1}, Entry<String,Integer>); }",
                "void bad() { zip({\"a\"}, {[1,2]}); }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().startsWith("zipPairs requires") || diagnostic.message().startsWith("mapPairs requires")
                            || diagnostic.message().startsWith("zipEntries requires")
                            || diagnostic.message().startsWith("Stream elements require an exact admitted scalar")));
    }

    @Test void fixedPairStreamsKeepLazyCheckedPositionsAcrossDirectHelpers() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/fixed-pair-streams.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "label a", "100", "a", "1",
                "replay", "label a", "100", "a", "1", "label b", "200", "b", "2",
                "opened", "label a", "100", "a", "1",
                "7", "7", "19", "13", "33"), run.output().lines().toList());
    }

    @Test void fixedPairStreamsRequireExactShapesAndTraversal() throws Exception {
        RejectionBatch.reject(temp.resolve("fixed-pair-stream-rejections"), List.of(
                "void bad({[String,Integer]*} pairs) { pairs.sequence(); }",
                "void bad({[String,Integer]*} pairs) { value first = pairs.first; }",
                "void bad({[Integer[],Integer[]]*} pairs) {}",
                "void bad({[[Integer,Integer],Integer]*} pairs) {}",
                "void bad({[Integer,Integer*]*} pairs) {}",
                "void bad({[Integer|String,Integer]*} pairs) {}",
                "void bad() { {[Integer?,Integer]*} widened = {[1,2]}; }",
                "class Source() satisfies Iterator<[String,Integer]> { shared actual [String,Integer]|Finished next() => finished; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().contains("fixed-pair stream") || diagnostic.message().contains("Fixed-pair producers")
                            || diagnostic.message().contains("Stream elements require")
                            || diagnostic.message().contains("Fixed Tuple positions require")
                            || diagnostic.message().contains("Stream transport requires")));
    }

    @Test void originalMapProjectsFixedPairsLazilyThroughIndependentCursors() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/fixed-pair-map.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("fixed-pair-map")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "opened",
                "label pull first", "reading pull", "first", "label pull first", "reading pull", "1",
                "label pull chosen", "reading pull", "chosen", "label pull chosen", "reading pull", "2",
                "labels end", "readings end",
                "replay labels", "label pull first", "reading pull", "first", "label pull chosen", "reading pull", "chosen",
                "replay readings", "label pull first", "reading pull", "1", "label pull chosen", "reading pull", "2",
                "possibly empty constructed", "no labels", "no readings", "no rows"), run.output().lines().toList());
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(mappings.contains("/Iterable.ceylon\t409\t"));
        assertEquals(1, ir[0].producers().stream().filter(producer -> producer.location().source().endsWith("/Iterable.ceylon")
                && producer.location().line() == 409 && producer.ownerCapture()
                && producer.resultApplication().streamAbsence() == ScalarIr.StreamAbsence.OPEN).count());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            for (String maker : List.of("nonemptyView", "emptyView")) {
                var view = sourceMethod(program, ir[0], source, " " + maker + "(").invoke(null);
                var marker = view.getClass().getMethod(ScalarIr.STREAM_PERMITS_EMPTY);
                marker.setAccessible(true);
                assertEquals(maker.equals("emptyView"), marker.invoke(view), maker);
            }
        }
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
                {String?+} nullable() => {["present",1]}.map<String?>(([String,Integer] row) => row[0]);
                {String+} nonnull() => {["definite",2]}.map(([String,Integer] row) => row[0]);
                {String?*} listedNullable() {
                    Recipe recipe = Choice();
                    return recipe.show<String?>(([String,Integer] row) => row[0]);
                }
                {[String,Integer]*} relay({[String,Integer]*} input) => input;
                {String*} projectedEmpty() => relay([]).map(([String,Integer] row) => row[0]);
                [] canonicalEmpty() => [];
                shared void run() {
                    value view = selected();
                    Recipe recipe = Choice();
                    value additional = recipe.show(([String,Integer] row) { print("encode"); return row[0]; });
                    print("ready");
                    for (word in view) { print(word else "missing"); }
                    for (word in view) { print(word else "missing"); }
                    for (word in additional) { print(word); }
                    for (word in nullable()) { print(word else "missing"); }
                    for (word in nonnull()) { print(word); }
                }
                """;
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("private-projection")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "-Xverify:all", "--limit-modules", "java.base",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("actual", "chosen", "ready", "apply", "independent", "apply", "independent",
                "encode", "other", "present", "definite"), run.output().lines().toList());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            for (var name : List.of("selected", "nullable", "listedNullable", "nonnull")) {
                var view = sourceMethod(program, ir[0], source, " " + name + "(").invoke(null);
                var marker = view.getClass().getMethod(ScalarIr.SEQUENCE_ADMITS_NULL);
                marker.setAccessible(true);
                assertEquals(!name.equals("nonnull"), marker.invoke(view), name);
            }
            var empty = sourceMethod(program, ir[0], source, " canonicalEmpty(").invoke(null);
            var projected = sourceMethod(program, ir[0], source, " projectedEmpty(").invoke(null);
            assertSame(empty, projected);
        }
    }

    @Test void originalFixedPairMapRejectsUncheckedCallbacksAndOwners() throws Exception {
        RejectionBatch.reject(temp.resolve("fixed-pair-map-rejections"), List.of(
                "void bad() { zipPairs({1},{2}).map(([Integer,Integer] row) => row[0]); }",
                "void bad() { zipPairs({\"a\"},{1}).map(([String,Integer] row) => row[2]); }",
                "void bad() { zipPairs({\"a\"},{1}).map(([String,Integer] row) => row[0] + \"!\"); }",
                "void bad() { zipPairs({\"a\"},{1}).map<String?>(([String,Integer] row) => row[0]); }",
                "void bad() { value project = zipPairs({\"a\"},{1}).map<String>; }",
                """
                void bad() {
                    value project = ([String,Integer] row) => row[0];
                    zipPairs({"a"},{1}).map(project);
                }
                """,
                "void bad() { Singleton([\"a\",1]).map(([String,Integer] row) => row[0]); }",
                """
                {[String,Integer]*} none() => empty;
                void bad() {
                    value rows = none();
                    rows.map(([String,Integer] row) => row[0]);
                }
                """,
                """
                {String*} project({[String,Integer]*} rows) => rows.map(([String,Integer] row) => row[0]);
                {[String,Integer]*} keep({[String,Integer]*} rows) => rows;
                void bad() { project(keep(empty)); }
                """,
                """
                {[String,Integer]*} either(Boolean populated) {
                    if (populated) { return zipPairs({"yes"}, {1}); }
                    return empty;
                }
                void bad(Boolean populated) { either(populated).map(([String,Integer] row) => row[0]); }
                """,
                """
                class Source() satisfies {[String,Integer]*} {
                    shared actual Iterator<[String,Integer]> iterator() => emptyIterator;
                    shared actual {Result*} map<Result>(Result collecting([String,Integer] row)) => [];
                }
                void bad() { {[String,Integer]*} saved = Source(); saved.map(([String,Integer] row) => row[0]); }
                """),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("argument", "ready",
                "labels first", "label first", "reading pull", "first", "label chosen", "reading pull", "chosen",
                "labels replay", "label first", "reading pull", "first", "label chosen", "reading pull", "chosen",
                "readings first", "label first", "reading pull", "1", "label chosen", "reading pull", "2",
                "empty ready", "no labels", "no readings", "listed", "7"), run.output().lines().toList());
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (String original : List.of("Iterable.ceylon\t409\t", "unzip.ceylon\t30\t", "unzip.ceylon\t44\t", "unzip.ceylon\t45\t"))
            assertTrue(mappings.contains("/" + original), () -> "Missing original mapping for " + original);
    }

    @Test void originalUnzipPairsRejectsUncheckedOwnersShapesAndEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("unzip-pairs-rejections"), List.of(
                "void bad() { unzipPairs(zipPairs({1},{2})); }",
                "void bad() { value saved = unzipPairs<String,Integer,Null>; }",
                "void bad() { unzipPairs<String,Integer,Null>(empty); }",
                """
                {[String,Integer]*} none() => empty;
                void bad() { value rows = none(); unzipPairs(rows); }
                """,
                """
                void bad() {
                    let ([labels, readings] = unzipPairs(zipPairs({"a"},{1})));
                    {String*} widened = labels;
                }
                """,
                """
                void consume({String*} input) {}
                void bad() {
                    let ([labels, readings] = unzipPairs(zipPairs({"a"},{1})));
                    consume(labels);
                }
                """,
                """
                [{String+},{Integer+}] bad() {
                    value rows = zipPairs({"a"},{1});
                    return [rows.map(([String,Integer] row) => row[0]), rows.map(([String,Integer] row) => row[1])];
                }
                """),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void optionalFixedPairsKeepOuterAbsenceAndNullablePositionsDistinct() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/optional-fixed-pairs.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("label evaluated", "chosen", "2", "reading evaluated", "2", "missing reading", "no pair"),
                run.output().lines().toList());
    }

    @Test void optionalFixedPairsRequireExactTypedLocalAndHelperBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("optional-fixed-pair-rejections"), List.of(
                "[Integer,Integer]? bad([Integer,Integer]? row) => row;",
                "[Integer,Integer?]? keep([Integer,Integer?]? row) => row; void bad() { keep([1,2]); }",
                "class Bad([String,Integer]? row) {}",
                "void bad() { variable [String,Integer]? row = null; }",
                "[String,Integer]? keep([String,Integer]? row) => row; void bad() { value saved = keep; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().startsWith("Optional fixed Tuple transport requires")
                            || diagnostic.message().startsWith("A fixed Tuple requires")
                            || diagnostic.message().startsWith("Fixed Tuple")));
    }

    @Test void findPairExecutesOriginalSearchAndStopsAtMatchOrExhaustion() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/find-pair.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("nullable listed", "2", "missing reading", "heterogeneous", "chosen", "2",
                "early match", "left argument", "right argument", "left open", "right open",
                "left pull", "right pull", "match predicate", "left pull", "right pull", "match predicate", "2", "missing reading",
                "left shorter", "left open", "right open", "left pull", "right pull", "miss predicate", "left pull", "no pair",
                "right shorter", "left open", "right open", "left pull", "right pull", "miss predicate", "left pull", "right pull", "no pair",
                "left empty", "left open", "right open", "left pull", "no pair",
                "right empty", "left open", "right open", "left pull", "right pull", "no pair",
                "listed miss", "miss predicate", "miss predicate", "no pair", "canonical empty", "no pair"), run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(83, 84, 85, 86, 87, 88, 91))
            assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/pairs.ceylon\t" + line + "\t")),
                    "Missing original findPair line " + line);
    }

    @Test void findPairRequiresApprovedInputsAndDirectPredicates() throws Exception {
        RejectionBatch.reject(temp.resolve("find-pair-rejections"), List.of(
                "void bad() { findPair({1}, {10}, (Integer a, Integer b) => true); }",
                "void bad() { findPair({1}, {\"label\"}, (Integer a, String b) => true); }",
                """
                void bad() {
                    value predicate = (String label, Integer reading) => true;
                    findPair({\"label\"}, {1}, predicate);
                }
                """,
                "void bad() { value saved = findPair<String,Integer>; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && diagnostic.message().startsWith("findPair requires"));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("map-pair-absence")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of(
                "listed built", "forwarded", "map", "11", "map", "22",
                "exact built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull",
                "left built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull",
                "right built", "left open", "right open", "left pull", "right pull",
                "both built", "left open", "right open", "left pull", "right pull", "map", "11", "left pull"),
                run.output().lines().toList());

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var owners = new HashSet<Class<?>>();
            for (var maker : List.of("makeExact", "makeLeftMaybe", "makeRightMaybe", "makeBothMaybe")) {
                var stream = sourceMethod(program, ir[0], source, " " + maker + "(").invoke(null);
                var type = stream.getClass();
                owners.add(type);
                var marker = type.getMethod(ScalarIr.STREAM_PERMITS_EMPTY);
                marker.setAccessible(true);
                assertEquals(!maker.equals("makeExact"), marker.invoke(stream), maker);
            }
            assertEquals(4, owners.size());
        }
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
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
        var empty = objects.helper.tool("java", "-Dmode=2", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
        assertEquals(0, empty.exit(), empty.output());
        assertEquals(List.of("left source", "right source", "mapper factory", "constructed", "left open", "right open",
                "first opened", "left pull", "after pulls"), empty.output().lines().toList());

        var effects = List.of("left source", "right source", "mapper factory", "constructed",
                "left open", "right open", "first opened", "left pull", "right pull", "mapper");
        assertStageFailures(result, cp, 1, effects, List.of(
                "left source", "right source", "mapper factory", "left open", "right open", "left pull", "right pull", "mapper"));

        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv")).stream()
                .filter(line -> line.contains("/pairs.ceylon\t")).toList();
        for (int line : List.of(45, 46, 48, 50, 53))
            assertTrue(mappings.stream().anyMatch(entry -> entry.contains("/pairs.ceylon\t" + line + "\t")), mappings.toString());
        assertTrue(mappings.stream().allMatch(line -> Integer.parseInt(line.split("\t")[2]) <= 62), mappings.toString());
    }

    @Test void mapPairsRequiresTheAdmittedScalarAndAbsenceApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("map-pair-rejections"), List.of(
                "void bad() { mapPairs({1}, {2}, (Object x, Integer y) => y); }",
                "void bad({String*} left, {Integer*} right) { mapPairs(left, right, (String x, Integer y) => y); }",
                "void bad({Integer*} left, {Integer*} right) { mapPairs(left, right, (Integer x, Integer y) => x==y); }",
                "void bad() { value retained = mapPairs<Integer,Integer,Integer,Null,Null>; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && diagnostic.message().startsWith("mapPairs requires"));
    }

    @Test void nullablePairedInputsKeepTheirExactSignaturesAndTreatNullAsData() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/nullable-pairs.ceylon"));
        var configured = System.getenv("FENIX_BOOTSTRAP_LIB");
        var bootstrap = configured != null && !configured.isBlank() ? Path.of(configured)
                : Path.of(System.getenv("LOCALAPPDATA"), "ceylon-fenix", "bootstrap", "060c4faecb", "lib");
        var runtime = bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        var support = List.of(bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"),
                bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"));
        var expected = List.of("true", "-1", "10", "true", "false", "10", "-2", "20", "2", "true",
                "left open", "right open", "left pull", "right pull", "-3", "-4",
                "left pull", "right pull", "2", "2", "left pull", "false",
                "a", "1", "b", "2", "true", "true", "7", "22", "21");
        for (boolean linked : List.of(false, true)) {
            var output = temp.resolve(linked ? "linked-pairs" : "embedded-pairs");
            var options = new JvmCompileOptions(new EntryPoint("", "run"), output,
                    new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(linked ? support : List.of()), linked ? runtime : null);
            var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("nullable-pairs.ceylon", "", source)), options,
                    app -> {
                        var predicates = app.functions().stream().filter(f -> f.location() != null
                                && f.location().source().endsWith("/pairs.ceylon") && f.location().line() == 126).toList();
                        assertEquals(5, predicates.size());
                        assertEquals(5, predicates.stream().map(ScalarIr.Function::binding).distinct().count());
                        var nullableInteger = new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER);
                        var signatures = predicates.stream().map(f ->
                                ((ScalarIr.Callable) f.parameters().getLast().type()).parameters().stream()
                                        .map(ScalarIr.Logical::carrier).toList()).collect(java.util.stream.Collectors.toSet());
                        assertEquals(Set.of(List.of(ScalarIr.Kind.INTEGER, ScalarIr.Kind.INTEGER),
                                List.of(nullableInteger, ScalarIr.Kind.INTEGER), List.of(ScalarIr.Kind.INTEGER, nullableInteger),
                                List.of(nullableInteger, nullableInteger), List.of(ScalarIr.Kind.STRING, ScalarIr.Kind.INTEGER)), signatures);
                        return new JavaEmitter().emit(app);
                    }, stage -> {});
            var cp = objects.helper.classes(result).toString();
            if (linked) {
                cp += java.io.File.pathSeparator + runtime;
                for (var dependency : support) cp += java.io.File.pathSeparator + dependency;
            }
            var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals(expected, run.output().lines().toList());
        }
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("33",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1", "10",
                "left pull", "right pull", "720", "2", "20", "left pull", "right pull", "72040",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "7",
                "left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1703"), run.output().lines().toList());

        var failing = objects.helper.tool("java", "-Dfail=true", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
        assertEquals(1, failing.exit(), failing.output());
        var lines = failing.output().lines().toList();
        var trace = List.of("left argument", "right argument", "initial", "callback factory", "left open", "right open",
                "left pull", "right pull", "7", "1", "10");
        assertEquals(trace, lines.subList(0, trace.size()), failing.output());
        assertTrue(lines.get(trace.size()).contains("java.lang.ArithmeticException: / by zero"), failing.output());
        assertFalse(lines.contains("after callback"), failing.output());

        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv")).stream()
                .filter(line -> line.contains("/pairs.ceylon\t")).toList();
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t182\t")), mappings.toString());
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t184\t")), mappings.toString());
        assertTrue(mappings.stream().allMatch(line -> {
            int original = Integer.parseInt(line.split("\t")[2]);
            return original >= 157 && original <= 187;
        }), mappings.toString());
    }

    @Test void foldPairsRequiresExactIntegerAccumulatorAndCallback() throws Exception {
        RejectionBatch.reject(temp.resolve("fold-pair-rejections"), List.of(
                "Integer? bad() => foldPairs<Integer?,Integer,Integer>({1}, {2}, null, (Integer? p, Integer x, Integer y) => p);",
                "Integer bad() => foldPairs({\"x\"}, {2}, 0, (Integer p, String x, Integer y) => p+y);",
                "Integer bad() => foldPairs<Integer,Integer,Integer>({1}, {2}, 0, (Object p, Integer x, Integer y) => x+y);",
                "void bad() { value retained = foldPairs<Integer,Integer,Integer>; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && diagnostic.message().startsWith("foldPairs requires"));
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("11", "22",
                "left argument", "right argument", "left open", "right open",
                "left pull", "right pull", "11", "left pull", "right pull", "22", "left pull", "right pull",
                "left open", "right open", "left pull", "right pull", "11", "left pull", "right pull", "22", "left pull",
                "left open", "right open", "left pull",
                "left open", "right open", "left pull", "right pull", "done"), run.output().lines().toList());

        var failing = objects.helper.tool("java", "-Dfail=true", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
        assertEquals(1, failing.exit(), failing.output());
        var lines = failing.output().lines().toList();
        var trace = List.of("left argument", "right argument", "left open", "right open", "left pull", "right pull", "11");
        assertEquals(trace, lines.subList(0, trace.size()), failing.output());
        assertTrue(lines.get(trace.size()).contains("java.lang.ArithmeticException: / by zero"), failing.output());
        assertFalse(lines.contains("after callback"), failing.output());

        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv")).stream()
                .filter(line -> line.contains("/pairs.ceylon\t")).toList();
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t202\t")), mappings.toString());
        assertTrue(mappings.stream().allMatch(line -> {
            int original = Integer.parseInt(line.split("\t")[2]);
            return original >= 189 && original <= 206;
        }), mappings.toString());
    }

    @Test void eachPairRequiresExactIntegerStreamsAndAnEffectCallback() throws Exception {
        RejectionBatch.reject(temp.resolve("each-pair-rejections"), List.of(
                "void bad() { eachPair({2}, {\"x\"}, (Integer x, String y) => print(y)); }",
                "void bad() { eachPair({1}, {2}, (Object x, Integer y) => print(y)); }",
                "void bad() { eachPair({1}, {2}, (Integer x, Integer y) => x + y); }",
                "void show(Integer x, Integer y) {} void bad() { value result = eachPair({1}, {2}, show); }",
                "void bad() { value retained = eachPair<Integer,Integer>; }",
                "void generic<T>(T item, void apply(T x, T y)) { apply(item, item); }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().startsWith("eachPair requires")
                            || diagnostic.message().startsWith("Only required value parameters")));
    }

    @Test void pairedPredicatesExecuteOriginalBodiesAndStopOnDecision() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/paired-predicates.ceylon"));
        var result = objects.helper.compile(source);
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("true",
                "left open", "right open", "left pull", "right pull", "1", "10",
                "left pull", "right pull", "2", "20", "true",
                "left open", "right open", "left pull", "right pull", "1", "10", "false",
                "left open", "right open", "left pull", "false",
                "left open", "right open", "left pull", "right pull", "true",
                "false", "true"), run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv")).stream()
                .filter(line -> line.contains("/pairs.ceylon\t")).toList();
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t117\t")), mappings.toString());
        assertTrue(mappings.stream().anyMatch(line -> line.contains("/pairs.ceylon\t148\t")), mappings.toString());
        assertTrue(mappings.stream().allMatch(line -> {
            int original = Integer.parseInt(line.split("\t")[2]);
            return original >= 94 && original <= 124 || original >= 126 && original <= 155;
        }), mappings.toString());
    }

    @Test void pairedPredicatesKeepExactIntegerAndCallbackBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("paired-predicate-rejections"), List.of(
                "Boolean bad() => anyPair({1}, {\"x\"}, (Integer x, String y) => true);",
                "Boolean bad() => anyPair({1,\"x\"}, {2}, (Integer|String x, Integer y) => y==2);",
                "Boolean bad() => everyPair({1}, {1}, (Object x, Integer y) => true);",
                "void bad() { value retained = anyPair<Integer,Integer>; }"
        ), diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                && diagnostic.message().startsWith("Paired predicates require"));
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
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", cp, result.mainClass());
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

        var exhausted = objects.helper.tool("java", "-Dmode=3", "-Dfail=right pull", "-cp", cp, result.mainClass());
        assertEquals(0, exhausted.exit(), exhausted.output());
        assertEquals(List.of("left open", "right open", "left pull", "0",
                "left open", "right open", "left pull", "unpaired"), exhausted.output().lines().toList());
    }

    @Test void orderedCursorConditionsRequireTheAdmittedIteratorSlot() throws Exception {
        var result = objects.rejected("""
                class Impostor() { shared Integer|Finished next() => 1; }
                shared void run() {
                    value left = Impostor();
                    value right = {2}.iterator();
                    if (!is Finished x = left.next(), !is Finished y = right.next()) { print(x + y); }
                }
                """, Diagnostic.Origin.UNSUPPORTED);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 5
                && d.message().contains("Ordered cursor bindings require direct Iterator.next()")), result.diagnostics().toString());
    }
}
