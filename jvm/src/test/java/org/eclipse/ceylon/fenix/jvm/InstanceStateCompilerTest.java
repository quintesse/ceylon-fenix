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
        Path root=Path.of("../specs/experiments/014-instance-state");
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
    @Test void frontendRulesAndAdjacentExclusionsRemainBarriers() throws Exception {
        for(String bad:List.of("class C(){shared variable Integer n=0;}",
                "class C(){late Integer n;}","class C(){late variable Integer n;shared void bad(){print(n);n=2;}}","class C(){Integer n;n=1;}",
                "class C(){variable Integer n=0;shared void put(C other){other.n=1;}}",
                "class C(){return;}","class C<T>(T x){print(x);}","class C<T>(T x){shared void show(){print(x);}}"))
            objects.rejected(bad+" shared void run(){}",Diagnostic.Origin.UNSUPPORTED);
        for(String bad:List.of("class C(){print(n);Integer n=1;}",
                "void take(C c){}class C(){take(this);}"))
            objects.rejected(bad+" shared void run(){}",Diagnostic.Origin.SEMANTIC);
    }
    @Test void actualFilePackageDeclarationPermutationsRejectBeforeEmission() throws Exception {
        for(int permutation=0;permutation<4;permutation++){
            String pkg=permutation%2==0?"a":"z";
            String bad="shared class Bad<T>(T x){print(x);}";
            String good="shared Integer valid()=>1;";
            var units=List.of(new SourceUnit(pkg+"/"+(permutation<2?"A":"Z")+".ceylon",pkg,
                    permutation%2==0?bad+good:good+bad),new SourceUnit("entry.ceylon","","shared void run(){}"));
            var result=CeylonJvmCompiler.compile(units,new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("reject"+permutation)),
                    app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");});
            assertFalse(result.successful());assertTrue(result.artifacts().isEmpty());
            assertTrue(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()==1&&d.column()>0));
        }
    }
}
