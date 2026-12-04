package org.eclipse.ceylon.fenix.jvm;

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
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("closed-entry")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("seed", "7", "key operator", "21", "key explicit", "32", "operator", "21",
                "explicit", "32", "key helper", "43", "helper", "43", "inferred", "65", "key receiver", "54", "54"),
                run.output().lines().toList());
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
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("receiver seed", "seed", "7", "receiver other", "other!", "9", "50", "4", "present!",
                "10", "missing", "absent item", "11", "right", "right", "12", "missing", "absent item"),
                run.output().lines().toList());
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
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("constructed", "key a", "item", "a", "1", "replay", "key a", "item", "a", "1",
                "key b", "item", "b", "2", "exhausted", "empty", "key saved", "item", "saved", "9", "saved", "9",
                "opened", "pull text", "0", "missing", "pull text", "0", "missing",
                "pull text", "1", "right", "pull text", "1", "right", "finished"), run.output().lines().toList());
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
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("built", "key a", "item", "a!", "key b", "item", "b!", "20",
                "key c", "item", "c!", "30", "exhausted", "key a", "item", "a", "1",
                "outer", "99", "empty", "10", "missing", "11", "right!"), run.output().lines().toList());
    }

    @Test void originalEntryConstructorCallbackUsesTheExistingCarrierAndExactArguments() throws Exception {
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
                """)), RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("entry-callback")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("key seed", "7", "helper", "key seed", "7", "seed", "7", "other", "8", "direct", "9"),
                run.output().lines().toList());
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

    @Test void originalEntryMemberReferencesReadTheInvocationReceiver() throws Exception {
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
                """)), RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("entry-member-callback")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("build one", "build two", "one", "two", "22", "11", "missing", "present"),
                run.output().lines().toList());
    }

    @Test void originalMapProjectsEntriesLazilyThroughIndependentCursors() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/entry-map.ceylon"));
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("entry-map")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("keys built", "keys opened", "keys open", "keys pull", "11", "a", "keys open",
                "keys pull", "11", "a", "keys pull", "22", "b", "keys pull",
                "22", "b", "keys pull", "keys finished", "items built", "items opened", "text left",
                "left", "missing", "text right", "right", "text left", "left", "missing",
                "text right", "right", "1", "2", "empty built", "empty end", "direct indexed",
                "direct", "missing", "tail", "saved indexed", "saved", "missing", "tail"),
                run.output().lines().toList());
    }

    @Test void projectedStreamPairKeepsTwoIndependentLazyViewsAndCheckedPositions() throws Exception {
        var source = Files.readString(Path.of("src/test/resources/programs/streams/projected-stream-pair.ceylon"));
        var compiled = objects.helper.compile(source);
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(List.of("project", "pair constructed", "pair bound", "both open", "open", "pull", "0",
                "open", "pull", "left", "pull", "1", "pull", "missing",
                "pull", "2", "pull", "pull", "right", "pull", "items replay",
                "open", "pull", "left", "pull", "missing", "pull", "right",
                "pull", "mixed constructed", "empty open", "empty pull", "empty done", "saved", "missing",
                "0", "1", "literal", "missing", "unzip argument", "unzip built", "unzip keys first",
                "open", "pull", "0", "pull", "1", "pull", "2",
                "pull", "unzip keys replay", "open", "pull", "0", "pull", "1",
                "pull", "2", "pull", "unzip items first", "open", "pull", "left",
                "pull", "missing", "pull", "right", "pull", "unzip empty built", "empty open",
                "empty pull", "unzip no keys", "empty open", "empty pull", "unzip no items", "0", "1",
                "chained", "missing"),
                run.output().lines().toList());
    }

}
