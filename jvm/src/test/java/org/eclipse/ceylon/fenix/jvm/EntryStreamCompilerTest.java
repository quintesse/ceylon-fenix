package org.eclipse.ceylon.fenix.jvm;

import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class EntryStreamCompilerTest extends StreamCompilerTestSupport {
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

    @Test void typedHelpersInvokeOrdinaryGenericConstructorsInSourceOrder() throws Exception {
        objects.execute("""
                class Box<T>(shared T item) {
                    print("construct");
                }
                String mark(String text) {
                    print(text);
                    return text;
                }
                void replay(Box<String>(String) create, String seed) {
                    print("helper");
                    value first = create(mark(seed + " first"));
                    value second = (create)(mark(seed + " second"));
                    print(first.item);
                    print(second.item);
                }
                shared void run() {
                    replay(Box<String>, mark("positional"));
                    replay {
                        seed = mark("named");
                        create = Box<String>;
                    };
                }
                """, "positional\nhelper\npositional first\nconstruct\npositional second\nconstruct\n"
                + "positional first\npositional second\nnamed\nhelper\nnamed first\nconstruct\n"
                + "named second\nconstruct\nnamed first\nnamed second\n");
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
                "void bad() { {String?*} items = {null,\"text\"}; value mapped = items.indexed.map((Entry<Integer,String?> row) => row.key); }",
                "void bad() { {String?*} items = {null,\"text\"}; value mapped = items.indexed.map<String?>((Entry<Integer,String?> row) => row.item else \"fallback\"); }",
                "void bad() { {String?*} items = {null,\"text\"}; value mapped = items.indexed.map<String?>((Entry<Integer,Object?> row) => \"text\"); }",
                "String? project(Entry<Integer,String?> row) => row.item; void bad() { {String?*} items = {null,\"text\"}; value mapped = items.indexed.map(project); }",
                "void bad() { value saved = (Entry<Integer,String?> row) => row.item; {String?*} items = {null,\"text\"}; value mapped = items.indexed.map(saved); }",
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
}
