package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Execution regressions exposed by routing the existing programs through the port. */
class TransformerSwitchRegressionTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    private int sequence;

    @Test void invariantIntersectionReceiverUsesAKnownCheckedComponent() throws Exception {
        run("""
                class Box<T>(shared String text) {}
                void inspect<T>(Box<T>&Box<String> box) { print(box.text); }
                shared void run() { inspect<String>(Box<String>("value")); }
                """, "value\n");
    }

    @Test void constructorReturnScopesAndBoxedValueMembersKeepTheirCallingConvention() throws Exception {
        run("""
                class Sample {
                    shared Integer answer();
                    shared Integer count;
                    shared new (Boolean early) {
                        Integer never() { while (true) {} }
                        answer = () { return 5; };
                        if (early) { count=1; return; }
                        count=2;
                    }
                }
                class Following {
                    shared new () {}
                    shared new fail() { throw Exception("expected"); }
                    print("after");
                }
                shared void run() {
                    value early=Sample(true);
                    value late=Sample(false);
                    print(early.answer()); print(early.count); print(late.count);
                    print([for (word in {"hi"}) for (c in word) c.uppercased]);
                    Following();
                    try { Following.fail(); } catch (Exception e) { print(e.message); }
                }
                """, "5\n1\n2\n[H, I]\nafter\nexpected\n");
    }

    @Test void covariantTupleRestKeepsTheFinishedSentinelCheck() throws Exception {
        run("""
                shared void run() {
                    try {
                        value a=[finished,finished,finished];
                        value [b,*c]=a;
                        print(c.size);
                    } catch (AssertionError e) { print(e.message); }
                }
                """, "length of c is less than minimum length of its static type Finished[2]\n");
    }

    private void run(String source, String expected, Path... dependencies) throws Exception {
        Path output = temp.resolve("app" + sequence++);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output, new JavaDependencyInputs(List.of(dependencies))));
        assertTrue(result.successful(), result.diagnostics()::toString);
        var inputs = new ArrayList<Path>(); inputs.add(output.resolve("classes")); inputs.addAll(List.of(dependencies));
        var log = temp.resolve("run" + sequence++ + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", String.join(java.io.File.pathSeparator, RuntimeTestInputs.classPath(inputs).stream().map(Path::toString).toList()),
                result.mainClass()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Application timed out");
            String actual = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), actual);
            assertEquals(expected, actual);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }

    @Test void genericMemberClassReadsItsOuterInstance() throws Exception {
        run("""
                class Shelf<Item>(shared Item original) {
                    shared class Place(Item first, Item second) {
                        shared Item outerItem => outer.original;
                        shared Item initial => first;
                        shared Item follow => second;
                    }
                }
                Integer mark(Integer item) { print(item); return item; }
                shared void run() {
                    value shelf = Shelf<Integer>(20);
                    value place = shelf.Place { second=mark(8); first=mark(3); };
                    print(place.outerItem); print(place.initial); print(place.follow);
                }
                """, "8\n3\n20\n3\n8\n");
    }

    @Test void typeCaseWithoutNarrowingVariableUsesTheSelectorOnce() throws Exception {
        run("""
                class Label() {}
                Integer|Label read(Boolean number) { print("select"); return number then 7 else Label(); }
                void inspect(Boolean number) {
                    switch (read(number)) case (Integer) {print("integer");} case (Label) {print("label");}
                }
                shared void run(){inspect(true);inspect(false);}
                """, "select\ninteger\nselect\nlabel\n");
    }

    @Test void capturedLocalObjectKeepsItsOwnIdentity() throws Exception {
        run("""
                interface Counter satisfies Identifiable { shared formal Counter same; shared formal Integer increment(); }
                Counter counter(Integer start) {
                    object item satisfies Counter {
                        variable Integer current=start;
                        shared actual Counter same=>item;
                        shared actual Integer increment(){current++;return current;}
                    }
                    return item;
                }
                shared void run(){value left=counter(2);value right=counter(8);
                    print(left.same===left);print(left.increment());print(right.increment());print(left.increment());}
                """, "true\n3\n9\n4\n");
    }

    @Test void constructorArgumentHelpersAreStaticAndPreserveOrder() throws Exception {
        run("""
                Integer mark(String name,Integer number){print(name);return number;}
                Integer sum(Integer left,Integer right)=>left+right;
                class Parent(shared Integer first,shared Integer second) {}
                class Child(Integer start) extends Parent(mark("first",start),sum {
                    right=mark("right",start+2); left=mark("left",start+1);
                }) {}
                shared void run(){value child=Child(3);print(child.first);print(child.second);}
                """, "first\nright\nleft\n3\n9\n");
    }

    @Test void localSingletonCellsPreserveIdentityMutationAndAllocationOrder() throws Exception {
        run("""
                void inspect(Integer start) {
                    variable Local? saved = null;
                    class Local {
                        shared Integer number;
                        shared new first { print("first"); number=start; }
                        shared new second { print("second"); number=start+1; }
                        shared Local same => first;
                        shared Boolean stored => if (exists current=saved) then current===this else false;
                    }
                    saved=Local.first;
                    print(Local.first.same===Local.first); print(Local.first.stored);
                    print(Local.second.number); if (exists current=saved) {print(current.number);}
                    saved=Local.second;
                    print(Local.first.stored); print(Local.second.stored);
                }
                shared void run(){inspect(4);inspect(8);}
                """, "first\nsecond\ntrue\ntrue\n5\n4\nfalse\ntrue\nfirst\nsecond\ntrue\ntrue\n9\n8\nfalse\ntrue\n");
    }

    @Test void javaFunctionalDescriptorsKeepInheritedTypesAndGetterNames() throws Exception {
        var java = new JavaInteropCompilerTest(); java.temp=temp;
        Path dependency=temp.resolve("sam");
        java.javac(dependency, "demo.SamApi", """
                package demo;
                public class SamApi {
                    public interface Parent<T> { T apply(T input); }
                    public interface Child extends Parent<String> {
                        boolean equals(Object other);
                        default int unrelated() { return 9; }
                    }
                    public interface Getter<T> { T getValue(); }
                    public interface Varargs { int sum(int... values); }
                    public static String use(Child action, String text) { return action.apply(text); }
                    public static String read(Getter<String> getter) { return getter.getValue(); }
                    public static int sum(Varargs action) { return action.sum(2, 3); }
                    public static int compute(java.util.function.IntUnaryOperator action, int input) { return action.applyAsInt(input); }
                }
                """);
        run("""
                import demo {SamApi}
                shared void run() {
                    print(SamApi.use((String text)=>text+"!", "inherited"));
                    print(SamApi.read(()=>"ready"));
                    Integer sum(Integer* values) { variable Integer total=0; for (item in values) {total+=item;} return total; }
                    print(SamApi.sum(sum));
                    variable Integer offset=2;
                    print(SamApi.compute((item)=>item+offset, 3));
                    offset=4; print(SamApi.compute((item)=>item+offset, 3));
                }
                """, "inherited!\nready\n5\n5\n7\n", dependency);
    }

    @Test void serializableClassesKeepOrdinaryStateAndLateValues() throws Exception {
        run("""
                serializable class Parcel(shared variable Integer quantity) {
                    shared late String note;
                }
                shared void run() {
                    value parcel=Parcel(3); print(parcel.quantity);
                    parcel.quantity=5; parcel.note="delivered";
                    print(parcel.quantity); print(parcel.note);
                }
                """, "3\n5\ndelivered\n");
    }

    @Test void whileContinueInsideOptimizedRangeTargetsTheWhile() throws Exception {
        var java = new JavaInteropCompilerTest(); java.temp=temp;
        Path dependency=temp.resolve("reads");
        java.javac(dependency,"demo.Reads","package demo; public final class Reads {private static long n; public static String next(){n++;return \"v\";} public static long calls(){return n;}}");
        run("""
                import demo {Reads}
                shared void run(){
                    for(i in 1..2){
                        while(exists text=Reads.next()){
                            for(j in 3..1){if(j==2){continue;}if(j==1){break;}print(i*j);}
                            if(i==1 && Reads.calls()==1){continue;}
                            print(text);break;
                        }
                    }
                    print(Reads.calls());
                }
                """, "3\n3\nv\n6\nv\n3\n",dependency);
    }

    @Test void widePrimitiveClosureCapturesFitTheClassfileConstructor() throws Exception {
        String parameters=java.util.stream.IntStream.range(0,127).mapToObj(i->"Integer p"+i).collect(java.util.stream.Collectors.joining(","));
        String values=String.join(",",Collections.nCopies(127,"1"));
        String uses=java.util.stream.IntStream.range(0,127).mapToObj(i->"p"+i).collect(java.util.stream.Collectors.joining("+"));
        run("Integer stage("+parameters+")()=>"+uses+";shared void run(){print(stage("+values+")());}","127\n");
    }

    @Test void largeStringLiteralSurvivesTheClassfileConstantLimit() throws Exception {
        String text="x".repeat(70000);
        run("shared void run(){print(\""+text+"\");}",text+"\n");
    }

    @Test void invalidIntegerLiteralReturnsLocatedCodegenDiagnostic() throws Exception {
        Path output=temp.resolve("invalid");
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("invalid.ceylon","",
                "shared void run(){print(9223372036854775808);}")),RuntimeTestInputs.options(new EntryPoint("","run"),output));
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.CODEGEN && d.line()==1 && d.column()>0),result.diagnostics()::toString);
        assertFalse(Files.exists(output));
    }

    @Test void anonymousNativeBooleanTypesResolveToTheirRuntimeOwner() throws Exception {
        run("\\Itrue yes<T>(T item)=>true;shared void run(){\\Itrue(String) saved=yes<String>;print(saved(\"x\"));}","true\n");
    }
    @Test void comprehensionBindingsDoNotCaptureIteratorMethods() throws Exception {
        run("shared void run(){value xs={for(next in {1,2}) if(next>0) next};for(item in xs){print(item);}}", "1\n2\n");
    }
    @Test void chainedComparisonsKeepTheirOwnIntegerWidth() throws Exception {
        run("shared void run(){print(1<=1<=1);print(-9223372036854775808<=-9223372036854775808<9223372036854775807);}", "true\ntrue\n");
    }
    @Test void boxedMembershipKeepsItsBooleanResultType() throws Exception {
        run("shared void run(){print('0' in \"09\");}", "true\n");
    }
    @Test void staticGenericReferencesRecoverTheirAppliedReturnType() throws Exception {
        run("shared void run(){value required=Float.max<Nothing>;value optional=Float.max<Null>;print(required(Singleton(2.25)));print(optional(empty));}", "2.25\n<null>\n");
    }
    @Test void constantStringLocalsDoNotFoldPastTheClassfileLimit() throws Exception {
        String text="x".repeat(35000);
        run("shared void run(){value first=\""+text+"\";print(first+first);}", text+text+"\n");
    }
}
