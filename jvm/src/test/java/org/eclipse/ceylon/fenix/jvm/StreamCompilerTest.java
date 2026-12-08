package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class StreamCompilerTest extends StreamCompilerTestSupport {
    @Test void appliedGenericFunctionsReuseCheckedBodiesAndKeepWrittenArgumentOrder() throws Exception {
        var source = """
                Integer inspect<Item>({Item*} input, Integer depth, Integer read(Item item)) {
                    if (depth > 0) { return inspect<Item>(input, depth - 1, read); }
                    for (item in input) { return read(item); }
                    return -1;
                }
                Integer forward<Value>({Value*} values, Integer depth, Integer read(Value item))
                        => inspect(values, depth, read);
                Integer promote<Item>({Item*} input, Integer depth) {
                    if (depth > 0) { return promote<Item?>([], depth - 1); }
                    return depth;
                }
                {Integer*} input() { print("input"); return {7, 9}; }
                Integer depth() { print("depth"); return 2; }
                Integer(Integer) callback() { print("callback"); return (Integer item) => item + 1; }
                shared void run() {
                    print(forward<Integer> { read = callback(); depth = depth(); values = input(); });
                    print(forward({3}, 1, (Integer item) => item));
                    print(forward<Integer?>({null, 8}, 0, (Integer? item) => item else -2));
                    print(promote<Integer>({7}, 2));
                }
                """;
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "app", source)),
                RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("applied-generic")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("callback\ndepth\ninput\n8\n3\n-2\n0\n", run.output());
    }

    @Test void checkedIterableMaterializationRetainsOriginalStorageAndAssertions() throws Exception {
        var source = """
                class Cursor(Integer length) satisfies Iterator<Integer?> {
                    variable Integer position = 0;
                    shared actual Integer?|Finished next() {
                        print("pull");
                        if (++position > length) { return finished; }
                        if (position == 1) { return null; }
                        return 7;
                    }
                }
                class Source(Integer length) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("open"); return Cursor(length); }
                }
                class BrokenCursor() satisfies Iterator<Integer> {
                    shared actual Integer|Finished next() { print("broken pull"); return finished; }
                }
                class Broken() satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() { print("broken open"); return BrokenCursor(); }
                }
                class Override() satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unwanted open"); return Cursor(0); }
                    shared actual [Integer?+]|[] sequence() { print("override"); return []; }
                }
                class Calibration(raw) {
                    shared Integer raw;
                    assert (raw > 0);
                }
                Integer?[] nullableSnapshot() => Source(2).sequence();
                Integer[] definiteSnapshot() => {1, 2}.sequence();
                Integer?[] nullableProjection() {
                    {Integer*} items = {7};
                    return items.map<Integer?>((Integer item) => item).sequence();
                }
                Integer[] definiteProjection() {
                    {Integer*} items = {7};
                    value project = items.map<Integer>;
                    return project((Integer item) => item).sequence();
                }
                Integer?[] emptySnapshot() => Source(0).sequence();
                Integer?[] repeat(Integer?[] saved) => saved.sequence();
                Integer?[] canonical() => [];
                Integer[] brokenSnapshot() => Broken().sequence();
                shared void run() {
                    value saved = nullableSnapshot();
                    print("saved");
                    print(saved.size);
                    for (item in saved) { print(item else -1); }
                    for (item in repeat(saved)) { print(item else -1); }
                    {Integer?*} overridden = Override();
                    print(overridden.sequence().empty);
                    print(Calibration(2).raw);
                }
                """;
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "app", source)),
                RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("materialization")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("open\npull\npull\npull\nsaved\n2\n-1\n7\n-1\n7\noverride\ntrue\n2\n", run.output());
    }

    private void assertSequenceAssertion(Class<?> assertion, String condition, org.junit.jupiter.api.function.Executable probe) {
        var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, probe).getCause();
        assertSame(assertion, failure.getClass());
        assertTrue(failure.getMessage().contains(condition), failure.getMessage());
    }

    @Test void originalAlgorithmsAndDefaultsExecuteWithOriginalMaps() throws Exception {
        var fixture=Files.readString(Path.of("src/test/resources/programs/streams/success.ceylon"));
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",fixture)),
            RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("acceptance")));
        var classes=objects.helper.classes(result);
        var run=objects.helper.runJava("-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(Files.readString(Path.of("src/test/resources/programs/streams/expected.txt")).replace("\r\n","\n"),run.output());
        var isolated=CeylonJvmCompiler.compile(List.of(new SourceUnit(VerifiedStreamUnit.RESOURCES.getFirst().source(),"","""
            import ceylon.language { Cursor=Iterator }
            Cursor<String> keep(Cursor<String> cursor)=>cursor;
            Integer|Finished stop()=>finished;
            shared void run(){if(is Finished end=stop()){print(end===finished);}}
            """)),RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("iterator-only")));
        var isolatedClasses=objects.helper.classes(isolated);
        var isolatedRun=objects.helper.runJava("-cp",isolatedClasses.toString(),isolated.mainClass());
        assertEquals(0,isolatedRun.exit(),isolatedRun.output());assertEquals("true\n",isolatedRun.output());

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
            """)),RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("existing-streams")));
        var controlClasses=objects.helper.classes(control);
        var controlRun=objects.helper.runJava("-cp",controlClasses.toString(),control.mainClass());
        assertEquals(0,controlRun.exit(),controlRun.output());
        assertEquals("0\n0\nfalse\ntrue\n41\nunrelated reduce\nunrelated replacement\n",controlRun.output());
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
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","","""
            class Values() satisfies Iterator<Integer>&{Integer*} {
                shared actual Integer|Finished next()=>finished;
                shared actual Iterator<Integer> iterator()=>this;
            }
            shared void run(){print(Values().size);}
            """)),RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("source-iteration")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("0\n", run.output());
    }
    @Test void demandsOnlyTheCheckedPrivateDefaultsAndTheirDelegates() throws Exception {
        var source = new SourceUnit("test.ceylon", "", """
                class Cursor() satisfies Iterator<Integer> {
                    variable Integer position = 0;
                    shared actual Integer|Finished next() {
                        print("pull");
                        if (++position == 1) { return 7; }
                        return finished;
                    }
                }
                class Values() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => Cursor();
                    shared actual Integer count(Boolean selecting(Integer element)) {
                        print("override");
                        return if (selecting(7)) then 42 else 0;
                    }
                }
                shared void run() {
                    {Integer*} values = Values();
                    print(values.size);
                    print(values.longerThan(0));
                    print(values.longerThan(1));
                }
                """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("private-defaults")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("override\n42\npull\ntrue\npull\npull\nfalse\n", run.output());
        assertFalse(Files.exists(classes.resolve("ceylon/language/Iterable$impl.class")));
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
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",source)),
            RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("fold-only")));
        var classes=objects.helper.classes(result);
        var run=objects.helper.runJava("-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("6\nseed123\n16\n17\n3\n",run.output());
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
            var run=objects.helper.runJava("-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();for(var point:List.of("source","iterator","next","callback")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","guard","yield")) {
            var run=objects.helper.runJava("-Dmode=5","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder("constructed\n");
            for(var point:List.of("initialized","source","iterator","next","guard","yield")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","predicate")) {
            var run=objects.helper.runJava("-Dmode=6","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();
            for(var point:List.of("source","filtered","initialized","iterator","next","predicate")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(int mode:List.of(1,2,3,7,8)) {
            var run=objects.helper.runJava("-Dmode="+mode,"-cp",cp,result.mainClass());
            assertEquals(0,run.exit(),run.output());assertEquals(mode==3?"false\n":mode==8?"true\n":"true\nfalse\n",run.output());
        }
        var mapEffects=List.of("source","mapper factory","mapped","initialized","iterator","next","mapper");
        assertStageFailures(result,cp,9,mapEffects,List.of("source","mapper factory","iterator","next","mapper"));
        var boundEffects=List.of("source","bound","iterator","next");
        assertStageFailures(result,cp,10,boundEffects,boundEffects);
        assertStageFailures(result,cp,11,boundEffects,boundEffects);
        var prefix=objects.helper.runJava("-Dmode=12","-cp",cp,result.mainClass());
        assertEquals(0,prefix.exit(),prefix.output());assertEquals("true\nfalse\ntrue\n",prefix.output());
        var fast=objects.helper.runJava("-Dmode=13","-Dfail=iterator","-cp",cp,result.mainClass());
        assertEquals(0,fast.exit(),fast.output());assertEquals("source\ntrue\nsource\nfalse\n",fast.output());
        var presenceEffects=List.of("constructed","initialized","source","iterator","next","presence","next","presence","yield");
        assertStageFailures(result,cp,14,presenceEffects,List.of("presence","yield"));
        var successfulPresence=objects.helper.runJava("-Dmode=14","-cp",cp,result.mainClass());
        assertEquals(0,successfulPresence.exit(),successfulPresence.output());
        assertEquals(String.join("\n",presenceEffects)+"\n20\nafter pull\n",successfulPresence.output());
        // The first pull seeds the accumulator. A failure at the callback must
        // occur after exactly two pulls, with no pull or effect after it.
        var reduction=objects.helper.runJava("-Dmode=15","-Dfail=reducer","-cp",cp,result.mainClass());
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
            var assertion=objects.helper.runJava("-Dmode="+mode,"-cp",cp,result.mainClass());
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
            assertTrue(assertion.output().startsWith(assertionPrefix+"Exception in thread \"main\" ceylon.language.AssertionError \"Assertion failed: "+message),assertion.output());
            assertFalse(assertion.output().lines().anyMatch(line->line.startsWith("bad")),assertion.output());
        }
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
    }

    @Test void eagerSequenceDefaultsDispatchThroughActualProducers() throws Exception {
        var source = new SourceUnit("eager.ceylon", "", """
            class Candidate() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual [Integer+]|[] sequence() { print("actual sequence"); return {7,8}.sequence(); }
            }
            class Choices() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual {Integer*} filter(Boolean keep(Integer n)) { print("actual filter"); return Candidate(); }
            }
            class Projection() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual {Output*} map<Output>(Output convert(Integer n)) {
                    print("actual map");
                    return {convert(23)};
                }
            }
            Boolean(Integer) predicate() {
                print("create predicate");
                return (Integer n) { print("unexpected predicate"); return true; };
            }
            Integer?(Integer) callback() {
                print("create projection");
                return (Integer n) { print(n); return n != 23 then n; };
            }
            Integer[] choose({Integer*} input) => input.select(predicate());
            void count({Integer*} input) { print(input.size); }
            Integer?[] transform({Integer*} input) => input.collect(callback());
            shared void run() {
                count({9,5}.sequence());
                for (n in choose(Choices())) { print(n); }
                value mapped = transform(Projection());
                print("saved");
                for (n in mapped) { print(n else -1); }
                for (n in mapped) { print(n else -1); }
                print(transform([]).empty);
            }
            """);
        var output = temp.resolve("eager-defaults");
        var compiled = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                create predicate
                actual filter
                actual sequence
                7
                8
                create projection
                actual map
                23
                saved
                -1
                -1
                create projection
                true
                """, run.output());

        objects.execute("""
                Integer[] unknown({Integer*} input) => input.collect((Integer n) => n + 4);
                shared void run() {
                    value raw = {7,8}.sequence();
                    for (item in unknown(raw)) { print(item); }
                }
                """, "11\n12\n");
    }

    @Test void originalSelectDemandsBothVirtualDelegates() throws Exception {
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
                RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("select")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());
        assertEquals("1\n3\n2\nsaved\n2\n3\n2\n",run.output());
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
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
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
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
    }

    @Test void independentVirtualMethodAppliesBothCheckedTypeArguments() throws Exception {
        var result = objects.helper.compile("""
                interface Selector {
                    shared formal Right choose<Left,Right>(Left left, Right right);
                }
                class TakeRight() satisfies Selector {
                    shared actual Output choose<Ignored,Output>(Ignored first, Output second) {
                        print("right");
                        return second;
                    }
                }
                class Label(shared String text) {}
                shared void run() {
                    Selector selector = TakeRight();
                    print(selector.choose<Integer,String>(6,"word"));
                    print(selector.choose<String,Integer>("ignored",7));
                    print(selector.choose<Integer,Label>(8,Label("label")).text);
                }
                """);
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("right\nword\nright\n7\nright\nlabel\n", run.output());
    }

    @Test void virtualStreamResultRetainsASingleReifiedElement() throws Exception {
        String source = """
                interface Factory {
                    shared formal Iterable<Item,Absent> make<Item,Absent>(Item item) given Absent satisfies Null;
                }
                class RetainingFactory() satisfies Factory {
                    shared actual Iterable<Payload,Missing> make<Payload,Missing>(Payload valueToKeep) given Missing satisfies Null {
                        return object satisfies Iterable<Payload,Missing> {
                            shared actual Iterator<Payload> iterator() {
                                return object satisfies Iterator<Payload> {
                                    variable Boolean givenOnce = false;
                                    shared actual Payload|Finished next() {
                                        if (givenOnce) { return finished; }
                                        givenOnce = true;
                                        return valueToKeep;
                                    }
                                };
                            }
                        };
                    }
                }
                {Integer?*} joined() { Factory source = RetainingFactory(); return source.make<Integer?,Null>(null); }
                [Integer?*] captured() => joined().sequence();
                shared void run(){ for(n in captured()) { print(n else -1); } }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("reified-result")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("-1\n", run.output());
    }

    @Test void chainMaterializationPreservesTheCheckedAbsenceContract() throws Exception {
        String source = """
                class Missing(String name) satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() {
                        print(name);
                        return [].iterator();
                    }
                }
                void inspect({Integer*} source) {
                    print("built");
                    try { print(source.sequence().size); }
                    catch (AssertionError failure) { print("checked absence"); }
                }
                Integer?[] nullableStorage() {
                    {Integer?*} left = {1,null};
                    return left.chain({null,2}).sequence();
                }
                Integer[] nonnullStorage() => {1}.chain({2}).sequence();
                {Integer?*} joined({Integer?*} left, {Integer?*} right) => left.chain(right);
                Integer cardinality({Integer?*} items) => items.size;
                Boolean noElements({Integer?*} items) => items.empty;
                [] canonicalEmpty() => [];
                shared void run() {
                    inspect(Missing("left").chain(Missing("right")));
                    inspect(Missing("left").chain([]));
                    inspect([].chain(Missing("right")));
                    inspect([].chain([]));
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("chain-storage")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("built\nleft\nright\nchecked absence\nbuilt\nleft\n0\n"
                + "built\nright\nchecked absence\nbuilt\n0\n", run.output());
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
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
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
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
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
    }

    @Test void nativeArrayPredicatesRetainCheckedCallbackOrder() throws Exception {
        var fixture = """
            Boolean scan(String text) {
                print(text);
                if (text == "throw") { throw AssertionError("marker"); }
                return text == "left";
            }
            Array<String?> saved = Array<String?>({null, "left", "throw", null});
            Array<String?> receiver() {
                print("receiver");
                return saved;
            }
            Boolean(String) callback() {
                print("callback");
                return scan;
            }
            shared void run() {
                print(receiver().find { selecting=callback(); } else "missing");
                try {
                    print(receiver().findLast(callback()) else "missing");
                } catch (AssertionError error) { print("caught"); }
                value absent = Array<Integer?>({null, 8, null});
                print(absent.findLast((Integer input) => input == 0) else -107);
            }
            """;
        var output = temp.resolve("array-predicates");
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                callback
                left
                left
                receiver
                callback
                throw
                caught
                -107
                """, run.output());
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
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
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
    }

    @Test void malformedProtocolRefinementsAndArgumentsRemainFrontendErrors() throws Exception {
        DiagnosticBatch.reject(temp.resolve("frontend"),List.of(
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
}
