package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** M13's logical applied types remain distinct from their private erased carriers. */
class GenericReferenceCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;

    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }

    @Test void originalNaturalOrderFunctionsAndOrdinaryBoundBodiesExecute() throws Exception {
        var result=objects.execute("""
            import ceylon.language { asc=increasing, desc=decreasing }
            class Rank(shared Integer n) satisfies Comparable<Rank> {
                shared actual Comparison compare(Rank other) { print(n); if(n<other.n){return smaller;} if(n>other.n){return larger;} return equal; }
            }
            class Constant() satisfies Comparable<Constant> { shared actual Comparison compare(Constant other)=>larger; }
            Rank mark(String label,Integer n) {print(label);return Rank(n);}
            Comparison back<T>(T a,T b) given T satisfies Comparable<T> { print("ordered"); return b<=>a; }
            T pick<T>(T a,T b) given T satisfies Comparable<T> => if(a!=a || b<a) then b else a;
            Comparison down(Rank x,Rank y)=>decreasing(x,y);
            Comparison applyTo(Comparison(Rank,Rank) f,Rank x,Rank y)=>f(x,y);
            T echo<T>(String label,T x) {print(label);return x;}
            T lazy<T>(T a,T b) given T satisfies Comparable<T> => if(a!=a) then echo("yes",b) else echo("no",a);
            class Override() satisfies Comparable<Override> {
                shared actual Comparison compare(Override other) => equal;
                shared actual Boolean smallerThan(Override other) {print("strict smaller");return true;}
                shared actual Boolean largerThan(Override other) {print("strict larger");return true;}
            }
            class Score(shared String label,shared Integer n,shared Boolean reflexive) satisfies Comparable<Score> {
                shared actual Boolean equals(Object that) {print("eq " + label);return reflexive;}
                shared actual Comparison compare(Score other) {print("cmp " + label);if(n<other.n){return smaller;}if(n>other.n){return larger;}return equal;}
            }
            shared void run() {
                print(asc(mark("left",1),mark("right",2)) === smaller);
                print(desc<Rank>(mark("left",1),mark("right",2)) === larger);
                print(asc(Rank(2),Rank(2)) === equal);
                print(back(Constant(),Constant()) === larger);
                print(asc(Constant(),Constant()) === larger);print(desc(Constant(),Constant()) === larger);
                value a=Rank(1); value b=Rank(2); print(pick(a,b)===a);
                value lo=Score("lo",1,true);value hi=Score("hi",2,true);value tie=Score("tie",1,true);value odd=Score("odd",3,false);
                print(smallest(hi,lo)===lo);print(largest(lo,hi)===hi);print(smallest(lo,tie)===lo);print(largest(lo,tie)===lo);
                print(smallest(odd,hi)===hi);print(largest(odd,hi)===hi);
                print(applyTo(down,Rank(1),Rank(2))===larger);
                print(lazy(odd,hi)===hi);print(lazy(lo,hi)===lo);
                value first=Override();value second=Override();print(smallest(first,second)===second);print(largest(first,second)===second);
            }
            """, "left\nright\n1\ntrue\nleft\nright\n2\ntrue\n2\ntrue\nordered\ntrue\ntrue\ntrue\n2\ntrue\neq hi\ncmp lo\ntrue\neq lo\ncmp hi\ntrue\neq lo\ncmp tie\ntrue\neq lo\ncmp tie\ntrue\neq odd\ntrue\neq odd\ntrue\n2\ntrue\neq odd\nyes\ntrue\neq lo\nno\ntrue\nstrict smaller\ntrue\nstrict larger\ntrue\n");
        String map=Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv"));
        for(var source:List.of("byIncreasing.ceylon\t44\t","byDecreasing.ceylon\t44\t","smallest.ceylon\t29\t","largest.ceylon\t29\t")) assertTrue(map.contains(source),map);
    }

    @Test void recursiveInputProtocolAndOriginalDefaultsExecute() throws Exception {
        var result = objects.execute("""
            class Rank(shared Integer n) satisfies Comparable<Rank> {
                shared actual Comparison compare(Rank other) {
                    print("compare");
                    if (n < other.n) { return smaller; }
                    if (n > other.n) { return larger; }
                    return equal;
                }
            }
            Comparable<Rank> viewed(Rank rank) => rank;
            shared void run() {
                value low = Rank(1);
                value high = Rank(2);
                print(viewed(low).compare(high).string);
                print(viewed(high).largerThan(low));
                print(low.smallerThan(high));
                print(viewed(low).notSmallerThan(low));
                print(high.notLargerThan(low));
            }
            """, "compare\nsmaller\ncompare\ntrue\ncompare\ntrue\ncompare\ntrue\ncompare\nfalse\n");
        var classes = objects.helper.classes(result);
        String protocol = objects.helper.tool("javap", "-classpath", classes.toString(), "-c", "-p", "-s",
                CeylonJvmCompiler.MAIN_CLASS + "$$t1").output();
        assertEquals(4, protocol.lines().filter(line -> line.contains("invokeinterface")).count(), protocol);
        assertEquals(4, protocol.lines().filter(line -> line.contains("$instance:")).count(), protocol);
        assertEquals(5, protocol.lines().filter(line -> line.contains("descriptor: (Ljava/lang/Object;)")).count(), protocol);
        String concrete = objects.helper.tool("javap", "-classpath", classes.toString(), "-c", "-p",
                CeylonJvmCompiler.MAIN_CLASS + "$$t0").output();
        assertEquals(1, concrete.lines().filter(line -> line.contains("checkcast")).count(), concrete);
    }

    @Test void recursiveProtocolsPreserveDispatchTruthTableAndEvaluation() throws Exception {
        var result = objects.execute("""
            interface Order<in T> given T satisfies Order<T> {
                shared formal Comparison relation(T other);
                shared default Boolean above(T other) => relation(other) === larger;
            }
            class Ticket(shared Integer n) satisfies Order<Ticket> {
                shared actual Comparison relation(Ticket other) {
                    if (n < other.n) { return smaller; }
                    if (n > other.n) { return larger; }
                    return equal;
                }
            }
            Boolean higher(Order<Ticket> lhs, Ticket rhs) => lhs.above(rhs);
            class Rank(shared Integer n) satisfies Comparable<Rank> {
                shared actual Comparison compare(Rank other) {
                    print("compare");
                    if (n < other.n) { return smaller; }
                    if (n > other.n) { return larger; }
                    return equal;
                }
            }
            class Reverse(shared Integer n) satisfies Comparable<Reverse> {
                shared actual Comparison compare(Reverse other) => equal;
                shared actual Boolean largerThan(Reverse other) { print("override"); return true; }
            }
            void row(Comparable<Rank> a, Rank b) {
                print(a.largerThan(b)); print(a.smallerThan(b));
                print(a.notSmallerThan(b)); print(a.notLargerThan(b));
            }
            Reverse mark(String label) { print(label); return Reverse(1); }
            Comparable<Reverse> reverse(Reverse x) => x;
            shared void run() {
                value a = Ticket(1); value b = Ticket(2); print(higher(b,a)); print(higher(a,b));
                row(Rank(1),Rank(2)); row(Rank(1),Rank(1)); row(Rank(2),Rank(1));
                print(mark("recv").smallerThan(mark("arg")));
                print(false && mark("skip1").largerThan(mark("skip2")));
                value r = Reverse(0); print(reverse(r).largerThan(r));
                value bound = reverse(r).largerThan; print(bound(r));
                print(reverse(r).smallerThan(r));
            }
            """, "true\nfalse\n"
                + "compare\nfalse\ncompare\ntrue\ncompare\nfalse\ncompare\ntrue\n"
                + "compare\nfalse\ncompare\nfalse\ncompare\ntrue\ncompare\ntrue\n"
                + "compare\ntrue\ncompare\nfalse\ncompare\ntrue\ncompare\nfalse\n"
                + "recv\narg\nfalse\nfalse\noverride\ntrue\noverride\ntrue\nfalse\n");
        String map = Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv"));
        for (int line : List.of(98,104,110,116))
            assertTrue(map.lines().anyMatch(row -> row.contains("/Comparable.ceylon\t" + line + "\t")), map);
        String generated = Files.readString(objects.helper.classes(result).getParent().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(generated.contains("$input"), generated);
        // The original four defaults are emitted once, shared by both applications.
        assertEquals(5, generated.lines().filter(line -> line.contains("default boolean")).count(), generated);
    }

    @Test void comparisonOperatorsUseOriginalVirtualSlotsAndCanonicalResults() throws Exception {
        var result = objects.execute("""
            import ceylon.language { Ordering=Comparable }
            class Rank(shared Integer n) satisfies Ordering<Rank> {
                shared actual Comparison compare(Rank other) {
                    print("compare");
                    if(n<other.n){return smaller;} if(n>other.n){return larger;} return equal;
                }
            }
            class Marked() satisfies Comparable<Marked> {
                shared actual Comparison compare(Marked other){print("unexpected");return equal;}
                shared actual Boolean smallerThan(Marked other){print("less");return true;}
                shared actual Boolean largerThan(Marked other){print("greater");return false;}
                shared actual Boolean notLargerThan(Marked other){print("at most");return false;}
                shared actual Boolean notSmallerThan(Marked other){print("at least");return true;}
            }
            void row(Ordering<Rank> a, Rank b){print(a<b);print(a>b);print(a<=b);print(a>=b);}
            Ordering<Rank> viewed(Rank a)=>a;
            Rank mark(String label,Integer n){print(label);return Rank(n);}
            Comparable<Marked> marked(Marked a)=>a;
            shared void run(){
                row(Rank(1),Rank(2));row(Rank(1),Rank(1));row(Rank(2),Rank(1));
                print((Rank(1)<=>Rank(2))===smaller);
                print((viewed(Rank(1))<=>Rank(1))===equal);
                print((Rank(2)<=>Rank(1))===larger);
                print((viewed(mark("left",1))<=>mark("right",2)).reversed.string);
                value a=Marked();print(marked(a)<a);print(a>a);print(marked(a)<=a);print(a>=a);
                print(false && mark("skipped",1)<Rank(2));
                print(true || mark("skipped",1)>=Rank(2));
            }
            """, "compare\ntrue\ncompare\nfalse\ncompare\ntrue\ncompare\nfalse\n"
                + "compare\nfalse\ncompare\nfalse\ncompare\ntrue\ncompare\ntrue\n"
                + "compare\nfalse\ncompare\ntrue\ncompare\nfalse\ncompare\ntrue\n"
                + "compare\ntrue\ncompare\ntrue\ncompare\ntrue\nleft\nright\ncompare\nlarger\n"
                + "less\ntrue\ngreater\nfalse\nat most\nfalse\nat least\ntrue\nfalse\ntrue\n");
        String map=Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t"), map);
        for(int line:List.of(98,104,110,116))
            assertTrue(map.lines().anyMatch(row->row.contains("/Comparable.ceylon\t"+line+"\t")),map);
    }

    @Test void recursiveProtocolsRejectOutsideDomainBeforeEmission() throws Exception {
        String rank = "class Rank() satisfies Comparable<Rank> { shared actual Comparison compare(Rank other)=>equal; } ";
        var badSources = new ArrayList<SourceUnit>();
        int index = 0;
        for (String bad : List.of(
                "class Foreign() satisfies Comparable<Rank> { shared actual Comparison compare(Rank other)=>equal; }",
                "Comparable<String> bad(String x)=>x;",
                "class Box<T>(shared T item){} Box<Comparable<String>> bad(Box<Comparable<String>> x)=>x;",
                "T constrained<T>(T x) given T satisfies Comparable<T> =>x;",
                "Comparison back<T>(T x,T y) given T satisfies Comparable<T> => x<=>y; Comparison bad()=>back(\"A\",\"B\");",
                "Comparison back<T>(T x,T y) given T satisfies Comparable<T> => x<=>y; Comparison bad<T>(T x,T y) given T satisfies Comparable<T> => back(x,y);",
                "Comparison bad<T>(T x,T y) given T satisfies Comparable<T> {print(x);return x<=>y;}",
                "T bad<T>(T x,T y) given T satisfies Comparable<T> => if(x<=y) then x else y;",
                "T scoped<T>(T x,T y) given T satisfies Comparable<T> => (x!=x) then y else x;",
                "String? maybe()=>null; T scoped<T>(T x,T y) given T satisfies Comparable<T> => if(exists s=maybe()) then y else x;",
                "Comparison bad<T>(T x,T y) given T satisfies Comparable<T> {value f=()=>x<=>y; return equal;}",
                "Boolean bad(Object x)=>true;",
                "class EqualsRank() satisfies Comparable<EqualsRank>{shared actual Comparison compare(EqualsRank x)=>equal;shared actual Boolean equals(Object that){print(that);return true;}}",
                "void bad(){value f=increasing<Rank>;}",
                "Rank bad(Boolean b,Rank x,Rank y)=> if(b) then x else y;",
                "import ceylon.language { byIncreasing }",
                "Comparison bad<T>(T x,T y) given T satisfies Comparable<T> {print(x==y);return x<=>y;}",
                "class Token(){} interface Narrow<in T> given T satisfies Narrow<T>{shared formal Token relation(T other); shared default \\Itrue known(T other)=>true;} class NarrowRank() satisfies Narrow<NarrowRank>{shared actual Token relation(NarrowRank other)=>Token();}",
                "class Token(){} interface Narrow<in T> given T satisfies Narrow<T>{shared formal Token relation(T other); shared default \\Ifalse known(T other)=>false;} class NarrowRank() satisfies Narrow<NarrowRank>{shared actual Token relation(NarrowRank other)=>Token();}",
                "interface Other<in T> given T satisfies Comparable<T> {shared formal Comparison compare(T other);}",
                "interface Sink<T> {shared formal String receive(T x);} class Text(){} class Printer() satisfies Sink<Text>{shared actual String receive(Text x)=>\"x\";}",
                "Boolean bad()=> \"A\" < \"B\";")) {
            String pkg = "bad" + index++;
            badSources.add(new SourceUnit(pkg + "/bad.ceylon", pkg, (bad.startsWith("import ")?bad+rank:rank+bad)));
        }
        var batch = new ArrayList<>(badSources);
        batch.add(new SourceUnit("entry.ceylon", "app", "shared void run(){}"));
        Path output = temp.resolve("rejected-protocols");
        var rejected = CeylonJvmCompiler.compile(batch, new JvmCompileOptions(new EntryPoint("app","run"), output),
                app -> { throw new AssertionError("Unsupported protocol batch reached emission"); },
                stage -> { throw new AssertionError("Unsupported protocol batch reached publication"); });
        assertFalse(rejected.successful()); assertFalse(Files.exists(output));
        for (var bad : badSources)
            assertTrue(rejected.diagnostics().stream().anyMatch(d -> d.sourceName().equals(bad.sourceName())
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.line() > 0 && d.column() > 0),
                    bad.sourceName() + rejected.diagnostics());
        objects.rejected("void bad(){print(1 <=> 2);} shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
        objects.rejected(rank + "void bad(){print(Rank() <= Rank() < Rank());} shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
        objects.rejected(rank + "class Other(){} shared void run(){print(Rank() < Other());}", Diagnostic.Origin.SEMANTIC);
        objects.rejected("interface Order<in T> given T satisfies Order<T>{shared formal Comparison compare(T x);}" +
                "class K() satisfies Order<K>{shared actual Comparison compare(K x)=>equal;} shared void run(){print(K()<K());}", Diagnostic.Origin.SEMANTIC);
        objects.rejected(rank + "class Other(){} shared void run(){Rank().largerThan(Other());}", Diagnostic.Origin.SEMANTIC);
    }

    @Test void comparableSelectionIsDirectionalAndOriginOwned() throws Exception {
        for (String source : List.of("import ceylon.language { Ordering=Comparable } shared void run(){}",
                "shared void run(){print(equal.string);}", "shared void run(){print(1<2);print(2>2);print(1<=1);print(1>=2);}",
                "interface Comparable<in T> given T satisfies Comparable<T>{shared formal Comparison relation(T x);}" +
                " class K() satisfies Comparable<K>{shared actual Comparison relation(K x)=>equal;} shared void run(){}")) {
            var output = temp.resolve("selection" + objects.helper.sequence++);
            var result = CeylonJvmCompiler.compile(List.of(new SourceUnit(
                    org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparableUnit.SOURCE, "app", source)),
                    new JvmCompileOptions(new EntryPoint("app","run"), output));
            assertTrue(result.successful(), result.diagnostics().toString());
            var map = Files.readString(output.resolve("source-map.tsv"));
            boolean original = source.startsWith("import");
            assertEquals(original, map.lines().anyMatch(row -> row.split("\t")[1].equals(
                    org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparableUnit.SOURCE)), map);
            assertEquals(original || source.contains("equal"), map.contains("/Comparison.ceylon\t"), map);
            for(var name:List.of("byIncreasing","byDecreasing","smallest","largest")) assertFalse(map.contains("/"+name+".ceylon\t"),map);
            assertTrue(map.contains("user:" + org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparableUnit.SOURCE), map);
        }
    }

    @Test void naturalOrderImportSelectionIsOwnerBoundAndDirectional() throws Exception {
        for (var name:List.of("increasing","decreasing","smallest","largest")) {
            var output=temp.resolve("owner-"+name);
            String source="import ceylon.language {chosen="+name+"} shared void run(){}";
            var pin=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d->d.name().equals(name)).findFirst().orElseThrow();
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit(pin.source(),"app",source)),new JvmCompileOptions(new EntryPoint("app","run"),output));
            assertTrue(result.successful(),result.diagnostics().toString());
            String map=Files.readString(output.resolve("source-map.tsv"));
            assertTrue(map.contains(pin.source()+"\t"),map);
            assertTrue(map.contains("user:"+pin.source()+"\t"),map);
            assertTrue(map.contains("/Comparable.ceylon\t"),map);assertTrue(map.contains("/Comparison.ceylon\t"),map);
            for(var other:org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS)
                if(org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.naturalOrderName(other.name()) && !other.name().equals(name)) assertFalse(map.contains(other.source()+"\t"),map);
            assertFalse(map.contains("/Iterable.ceylon\t"),map);
        }
    }

    @Test void finishedSurvivesGenericStorageCallsAndOriginalPredicates() throws Exception {
        objects.execute("""
            T carry<T>(T x) => x;
            class Box<T>(shared T item) {}
            Finished end() => finished;
            shared void run() {
                value saved = Box<Finished>(carry<Finished>(end()));
                print(saved.item.string);
                print(not<Finished>((Finished x) => x === finished)(finished));
                value order = Box<Comparison>(carry<Comparison>(smaller));
                print(order.item.reversed.string);
                print(order.item.reversed.reversed === smaller);
            }
            """, "finished\nfalse\nlarger\ntrue\n");
    }

    @Test void allFourCheckpointsExecuteWithOneBodyPerDeclaration() throws Exception {
        var result = objects.execute("""
            interface Named { shared formal String name; }
            class Label(shared actual String name) satisfies Named {}
            class Other(shared actual String name) satisfies Named {}
            T carry<T>(T item) => item;
            X first<X,Y>(X left, Y right) => left;
            class Box<T>(shared T item) {}
            shared void run() {
                Label a=Label("a"); print(Box<Label>(carry<Label>(a)).item.name);
                carry(a); Other b=Other("b"); print(first(b,a).name);
                value nested=Box<Box<Label>>(Box<Label>(a)); print(nested.item.item.name);
                print(42); print(true); print("text");
            }
            """, "a\nb\na\n42\ntrue\ntext\n");
        try (var files = Files.walk(objects.helper.classes(result))) {
            assertEquals(5, files.filter(p -> p.toString().endsWith(".class")).count());
        }
    }

    @Test void canonicalCandidateExecutesAndJavacSuppliesOnlyResultBridge() throws Exception {
        var api = new SourceUnit("api/Source.ceylon", "api", """
            shared interface Named { shared formal String name; }
            shared interface Source<out T> { shared formal T item; shared default T read()=>item; }
            shared interface Forward<out T> satisfies Source<T> {}
            """);
        var impl = new SourceUnit("impl/Box.ceylon", "impl", """
            import api { Named, Source, Forward }
            shared class Label(shared actual String name) satisfies Named {}
            shared class Box<T>(shared actual T item) satisfies Forward<T> {}
            shared class Fixed(shared actual Label item) satisfies Source<Label> {}
            """);
        var app = new SourceUnit("app/run.ceylon", "app", """
            import api { Named, Source } import impl { Label, Box, Fixed }
            T carry<T>(T item)=>item; T first<T>(T left,T right)=>left;
            Label mark(String tag){print(tag);return Label(tag);}
            Source<Label> receiver(Source<Label> source){print("receiver");return source;}
            shared void run(){
              value box=Box<Label>(mark("create")); Source<Label> exact=box; Source<Named> wide=exact;
              print(wide.read().name); print(receiver(exact).item.name); print(carry<Label>(mark("carry")).name);
              print(first(mark("left"),mark("right")).name); value nested=Box<Box<Label>>(box);
              print(nested.item.item.name); Source<Label> fixed=Fixed(Label("fixed")); print(fixed.read().name);
              print(false&&receiver(exact).read().name=="BAD"); if(false){print(receiver(exact).item.name);}
            }
            """);
        Path output=temp.resolve("canonical");
        var result=CeylonJvmCompiler.compile(List.of(app,impl,api),new JvmCompileOptions(new EntryPoint("app","run"),output));
        assertTrue(result.successful(),result.diagnostics().toString());
        var execution=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,execution.exit(),execution.output());
        assertEquals("create\ncreate\nreceiver\ncreate\ncarry\ncarry\nleft\nright\nleft\ncreate\nfixed\nfalse\n",execution.output());
        try(var files=Files.walk(objects.helper.classes(result))) {
            assertEquals(7,files.filter(p->p.toString().endsWith(".class")).count());
        }
        String fixed=objects.helper.tool("javap","-classpath",objects.helper.classes(result).toString(),"-p","-s",
                CeylonJvmCompiler.MAIN_CLASS+"$$t5").output();
        assertTrue(fixed.contains("descriptor: ()Ljava/lang/Object;"),fixed);
        assertTrue(fixed.contains("descriptor: ()Lorg/eclipse/ceylon/fenix/generated/Program$$t3;"),fixed);
    }

    @Test void invariantApplicationsRemainLogicalAndCovariantProducerUpcastsWork() throws Exception {
        objects.execute("""
            interface Named {shared formal String name;}
            class Label(shared actual String name) satisfies Named {}
            interface Source<out T>{shared formal T item;}
            class Box<T>(shared actual T item) satisfies Source<T>{}
            Source<Named> widen(Source<Label> source)=>source;
            shared void run(){Box<Label> box=Box<Label>(Label("ok")); print(widen(box).item.name);}
            ""","ok\n");
        objects.rejected("""
            interface Named {shared formal String name;} class Label(shared actual String name) satisfies Named {}
            class Box<T>(shared T item) {} shared void run(){Box<Label> a=Box<Label>(Label("x")); Box<Named> b=a;}
            """, Diagnostic.Origin.SEMANTIC);
    }

    @Test void aliasesSameSpelledTypesAndSourceOrdersKeepApplicationIdentity() throws Exception {
        var left=new SourceUnit("left/Types.ceylon","left","""
            shared class Item(shared String name){} shared class Box<T>(shared T item){}
            """);
        var right=new SourceUnit("right/Types.ceylon","right","""
            shared class Item(shared String name){} shared class Box<T>(shared T item){}
            """);
        var app=new SourceUnit("app/run.ceylon","app","""
            import left { LItem=Item, LBox=Box } import right { RItem=Item, RBox=Box }
            T carry<T>(T item)=>item;
            shared void run(){LBox<LItem> l=LBox<LItem>(LItem("left"));RBox<RItem> r=RBox<RItem>(RItem("right"));
            print(carry(l.item).name);print(carry(r.item).name);}
            """);
        for(var batch:List.of(List.of(left,right,app),List.of(app,right,left))) {
            var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("alias"+objects.helper.sequence++)));
            assertTrue(result.successful(),result.diagnostics().toString());
            var execution=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
            assertEquals("left\nright\n",execution.output());
        }
    }

    @Test void genericPrintBodiesFailBeforeEmissionEvenWhenUnusedOrInMixedBatches() throws Exception {
        var valid = new SourceUnit("valid.ceylon", "", "void valid(){print(42);print(true);print(\"text\");}");
        for (String invocation : List.of("show(Label());", "")) {
            var bad = new SourceUnit("bad.ceylon", "", """
                class Label() {}
                void show<T>(T x) { print(x); }
                shared void run() { %s }
                """.formatted(invocation));
            for (var batch : List.of(List.of(bad), List.of(valid, bad), List.of(bad, valid))) {
                Path output = temp.resolve("generic-print-" + objects.helper.sequence++);
                var result = CeylonJvmCompiler.compile(batch,
                        new JvmCompileOptions(new EntryPoint("", "run"), output),
                        app -> { throw new AssertionError("Generic print reached emission"); },
                        stage -> { throw new AssertionError("Generic print reached publication"); });
                assertFalse(result.successful());
                assertTrue(result.artifacts().isEmpty());
                assertFalse(Files.exists(output));
                assertEquals(1, result.diagnostics().size(), result.diagnostics().toString());
                var diagnostic = result.diagnostics().getFirst();
                assertEquals(Diagnostic.Origin.UNSUPPORTED, diagnostic.origin());
                assertEquals("bad.ceylon", diagnostic.sourceName());
                assertEquals(2, diagnostic.line());
                assertEquals(21, diagnostic.column());
                assertTrue(diagnostic.message().contains("stringification"), diagnostic.message());
            }
        }
    }



    @Test void stringsUseExistingBoxesDispatchAndBoundRecovery() throws Exception {
        var result = objects.execute("""
            import ceylon.language {Text=String}
            interface Source<out T>{shared formal T item;shared default T read()=>item;}
            class Box<T>(shared actual T item) satisfies Source<T>{}
            class Fixed(shared actual Text item) satisfies Source<Text>{}
            T carry<T>(T x)=>x;
            shared void run(){value b=Box(Box<Text>(carry("stored")));print(b.item.item);
                Source<Text> s=Fixed("dispatch");print(s.read());value f=s.read;print(f());
                print(Box<Text>("").item);print(carry<Text>("a😀"));}
            """, "stored\ndispatch\ndispatch\n\na😀\n");
        // Observe the transport contract without pinning generated private names.
        try (var loader = new java.net.URLClassLoader(
                new java.net.URL[]{objects.helper.classes(result).toUri().toURL()}, null)) {
            var program = loader.loadClass(result.mainClass());
            var box = Arrays.stream(program.getDeclaredClasses())
                    .filter(c -> Arrays.stream(c.getDeclaredFields()).anyMatch(f -> f.getType()==Object.class))
                    .findFirst().orElseThrow();
            var constructor = box.getDeclaredConstructor(Object.class); constructor.setAccessible(true);
            var read = Arrays.stream(box.getDeclaredMethods())
                    .filter(m -> m.getParameterCount()==0 && m.getReturnType()==Object.class).findFirst().orElseThrow();
            read.setAccessible(true);
            for (String value : List.of(new String(""), new String("same"), new String("same"), new String("a😀")))
                assertSame(value, read.invoke(constructor.newInstance(value)));
        }
    }


}
