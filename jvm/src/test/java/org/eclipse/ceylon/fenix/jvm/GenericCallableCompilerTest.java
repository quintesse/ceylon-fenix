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
    @Test void exactLogicalBoundariesAndOpaqueGuards() throws Exception {
        for (String bad : List.of(
                "interface Named{}class Label() satisfies Named{}Boolean any(Named x)=>true;Boolean use<T>(Boolean(T) f,T x)=>f(x);void bad(){use<Label>(any,Label());}",
                "interface Named{}class Label() satisfies Named{}interface Box<out T>{}Boolean any(Box<Named> x)=>true;Boolean use<T>(Boolean(Box<T>) f)=>true;void bad(){use<Label>(any);}",
                "Boolean(T) bad<T,U>(Boolean(U) f)=>f;",
                "T() bad<T>(T x){variable T saved=x;return ()=>saved;}",
                "T bad<T>(T x)(T y){if(false){print(x);}return y;}",
                "T() bad<T>(T x)=>(){if(false){print(x);}return x;};",
                "class C<T>(){shared Integer next(Integer x)=>x;}Integer(Integer) bad<T>(C<T> x)=>x.next;",
                "class C(){shared Integer bad(Integer x)(Integer y)=>x+y;}",
                "void bad(Integer x)(Integer y){}")) {
            var result=objects.helper.compile(bad+" shared void run(){}");
            assertFalse(result.successful(),bad);assertTrue(result.artifacts().isEmpty());
            assertTrue(result.diagnostics().stream().anyMatch(d->d.line()>0&&d.column()>0),result.diagnostics().toString());
        }
    }
    @Test void projectedCallableSubstitutionStopsBeforeEmission() throws Exception {
        for (String body : List.of(
                "Boolean wide(Box<out Label> x)=>true; Boolean use<T>(Boolean(Box<T>) f,Box<T> x)=>f(x); shared void run(){print(use<Label>(wide,Box(Label())));}",
                "Boolean wide(Box<out Box<out Label>> x)=>true; Boolean use<T>(Boolean(Box<Box<T>>) f)=>true; shared void run(){print(use<Label>(wide));}",
                "Box<Label> narrow()=>Box(Label()); Boolean use<T>(Box<out T>() f)=>true; shared void run(){print(use<Label>(narrow));}",
                "Boolean use<T>(Boolean(Box<T>) f)=>true; Boolean forward<U>(Boolean(Box<out U>) f)=>use<U>(f); shared void run(){}",
                "Boolean wide(Boolean(Box<Label>) f)=>true; Boolean use<T>(Boolean(Boolean(Box<out T>)) f)=>true; shared void run(){print(use<Label>(wide));}")) {
            String source="class Label(){} class Box<T>(shared T x){}\n"+body;
            var units=List.of(new SourceUnit("projection.ceylon","",source));
            var checked=org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(units);
            assertTrue(checked.successful(),checked.diagnostics().toString());
            var out=temp.resolve("projection"+objects.helper.sequence++);
            var result=CeylonJvmCompiler.compile(units,RuntimeTestInputs.options(new EntryPoint("","run"),out),
                    app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
            assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(out));
            assertTrue(result.diagnostics().stream().anyMatch(d->d.origin()==org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals("projection.ceylon") && d.line()==2 && d.column()>0
                    && d.message().contains("Unsupported value carrier")),result.diagnostics().toString());
        }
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
                    RuntimeTestInputs.options(new EntryPoint("","run"),out),app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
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
    @Test void logicalIdentitiesAdaptersAndFailureSeams() throws Exception {
        String source="""
            class A(){}class B(){}
            T apply<T>(T(T) f,T x)=>f(x);
            U(U) relay<U>(U(U) f)=>f;
            A a(A x)=>x;B b(B x)=>x;
            shared void run(){apply<A>(relay<A>(a),A());apply<B>(relay<B>(b),B());}
            """;
        var units=List.of(new SourceUnit("layout.ceylon","",source));
        var out=temp.resolve("layout");
        var result=CeylonJvmCompiler.compile(units,RuntimeTestInputs.options(new EntryPoint("","run"),out),app->{
            assertEquals(5,app.functions().size());
            assertInstanceOf(ScalarIr.Variable.class,app.functions().get(0).result());
            var first=(ScalarIr.Callable)app.functions().get(0).parameters().get(0).type();
            var second=(ScalarIr.Callable)app.functions().get(1).result();
            assertNotEquals(first.parameters(),second.parameters());
            assertNotEquals(first.result(),second.result());
            assertTrue(app.closures().stream().anyMatch(c->c.captures().size()==1&&c.captures().getFirst().binding().equals("$target")));
            var emitted=new JavaEmitter().emit(app);
            assertTrue(emitted.referencedTypes().containsAll(Set.of("java.lang.Object",CeylonJvmCompiler.MAIN_CLASS)));
            assertTrue(emitted.sourceMap().contains("layout.ceylon\t"));
            assertFalse(emitted.source().contains("Object[]"));
            return emitted;
        },stage->{});
        objects.helper.classes(result);
        var race=temp.resolve("race");
        assertThrows(FileAlreadyExistsException.class,()->CeylonJvmCompiler.compile(units,RuntimeTestInputs.options(new EntryPoint("","run"),race),new JavaEmitter()::emit,stage->{
            try{Files.createDirectory(race);Files.writeString(race.resolve("sentinel"),"kept");}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        }));
        assertEquals("kept",Files.readString(race.resolve("sentinel")));
        var failure=assertThrows(IllegalStateException.class,()->CeylonJvmCompiler.compile(units,
                RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("failure")),app->{
                    var emitted=new JavaEmitter().emit(app);
                    return new JavaEmitter.Output(emitted.source()+" invalid Java",emitted.sourceMap(),emitted.referencedTypes());
                },stage->{throw new AssertionError("publication reached");}));
        assertTrue(failure.getMessage().contains("staging retained"));
        try(var paths=Files.list(temp)){
            var stage=paths.filter(p->p.getFileName().toString().startsWith(".fenix-staging-")).findFirst().orElseThrow();
            assertTrue(Files.readString(stage.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java")).contains("$target"));
            assertTrue(Files.readString(stage.resolve("source-map.tsv")).contains("layout.ceylon"));
        }
    }
    @Test void explicitJavaActualsAndDependenciesRemainIsolated() throws Exception {
        var dependency=temp.resolve("dependency");
        objects.helper.javac(dependency,"demo.Ref","package demo; public final class Ref{}");
        var out=temp.resolve("java-actual");
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("java.ceylon","","""
                import demo {Ref} T() keep<T>(T x)=>()=>x;
                void unused(Ref x){keep<Ref>(x);}shared void run(){}
                """)),RuntimeTestInputs.options(new EntryPoint("","run"),out,
                    new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
                app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
        assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(out));
        assertTrue(result.diagnostics().stream().anyMatch(d->d.line()>0&&d.column()>0));
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers{public static long next(){return 42;}}");
        var units=List.of(new SourceUnit("dependency.ceylon","","""
                import demo {Numbers}class Label(){}
                Boolean use<T>(Boolean(T) f)(T x)=>f(x);
                Boolean test(Label x)=>Numbers.next()==42;
                shared void run(){print(use<Label>(test)(Label()));}
                """));
        var options=RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("mutated"),
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency)));
        assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(units,options,app->{
            try{Files.write(dependency.resolve("demo/Numbers.class"),new byte[]{1});}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
            return new JavaEmitter().emit(app);
        },stage->{throw new AssertionError("publication reached");}));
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
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit(pinned,"app",source)),RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("listed-positive")),app->{
            assertEquals(1,app.functions().stream().filter(f->f.location().source().equals(pinned)).count());
            assertEquals(1,app.closures().stream().filter(c->c.location().source().equals(pinned)&&c.captures().stream().anyMatch(p->p.type() instanceof ScalarIr.CallbackPack)).count());
            return new JavaEmitter().emit(app);
        },stage->{});
        var run=objects.helper.runJava("-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(expected,run.output());
        var map=Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv"));
        for(int line:List.of(37,38,39,40,44)) assertTrue(map.contains("/comparing.ceylon\t"+line+"\t"),map);
    }

    @Test void listedComparatorFailuresAreLocatedBeforeEmission() throws Exception {
        var sources=new ArrayList<SourceUnit>();int i=0;
        String pre="class Row() satisfies Label{} interface Label{} class Box<T>(shared T item){} Comparison wide(Label x,Label y)=>equal;";
        for(String bad:List.of(
                "void bad(){comparing<Row>(wide);}",
                "Comparison other(Box<out Row> x,Box<out Row> y)=>equal;void bad(){comparing<Box<Row>>(other);}",
                "void bad<T>(Comparison(T,T) f){comparing<T>(f);}",
                "void bad<T>(Comparison(Box<T>,Box<T>) f){comparing<Box<T>>(f);}",
                "void bad(){value f=comparing<Row>;}",
                "Comparison invalid<V>(Comparison(V,V)+ f)(V x,V y)=>equal;",
                "Comparison invalid<V>(Comparison(V,V)* f)(V x,V y){value escaped=f;return equal;}",
                "Comparison invalid<V>(Comparison(V,V)* f)(V x,V y){print(f.size);return equal;}",
                "Comparison invalid<V>(Comparison(V,V)* f)(V x,V y){value nested=(){for(fn in f){fn(x,y);}return equal;};return equal;}",
                "void bad(Comparison(String,String)* f){for(fn in f){fn(\"a\",\"b\");}}",
                "Comparison invalid<V>(V extra,Comparison(V,V)* f)(V x,V y)=>equal;",
                "void bad(){comparing<Integer>();}",
                "void bad(){comparing<Boolean>();}")) {
            String pkg="pack"+i++;sources.add(new SourceUnit(pkg+".ceylon",pkg,pre+bad));
        }
        sources.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        var checked=org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(sources);
        assertTrue(checked.successful(),checked.diagnostics().toString());
        var out=temp.resolve("pack-rejections");
        var result=CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),out),
                app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
        assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(out));
        for(var source:sources.subList(0,sources.size()-1))assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(source.sourceName())
                &&d.origin()==org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0),source.sourceName()+result.diagnostics());
        objects.rejected("Boolean wrong(String x,String y)=>true;shared void run(){comparing<String>(wrong);}",org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.SEMANTIC);
    }

    @Test void listedFactorySyntaxFailuresRemainIndependentAndLocated() throws Exception {
        objects.rejected("Comparison invalid<V>(Comparison(V,V)* callbacks)(V x,V y){for(fn in callbacks.reversed){fn(x,y);}return equal;} shared void run(){}",org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED);
        var sources=new ArrayList<SourceUnit>();int i=0;
        for(String bad:List.of(
                "void bad(Comparison(String,String)[] callbacks){comparing<String>(*callbacks);}",
                "void bad(){comparing<String>(comparators=[]);}",
                "Comparison invalid<V>(Comparison(V,V)* callbacks)(V x,V y){for(fn in [*callbacks]){}return equal;}")) {
            String pkg="syntaxPack"+i++;sources.add(new SourceUnit(pkg+".ceylon",pkg,bad));
        }
        sources.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        var out=temp.resolve("pack-syntax");
        var result=CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),out),
                app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
        assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(out));
        for(var source:sources.subList(0,sources.size()-1))assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(source.sourceName())&&d.line()>0&&d.column()>0),source.sourceName()+result.diagnostics());
    }
}
