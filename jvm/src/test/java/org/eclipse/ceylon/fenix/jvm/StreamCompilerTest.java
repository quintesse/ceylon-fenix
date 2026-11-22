package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StreamCompilerTest {
    @TempDir(factory=JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup(){objects=new ReferenceObjectCompilerTest();objects.temp=temp;objects.setup();}

    @Test void closedEntryConstructionAndReadsPreserveOperandOrder() throws Exception {
        var main = new SourceUnit("run.ceylon", "", """
                import ceylon.language { Entry }
                String named(String key) { print("key " + key); return key; }
                Integer counted(Integer item) { print(item); return item; }
                String->Integer keep(String->Integer entry) => entry;
                void read(String->Integer entry) {
                    print(entry.key);
                    print(entry.item);
                }
                shared void run() {
                    value direct = "seed"->7;
                    read(keep(direct));
                    value operator = named("operator")->counted(21);
                    value explicit = Entry<String,Integer>(named("explicit"), counted(32));
                    read(keep(operator));
                    read(explicit);
                    read(make(named("helper"), counted(43)));
                    read(Entry("inferred", 65));
                    print((named("receiver")->counted(54)).item);
                }
                """);
        var maker = new SourceUnit("maker.ceylon", "", """
                import ceylon.language { Record=Entry }
                Record<String,Integer> make(String key, Integer item) => Record<String,Integer>(key, item);
                """);
        var compiled = CeylonJvmCompiler.compile(List.of(main, maker),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("closed-entry")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("seed", "7", "key operator", "21", "key explicit", "32", "operator", "21",
                "explicit", "32", "key helper", "43", "helper", "43", "inferred", "65", "key receiver", "54", "54"),
                run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(20, 25, 28))
            assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/Entry.ceylon\t" + line + "\t")),
                    "Missing original Entry.ceylon line " + line);
    }

    @Test void originalEntryPairPreservesExactPositionsAndEvaluatesReceiverOnce() throws Exception {
        var compiled = objects.helper.compile("""
                String->Integer receive(String key, Integer item) {
                    print("receiver " + key);
                    return key->item;
                }
                Integer->String? indexed(Integer key, String? item) => key->item;
                void readIndexed(Integer->String? entry) {
                    let ([index, text] = entry.pair);
                    print(index + 10);
                    print(text else "missing");
                    print(entry.item else "absent item");
                }
                shared void run() {
                    let ([label, number] = receive("seed", 7).pair);
                    print(label);
                    print(number);
                    value second = receive("other", 8);
                    let ([label2, number2] = second.pair);
                    print(label2 + "!");
                    print(number2 + 1);
                    let ([left, right] = (20->30).pair);
                    print(left + right);
                    let ([position, text] = (3->"present").pair);
                    print(position + 1);
                    print(text + "!");
                    readIndexed(indexed(0, null));
                    readIndexed(Entry<Integer,String?>(1, "right"));
                    readIndexed(Entry<Integer,String?>(2, null));
                }
                """);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("receiver seed", "seed", "7", "receiver other", "other!", "9", "50", "4", "present!",
                "10", "missing", "absent item", "11", "right", "right", "12", "missing", "absent item"),
                run.output().lines().toList());
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/Entry.ceylon\t34\t")),
                "Missing original Entry.pair tuple body");
    }

    @Test void closedEntryRejectsUnsupportedShapesAndTransport() throws Exception {
        RejectionBatch.reject(temp.resolve("entry-boundaries"), List.of(
                "void bad() { value entry = true->7; }",
                "void bad() { value entry = \"seed\"->null; }",
                "void bad() { variable String->Integer entry = \"seed\"->7; }",
                "void bad() { Entry<Object,Integer> entry = \"seed\"->7; }",
                "void bad() { Entry<Integer,String?> entry = 1->\"text\"; }",
                "void bad() { print((\"seed\"->7).pair); }",
                "void bad() { value entry = \"seed\"->7; print(entry.string); }",
                "void bad() { value entries = {\"seed\"->7}; print(entries.size); }",
                "void bad() { value callback = Entry<String,Integer>; }",
                "class Bad(shared String->Integer entry) {}",
                "String->Integer make(String key, Integer item) => key->item; void bad() { value callback = make; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void listedEntryStreamsKeepCheckedElementsAndReplayEachCursor() throws Exception {
        var compiled = objects.helper.compile("""
                String named(String key) { print("key " + key); return key; }
                Integer counted(Integer item) { print("item"); return item; }
                String? text(String? item) { print("pull text"); return item; }
                {<String->Integer>+} listed() => {named("a")->counted(1), named("b")->counted(2)};
                {<String->Integer>+} keepNonempty({<String->Integer>+} entries) => entries;
                {<String->Integer>*} keep({<String->Integer>*} entries) => entries;
                {<String->Integer>+} savedEntry(String->Integer entry) => {entry};
                {<Integer->String?>+} indexed() => {0->text(null), 1->text("right")};
                {<Integer->String?>*} keepIndexed({<Integer->String?>*} entries) => entries;
                shared void run() {
                    value exact = keepNonempty(listed());
                    value saved = keep(exact);
                    print("constructed");
                    for (entry in exact) {
                        print(entry.key);
                        print(entry.item);
                        break;
                    }
                    print("replay");
                    for (entry in saved) {
                        print(entry.key);
                        print(entry.item);
                    } else { print("exhausted"); }
                    for (entry in keep(empty)) { print(entry.item); }
                    else { print("empty"); }
                    value prior = named("saved")->counted(9);
                    value cached = savedEntry(prior);
                    print("saved");
                    for (entry in cached) { print(entry.item); }
                    for (entry in cached) {
                        let ([label, number] = entry.pair);
                        print(label);
                        print(number);
                    }

                    value records = keepIndexed(indexed());
                    value first = records.iterator();
                    value second = records.iterator();
                    print("opened");
                    if (!is Finished left = first.next()) {
                        print(left.key);
                        print(left.item else "missing");
                    }
                    if (!is Finished right = second.next()) {
                        print(right.key);
                        print(right.item else "missing");
                    }
                    while (!is Finished entry = first.next()) {
                        print(entry.key);
                        print(entry.item else "missing");
                    }
                    while (!is Finished entry = second.next()) {
                        print(entry.key);
                        print(entry.item else "missing");
                    }
                    if (is Finished end = second.next()) { print("finished"); }
                }
                """);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "key a", "item", "a", "1", "replay", "key a", "item", "a", "1",
                "key b", "item", "b", "2", "exhausted", "empty", "key saved", "item", "saved", "9", "saved", "9",
                "opened", "pull text", "0", "missing", "pull text", "0", "missing",
                "pull text", "1", "right", "pull text", "1", "right", "finished"), run.output().lines().toList());
    }

    @Test void listedEntryStreamsRejectNewOwnersAndInexactTransport() throws Exception {
        RejectionBatch.reject(temp.resolve("entry-stream-boundaries"), List.of(
                "void bad({<String->Integer>*} entries) { entries.sequence(); }",
                "void bad({<String->Integer>*} entries) { value first = entries.first; }",
                "void bad() { {<Integer->String?>*} widened = {0->\"present\"}; }",
                "void bad() { value mixed = {1->\"present\", Entry<Integer,String?>(2,null)}; }",
                "void bad({Integer*} inputs) { value generated = {for (i in inputs) \"key\"->i}; }",
                "class Source() satisfies Iterator<String->Integer> { shared actual <String->Integer>|Finished next() => finished; }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && (diagnostic.message().contains("Entry stream") || diagnostic.message().contains("Entry producers")
                            || diagnostic.message().contains("Listed Entry") || diagnostic.message().contains("Stream elements")
                            || diagnostic.message().contains("Stream transport")));
    }

    @Test void forEntryBindsExactValuesAndUsesOrdinaryLoopControl() throws Exception {
        var compiled = objects.helper.compile("""
                String named(String name) { print("key " + name); return name; }
                Integer counted(Integer number) { print("item"); return number; }
                Integer->String? indexed(Integer key, String? item) => key->item;
                {<String->Integer>*} keep({<String->Integer>*} entries) => entries;
                shared void run() {
                    value outerKey = "outer";
                    value outerItem = 99;
                    value saved = keep({named("a")->counted(1), named("b")->counted(2), named("c")->counted(3)});
                    print("built");
                    for (key->item in saved) {
                        print(key + "!");
                        if (item == 1) { continue; }
                        print(item * 10);
                    } else { print("exhausted"); }
                    for (key->item in saved) {
                        print(key);
                        print(item);
                        break;
                    } else { print("unexpected else"); }
                    print(outerKey);
                    print(outerItem);
                    for (key->item in keep(empty)) { print(key); print(item); }
                    else { print("empty"); }
                    for (key->item in {indexed(0, null), indexed(1, "right")}) {
                        print(key + 10);
                        if (exists item) { print(item + "!"); }
                        else { print("missing"); }
                    }
                }
                """);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "key a", "item", "a!", "key b", "item", "b!", "20",
                "key c", "item", "c!", "30", "exhausted", "key a", "item", "a", "1",
                "outer", "99", "empty", "10", "missing", "11", "right!"), run.output().lines().toList());
    }

    @Test void forEntrySeparatesCheckerAndJvmBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("for-entry-checker"), List.of(
                "void bad() { for (Integer key->item in {\"seed\"->7}) { print(key); } }",
                "void bad() { for (key->item in {\"seed\"->7}) { key = \"change\"; } }",
                "void bad() { for (key->item in {\"seed\"->7}) { print(item); } else { print(key); } }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.SEMANTIC);
        RejectionBatch.reject(temp.resolve("for-entry-typed-boundary"), List.of(
                "void bad() { for (String key->item in {\"seed\"->7}) { print(item); } }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                        && diagnostic.message().contains("Entry traversal requires two plain immutable names"));
        RejectionBatch.reject(temp.resolve("for-entry-syntax-boundaries"), List.of(
                "void bad() { for ([first,second]->item in {[1,2]->7}) { print(item); } }",
                "void bad() { let (key->item = \"seed\"->7); print(item); }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void originalEntryConstructorCallbackUsesTheExistingCarrierAndExactArguments() throws Exception {
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("entry-callback.ceylon", "", """
                import ceylon.language { Record=Entry }
                String named(String key) { print("key " + key); return key; }
                Integer counted(Integer item) { print(item); return item; }
                String->Integer apply(String->Integer make(String key, Integer item), String key, Integer item) {
                    print("helper");
                    return make(named(key), counted(item));
                }
                Record<String,Integer> applyValue(Record<String,Integer>(String,Integer) make, String key, Integer item)
                    => (make)(key, item);
                shared void run() {
                    value first = apply(Record<String,Integer>, named("seed"), counted(7));
                    value second = applyValue((Record<String,Integer>), "other", 8);
                    value direct = Record<String,Integer>("direct", 9);
                    print(first.key);
                    print(first.item);
                    print(second.key);
                    print(second.item);
                    print(direct.key);
                    print(direct.item);
                }
                """)), new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("entry-callback")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("key seed", "7", "helper", "key seed", "7", "seed", "7", "other", "8", "direct", "9"),
                run.output().lines().toList());

        assertEquals(2, ir[0].closures().size());
        for (var adapter : ir[0].closures()) {
            assertTrue(adapter.captures().isEmpty());
            assertEquals(List.of(ScalarIr.Kind.STRING, ScalarIr.Kind.INTEGER),
                    adapter.body().parameters().stream().map(ScalarIr.Parameter::type).toList());
            var construction = assertInstanceOf(ScalarIr.ConstructExpr.class, adapter.body().body().getFirst().expression());
            assertEquals(adapter.signature().result().carrier(), construction.type());
            assertTrue(ir[0].objects().stream().anyMatch(owner -> owner.type().equals(construction.type())
                    && owner.type().binding().equals(construction.binding())));
        }
        var mappings = Files.readAllLines(classes.getParent().resolve("source-map.tsv"));
        assertTrue(mappings.stream().anyMatch(mapping -> mapping.contains("/Entry.ceylon\t20\t31")));
    }

    @Test void originalEntryConstructorCallbackRequiresDirectOriginationAndUse() throws Exception {
        String helper = "String->Integer apply(String->Integer make(String k,Integer n), String k,Integer n) => make(k,n); ";
        RejectionBatch.reject(temp.resolve("entry-callback-boundaries"), List.of(
                helper + "String->Integer hand(String k,Integer n) => k->n; void bad() { value e=apply(hand,\"a\",1); }",
                helper + "void bad() { value e=apply((String k,Integer n) => k->n,\"a\",1); }",
                "String->Integer bad(String->Integer make(String k,Integer n), String k,Integer n) { value saved=make; return saved(k,n); }",
                helper + "String->Integer bad(String->Integer make(String k,Integer n), String k,Integer n) => apply(make,k,n);",
                helper + "void bad() { value saved = apply; }",
                "Integer->String? bad(Integer->String? make(Integer k,String? item)) => make(0,null);"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void originalEntryMemberReferencesReadTheInvocationReceiver() throws Exception {
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("entry-member.ceylon", "", """
                import ceylon.language { Record=Entry }
                String->Integer record(String key, Integer item) {
                    print("build " + key);
                    return key->item;
                }
                String keys(String->Integer left, String->Integer right, String read(String->Integer entry)) {
                    print(read(left));
                    return read(right);
                }
                Integer items(String->Integer left, String->Integer right, Integer(String->Integer) read) {
                    print((read)(left));
                    return (read)(right);
                }
                String? nullableItems(Integer->String? left, Integer->String? right, String? read(Integer->String? entry)) {
                    print(read(left) else "missing");
                    return read(right);
                }
                shared void run() {
                    value first = record("one", 11);
                    value second = record("two", 22);
                    print(keys(first, second, Record<String,Integer>.key));
                    print(items(second, first, (Record<String,Integer>.item)));
                    print(nullableItems(Record<Integer,String?>(0, null), Record<Integer,String?>(1, "present"),
                        Record<Integer,String?>.item) else "unexpected");
                }
                """)), new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("entry-member-callback")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("build one", "build two", "one", "two", "22", "11", "missing", "present"),
                run.output().lines().toList());

        assertEquals(3, ir[0].closures().size());
        assertEquals(List.of(ScalarIr.Kind.STRING, ScalarIr.Kind.INTEGER, ScalarIr.Kind.NULLABLE_STRING),
                ir[0].closures().stream().map(adapter -> adapter.body().result()).toList());
        for (var adapter : ir[0].closures()) {
            assertTrue(adapter.captures().isEmpty());
            var parameter = adapter.body().parameters().getFirst();
            assertEquals(1, adapter.body().parameters().size());
            var read = assertInstanceOf(ScalarIr.MemberCall.class, adapter.body().body().getFirst().expression());
            var receiver = assertInstanceOf(ScalarIr.LocalRead.class, read.receiver());
            assertEquals(parameter.binding(), receiver.binding());
            assertTrue(ir[0].objects().stream().filter(owner -> owner.type().equals(receiver.type()))
                    .flatMap(owner -> owner.state().stream()).anyMatch(field -> field.getter().binding().equals(read.binding())));
        }
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(25, 28))
            assertTrue(mappings.contains("/Entry.ceylon\t" + line + "\t"), "Missing original Entry field mapping");
    }

    @Test void originalEntryMemberReferencesRequireDirectExactOriginAndUse() throws Exception {
        String helper = "String apply(String->Integer x, String read(String->Integer entry)) => read(x); ";
        RejectionBatch.reject(temp.resolve("entry-member-callback-boundaries"), List.of(
                helper + "String own(String->Integer x) => x.key; void bad() { print(apply(\"a\"->1, own)); }",
                helper + "void bad() { print(apply(\"a\"->1, (String->Integer x) => x.key)); }",
                helper + "String bad(String->Integer x, String read(String->Integer entry)) => apply(x, read);",
                "String bad(String->Integer x, String read(String->Integer entry)) { value saved=read; return saved(x); }",
                helper + "void bad() { value saved=apply; }",
                "void bad() { value saved=Entry<String,Integer>.key; }",
                """
                class Other(shared String key) {}
                String apply(Other x, String read(Other entry)) => read(x);
                void bad() { print(apply(Other("text"), Other.key)); }
                """,
                """
                Integer apply(Integer->String x, Integer read(Integer->String entry)) => read(x);
                void bad() { print(apply(0->"text", Entry<Integer,String?>.key)); }
                """), diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void originalMapProjectsEntriesLazilyThroughIndependentCursors() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/entry-map.ceylon"));
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("entry-map")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("keys built", "keys open", "keys open", "keys opened", "keys pull", "11", "a",
                "keys pull", "11", "a", "keys pull", "22", "b", "keys pull", "22", "b", "keys pull", "keys finished",
                "items built", "items opened", "text left", "left", "missing", "text right", "right",
                "text left", "left", "missing", "text right", "right", "1", "2", "empty built", "empty end",
                "direct indexed", "direct", "missing", "tail", "saved indexed", "saved", "missing", "tail"),
                run.output().lines().toList());
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (String original : List.of("Iterable.ceylon\t409\t", "Iterable.ceylon\t1263\t",
                "zip.ceylon\t32\t", "pairs.ceylon\t50\t", "Entry.ceylon\t25\t", "Entry.ceylon\t28\t"))
            assertTrue(mappings.contains("/" + original), () -> "Missing original mapping for " + original);
        assertEquals(1, ir[0].producers().stream().filter(producer -> producer.location().source().endsWith("/Iterable.ceylon")
                && producer.location().line() == 409 && producer.ownerCapture()
                && producer.resultApplication().streamAbsence() == ScalarIr.StreamAbsence.OPEN).count());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            for (String maker : List.of("keys", "emptyKeys")) {
                var view = sourceMethod(program, ir[0], source, " " + maker + "(").invoke(null);
                var marker = view.getClass().getMethod(ScalarIr.STREAM_PERMITS_EMPTY);
                marker.setAccessible(true);
                assertEquals(maker.equals("emptyKeys"), marker.invoke(view), maker);
            }
        }
    }

    @Test void originalEntryMapRequiresAnExactMemberAndAnAdmittedOwner() throws Exception {
        String entrySource = """
                class EntryCursor() satisfies Iterator<String->Integer> {
                    shared actual <String->Integer>|Finished next() => finished;
                }
                class Source() satisfies {<String->Integer>*} {
                    shared actual Iterator<String->Integer> iterator() => EntryCursor();
                    shared actual {Result*} map<Result>(Result collecting(String->Integer entry)) => [];
                }
                {<String->Integer>*} keep({<String->Integer>*} source) => source;
                void bad() { value mapped = keep(Source()).map(Entry<String,Integer>.key); }
                """;
        RejectionBatch.reject(temp.resolve("entry-map-boundaries"), List.of(
                "void bad() { value mapped = {\"a\"->1}.map((String->Integer entry) => entry.key); }",
                "void bad() { value mapped = {\"a\"->1}.map<String?>(Entry<String,Integer>.key); }",
                "void bad() { value mapped = {0->\"text\"}.map(Entry<Integer,String?>.key); }",
                "void bad() { value mapped = {\"a\"->1}.map; }",
                "void bad() { {<String->Integer>+} source = Singleton(\"a\"->1); value mapped = source.map(Entry<String,Integer>.key); }",
                entrySource), diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void projectedStreamPairKeepsTwoIndependentLazyViewsAndCheckedPositions() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/projected-stream-pair.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("project", "pair constructed", "pair bound", "open", "open", "both open",
                "pull", "0", "pull", "left", "pull", "1", "pull", "missing",
                "pull", "2", "pull", "pull", "right", "pull",
                "items replay", "open", "pull", "left", "pull", "missing", "pull", "right", "pull",
                "mixed constructed", "empty open", "empty pull", "empty done", "saved", "missing",
                "0", "1", "literal", "missing",
                "unzip argument", "unzip built", "unzip keys first", "open", "pull", "0", "pull", "1", "pull", "2", "pull",
                "unzip keys replay", "open", "pull", "0", "pull", "1", "pull", "2", "pull",
                "unzip items first", "open", "pull", "left", "pull", "missing", "pull", "right", "pull",
                "unzip empty built", "empty open", "empty pull", "unzip no keys", "empty open", "empty pull", "unzip no items",
                "0", "1", "chained", "missing"),
                run.output().lines().toList());
        var mappings = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (String original : List.of("Iterable.ceylon\t409\t", "Iterable.ceylon\t1263\t",
                "Entry.ceylon\t25\t", "Entry.ceylon\t28\t", "unzip.ceylon\t62\t", "unzip.ceylon\t63\t"))
            assertTrue(mappings.contains("/" + original), () -> "Missing original mapping for " + original);
    }

    @Test void projectedStreamPairRejectsUncheckedPositionsAndEscapes() throws Exception {
        String helper = """
                [{Integer+},{String?+}] make({<Integer->String?>+} source)
                    => [source.map(Entry<Integer,String?>.key), source.map(Entry<Integer,String?>.item)];
                """;
        RejectionBatch.reject(temp.resolve("projected-stream-pair-boundaries"), List.of(
                "[{Integer+},{String?+}] bad() => [{1}, {null, \"item\"}];",
                helper + "void bad() { value pair = make({\"item\",null}.indexed); print(pair.first.size); }",
                helper + "void bad() { let ([keys,items] = make({\"item\",null}.indexed)); print(keys.size); }",
                helper + "void bad() { let ([keys,items] = make({\"item\",null}.indexed)); items.sequence(); }",
                "[{Integer*},{String?+}] bad([{Integer+},{String?+}] pair) => pair;",
                """
                [{Integer+},{String?+}] bad({<Integer->Integer>+} counts, {<Integer->String?>+} items)
                    => [counts.map(Entry<Integer,Integer>.item), items.map(Entry<Integer,String?>.item)];
                """,
                "void bad() { value projected = unzipEntries({\"a\"->1}); }",
                "void bad() { value projected = unzipEntries({0->\"text\"}); }",
                "void bad() { value project = unzipEntries<Integer,String?,Nothing>; }",
                "void bad() { value projected = unzipEntries(Singleton(Entry<Integer,String?>(0,null))); }"),
                diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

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
        var runtime = temp.resolve("language.jar");
        LanguageLibraryBuilder.buildWithBoxedInteger(runtime);
        var expected = List.of("true", "-1", "10", "true", "false", "10", "-2", "20", "2", "true",
                "left open", "right open", "left pull", "right pull", "-3", "-4",
                "left pull", "right pull", "2", "2", "left pull", "false",
                "a", "1", "b", "2", "true", "true", "7", "22", "21");
        for (boolean linked : List.of(false, true)) {
            var output = temp.resolve(linked ? "linked-pairs" : "embedded-pairs");
            var options = new JvmCompileOptions(new EntryPoint("", "run"), output,
                    org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.empty(), linked ? runtime : null);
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
            if (linked) cp += java.io.File.pathSeparator + runtime;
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var type = privateClass(program, app.fixedTuple().sequential());
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{type}, (p, method, args) -> { throw new AssertionError(method); });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{type}, (p, method, args) -> { throw new AssertionError(method); });
            var pair = sourceMethod(program, app, fixture, " pair(").invoke(null, left, right);
            assertSame(left, sourceMethod(program, app, fixture, " firstBinding(").invoke(null, pair));
            assertSame(right, sourceMethod(program, app, fixture, " secondBinding(").invoke(null, pair));
        }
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
                """)), new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tuple-let-failure")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().startsWith("before\nrhs\n"), run.output());
        assertTrue(run.output().contains("ArithmeticException"), run.output());
        assertFalse(run.output().lines().anyMatch(line -> line.equals("tag")), run.output());
    }

    @Test void tupleLetKeepsOwnerEscapesAndOtherPatternsOutsideTheSubset() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-let-boundaries"), List.of(
                """
                Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
                shared void run() {
                    value inner = {1,2}.sequence().append({3,4}.sequence());
                    value xs = inner.append({5,6}.sequence());
                    let ([before,after] = split(xs,4));
                    variable Integer[] escaped = before;
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] split(Integer[] xs) => xs.slice(1);
                shared void run() {
                    let ([before,after] = split([0,1]));
                    print(after.slice(0).first.size);
                }
                """,
                "void unused() { let ([[a,b],c] = [[1,2],3]); print(a); }",
                "void unused() { let ([a,*rest] = [1,2]); print(a); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-expression-and-loop-patterns"), List.of(
                "Integer unused() => let ([a,b] = [1,2]) a+b;",
                "void unused() { for ([a,*rest] in {[1,2]}) { print(a); } }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-let-arity"), List.of(
                "void unused() { let ([a,b,c] = [1,2]); print(a); }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var wide = sourceMethod(program, app, fixture, " splitWide(");
            var exact = sourceMethod(program, app, fixture, " splitExact(");
            var before = sourceMethod(program, app, fixture, " before(");
            var after = sourceMethod(program, app, fixture, " after(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var closed = sourceMethod(program, app, fixture, " closed(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var joined = join.newInstance(left, right);
            var opened = pack.invoke(null, joined);
            for (var split : List.of(wide, exact)) {
                var pair = split.invoke(null, opened, 2L);
                var prefix = before.invoke(null, pair);
                assertSame(opened.getClass(), prefix.getClass());
                assertSame(empty, fieldValue(prefix, "terminal"));
                assertNotSame(fieldValue(opened, "prefix"), fieldValue(prefix, "prefix"));
                assertArrayEquals((Object[]) fieldValue(opened, "prefix"), (Object[]) fieldValue(prefix, "prefix"));
                assertSame(joined, after.invoke(null, pair));
            }
            var closedPair = wide.invoke(null, closed, 0L);
            assertSame(empty, before.invoke(null, closedPair));
            var closedSuffix = after.invoke(null, closedPair);
            assertNotSame(closed, closedSuffix);
            assertNotSame(fieldValue(closed, "prefix"), fieldValue(closedSuffix, "prefix"));
            assertSame(left, after.invoke(null, wide.invoke(null, left, 0L)));
            var joinedPair = wide.invoke(null, joined, 2L);
            assertSame(left, before.invoke(null, joinedPair));
            assertSame(right, after.invoke(null, joinedPair));

            var slots = app.fixedTuple();
            var span = slots.terminalSpan();
            var trace = new ArrayList<String>();
            var terminalFailure = new IllegalStateException("prefix terminal");
            var failSpan = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{privateClass(program, span.capability())}, (p, method, args) -> {
                if (method.getName().equals(slots.size())) {
                    trace.add("size");
                    return 4L;
                }
                if (method.getName().equals(slots.emptyRead())) {
                    trace.add("empty");
                    return false;
                }
                if (method.getName().equals(span.span())) {
                    trace.add(args[0] + ".." + args[1]);
                    if (failSpan.get()) throw terminalFailure;
                    return joined;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> exact.invoke(null, instrumented, Long.MIN_VALUE));
            assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
            assertEquals(List.of("size", "empty", "0..3", "size"), trace);
            trace.clear();
            failSpan.set(true);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> wide.invoke(null, instrumented, Long.MIN_VALUE));
            assertSame(terminalFailure, failure.getCause());
            assertEquals(List.of("size", "empty", "0..3"), trace);
        }
    }

    @Test void tupleSplitKeepsOwnerRestrictionsAcrossPairHelpers() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-split-boundaries"), List.of(
                """
                Integer[][2] split(Integer[] xs) => xs.slice(0);
                Integer[] second(Integer[][2] p) => p[1];
                shared void run() { value xs = second(split([0,1])); print(xs.slice(1).first.size); }
                """,
                """
                Integer[][2] split(Integer[] xs) => xs.slice(0);
                shared void run() { value tail = {1,2}.sequence().reversed; print(split([0,*tail]).first.size); }
                """,
                """
                <String|Integer>[][2] relay(<String|Integer>[][2] pair) => pair;
                shared void run() {
                    value pair = relay(["tag",1,2].slice(1));
                    variable <String|Integer>[] half = pair[1];
                    print(half.size);
                }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires a supported read"));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var direct = sourceMethod(program, app, fixture, " direct(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var tuple = pack.invoke(null, join.newInstance(left, right));
            for (var measure : List.of(bracket, direct)) {
                assertSame(left, measure.invoke(null, tuple, 2L, 2L));
                assertSame(right, measure.invoke(null, tuple, 4L, 99L));
                var crossing = measure.invoke(null, tuple, 1L, 3L);
                assertSame(tuple.getClass(), crossing.getClass());
                assertSame(left, fieldValue(crossing, "terminal"));
                assertArrayEquals(new Object[]{((Object[]) fieldValue(tuple, "prefix"))[1]},
                        (Object[]) fieldValue(crossing, "prefix"));
            }

            var partial = bracket.invoke(null, pack.invoke(null, left), 3L, 1L);
            assertSame(left.getClass(), partial.getClass());
            var backing = Arrays.stream(left.getClass().getDeclaredFields()).findFirst().orElseThrow();
            backing.setAccessible(true);
            assertNotSame(backing.get(left), backing.get(partial));
            assertNotSame(fieldValue(backing.get(left), "elements"), fieldValue(backing.get(partial), "elements"));

            var slots = app.fixedTuple();
            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("original terminal failure");
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var failMeasure = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{privateClass(program, slots.sequential())}, (p, method, args) -> {
                if (method.getName().equals(slots.size())) {
                    trace.add("size");
                    if (failSize.get()) throw failure;
                    return 4L;
                }
                if (method.getName().equals(slots.terminalMeasure())) {
                    trace.add(args[0] + ":" + args[1]);
                    if (failMeasure.get()) throw failure;
                    return (long) args[1] == 0L ? empty : left;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            assertSame(empty, bracket.invoke(null, instrumented, 0L, 0L));
            assertEquals(List.of("size"), trace);
            trace.clear();
            var interior = bracket.invoke(null, instrumented, 0L, 1L);
            assertSame(empty, fieldValue(interior, "terminal"));
            assertEquals(List.of("size"), trace);
            trace.clear();
            var boundary = bracket.invoke(null, instrumented, 0L, 2L);
            assertNotSame(instrumented, boundary);
            assertSame(empty, fieldValue(boundary, "terminal"));
            assertNotSame(fieldValue(instrumented, "prefix"), fieldValue(boundary, "prefix"));
            assertArrayEquals((Object[]) fieldValue(instrumented, "prefix"), (Object[]) fieldValue(boundary, "prefix"));
            assertEquals(List.of("size", "0:0"), trace);
            trace.clear();
            failSize.set(true);
            var sizeThrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> direct.invoke(null, instrumented, 0L, 0L));
            assertSame(failure, sizeThrown.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            failSize.set(false);
            failMeasure.set(true);
            var measureThrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> direct.invoke(null, instrumented, 1L, 3L));
            assertSame(failure, measureThrown.getCause());
            assertEquals(List.of("size", "0:2"), trace);
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var direct = sourceMethod(program, app, fixture, " direct(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var tuple = pack.invoke(null, join.newInstance(left, right));
            var closed = sourceMethod(program, app, fixture, " closed(").invoke(null);
            var full = sourceMethod(program, app, fixture, " full(").invoke(null, closed);
            assertNotSame(closed, full);
            assertSame(fieldValue(closed, "terminal"), fieldValue(full, "terminal"));
            assertNotSame(fieldValue(closed, "prefix"), fieldValue(full, "prefix"));
            assertArrayEquals((Object[]) fieldValue(closed, "prefix"), (Object[]) fieldValue(full, "prefix"));
            assertSame(left, bracket.invoke(null, tuple, 2L, 3L));
            assertSame(right, direct.invoke(null, tuple, 4L, 5L));
            var ascending = bracket.invoke(null, tuple, 1L, 3L);
            assertSame(tuple.getClass(), ascending.getClass());
            assertSame(left, fieldValue(ascending, "terminal"));
            var descending = direct.invoke(null, tuple, 3L, 1L);
            var reverseType = app.objects().stream().filter(t -> t.type().binding().equals("$reverse")).findFirst().orElseThrow();
            assertSame(privateClass(program, reverseType.type()), descending.getClass());
            var outer = fieldValue(descending, reverseType.state().getFirst().field());
            assertSame(tuple.getClass(), outer.getClass());
            assertSame(left, fieldValue(outer, "terminal"));
            assertArrayEquals((Object[]) fieldValue(ascending, "prefix"), (Object[]) fieldValue(outer, "prefix"));
            assertNotSame(fieldValue(ascending, "prefix"), fieldValue(outer, "prefix"));

            var slots = app.fixedTuple();
            var span = slots.terminalSpan();
            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("terminal size failed");
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{privateClass(program, span.capability())}, (p, method, args) -> {
                if (method.getName().equals(slots.size())) {
                    trace.add("size");
                    if (failSize.get()) throw failure;
                    return 4L;
                }
                if (method.getName().equals(slots.emptyRead())) {
                    trace.add("empty");
                    return false;
                }
                if (method.getName().equals(span.span())) {
                    trace.add(args[0] + ".." + args[1]);
                    return left;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            bracket.invoke(null, instrumented, 0L, 1L);
            assertEquals(List.of("size"), trace);
            trace.clear();
            assertSame(left, direct.invoke(null, instrumented, 5L, 4L));
            assertEquals(List.of("size", "empty", "3..2"), trace);
            trace.clear();
            var crossing = direct.invoke(null, instrumented, 3L, 1L);
            var crossingOwner = fieldValue(crossing, reverseType.state().getFirst().field());
            assertSame(left, fieldValue(crossingOwner, "terminal"));
            assertEquals(List.of("size", "empty", "0..1"), trace);
            trace.clear();
            failSize.set(true);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, instrumented, 1L, 4L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, instrumented, 2147483648L, 4L));
            assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
            assertTrue(trace.isEmpty(), trace.toString());
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var pack = sourceMethod(program, app, fixture, " pack(");
            var reverse = sourceMethod(program, app, fixture, " reverseTuple(");
            var restore = sourceMethod(program, app, fixture, " reverseView(");
            var open = sourceMethod(program, app, fixture, " openView(");
            var pull = sourceMethod(program, app, fixture, " pullView(");
            var trace = new ArrayList<String>();
            var slots = app.fixedTuple();
            var integer = loader.loadClass(compiled.mainClass() + "$$integerBox").getDeclaredConstructor(long.class);
            integer.setAccessible(true);
            var seven = integer.newInstance(7L);
            var failure = new IllegalStateException("terminal size");
            var throwsOnSize = new java.util.concurrent.atomic.AtomicBoolean();
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{privateClass(program, slots.sequence())}, (proxy, method, args) -> {
                if (method.getName().equals(slots.size())) {
                    trace.add("size");
                    if (throwsOnSize.get()) throw failure;
                    return 2L;
                }
                if (method.getName().equals(slots.index())) {
                    trace.add("index " + args[0]);
                    return (long) args[0] == 1 ? seven : null;
                }
                if (method.getName().equals(slots.admitsNull())) return true;
                if (method.getName().equals(slots.emptyRead())) return false;
                throw new AssertionError(method);
            });
            var tuple = pack.invoke(null, terminal);
            assertEquals(List.of("size"), trace);
            trace.clear();
            throwsOnSize.set(true);
            var view = reverse.invoke(null, tuple);
            assertNotSame(tuple, view);
            assertSame(tuple, restore.invoke(null, view));
            assertTrue(trace.isEmpty(), trace.toString());
            var opening = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> open.invoke(null, view));
            assertSame(failure, opening.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            throwsOnSize.set(false);
            var cursor = open.invoke(null, view);
            var second = open.invoke(null, view);
            assertNotSame(cursor, second);
            assertEquals(List.of("size", "size"), trace);
            assertEquals(7L, fieldValue(pull.invoke(null, cursor), "$value"));
            assertNull(pull.invoke(null, cursor));
            assertEquals(7L, fieldValue(pull.invoke(null, second), "$value"));
            assertEquals(List.of("size", "size", "index 1", "index 0", "index 1"), trace);
        }
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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

    @Test void tupleReversalRejectsUnprovedTerminalsAndRestoredOwnerEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-reversal-owners"), List.of(
                """
                Integer firstReverse([Integer,Integer*] xs) => xs.reversed.first;
                shared void run() { value range = 1..3; print(firstReverse([0,*range])); }
                """,
                """
                Integer firstReverse([Integer,Integer*] xs) => xs.reversed.first;
                shared void run() { print(firstReverse([0,*{1,2}.sequence().reversed])); }
                """,
                """
                [Integer+] restore([Integer+] view) => view.reversed;
                shared void run() {
                    variable [Integer+] saved = restore([0,1].reversed);
                    print(saved.size);
                }
                """,
                """
                Integer[] cut([Integer+] xs) => xs.reversed[0..1];
                shared void run() { print(cut([0,1].reversed).size); }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires a supported read"));
    }

    private java.lang.reflect.Method sourceMethod(Class<?> program, ScalarIr.Application app,
            String fixture, String marker) {
        var line = fixture.lines().takeWhile(source -> !source.contains(marker)).count() + 1;
        var binding = app.functions().stream().filter(f -> f.location().source().equals("test.ceylon")
                && f.location().line() == line).findFirst().orElseThrow().binding();
        var method = Arrays.stream(program.getDeclaredMethods()).filter(m -> m.getName().equals(binding)).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private void assertSequenceOwners(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            assertSame(empty, sourceMethod(program, app, fixture, " emptyIndexes62(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " allLeading63(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTrailing63(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " exhaustFirstTrim64(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " exhaustLastTrim64(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTrim64(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " emptySort65(").invoke(null, empty));
            for (var marker : List.of(" takeEmpty66(", " skipEmpty66(", " takeSlice66(", " skipSlice66(")) {
                var slice = sourceMethod(program, app, fixture, marker);
                for (long count : new long[] {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE})
                    assertSame(empty, slice.invoke(null, empty, count), marker);
            }
            for (var marker : List.of(" objectEmpty48(", " refinedEmpty48(", " nativeEmpty48(", " projectedEmpty48(", " inheritedEmpty49(",
                    " noSelection51(", " emptySelection51(", " retainedEmptySelection51("))
                assertSame(empty, sourceMethod(program, app, fixture, marker).invoke(null), marker);
            var refine = sourceMethod(program, app, fixture, " copiedEmpty48(");
            assertSame(empty, refine.invoke(null, empty));
            var virtual = sourceMethod(program, app, fixture, " freezeMaybe49(");
            assertSame(empty, virtual.invoke(null, empty));
            var select = sourceMethod(program, app, fixture, " selectView51(");
            assertSame(empty, select.invoke(null, empty));
            var emptyCursor = sourceMethod(program, app, fixture, " cursorEmpty48(").invoke(null);
            assertSame(emptyCursor, sourceMethod(program, app, fixture, " viewedCursorEmpty48(").invoke(null, empty));

            var item = sourceMethod(program, app, fixture, " snapshotItem48(").invoke(null);
            var array = sourceMethod(program, app, fixture, " arrayForSnapshot48(").invoke(null, item);
            var snapshot = sourceMethod(program, app, fixture, " copiedSnapshot48(").invoke(null, array);
            assertSame(snapshot, refine.invoke(null, snapshot));
            assertSame(snapshot, virtual.invoke(null, snapshot));
            // Reference result assertions use a nullable Integer sequence matching these checked slots.
            var nullableInts = sourceMethod(program, app, fixture, " nullableSnapshot66(").invoke(null);
            var take = sourceMethod(program, app, fixture, " takeSlice66(");
            var skip = sourceMethod(program, app, fixture, " skipSlice66(");
            for (long count : new long[] {Long.MIN_VALUE, -1, 0}) {
                assertSame(empty, take.invoke(null, nullableInts, count));
                assertSame(nullableInts, skip.invoke(null, nullableInts, count));
            }
            assertNotSame(nullableInts, take.invoke(null, nullableInts, Long.MAX_VALUE));
            assertNotSame(empty, skip.invoke(null, nullableInts, Long.MAX_VALUE));
            var cursor = sourceMethod(program, app, fixture, " viewedCursorEmpty48(");
            assertNotSame(cursor.invoke(null, snapshot), cursor.invoke(null, snapshot));

            var storage = array.getClass().getDeclaredField("elements");
            storage.setAccessible(true);
            var backing = Arrays.stream(snapshot.getClass().getDeclaredFields())
                    .filter(field -> field.getType() == array.getClass()).findFirst().orElseThrow();
            backing.setAccessible(true);
            var original = (Object[]) storage.get(array);
            var copy = (Object[]) storage.get(backing.get(snapshot));
            assertNotSame(original, copy);
            assertSame(item, copy[0]);
            original[0] = null;
            assertSame(item, copy[0]);

            var unsorted = sourceMethod(program, app, fixture, " unsortedItems65(").invoke(null);
            var unsortedStorage = (Object[]) storage.get(backing.get(unsorted));
            var unsortedBefore = unsortedStorage.clone();
            var sorted = sourceMethod(program, app, fixture, " sortItems65(").invoke(null, unsorted);
            var sortedStorage = (Object[]) storage.get(backing.get(sorted));
            assertNotSame(unsorted, sorted);
            assertNotSame(unsortedStorage, sortedStorage);
            assertSame(unsortedBefore[1], sortedStorage[0]);
            assertSame(unsortedBefore[0], sortedStorage[1]);
            assertSame(unsortedBefore[2], sortedStorage[2]);
            var failSort = sourceMethod(program, app, fixture, " failSort65(");
            var failedSort = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> failSort.invoke(null, unsorted));
            assertInstanceOf(ArithmeticException.class, failedSort.getCause());
            for (int index = 0; index < unsortedBefore.length; index++) assertSame(unsortedBefore[index], unsortedStorage[index]);

            var items = sourceMethod(program, app, fixture, " sliceItems52(").invoke(null, item, item);
            var suffix = sourceMethod(program, app, fixture, " itemSuffix52(");
            var prefix = sourceMethod(program, app, fixture, " itemPrefix52(");
            assertSame(items, suffix.invoke(null, items, 0L));
            assertSame(items, suffix.invoke(null, items, Long.MIN_VALUE));
            assertSame(items, prefix.invoke(null, items, 2L));
            assertSame(items, prefix.invoke(null, items, Long.MAX_VALUE));
            assertSame(empty, suffix.invoke(null, items, 3L));
            assertSame(empty, suffix.invoke(null, items, 1L << 32));
            assertSame(empty, prefix.invoke(null, items, -1L));
            assertSame(empty, prefix.invoke(null, items, Long.MIN_VALUE));
            assertSame(empty, suffix.invoke(null, empty, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " emptySuffix52(").invoke(null, empty, Long.MAX_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyPrefix52(").invoke(null, empty, Long.MIN_VALUE));
            var permitsNull = array.getClass().getDeclaredField("admitsNull");
            permitsNull.setAccessible(true);
            var itemsStorage = (Object[]) storage.get(backing.get(items));
            assertNull(sourceMethod(program, app, fixture, " emptyLastIndex60(").invoke(null, empty));
            var initial = sourceMethod(program, app, fixture, " initialItems60(");
            var terminal = sourceMethod(program, app, fixture, " terminalItems60(");
            for (var window : List.of(initial, terminal)) {
                for (long length : new long[] {3, 8, Long.MIN_VALUE, Long.MAX_VALUE})
                    assertSame(items, window.invoke(null, items, length));
                for (long length : new long[] {0, -1})
                    assertSame(empty, window.invoke(null, items, length));
                assertSame(empty, window.invoke(null, empty, Long.MIN_VALUE));
            }
            for (var marker : List.of(" initialEmpty60(", " terminalEmpty60(")) {
                var window = sourceMethod(program, app, fixture, marker);
                for (long length : new long[] {0, -1, 2, Long.MIN_VALUE, Long.MAX_VALUE})
                    assertSame(empty, window.invoke(null, empty, length));
            }
            var leadingArray = backing.get(initial.invoke(null, items, 2L));
            var trailingArray = backing.get(terminal.invoke(null, items, 2L));
            var leading = (Object[]) storage.get(leadingArray);
            var trailing = (Object[]) storage.get(trailingArray);
            assertNotSame(itemsStorage, leading);
            assertNotSame(itemsStorage, trailing);
            assertArrayEquals(new Object[] {item, null}, leading);
            assertArrayEquals(new Object[] {null, item}, trailing);
            assertTrue(permitsNull.getBoolean(leadingArray));
            assertTrue(permitsNull.getBoolean(trailingArray));
            var tail = suffix.invoke(null, items, 1L);
            var head = prefix.invoke(null, items, 1L);
            assertNotSame(items, tail);
            assertNotSame(items, head);
            var tailArray = backing.get(tail);
            var headArray = backing.get(head);
            var tailStorage = (Object[]) storage.get(tailArray);
            var headStorage = (Object[]) storage.get(headArray);
            assertNotSame(itemsStorage, tailStorage);
            assertNotSame(itemsStorage, headStorage);
            assertSame(item, tailStorage[1]);
            assertNull(tailStorage[0]);
            assertSame(item, headStorage[0]);

            var collect = sourceMethod(program, app, fixture, " collectReferences56(");
            var collected = collect.invoke(null, item, item);
            var anotherCollect = collect.invoke(null, item, item);
            var collectArray = backing.get(collected);
            var collectStorage = (Object[]) storage.get(collectArray);
            assertNotSame(collected, anotherCollect);
            assertNotSame(collectStorage, storage.get(backing.get(anotherCollect)));
            assertSame(item, collectStorage[0]);
            assertSame(item, collectStorage[1]);
            assertTrue(permitsNull.getBoolean(collectArray), "nullable Result with entirely present values");
            assertSame(empty, sourceMethod(program, app, fixture, " emptyCollect56(").invoke(null));
            var nullableArray = sourceMethod(program, app, fixture, " collectNullableArray56(").invoke(null);
            var required = sourceMethod(program, app, fixture, " collectRequired56(").invoke(null, nullableArray);
            assertTrue(permitsNull.getBoolean(nullableArray));
            assertFalse(permitsNull.getBoolean(backing.get(required)));
            assertArrayEquals(new Object[] {"input null", "7"}, (Object[]) storage.get(backing.get(required)));

            // Bypass the checked caller only here to exercise both assertion paths.
            var assertCollect = sourceMethod(program, app, fixture, " collectAssert56(");
            var ints = sourceMethod(program, app, fixture, " collectArray56(").invoke(null);
            var callbackCount = new java.util.concurrent.atomic.AtomicInteger();
            var invalidCallback = java.lang.reflect.Proxy.newProxyInstance(loader,
                    new Class<?>[] {assertCollect.getParameterTypes()[1]}, (proxy, method, args) -> {
                        callbackCount.incrementAndGet();
                        return null;
                    });
            var outputFailure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> assertCollect.invoke(null, ints, invalidCallback)).getCause();
            assertEquals("ceylon.language.AssertionError", outputFailure.getClass().getName());
            assertTrue(outputFailure.getMessage().contains("is Element null"), outputFailure.toString());
            assertEquals(1, callbackCount.get());
            ((Object[]) storage.get(ints))[0] = null;
            var inputFailure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> assertCollect.invoke(null, ints, invalidCallback)).getCause();
            assertSame(outputFailure.getClass(), inputFailure.getClass());
            assertTrue(inputFailure.getMessage().contains("is Element null"), inputFailure.toString());
            assertEquals(1, callbackCount.get(), "the input assertion precedes the callback");

            for (var marker : List.of(" collectEmptyDirect57(", " collectEmptyRetained57(", " collectMaybe57("))
                assertSame(empty, sourceMethod(program, app, fixture, marker).invoke(null, empty), marker);
            var sequenceInput = sourceMethod(program, app, fixture, " collectInput57(").invoke(null);
            var virtualCollect = sourceMethod(program, app, fixture, " collectMaybe57(");
            var virtualResult = virtualCollect.invoke(null, sequenceInput);
            assertNotSame(sequenceInput, virtualResult);
            assertNotSame(backing.get(sequenceInput), backing.get(virtualResult));
            assertFalse(permitsNull.getBoolean(backing.get(sequenceInput)));
            assertTrue(permitsNull.getBoolean(backing.get(virtualResult)));
            assertArrayEquals(new Object[] {"4", "7"}, (Object[]) storage.get(backing.get(virtualResult)));
            assertNull(headStorage[1]);
            assertTrue(permitsNull.getBoolean(tailArray));
            assertTrue(permitsNull.getBoolean(headArray));
            itemsStorage[0] = null;
            itemsStorage[2] = null;
            assertSame(item, tailStorage[1]);
            assertSame(item, headStorage[0]);

            var other = sourceMethod(program, app, fixture, " snapshotItem48(").invoke(null);
            var spanSource = sourceMethod(program, app, fixture, " sliceItems52(").invoke(null, item, other);
            var span = sourceMethod(program, app, fixture, " spanItems53(");
            var full = span.invoke(null, spanSource, Long.MIN_VALUE, Long.MAX_VALUE);
            var reversed = span.invoke(null, spanSource, Long.MAX_VALUE, Long.MIN_VALUE);
            assertNotSame(spanSource, full);
            assertNotSame(spanSource, reversed);
            var originalSpanStorage = (Object[]) storage.get(backing.get(spanSource));
            var fullBacking = backing.get(full);
            var reversedBacking = backing.get(reversed);
            var fullStorage = (Object[]) storage.get(fullBacking);
            var reversedStorage = (Object[]) storage.get(reversedBacking);
            assertNotSame(originalSpanStorage, fullStorage);
            assertNotSame(originalSpanStorage, reversedStorage);
            assertTrue(permitsNull.getBoolean(fullBacking));
            assertTrue(permitsNull.getBoolean(reversedBacking));
            assertEquals(3, fullStorage.length);
            assertEquals(3, reversedStorage.length);
            assertSame(item, fullStorage[0]);
            assertNull(fullStorage[1]);
            assertSame(other, fullStorage[2]);
            assertSame(other, reversedStorage[0]);
            assertNull(reversedStorage[1]);
            assertSame(item, reversedStorage[2]);
            assertSame(item, originalSpanStorage[0]);
            assertSame(other, originalSpanStorage[2]);
            assertSame(empty, span.invoke(null, spanSource, 3L, Long.MAX_VALUE));
            assertSame(empty, span.invoke(null, spanSource, -1L, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " spanEmpty53(").invoke(null, empty, Long.MAX_VALUE, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " spanEmptyBrackets53(").invoke(null, empty, Long.MIN_VALUE, Long.MAX_VALUE));

            var measure = sourceMethod(program, app, fixture, " measureItems54(");
            var measured = measure.invoke(null, spanSource, 0L, Long.MAX_VALUE);
            assertNotSame(spanSource, measured);
            var measuredBacking = backing.get(measured);
            var measuredStorage = (Object[]) storage.get(measuredBacking);
            assertNotSame(originalSpanStorage, measuredStorage);
            assertEquals(3, measuredStorage.length);
            assertSame(item, measuredStorage[0]);
            assertNull(measuredStorage[1]);
            assertSame(other, measuredStorage[2]);
            assertTrue(permitsNull.getBoolean(measuredBacking));
            var measuredSnapshot = measure.invoke(null, snapshot, 0L, 1L);
            assertFalse(permitsNull.getBoolean(backing.get(measuredSnapshot)));
            assertSame(empty, measure.invoke(null, spanSource, 1L, Long.MAX_VALUE));
            assertSame(empty, measure.invoke(null, spanSource, Long.MIN_VALUE, Long.MAX_VALUE));
            assertSame(empty, measure.invoke(null, empty, 0L, Long.MAX_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " measureEmpty54(").invoke(null, empty, 0L, Long.MAX_VALUE));

            var constructArray = array.getClass().getDeclaredConstructor(Object[].class, boolean.class);
            var constructSequence = snapshot.getClass().getDeclaredConstructor(array.getClass());
            constructArray.setAccessible(true);
            constructSequence.setAccessible(true);
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            assertSequenceAssertion(assertion, "!array.empty",
                    () -> constructSequence.newInstance(constructArray.newInstance(new Object[0], false)));
            var malformed = constructSequence.newInstance(constructArray.newInstance(new Object[]{null}, false));
            var first = sourceMethod(program, app, fixture, " firstSnapshot48(");
            assertSequenceAssertion(assertion, "is Element null", () -> first.invoke(null, malformed));
            var reduce = sourceMethod(program, app, fixture, " reduceSnapshot48(");
            assertSequenceAssertion(assertion, "is Result|Element result", () -> reduce.invoke(null, malformed));
        }
    }

    private void assertSequenceAssertion(Class<?> assertion, String condition, org.junit.jupiter.api.function.Executable probe) {
        var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, probe).getCause();
        assertSame(assertion, failure.getClass());
        assertTrue(failure.getMessage().contains(condition), failure.getMessage());
    }
    private void assertSubsequence(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var input = sourceMethod(program, app, fixture, " tailInput67(").invoke(null);
            var singleton = sourceMethod(program, app, fixture, " tailSingleton67(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            var view = sourceMethod(program, app, fixture, " view67(").invoke(null, input);
            var rest = sourceMethod(program, app, fixture, " rest67(");
            var exceptLast = sourceMethod(program, app, fixture, " exceptLast67(");
            var identity = sourceMethod(program, app, fixture, " viewIdentity67(");
            var cursor = sourceMethod(program, app, fixture, " viewCursor67(");
            assertNotSame(input.getClass(), view.getClass());
            assertSame(view, identity.invoke(null, view));
            assertSame(empty, identity.invoke(null, empty));
            assertNotSame(cursor.invoke(null, view), cursor.invoke(null, view));
            for (var tail : List.of(rest, exceptLast)) {
                assertSame(empty, tail.invoke(null, empty));
                assertSame(empty, tail.invoke(null, singleton));
                assertSame(empty, tail.invoke(null, tail.invoke(null, view)));
            }
            var outer = Arrays.stream(view.getClass().getDeclaredFields())
                    .filter(field -> field.getType() == rest.getParameterTypes()[0]).findFirst().orElseThrow();
            outer.setAccessible(true);
            assertSame(input, outer.get(view));
            assertSame(input, outer.get(rest.invoke(null, view)));
            assertSame(input, outer.get(exceptLast.invoke(null, view)));

            var sublist = sourceMethod(program, app, fixture, " sublistView68(");
            var span = sourceMethod(program, app, fixture, " spanView68(");
            var cut = sublist.invoke(null, view, 0L, 1L);
            assertSame(view.getClass(), cut.getClass());
            assertSame(input, outer.get(cut));
            assertSame(input, outer.get(sublist.invoke(null, input, -1L, 2L)));
            assertSame(cut, identity.invoke(null, cut));
            assertSame(input.getClass(), span.invoke(null, view, 1L, 0L).getClass());
            assertSame(empty, sublist.invoke(null, view, 2L, 3L));
            assertSame(empty, sublist.invoke(null, empty, 0L, 5L));

            // Inject nulls through a private carrier to verify the checked original assertion sites.
            var backingType = input.getClass().getDeclaredFields()[0].getType();
            var sourceConstructor = input.getClass().getDeclaredConstructor(backingType);
            var backingConstructor = backingType.getDeclaredConstructor(Object[].class, boolean.class);
            sourceConstructor.setAccessible(true);
            backingConstructor.setAccessible(true);
            var malformed = sourceConstructor.newInstance(backingConstructor.newInstance(new Object[]{null, null, null}, false));
            var malformedView = rest.invoke(null, malformed);
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            for (var marker : List.of(" firstView67(", " lastView67(")) {
                var getter = sourceMethod(program, app, fixture, marker);
                assertSequenceAssertion(assertion, "is Element null", () -> getter.invoke(null, malformedView));
            }
        }
    }
    private void assertReverse(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var input = sourceMethod(program, app, fixture, " tailInput67(").invoke(null);
            var singleton = sourceMethod(program, app, fixture, " tailSingleton67(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            var nested = sourceMethod(program, app, fixture, " view67(").invoke(null, input);
            var reverse = sourceMethod(program, app, fixture, " reverse69(");
            var exactEmpty = sourceMethod(program, app, fixture, " reverseEmpty69(");
            var sameSequence = sourceMethod(program, app, fixture, " viewIdentity67(");
            var iterator = sourceMethod(program, app, fixture, " viewCursor67(");
            var pull = sourceMethod(program, app, fixture, " pullReverse69(");
            assertSame(empty, reverse.invoke(null, empty));
            assertSame(empty, exactEmpty.invoke(null, empty));
            for (var owner : List.of(input, nested, singleton)) {
                var reversed = reverse.invoke(null, owner);
                assertNotSame(owner, reversed);
                assertNotSame(reversed, reverse.invoke(null, owner));
                assertSame(owner, reverse.invoke(null, reversed));
                assertSame(reversed, sameSequence.invoke(null, reversed));
                assertNotSame(iterator.invoke(null, reversed), iterator.invoke(null, reversed));
            }

            var rest = sourceMethod(program, app, fixture, " rest67(");
            var backingType = input.getClass().getDeclaredFields()[0].getType();
            var sourceConstructor = input.getClass().getDeclaredConstructor(backingType);
            var backingConstructor = backingType.getDeclaredConstructor(Object[].class, boolean.class);
            sourceConstructor.setAccessible(true);
            backingConstructor.setAccessible(true);
            var malformed = sourceConstructor.newInstance(backingConstructor.newInstance(new Object[]{null, null}, false));
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            for (var owner : List.of(malformed, rest.invoke(null, malformed))) {
                var cursor = iterator.invoke(null, reverse.invoke(null, owner));
                assertSequenceAssertion(assertion, "is Element null", () -> pull.invoke(null, cursor));
                if (owner == malformed)
                    assertSequenceAssertion(assertion, "is Element null", () -> pull.invoke(null, cursor));
                assertSame(pull.invoke(null, iterator.invoke(null, empty)), pull.invoke(null, cursor));
            }
            var singletonCursor = iterator.invoke(null, reverse.invoke(null, singleton));
            assertNull(pull.invoke(null, singletonCursor));
            var terminal = pull.invoke(null, singletonCursor);
            assertSame(pull.invoke(null, iterator.invoke(null, empty)), terminal);
            assertSame(terminal, pull.invoke(null, singletonCursor));

            var tail = sourceMethod(program, app, fixture, " reverseTail70(").invoke(null, input);
            var cut = sourceMethod(program, app, fixture, " reverseCut70(").invoke(null, input);
            var span = sourceMethod(program, app, fixture, " reverseSpan70(");
            var capturedOwner = tail.getClass().getDeclaredFields()[0];
            capturedOwner.setAccessible(true);
            var reverseOwner = capturedOwner.get(tail);
            assertSame(input, reverse.invoke(null, reverseOwner));
            assertSame(input, reverse.invoke(null, capturedOwner.get(cut)));
            assertSame(reverseOwner, capturedOwner.get(sourceMethod(program, app, fixture, " view67(")
                    .invoke(null, reverseOwner)));
            assertSame(reverseOwner, capturedOwner.get(sourceMethod(program, app, fixture, " sublistView68(")
                    .invoke(null, reverseOwner, 1L, 2L)));
            assertSame(tail, sameSequence.invoke(null, tail));
            assertSame(cut, sameSequence.invoke(null, cut));
            assertNotSame(iterator.invoke(null, tail), iterator.invoke(null, tail));
            assertSame(input.getClass(), span.invoke(null, input, 0L, 2L).getClass());
            assertSame(input.getClass(), span.invoke(null, cut, 0L, 1L).getClass());
            assertSame(empty, span.invoke(null, input, Long.MIN_VALUE, Long.MAX_VALUE));
            var first = sourceMethod(program, app, fixture, " firstView67(");
            assertSequenceAssertion(assertion, "is Element null", () -> first.invoke(null,
                    sourceMethod(program, app, fixture, " reverseCut70(").invoke(null, malformed)));
        }
    }
    private void assertProducerIdentity(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        long producerLine=fixture.lines().takeWhile(line->!line.startsWith("{Integer+} nonemptyNumbers(")).count()+1;
        long widenLine=fixture.lines().takeWhile(line->!line.startsWith("{Integer*} widenNonempty(")).count()+1;
        var producer=app.functions().stream().filter(f->f.location().source().equals("test.ceylon")
            && f.location().line()==producerLine).findFirst().orElseThrow();
        var widen=app.functions().stream().filter(f->f.location().source().equals("test.ceylon")
            && f.location().line()==widenLine).findFirst().orElseThrow();
        try(var loader=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null)) {
            var program=loader.loadClass(mainClass);
            var factory=program.getDeclaredMethod(producer.binding());
            var transport=program.getDeclaredMethod(widen.binding(),factory.getReturnType());
            factory.setAccessible(true);
            transport.setAccessible(true);
            var exact=factory.invoke(null);
            assertSame(exact,transport.invoke(null,exact));
        }
    }
    @Test void originalAlgorithmsAndDefaultsExecuteWithOriginalMaps() throws Exception {
        ScalarIr.Application[] ir={null};
        var fixture=Files.readString(Path.of("src/test/resources/programs/streams/success.ceylon"));
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",fixture)),
            new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("acceptance")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var classes=objects.helper.classes(result);
        var run=objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(Files.readString(Path.of("src/test/resources/programs/streams/expected.txt")).replace("\r\n","\n"),run.output());
        assertProducerIdentity(fixture,ir[0],classes,result.mainClass());
        assertSequenceOwners(fixture,ir[0],classes,result.mainClass());
        assertSubsequence(fixture,ir[0],classes,result.mainClass());
        assertReverse(fixture,ir[0],classes,result.mainClass());
        var original=new ArrayList<ScalarIr.Function>();original.addAll(ir[0].functions());
        ir[0].objects().forEach(o->original.addAll(o.members()));
        for(String name:List.of("any","every","count")) assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/"+name+".ceylon")).count());
        assertEquals(28,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
        assertFalse(original.stream().anyMatch(f->f.location().source().endsWith("/Category.ceylon")));
        assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.result() instanceof ScalarIr.Variable).count());
        String map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(1023, 1027, 1030, 1054, 1055, 1059, 1063, 1069))
            assertTrue(map.contains("/Iterable.ceylon\t" + line + "\t"), "Missing Iterable source line " + line);
        for (int line : List.of(80, 88, 95, 336, 339, 348, 357, 359, 362, 366, 370))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing Sequence source line " + line);
        for (int line : List.of(102, 104, 105, 112, 117, 255, 259, 263, 372, 374, 375, 378, 381, 382, 385, 386))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing Sequence source line " + line);
        for (int line : List.of(122, 270, 271, 275, 284, 285, 286, 288, 290, 293, 296, 300, 301, 302, 303, 304))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing reverse body line " + line);
        assertTrue(map.contains("/Empty.ceylon\t53\t"));
        for (int line : List.of(135, 140))
            assertTrue(map.contains("/Integer.ceylon\t" + line + "\t"), "Missing Integer source line " + line);
        for (int line : List.of(76, 80)) assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"));
        for (int line : List.of(64, 106, 110, 112))
            assertTrue(map.contains("/Array.ceylon\t" + line + "\t"), map);
        for (String source : List.of("ArraySequence", "Sequence", "Sequential", "Empty", "List"))
            assertTrue(map.contains("/" + source + ".ceylon\t"), source);
        var lookup = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                && f.body().stream().anyMatch(statement -> statement.location().line() == 82)).findFirst().orElseThrow();
        assertEquals(ScalarIr.BodyKind.IMPLEMENTED, lookup.bodyKind());
        var delegate = assertInstanceOf(ScalarIr.MemberCall.class, lookup.body().getLast().expression());
        assertNotEquals(lookup.binding(), delegate.binding());
        for (String source : List.of("ArraySequence", "Empty"))
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/" + source + ".ceylon")
                    && f.binding().equals(delegate.binding())), source);
        assertTrue(map.contains("/List.ceylon\t82\t"), map);
        record SliceLines(int refinement, int backingRange, int empty, int nativeArray) {}
        for (var slice : List.of(new SliceLines(136, 141, 118, 173), new SliceLines(148, 153, 114, 175),
                new SliceLines(108, 116, 106, 177))) {
            var implementation = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                    && f.location().line() == slice.refinement()).findFirst().orElseThrow();
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(implementation.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
            assertTrue(map.contains("/ArraySequence.ceylon\t" + slice.backingRange() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + slice.empty() + "\t"), map);
            assertTrue(map.contains("/Array.ceylon\t" + slice.nativeArray() + "\t"), map);
        }
        for (int line : List.of(110, 113)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        assertTrue(map.contains("/Sequence.ceylon\t68\t"), map);
        assertTrue(map.contains("/Empty.ceylon\t67\t"), map);
        for (int line : List.of(81, 89)) assertTrue(map.contains("/Sequential.ceylon\t" + line + "\t"), map);
        for (int line : List.of(235, 238)) assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"), map);
        for (int line : List.of(420, 422, 424, 441, 442, 444))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), "List.ceylon line " + line + "\n" + map);
        for (int line : List.of(246, 250))
            assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"), map);
        for (int line : List.of(403, 404, 405, 406))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), "List.ceylon line " + line + "\n" + map);
        assertTrue(map.contains("/Empty.ceylon\t242\t"), map);
        var sort = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                && f.location().line() == 100).findFirst().orElseThrow();
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                && f.location().line() == 175 && f.binding().equals(sort.binding())
                && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(original.stream().anyMatch(f -> f.bodyKind() == ScalarIr.BodyKind.ABSTRACT
                && f.binding().equals(sort.binding()) && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Sequence.ceylon")
                && f.location().line() == 146 && f.binding().equals(sort.binding())
                && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(map.contains("/ArraySequence.ceylon\t103\t"), map);
        assertTrue(map.contains("/ArraySequence.ceylon\t104\t"), map);
        assertTrue(map.contains("/Array.ceylon\t285\t"), map);
        assertTrue(map.contains("/Comparison.ceylon\t"), map);
        var indexProducer = ir[0].producers().stream()
                .filter(p -> p.location().source().endsWith("/List.ceylon") && p.location().line() == 403).findFirst().orElseThrow();
        assertEquals(ScalarIr.ProducerSource.OWNED_INDEXES, indexProducer.source());
        assertInstanceOf(ScalarIr.MemberCall.class, indexProducer.initialization());
        assertEquals(ScalarIr.Kind.INTEGER, indexProducer.element().type());
        assertNotNull(indexProducer.presence());
        assertNotNull(indexProducer.guard());
        record TrimLines(int range, int span, int wrapper, int empty, boolean ascending) {}
        for (var trim : List.of(new TrimLines(505, 508, 114, 256, true),
                new TrimLines(528, 531, 125, 259, false))) {
            var list = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                    && f.body().stream().flatMap(s -> s.body().stream())
                        .anyMatch(s -> s.span() != null && s.location().line() == trim.range())).findFirst().orElseThrow();
            var loop = list.body().getFirst().body().getLast().span();
            assertEquals(trim.ascending(), loop.ascending());
            assertTrue(loop.first() instanceof ScalarIr.LocalRead || loop.last() instanceof ScalarIr.LocalRead);
            var wrapper = original.stream().filter(f -> f.location().source().endsWith("/Sequential.ceylon")
                    && f.body().stream().anyMatch(s -> s.location().line() == trim.wrapper())).findFirst().orElseThrow();
            var sequence = assertInstanceOf(ScalarIr.MemberCall.class, wrapper.body().getFirst().expression());
            var listCall = assertInstanceOf(ScalarIr.MemberCall.class, sequence.receiver());
            assertEquals(list.binding(), listCall.binding());
            assertNotEquals(wrapper.binding(), listCall.binding());
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(wrapper.binding()) && f.body().getFirst().expression() instanceof ScalarIr.ThisExpr));
            for (int line : List.of(trim.range(), trim.span())) assertTrue(map.contains("/List.ceylon\t" + line + "\t"), map);
            assertTrue(map.contains("/Sequential.ceylon\t" + trim.wrapper() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + trim.empty() + "\t"), map);
        }
        var twoEnded = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                && f.body().stream().flatMap(s -> s.body().stream()).filter(s -> s.span() != null).count() == 2)
                .findFirst().orElseThrow();
        var scans = twoEnded.body().getFirst().body().stream().filter(s -> s.span() != null).toList();
        assertEquals(List.of(true, false), scans.stream().map(s -> s.span().ascending()).toList());
        for (var scan : scans) {
            assertTrue(scan.loop().tracksExhaustion);
            assertEquals("return", scan.alternative().getFirst().operation());
            var branch = scan.body().getFirst().body().getFirst().body();
            assertEquals(List.of("assign", "break"), branch.stream().map(ScalarIr.Statement::operation).toList());
            assertSame(scan.loop(), branch.getLast().loop());
        }
        var trimWrapper = original.stream().filter(f -> f.location().source().endsWith("/Sequential.ceylon")
                && f.body().stream().anyMatch(s -> s.location().line() == 103)).findFirst().orElseThrow();
        var trimSequence = assertInstanceOf(ScalarIr.MemberCall.class, trimWrapper.body().getFirst().expression());
        assertEquals(twoEnded.binding(), assertInstanceOf(ScalarIr.MemberCall.class, trimSequence.receiver()).binding());
        for (int line : List.of(465, 468, 469, 473, 475, 478, 479, 483, 485))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), map);
        assertTrue(map.contains("/Empty.ceylon\t253\t"), map);
        var span = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                && f.location().line() == 120).findFirst().orElseThrow();
        assertEquals(2, span.parameters().size());
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                && f.binding().equals(span.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
        assertTrue(map.contains("/Empty.ceylon\t110\t"), map);
        assertTrue(map.contains("/Array.ceylon\t171\t"), map);
        for (int line : List.of(124, 126, 130, 132)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        record PositionLines(int list, int expression, int empty) {}
        for (var position : List.of(new PositionLines(123, 126, 38), new PositionLines(92, 100, 29))) {
            var implementation = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                    && f.location().line() == position.list()).findFirst().orElseThrow();
            assertEquals(ScalarIr.BodyKind.OVERRIDABLE, implementation.bodyKind());
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(implementation.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
            assertTrue(map.contains("/List.ceylon\t" + position.expression() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + position.empty() + "\t"), map);
        }
        for(int line:List.of(528,529))assertTrue(map.contains("/Iterable.ceylon\t"+line+"\t"),map);
        assertTrue(map.contains("/Iterable.ceylon\t197\t"),map);
        for(int line:List.of(199,208,209,216,225,226,233,238,242,249,255,262,272,295,296,298,299,302,379,409,445,477,534,567,568,569,570,571,573,576,578,651,667,674,691,1226,1228,1241))
            assertTrue(map.contains("/Iterable.ceylon\t"+line+"\t"),map);
        var pinnedProducers=ir[0].producers().stream().filter(p->p.location().source().endsWith("/Iterable.ceylon")).toList();
        assertTrue(ir[0].listedProducers().stream().anyMatch(p->p.ownerCapture() && p.values().size()==3));
        assertEquals(List.of(409,477,1241),pinnedProducers.stream().map(p->p.location().line()).sorted().toList());
        var filter=pinnedProducers.stream().filter(p->p.location().line()==477).findFirst().orElseThrow();
        assertTrue(filter.ownerCapture());assertNotNull(filter.guard());
        assertEquals(477,filter.guard().location().line());assertEquals(477,filter.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,filter.element().type());
        var projection=pinnedProducers.stream().filter(p->p.location().line()==409).findFirst().orElseThrow();
        assertTrue(projection.ownerCapture());assertNull(projection.guard());
        assertEquals(409,projection.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,projection.sourceApplication().arguments().getFirst().carrier());
        assertInstanceOf(ScalarIr.Variable.class,projection.resultApplication().arguments().getFirst().carrier());
        assertEquals(ScalarIr.StreamAbsence.OPEN,projection.sourceApplication().streamAbsence());
        assertEquals(ScalarIr.StreamAbsence.OPEN,projection.resultApplication().streamAbsence());
        var coalesced=pinnedProducers.stream().filter(p->p.location().line()==1241).findFirst().orElseThrow();
        assertTrue(coalesced.ownerCapture());assertNull(coalesced.guard());assertNotNull(coalesced.presence());
        assertEquals(1241,coalesced.initialization().location().line());
        assertEquals(1241,coalesced.recovery().location().line());
        assertEquals(1241,coalesced.presence().value().location().line());
        assertEquals(1241,coalesced.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,coalesced.presence().view());
        assertFalse(coalesced.sourceApplication().arguments().getFirst().presentStreamElement());
        assertTrue(coalesced.resultApplication().arguments().getFirst().presentStreamElement());
        var nullableProducer=ir[0].producers().stream().filter(p->p.presence()!=null
            && p.element().type() instanceof ScalarIr.OptionalValue).findFirst().orElseThrow();
        var optionalInteger=new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER);
        assertEquals(optionalInteger,nullableProducer.recovery().type());
        assertEquals(optionalInteger,nullableProducer.presence().value().type());
        assertEquals(ScalarIr.Kind.INTEGER,nullableProducer.presence().view());
        assertEquals(new ScalarIr.NextResult(ScalarIr.Kind.INTEGER),nullableProducer.yielded().type());
        assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.location().line()==379).count());
        assertTrue(ir[0].producers().stream().anyMatch(p->p.guard()==null));
        assertTrue(ir[0].producers().stream().anyMatch(p->!p.sourceApplication().arguments().equals(p.resultApplication().arguments())));
        assertTrue(ir[0].producers().stream().allMatch(p->p.initialization() instanceof ScalarIr.MemberCall || p.initialization() instanceof ScalarIr.RegionExpr));
        assertTrue(ir[0].closures().stream().anyMatch(c->c.location().source().endsWith("/Iterable.ceylon") && c.location().line()==197));
        var isolated=CeylonJvmCompiler.compile(List.of(new SourceUnit(VerifiedStreamUnit.RESOURCES.getFirst().source(),"","""
            import ceylon.language { Cursor=Iterator }
            Cursor<String> keep(Cursor<String> cursor)=>cursor;
            Integer|Finished stop()=>finished;
            shared void run(){if(is Finished end=stop()){print(end===finished);}}
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("iterator-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var isolatedClasses=objects.helper.classes(isolated);
        var isolatedRun=objects.helper.tool("java","--limit-modules","java.base","-cp",isolatedClasses.toString(),isolated.mainClass());
        assertEquals(0,isolatedRun.exit(),isolatedRun.output());assertEquals("true\n",isolatedRun.output());
        assertTrue(ir[0].boxes().isEmpty());assertTrue(ir[0].producers().isEmpty());
        var isolatedMap=Files.readString(isolatedClasses.getParent().resolve("source-map.tsv"));
        assertFalse(isolatedMap.contains("/Iterable.ceylon\t"),isolatedMap);
        assertTrue(isolatedMap.contains("user:"+VerifiedStreamUnit.RESOURCES.getFirst().source()),isolatedMap);

        var control=CeylonJvmCompiler.compile(List.of(new SourceUnit("control.ceylon","","""
            class Cursor() satisfies Iterator<Integer>{shared actual Integer|Finished next()=>finished;}
            class Values() satisfies {Integer*}{shared actual Iterator<Integer> iterator()=>Cursor();}
            class Lookalike({Integer*} source){
                shared {String*} map(String(Integer) projection)=>{for(n in source) projection(n)};
                shared Boolean longerThan(Integer n)=>false;
                shared Boolean shorterThan(Integer n)=>true;
                shared Integer coalesced=>41;
                shared T reduce<T>(T input)=>input;
                shared T defaultNullElements<T>(T input)=>input;
            }
            shared void run(){
                value v=Values().filter((Integer n)=>n>0);
                print(v.fold(0,(Integer a,Integer n)=>a+n));
                value other=Lookalike(v);print(other.map((Integer n)=>n.string).size);
                print(other.longerThan(0));print(other.shorterThan(0));
                print(other.coalesced);print(other.reduce("unrelated reduce"));
                print(other.defaultNullElements("unrelated replacement"));
            }
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("existing-streams")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var controlClasses=objects.helper.classes(control);
        var controlRun=objects.helper.tool("java","--limit-modules","java.base","-cp",controlClasses.toString(),control.mainClass());
        assertEquals(0,controlRun.exit(),controlRun.output());
        assertEquals("0\n0\nfalse\ntrue\n41\nunrelated reduce\nunrelated replacement\n",controlRun.output());
        var defaults=ir[0].objects().stream().flatMap(o->o.members().stream())
            .filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).toList();
        assertEquals(8,defaults.size());
        assertTrue(defaults.stream().noneMatch(f->List.of(199,216,233,249,262,379,534,651,674,1226,1228).contains(f.location().line())));
        assertEquals(List.of(477),ir[0].producers().stream().filter(p->p.location().source().endsWith("/Iterable.ceylon")).map(p->p.location().line()).toList());
    }

    @Test void comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("shape"),List.of(
            "void unused({Integer*} xs){value c={for(x in xs) for(y in xs) x+y};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0) if(x<3) x};}",
            "void unused({String?*} xs){value c={for(x in xs) if(!exists x) \"absent\"};}",
            "void unused({String?*} xs){value c={for(x in xs) if(is String x) x};}",
            "void unused({String?*} xs){value c={for(x in xs) if(exists x, x==\"x\") x};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0,x<3) x};}",
            "void unused({Integer*} input){{Integer*} spread={1,*input};}"
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("domains"),List.of(
            "void unused(){{Integer?*} widened={1,2};}",
            "void unused(){print({1,2}.size);}",
            "void unused({Integer*} xs){variable Integer offset=1;value c={for(x in xs) x+offset};}",
            "void unused({Integer*} xs){variable Integer offset=1;value c={for(x in xs) if(x>offset) x};}",
            "void unused({Integer*} xs){variable {Integer*} source=xs;value c={for(x in source) x};}",
            "void unused({Integer*} xs){value c={for(x in xs) {for(y in xs) y}};}",
            "void unused({Integer*} xs){value c={for(x in xs) xs};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0) then x else null};}",
            "void unused({Integer*} xs){{String?*} widened=xs.map((Integer x)=>x.string);}",
            "void unused({String*} xs){value c={for(x in xs) x};{String?*} wider=c;}",
            "void unused({String*} xs){value c={for(x in xs) x};value f=()=>c;{String?*} wider=f();}",
            "void unused({Integer+} xs){value c={for(x in xs) x};}"
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void nestedStreamCovarianceFailsBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("nested-variance"),List.of(
            """
            class Box<T>(shared T item) {}
            void unused(Box<{Integer+}> input) { Box<out {Integer?+}> wider=input; }
            """,
            """
            interface Source<out T> { shared formal T item; }
            class Values(shared actual {Integer+} item) satisfies Source<{Integer+}> {}
            Source<{Integer?+}> wider(Values source) => source;
            """,
            """
            class Box<T>(shared T item) {}
            void unused(Box<Box<{Integer+}>> input) { Box<out Box<out {Integer?+}>> wider=input; }
            """,
            """
            class Sink<T>() { shared void put(T item) {} }
            interface Source<out T> { shared formal T item; }
            class Values(shared actual {Integer+} item) satisfies Source<{Integer+}> {}
            void unused(Sink<Source<{Integer?+}>> input) { Sink<in Values> narrower=input; }
            """
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("Nested stream transport"));
        RejectionBatch.reject(temp.resolve("substituted-inputs"),List.of(
            """
            class Box<T>(shared T item) {}
            void unused({Integer+} input) { Box<{Integer?+}>(input); }
            """,
            """
            class Sink<T>() { shared void put(T item) {} }
            void unused(Sink<{Integer?+}> sink,{Integer+} input) { sink.put(input); }
            """
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("exactly matching"));
    }
    @Test void ordinaryGenericMembersAndAlphaRenamedOverrides() throws Exception {
        objects.execute("""
            interface Accumulator {
                shared default Result combine<Result>(Result initial,Integer next,
                    Result accumulating(Result partial,Integer element))=>accumulating(initial,next);
            }
            interface ValueAccumulator {
                shared default T combine<T>(T initial,Integer next,T(T,Integer) accumulating)=>accumulating(initial,next);
                shared default T change<T>(T initial,T(T) callback)=>callback(initial);
            }
            class ValueDefault() satisfies ValueAccumulator {}
            class ValueActual() satisfies ValueAccumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,
                    Answer accumulating(Answer partial,Integer element))=>initial;
            }
            class DefaultAccumulator() satisfies Accumulator {}
            class IdentityAccumulator() satisfies Accumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,
                    Answer accumulating(Answer partial,Integer element))=>initial;
            }
            class InlineActual() satisfies Accumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,Answer(Answer,Integer) accumulating)=>initial;
            }
            Accumulator marked() { print("receiver"); return DefaultAccumulator(); }
            class Empty() satisfies Iterator<Integer> {shared actual Integer|Finished next()=>finished;}
            class Override() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){print("bad iterator");return Empty();}
                shared actual Answer fold<Answer>(Answer seed,
                    Answer accumulating(Answer previous,Integer element))=>seed;
            }
            shared void run() {
                value retained=marked().combine<Integer>;
                print(retained(2,3,(Integer a,Integer b)=>a+b));
                Accumulator special=IdentityAccumulator();
                print(special.combine<Integer>(2,3,(Integer a,Integer b)=>a+b));
                print(DefaultAccumulator().combine<String>("v",3,(String a,Integer b)=>a+b.string));
                {Integer*} values=Override();
                print(values.fold(42,(Integer a,Integer b)=>a+b));
                value fold=values.fold<Integer>;print(fold(43,(Integer a,Integer b)=>a+b));
                print(ValueDefault().combine<String>("value",3,(String a,Integer b)=>a+b.string));
                print(ValueDefault().change<Integer>(7,(Integer a)=>a+1));
                ValueAccumulator valueActual=ValueActual();value combine=valueActual.combine<Integer>;
                print(combine(11,9,(Integer a,Integer b)=>a+b));
                Accumulator inlineActual=InlineActual();
                print(inlineActual.combine<String>("inline",8,(String a,Integer b)=>a+b.string));
            }
            ""","receiver\n5\n2\nv3\n42\n43\nvalue3\n8\n11\ninline\n");
    }
    @Test void foldEffectsEmptyIdentityAndRetainedTransport() throws Exception {
        objects.execute("""
            class Cursor(Integer length) satisfies Iterator<Integer> {
                variable Integer i=0;
                shared actual Integer|Finished next(){print("next");if(i>=length){return finished;}return ++i;}
            }
            class Values(Integer length) satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){print("iterator");return Cursor(length);}
            }
            {Integer*} source(Integer length){print("receiver");return Values(length);}
            Integer initial(){print("initial");return 20;}
            Integer(Integer,Integer) callback(){print("factory");return (Integer a,Integer b){print("callback");return a-b;};}
            Integer(Integer,Integer(Integer,Integer)) keep(Integer(Integer,Integer(Integer,Integer)) f)=>f;
            void invoke(Integer(Integer,Integer(Integer,Integer)) f){print(f(20,callback()));}
            shared void run(){
                print(source(3).fold<Integer>(initial(),callback()));
                print(source(0).fold<Integer>(initial(),callback()));
                print(source(1).fold<Integer>(initial(),callback()));
                value f=keep(source(1).fold<Integer>);value capture=()=>f;
                invoke(capture());invoke(f);
            }
            ""","receiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\ncallback\nnext\ncallback\nnext\n14\nreceiver\ninitial\nfactory\niterator\nnext\n20\nreceiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\n19\nreceiver\nfactory\niterator\nnext\ncallback\nnext\n19\nfactory\niterator\nnext\ncallback\nnext\n19\n");
    }
    @Test void m32OnlyProgramsDoNotSelectFold() throws Exception {
        ScalarIr.Application[] ir={null};
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","","""
            class Values() satisfies Iterator<Integer>&{Integer*} {
                shared actual Integer|Finished next()=>finished;
                shared actual Iterator<Integer> iterator()=>this;
            }
            shared void run(){print(Values().size);}
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("m32-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        objects.helper.classes(result);
        assertEquals(6,ir[0].objects().stream().flatMap(o->o.members().stream()).filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
        assertTrue(ir[0].producers().isEmpty());
    }
    @Test void originalFoldExecutes() throws Exception {
        var source="""
class Cursor(Integer length) satisfies Iterator<Integer> {
 variable Integer index=0;
 shared actual Integer|Finished next(){if(index>=length){return finished;}return ++index;}
}
class Numbers(Integer length) satisfies {Integer*} {
 shared actual Iterator<Integer> iterator()=>Cursor(length);
}
shared void run(){
 value numbers=Numbers(3);
 print(numbers.fold<Integer>(0,(Integer total,Integer n)=>total+n));
 print(numbers.fold<String>("seed",(String total,Integer n)=>total+n.string));
 value retained=numbers.fold<Integer>;
 print(retained(10,(Integer total,Integer n)=>total+n));
 print(Numbers(0).fold<Integer>(17,(Integer total,Integer n)=>total+n));
 value nullable=numbers.fold<String?>(null,(String? previous,Integer n)=>n.string);
 if(exists nullable){print(nullable);}
}

            """;
        ScalarIr.Application[] ir={null};
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",source)),
            new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("fold-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var classes=objects.helper.classes(result);
        var run=objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("6\nseed123\n16\n17\n3\n",run.output());
        assertTrue(ir[0].producers().isEmpty());
        assertEquals(5,ir[0].objects().stream().flatMap(o->o.members().stream()).filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
    }
    @Test void nullableReferenceResultsNarrowStoreCaptureAndRetain() throws Exception {
        objects.execute("""
            class Item(shared Integer number) {}
            class Cursor(Item item) satisfies Iterator<Item?> {
                variable Integer i=0;
                shared actual Item?|Finished next(){i++;if(i==1){return null;}if(i==2){return item;}return finished;}
            }
            class Items(Item item) satisfies {Item?*} {
                shared actual Iterator<Item?> iterator()=>Cursor(item);
            }
            class Store(shared Iterator<Item?> cursor,shared Item?|Finished result) {}
            Iterator<Item?> marked(Item item){print("receiver");return Cursor(item);}
            Item? echo(Item? item)=>item;
            void guarded(Item?|Finished result,Item expected){if(is Finished result){return;}if(exists result){print(result===expected);}}
            void endGuard(Item?|Finished result){if(!is Finished result){return;}print(result===finished);}
            shared void run(){
                value item=Item(7);value items=Items(item);print(items.empty);print(items.size);
                print(items.count((Item? x)=>true));items.each((Item? x){if(exists x){print(x===item);}else{print("null");}});
                for(x in items){value saved=()=>echo(x);if(exists y=saved()){print(y===item);}else{print("captured null");}}
                value cursor=Cursor(item);value get=marked(item).next;value result=get();value store=Store(cursor,result);
                value stored=store.result;if(is Finished stored){print("bad");}else{if(exists stored){print("bad");}else{print("stored null");}}
                value second=get();if(!is Finished second){if(exists second){value retain=()=>second;print(retain()===item);}}
                value end=get();if(is Finished end){print(end===finished);}else{print("bad");}
                if(!is Finished end){print("bad");}else{print(end===finished);}
                print(get() is Finished);guarded(second,item);endGuard(end);
                while(is Finished stop=get()){print(stop===finished);break;}
                value cursorCapture=()=>cursor;print(cursorCapture().next() is Finished);
            }
            ""","false\n2\n2\nnull\ntrue\ncaptured null\ntrue\nreceiver\nstored null\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\nfalse\n");
    }
    @Test void traceShortCircuitLoopElseAndNestedTransfers() throws Exception {
        objects.execute("""
            class Cursor(Integer length) satisfies Iterator<Boolean> {
                variable Integer i=0;
                shared actual Boolean|Finished next(){print("next");if(i>=length){return finished;}i++;return i==2;}
            }
            class Values(Integer length) satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator(){print("iterator");return Cursor(length);}
            }
            {Boolean*} source(Integer length){print("source");return Values(length);}
            Boolean callback(Boolean b){print("callback");return b;}
            void returned(){for(b in source(3)){print(b);return;}else{print("bad");}}
            shared void run(){
                print(any(source(3)));print(every(source(3)));
                print(source(3).any(callback));print(source(3).every(callback));
                for(b in source(0)){print("bad");}else{print("empty else");}
                for(b in source(2)){if(!b){continue;}print(b);}else{print("continued else");}
                for(a in source(2)){for(b in source(2)){break;}else{print("bad");}if(a){break;}}else{print("bad");}
                returned();
            }
            ""","source\niterator\nnext\nnext\ntrue\nsource\niterator\nnext\nfalse\nsource\niterator\nnext\ncallback\nnext\ncallback\ntrue\nsource\niterator\nnext\ncallback\nfalse\nsource\niterator\nnext\nempty else\nsource\niterator\nnext\nnext\ntrue\nnext\ncontinued else\nsource\niterator\nnext\nsource\niterator\nnext\nnext\nsource\niterator\nnext\nsource\niterator\nnext\nfalse\n");
    }
    @Test void numericPayloadBitsAndVirtualOverrides() throws Exception {
        objects.execute("""
            class Longs() satisfies Iterator<Integer> & {Integer*} {
                variable Integer i=0;
                shared actual Iterator<Integer> iterator()=>this;
                shared actual Integer|Finished next(){i++;if(i==1){return 9007199254740993;}return finished;}
            }
            class Floats() satisfies Iterator<Float> & {Float*} {
                variable Integer i=0;
                shared actual Iterator<Float> iterator()=>this;
                shared actual Float|Finished next(){i++;if(i==1){return -0.0;}if(i==2){return 0.0/0.0;}return finished;}
            }
            class Bytes() satisfies Iterator<Byte> & {Byte*} {
                variable Integer i=0;
                shared actual Iterator<Byte> iterator()=>this;
                shared actual Byte|Finished next(){i++;if(i==1){return 255.byte;}return finished;}
            }
            class Override() satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator()=>Empty();
                shared actual Boolean empty=>false;
                shared actual Integer count(Boolean selecting(Boolean b))=>41;
                shared actual Boolean any(Boolean selecting(Boolean b))=>true;
                shared actual Boolean every(Boolean selecting(Boolean b))=>false;
                shared actual void each(void step(Boolean b)){step(true);}
            }
            class Empty() satisfies Iterator<Boolean>{shared actual Boolean|Finished next()=>finished;}
            class Pair() satisfies Iterator<Boolean> & {Boolean*} {
                variable Integer i=0;
                shared actual Iterator<Boolean> iterator()=>this;
                shared actual Boolean|Finished next(){i++;if(i>2){return finished;}return i==2;}
            }
            class NumberResult(){shared Integer|Finished result=>9007199254740993;}
            {Boolean*} marked(){print("marked");return Override();}
            void relay(void step(Boolean b)){step(true);}
            shared void run(){
                for(n in Longs()){print(n);print(n+1);}
                for(f in Floats()){print(f);print(f==f);}
                for(b in Bytes()){print(b.unsigned);}
                {Boolean*} stream=Override();print(stream.empty);print(stream.size);print(stream.count((Boolean b)=>b));
                print(stream.any((Boolean b)=>b));print(stream.every((Boolean b)=>b));stream.each((Boolean b){print(b);});
                value count=marked().count;print(count((Boolean b)=>false));
                value each=marked().each;each((Boolean b){print(b);});
                value factory=marked().iterator;value cursor=factory();value next=cursor.next;print(next() is Finished);
                variable Boolean() first=()=>false;variable Boolean() second=()=>false;
                for(b in Pair()){if(!b){first=()=>b;}else{second=()=>b;}}
                print(first());print(second());
                value left=Pair();value right=Pair();value l=left.next();value r=right.next();
                if(!is Finished l){print(l);}if(!is Finished r){print(r);}
                value get=()=>NumberResult().result;if(!is Finished n=get()){print(n);}
                print(Longs().count((Integer n)=>n==9007199254740993));
                Bytes().each((Byte b){print(b.unsigned);});
                print(Floats().any((Float f)=>f!=f));
                relay((Boolean b){print(b);});relay((Boolean b)=>print(b));
            }
            ""","9007199254740993\n9007199254740994\n-0.0\ntrue\nNaN\nfalse\n255\nfalse\n41\n41\ntrue\nfalse\ntrue\nmarked\n41\nmarked\ntrue\nmarked\ntrue\nfalse\ntrue\nfalse\nfalse\n9007199254740993\n1\n255\ntrue\ntrue\ntrue\n");
    }
    @Test void postGuardReferencesAndScalarConditionalsRetainPayloadViews() throws Exception {
        objects.execute("""
            class Item(shared Integer id) {}
            void visit(Item? item) {
                if(exists item){}else{return;}
                value saved=()=>item;print(saved().id);
            }
            Integer visitExpression(Item? item)=>if(exists item) then item.id else 0;
            Item? reference(Item? item){print("reference");return item;}
            Integer|Finished number(Boolean end){print("number");if(end){return finished;}return 7;}
            Float|Finished floating()=>-0.0;
            Byte|Finished byteValue()=>255.byte;
            Boolean|Finished bit()=>false;
            Integer|Finished emptyInteger()=>finished;
            Float|Finished emptyFloat()=>finished;
            Byte|Finished emptyByte()=>finished;
            class EmptyFloats() satisfies Iterator<Float> & {Float*} {
                shared actual Float|Finished next()=>finished;
                shared actual Iterator<Float> iterator()=>this;
            }
            String?|Finished nextText(Integer state){print("text");if(state==0){return null;}if(state==1){return "ok";}return finished;}
            shared void run(){
                visit(Item(3));visit(null);print(visitExpression(Item(4)));print(visitExpression(null));
                print(if(exists item=reference(Item(9))) then item.id else 0);
                print(if(exists item=reference(null)) then item.id else 0);
                value n=number(false);print(if(!is Finished n) then n else 0);print(if(is Finished n) then 0 else n);
                print(if(!is Finished item=number(true)) then item else 0);
                print(if(is Finished end=number(true)) then end===finished else false);
                print(if(!is Finished valueFloat=floating()) then 1.0/valueFloat else 1.0);
                print(if(!is Finished valueByte=byteValue()) then valueByte.unsigned else 0);
                print(if(!is Finished valueBoolean=bit()) then valueBoolean else true);
                value text0=nextText(0);print(if(is Finished text0) then "end" else if(exists text0) then text0 else "null");
                value text1=nextText(1);print(if(is Finished text1) then "end" else if(exists text1) then text1 else "null");
                value text2=nextText(2);print(if(is Finished text2) then "end" else if(exists text2) then text2 else "null");
                print(if(!is Finished i=emptyInteger()) then i else 0);
                print(if(!is Finished f=emptyFloat()) then f else 0.0);
                print(if(!is Finished b=emptyByte()) then b.unsigned else 0);
                for(f in EmptyFloats()){print("bad");}else{print("empty float");}
            }
            ""","3\n4\n0\nreference\n9\nreference\n0\nnumber\n7\n7\nnumber\n0\nnumber\ntrue\n-Infinity\n255\nfalse\ntext\nnull\ntext\nok\ntext\nend\n0\n0.0\n0\nempty float\n");
    }
    @Test void retainedStreamArgumentsKeepExactLogicalApplications() throws Exception {
        objects.execute("""
            class Texts() satisfies Iterator<String> & {String*} {
                shared actual String|Finished next()=>finished;
                shared actual Iterator<String> iterator()=>this;
            }
            Boolean accept(Iterator<String> cursor)=>cursor.next() is Finished;
            Boolean acceptIterable({String*} stream)=>stream.empty;
            Boolean apply(Boolean(Iterator<String>) callback,Iterator<String> cursor)=>callback(cursor);
            shared void run(){
                value acceptCursor=accept;print(acceptCursor(Texts()));
                value acceptStream=acceptIterable;print(acceptStream(Texts()));
                value lambda=(Iterator<String> cursor)=>cursor.next() is Finished;print(lambda(Texts()));
                print(apply(acceptCursor,Texts()));
            }
            ""","true\ntrue\ntrue\ntrue\n");
    }
    @Test void failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop() throws Exception {
        var dependency=temp.resolve("dependency");
        objects.helper.javac(dependency,"demo.StreamFailure","""
            package demo;
            public final class StreamFailure {
                public static void hit(String name) {
                    System.out.println(name);
                    if(name.equals(System.getProperty("fail"))) throw new IllegalStateException(name,new ArithmeticException("cause"));
                }
                public static long mode(){return Long.parseLong(System.getProperty("mode","0"));}
                public static void step(long index){if(index>2)throw new ArithmeticException("forbidden next");}
            }
            """);
        var result=objects.helper.compile("""
            import demo { StreamFailure }
            class Cursor() satisfies Iterator<Boolean> {
                shared actual Boolean|Finished next(){StreamFailure.hit("next");return true;}
            }
            class Values() satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator(){StreamFailure.hit("iterator");return Cursor();}
            }
            {Boolean*} source(){StreamFailure.hit("source");return Values();}
            void callback(Boolean b){StreamFailure.hit("callback");}
            Boolean guard(Boolean b){StreamFailure.hit("guard");return b;}
            Boolean yielded(Boolean b){StreamFailure.hit("yield");return b;}
            Boolean predicate(Boolean b){StreamFailure.hit("predicate");return b;}
            Boolean(Boolean) mapper(){StreamFailure.hit("mapper factory");return (Boolean b){StreamFailure.hit("mapper");return b;};}
            class OptionalCursor() satisfies Iterator<Integer?> {
                variable Integer i=0;
                shared actual Integer?|Finished next(){
                    StreamFailure.hit("next");i++;
                    if(i==1){return null;}if(i==2){return 2;}return finished;
                }
            }
            class OptionalValues() satisfies {Integer?*} {
                shared actual Iterator<Integer?> iterator(){StreamFailure.hit("iterator");return OptionalCursor();}
            }
            class FailingArrayCursor() satisfies Iterator<Integer> {
                variable Boolean first = true;
                shared actual Integer|Finished next() {
                    if (first) {first=false;StreamFailure.hit("first array pull");return 23;}
                    StreamFailure.hit("second array pull");return finished;
                }
            }
            class FailingArrayInput() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){StreamFailure.hit("array iterator");return FailingArrayCursor();}
            }
            {Integer*} arraySource(){StreamFailure.hit("array source");return FailingArrayInput();}
            Boolean sequencePredicate(Integer n) {
                print(n);
                if(n==1) { StreamFailure.hit("sequence predicate"); }
                return false;
            }
            Boolean failingIndexPredicate(Integer n) {
                print(n);
                if(n==7) { StreamFailure.hit("index predicate"); }
                return false;
            }
            Boolean failingTrimPredicate(Integer n) {
                print(n);
                if(n==7) { StreamFailure.hit("trim predicate"); }
                return true;
            }
            Boolean failingSecondTrimPredicate(Integer n) {
                print(n);
                if(n==9) { StreamFailure.hit("second trim predicate"); }
                return n==0;
            }
            {Integer?*} optionalSource(){StreamFailure.hit("source");return OptionalValues();}
            Array<Integer> collectSource() { StreamFailure.hit("collect receiver"); return Array({2,1,0}); }
            {Integer+} collectStreamSource() { StreamFailure.hit("collect stream receiver"); return {2,1,0}; }
            String(Integer) collectCallback() {
                StreamFailure.hit("collect factory");
                return (Integer n) {
                    print(n);
                    if (n==1) { StreamFailure.hit("collect callback"); }
                    return n.string;
                };
            }
            String failingViewCollect(Integer? n) {
                if (exists n) {
                    print(n);
                    if (n==4) { StreamFailure.hit("view collect callback"); }
                } else { print("null"); }
                return "value";
            }
            Integer? presence(Integer? n){StreamFailure.hit("presence");return n;}
            Integer optionalYield(Integer n){StreamFailure.hit("yield");return n*10;}
            Integer bound(){StreamFailure.hit("bound");return 1;}
            Integer item(String name){StreamFailure.hit(name);return 5;}
            String fallback(){StreamFailure.hit("fallback");return "missing";}
            String(Boolean|String,Boolean) reducer(){
                StreamFailure.hit("reducer factory");
                return (Boolean|String partial,Boolean b){StreamFailure.hit("reducer");return "result";};
            }
            class Infinite() satisfies Iterator<Boolean> & {Boolean*} {
                variable Integer i=0;
                shared actual Iterator<Boolean> iterator()=>this;
                shared actual Boolean|Finished next(){i++;StreamFailure.step(i);return i==2;}
            }
            class BrokenCursor() satisfies Iterator<String?> {
                shared actual String?|Finished next(){print("broken pull");return finished;}
            }
            interface BrokenSource satisfies {String?+} {}
            class Broken() satisfies BrokenSource {
                shared actual Iterator<String?> iterator(){print("broken iterator");return BrokenCursor();}
            }
            String? mapBroken(String? item){print("bad mapper");return item;}
            String?[] widenedProjection({String?*} stream) {
                value project=stream.map<String?>;
                value mapped=project(mapBroken);
                print("broken projection");
                return mapped.sequence();
            }
            String? reduceBroken(String? partial,String? item){print("bad reducer");return item;}
            shared void run(){
                value mode=StreamFailure.mode();
                if(mode==0){source().each(callback);print("bad");}
                if(mode==24){value array=Array(arraySource());print("bad");print(array.size);}
                if(mode==25){
                    {Integer?*} items={1,null,2};
                    {Integer?*} saved=Array(items).sequence();
                    saved.findLast(sequencePredicate);
                    print("bad");
                }
                if(mode==28){value snapshot=arraySource().sequence();print("bad");print(snapshot.size);}
                if(mode==29){value snapshot=arraySource().select(sequencePredicate);print("bad");print(snapshot.size);}
                if(mode==30){value snapshot={2,1,0}.select(sequencePredicate);print("bad");print(snapshot.size);}
                if(mode==31){value snapshot=collectSource().collect(collectCallback());print("bad");print(snapshot.size);}
                if(mode==32){value project=collectSource().sequence().collect<String>;project(collectCallback());print("bad");}
                if(mode==33){value project=empty.collect<String>;project(collectCallback());print("bad");}
                if(mode==36){collectStreamSource().collect(collectCallback());print("bad");}
                if(mode==37){
                    value project=collectStreamSource().collect<String>;
                    print("bound stream collect");
                    (project)(collectCallback());
                    print("bad");
                }
                if(mode==38 || mode==39){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    if(mode==38){saved.firstIndexWhere(failingIndexPredicate);}
                    else {
                        value last=saved.lastIndexWhere;
                        (last)(failingIndexPredicate);
                    }
                    print("bad");
                }
                if(mode==40){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    value indexes=saved.indexesWhere(failingIndexPredicate);
                    print("indexes created");
                    value cursor=indexes.iterator();
                    print("indexes opened");
                    cursor.next();
                    print("bad");
                }
                if(mode==41 || mode==42){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    if(mode==41){saved.trimLeading(failingTrimPredicate);}
                    else {
                        value trim=saved.trimTrailing;
                        print("bound trim");
                        (trim)(failingTrimPredicate);
                    }
                    print("bad");
                }
                if(mode==43){
                    [Integer?+] saved={null,0,4,null,7,9,null}.sequence();
                    value trim=saved.trim;
                    print("bound two-ended trim");
                    (trim)(failingSecondTrimPredicate);
                    print("bad");
                }
                if(mode==44){
                    value view={9,0,4,null,7,0,8}.sequence().rest.exceptLast.reversed;
                    print("view ready");
                    value saved=view.collect(failingViewCollect);
                    print("bad");
                }
                if(mode==1){print(any(Infinite()));print(every(Infinite()));}
                if(mode==2){print(Infinite().any((Boolean b)=>b));print(Infinite().every((Boolean b)=>b));}
                if(mode==3){for(b in Infinite()){print(b);break;}else{print("bad");}}
                if(mode==5){value c={for(b in source()) if(guard(b)) yielded(b)};print("constructed");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==6){value c=source().filter(predicate);print("filtered");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==7){print(Infinite().filter((Boolean b)=>b).any((Boolean b)=>b));print(Infinite().filter((Boolean b)=>!b).every((Boolean b)=>b));}
                if(mode==8){for(b in {for(b in Infinite()) if(b) b}){print(b);break;}}
                if(mode==9){value c=source().map<Boolean>(mapper());print("mapped");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==10){print(source().longerThan(bound()));print("bad");}
                if(mode==11){print(source().shorterThan(bound()));print("bad");}
                if(mode==12){print(Infinite().longerThan(1));print(Infinite().shorterThan(2));print(Infinite().map((Boolean b)=>!b).any((Boolean b)=>b));}
                if(mode==13){print(source().longerThan(-1));print(source().shorterThan(0));}
                if(mode==14){value c={for(n in optionalSource()) if(exists present=presence(n)) optionalYield(present)};
                    print("constructed");value cursor=c.iterator();print("initialized");if(!is Finished n=cursor.next()){print(n);}print("after pull");}
                if(mode==15){source().reduce<String>(reducer());print("bad");}
                if(mode==16){
                    {Integer?+} input={item("first"),null,item("failure"),item("later")};
                    {Integer?*} widened=input;
                    value filled=widened.defaultNullElements(fallback());print("constructed");
                    value cursor=filled.iterator();print("initialized");
                    cursor.next();cursor.next();cursor.next();cursor.next();print("bad");
                }
                if(mode>=17){
                    {String?*} widened=Broken();
                    if(mode==17){print(Broken().first else "bad");}
                    if(mode==18){print(widened.first else "bad");}
                    if(mode==19){print(widened.reduce<String?>(reduceBroken) else "bad");}
                    if(mode==20){
                        value map=widened.map<String?>;
                        value mapped=map(mapBroken).map<String?>(mapBroken);
                        print("mapped");
                        print(mapped.first else "bad");
                    }
                    if(mode==21){print(widened.defaultNullElements("fallback").first else "bad");}
                    if(mode==22){print(Broken().reduce<String?>(reduceBroken) else "bad");}
                    if(mode==23){
                        value reduce=Broken().reduce<String?>;
                        print("retained broken reduce");
                        print(reduce(reduceBroken) else "bad");
                    }
                    if(mode==26){print(Broken().sequence().size);print("bad");}
                    if(mode==27){print(widened.sequence().size);print("bad");}
                    if(mode==34){
                        value mapped=Broken().map(mapBroken);
                        print("broken projection");
                        [String?+] snapshot=mapped.sequence();
                        print(snapshot.size);
                    }
                    if(mode==35){print(widenedProjection(Broken()).size);}
                }
                if(mode==4){print(source().fold<Integer>(0,(Integer a,Boolean b){StreamFailure.hit("callback");return a+1;}));print("bad");}
            }
            """,dependency);
        var classes=objects.helper.classes(result);String cp=classes+java.io.File.pathSeparator+dependency;
        for(int mode:List.of(0,4))for(var stage:List.of("source","iterator","next","callback")) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();for(var point:List.of("source","iterator","next","callback")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","guard","yield")) {
            var run=objects.helper.tool("java","-Dmode=5","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder("constructed\n");
            for(var point:List.of("source","iterator","initialized","next","guard","yield")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","predicate")) {
            var run=objects.helper.tool("java","-Dmode=6","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();
            for(var point:List.of("source","filtered","iterator","initialized","next","predicate")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(int mode:List.of(1,2,3,7,8)) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-cp",cp,result.mainClass());
            assertEquals(0,run.exit(),run.output());assertEquals(mode==3?"false\n":mode==8?"true\n":"true\nfalse\n",run.output());
        }
        var mapEffects=List.of("source","mapper factory","mapped","iterator","initialized","next","mapper");
        assertStageFailures(result,cp,9,mapEffects,List.of("source","mapper factory","iterator","next","mapper"));
        var boundEffects=List.of("source","bound","iterator","next");
        assertStageFailures(result,cp,10,boundEffects,boundEffects);
        assertStageFailures(result,cp,11,boundEffects,boundEffects);
        var prefix=objects.helper.tool("java","-Dmode=12","-cp",cp,result.mainClass());
        assertEquals(0,prefix.exit(),prefix.output());assertEquals("true\nfalse\ntrue\n",prefix.output());
        var fast=objects.helper.tool("java","-Dmode=13","-Dfail=iterator","-cp",cp,result.mainClass());
        assertEquals(0,fast.exit(),fast.output());assertEquals("source\ntrue\nsource\nfalse\n",fast.output());
        var presenceEffects=List.of("constructed","source","iterator","initialized","next","presence","next","presence","yield");
        assertStageFailures(result,cp,14,presenceEffects,List.of("presence","yield"));
        var successfulPresence=objects.helper.tool("java","-Dmode=14","-cp",cp,result.mainClass());
        assertEquals(0,successfulPresence.exit(),successfulPresence.output());
        assertEquals(String.join("\n",presenceEffects)+"\n20\nafter pull\n",successfulPresence.output());
        // The first pull seeds the accumulator. A failure at the callback must
        // occur after exactly two pulls, with no pull or effect after it.
        var reduction=objects.helper.tool("java","-Dmode=15","-Dfail=reducer","-cp",cp,result.mainClass());
        assertNotEquals(0,reduction.exit(),reduction.output());
        var reductionLines=reduction.output().lines().toList();
        assertEquals(List.of("source","reducer factory","iterator","next","next","reducer"),
            reductionLines.subList(0,6),reduction.output());
        assertTrue(reductionLines.get(6).contains("java.lang.IllegalStateException: reducer"),reduction.output());
        assertTrue(reduction.output().contains("Caused by: java.lang.ArithmeticException: cause"),reduction.output());
        assertFalse(reductionLines.contains("bad"),reduction.output());
        var listedEffects=List.of("fallback","constructed","initialized","first","failure");
        assertStageFailures(result,cp,16,listedEffects,List.of("fallback","failure"));
        for(int mode:List.of(17,18,19,20,21,22,23,26,27,34,35)) {
            var assertion=objects.helper.tool("java","-Dmode="+mode,"-cp",cp,result.mainClass());
            assertNotEquals(0,assertion.exit(),assertion.output());
            var marker=switch(mode) {
                case 20 -> "mapped\n";
                case 23 -> "retained broken reduce\n";
                case 34,35 -> "broken projection\n";
                default -> "";
            };
            var assertionPrefix=marker+"broken iterator\nbroken pull\n";
            var message=switch(mode) {
                case 19,22,23 -> "iterable must be empty";
                case 26,27,34,35 -> "nonempty stream has no elements";
                default -> "iterator for nonempty iterable must produce at";
            };
            assertTrue(assertion.output().startsWith(assertionPrefix+"Exception in thread \"main\" ceylon.language.AssertionError \""+message),assertion.output());
            assertFalse(assertion.output().lines().anyMatch(line->line.startsWith("bad")),assertion.output());
        }
        var map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertStageFailures(result,cp,24,List.of("array source","array iterator","first array pull","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,25,List.of("2","1","sequence predicate"),List.of("sequence predicate"));
        assertStageFailures(result,cp,28,List.of("array source","array iterator","first array pull","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,29,List.of("array source","array iterator","first array pull","23","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,30,List.of("2","1","sequence predicate"),List.of("sequence predicate"));
        assertStageFailures(result,cp,31,List.of("collect receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,32,List.of("collect receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,33,List.of("collect factory"),List.of("collect factory"));
        assertStageFailures(result,cp,36,List.of("collect stream receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,37,List.of("collect stream receiver","bound stream collect","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,38,List.of("4","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,39,List.of("9","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,40,List.of("indexes created","indexes opened","4","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,41,List.of("4","7","trim predicate"),List.of("trim predicate"));
        assertStageFailures(result,cp,42,List.of("bound trim","9","7","trim predicate"),List.of("trim predicate"));
        assertStageFailures(result,cp,43,List.of("bound two-ended trim","0","4","9","second trim predicate"),List.of("second trim predicate"));
        assertStageFailures(result,cp,44,List.of("view ready","0","7","null","4","view collect callback"),List.of("view collect callback"));
        assertTrue(map.contains("/Iterable.ceylon\t374\t"),map);
        assertTrue(map.contains("test.ceylon\t"),map);
    }
    private void assertStageFailures(JvmCompileResult result,String cp,int mode,List<String> effects,List<String> failures) throws Exception {
        for(var stage:failures) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var lines=run.output().lines().toList();
            int count=effects.indexOf(stage)+1;
            assertEquals(effects.subList(0,count),lines.subList(0,count),run.output());
            assertTrue(lines.get(count).contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());
            assertFalse(lines.contains("bad"),run.output());
        }
    }
    @Test void malformedProtocolRefinementsAndArgumentsRemainFrontendErrors() throws Exception {
        RejectionBatch.reject(temp.resolve("frontend"),List.of(
            "class C() satisfies Iterator<Boolean>{}",
            "interface C{shared default T member<T>(T x,T y)=>if(x==y) then x else y;}",
            "void unused({Integer*} x){x.fold<Integer>(0,(String a,Integer b)=>b);}",
            "interface Parent{shared default T member<T>(T x)=>x;}class C() satisfies Parent{shared actual T member<T>(Integer x)=>x;}",
            "class C() satisfies Iterator<Boolean>{shared actual String next()=>\"bad\";}",
            "class C() satisfies {Boolean*}{shared actual Integer iterator()=>1;}",
            "class C() satisfies Iterator<Boolean>{shared actual Boolean|Finished next()=>1;}",
            "void unused({Integer*} stream){stream.any((String text)=>true);}",
            "void unused({Integer*} stream){stream.map<String>((String text)=>text);}",
            "void unused({Integer+} stream){stream.map<String>((String text)=>text);}",
            "[String+] unused({Integer*} stream)=>stream.map((Integer n)=>n.string).sequence();",
            "void unused({Integer*} stream){stream.reduce<String>((String partial,Integer n)=>partial+n.string);}",
            "void unused({Integer?*} stream){stream.defaultNullElements(null);}",
            "Integer? unused({Integer*} stream)=>stream.getFromFirst(\"index\");",
            "Integer? unused({Integer*} stream)=>stream[0];",
            "Integer? unused(Integer[] xs)=>xs[\"index\"];",
            "Integer? unused(Integer[] xs)=>xs[1_1];",
            "Integer unused({Integer*} stream)=>stream.first;",
            "[Integer+] unused({Integer+} stream)=>stream.select((Integer item)=>true);",
            "void unused({String?*} stream){stream.find((Integer n)=>n>0);}",
            "Boolean unused({Boolean?*} stream)=>any(stream);",
            "{Integer*} unused({Integer?*} stream)=>stream;",
            "{Integer+} unused({Integer*} stream)=>stream;"
        ),d->d.origin()==Diagnostic.Origin.SEMANTIC);
    }

    @Test void originalSelectDemandsBothVirtualDelegates() throws Exception {
        ScalarIr.Application[] lowered = {null};
        var source = new SourceUnit("select.ceylon","", """
            Boolean keep(Integer n) {
                print(n);
                return n > 1;
            }
            shared void run() {
                {Integer+} xs = {1,3,2};
                Integer[] saved = xs.select(keep);
                print("saved");
                print(saved[1] else -1);
                for (x in saved) { print(x); }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("select")),
                app -> {lowered[0] = app; return new JavaEmitter().emit(app);},stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());
        assertEquals("1\n3\n2\nsaved\n2\n3\n2\n",run.output());
        var iterable = lowered[0].objects().stream().map(ScalarIr.ObjectType::members)
                .filter(members -> members.stream().anyMatch(function -> function.location().source().endsWith("/Iterable.ceylon")))
                .findFirst().orElseThrow();
        var select = iterable.stream().filter(function -> function.body().stream()
                .anyMatch(statement -> statement.location().line() == 952)).findFirst().orElseThrow();
        assertEquals(ScalarIr.BodyKind.OVERRIDABLE,select.bodyKind());
        var materialize = assertInstanceOf(ScalarIr.MemberCall.class,select.body().getLast().expression());
        assertTrue(iterable.stream().anyMatch(function -> function.binding().equals(materialize.binding())
                && function.bodyKind() == ScalarIr.BodyKind.OVERRIDABLE));
        var filter = assertInstanceOf(ScalarIr.MemberCall.class,materialize.receiver());
        assertTrue(iterable.stream().anyMatch(function -> function.binding().equals(filter.binding())
                && function.bodyKind() == ScalarIr.BodyKind.OVERRIDABLE));
        var nullable = assertInstanceOf(ScalarIr.LocalRead.class,materialize.arguments().getFirst());
        assertEquals(select.parameters().getLast().binding(),nullable.binding());
        assertTrue(lowered[0].producers().stream().anyMatch(producer -> producer.location().source().endsWith("/Iterable.ceylon")
                && producer.location().line() == 477));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("/Iterable.ceylon\t952\t"),map);
        assertTrue(map.contains("/Empty.ceylon\t185\t"),map);
    }
    @Test void unsupportedViewsAndUnusedMembersFailBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("unsupported"),List.of(
            "void unused(Iterator<Anything> input){}",
            "void unused({Integer*} stream){sequence(stream);}",
            "Array<Integer?> unused({Integer*} input)=>Array<Integer?>(input);",
            "void unused(Array<out Integer> input){}",
            "Array<Integer> unused()=>Array<Integer>.ofSize(2,0);",
            "{Integer*} unused(Array<Integer> array)=>array;",
            "Array<Integer> unused(Array<Integer> array)=>Array(array);",
            "Integer? unused(Array<Integer> array)=>array[0];",
            "Integer? unused(Array<Integer> array)=>array.get(0);",
            "Integer[] unused(Array<Integer> array)=>array.select((Integer n)=>true);",
            "void unused(Array<Integer> array){array[0]=1;}",
            "Character? unused(String text)=>text[0];",
            "void unused({Integer*} x){value f=x.fold;}",
            "void unused({Integer*} x){x.fold<Anything>(null,(Anything a,Integer b)=>a);}",
            "void unused({Integer*} x){value callback=(Integer? a,Integer b)=>b;x.fold<Integer?>(null,callback);}",
            "void unused({Integer*} x){value callback=(String? a,Integer b)=>b.string;x.fold<String?>(null,callback);}",
            "interface C{shared default T member<T,U>(T x)=>x;}",
            "interface C{shared default T member<T>(T x,T(T,Integer,Integer) callback)=>x;}",
            "interface C{shared default T member<T>(T x,T(T,Integer*) callback)=>x;}",
            "interface C{shared default T member<T>(T x) given T satisfies Object =>x;}",
            "interface C{shared default T member<T>(T x)=>this.member<T>(x);}",
            "interface C{shared default T member<T>(T x){value f=this.member<T>;return x;}}",
            "void unused({Integer*} x){value open=x.map;}",
            "void unused({Integer*} x){value callback=(Integer n)=>n;value project=x.map<Integer?>;project(callback);}",
            "void unused({Integer*} x){x.map<Anything>((Integer n)=>n);}",
            "void unused({Integer*} x){value callback=(Integer n)=>n.string;x.map<String?>(callback);}",
            "void unused({Integer*} x){value callback=(Integer n)=>n.string;value project=x.map<String?>;project(callback);}",
            "void unused({String*} x){x.map<String?>((String? text)=>null);}",
            "void unused({String*} x){value project=x.map<String?>;project((String? text)=>null);}",
            "void unused(){value standalone=(Integer n)=>null;}",
            "\\Ifalse|Integer narrow(Boolean pick)=>if(pick) then false else 5;",
            "Integer unused({Integer*} x)=>let ({String?*} widened=x.map<String>((Integer n)=>n.string)) widened.size;",
            "void accept({String?*}(String(Integer)) project){}void unused({Integer*} x){accept(x.map<String>);}",
            "interface C{shared formal {T*} project<T>(T(Integer,Integer) convert);}",
            "interface C{shared formal {T*} project<T>(T convert);}",
            "interface C{shared formal Iterator<T> project<T>(T(Integer) convert);}",
            "interface C{shared formal {T*} project<T>(T(T) convert);}",
            "void unused(Integer|String|Float input){}",
            "void unused(Boolean pick,Boolean ret){print(if(pick) then (if(ret) then false else 5) else \"third\");}",
            "void unused(Iterator<Integer|String|Float> input){}",
            "void unused({Integer|String|Null*} input){input.defaultNullElements<Float>(0.0);}",
            "void unused({Integer|String|Null*} input){value fill=input.defaultNullElements<Float>;}",
            "void unused({Integer|String|Null*} input){input.reduce<Float>((Integer|String|Float|Null a,Integer|String|Null b)=>0.0);}",
            "void unused({Integer*} input){input.reduce<String|Float>((String|Float|Integer a,Integer b)=>b.string);}",
            "void unused({Integer*} input){value step=(Integer|String|Null a,Integer b)=>b.string;input.reduce<String>(step);}",
            "void unused({Integer*} input){input.reduce<Integer?>((Integer|String|Null partial,Integer next)=>null);}",
            "void unused({Integer*} input){value use=input.reduce<Integer?>;use((Integer|String|Null partial,Integer next)=>null);}",
            "void accept(String(Integer|String) f){} String inexact(Integer|String|Null x)=>\"bad\"; void unused(){accept(inexact);}",
            "void unused(String|Integer|Null input){if(is Object input){print(\"wide\");}}",
            "void unused({Integer+} input){input.reduce<String|Float>((String|Float|Integer a,Integer b)=>b.string);}",
            "void unused({Integer+} input){value reduce=input.reduce<String|Float>;}",
            "void unused({Integer+} input){value reduce=input.reduce<Integer?>;reduce((Integer|String|Null a,Integer b)=>null);}",
            "void unused({String?*} input){input.find((String? text)=>true);}",
            "void unused({String?*} input){value search=input.findLast;search((String? text)=>true);}",
            "void unused({String?*} input){String?(Boolean(String?)) widened=input.find;}",
            "{Integer?*} widened({Integer*} input)=>input;",
            "class Cursor() satisfies Iterator<Integer>{shared actual Integer|Finished next()=>finished;} class Values() satisfies {Integer*}{shared actual Iterator<Integer> iterator()=>Cursor();shared actual Values coalesced=>this;}",
            "void unused({Integer+} input){input.find((Integer n)=>n>0);}",
            "class Unrelated(){shared Integer|String|Null first=>\"unrelated\";}",
            "class Unrelated(){shared Integer|String|Null first=\"unrelated\";}",
            "class Unrelated(shared Integer|String|Null first){}",
            "class Cursor() satisfies Iterator<String>{shared actual String|Finished next()=>finished;} class Values() satisfies {String*}{shared actual Iterator<String> iterator()=>Cursor();shared actual String first=>\"narrower\";}",
            "void unused(String? text){if(exists text, text==\"hit\"){print(text);}else{print(\"miss\");}}",
            "void unused(String? text){while(exists text, text==\"hit\"){return;}}",
            "void unused(Iterator<Finished> input){}",
            "Iterator<Integer?> widened(Iterator<Integer> input)=>input;",
            "{Integer?*} widened({Integer+} input)=>input;",
            "void unused({Integer+} input){value callback=(Integer n)=>n.string;value project=input.map<String?>;project(callback);}",
            "void unused({Integer+} input){input.filter((Integer n)=>true);}",
            "void unused({Integer*} input){input.select((Integer? n)=>true);}",
            "void unused(Nothing item){value selected=empty.select;}",
            "void unused(){value selected=empty.select;value unsupported=(Nothing item)=>7;}",
            "void accept({Integer*}() produce){} {Integer+} exact()=>{1}; void unused(){accept(exact);}",
            "void accept({Integer*}({Integer+}) transport){} {Integer*} wide({Integer*} input)=>input; void unused(){accept(wide);}",
            "Integer?[] unused({Integer*} input)=>input.sequence();",
            "void unused({Integer*} input){input.contains(1);}",
            "Integer?[]() unused({Integer*} input)=>input.sequence;",
            "class C<T>() satisfies Iterator<T>{shared actual T|Finished next()=>finished;}",
            "Iterator<String?> widened(Iterator<String> x)=>x;",
            "{String?*} widened({String*} x)=>x;",
            "void unused(Iterator<String> x){Iterator<String?> wider=x;}",
            "void consume(Iterator<String?> x){}void unused(Iterator<String> x){consume(x);}",
            "class C(Iterator<String> input){shared Iterator<String?> widened=input;}",
            "class C(Iterator<String> input){shared Iterator<String?> widened=>input;}",
            "Iterator<String?> widened(Iterator<String> x){return x;}",
            "class TextCursor() satisfies Iterator<String>{shared actual String|Finished next()=>finished;} class Both() satisfies Iterator<Boolean>&{String*}{shared actual Boolean|Finished next()=>finished;shared actual Iterator<String> iterator()=>TextCursor();}",
            "void unused(Boolean callback(Boolean b)){}",
            "void accept(Iterator<String?> x){}void unused(Iterator<String> x){value f=accept;f(x);}",
            "void accept({String?*} x){}void unused({String*} x){value f=accept;f(x);}",
            "void unused(Iterator<String> x){value f=(Iterator<String?> c)=>true;f(x);}",
            "void unused({String*} x){value f=({String?*} c)=>true;f(x);}",
            "class Item(){}Item? choose(Boolean b,Item? item)=>if(b) then item else null;",
            "Integer|Finished choose(Boolean b)=>if(b) then 7 else finished;",
            "class Item(){}Item choose(Item? x,Item fallback)=>x else fallback;"



        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("interface C{shared default T member<T>(T x,T(T,Integer=) callback)=>x;} shared void run(){}",Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("shared void run(){Integer[] range=1..2;}",Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("void unused(Iterator<out String> input){} shared void run(){}",Diagnostic.Origin.SEMANTIC);
    }

    @Test void fixedTupleRejectionsKeepCheckerTypesAndOwnerBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-types"), List.of(
                "void unused(){value pair=[1,\"two\"]; Integer wrong=pair[1];}",
                "void unused(){value pair=[1,\"two\"]; String wrong=pair[2];}",
                "void unused(){value pair=[1,\"two\"]; Integer wrong=pair[-1];}"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
        RejectionBatch.reject(temp.resolve("tuple-escapes"), List.of(
                "void unused(){value pair=[1,2]; value saved=()=>pair.first;}",
                "void unused(){variable [Integer,String] pair=[1,\"two\"];}",
                "void unused(){value pair=[1,2]; value saved=let (other=pair) other.first;}",
                "void unused(){Integer[] pair=[1,2]; value saved=()=>pair.first;}",
                "void unused(){value pair=[1,2]; value saved=pair.iterator;}",
                "[Integer,String] make()=>[1,\"two\"]; void unused(){value saved=make;}",
                "Integer[] span(Integer[] items)=>items[0..1]; void unused(){span([1,2]);}",
                "Integer[] except(Integer[] items)=>items.exceptLast; void unused(){except([1,2]);}",
                "Integer[] pass(Integer[] items)=>items; Integer[] span(Integer[] items)=>items.span(0,1); "
                        + "void unused(){span(pass([1,2]));}",
                "class Holding([Integer, String] pair){shared Integer head => pair.first;}",
                "void unused(){value pair=[1,true];}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-spread"), List.of(
                "void unused(){value pair=[1,\"two\"]; value combined=[*pair];}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("listed expressions"));
    }

    @Test void fixedTupleSpreadDoesNotOpenOtherSpreadsOrRecoveredTailOperations() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-spread-syntax"), List.of(
                "void target(Integer a, Integer b){} void unused(){target(*[1,2]);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("SpreadArgument"));
        RejectionBatch.reject(temp.resolve("tuple-spread-admission"), List.of(
                "void unused(){value xs=[0,*{1,2}];}",
                "void unused({Integer*} xs){value packed=[0,*xs];}",
                "void unused(){value packed=[0,*(1..2)];}",
                "void unused(Integer[] xs){value reference=xs.withLeading<Integer>;}",
                "Integer[] keep(Integer[] xs)=>xs; Integer[] rest([String,Integer*] xs)=>keep(xs.rest); "
                        + "void unused(){value range=1..3; value got=rest([\"x\",*range.spanFrom(0)]); print(got.exceptLast.size);}",
                "Integer[] keep(Integer[] xs)=>xs; Integer[] rest([Integer,Integer*] xs)=>keep(xs.rest); "
                        + "void unused(){Integer[] pair=[1,2]; value got=rest([0,*pair]); "
                        + "print(got.sort((Integer a,Integer b)=>a<=>b).size);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        String wrapped = "Integer[] recover([String,Integer*] xs) => let (tag=0) xs.rest; "
                + "void unused(){value range=1..3; value got=recover([\"x\",*(let (tag=0) range.spanFrom(0))]); "
                + "print(got.exceptLast.size);}";
        RejectionBatch.reject(temp.resolve("tuple-spread-wrapped-recovery"), List.of(wrapped),
                d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.column() >= wrapped.indexOf("got.exceptLast")
                        && d.message().contains("Tuple requires"));
    }

    @Test void fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming() throws Exception {
        String fixture = """
                class Point() {}
                Point point() => Point();
                [] canonical() => [];
                Integer[] snapshot() => {7,8}.sequence();
                Integer[] rangeTail() => (1..3).spanFrom(0);
                Integer[] hugeTail() => (0..9223372036854775806).spanFrom(0);
                Integer[] overflowingTail() => (0..9223372036854775807).spanFrom(0);
                Point[] references(Point item) => {item}.sequence();
                [Integer,Point*] withReference(Point[] xs) => [0,*xs];
                [Integer,Integer*] spread(Integer[] xs) => [4,*xs];
                [Integer,Integer*] lead(Integer[] xs) => xs.withLeading(5);
                [Integer,Integer,Integer*] flatten([Integer,Integer*] xs) => [6,*xs];
                [Integer,Integer,Integer*] nativeLead([Integer,Integer*] xs) => xs.withLeading(9);
                Integer[] rest([Integer,Integer*] xs) => xs.rest;
                [Integer,Integer*] drop([Integer,Integer,Integer*] xs) => xs.rest;
                Iterator<Integer> open([Integer,Integer*] xs) => xs.iterator();
                Integer size([Integer,Integer*] xs) => xs.size;
                shared void run() {}
                """;
        var ir = new ScalarIr.Application[1];
        var output = temp.resolve("tuple-spread");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t182\t"), sourceMap);
        assertTrue(sourceMap.contains("/Empty.ceylon\t211\t"), sourceMap);
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var spread = sourceMethod(program, app, fixture, " spread(");
            var lead = sourceMethod(program, app, fixture, " lead(");
            var rest = sourceMethod(program, app, fixture, " rest(");
            var drop = sourceMethod(program, app, fixture, " drop(");
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var snapshot = sourceMethod(program, app, fixture, " snapshot(").invoke(null);
            var range = sourceMethod(program, app, fixture, " rangeTail(").invoke(null);
            var packed = spread.invoke(null, range);
            var prefix = packed.getClass().getDeclaredField("prefix");
            var terminal = packed.getClass().getDeclaredField("terminal");
            prefix.setAccessible(true);
            terminal.setAccessible(true);
            assertSame(empty, rest.invoke(null, spread.invoke(null, empty)));
            assertSame(empty, rest.invoke(null, lead.invoke(null, empty)));
            assertSame(snapshot, terminal.get(spread.invoke(null, snapshot)));
            assertSame(snapshot, rest.invoke(null, lead.invoke(null, snapshot)));
            assertSame(range, terminal.get(packed));
            assertSame(range, rest.invoke(null, packed));
            assertEquals(1, ((Object[]) prefix.get(packed)).length);
            for (var marker : List.of(" flatten(", " nativeLead(", " lead(")) {
                var joined = sourceMethod(program, app, fixture, marker).invoke(null, packed);
                assertSame(range, terminal.get(joined));
                assertNotSame(prefix.get(packed), prefix.get(joined));
                assertEquals(2, ((Object[]) prefix.get(joined)).length);
                assertSame(((Object[]) prefix.get(packed))[0], ((Object[]) prefix.get(joined))[1]);
                var suffix = drop.invoke(null, joined);
                assertNotSame(packed, suffix);
                assertSame(range, rest.invoke(null, suffix));
            }
            var point = sourceMethod(program, app, fixture, " point(").invoke(null);
            var items = sourceMethod(program, app, fixture, " references(").invoke(null, point);
            var tuple = sourceMethod(program, app, fixture, " withReference(").invoke(null, items);
            var index = tuple.getClass().getDeclaredMethod(app.fixedTuple().index(), long.class);
            index.setAccessible(true);
            assertSame(items, terminal.get(tuple));
            assertSame(point, index.invoke(tuple, 1L));

            var huge = sourceMethod(program, app, fixture, " hugeTail(").invoke(null);
            var size = sourceMethod(program, app, fixture, " size(");
            assertEquals(Long.MIN_VALUE, size.invoke(null, spread.invoke(null, huge)));
            var overflowing = sourceMethod(program, app, fixture, " overflowingTail(").invoke(null);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> spread.invoke(null, overflowing));
            assertEquals("ceylon.language.OverflowException", failure.getCause().getClass().getName());
            assertEquals("size of range", failure.getCause().getMessage());

            var slots = app.fixedTuple();
            var zeroTotal = java.lang.reflect.Proxy.newProxyInstance(loader, spread.getParameterTypes(), (proxy, method, args) -> {
                assertEquals(slots.size(), method.getName());
                return -1L;
            });
            var zero = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> spread.invoke(null, zeroTotal));
            assertEquals("ceylon.language.AssertionError", zero.getCause().getClass().getName());
            assertEquals("Tuple may not have zero elements", zero.getCause().getMessage());
            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, spread.getParameterTypes(), (proxy, method, args) -> {
                trace.add(method.getName());
                if (method.getName().equals(slots.size())) return 1L;
                if (method.getName().equals(slots.open())) throw new IllegalStateException("deferred cursor");
                throw new AssertionError(method.getName());
            });
            var deferredTuple = spread.invoke(null, deferred);
            assertEquals(List.of(slots.size()), trace);
            var open = sourceMethod(program, app, fixture, " open(");
            var cursorFailure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> open.invoke(null, deferredTuple));
            assertEquals("deferred cursor", cursorFailure.getCause().getMessage());
            assertEquals(List.of(slots.size(), slots.open()), trace);
        }
    }

    @Test void chainExecutesOriginalCursorAndEmptyRefinement() throws Exception {
        String fixture = """
                class TraceCursor(String label, {Integer?*} values) satisfies Iterator<Integer?> {
                    value downstream = values.iterator();
                    shared actual Integer?|Finished next() {
                        print(label);
                        return downstream.next();
                    }
                }
                class TraceSource(String label, String pull, {Integer?*} values) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() {
                        print(label);
                        return TraceCursor(pull, values);
                    }
                }
                {Integer?*} observed({Integer?*} values, String label, String pull) {
                    print(label);
                    return TraceSource(label, pull, values);
                }
                {Integer?*} chain({Integer?*} a, {Integer?*} b) => a.chain(b);
                {Integer?*} save({Integer?*} items) => items;
                {Integer?*} exactEmpty({Integer?*} items) => [].chain(items);
                {Integer?*} ordinary() => {2,null};
                {Integer?*} exhausted({Integer?*} items) => items.filter((Integer? n) => false);
                [] canonical() => [];
                [] markedEmpty(String label) {
                    print(label);
                    return [];
                }
                {Integer*} emptyPair([] first, [] second) => first.chain(second);
                Iterator<Integer?> open({Integer?*} items) => items.iterator();
                Boolean pull(Iterator<Integer?> cursor) => cursor.next() is Finished;
                {Integer+} requiredChain({Integer*} a, {Integer+} b) => a.chain(b);
                shared void run() {
                    value both = save(observed({1,null}, "left", "L").chain(observed({null,3}, "right", "R")));
                    print("constructed");
                    for (n in both) { print(n else -1); break; }
                    print("replay");
                    for (n in both) { print(n else -1); }
                    print("transition");
                    value noLeft = TraceSource("empty", "E", exhausted(ordinary())).chain(observed({9,null}, "last", "Q"));
                    if (!is Finished item = open(noLeft).next()) { print(item else -1); }
                    print("nested");
                    for (n in { for (n in requiredChain({5},{6}).chain({7})) n }) { print(n); }
                    print(ordinary().size);
                    [].chain([]);
                    value noItems = markedEmpty("empty left").chain(markedEmpty("empty right"));
                    Iterator<Integer> emptyCursor = noItems.iterator();
                    print(emptyCursor.next() is Finished);
                }
                """;
        var output = temp.resolve("chain");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                constructed
                left
                L
                1
                replay
                left
                L
                1
                L
                -1
                L
                right
                R
                -1
                R
                3
                R
                transition
                last
                empty
                E
                last
                Q
                9
                nested
                5
                6
                7
                2
                empty left
                empty right
                true
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        for (var anchor : List.of("Iterable.ceylon\t1470\t", "ChainedIterator.ceylon\t19\t",
                "ChainedIterator.ceylon\t24\t", "ChainedIterator.ceylon\t25\t",
                "ChainedIterator.ceylon\t26\t", "ChainedIterator.ceylon\t27\t", "Empty.ceylon\t126\t"))
            assertTrue(map.contains(trusted + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var normal = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var chain = sourceMethod(program, app, fixture, " chain(");
            var open = sourceMethod(program, app, fixture, " open(");
            var pull = sourceMethod(program, app, fixture, " pull(");
            var exactEmpty = sourceMethod(program, app, fixture, " exactEmpty(");
            var emptyPair = sourceMethod(program, app, fixture, " emptyPair(");
            assertSame(empty, emptyPair.invoke(null, empty, empty));
            var trace = new ArrayList<String>();
            var failing = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{chain.getParameterTypes()[1]},
                    (proxy, method, args) -> {
                        trace.add(method.getName());
                        throw new IllegalStateException("deferred right open");
                    });
            assertSame(failing, exactEmpty.invoke(null, failing));
            assertSame(failing, chain.invoke(null, empty, failing));
            assertTrue(trace.isEmpty());
            var nonEmpty = chain.invoke(null, normal, failing);
            assertTrue(trace.isEmpty());
            var cursor = open.invoke(null, nonEmpty);
            assertNotSame(cursor, open.invoke(null, nonEmpty));
            assertFalse((Boolean) pull.invoke(null, cursor));
            assertFalse((Boolean) pull.invoke(null, cursor)); // null remains an ordinary element.
            assertTrue(trace.isEmpty());
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> pull.invoke(null, cursor));
            assertEquals("deferred right open", failure.getCause().getMessage());
            assertEquals(1, trace.size());
            var exhausted = sourceMethod(program, app, fixture, " exhausted(").invoke(null, normal);
            var alreadyEmpty = open.invoke(null, chain.invoke(null, exhausted, failing));
            assertEquals(1, trace.size());
            var immediately = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> pull.invoke(null, alreadyEmpty));
            assertEquals("deferred right open", immediately.getCause().getMessage());
            assertEquals(2, trace.size());
        }
    }

    @Test void chainCardinalityDispatchesOnEachOperand() throws Exception {
        String fixture = """
                class Traced(String name, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    Boolean readEmpty() { print(name + " empty"); return items.empty; }
                    Integer readSize() { print(name + " size"); return items.size; }
                    shared actual Boolean empty => readEmpty();
                    shared actual Integer size => readSize();
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Boolean empty({Integer?*} items) => items.empty;
                Integer size({Integer?*} items) => items.size;
                void printRequired({Integer?+} items) { print(items.empty); print(items.size); }
                [] canonical() => [];
                shared void run() {
                    value ordinary = keep(Traced("left", {null,2}));
                    value right = Traced("right", {null,4}.sequence());
                    value saved = keep(together(ordinary, right));
                    print(empty(ordinary));
                    print(size(ordinary));
                    print(empty(saved));
                    print(size(saved));
                    value stopped = keep({1,null}).filter((Integer? n) => false);
                    value nested = together(stopped, together(Traced("exhausted", stopped), saved));
                    print(empty(nested));
                    print(size(nested));
                    print(empty(together(stopped, [])));
                    print(size(together(stopped, [])));
                    print(empty(keep([].chain(ordinary))));
                    print(size(keep([].chain(ordinary))));
                    print({null,1}.chain({2,null}).empty);
                    value required = {3,null}.chain({null,4,5});
                    print(required.size);
                    printRequired(required);
                    printRequired({null,6});
                }
                """;
        var output = temp.resolve("chain-cardinality");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left empty
                false
                left size
                2
                left empty
                false
                left size
                right size
                4
                exhausted empty
                left empty
                false
                exhausted size
                left size
                right size
                4
                true
                0
                left empty
                false
                left size
                2
                false
                5
                false
                5
                false
                2
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(197, 963, 965, 1435, 1437))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var empty = sourceMethod(program, ir[0], fixture, "Boolean empty(");
            var size = sourceMethod(program, ir[0], fixture, "Integer size(");
            var canonical = sourceMethod(program, ir[0], fixture, " canonical(").invoke(null);
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            var trace = new ArrayList<String>();
            var leftSizes = new java.util.concurrent.atomic.AtomicInteger(5);
            var leftEmpty = new java.util.concurrent.atomic.AtomicBoolean();
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getParameterCount() == 1 && method.getReturnType() == stream)
                    return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                if (method.getReturnType() == boolean.class) { trace.add("left.empty"); return leftEmpty.get(); }
                if (method.getReturnType() == long.class) { trace.add("left.size"); return (long) leftSizes.getAndIncrement(); }
                throw new AssertionError(method);
            });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == boolean.class) { trace.add("right.empty"); return true; }
                if (method.getReturnType() == long.class) { trace.add("right.size"); return 7L; }
                throw new AssertionError(method);
            });
            assertSame(right, chain.invoke(null, canonical, right));
            var saved = chain.invoke(null, left, right);
            assertTrue(trace.isEmpty());
            assertEquals(false, empty.invoke(null, saved));
            assertEquals(List.of("left.empty"), trace);
            leftEmpty.set(true);
            assertEquals(true, empty.invoke(null, saved));
            assertEquals(12L, size.invoke(null, saved));
            assertEquals(13L, size.invoke(null, saved));
            assertEquals(List.of("left.empty", "left.empty", "right.empty", "left.size", "right.size",
                    "left.size", "right.size"), trace);
        }
    }

    @Test void chainPredicatesDispatchAndForwardOneCallback() throws Exception {
        String fixture = """
                class Traced(String label, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    shared actual Boolean any(Boolean test(Integer? item)) { print(label + " any"); return items.any(test); }
                    shared actual Boolean every(Boolean test(Integer? item)) { print(label + " every"); return items.every(test); }
                    shared actual Integer count(Boolean test(Integer? item)) { print(label + " count"); return items.count(test); }
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Boolean anyQuery({Integer?*} items, Boolean(Integer?) test) => items.any(test);
                Boolean everyQuery({Integer?*} items, Boolean(Integer?) test) => items.every(test);
                Integer countQuery({Integer?*} items, Boolean(Integer?) test) => items.count(test);
                Boolean(Integer?) predicate(String label, Integer target, Boolean invert) {
                    print(label);
                    return (Integer? item) {
                        value key = item else -1;
                        print(key);
                        return if (invert) then key != target else key == target;
                    };
                }
                shared void run() {
                    value left = keep(Traced("left", {null,2}));
                    value pair = keep(together(left, Traced("right", {3,null})));
                    print(anyQuery(left, predicate("ordinary", 2, false)));
                    print(anyQuery(pair, predicate("any left", 2, false)));
                    print(anyQuery(pair, predicate("any right", 3, false)));
                    print(everyQuery(pair, predicate("every left", -1, true)));
                    print(everyQuery(pair, predicate("every right", 3, true)));
                    value nested = together(pair, {null,6}.sequence());
                    print(countQuery(nested, predicate("count", -1, false)));
                    print(countQuery([].chain(left), predicate("exact empty", -1, false)));
                    print(anyQuery(together(left, []), predicate("right empty", 0, false)));
                    value empty = together([], []);
                    print(anyQuery(empty, predicate("empty any", -1, false)));
                    print(everyQuery(empty, predicate("empty every", -1, false)));
                    print(countQuery(empty, predicate("empty count", -1, false)));
                }
                """;
        var output = temp.resolve("chain-predicates");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                ordinary
                left any
                -1
                2
                true
                any left
                left any
                -1
                2
                true
                any right
                left any
                -1
                2
                right any
                3
                true
                every left
                left every
                -1
                false
                every right
                left every
                -1
                2
                right every
                3
                false
                count
                left count
                -1
                2
                right count
                3
                -1
                -1
                6
                3
                exact empty
                left count
                -1
                2
                1
                right empty
                left any
                -1
                2
                false
                empty any
                false
                empty every
                true
                empty count
                0
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(1440, 1441, 1448, 1449, 1458, 1459))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var count = sourceMethod(program, ir[0], fixture, " countQuery(");
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            var trace = new ArrayList<String>();
            var callbacks = new ArrayList<Object>();
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == stream)
                    return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                assertEquals(long.class, method.getReturnType());
                assertEquals(1, method.getParameterCount());
                trace.add("left");
                callbacks.add(args[0]);
                return 11L;
            });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                assertEquals(long.class, method.getReturnType());
                assertEquals(1, method.getParameterCount());
                trace.add("right");
                callbacks.add(args[0]);
                return 13L;
            });
            var callback = Proxy.newProxyInstance(loader, new Class<?>[]{count.getParameterTypes()[1]},
                    (proxy, method, args) -> { throw new AssertionError(method); });
            var saved = chain.invoke(null, left, right);
            assertEquals(24L, count.invoke(null, saved, callback));
            assertEquals(List.of("left", "right"), trace);
            assertEquals(2, callbacks.size());
            assertSame(callbacks.getFirst(), callbacks.getLast());
        }
    }

    @Test void chainSearchesDispatchInTheirOriginalDirection() throws Exception {
        String fixture = """
                class Traced(String label, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    shared actual Integer? find(Boolean test(Integer item)) { print(label + " find"); return items.find(test); }
                    shared actual Integer? findLast(Boolean test(Integer item)) { print(label + " findLast"); return items.findLast(test); }
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Integer? forward({Integer?*} items, Boolean(Integer) test) => items.find(test);
                Integer? backward({Integer?*} items, Boolean(Integer) test) => items.findLast(test);
                [] canonical() => [];
                Boolean(Integer) matching(String label, Integer wanted) {
                    print(label);
                    return (Integer item) { print(item); return item == wanted; };
                }
                shared void run() {
                    value left = keep(Traced("left", {null,1,2}));
                    value right = keep(Traced("right", {null,3,4,null}.sequence()));
                    value saved = keep(together(left, right));
                    print(forward(left, matching("ordinary", 2)) else -1);
                    print(forward(saved, matching("first left", 1)) else -1);
                    print(forward(saved, matching("first right", 4)) else -1);
                    print(backward(saved, matching("last right", 4)) else -1);
                    print(backward(saved, matching("last left", 1)) else -1);
                    value nested = together(saved, []);
                    print(forward(nested, matching("first miss", 9)) else -1);
                    print(backward(nested, matching("last miss", 9)) else -1);
                    print(backward([].chain(right), matching("exact empty", 3)) else -1);
                    value empty = together([], []);
                    print(forward(empty, matching("empty first", 9)) else -1);
                    print(backward(empty, matching("empty last", 9)) else -1);
                }
                """;
        var output = temp.resolve("chain-searches");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                ordinary
                left find
                1
                2
                2
                first left
                left find
                1
                1
                first right
                left find
                1
                2
                right find
                3
                4
                4
                last right
                right findLast
                4
                4
                last left
                right findLast
                4
                3
                left findLast
                1
                2
                1
                first miss
                left find
                1
                2
                right find
                3
                4
                -1
                last miss
                right findLast
                4
                3
                left findLast
                1
                2
                -1
                exact empty
                right findLast
                4
                3
                3
                empty first
                -1
                empty last
                -1
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(1462, 1463, 1466, 1467))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var canonical = sourceMethod(program, ir[0], fixture, " canonical(").invoke(null);
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            for (boolean reverse : List.of(false, true)) {
                var search = sourceMethod(program, ir[0], fixture, reverse ? " backward(" : " forward(");
                var trace = new ArrayList<String>();
                var callbacks = new ArrayList<Object>();
                var fails = new java.util.concurrent.atomic.AtomicBoolean(false);
                var failure = new IllegalStateException("first search failed");
                var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                    if (method.getReturnType() == stream)
                        return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                    assertEquals(1, method.getParameterCount());
                    trace.add("left");
                    callbacks.add(args[0]);
                    if (!reverse && fails.get()) throw failure;
                    return null;
                });
                var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                    assertEquals(1, method.getParameterCount());
                    trace.add("right");
                    callbacks.add(args[0]);
                    if (reverse && fails.get()) throw failure;
                    return null;
                });
                var callback = Proxy.newProxyInstance(loader, new Class<?>[]{search.getParameterTypes()[1]},
                        (proxy, method, args) -> { throw new AssertionError(method); });
                assertSame(right, chain.invoke(null, canonical, right));
                var saved = chain.invoke(null, left, right);
                assertNull(search.invoke(null, saved, callback));
                assertEquals(reverse ? List.of("right", "left") : List.of("left", "right"), trace);
                assertEquals(2, callbacks.size());
                assertSame(callbacks.getFirst(), callbacks.getLast());
                trace.clear();
                fails.set(true);
                var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> search.invoke(null, saved, callback));
                assertSame(failure, thrown.getCause());
                assertEquals(List.of(reverse ? "right" : "left"), trace);
            }
        }
    }

    @Test void chainUseProofRejectsUnsupportedApplicationsAndEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("chain-applications"), List.of(
                "{String*} unused({String*} a, {String*} b) => a.chain(b);",
                "{Integer?*} unused({Integer*} a, {Integer?*} b) => a.chain(b);"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires matching Integer"));
        RejectionBatch.reject(temp.resolve("chain-uses"), List.of(
                "Integer? unused({Integer*} a, {Integer*} b) => a.chain(b).first;",
                "Integer?(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).find;",
                "Integer?(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).findLast;",
                "Boolean(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).any;",
                "Boolean(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).every;",
                "Integer(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).count;",
                "void unused({Integer*} a, {Integer*} b) { value packed = [1, *a.chain(b)]; }",
                """
                {Integer*} pass({Integer*} items) => items;
                Boolean read({Integer*} items) => items.contains(1);
                Boolean unused({Integer*} a, {Integer*} b) => read(pass(a.chain(b)));
                """,
                """
                void read({Integer*} items) { items.each((Integer n) => print(n)); }
                void unused({Integer*} a, {Integer*} b) { read([].chain(a.chain(b))); }
                """,
                """
                void unused({Integer*} a, {Integer*} b) {
                    value retained = a.chain<Integer,Null>;
                }
                """,
                """
                void unused({Integer*} a, {Integer*} b) {
                    variable {Integer*} stored = a.chain(b);
                    stored = b;
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Iterable.chain result requires"));
        RejectionBatch.reject(temp.resolve("chain-owner"), List.of("""
                {Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
                Integer unused() => together({5}, {1,2}.sequence().append({3}.sequence())).size;
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
        RejectionBatch.reject(temp.resolve("chain-nonempty-reads"), List.of(
                """
                Boolean chainRead() => {1}.chain({2}).empty;
                Boolean ordinaryRead({Integer+} items) => items.empty;
                """,
                """
                Integer chainRead() => {1}.chain({2}).size;
                Integer ordinaryRead({Integer+} items) => items.size;
                """,
                """
                Boolean chainRead() => {1}.chain({2}).any((Integer n) => n > 0);
                Boolean ordinaryRead({Integer+} items) => items.any((Integer n) => n > 0);
                """,
                """
                Integer? chainRead() => {1}.chain({2}).findLast((Integer n) => n > 0);
                Integer? ordinaryRead({Integer+} items) => items.findLast((Integer n) => n > 0);
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.line() == 2
                && d.message().contains("Iterable defaults on nonempty receivers are unsupported"));
        RejectionBatch.reject(temp.resolve("chain-predicate-carriers"), List.of("""
                Boolean wider({Integer*} a, {Integer*} b) => a.chain(b).every((Integer? n) => (n else 0) > 0);
                """, """
                Integer? wider({Integer?*} a, {Integer?*} b) => a.chain(b).find((Integer? n) => (n else 0) > 0);
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("value carrier"));
    }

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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        for (var anchor : List.of("Sequence.ceylon\t195\t", "Sequence.ceylon\t204\t", "Sequence.ceylon\t423\t",
                "Sequence.ceylon\t425\t", "Sequence.ceylon\t426\t", "Sequence.ceylon\t431\t",
                "Sequence.ceylon\t481\t", "ChainedIterator.ceylon\t25\t", "Empty.ceylon\t217\t", "Empty.ceylon\t220\t"))
            assertTrue(sourceMap.contains(trusted + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftItems(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightItems(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var append = sourceMethod(program, app, fixture, " appendMaybe(");
            var prepend = sourceMethod(program, app, fixture, " prependMaybe(");
            var cursor = sourceMethod(program, app, fixture, " cursorOf(");
            var joined = append.invoke(null, left, right);
            var prepended = prepend.invoke(null, right, left);
            var owner = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            assertEquals(2, owner.state().size());
            var first = joined.getClass().getDeclaredField(owner.state().getFirst().field());
            var second = joined.getClass().getDeclaredField(owner.state().getLast().field());
            first.setAccessible(true);
            second.setAccessible(true);
            for (var result : List.of(joined, prepended)) {
                assertSame(left, first.get(result));
                assertSame(right, second.get(result));
                assertNotSame(cursor.invoke(null, result), cursor.invoke(null, result));
            }
            for (var join : List.of(append, prepend)) {
                assertSame(left, join.invoke(null, empty, left));
                assertSame(left, join.invoke(null, left, empty));
                assertSame(joined, join.invoke(null, empty, joined));
                assertSame(joined, join.invoke(null, joined, empty));
                assertSame(empty, join.invoke(null, empty, empty));
            }
            var nullable = sourceMethod(program, app, fixture, " nullableItems(").invoke(null);
            for (var marker : List.of(" exactAppend(", " exactPrepend("))
                assertSame(nullable, sourceMethod(program, app, fixture, marker).invoke(null, nullable));

            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{second.getType()},
                    (proxy, method, args) -> {
                        trace.add(method.getName());
                        throw new IllegalStateException("deferred right operand");
                    });
            assertSame(deferred, append.invoke(null, empty, deferred));
            var deferredJoin = append.invoke(null, left, deferred);
            assertSame(deferred, second.get(deferredJoin));
            cursor.invoke(null, deferredJoin);
            assertTrue(trace.isEmpty());
            var size = sourceMethod(program, app, fixture, " sizeOf(");
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> size.invoke(null, deferredJoin));
            assertEquals("deferred right operand", failure.getCause().getMessage());
            assertEquals(1, trace.size());
            assertEquals(owner.members().stream().filter(m -> m.location().line() == 423)
                    .findFirst().orElseThrow().binding(), trace.getFirst());
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t102\t", "Sequence.ceylon\t103\t", "Sequence.ceylon\t122\t",
                "Sequence.ceylon\t288\t", "Sequence.ceylon\t302\t", "Sequence.ceylon\t370\t", "Array.ceylon\t64\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " viewLeft(").invoke(null);
            var right = sourceMethod(program, app, fixture, " viewRight(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " viewEmpty(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinViews(");
            var cut = sourceMethod(program, app, fixture, " cutViews(");
            var reverse = sourceMethod(program, app, fixture, " reverseViews(");
            var cursor = sourceMethod(program, app, fixture, " cursorViews(");
            var copy = sourceMethod(program, app, fixture, " copyViews(");
            var joined = join.invoke(null, left, right);
            var view = cut.invoke(null, joined, Long.MIN_VALUE, 2L);
            var viewType = app.objects().stream().filter(o -> o.type().binding().equals("$subsequence")).findFirst().orElseThrow();
            var state = viewType.state();
            assertSame(joined, fieldValue(view, state.getFirst().field()));
            assertEquals(0L, fieldValue(view, state.get(2).field()));
            assertEquals(2L, fieldValue(view, state.get(3).field()));
            assertSame(empty, cut.invoke(null, joined, 4L, Long.MAX_VALUE));
            assertSame(empty, cut.invoke(null, empty, Long.MIN_VALUE, Long.MAX_VALUE));
            assertSame(empty, reverse.invoke(null, empty));
            assertSame(joined, reverse.invoke(null, reverse.invoke(null, joined)));
            var reverseView = reverse.invoke(null, view);
            assertSame(view, reverse.invoke(null, reverseView));
            for (var input : List.of(view, reverseView))
                assertNotSame(cursor.invoke(null, input), cursor.invoke(null, input));

            var sizeSlot = app.array().listCopies().stream().filter(copyInput -> copyInput.source() == app.array().viewListInput())
                    .findFirst().orElseThrow().sizeSlot();
            var joinOwner = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinOwner.state().getLast().type());
            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{operand}, (proxy, method, args) -> {
                trace.add(method.getName());
                if (method.getName().equals(sizeSlot)) return 2L;
                if (method.getName().equals("$sequenceAdmitsNull")) return false;
                throw new IllegalStateException("deferred element access");
            });
            var deferredJoin = join.invoke(null, left, deferred);
            var deferredView = cut.invoke(null, deferredJoin, 1L, 2L);
            assertEquals(List.of(sizeSlot, "$sequenceAdmitsNull", sizeSlot), trace);
            trace.clear();
            reverse.invoke(null, deferredJoin);
            assertTrue(trace.isEmpty());
            assertSame(deferredJoin, fieldValue(deferredView, state.getFirst().field()));
            assertSame(empty, cut.invoke(null, deferredJoin, 2L, 1L));
            assertTrue(trace.isEmpty());

            var effect = sourceMethod(program, app, fixture, " cutWithEffects(");
            var bound = effect.getParameterTypes()[1];
            var from = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{bound}, (proxy, method, args) -> {
                trace.add("from");
                throw new IllegalStateException("failed from");
            });
            var to = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{bound}, (proxy, method, args) -> {
                trace.add("to");
                return 2L;
            });
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> effect.invoke(null, deferredJoin, from, to));
            assertEquals("failed from", failure.getCause().getMessage());
            assertEquals(List.of("from"), trace);

            var viewInput = privateClass(program, app.array().viewListInput());
            var iterator = privateClass(program, app.array().iterator());
            var nextSlot = app.array().nextSlot();
            var size = new long[]{2};
            var item = new Object();
            var instrumentedCursor = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iterator}, (proxy, method, args) -> {
                assertEquals(nextSlot, method.getName());
                int next = trace.size();
                trace.add("next");
                if (next == 2) return null;
                if (next == 3) return item;
                throw new AssertionError("unexpected terminal pull");
            });
            var instrumentedView = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{viewInput}, (proxy, method, args) -> {
                if (method.getName().equals(sizeSlot)) {
                    trace.add("size");
                    return size[0];
                }
                assertEquals(app.array().iteratorSlot(), method.getName());
                trace.add("iterator");
                return instrumentedCursor;
            });
            trace.clear();
            var saved = copy.invoke(null, instrumentedView);
            var contents = (Object[]) fieldValue(saved, "elements");
            assertArrayEquals(new Object[]{null, item}, contents);
            assertEquals(List.of("size", "iterator", "next", "next"), trace);
            for (long oversized : new long[]{(long) Integer.MAX_VALUE + 1, (long) Integer.MIN_VALUE - 1}) {
                trace.clear();
                size[0] = oversized;
                var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> copy.invoke(null, instrumentedView));
                assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
                assertEquals(List.of("size"), trace);
            }
            trace.clear();
            size[0] = 0;
            assertArrayEquals(new Object[0], (Object[]) fieldValue(copy.invoke(null, instrumentedView), "elements"));
            assertEquals(List.of("size", "iterator"), trace);

            trace.clear();
            var finishedClass = privateClass(program, app.array().finished());
            var finishedInstance = finishedClass.getDeclaredMethod("$instance");
            finishedInstance.setAccessible(true);
            var finished = finishedInstance.invoke(null);
            var iterableCursor = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iterator}, (proxy, method, args) -> {
                assertEquals(nextSlot, method.getName());
                trace.add("next");
                return trace.size() == 2 ? item : finished;
            });
            var iterable = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{operand}, (proxy, method, args) -> {
                assertEquals(app.array().iteratorSlot(), method.getName());
                trace.add("iterator");
                return iterableCursor;
            });
            assertArrayEquals(new Object[]{item}, (Object[]) fieldValue(copy.invoke(null, iterable), "elements"));
            assertEquals(List.of("iterator", "next", "next"), trace);
        }
    }

    private static Object fieldValue(Object owner, String name) throws ReflectiveOperationException {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static Class<?> privateClass(Class<?> program, ScalarIr.Kind type) throws ClassNotFoundException {
        return program.getClassLoader().loadClass(program.getName() + "$" + ((ScalarIr.Reference) type).binding());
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t233\t", "Sequence.ceylon\t240\t", "Sequence.ceylon\t249\t",
                "Sequence.ceylon\t468\t", "Sequence.ceylon\t473\t", "Sequence.ceylon\t477\t", "Array.ceylon\t64\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftSpan(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightSpan(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptySpan(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinarySpan(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinSpan(");
            var indexed = sourceMethod(program, app, fixture, " indexedSpan(");
            var direct = sourceMethod(program, app, fixture, " directSpan(");
            var joined = join.invoke(null, left, right);
            var nestedLeft = join.invoke(null, joined, right);
            var nestedRight = join.invoke(null, left, joined);
            var reverseType = app.objects().stream().filter(o -> o.type().binding().equals("$reverse")).findFirst().orElseThrow();
            var arrayType = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow();
            var reverseOuter = reverseType.state().getFirst().field();
            var arrayField = arrayType.state().getFirst().field();
            for (var span : List.of(direct, indexed)) {
                assertSame(left, span.invoke(null, joined, -4L, 1L));
                assertSame(right, span.invoke(null, joined, 2L, 8L));
                assertSame(joined, span.invoke(null, nestedLeft, -4L, 3L));
                assertSame(joined, span.invoke(null, nestedRight, 2L, 8L));
                assertSame(joined, span.invoke(null, joined, 0L, 3L));
                assertSame(joined, span.invoke(null, joined, Long.MIN_VALUE, Long.MAX_VALUE));
                assertSame(joined, fieldValue(span.invoke(null, joined, 3L, 0L), reverseOuter));
                assertSame(joined, fieldValue(span.invoke(null, joined, Long.MAX_VALUE, Long.MIN_VALUE), reverseOuter));
                assertSame(empty, span.invoke(null, joined, -5L, -2L));
                assertSame(empty, span.invoke(null, joined, 8L, 6L));
                assertSame(empty, span.invoke(null, empty, 0L, 3L));
                var nativeCopy = span.invoke(null, ordinary, 0L, 3L);
                assertNotSame(ordinary, nativeCopy);
                assertNotSame(fieldValue(ordinary, arrayField), fieldValue(nativeCopy, arrayField));
                for (var bounds : List.of(List.of(1L, 2L), List.of(2L, 1L), List.of(1L, 1L))) {
                    var copy = span.invoke(null, joined, bounds.getFirst(), bounds.getLast());
                    var next = span.invoke(null, joined, bounds.getFirst(), bounds.getLast());
                    assertSame(ordinary.getClass(), copy.getClass());
                    assertNotSame(fieldValue(copy, arrayField), fieldValue(next, arrayField));
                }
            }

            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("failed operand size");
            var joinType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinType.state().getFirst().type());
            var sizeSlot = app.array().listCopies().stream().filter(copy -> copy.source() == app.array().viewListInput())
                    .findFirst().orElseThrow().sizeSlot();
            var leftCapture = spanOperand(loader, operand, sizeSlot, "left", trace, null);
            var rightCapture = spanOperand(loader, operand, sizeSlot, "right", trace, null);
            var constructor = privateClass(program, joinType.type()).getDeclaredConstructor(operand, operand);
            constructor.setAccessible(true);
            var measured = constructor.newInstance(leftCapture, rightCapture);
            assertSame(leftCapture, direct.invoke(null, measured, -4L, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, indexed.invoke(null, measured, 2L, 8L));
            assertEquals(List.of("left", "left", "right"), trace);
            trace.clear();
            var failedRight = constructor.newInstance(leftCapture,
                    spanOperand(loader, operand, sizeSlot, "right", trace, failure));
            assertSame(leftCapture, direct.invoke(null, failedRight, -4L, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> indexed.invoke(null, failedRight, 2L, 8L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left", "left", "right"), trace);
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t255\t", "Sequence.ceylon\t259\t", "Sequence.ceylon\t264\t",
                "Sequence.ceylon\t444\t", "Sequence.ceylon\t449\t", "Sequence.ceylon\t462\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftDirectional(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightDirectional(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyDirectional(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinaryDirectional(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinDirectional(");
            var joined = join.invoke(null, left, right);
            var nested = join.invoke(null, joined, right);
            var prefixes = List.of(sourceMethod(program, app, fixture, " prefix("),
                    sourceMethod(program, app, fixture, " prefixDirect("));
            var suffixes = List.of(sourceMethod(program, app, fixture, " suffix("),
                    sourceMethod(program, app, fixture, " suffixDirect("));
            var measures = List.of(sourceMethod(program, app, fixture, " measureIndex("),
                    sourceMethod(program, app, fixture, " measureDirect("));
            for (var prefix : prefixes) {
                assertSame(left, prefix.invoke(null, joined, 1L));
                assertSame(joined, prefix.invoke(null, nested, 3L));
                assertSame(empty, prefix.invoke(null, joined, -1L));
                assertSame(empty, prefix.invoke(null, empty, 1L));
            }
            for (var suffix : suffixes) {
                assertSame(right, suffix.invoke(null, joined, 2L));
                assertSame(empty, suffix.invoke(null, joined, 4L));
                assertSame(empty, suffix.invoke(null, empty, 0L));
            }
            var reverseType = app.objects().stream().filter(o -> o.type().binding().equals("$reverse")).findFirst().orElseThrow();
            var arrayType = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow();
            var arrayField = arrayType.state().getFirst().field();
            for (var measure : measures) {
                assertSame(left, measure.invoke(null, joined, 0L, 2L));
                assertSame(right, measure.invoke(null, joined, 2L, 8L));
                assertSame(left, measure.invoke(null, joined, -1L, 3L));
                assertSame(empty, measure.invoke(null, empty, 0L, 1L));
                assertSame(empty, measure.invoke(null, joined, 1L, 0L));
                assertSame(empty, measure.invoke(null, joined, 1L, -1L));
                assertSame(empty, measure.invoke(null, ordinary, 3L, Long.MAX_VALUE));
                var wrapped = measure.invoke(null, joined, 3L, Long.MAX_VALUE);
                assertSame(joined, fieldValue(wrapped, reverseType.state().getFirst().field()));
                var copy = measure.invoke(null, joined, 1L, 2L);
                assertSame(ordinary.getClass(), copy.getClass());
                assertNotSame(fieldValue(copy, arrayField), fieldValue(measure.invoke(null, joined, 1L, 2L), arrayField));
            }

            var joinType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinType.state().getFirst().type());
            var constructor = privateClass(program, joinType.type()).getDeclaredConstructor(operand, operand);
            constructor.setAccessible(true);
            var sizeSlot = app.array().listCopies().stream().filter(copy -> copy.source() == app.array().viewListInput())
                    .findFirst().orElseThrow().sizeSlot();
            var trace = new ArrayList<String>();
            var leftCapture = spanOperand(loader, operand, sizeSlot, "left", trace, null);
            var rightCapture = spanOperand(loader, operand, sizeSlot, "right", trace, null);
            var sample = constructor.newInstance(leftCapture, rightCapture);
            var prefix = prefixes.getFirst();
            var suffix = suffixes.getLast();
            var measure = measures.getLast();
            assertSame(leftCapture, prefix.invoke(null, sample, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, suffix.invoke(null, sample, 2L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(leftCapture, measure.invoke(null, sample, 0L, 2L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, measure.invoke(null, sample, 2L, 8L));
            assertEquals(List.of("left", "right"), trace);
            trace.clear();
            assertSame(leftCapture, measure.invoke(null, sample, -1L, 3L));
            assertEquals(List.of("left", "left"), trace);
            trace.clear();
            assertSame(empty, measure.invoke(null, sample, 1L, 0L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(empty, prefix.invoke(null, sample, -1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(empty, suffix.invoke(null, sample, 4L));
            assertEquals(List.of("left", "left", "right"), trace);
            trace.clear();

            var failure = new IllegalStateException("failed right size");
            var failed = constructor.newInstance(leftCapture, spanOperand(loader, operand, sizeSlot, "right", trace, failure));
            assertSame(leftCapture, prefix.invoke(null, failed, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> measure.invoke(null, failed, 2L, 8L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left", "right"), trace);
        }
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : new int[]{229, 437, 438, 439, 444, 449})
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), Integer.toString(line));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var join = sourceMethod(program, app, fixture, " joinForSplit(");
            var split = sourceMethod(program, app, fixture, " split(");
            var exact = sourceMethod(program, app, fixture, " exactSplit(");
            var head = sourceMethod(program, app, fixture, " splitHead(");
            var tail = sourceMethod(program, app, fixture, " splitTail(");
            var left = sourceMethod(program, app, fixture, " leftInput(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacantInput(").invoke(null);
            var joined = join.invoke(null, left, right);
            var nested = join.invoke(null, joined, right);
            var backing = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow()
                    .state().getFirst().field();
            for (var method : List.of(split, exact)) {
                var seam = method.invoke(null, joined, 2L);
                assertSame(left, head.invoke(null, seam));
                assertSame(right, tail.invoke(null, seam));
                assertNotSame(seam, method.invoke(null, joined, 2L));
                assertSame(joined, head.invoke(null, method.invoke(null, nested, 4L)));
                var zero = method.invoke(null, joined, 0L);
                assertSame(vacant, head.invoke(null, zero));
                assertSame(joined, tail.invoke(null, zero));
                var end = method.invoke(null, joined, 4L);
                assertSame(joined, head.invoke(null, end));
                assertSame(vacant, tail.invoke(null, end));
                var min = method.invoke(null, joined, Long.MIN_VALUE);
                assertSame(joined, head.invoke(null, min));
                assertSame(joined, tail.invoke(null, min));
                var off = method.invoke(null, joined, 1L);
                var again = method.invoke(null, joined, 1L);
                for (var project : List.of(head, tail)) {
                    var partial = project.invoke(null, off);
                    assertEquals(left.getClass(), partial.getClass());
                    assertNotSame(fieldValue(left, backing), fieldValue(partial, backing));
                    assertNotSame(fieldValue(right, backing), fieldValue(partial, backing));
                    assertNotSame(fieldValue(partial, backing), fieldValue(project.invoke(null, again), backing));
                }
            }
            var empty = split.invoke(null, vacant, 2L);
            assertSame(vacant, head.invoke(null, empty));
            assertSame(vacant, tail.invoke(null, empty));
            assertSame(left, tail.invoke(null, split.invoke(null, left, 0L)));

            var joinedType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var capture = privateClass(program, joinedType.state().getFirst().type());
            var constructor = privateClass(program, joinedType.type()).getDeclaredConstructor(capture, capture);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var sizeSlot = app.fixedTuple().size();
            var leftProbe = spanOperand(loader, capture, sizeSlot, "left", calls, null);
            var failure = new IllegalStateException("unexpected size read");
            var rightProbe = spanOperand(loader, capture, sizeSlot, "right", calls, failure);
            var probedSeam = split.invoke(null, constructor.newInstance(leftProbe, rightProbe), 2L);
            assertSame(leftProbe, head.invoke(null, probedSeam));
            assertSame(rightProbe, tail.invoke(null, probedSeam));
            assertEquals(List.of("left"), calls);
            calls.clear();
            var failed = constructor.newInstance(spanOperand(loader, capture, sizeSlot, "left", calls, failure), rightProbe);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> split.invoke(null, failed, 2L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left"), calls);
        }
    }

    @Test void joinedSplitProofRejectsMutableEscapesFromEitherPosition() throws Exception {
        RejectionBatch.reject(temp.resolve("joined-split-escapes"), List.of(
                """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[] head(Integer[][2] pair) => pair[0];
                void unused([Integer+] a, Integer[] b) {
                    variable Integer[] escaped = head(split(a.append(b),4));
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[] tail(Integer[][2] pair) => pair[1];
                void unused([Integer+] a, Integer[] b) {
                    variable Integer[] escaped = tail(split(a.append(b),0));
                    print(escaped.size);
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t229\t"));
        assertTrue(sourceMap.contains("/Empty.ceylon\t262\t"));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var splitOwner = app.objects().stream().filter(o -> o.type().binding().equals("$splitSequence")).findFirst().orElseThrow();
            var split = sourceMethod(program, app, fixture, " split(");
            var exact = sourceMethod(program, app, fixture, " splitExact(");
            var xs = sourceMethod(program, app, fixture, " input(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyInput(").invoke(null);
            var splitEmpty = sourceMethod(program, app, fixture, " splitEmpty(");
            var atMid = split.invoke(null, xs, 2L);
            var position = atMid.getClass().getDeclaredMethod(app.fixedTuple().index(), long.class);
            position.setAccessible(true);
            var backing = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow()
                    .state().getFirst().field();
            for (var method : List.of(split, exact)) {
                for (long bound : new long[]{-5L, 0L}) {
                    var pair = method.invoke(null, xs, bound);
                    assertSame(empty, position.invoke(pair, 0L));
                    assertSame(xs, position.invoke(pair, 1L));
                }
                for (long bound : new long[]{4L, 12L, Long.MAX_VALUE}) {
                    var pair = method.invoke(null, xs, bound);
                    assertSame(xs, position.invoke(pair, 0L));
                    assertSame(empty, position.invoke(pair, 1L));
                }
                var min = method.invoke(null, xs, Long.MIN_VALUE);
                assertSame(xs, position.invoke(min, 0L));
                assertSame(xs, position.invoke(min, 1L));
                var second = method.invoke(null, xs, 2L);
                assertNotSame(atMid, second);
                for (long slot : new long[]{0L, 1L}) {
                    var half = position.invoke(atMid, slot);
                    assertEquals(xs.getClass(), half.getClass());
                    assertNotSame(fieldValue(xs, backing), fieldValue(half, backing));
                    assertNotSame(fieldValue(half, backing), fieldValue(position.invoke(second, slot), backing));
                }
            }
            for (var pair : List.of(split.invoke(null, empty, Long.MIN_VALUE), splitEmpty.invoke(null, Long.MAX_VALUE))) {
                assertSame(empty, position.invoke(pair, 0L));
                assertSame(empty, position.invoke(pair, 1L));
            }

            var trace = new ArrayList<Long>();
            var failure = new IllegalStateException("prefix failed");
            var failPrefix = new java.util.concurrent.atomic.AtomicBoolean();
            var splitInterface = privateClass(program, splitOwner.type());
            var lookup = MethodHandles.privateLookupIn(splitInterface, MethodHandles.lookup());
            var splitSlot = splitOwner.members().getFirst().binding();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{splitInterface},
                    (receiver, method, args) -> {
                        if (method.getName().equals(splitSlot))
                            return lookup.unreflectSpecial(method, splitInterface).bindTo(receiver).invokeWithArguments(args);
                        trace.add((Long) args[0]);
                        if (failPrefix.get() && trace.size() == 1) throw failure;
                        return empty;
                    });
            var computed = split.invoke(null, proxy, 2L);
            assertEquals(List.of(1L, 2L), trace);
            assertSame(empty, position.invoke(computed, 0L));
            assertSame(empty, position.invoke(computed, 1L));
            trace.clear();
            failPrefix.set(true);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> split.invoke(null, proxy, 2L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of(1L), trace);
        }
    }

    @Test void ordinarySequenceSplitRejectsUnsupportedReceiversAndMethodValues() throws Exception {
        RejectionBatch.reject(temp.resolve("split-boundaries"), List.of(
                "void unused(List<Integer> items) { items.slice(0); }",
                "void unused(Integer[] items) { value retained = items.slice; }",
                "void unused() { [\"a\",\"b\"].slice(0); }",
                "void unused() { [\"a\",*{1,2}.sequence()].slice(1); }",
                "void unused(Integer[] items) { items.reversed.slice(0); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(source), new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var boxes = sourceMethod(program, app, fixture, " boxes(");
            var relay = sourceMethod(program, app, fixture, " relay(");
            var head = sourceMethod(program, app, fixture, " head(");
            var atZero = sourceMethod(program, app, fixture, " atZero(");
            var tail = sourceMethod(program, app, fixture, " tail(");
            var ordinary = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var nested = sourceMethod(program, app, fixture, " nested(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyPosition(").invoke(null);
            for (var operands : List.of(List.of(ordinary, nested), List.of(nested, empty), List.of(empty, ordinary))) {
                var pair = boxes.invoke(null, operands.getFirst(), operands.getLast());
                assertSame(pair, relay.invoke(null, pair));
                assertSame(operands.getFirst(), head.invoke(null, pair));
                assertSame(operands.getFirst(), atZero.invoke(null, pair));
                assertSame(operands.getLast(), tail.invoke(null, pair));
            }
            var nullableInput = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var nullablePair = sourceMethod(program, app, fixture, " nullablePair(").invoke(null, nullableInput);
            assertSame(nullableInput, head.invoke(null, nullablePair));
            assertSame(empty, tail.invoke(null, nullablePair));

            var sequence = boxes.getParameterTypes()[0];
            var inaccessible = Proxy.newProxyInstance(loader, new Class<?>[]{sequence},
                    (proxy, method, args) -> { throw new AssertionError(method); });
            var pair = boxes.invoke(null, inaccessible, inaccessible);
            assertSame(inaccessible, head.invoke(null, pair));
            assertSame(inaccessible, tail.invoke(null, pair));

            var trace = new ArrayList<String>();
            var size = app.fixedTuple().size();
            var left = spanOperand(loader, sequence, size, "left", trace, null);
            var right = spanOperand(loader, sequence, size, "right", trace, null);
            var ordered = sourceMethod(program, app, fixture, " orderedPair(");
            assertSame(right, tail.invoke(null, ordered.invoke(null, left, right)));
            assertEquals(List.of("left", "right"), trace);
            trace.clear();
            var failure = new IllegalStateException("first expression");
            var failing = spanOperand(loader, sequence, size, "failing", trace, failure);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> ordered.invoke(null, failing, right));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("failing"), trace);
        }
    }

    @Test void sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("pair-uses"), List.of(
                "void unused(Integer[][2] pair, Integer i) { value picked = pair[i]; }",
                "void unused(Integer[02] scalars) { print(scalars.first); }",
                "void unused(Integer[][2] pair) { for (xs in pair) { print(xs.size); } }",
                "void unused(Integer[] xs) { variable Integer[][2] pair = [xs,[]]; print(pair.first.size); }",
                "void unused(Integer[] xs) { value pair = [xs,[]]; value copy = [xs,*pair]; print(copy); }",
                "void unused(Integer[] left, Integer?[] right) { value pair = [left,right]; print(pair[0].size); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().toLowerCase(Locale.ROOT).contains("tuple"));
        RejectionBatch.reject(temp.resolve("pair-join-escape"), List.of(
                """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                Integer[] second(Integer[][2] pair) => pair[1];
                Integer[] relay(Integer[] xs) => xs;
                void unused([Integer+] left, Integer[] right) {
                    variable Integer[] escaped = relay(second(boxes([],left.append(right))));
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                Integer[] head(Integer[][2] pair) => pair.first;
                void unused([Integer+] left, Integer[] right) {
                    variable Integer[] escaped = head(boxes(left.append(right),[]));
                    print(escaped.size);
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
    }

    @Test void joinedSequenceProofRejectsUnknownOwnersAndOperations() throws Exception {
        RejectionBatch.reject(temp.resolve("join-uses"), List.of(
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.prepend(y);
                [Integer+] unused(Integer[] y) => wider([1,2], y);
                """,
                """
                [Integer+] made(Integer[] y) => {1,2}.sequence().append(y);
                Integer[](Integer) retain(Integer[] values) => values.spanFrom;
                Integer[](Integer) unused(Integer[] y) => retain(made(y));
                """,
                "void unused(Integer[] y) { [1,2].prepend(y); }",
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.prepend(y);
                [Integer+] unused([Integer+] x) => wider(x, [1,2]);
                """,
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y)[1..2][0...];",
                "Integer[](Integer) unused([Integer+] x, Integer[] y) => x.append(y).spanTo;",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.append(y).span;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[1..2]);",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[3..0].reversed);",
                """
                Integer[] cut(Integer[] xs) => xs.span(3,0);
                Integer[] reverse(Integer[] xs) => xs.reversed;
                Array<Integer> copy(Integer[] xs) => Array(xs);
                Array<Integer> unused([Integer+] x, Integer[] y) {
                    value result = cut(x.append(y));
                    copy(result.sublist(0,1));
                    return copy(reverse(result));
                }
                """,
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y)[1..2].append(y);",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.prepend(y).measure;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[3:9223372036854775807].reversed);",
                """
                void unused([Integer+] x, Integer[] y) {
                    variable Integer[] saved = x.append(y)[...1];
                    print(saved.size);
                }
                """,
                "void unused([Integer+] x, Integer[] y) { value retained = x.append(y).slice; }",
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y).reversed[0..1];",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.append(y).sublist;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y).reversed.reversed);",
                """
                Integer[] reverse(Integer[] items) => items.reversed;
                Array<Integer> copy(Integer[] items) => Array(items);
                Array<Integer> unused([Integer+] x, Integer[] y) {
                    value joined = x.append(y);
                    value view = reverse(joined);
                    copy(view);
                    return copy(reverse(view));
                }
                """,
                """
                void unused([Integer+] x, Integer[] y) {
                    variable Integer[] saved = x.append(y).sublist(0,1);
                    print(saved.size);
                }
                """,
                "Integer[](Integer[]) unused([Integer+] x) => x.append<Integer>;",
                "[Integer?+] unused([Integer+] x, Integer?[] y) => x.append(y);"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && (d.message().contains("joined sequence requires") || d.message().contains("fixed Tuple requires")
                    || d.message().contains("matching Integer") || d.message().contains("admitted receiver")));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var slots = app.fixedTuple();
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var converted = sourceMethod(program, app, fixture, " converted(").invoke(null);
            var closed = sourceMethod(program, app, fixture, " tag(").invoke(null);
            var addTagged = sourceMethod(program, app, fixture, " addTagged(");
            var addWidened = sourceMethod(program, app, fixture, " addWidened(");
            var owner = closed.getClass();
            var prefix = owner.getDeclaredField("prefix");
            var nullable = owner.getDeclaredField("nullable");
            var terminal = owner.getDeclaredField("terminal");
            for (var field : List.of(prefix, nullable, terminal)) field.setAccessible(true);
            assertSame(ordinary, addWidened.invoke(null, ordinary, empty));
            var copied = addWidened.invoke(null, converted, empty);
            assertNotSame(converted, copied);
            assertSame(converted.getClass(), copied.getClass());
            assertNotSame(prefix.get(converted), prefix.get(copied));
            assertArrayEquals((Object[]) prefix.get(converted), (Object[]) prefix.get(copied));
            assertSame(empty, terminal.get(copied));

            var joinedOwner = sourceMethod(program, app, fixture, " joined(").invoke(null).getClass();
            for (var marker : List.of(" openOrdinary(", " openJoined(")) {
                var open = sourceMethod(program, app, fixture, marker).invoke(null);
                var joined = addTagged.invoke(null, open, ordinary);
                assertNotSame(open, joined);
                assertSame(prefix.get(open), prefix.get(joined));
                assertSame(nullable.get(open), nullable.get(joined));
                assertSame(joinedOwner, terminal.get(joined).getClass());
                var keepTerminal = addTagged.invoke(null, open, empty);
                assertNotSame(open, keepTerminal);
                assertSame(prefix.get(open), prefix.get(keepTerminal));
                assertSame(terminal.get(open), terminal.get(keepTerminal));
            }

            var open = empty.getClass().getDeclaredMethod(slots.open());
            open.setAccessible(true);
            var emptyIterator = open.invoke(empty);
            var next = emptyIterator.getClass().getDeclaredMethod(slots.next());
            next.setAccessible(true);
            var finished = next.invoke(emptyIterator);
            var element = ((Object[]) prefix.get(converted))[0];
            var events = new ArrayList<String>();
            var calls = new int[1];
            var iterator = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{open.getReturnType()},
                    (proxy, method, args) -> {
                        assertEquals(slots.next(), method.getName());
                        events.add("pull");
                        return switch (calls[0]++) {
                            case 0 -> element;
                            case 1 -> null;
                            case 2 -> finished;
                            default -> throw new AssertionError("post-Finished pull");
                        };
                    });
            var sequence = terminal.getType();
            var values = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                if (method.getName().equals(slots.size())) { events.add("size"); return 2L; }
                if (method.getName().equals(slots.open())) { events.add("open"); return iterator; }
                throw new AssertionError(method.getName());
            });
            var result = addTagged.invoke(null, closed, values);
            assertEquals(List.of("size", "open", "pull", "pull", "pull"), events);
            var items = (Object[]) prefix.get(result);
            assertSame(((Object[]) prefix.get(closed))[0], items[0]);
            assertSame(element, items[1]);
            assertNull(items[2]);
            assertArrayEquals(new boolean[]{false, true, true}, (boolean[]) nullable.get(result));
            assertSame(empty, terminal.get(result));
            assertEquals(1, ((Object[]) prefix.get(closed)).length);

            for (long count : new long[]{(long) Integer.MAX_VALUE + 1, Integer.MAX_VALUE}) {
                events.clear();
                var huge = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                    events.add(method.getName());
                    assertEquals(slots.size(), method.getName());
                    return count;
                });
                var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> addTagged.invoke(null, closed, huge));
                if (count > Integer.MAX_VALUE) {
                    assertEquals("ceylon.language.OverflowException", failure.getCause().getClass().getName());
                    assertEquals(count + " cannot be safely converted into a 32-bit integer", failure.getCause().getMessage());
                } else assertInstanceOf(NegativeArraySizeException.class, failure.getCause());
                assertEquals(List.of(slots.size()), events);
            }

            var capability = loader.loadClass(program.getName() + "$" + slots.append().capability().binding());
            var newTerminal = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(slots.size(), method.getName());
                events.add("new size");
                return 2L;
            });
            var oldTerminal = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{capability}, (proxy, method, args) -> {
                if (method.getName().equals(slots.size())) { events.add("old size"); return 1L; }
                if (method.getName().equals(slots.emptyRead())) { events.add("empty"); return false; }
                assertEquals(slots.append().binding(), method.getName());
                assertSame(values, args[0]);
                assertEquals(true, args[1]);
                events.add("append");
                return newTerminal;
            });
            var constructor = owner.getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            events.clear();
            var virtual = constructor.newInstance(prefix.get(closed), nullable.get(closed), oldTerminal);
            assertEquals(List.of("old size"), events);
            events.clear();
            var delegated = addTagged.invoke(null, virtual, values);
            assertEquals(List.of("empty", "append", "new size"), events);
            assertSame(prefix.get(virtual), prefix.get(delegated));
            assertSame(newTerminal, terminal.get(delegated));
        }
    }

    @Test void nativeTupleAppendRejectsUnprovedTerminalsAndEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-append-uses"), List.of(
                "void unused(String[] xs, Integer[] ys) { [\"tag\", *xs].append(ys); }",
                """
                [String,Integer*] packed([Integer+] xs) => ["tag", *xs.reversed];
                void unused([Integer+] xs, Integer[] ys) { packed(xs).append(ys); }
                """,
                """
                [String,Integer*] packed() => ["tag", *(1..3)[0..1]];
                void unused(Integer[] ys) { packed().append(ys); }
                """,
                """
                [String,Integer*] packed(Integer[] xs) => ["tag", *xs];
                void unused([Integer+] xs, Integer[] ys) { packed(xs.reversed).append(ys); }
                """,
                """
                [String,Integer*] packed(Integer[] xs) => xs.withLeading("tag");
                void unused([Integer+] xs, Integer[] ys) { packed(xs.reversed).append(ys); }
                """,
                "void unused(Integer[] xs) { value retained = [1,2].append<Integer>; }",
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.append(y);
                void unused([Integer+] xs) { wider(xs, [1,2]); }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && (d.message().contains("Tuple append requires") || d.message().contains("fixed Tuple requires")));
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
        var ir = new ScalarIr.Application[1];
        var output = temp.resolve("tuple-conversion");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("3\nnull\npoint\nnull\npoint\n1\n2\n", run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t84\t"), sourceMap);
        assertTrue(sourceMap.contains("/ArraySequence.ceylon\t57\t"), sourceMap);
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var pointFactory = sourceMethod(program, app, fixture, " point(");
            var left = pointFactory.invoke(null);
            var right = pointFactory.invoke(null);
            var snapshot = sourceMethod(program, app, fixture, " snapshot(").invoke(null, left, right);
            var convert = sourceMethod(program, app, fixture, " convert(");
            var converted = convert.invoke(null, snapshot);
            var prefix = converted.getClass().getDeclaredField("prefix");
            var terminal = converted.getClass().getDeclaredField("terminal");
            prefix.setAccessible(true);
            terminal.setAccessible(true);
            var backing = snapshot.getClass().getDeclaredFields()[0];
            backing.setAccessible(true);
            var storage = backing.get(snapshot).getClass().getDeclaredField("elements");
            storage.setAccessible(true);
            assertSame(storage.get(backing.get(snapshot)), prefix.get(converted));
            assertNotSame(converted, convert.invoke(null, snapshot));
            assertSame(converted, convert.invoke(null, converted));
            assertSame(empty, terminal.get(converted));

            var reversed = sourceMethod(program, app, fixture, " reverse(").invoke(null, snapshot);
            var copy = convert.invoke(null, reversed);
            assertNotSame(prefix.get(converted), prefix.get(copy));
            assertArrayEquals(new Object[]{right, null, left}, (Object[]) prefix.get(copy));
            assertSame(right, sourceMethod(program, app, fixture, " first(").invoke(null, copy));
            var tail = sourceMethod(program, app, fixture, " skip(").invoke(null, copy);
            assertArrayEquals(new Object[]{null, left}, (Object[]) prefix.get(tail));
            assertSame(empty, terminal.get(tail));
            assertSame(tail, convert.invoke(null, tail));
            var packed = sourceMethod(program, app, fixture, " repack(").invoke(null, copy);
            assertArrayEquals(new Object[]{"tag", null, left}, (Object[]) prefix.get(packed));
            assertSame(empty, terminal.get(packed));
            var fixed = sourceMethod(program, app, fixture, " fixed(").invoke(null);
            assertSame(fixed, sourceMethod(program, app, fixture, " convertFixed(").invoke(null, fixed));

            var range = sourceMethod(program, app, fixture, " fromRange(");
            var open = sourceMethod(program, app, fixture, " fromOpen(");
            var read = sourceMethod(program, app, fixture, " read(");
            var values = range.invoke(null, Long.MAX_VALUE, 2L);
            assertEquals(Long.MAX_VALUE, read.invoke(null, values, 0L));
            assertEquals(Long.MIN_VALUE, read.invoke(null, values, 1L));
            var closed = open.invoke(null, 5L, 2L);
            assertSame(empty, terminal.get(closed));
            assertEquals(5L, read.invoke(null, closed, 1L));
            assertEquals(6L, read.invoke(null, closed, 2L));
            assertSame(closed, sourceMethod(program, app, fixture, " convertIntegers(").invoke(null, closed));
            assertEquals("ceylon.language.OverflowException", assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> open.invoke(null, Long.MAX_VALUE, 2L)).getCause().getClass().getName());
            var oversized = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> range.invoke(null, 0L, 4294967296L)).getCause();
            assertEquals("ceylon.language.OverflowException", oversized.getClass().getName());
            assertEquals("4294967296 cannot be safely converted into a 32-bit integer", oversized.getMessage());
            var narrowed = open.invoke(null, 0L, 4294967296L);
            assertSame(empty, terminal.get(narrowed));
            assertEquals(-1L, read.invoke(null, narrowed, 0L));
            assertEquals(1, ((Object[]) prefix.get(narrowed)).length);
            assertInstanceOf(ArrayIndexOutOfBoundsException.class,
                    assertThrows(java.lang.reflect.InvocationTargetException.class,
                            () -> open.invoke(null, 0L, 4294967295L)).getCause());

            var slots = app.fixedTuple();
            var owner = snapshot.getClass().getInterfaces()[0];
            var lookup = java.lang.invoke.MethodHandles.privateLookupIn(owner, java.lang.invoke.MethodHandles.lookup());
            var iteratorType = owner.getMethod(slots.open()).getReturnType();
            var trace = new ArrayList<String>();
            var valuesToCopy = Arrays.asList(left, null);
            for (int size : List.of(2, 0)) {
                trace.clear();
                var iterator = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iteratorType},
                        (proxy, method, args) -> {
                            assertEquals(slots.next(), method.getName());
                            trace.add("pull");
                            return valuesToCopy.get(trace.size() - 3);
                        });
                var source = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{owner},
                        (proxy, method, args) -> {
                            if (method.getName().equals(slots.conversion()))
                                return lookup.unreflectSpecial(method, owner).bindTo(proxy).invokeWithArguments();
                            if (method.getName().equals(slots.admitsNull())) return true;
                            if (method.getName().equals(slots.size())) {
                                trace.add("size");
                                return (long) size;
                            }
                            assertEquals(slots.open(), method.getName());
                            trace.add("open");
                            return iterator;
                        });
                if (size == 0) {
                    var assertion = assertThrows(java.lang.reflect.InvocationTargetException.class,
                            () -> convert.invoke(null, source)).getCause();
                    assertEquals("ceylon.language.AssertionError", assertion.getClass().getName());
                    assertEquals("array must not be empty", assertion.getMessage());
                    assertEquals(List.of("size", "open"), trace);
                } else {
                    assertArrayEquals(valuesToCopy.toArray(), (Object[]) prefix.get(convert.invoke(null, source)));
                    assertEquals(List.of("size", "open", "pull", "pull"), trace);
                }
            }
        }
    }

    @Test void tupleConversionOnlyDemandAndBoundedUses() throws Exception {
        var output = temp.resolve("conversion-only");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", """
                shared void run() { value converted = {7,8}.sequence().tuple(); print(converted.first); }
                """)), new JvmCompileOptions(new EntryPoint("", "run"), output));
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        assertTrue(Files.isRegularFile(output.resolve("classes/org/eclipse/ceylon/fenix/generated/Program$$fixedTuple.class")));
        RejectionBatch.reject(temp.resolve("tuple-conversion-uses"), List.of(
                "void unused([Integer+] items){value retained=items.tuple;}",
                "void unused([Integer,Integer] items){value retained=items.tuple;}",
                "void unused(Integer[] items){value converted=items.tuple();}",
                "void unused(){value converted=(1..2).tuple();}",
                "Integer[] saved([Integer+] items)=>items.tuple().rest; "
                        + "void unused(){value xs={1,2,3}.sequence(); print(xs[1..2].size); print(saved(xs)[1..2].size);}",
                "Integer[] keep(Integer[] items)=>items; "
                        + "void unused(){value xs={1,2,3}.sequence(); print(xs.exceptLast.size); "
                        + "print(keep(xs.tuple().rest).exceptLast.size);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && (d.message().contains("Tuple requires")
                || d.message().contains("Tuple conversion requires") || d.message().contains("integer Range")));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tuple-traversal")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var app = ir[0];
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("9\nnull\n4\n", run.output());
        try (var loader = new URLClassLoader(new java.net.URL[] {
                temp.resolve("tuple-traversal/classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(CeylonJvmCompiler.MAIN_CLASS);
            var pair = sourceMethod(program, app, fixture, " make(").invoke(null);
            var tail = sourceMethod(program, app, fixture, " tail(").invoke(null, pair);
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTail(").invoke(null, tail));
            var open = sourceMethod(program, app, fixture, " open(");
            var first = open.invoke(null, pair);
            var second = open.invoke(null, pair);
            assertNotSame(first, second);
            var next = first.getClass().getDeclaredMethod(app.fixedTuple().next());
            next.setAccessible(true);
            assertSame(next.invoke(first), next.invoke(second));
            assertNull(next.invoke(first));
            var emptyCursor = sourceMethod(program, app, fixture, " emptyCursor(").invoke(null);
            var pullEmpty = emptyCursor.getClass().getDeclaredMethod(app.fixedTuple().next());
            pullEmpty.setAccessible(true);
            var finished = pullEmpty.invoke(emptyCursor);
            assertSame(finished, next.invoke(first));
            assertNull(next.invoke(second));
            assertSame(finished, next.invoke(second));
            assertSame(finished, next.invoke(first));
        }
    }

    @Test void indexLiteralsRetainBackendRangeDiagnostics() throws Exception {
        RejectionBatch.reject(temp.resolve("literal-overflow"), List.of(
                "Integer? unused(Integer[] xs)=>xs[9223372036854775808];",
                "Integer? unused(Integer[] xs)=>xs[-9223372036854775809];",
                "Integer? unused(Integer[] xs)=>xs[#1_0000_0000_0000_0000];"
        ), d -> d.origin() == Diagnostic.Origin.CODEGEN && d.message().contains("Integer literal exceeds JVM 64-bit range"));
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        assertTrue(Files.readString(output.resolve("source-map.tsv"))
                .contains("language/runtime/ceylon/language/Tuple.java\t352\t5"));
        assertFalse(Files.readString(output.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java")).contains("$tupleSpan("));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " input(").invoke(null);
            var nullable = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var measuredNullable = sourceMethod(program, app, fixture, " nullableMeasure(").invoke(null, nullable);
            assertArrayEquals(new boolean[]{true, false}, (boolean[]) fieldValue(measuredNullable, "nullable"));
            for (var marker : List.of(" bracket(", " direct(")) {
                var method = sourceMethod(program, app, fixture, marker);
                var full = method.invoke(null, input, -1L, Long.MIN_VALUE);
                assertNotSame(input, full);
                assertSame(input.getClass(), full.getClass());
                assertSame(vacant, fieldValue(full, "terminal"));
                assertNotSame(fieldValue(input, "prefix"), fieldValue(full, "prefix"));
                assertNotSame(fieldValue(input, "nullable"), fieldValue(full, "nullable"));
                assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(full, "prefix"));
                assertSame(vacant, method.invoke(null, input, 1L, 0L));
                assertSame(vacant, method.invoke(null, input, Long.MAX_VALUE, 2L));
            }

            var slots = app.fixedTuple();
            var sequence = privateClass(program, slots.sequential());
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var failMeasure = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size failed");
            var measureFailure = new IllegalStateException("terminal measure failed");
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                if (slots.size().equals(method.getName())) {
                    calls.add("size");
                    if (failSize.get()) throw sizeFailure;
                    return 0L;
                }
                assertEquals(slots.terminalMeasure(), method.getName());
                assertArrayEquals(new Object[]{0L, 0L}, args);
                calls.add("measure");
                if (failMeasure.get()) throw measureFailure;
                return vacant;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), terminal);
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            calls.clear();
            bracket.invoke(null, probed, 0L, 2L);
            assertEquals(List.of("size"), calls);
            calls.clear();
            var boundary = bracket.invoke(null, probed, 1L, 2L);
            assertEquals(List.of("size", "measure"), calls);
            assertSame(vacant, fieldValue(boundary, "terminal"));
            calls.clear();
            failMeasure.set(true);
            var terminalFailed = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 0L, 3L));
            assertSame(measureFailure, terminalFailed.getCause());
            assertEquals(List.of("size", "measure"), calls);
            calls.clear();
            failSize.set(true);
            var zeroLength = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, Long.MAX_VALUE, 0L));
            assertSame(sizeFailure, zeroLength.getCause());
            assertEquals(List.of("size"), calls);
        }
    }

    @Test void closedTupleMeasureRejectsUnprovedOwnersAndMutableResults() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-measure-boundaries"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0:1]; }",
                "Integer[] unused() { value tail = {2,3}.sequence().reversed; return [1,*tail].measure(0,1); }",
                "String[] unused(String[] tail) => [\"head\",*tail].measure(0,1);",
                "void unused() { value xs = [1,2]; value retained = xs.measure; }",
                "void unused() { variable Integer[] xs = [1,2][0:1]; print(xs.size); }",
                "Integer[][2] unused() { value xs = [1,2][0:1]; return xs.slice(0); }",
                "Integer unused() { value xs = [1,*{2,3}.sequence()][1:2]; return [1,*xs].size; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
        RejectionBatch.reject(temp.resolve("tuple-measure-static-result"), List.of(
                "[Integer+] unused([Integer,Integer+] xs, Integer length) => xs[0:length];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : new int[]{402, 472, 484})
            assertTrue(map.contains("language/runtime/ceylon/language/Tuple.java\t" + line + "\t5"));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " tagged(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var slots = app.fixedTuple();
            var sequence = privateClass(program, slots.sequential());
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size was read");
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(slots.size(), method.getName());
                calls.add(method.getName());
                if (failSize.get()) throw sizeFailure;
                return 0L;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), terminal);
            calls.clear();
            failSize.set(true);
            for (var marker : List.of(" prefixBracket(", " prefixMethod(")) {
                var prefix = sourceMethod(program, app, fixture, marker);
                assertSame(vacant, prefix.invoke(null, probed, Long.MIN_VALUE));
                assertTrue(calls.isEmpty());
                var failed = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> prefix.invoke(null, probed, 1L));
                assertSame(sizeFailure, failed.getCause());
                assertEquals(List.of(slots.size()), calls);
                calls.clear();
            }
            failSize.set(false);
            for (var marker : List.of(" suffixBracket(", " suffixMethod(")) {
                var suffix = sourceMethod(program, app, fixture, marker);
                assertSame(vacant, suffix.invoke(null, probed, 2147483648L));
                assertEquals(List.of(slots.size()), calls);
                calls.clear();
                var failed = assertThrows(java.lang.reflect.InvocationTargetException.class,
                        () -> suffix.invoke(null, probed, -2147483649L)).getCause();
                assertEquals("ceylon.language.OverflowException", failed.getClass().getName());
                assertEquals("-2147483649 cannot be safely converted into a 32-bit integer", failed.getMessage());
                assertEquals(List.of(slots.size()), calls);
                calls.clear();
            }
            var zero = sourceMethod(program, app, fixture, " zeroSuffix(").invoke(null, input);
            assertSame(input.getClass(), zero.getClass());
            assertNotSame(input, zero);
            assertNotSame(fieldValue(input, "prefix"), fieldValue(zero, "prefix"));
            assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(zero, "prefix"));
        }
    }

    @Test void directionalTupleSpansRejectUnprovedOwnersAndInventedPositions() throws Exception {
        RejectionBatch.reject(temp.resolve("directional-tuple-owners"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0...]; }",
                "Integer[] unused() { value tail = {2,3}.sequence().reversed; return [1,*tail].spanTo(1); }",
                "void unused() { value xs = [1,2]; value retained = xs.spanFrom; }",
                "void unused() { variable Integer[] saved = [1,2].spanFrom(0); print(saved.size); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
        RejectionBatch.reject(temp.resolve("directional-tuple-positions"), List.of(
                "String unused([String,Integer,Integer] xs) => xs[1...].first;",
                "[Integer,Integer] unused([String,Integer,Integer] xs) => xs.spanFrom(1);",
                "[Integer,Integer] unused([String,Integer,Integer] xs, Integer cut) => xs[cut...];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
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
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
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
        assertTrue(Files.readString(output.resolve("source-map.tsv"))
                .contains("language/runtime/ceylon/language/Tuple.java\t402\t5"));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " input(").invoke(null);
            var nullableInput = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            for (var method : List.of(sourceMethod(program, app, fixture, " bracket("),
                    sourceMethod(program, app, fixture, " direct("))) {
                var full = method.invoke(null, input, 0L, Long.MAX_VALUE);
                assertNotSame(input, full);
                assertSame(input.getClass(), full.getClass());
                assertNotSame(fieldValue(input, "prefix"), fieldValue(full, "prefix"));
                assertNotSame(fieldValue(input, "nullable"), fieldValue(full, "nullable"));
                assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(full, "prefix"));
                assertSame(vacant, fieldValue(full, "terminal"));
                assertSame(vacant, method.invoke(null, input, 7L, 9L));
                assertSame(vacant, method.invoke(null, input, -2L, Long.MIN_VALUE));
            }
            var reversed = sourceMethod(program, app, fixture, " nullableSpan(").invoke(null, nullableInput);
            assertArrayEquals(new boolean[]{true, false, false}, (boolean[]) fieldValue(nullableInput, "nullable"));
            assertArrayEquals(new boolean[]{false, false, true}, (boolean[]) fieldValue(reversed, "nullable"));

            // Inject a terminal that exposes the ordering of the native guards.
            var slots = app.fixedTuple();
            var sequence = privateClass(program, slots.sequential());
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size was read");
            var probe = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(slots.size(), method.getName());
                calls.add(method.getName());
                if (failSize.get()) throw sizeFailure;
                return 0L;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), probe);
            calls.clear();
            failSize.set(true);
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 2147483648L, 0L)).getCause();
            assertEquals("ceylon.language.OverflowException", overflow.getClass().getName());
            assertEquals("2147483648 cannot be safely converted into a 32-bit integer", overflow.getMessage());
            assertTrue(calls.isEmpty());
            var sized = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 0L, 2147483648L)).getCause();
            assertSame(sizeFailure, sized);
            assertEquals(List.of(slots.size()), calls);
        }
    }

    @Test void closedTupleSpanRejectsOpenTerminalsAndUnsupportedEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("native-tuple-span-uses"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0..1]; }",
                "String[] unused(String[] tail) => [\"head\",*tail].span(0,1);",
                "Integer[] unused() { value tail = {2,3,4}.sequence().rest; return [1,*tail].span(0,1); }",
                "void unused() { value xs = [1,2]; value retained = xs.span; }",
                "void unused() { variable Integer[] xs = [1,2][0..1]; print(xs.size); }",
                "void unused() { value pair = [{1}.sequence(),[]]; value sliced = pair[0..1]; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
    }

    @Test void sliceRejectionsAreLocatedAndPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("unsupported-slices"), List.of(
                "Array<Integer> unused(Array<Integer> xs) => xs[1...];",
                "Array<Integer> unused(Array<Integer> xs) => xs[0..1];",
                "Array<Integer> unused(Array<Integer> xs) => xs[0:1];",
                "Array<Integer> unused(Array<Integer> xs) => xs.spanTo(1);",
                "Array<Integer> unused(Array<Integer> xs) => xs.span(0,1);",
                "Array<Integer> unused(Array<Integer> xs) => xs.measure(0,1);",
                "void unused(Array<Integer> xs) { value slice = xs.spanFrom; }",
                "void unused(Array<Integer> xs) { value slice = xs.span; }",
                "void unused(Array<Integer> xs) { value slice = xs.measure; }",
                "void unused(List<Integer> xs) { for (n in xs.spanTo(1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.spanFrom; for (n in slice(1)) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs.span(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.span; for (n in slice(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs[0:1]) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs.measure(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.measure; for (n in slice(0,1)) { print(n); } }",
                "String unused(String xs) => xs[0..1];",
                "String unused(String xs) => xs[...1];",
                "String unused(String xs) => xs[0:1];",
                "String unused(String xs) => xs.measure(0,1);",
                "void unused(String xs) { value slice = xs.measure; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("wrong-slice-bounds"), List.of(
                "Integer[] unused(Integer[] xs) => xs[false...];",
                "Integer[] unused(Integer[] xs) => xs[...\"end\"];",
                "Integer[] unused(Integer[] xs) => xs[false..1];",
                "Integer[] unused(Integer[] xs) => xs[0..\"end\"];",
                "Integer[] unused(Integer[] xs) => xs[false:1];",
                "Integer[] unused(Integer[] xs) => xs.spanFrom(false);",
                "Integer[] unused(Integer[] xs) => xs.span(0,\"end\");",
                "Integer[] unused(Integer[] xs) { value slice = xs.spanTo; return slice(false); }",
                "Integer[] unused(Integer[] xs) => xs.measure(0,false);",
                "Integer[] unused(Integer[] xs) { value slice = xs.measure; return slice(false,1); }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        RejectionBatch.reject(temp.resolve("wrong-measure-length"), List.of(
                "Integer[] unused(Integer[] xs) => xs[0:\"length\"];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("length must be an integer"));
        RejectionBatch.reject(temp.resolve("assigned-measure"), List.of(
                "void unused(Integer[] xs) { xs[0:1] = []; }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("ranged index assignment"));
        RejectionBatch.reject(temp.resolve("overflowing-slice-bounds"), List.of(
                "Integer[] unused(Integer[] xs) => xs[9223372036854775808...];",
                "Integer[] unused(Integer[] xs) => xs[0..9223372036854775808];",
                "Integer[] unused(Integer[] xs) => xs[...#1_0000_0000_0000_0000];",
                "Integer[] unused(Integer[] xs) => xs[0:9223372036854775808];"
        ), d -> d.origin() == Diagnostic.Origin.CODEGEN && d.message().contains("Integer literal exceeds JVM 64-bit range"));
    }

    @Test void bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls() throws Exception {
        var source = new SourceUnit("measure.ceylon", "", """
            shared void run() {
                Integer[] xs = {4,7,9}.sequence();
                for (n in xs[-1:3]) { print(n); }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("measure")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n", run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("/Sequence.ceylon\t68\t"), map);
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
                    new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("position-" + query.listExpression())));
            var classes = objects.helper.classes(result);
            var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals(query.output(), run.output());
            var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
            assertTrue(map.contains("/List.ceylon\t" + query.listExpression() + "\t"), map);
            assertTrue(map.contains("/ArraySequence.ceylon\t35\t"), map);
            assertEquals(query.listExpression() == 100, map.contains("/Array.ceylon\t95\t"), map);
        }
    }

    @Test void unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("position-receivers"), List.of(
                "Boolean unused(List<Integer> xs) => xs.defines(0);",
                "Integer? unused(List<Integer> xs) => xs.getFromLast(0);",
                "void unused(List<Integer> xs) { value back = xs.getFromLast; print(back(0) else -1); }",
                "Boolean unused(Correspondence<Integer,Integer> xs) => xs.defines(0);",
                "void unused(Correspondence<Integer,Integer> xs) { value defined = xs.defines; print(defined(0)); }",
                "Integer? unused(List<Integer> xs) => xs.lastIndex;",
                "List<Integer> unused(List<Integer> xs) => xs.initial(1);",
                "List<Integer>(Integer) unused(List<Integer> xs) => xs.terminal;",
                "Integer? unused(List<Integer> xs) => xs.firstIndexWhere((Integer n)=>true);",
                "Integer?(Boolean(Integer)) unused(List<Integer> xs) => xs.lastIndexWhere;",
                "{Integer*} unused(List<Integer> xs) => xs.indexesWhere((Integer n)=>true);",
                "List<Integer> unused(List<Integer> xs) => xs.trimLeading((Integer n)=>true);",
                "List<Integer>(Boolean(Integer)) unused(List<Integer> xs) => xs.trimTrailing;",
                "List<Integer> unused(List<Integer> xs) => xs.trim((Integer n)=>true);",
                "Integer[] unused(List<Integer> xs) => xs.sort((Integer x,Integer y)=>x<=>y);",
                "Integer[] unused({Integer*} xs) => xs.sort((Integer x,Integer y)=>x<=>y);",
                "Integer[] unused(Array<Integer> xs) => xs.sort((Integer x,Integer y)=>x<=>y);",
                "Integer[](Comparison(Integer,Integer)) unused(Array<Integer> xs) => xs.sort;",
                "void unused(Array<Integer> xs) { xs.sortInPlace((Integer x,Integer y)=>x<=>y); }",
                "void unused(Array<Integer> xs) { value sort = xs.sortInPlace; sort((Integer x,Integer y)=>x<=>y); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("unowned-index-range"), List.of(
                "{Integer*} unused(Integer size) => {for (index in 0:size) index};"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("An integer Range requires"));
        RejectionBatch.reject(temp.resolve("lazy-slice-receivers"), List.of(
                "{Integer*} unused(Array<Integer> xs) => xs.take(1);",
                "{Integer*}(Integer) unused(Array<Integer> xs) => xs.skip;",
                """
                class Source() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => {1}.iterator();
                }
                {Integer*} unused(Source xs) => xs.take(1);
                """,
                """
                class Source() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => {1}.iterator();
                    shared actual {Integer*} skip(Integer count) => this;
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("unowned-eager-range"), List.of(
                "void unused(Integer end) { for (index in 0..end) { print(index); } }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("literal"));
        RejectionBatch.reject(temp.resolve("unowned-eager-range-else"), List.of(
                "void unused() { for (index in 0..1) { print(index); } else { print(-1); } }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("loop-else"));
        RejectionBatch.reject(temp.resolve("chained-domains"), List.of(
                "Boolean unused(Float middle) => 0.0 <= middle < 1.0;",
                "Boolean unused(String middle) => \"a\" <= middle < \"z\";"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("three exact Integer operands"));
        RejectionBatch.reject(temp.resolve("position-operand-types"), List.of(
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
        RejectionBatch.reject(temp.resolve("chained-operand-types"), List.of(
                "Boolean unused(Boolean condition) => 0 <= condition < 1;"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("must be comparable"));
    }

    @Test void unsupportedSubsequenceUsesPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("subsequence-escapes"), List.of(
                """
                Integer[] relay(Integer[] xs) => xs;
                Integer[] cut(Integer[] xs) => xs.rest;
                Integer invalid(Integer[] xs) => relay(cut(xs)).count((Integer n) => n>0);
                """,
                "Integer(Boolean(Integer)) invalid(Integer[] xs) => xs.rest.count;",
                "Integer invalid(Integer[] xs) => xs.sublist(1,2).count((Integer n) => n>0);",
                "Integer invalid(Integer[] xs) => xs.rest.sublistFrom(0).count((Integer n) => n>0);",
                "Integer[](Integer) invalid(Integer[] xs) => xs.sublistTo;",
                """
                Integer[](Integer,Integer) retainCut(Integer[] xs) => xs.sublist;
                Integer invalid(Integer[] xs) => (retainCut(xs))(0,1).count((Integer n) => n>0);
                """,
                """
                Integer[] keep(Integer[] xs) => xs;
                Integer(Boolean(Integer)) invalid(Integer[] xs) => keep(xs.sublistTo(1)).count;
                """,
                """
                Integer invalid(Integer[] xs) {
                    value tail = xs.rest;
                    if (nonempty tail) { return tail.count((Integer n) => n>0); }
                    return 0;
                }
                """,
                """
                Integer invalid(Integer[] xs) {
                    value tail = xs.rest;
                    if (!is [Integer+] tail) { return 0; }
                    else { return tail.count((Integer n) => n>0); }
                }
                """,
                """
                Integer() invalid(Integer[] xs) {
                    value tail = xs.rest;
                    return () => tail.size;
                }
                """,
                """
                Integer apply(Integer(Integer[]) callback, Integer[] xs) => callback(xs);
                Integer invalid(Integer[] xs) => apply((Integer[] arg) => arg.size, xs.rest);
                """,
                "class Escape(Integer[] xs) { shared Integer[] stored = xs.rest; }",
                "Object invalid(Integer[] xs) => xs.rest;",
                "{Integer*} invalid(Integer[] xs) => xs.rest;",
                """
                Integer[] cut(Integer[] xs) => xs.rest;
                Integer[](Integer[]) invalid() => cut;
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("A sequence view"));
    }

    @Test void unsupportedReverseUsesPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("reverse-escapes"), List.of(
                "Integer bad(Integer[] xs) => xs.reversed.reversed.count((Integer n) => n>0);",
                "Array<String> bad(String[] xs) => Array(xs.reversed);",
                "Array<Integer> bad(Integer[] xs) => Array(xs.rest);",
                "Integer bad(Integer[] xs) => xs.reversed.sequence().count((Integer n) => n>0);",
                "Integer[](Integer, Integer) bad(Integer[] xs) => xs.reversed.sublist;",
                "Integer bad(Integer[] xs) => xs.reversed.rest.count((Integer n) => n>0);",
                "Integer bad(Integer[] xs) => xs.reversed.sublistFrom(0).count((Integer n) => n>0);",
                "{Integer*} bad(Integer[] xs) => xs.reversed;",
                """
                Integer bad({Integer*} xs) => xs.sequence().count((Integer n) => n>0);
                Integer[] allowSort(Integer[] xs) => xs.sort((Integer a, Integer b) => a <=> b);
                Integer invalid(Integer[] xs) => bad(xs.reversed);
                """,
                """
                Integer[] relay(Integer[] xs) => xs;
                Integer bad(Integer[] xs) {
                    value cut = relay(xs.reversed).sublist(0,1);
                    if (!is [Integer+] cut) { return 0; }
                    else { return cut.count((Integer n) => n>0); }
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("A sequence view"));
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
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("reverse-slices")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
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
            [Integer+] requiredOwner() => {3,2}.sequence();
            Integer[] requiredTail([Integer+] xs) => xs.rest;
            void show(Integer?[] xs) {
                for (n in xs) { if (exists n) { print(n); } else { print("null"); } }
            }
            shared void run() {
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
        var ir = new ScalarIr.Application[1];
        var out = temp.resolve("view-sort");
        var result = CeylonJvmCompiler.compile(List.of(source), new JvmCompileOptions(new EntryPoint("", "run"), out),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertTrue(run.output().matches(
                "d\nb\nc\na\nreceiver\nfactory\n(compare\n)+direct result\n1\n2\n3\n"
                + "receiver\nbound\nfactory\n(compare\n)+retained result\n1\n2\n3\nnull\n3\n4\n3\nnull\n4\n"),
                run.output());
        var map = Files.readString(out.resolve("source-map.tsv"));
        for (int line : List.of(146, 153, 154, 155))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Sequence.ceylon:" + line);
        assertTrue(map.contains("/Array.ceylon\t64\t"), "Array constructor");
        assertTrue(map.contains("/Array.ceylon\t272\t"), "Array.sortInPlace declaration");
        assertEquals(1, ir[0].array().listCopies().size());

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(result.mainClass());
            var owner = sourceMethod(program, ir[0], fixture, " makeOwner(").invoke(null);
            var view = sourceMethod(program, ir[0], fixture, " makeView(").invoke(null, owner);
            var read = sourceMethod(program, ir[0], fixture, " itemAt(");
            var before = new Object[4];
            for (int i = 0; i < before.length; i++) before[i] = read.invoke(null, owner, (long) i);
            var sorted = sourceMethod(program, ir[0], fixture, " sorted(").invoke(null, view);
            var positions = List.of(3, 1, 2, 0);
            for (int i = 0; i < before.length; i++)
                assertSame(before[positions.get(i)], read.invoke(null, sorted, (long) i));
            var failing = sourceMethod(program, ir[0], fixture, " failing(");
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> failing.invoke(null, view));
            assertInstanceOf(ArithmeticException.class, failure.getCause());
            for (int i = 0; i < before.length; i++) {
                assertSame(before[i], read.invoke(null, owner, (long) i));
                assertSame(before[before.length - 1 - i], read.invoke(null, view, (long) i));
            }
            var requiredOwner = sourceMethod(program, ir[0], fixture, " requiredOwner(").invoke(null);
            var required = sourceMethod(program, ir[0], fixture, " requiredTail(").invoke(null, requiredOwner);
            var comparator = sourceMethod(program, ir[0], fixture, " factory(").invoke(null);
            // Pass a nonnullable physical view to the erased helper's nullable argument.
            var widened = sourceMethod(program, ir[0], fixture, " redirected(").invoke(null, required, comparator);
            var backing = sorted.getClass().getDeclaredFields()[0];
            backing.setAccessible(true);
            var copy = backing.get(widened);
            var permitsNull = copy.getClass().getDeclaredField("admitsNull");
            permitsNull.setAccessible(true);
            assertFalse(permitsNull.getBoolean(copy), "the actual Sequence owner has nonnullable elements");
        }
    }

    @Test void collectOnlyDemandsTheOriginalListAndCursorBodies() throws Exception {
        var source = new SourceUnit("collect.ceylon", "", """
            Boolean project(Integer n) { print(n); return n==7; }
            shared void run() {
                value projected = Array({4,7}).collect(project);
                print("returned");
            }
            """);
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("collect")),
                app -> { ir[0]=app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\nreturned\n", run.output());
        assertEquals(1, ir[0].array().listCopies().size());
        var indexed = ir[0].objects().stream().filter(o -> o.type().equals(ir[0].array().indexedList())).findFirst().orElseThrow();
        assertTrue(indexed.members().stream().anyMatch(f -> f.location().source().endsWith("/List.ceylon") && f.location().line()==102
                && f.bodyKind()==ScalarIr.BodyKind.IMPLEMENTED));
        assertTrue(ir[0].functions().stream().anyMatch(f -> f.location().source().endsWith("/List.ceylon") && f.location().line()==623));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(103,104,107,108,158,159,160,162,163,164,165,166,629,630,633,637,638,639,640,641,643))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), "List.ceylon line " + line + "\n" + map);
        assertTrue(map.contains("/ArraySequence.ceylon\t25\t"), map);
        assertTrue(map.contains("/Array.ceylon\t95\t"), map);
        assertFalse(map.contains("/List.ceylon\t167\t"), map);
        assertFalse(map.contains("/ArraySequence.ceylon\t95\t"), map);
        assertFalse(map.contains("/Empty.ceylon\t181\t"), map);
        assertFalse(map.contains("/Iterable.ceylon\t936\t"), map);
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
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("view-collect")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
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
        assertSequenceCollectOwners(ir[0], classes);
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
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tail-collect")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("null\n5\n", run.output());
        assertSequenceCollectOwners(ir[0], classes);
        assertFalse(ir[0].objects().stream().anyMatch(owner -> owner.type().binding().equals("$reverse")));
    }

    private void assertSequenceCollectOwners(ScalarIr.Application app, Path classes) throws Exception {
        var sequence = app.objects().stream().filter(owner -> owner.type().binding().equals("$nonemptySequence"))
                .findFirst().orElseThrow();
        assertTrue(sequence.members().stream().anyMatch(member -> member.location().source().endsWith("/Sequence.ceylon")
                && member.location().line() == 158));
        assertTrue(sequence.members().stream().anyMatch(member -> member.location().line() == 270
                && member.location().source().endsWith("/Sequence.ceylon")));
        var list = app.objects().stream().filter(owner -> owner.type().equals(app.array().indexedList()))
                .findFirst().orElseThrow();
        assertTrue(list.members().stream().anyMatch(member -> member.location().line() == 102
                && member.location().source().endsWith("/List.ceylon")));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(167,168,169,170,171,172,174,270,271,275))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Sequence.ceylon line " + line + "\n" + map);
        assertTrue(map.contains("/List.ceylon\t164\t"), map);
        assertTrue(map.contains("/Array.ceylon\t95\t"), map);
    }

    @Test void arrayCollectRejectsWrongCallbacksAndUnverifiedReceiversBeforePublication() throws Exception {
        RejectionBatch.reject(temp.resolve("collect-frontend"), List.of(
                "void unused(Array<Integer> xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Array<Integer> xs) => xs.collect((Integer n) => n.string);",
                "void unused(Integer[] xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Integer[] xs) => xs.collect((Integer n) => n.string);",
                "void unused({Integer+} xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused({Integer*} xs) => xs.collect((Integer n) => n.string);"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        RejectionBatch.reject(temp.resolve("collect-receivers"), List.of(
                "String[] unused(List<Integer> xs) => xs.collect((Integer n) => n.string);",
                "String[] unused(Array<out Integer> xs) => xs.collect((Integer n) => n.string);",
                "void unused(String(Nothing) callback) {}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("collect-refinements"), List.of("""
                class Producer() satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() => {1}.iterator();
                    shared actual [Result+] collect<Result>(Result collecting(Integer item))
                            => {collecting(1)}.sequence();
                }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                        && d.message().contains("Source-defined Iterable.collect refinements"));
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
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("collect")),
                app -> { ir[0]=app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n2\n5\n2\n4\n7\n2\n0\nreturned\n", run.output());
        var listBody = ir[0].functions().stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                && f.location().line()==623).findFirst().orElseThrow();
        var members = ir[0].objects().stream().flatMap(object -> object.members().stream()).toList();
        var implementation = members.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                && f.body().stream().anyMatch(statement -> statement.location().line()==95)).findFirst().orElseThrow();
        var delegate = assertInstanceOf(ScalarIr.DirectCall.class, implementation.body().getFirst().expression());
        assertEquals(listBody.binding(), delegate.binding());
        assertInstanceOf(ScalarIr.LocalRead.class, delegate.arguments().getLast());
        assertEquals(1, implementation.body().stream().filter(statement -> statement.expression() instanceof ScalarIr.CaseTest).count());
        var empty = members.stream().filter(f -> f.location().source().endsWith("/Empty.ceylon")
                && f.binding().equals(implementation.binding())).findFirst().orElseThrow();
        assertInstanceOf(ScalarIr.ThisExpr.class, empty.body().getFirst().expression());
        assertNotEquals(empty.implementation(), implementation.implementation());
        var inherited = members.stream().filter(f -> f.location().source().endsWith("/Iterable.ceylon")
                && f.binding().equals(implementation.binding())).findFirst().orElseThrow();
        assertEquals(ScalarIr.BodyKind.OVERRIDABLE, inherited.bodyKind());
        for (var override : List.of(implementation, empty)) {
            assertEquals(inherited.result(), override.result());
            assertEquals(inherited.parameters().stream().map(ScalarIr.Parameter::type).toList(),
                    override.parameters().stream().map(ScalarIr.Parameter::type).toList());
        }
        var materialized = assertInstanceOf(ScalarIr.MemberCall.class, inherited.body().getFirst().expression());
        var projected = assertInstanceOf(ScalarIr.MemberCall.class, materialized.receiver());
        assertInstanceOf(ScalarIr.ThisExpr.class, projected.receiver());
        assertEquals(inherited.parameters().getLast().binding(),
                assertInstanceOf(ScalarIr.LocalRead.class, materialized.arguments().getFirst()).binding());
        assertNotEquals(materialized.binding(), projected.binding());
        String map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("/Iterable.ceylon\t936\t"), map);
        for (int line : List.of(95,96,97)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        assertTrue(map.contains("/Empty.ceylon\t181\t"), map);
        assertTrue(map.contains("/List.ceylon\t640\t"), map);
        assertFalse(map.contains("/Sequence.ceylon\t161\t"), map);
    }
}
