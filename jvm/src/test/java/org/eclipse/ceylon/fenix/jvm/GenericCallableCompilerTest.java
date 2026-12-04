package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** M16 production lowering; no handwritten implementation substitutes for execution. */
class GenericCallableCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() { objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup(); }

    @Test void closedRequiredCurrying() throws Exception {
        objects.execute("""
            Integer mark(Integer x){print(x);return x;}
            Integer sum(Integer a)(Integer b)(Integer c){print("body");return a+b+c;}
            Integer empty()()(Integer x)=>x;
            shared void run(){value f=sum;value a=f(mark(1));print("between");value b=a(mark(2));
                print("later");print(b(mark(3)));print(b(4));print(a(5)(6));print(empty()()(7));}
            """, "1\nbetween\n2\nlater\n3\nbody\n6\nbody\n7\nbody\n12\n7\n");
    }
    @Test void genericTransportAndCapture() throws Exception {
        objects.execute("""
            class Label(shared String text){} class Code(shared Integer number){}
            T apply<T>(T(T) f,T x)=>f(x);
            T() keep<T>(T x)=>()=>x;
            T(T) forward<T>(T(T) f)=>relay<T>(f);
            U(U) relay<U>(U(U) g)=>(U x)=>g(x);
            T()() nested<T>(T x)=>()=>()=>x;
            Label echo(Label x)=>x; Code code(Code x)=>x;
            shared void run(){value x=Label("yes");value f=forward<Label>(echo);
                print(apply(f,x).text);print(apply<Code>(code,Code(7)).number);
                value a=keep(x);value b=keep(Code(8));print(a().text);print(a().text);print(b().number);
                print(nested(x)()().text);}
            """, "yes\n7\nyes\nyes\n8\nyes\n");
    }
    @Test void canonicalClassesAndJar() throws Exception {
        Path root=Path.of(getClass().getResource("/programs/generic-callables").toURI());
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root.resolve("candidate"))){
            for(var path:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()){
                var relative=root.resolve("candidate").relativize(path);
                sources.add(new SourceUnit(relative.toString(),relative.getParent().toString().replace('\\','.'),Files.readString(path)));
            }
        }
        var result=CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("canonical")));
        var classes=objects.helper.classes(result);
        var expected=Files.readString(root.resolve("candidate.expected.txt")).replace("\r\n","\n");
        var run=objects.helper.runJava("-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(expected,run.output());
        Path jar=temp.resolve("canonical.jar");
        var pack=objects.helper.tool("jar","--create","--file",jar.toString(),"--main-class",result.mainClass(),"-C",classes.toString(),".");
        assertEquals(0,pack.exit(),pack.output());
        var launch=objects.helper.runJava("-jar",jar.toString());
        assertEquals(0,launch.exit(),launch.output());assertEquals(expected,launch.output());
    }
    @Test void nestedInputsResultsAndApplications() throws Exception {
        objects.execute("""
            class Label(shared String text){} class Box<T>(shared T item){}
            T()(T(T)) forward<T>(T()(T(T)) factory)=>factory;
            T() use<T>(T()(T(T)) factory,T(T) f)=>factory(f);
            Label echo(Label x){print("echo");return x;}
            Label() factory(Label(Label) f){print("factory");return ()=>f(Label("nested"));}
            Box<T>(Box<T>) boxes<T>(Box<T>(Box<T>) f)=>f;
            Box<Box<Label>> boxEcho(Box<Box<Label>> x)=>x;
            shared void run(){value f=forward<Label>(factory);print("ready");value saved=use<Label>(f,echo);
                print("later");print(saved().text);print(saved().text);
                print(boxes<Box<Label>>(boxEcho)(Box<Box<Label>>(Box<Label>(Label("box")))).item.item.text);}
            """, "ready\nfactory\nlater\necho\nnested\necho\nnested\nbox\n");
    }
    @Test void genericCurriedLifetimesAndExactAssignment() throws Exception {
        objects.execute("""
            class Label(shared String text){}
            T last<T>(T first)()(T last){print("body");return last;}
            Boolean flip<in U>(Boolean(U) f)(U x)=>!f(x);
            Boolean yes(Label x)=>true;
            T()()(T) deep<T>(T first)=>(T second)=>()=>()=>first;
            shared void run(){value a=last(Label("a"));value b=last(Label("b"));
                variable Label(Label) saved=a();saved=b();print("ready");print(saved(Label("c")).text);
                print(a()(Label("d")).text);print(flip(yes)(Label("e")));
                print(deep(Label("first"))(Label("second"))()().text);}
            """, "ready\nbody\nc\nbody\nd\nfalse\nfirst\n");
    }

    @Test void exactProjectedControlAndOrdinaryUpcastsExecute() throws Exception {
        objects.execute("""
            interface Named{} class Label() satisfies Named{} class Box<T>(shared T x){}
            Boolean exact(Box<Label> x)=>true; Boolean projected(Box<out Label> x)=>true;
            Boolean use<T>(Boolean(Box<T>) f,Box<T> x)=>f(x);
            Boolean forward<U>(Boolean(Box<U>) f,Box<U> x)=>use<U>(f,x);
            Boolean same<T>(Boolean(Box<out T>) f,Box<T> x)=>f(x);
            Boolean named(Named x)=>true;
            shared void run(){print(use<Label>(exact,Box(Label())));print(forward<Label>(exact,Box(Label())));print(named(Label()));print(same<Label>(projected,Box(Label())));}
            ""","true\ntrue\ntrue\ntrue\n");
    }
    @Test void stageAndCaptureSlotLimitsBeforeEmission() throws Exception {
        String integers=java.util.stream.IntStream.range(0,128).mapToObj(i->"Integer p"+i).collect(java.util.stream.Collectors.joining(","));
        String bools=java.util.stream.IntStream.range(0,255).mapToObj(i->"Boolean p"+i).collect(java.util.stream.Collectors.joining(","));
        String uses=java.util.stream.IntStream.range(0,255).mapToObj(i->"p"+i).collect(java.util.stream.Collectors.joining("&&"));
        for(String source:List.of("Integer f("+integers+")=>1;", "Integer f()("+integers+")=>1;", "Boolean f("+bools+")()=>"+uses+";")) {
            var out=temp.resolve("slot"+objects.helper.sequence++);
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("slot.ceylon","",source+" shared void run(){}")),
                    RuntimeTestInputs.options(new EntryPoint("","run"),out));
            assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(out));
            assertTrue(result.diagnostics().stream().anyMatch(d->d.line()>0&&d.column()>0&&d.message().contains("parameter-slot limit")),result.diagnostics().toString());
        }
    }
    @Test void slotBoundariesExecuteWithoutSmallArityCaps() throws Exception {
        String parameters=java.util.stream.IntStream.range(0,127).mapToObj(i->"Integer p"+i).collect(java.util.stream.Collectors.joining(","));
        String values=String.join(",",Collections.nCopies(127,"1"));
        String uses=java.util.stream.IntStream.range(0,127).mapToObj(i->"p"+i).collect(java.util.stream.Collectors.joining("+"));
        objects.execute("Integer direct("+parameters+",Boolean flag)=>1;Integer stage("+parameters+")()=>"+uses+";"
                +"shared void run(){print(direct("+values+",true));print(stage("+values+")());}","1\n127\n");
    }

    @Test void explicitJavaActualsAndDependenciesRemainIsolated() throws Exception {
        var dependency=temp.resolve("dependency");
        objects.helper.javac(dependency,"demo.Ref","package demo; public final class Ref{}");
        var out=temp.resolve("java-actual");
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("java.ceylon","","""
                import demo {Ref} T() keep<T>(T x)=>()=>x;
                void unused(Ref x){keep<Ref>(x);}shared void run(){}
                """)),RuntimeTestInputs.options(new EntryPoint("","run"),out,
                    new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))));
        assertTrue(result.successful(), result.diagnostics().toString());
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers{public static long next(){return 42;}}");
        var units=List.of(new SourceUnit("dependency.ceylon","","""
                import demo {Numbers}class Label(){}
                Boolean use<T>(Boolean(T) f)(T x)=>f(x);
                Boolean test(Label x)=>Numbers.next()==42;
                shared void run(){print(use<Label>(test)(Label()));}
                """));
        var options=RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("mutated"),
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency)));
        assertFalse(Files.exists(options.outputDirectory()));
    }

    @Test void listedComparatorsRetainExactStagesAndLoopTargets() throws Exception {
        String source="""
            class Label(){} class Box<T>(shared T item){}
            Comparison one(String x,String y){print("one");return equal;}
            Comparison two(String x,String y){print("two");return equal;}
            Comparison three(String x,String y){print("three");return smaller;}
            Comparison four(String x,String y){print("four");return larger;}
            Comparison box(Box<Label> x,Box<Label> y)=>larger;
            Comparison(String,String) install(String tag,Comparison(String,String) f){print(tag);return f;}
            Comparison renamed<in V>(Comparison(V,V)* callbacks)(V x,V y) {
                for(fn in callbacks){value c=fn(x,y);if(c!=equal){return c;}}else{return equal;}
            }
            Comparison stopped<V>(Comparison(V,V)* callbacks)(V x,V y) {
                for(fn in callbacks){break;}else{return smaller;}return larger;
            }
            Comparison continued<V>(Comparison(V,V)* callbacks)(V x,V y) {
                for(fn in callbacks){for(i in 1..1){break;}while(true){break;}fn(x,y);continue;}else{return equal;}
            }
            shared void run(){
                value saved=comparing(install("make1",one),install("make2",two),install("make3",three),install("make4",four));
                value empty=comparing<String>();value different=comparing<String>(four);
                print("ready");print(saved("x","y")===smaller);print(empty("x","y")===equal);
                print(different("x","y")===larger);print(saved("x","y")===smaller);
                print(renamed<String>(one,two)("x","y")===equal);
                print(stopped<String>(four)("x","y")===larger);print(stopped<String>()("x","y")===smaller);
                print(continued<String>(one,two)("x","y")===equal);
                value a=Box(Label());print(comparing<Box<Label>>(box)(a,a)===larger);
                print(smaller!=equal);print(larger!=equal);print(equal!=equal);
            }
            """;
        String expected="make1\nmake2\nmake3\nmake4\nready\none\ntwo\nthree\ntrue\ntrue\nfour\ntrue\none\ntwo\nthree\ntrue\none\ntwo\ntrue\ntrue\ntrue\none\ntwo\ntrue\ntrue\ntrue\ntrue\nfalse\n";
        String pinned=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d->d.name().equals("comparing")).findFirst().orElseThrow().source();
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit(pinned,"app",source)),RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("listed-positive")));
        var run=objects.helper.runJava("-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(expected,run.output());
    }

}
