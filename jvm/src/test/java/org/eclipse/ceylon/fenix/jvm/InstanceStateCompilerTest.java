package org.eclipse.ceylon.fenix.jvm;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** M14 production behavior, not handwritten implementations of state. */
class InstanceStateCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() { objects=new ReferenceObjectCompilerTest();objects.temp=temp;objects.setup(); }

    @Test void protocolAndNativeUpdatesUseSavedOwnerStorage() throws Exception {
        objects.execute("""
            class Step(shared Integer n) satisfies Ordinal<Step> {
                shared actual Step successor=>Step(n+2);shared actual Step predecessor=>Step(n-3);
            }
            class Cell(){variable Integer slot=3;variable Byte b=255.byte;variable Ordinal<Step> step=Step(3);
                shared Integer read()=>slot;
                shared void change(){print(slot += (this.slot += 2));print(slot);print((b++).unsigned);print(b.unsigned);
                    print((step++).successor.n);print(step.successor.n);print((++step).successor.n);
                    print(--b);b|=128.byte;print(b.signed);b&=127.byte;print(b.unsigned);}}
            shared void run(){value cell=Cell();value same=cell;same.change();print(cell.read());}
            """, "8\n8\n255\n0\n5\n7\n9\n255\n-1\n127\n8\n");
    }

    @Test void abruptUpdatesPreserveInnerWritesAndTheOriginalOrdinal() throws Exception {
        var inputs=new ArrayList<SourceUnit>();
        for(var mode:List.of("rhs","operation","ordinal")) {
            String source=mode.equals("ordinal")?"""
                class Step(shared Integer n) satisfies Ordinal<Step>{shared actual Step successor=>explode(n);shared actual Step predecessor=>this;}
                Step explode(Integer n){print("ordinal");value z=0;return Step(n+1/z);}
                class Cell(){variable Step slot=Step(3);shared Integer read()=>slot.n;shared void trigger(){slot++;}}
                Cell make()=>Cell();
                Integer observe(Cell cell)=>cell.read();
                void trigger(Cell cell)=>cell.trigger();
                shared void run(){}
                """:"""
                class Cell(){variable Integer slot=3;shared Integer read()=>slot;
                    Integer rhs(){slot+=2;print("inner");%s}
                    shared void trigger(){slot %s rhs();}}
                Cell make()=>Cell();
                Integer observe(Cell cell)=>cell.read();
                void trigger(Cell cell)=>cell.trigger();
                shared void run(){}
                """.formatted(mode.equals("rhs")?"value z=0;return 1/z;":"return 0;",mode.equals("rhs")?"+=":"/=");
            inputs.add(new SourceUnit(mode+".ceylon",mode,source));
        }
        var functions=new HashMap<String,List<ScalarIr.Function>>();
        var result=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("rhs","run"),temp.resolve("abrupt-fields")),app->{
            for(var f:app.functions()) functions.computeIfAbsent(f.location().source(),k->new ArrayList<>()).add(f);
            return new JavaEmitter().emit(app);
        },stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        try(var loader=new java.net.URLClassLoader(new java.net.URL[]{objects.helper.classes(result).toUri().toURL()},null)) {
            var program=loader.loadClass(result.mainClass());
            for(var mode:List.of("rhs","operation","ordinal")) {
                var fs=functions.get(mode+".ceylon");
                var factory=fs.stream().filter(f->f.parameters().isEmpty() && f.result() instanceof ScalarIr.Reference).findFirst().orElseThrow();
                var make=program.getDeclaredMethod(factory.binding());make.setAccessible(true);var cell=make.invoke(null);
                var observe=fs.stream().filter(f->f.result()==ScalarIr.Kind.INTEGER && f.parameters().size()==1).findFirst().orElseThrow();
                var trigger=fs.stream().filter(f->f.result()==ScalarIr.Kind.VOID && f.parameters().size()==1).findFirst().orElseThrow();
                var read=program.getDeclaredMethod(observe.binding(),cell.getClass());read.setAccessible(true);
                var fail=program.getDeclaredMethod(trigger.binding(),cell.getClass());fail.setAccessible(true);
                var bytes=new java.io.ByteArrayOutputStream();var saved=System.out;
                try(var capture=new java.io.PrintStream(bytes,true,java.nio.charset.StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    assertInstanceOf(ArithmeticException.class,assertThrows(java.lang.reflect.InvocationTargetException.class,()->fail.invoke(null,cell)).getCause());
                } finally {System.setOut(saved);}
                assertEquals(mode.equals("ordinal")?3L:5L,read.invoke(null,cell));
                assertEquals(mode.equals("ordinal")?"ordinal\n":"inner\n",bytes.toString(java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n"));
            }
        }
    }

    @Test void superclassConstructionOrdersStateDispatchAndFailure() throws Exception {
        var root = Path.of(getClass().getResource("/programs/ordinary-superclass").toURI());
        var source = new SourceUnit("app/run.ceylon", "app", Files.readString(root.resolve("app/run.ceylon")));
        var triggerFunctions = new ArrayList<ScalarIr.Function>();
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("app", "run"), temp.resolve("ordinary-superclass")),
                app -> {
                    app.functions().stream()
                            .filter(f -> f.result() == ScalarIr.Kind.VOID && f.parameters().size() == 1)
                            .forEach(triggerFunctions::add);
                    return new JavaEmitter().emit(app);
                }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals(Files.readString(root.resolve("expected.txt")).replace("\r\n", "\n"), run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (String point : List.of("34\t24", "35\t28", "35\t61", "25\t17", "37\t17"))
            assertTrue(map.contains("app/run.ceylon\t" + point + "\n"), point + "\n" + map);

        assertEquals(1, triggerFunctions.size());
        var prefix = "call-left\ncall-right\ncall-pick\nsuper-left\n";
        var parent = prefix + "super-right\nparent-enter\nparent-store\n";
        var failureTraces = List.of(prefix, parent, parent + "parent-done\nchild-enter\nchild-store\n");
        try (var loader = new URLClassLoader(new URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(result.mainClass());
            var trigger = program.getDeclaredMethod(triggerFunctions.getFirst().binding(), long.class);
            trigger.setAccessible(true);
            for (int i = 0; i < failureTraces.size(); i++) {
                long stage = i + 1;
                var bytes = new ByteArrayOutputStream();
                var saved = System.out;
                try (var capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
                    System.setOut(capture);
                    var failure = assertThrows(InvocationTargetException.class, () -> trigger.invoke(null, stage));
                    var cause = assertInstanceOf(ArithmeticException.class, failure.getCause());
                    assertEquals("/ by zero", cause.getMessage());
                } finally {
                    System.setOut(saved);
                }
                assertEquals(failureTraces.get(i), bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"),
                        "failure stage " + stage);
            }
        }
    }

    @Test void stringRefinementsPreserveConstructorStateAndGetterEffects() throws Exception {
        objects.execute("""
            String mark(String label) { print(label); return label; }
            class Stored(shared actual String string) {}
            class Explicit(String label) { shared actual String string => mark(label); }
            class Shortcut(String label) { string => mark(label); }
            shared void run() {
                value left = Stored("first"); value right = Stored("second");
                print(left.string); print(right.string);
                print(Explicit("explicit").string);
                print(Shortcut("shortcut").string);
            }
            """, "first\nsecond\nexplicit\nexplicit\nshortcut\nshortcut\n");
    }

    @Test void privateParametersAndOrderedImmutableStorage() throws Exception {
        objects.execute("""
            Integer mark(Integer n){print("init");return n+1;}
            class Cached(Integer n){shared Integer result=mark(n);shared Integer retained()=>n;}
            shared void run(){value c=Cached(2);print(c.result);print(c.result);print(c.retained());}
            ""","init\n3\n3\n2\n");
    }
    @Test void mutationKeepsIdentitySnapshotsAndInstanceSeparation() throws Exception {
        objects.execute("""
            class Label(shared String name){}
            interface Source<out T>{shared formal T item;}
            class Cell<T>(T initial) satisfies Source<T>{T saved=initial;variable T current=saved;
              variable Integer count=0;shared actual T item=>current;shared T original=>saved;
              shared Integer changes=>count;
              shared void put(T replacement){this.current=replacement;count=this.count+1;}}
            shared void run(){value a=Cell<Label>(Label("old"));value b=Cell<Label>(Label("other"));
              value same=a;same.put(Label("new"));print(a.item.name);print(a.original.name);print(b.item.name);
              print(a.changes);print(b.changes);}
            ""","new\nold\nother\n1\n0\n");
    }
    @Test void initializerRegionsLoopsLocalsAndLazyMutation() throws Exception {
        objects.execute("""
            class Counter(Integer start){variable Integer n=start;
              print("begin");for(i in 1..3){if(i==2){continue;}n=n+i;
                for(j in 1..2){if(j==2){break;}print(j);}}
              while(n<6){n=n+1;}print("ready");
              shared Integer read()=>n;shared Boolean change(){n=n+1;print("change");return true;}
              shared void show(Integer n){print(n);print(this.n);}}
            void show(Integer a,Boolean b,Integer c){print(a);print(b);print(c);}
            shared void run(){value c=Counter(1);c.show(99);
              show(c.read(),if(true) then c.change() else false,c.read());
              print(false&&c.change());print(true||c.change());if(false){Counter(99);}}
            ""","begin\n1\n1\nready\n99\n6\nchange\n6\ntrue\n7\nfalse\ntrue\n");
    }
    @Test void canonicalUnchangedSourceAndExactOracle() throws Exception {
        Path root=Path.of(getClass().getResource("/programs/instance-state").toURI());
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root.resolve("candidate"))){
            for(var path:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()){
                var relative=root.resolve("candidate").relativize(path);
                sources.add(new SourceUnit(relative.toString(),relative.getParent().toString().replace('\\','.'),Files.readString(path)));
            }
        }
        var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("canonical")));
        var classes=objects.helper.classes(result);
        var run=objects.helper.tool("java","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(Files.readString(root.resolve("candidate.expected.txt")).replace("\r\n","\n"),run.output());
        try(var paths=Files.walk(classes)){assertEquals(4,paths.filter(p->p.toString().endsWith(".class")).count());}
        var map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        for(String point:List.of("Cell.ceylon\t8\t22","Cell.ceylon\t9\t5","Cell.ceylon\t10\t5","Cell.ceylon\t24\t9"))
            assertTrue(map.contains(point),point+"\n"+map);
    }
    @Test void frontendRejectsForwardStateAndEscapingUninitializedThis() throws Exception {
        RejectionBatch.reject(temp.resolve("frontend"), List.of(
                "class C(){print(n);Integer n=1;} shared void run(){}",
                "void take(C c){}class C(){take(this);} shared void run(){}",
                """
                class Parent(shared Integer count) {}
                class Child() extends Parent(count) {}
                shared void run() {}
                """,
                """
                class Token() {}
                Token escape(Child child) => Token();
                abstract class Parent<T>(T seed) {}
                class Child() extends Parent<Token>(escape(this)) {}
                shared void run() {}
                """,
                """
                class Token() {}
                class Other() {}
                class Box<T>(shared T item) {}
                abstract class Parent<T>(shared T stored) {}
                class Wrong(Box<Other> incoming) extends Parent<Box<Token>>(incoming) {}
                """,
                """
                class Token() {}
                abstract class Parent<T>(shared T stored) {}
                void construct() { Parent<Token>(Token()); }
                """),
                d -> d.origin() == Diagnostic.Origin.SEMANTIC && switch (d.sourceName()) {
                    case "case2/test.ceylon" -> d.line() == 2 && d.column() == 30
                            && d.message().contains("inherited member may not be used in extends clause");
                    case "case3/test.ceylon" -> d.line() == 4 && d.column() == 44
                            && d.message().contains("leaks 'this' reference");
                    case "case4/test.ceylon" -> d.line() == 5 && d.column() == 61
                            && d.message().contains("is not assignable");
                    case "case5/test.ceylon" -> d.line() == 3
                            && d.message().contains("abstract class may not be instantiated");
                    default -> true;
                });
    }
    @Test void untakenInitializerAndMemberEachRejectOpaquePrinting() throws Exception {
        // Separate sources ensure neither branch can hide the other regression.
        RejectionBatch.reject(temp.resolve("untaken"), List.of(
                "class C<T>(T item){if(false){print(item);}} shared void run(){}",
                "class C<T>(T item){shared void unused(){if(false){print(item);}}} shared void run(){}"),
                d -> d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("stringification"));
    }
    @Test void topLevelValueRefusalsPrecedeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("top-level-values"), List.of(
                "shared variable Integer writable = 0;",
                "shared late String delayed;",
                "shared String byBlock { return \"x\"; }",
                "shared Object opaque = 1;",
                "shared String unused = className(null);"),
                d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
                    case "case0/test.ceylon", "case1/test.ceylon" -> d.message().contains("immutable declaration");
                    case "case2/test.ceylon" -> d.message().contains("Only top-level functions");
                    case "case3/test.ceylon" -> d.message().contains("Unsupported JVM scalar type");
                    case "case4/test.ceylon" -> d.message().contains("className requires an explicit language runtime");
                    default -> false;
                });
    }
    @Test void ordinaryObjectInitializationUsesFrontendStateChecks() throws Exception {
        RejectionBatch.reject(temp.resolve("object-state"), List.of("""
                object leaked {
                    shared String first = later;
                    shared String later = "late";
                }
                """, """
                void escape(Object objectValue) {}
                object leaked { escape(this); }
                """),
                d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.line() == 2
                        && (d.sourceName().startsWith("case0/") && d.message().contains("forward reference")
                            || d.sourceName().startsWith("case1/") && d.message().contains("leaks 'this' reference")));
    }
    @Test void ordinaryObjectInheritanceRefusalsPrecedeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("object-inheritance"), List.of("""
                class Parent() {}
                object child extends Parent() {}
                """, """
                interface ChildView { shared formal String text; }
                object child satisfies ChildView { shared actual String text => "x"; }
                """, "object child extends Basic() {}"),
                d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
                    case "case0/test.ceylon" -> d.line() == 2 && d.message().contains("enumerated base");
                    case "case1/test.ceylon" -> d.line() == 2 && d.message().contains("implicit Basic superclass");
                    case "case2/test.ceylon" -> d.line() == 1 && d.message().contains("enumerated base");
                    default -> false;
                });
    }
    @Test void constructorParameterSlotsCountNumericWidth() throws Exception {
        String parameters=String.join(",",java.util.stream.IntStream.range(0,127).mapToObj(i->"Float p"+i).toList());
        String arguments=String.join(",",java.util.Collections.nCopies(127,"1.0"));
        objects.execute("class Full("+parameters+"){shared Float last=>p126;} shared void run(){print(Full("+arguments+").last);}","1.0\n");
        String tooMany=parameters+",Float extra";
        String mixed=String.join(",",java.util.stream.IntStream.range(0,126).mapToObj(i->"Float p"+i).toList())+",Integer whole,Boolean flag";
        RejectionBatch.reject(temp.resolve("wide-constructors"),List.of("class TooWide("+tooMany+"){}","class Mixed("+mixed+"){}"),
            d->d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.message().contains("Constructor exceeds JVM parameter-slot limit"));
    }

}
