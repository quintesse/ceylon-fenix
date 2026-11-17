package org.eclipse.ceylon.fenix.jvm;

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
                "void take(C c){}class C(){take(this);} shared void run(){}"),
                d -> d.origin()==Diagnostic.Origin.SEMANTIC);
    }
    @Test void untakenInitializerAndMemberEachRejectOpaquePrinting() throws Exception {
        // Separate sources ensure neither branch can hide the other regression.
        RejectionBatch.reject(temp.resolve("untaken"), List.of(
                "class C<T>(T item){if(false){print(item);}} shared void run(){}",
                "class C<T>(T item){shared void unused(){if(false){print(item);}}} shared void run(){}"),
                d -> d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("stringification"));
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
