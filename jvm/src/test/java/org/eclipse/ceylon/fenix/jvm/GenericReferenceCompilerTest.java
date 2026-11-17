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

    @Test void projectedComparatorsAndClosedFunctionValuesExecute() throws Exception {
        objects.execute("""
            class Rank(shared Integer n) satisfies Comparable<Rank> {
                shared actual Comparison compare(Rank other) { print("cmp ``n`` ``other.n``"); if(n<other.n){return smaller;}if(n>other.n){return larger;}return equal; }
            }
            class Row(shared String label,shared Rank rank){}
            Rank(Row) choose(String tag) {print("make "+tag);return (Row row){print(tag+" "+row.label);return row.rank;};}
            T echo<T>(T x) {print("echo");return x;}
            Comparison renamed<E,K>(K project(E e))(E x,E y) given K satisfies Comparable<K> => project(x)<=>project(y);
            Comparison valued<E,K>(K(E) project)(E x,E y) given K satisfies Comparable<K> => project(y)<=>project(x);
            shared void run(){
                value x=Rank(1);value y=Rank(2);
                value keep=identity<Rank>;value back=decreasing<Rank>;value factory=byIncreasing<Row,Rank>;value note=echo<Rank>;
                print("references ready");print(identity(x)===x);print(keep(y)===y);print(identity<String>("text"));print(note(x)===x);print(back(x,y)===larger);
                value order=factory(choose("ref"));print(order(Row("x",x),Row("y",y))===smaller);
                print(renamed(choose("ordinary"))(Row("x",x),Row("y",y))===smaller);
                print(valued(choose("value"))(Row("x",x),Row("y",y))===larger);
                print(byDecreasing(choose("down"))(Row("x",x),Row("y",y))===larger);
            }
            """, "references ready\ntrue\ntrue\ntext\necho\ntrue\ncmp 2 1\ntrue\nmake ref\nref x\nref y\ncmp 1 2\ntrue\nmake ordinary\nordinary x\nordinary y\ncmp 1 2\ntrue\nmake value\nvalue y\nvalue x\ncmp 2 1\ntrue\nmake down\ndown y\ndown x\ncmp 2 1\ntrue\n");
    }

    @Test void projectedClosedTransportsAndReferenceAdaptersExecute() throws Exception {
        objects.execute("""
            class Rank() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>larger;}
            class Other() satisfies Comparable<Other>{shared actual Comparison compare(Other x)=>larger;}
            class Box<T>(shared T item){}
            Comparison compareWith(Comparison(Rank,Rank) f,Rank x)=>f(x,x);
            Rank roundTrip(Rank(Rank) f,Rank x)=>f(x);
            T echo<T>(T x)=>x;
            T hold<T>(T x)(T y)=>x;
            Comparison(Rank,Rank)(Rank(Rank)) forward(Comparison(Rank,Rank)(Rank(Rank)) f)=>f;
            shared void run(){
                value x=Rank();value y=Other();
                print(compareWith(decreasing<Rank>,x)===larger);print(roundTrip(identity<Rank>,x)===x);
                value up=byIncreasing<String,Rank>((String s)=>x);value down=byDecreasing<String,Other>((String s)=>y);
                print(up("a","b")===larger);print(down("a","b")===larger);print(up("c","d")===larger);
                value box=Box<Rank>(x);value keep=identity<Box<Rank>>;print(keep(box)===box);print(identity<Box<Rank>>(box)===box);
                value text=identity<String>;print(text("text"));value note=echo<Other>;print(note(y)===y);
                value saved=hold<Rank>;value stage=saved(x);print(stage(Rank())===x);
                value boxed=byIncreasing<Box<Rank>,Rank>((Box<Rank> b)=>b.item);print(boxed(box,box)===larger);
                value projected=byIncreasing<Box<out Rank>,Rank>((Box<out Rank> b)=>b.item);print(projected(box,box)===larger);
                value factory=forward(byDecreasing<Rank,Rank>);print(factory(identity<Rank>)(x,x)===larger);
            }
            """, "true\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\ntext\ntrue\ntrue\ntrue\ntrue\ntrue\n");
    }

    @Test void exactBooleanSingletonCallableControlsExecute() throws Exception {
        objects.execute("""
            \\Itrue yes<T>(T x)=>true;
            \\Ifalse no<T>(T x)=>false;
            Boolean general<T>(T x)=>true;
            \\Itrue exactTrue(\\Itrue(String) f)=>f("text");
            \\Ifalse exactFalse(\\Ifalse(String) f)=>f("text");
            Boolean exactBoolean(Boolean(String) f)=>f("text");
            T select<T>(\\Itrue flag,T x)=>x;
            T choose<T>()(Boolean flag,T x)=>x;
            T truth<T>()(\\Itrue flag,T x)=>x;
            String exactInput(String(\\Itrue,String) f)=>f(true,"input");
            String exactStage(String(Boolean,String)() f)=>f()(true,"stage");
            String exactTrueStage(String(\\Itrue,String)() f)=>f()(true,"true stage");
            \\Itrue(String) relay<T>(\\Itrue(String) f,T x)=>f;
            shared void run(){
                \\Itrue(String) saved=yes<String>;\\Ifalse(String) stored=no<String>;
                print(exactTrue(yes<String>));print(exactTrue(saved));print(exactFalse(no<String>));print(exactFalse(stored));
                print(exactBoolean(general<String>));print(exactInput(select<String>));
                print(exactStage(choose<String>));print(exactTrueStage(truth<String>));
                print(exactTrue(relay<String>(saved,"x")));
            }
            """, "true\ntrue\nfalse\nfalse\ntrue\ninput\nstage\ntrue stage\ntrue\n");
    }

    @Test void firstProjectionFailurePreventsTheSecondAndComparison() throws Exception {
        var result=objects.helper.compile("""
            class Rank(shared Integer n) satisfies Comparable<Rank>{shared actual Comparison compare(Rank x){print("comparison must not run");return equal;}}
            Rank project(Rank x){print("project first");value failure=1/x.n;print("projection must not continue");return x;}
            Rank argument(String label){print(label);return Rank(0);}
            shared void run(){value order=byIncreasing<Rank,Rank>(project);print("ready");order(argument("left"),argument("right"));}
            """);
        var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertNotEquals(0,run.exit());assertTrue(run.output().startsWith("ready\nleft\nright\nproject first\n"),run.output());
        assertEquals(1,run.output().lines().filter(line->line.equals("project first")).count(),run.output());
        assertFalse(run.output().contains("must not"),run.output());assertTrue(run.output().contains("ArithmeticException"),run.output());
    }

    @Test void projectedAndGenericReferenceRejectionsAreLocatedBeforeEmission() throws Exception {
        String pre="class Rank() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>equal;} class Box<T>(shared T item){} ";
        var sources=new ArrayList<SourceUnit>();int index=0;
        for(String body:List.of(
                "\\Itrue yes<T>(T x)=>true;Boolean apply(Boolean(String) f)=>f(\"hello\");void bad(){apply(yes<String>);}",
                "\\Ifalse no<T>(T x)=>false;Boolean apply(Boolean(String) f)=>f(\"hello\");void bad(){\\Ifalse(String) saved=no<String>;apply(saved);}",
                "\\Itrue yes<T>(T x)=>true;Boolean apply(Boolean(String) f)=>f(\"hello\");void bad(){\\Itrue(String) saved=yes<String>;apply(saved);}",
                "T choose<T>(Boolean flag,T x)=>x;String narrow(String(\\Itrue,String) f)=>f(true,\"input\");void bad(){narrow(choose<String>);}",
                "T choose<T>(Boolean flag,T x)=>x;String narrow(String(\\Ifalse,String) f)=>f(false,\"input\");void bad(){String(Boolean,String) saved=choose<String>;narrow(saved);}",
                "T choose<T>()(Boolean flag,T x)=>x;String narrow(String(\\Itrue,String)() f)=>f()(true,\"nested\");void bad(){narrow(choose<String>);}",
                "\\Itrue yes<T>()(T x)=>true;Boolean wider(Boolean(String)() f)=>f()(\"nested\");void bad(){\\Itrue(String)() saved=yes<String>;wider(saved);}",
                "void bad(){value f=decreasing<String>;}",
                "void bad<T>(){value f=identity<Box<T>>;}",
                "void bad(){value f=identity<Integer>;}",
                "void bad(){value f=identity;}",
                "void bad(){value f=byIncreasing<String,String>;}",
                "Comparison bad<E,K>(K(E) f)(E x,E y) given K satisfies Comparable<K> {value nested=()=>f(x)<=>f(y);return equal;}",
                "Comparison bad<E,K>(K(E) f)(E x,E y) given K satisfies Comparable<K> {print(f(x)!=f(y));return equal;}",
                "Comparison bad<E,K>(K(E) f)(E x,E y) given K satisfies Comparable<K> {print(f(x)<f(y));return equal;}",
                "interface Named{}class Row() satisfies Named{}Rank wide(Named x)=>Rank();void bad(){byIncreasing<Row,Rank>(wide);}",
                "Rank wide(Box<out Rank> x)=>Rank();void bad(){byIncreasing<Box<Rank>,Rank>(wide);}",
                "Comparison source<E,K>(K(E) f)(E x,E y) given K satisfies Comparable<K> =>f(x)<=>f(y);Comparison bad<E,K>(K(E) f)(E x,E y) given K satisfies Comparable<K> =>source<E,K>(f)(x,y);",
                "Comparison bad<E,K>(K f(E x)(E y))(E x,E y) given K satisfies Comparable<K> =>equal;",
                "Comparison bad<E,K>(K f(E x))(E x,E y) given K satisfies Comparable<K> {value a=if(true) then f(x) else f(y);return equal;}",
                "void bad(){value f=increasing;}",
                "void noopTarget<T>(T x){}void bad(){value f=noopTarget<Rank>;}",
                "T defaulted<T>(T x,T y=x)=>x;void bad(){value f=defaulted<Rank>;}",
                "import ceylon.language {noop}"
                )) {
            String pkg="reject"+index++;sources.add(new SourceUnit(pkg+".ceylon",pkg,body.startsWith("import")?body+pre:pre+body));
        }
        sources.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        Path out=temp.resolve("new-rejections");
        var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),out),
                app->{throw new AssertionError("Rejected input reached emission");},stage->{throw new AssertionError("Rejected input reached publication");});
        assertFalse(result.successful());assertFalse(Files.exists(out));
        for(var source:sources.subList(0,sources.size()-1)) assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(source.sourceName())&&d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0),source.sourceName()+result.diagnostics());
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
        assertFalse(map.contains("/Number.ceylon\t"),map);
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
                "void bad(){value f=increasing<String>;}",
                "Rank bad(Boolean b,Rank x,Rank y)=> if(b) then x else y;",
                "import ceylon.language { increasingKey }",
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
            for(var name:List.of("byIncreasing","byDecreasing","smallest","largest","comparing")) assertFalse(map.contains("/"+name+".ceylon\t"),map);
            assertTrue(map.contains("user:" + org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparableUnit.SOURCE), map);
        }
    }

    @Test void naturalOrderImportSelectionIsOwnerBoundAndDirectional() throws Exception {
        for (var name:List.of("increasing","decreasing","smallest","largest","byIncreasing","byDecreasing","identity","comparing")) {
            var output=temp.resolve("owner-"+name);
            String source="import ceylon.language {chosen="+name+"} shared void run(){}";
            var pin=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d->d.name().equals(name)).findFirst().orElseThrow();
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit(pin.source(),"app",source)),new JvmCompileOptions(new EntryPoint("app","run"),output));
            assertTrue(result.successful(),result.diagnostics().toString());
            String map=Files.readString(output.resolve("source-map.tsv"));
            assertTrue(map.contains(pin.source()+"\t"),map);
            assertTrue(map.contains("user:"+pin.source()+"\t"),map);
            assertEquals(!name.equals("identity") && !name.equals("comparing"),map.contains("/Comparable.ceylon\t"),map);assertEquals(!name.equals("identity"),map.contains("/Comparison.ceylon\t"),map);
            if(name.equals("identity")) { assertTrue(map.contains(pin.source()+"\t13\t"),map); assertFalse(map.contains(pin.source()+"\t19\t"),map); }
            for(var other:org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS)
                if(!other.name().equals(name)) {
                    int line=other.name().equals("identity")?13:other.name().startsWith("by")?27:other.name().equals("increasing")||other.name().equals("decreasing")?44:29;
                    if(org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.naturalOrderName(other.name()) || other.name().startsWith("by") || other.name().equals("identity")) assertFalse(map.contains(other.source()+"\t"+line+"\t"),map);
                }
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



    @Test void comparingAbruptCompletionKeepsOriginsAndSkipsLaterWork() throws Exception {
        String pinned=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d->d.name().equals("comparing")).findFirst().orElseThrow().source();
        for (String mode:List.of("callback","argument","factory")) {
            String source="""
                class Row(shared Integer n){}
                Comparison first(Row x,Row y){print("first");return equal;}
                Comparison second(Row x,Row y){print("second");value failure=1/x.n;return smaller;}
                Comparison third(Row x,Row y){print("must not call third");return larger;}
                Row row(String tag,Boolean fail){print(tag);if(fail){value zero=0;value failure=1/zero;}return Row(0);}
                Comparison(Row,Row) install(String tag,Boolean fail,Comparison(Row,Row) f){print(tag);if(fail){value zero=0;value failure=1/zero;}return f;}
                shared void run(){
                    value order=comparing<Row>(install("make1",false,first),install("make2",%s,second),install("make3",false,third));
                    print("ready");order(row("left",%s),row("right",false));
                }
                """.formatted(mode.equals("factory"),mode.equals("argument"));
            var out=temp.resolve("abrupt-"+mode);
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit(pinned,"app",source)),new JvmCompileOptions(new EntryPoint("app","run"),out),app->{
                assertEquals(1,app.functions().stream().filter(f->f.location().source().equals(pinned)).count());
                assertEquals(1,app.closures().stream().filter(c->c.location().source().equals(pinned)&&c.captures().stream().anyMatch(p->p.type() instanceof ScalarIr.CallbackPack)).count());
                return new JavaEmitter().emit(app);
            },stage->{});
            var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
            String prefix=mode.equals("factory")?"make1\nmake2\n":mode.equals("argument")?"make1\nmake2\nmake3\nready\nleft\n":"make1\nmake2\nmake3\nready\nleft\nright\nfirst\nsecond\n";
            assertNotEquals(0,run.exit());assertTrue(run.output().startsWith(prefix),run.output());assertFalse(run.output().contains("must not"),run.output());
            assertTrue(run.output().contains("ArithmeticException"),run.output());
            var map=Files.readString(out.resolve("source-map.tsv"));
            assertTrue(map.contains("user:"+pinned+"\t"),map);
            if(mode.equals("callback")) {
                var lines=map.lines().map(l->l.split("\t")).filter(l->l[1].equals(pinned)&&l[2].equals("38")).map(l->l[0]).toList();
                assertFalse(lines.isEmpty());assertTrue(lines.stream().anyMatch(l->run.output().contains("Program.java:"+l+")")),run.output()+map);
            }
        }
    }
    private String numericResource(String name) throws Exception {
        try(var in=getClass().getResourceAsStream("/programs/numeric/"+name)) {
            return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n");
        }
    }
    private String numberResource(String name) throws Exception {
        try(var in=getClass().getResourceAsStream("/programs/number/"+name)) {
            return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n");
        }
    }
    private List<String> numberRejections() throws Exception {
        String base=numberResource("success.ceylon").replace("shared void run()", "void sample()");
        String renamed=numberResource("extra.ceylon");
        String restricted=renamed.substring(0,renamed.indexOf("class Difference"));
        String fakeNumeric="interface FakeNumeric<T> of T satisfies Invertible<T>&Multiplicable<T> given T satisfies FakeNumeric<T>{shared formal T divided(T other);}";
        String wrongParent=fakeNumeric+restricted.replace("satisfies Numeric<T>&Comparable<T>","satisfies FakeNumeric<T>&Comparable<T>")+" Integer ipow(Integer n,Integer p)=>1;";
        String implementation=restricted.substring(restricted.indexOf("class Renamed"));
        restricted=restricted.replace("given T satisfies Ordered<T>","given T of Renamed|Different satisfies Ordered<T>")
            +implementation.replace("Renamed","Different")+" Integer ipow(Integer n,Integer p)=>1;";
        return List.of(
            base+" Number<out Whole> unused(Whole x)=>x;",
            "Number<Integer> unused(Integer x)=>x;",
            "Integer f()=>let(a=1,b=2) a+b;",
            "class Item(){} Item choice(Boolean b,Item x,Item y)=>b then x else y;",
            "interface NoSelf<T> given T satisfies NoSelf<T>{shared default T bad=>this of T;}",
            base.replace("    shared actual Boolean positive => mark(\"positive\",n>0);", ""),
            base+" void bad(){Whole(2).plusInteger(Whole(3));}",
            restricted,wrongParent,
            "Comparison unused(String? s)=>if(exists s) then larger else smaller;"
        );
    }
    private List<SourceUnit> numberAbruptInputs() throws Exception {
        String base=numberResource("success.ceylon");
        String members=base.substring(base.indexOf("class Whole"),base.indexOf("Number<Whole> view"));
        var inputs=new ArrayList<SourceUnit>();
        for(String mode:List.of("minus","positive","negative","magnitude","signPositive","signNegative")) {
            String source=members.replace("mark(\"positive\",n>0)","probe(\"positive\",n>0,"+(mode.equals("positive")||mode.equals("signPositive"))+")")
                .replace("mark(\"negative\",n<0)","probe(\"negative\",n<0,"+(mode.equals("negative")||mode.equals("magnitude")||mode.equals("signNegative"))+")");
            if(mode.equals("minus")) source=source.replace("class Whole(shared Integer n) satisfies Number<Whole> {",
                "class Whole(shared Integer n) satisfies Number<Whole> {shared actual Whole minus(Whole other){print(\"minus\");value z=0;value fail=1/z;return this;}");
            source+="Boolean probe(String label,Boolean answer,Boolean fail){print(label);if(fail){value z=0;value ignored=1/z;}return answer;} "
                +"Whole tagged(String label,Integer n){print(label);return Whole(n);} Integer ipow(Integer n,Integer p)=>1; "
                +"shared void run(){value ignored="+(mode.equals("magnitude")?"Whole(1).magnitude":mode.startsWith("sign")?"Whole(-1).sign":"Whole(1).compare(Whole(3))")+";}";
            inputs.add(new SourceUnit(mode+".ceylon",mode,source));
        }
        return inputs;
    }
    private void verifyNumberAbrupt(Class<?> program, Map<String,String> entries, String map) throws Exception {
            for(String mode:List.of("minus","positive","negative","magnitude","signPositive","signNegative")) {
                var method=program.getDeclaredMethod(entries.get(mode+".ceylon"));method.setAccessible(true);
                var bytes=new java.io.ByteArrayOutputStream();var saved=System.out;
                java.lang.reflect.InvocationTargetException failure;
                try(var capture=new java.io.PrintStream(bytes,true,java.nio.charset.StandardCharsets.UTF_8)) {
                    System.setOut(capture);failure=assertThrows(java.lang.reflect.InvocationTargetException.class,()->method.invoke(null));
                } finally {System.setOut(saved);}
                assertInstanceOf(ArithmeticException.class,failure.getCause());
                assertEquals(mode.equals("minus")?"minus\n":mode.equals("magnitude")?"negative\n":mode.equals("signPositive")?"positive\n":mode.equals("signNegative")?"positive\nnegative\n":mode.equals("positive")?"negated\nplus\npositive\n":"negated\nplus\npositive\nnegative\n",bytes.toString(java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n"));
                int line=mode.equals("magnitude")?47:mode.equals("signPositive")?61:mode.equals("signNegative")?62:mode.equals("minus")?110:mode.equals("positive")?111:112;
                var generated=map.lines().map(l->l.split("\t")).filter(l->l[1].endsWith("/Number.ceylon")&&l[2].equals(""+line)).map(l->Integer.parseInt(l[0])).toList();
                assertFalse(generated.isEmpty());assertTrue(Arrays.stream(failure.getCause().getStackTrace()).anyMatch(f->"Program.java".equals(f.getFileName())&&generated.contains(f.getLineNumber())),failure.getCause()+map);
            }
    }
    @Test void completeOriginalNumericBodiesAndExactReferencesExecute() throws Exception {
        String source="import number {numberRun=run}\n"+numericResource("success.ceylon").replace("shared void run() {","shared void run() {numberRun();");
        String number=numberResource("success.ceylon").replace("shared void run() {","shared void run() {extra();");
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("numeric.ceylon","",source),
            new SourceUnit("number.ceylon","number",number),new SourceUnit("extra.ceylon","number",numberResource("extra.ceylon"))),
            new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("numeric")),app->{
                assertEquals(3,app.objects().stream().flatMap(o->o.members().stream())
                    .filter(f->f.location().source().endsWith("/Number.ceylon") && f.bodyKind()==ScalarIr.BodyKind.OVERRIDABLE).count());
                for(String name:List.of("plus","times")) assertEquals(1,app.functions().stream()
                    .filter(f->f.location().source().endsWith("/"+name+".ceylon")).count());
                assertEquals(1,app.objects().stream().flatMap(o->o.members().stream())
                    .filter(f->f.location().source().endsWith("/Invertible.ceylon") && f.bodyKind()==ScalarIr.BodyKind.OVERRIDABLE).count());
                return new JavaEmitter().emit(app);
            },stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output()); assertEquals(numberResource("extra-expected.txt")+numberResource("expected.txt")+numericResource("expected.txt"),run.output());
        var map=Files.readString(temp.resolve("numeric/source-map.tsv"));
        for(int line:List.of(47,48,49,61,62,63,110,111,112,113)) assertTrue(map.contains("/Number.ceylon\t"+line+"\t"),map);
        for(String name:List.of("plus","times")) assertTrue(map.contains("/"+name+".ceylon\t17\t"),map);
        assertTrue(map.contains("/Invertible.ceylon\t43\t"),map);
    }
    @Test void renamedSelfHierarchyIsIndependentOfSourceOrder() throws Exception {
        String protocols="""
            shared interface Join<T> of T given T satisfies Join<T> {shared formal T combine(T other);}
            shared interface Opp<T> of T satisfies Join<T> given T satisfies Opp<T> {
                shared formal T inverse; shared default T difference(T other)=>this.combine(other.inverse);
            }
            shared interface Product<T> of T given T satisfies Product<T> {shared formal T product(T other);}
            shared interface Operations<T> of T satisfies Opp<T>&Product<T> given T satisfies Operations<T> {shared formal T quotient(T other);}
            """;
        String client="""
            import api { Operations }
            class Item() satisfies Operations<Item> {
                shared actual Item combine(Item other)=>other; shared actual Item inverse=>this;
                shared actual Item product(Item other)=>other; shared actual Item quotient(Item other)=>other;
            }
            shared void run(){value y=Item();value original=Item();Operations<Item> x=original;print(x.difference(y)===y);print(x.inverse===original);}
            """;
        var api=new SourceUnit("api.ceylon","api",protocols);var app=new SourceUnit("app.ceylon","app",client);
        for(var inputs:List.of(List.of(api,app),List.of(app,api))) {
            var result=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("renamed"+objects.helper.sequence++)),ir->{
                assertTrue(ir.functions().stream().noneMatch(f->f.location().source().contains("/bootstrap/")));
                assertTrue(ir.objects().stream().noneMatch(o->o.location().source().contains("/bootstrap/")));
                return new JavaEmitter().emit(ir);
            },stage->{});
            assertTrue(result.successful(),result.diagnostics().toString());
            var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
            assertEquals(0,run.exit(),run.output());assertEquals("true\ntrue\n",run.output());
        }
    }
    @Test void numericOwnersSelectOnlyActualParentClosure() throws Exception {
        for(var selection:Map.of(
                "Summable",Set.of("Summable"),"Invertible",Set.of("Invertible","Summable"),
                "Multiplicable",Set.of("Multiplicable"),"Numeric",Set.of("Numeric","Invertible","Summable","Multiplicable"),
                "plus",Set.of("Summable"),"times",Set.of("Numeric","Invertible","Summable","Multiplicable"),
                "Number",Set.of("Number","Numeric","Invertible","Summable","Multiplicable","Comparable","Comparison")).entrySet()) {
            String name=selection.getKey();
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("unused.ceylon","","import ceylon.language { "+(Character.isUpperCase(name.charAt(0))?"Selected":"selected")+"="+name+" } shared void run(){}")),
                new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("select"+name)),app->{
                    var sources=app.objects().stream().map(o->o.location().source()).filter(n->n.contains("/bootstrap/"))
                        .map(n->n.substring(n.lastIndexOf('/')+1).replace(".ceylon","")).collect(java.util.stream.Collectors.toSet());
                    assertEquals(selection.getValue(),sources);
                    assertEquals(name.equals("plus")||name.equals("times")?1:0,app.functions().stream().filter(f->f.location().source().contains("/bootstrap/")).count());
                    return new JavaEmitter().emit(app);
                },stage->{});
            assertTrue(result.successful(),result.diagnostics().toString());
        }
    }
    @Test void arithmeticRejectionsRemainLocatedAndPrecedeEmission() throws Exception {
        var unsupported=new ArrayList<SourceUnit>();int index=0;
        for(String source:List.of(
                "void bad(Number<Integer> x){times<Integer>(6,7);}","void bad(){plus<String>(\"a\",\"b\");}",
                "void bad<T>() given T satisfies Summable<T> {value f=plus<T>;}",
                "class Box<T>() satisfies Summable<Box<T>> {shared actual Box<T> plus(Box<T> x)=>x;}",
                "class X() satisfies Summable<X>{shared actual X plus(X x)=>x;} Summable<out X> bad(X x)=>x;",
                "interface Root<T> of T given T satisfies Root<T>{shared formal T op(T x);} interface Child<T> of T satisfies Root<T> given T satisfies Child<T>{shared formal T more(T x);}",
                "void bad(){value f=plus;}",
                "interface Restricted<T> of T given T of C|D satisfies Restricted<T>{shared formal T mix(T x);} "
                    +"class C() satisfies Restricted<C>{shared actual C mix(C other)=>other;} "
                    +"class D() satisfies Restricted<D>{shared actual D mix(D other)=>other;} "
                    +"void bad(){C c=C();print(c.mix(c)===c);}")) {
            String pkg="bad"+index++;unsupported.add(new SourceUnit(pkg+".ceylon",pkg,source));
        }
        var numberBad=numberRejections();
        for(int sample:List.of(0,1,2,3,7,8,9)) {String pkg="bad"+index++;unsupported.add(new SourceUnit(pkg+".ceylon",pkg,numberBad.get(sample)));}
        unsupported.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        Path out=temp.resolve("numeric-rejections");
        var result=CeylonJvmCompiler.compile(unsupported,new JvmCompileOptions(new EntryPoint("app","run"),out),
            app->{throw new AssertionError("Unsupported arithmetic reached emission");},stage->{throw new AssertionError("Unsupported arithmetic published");});
        assertFalse(result.successful());assertFalse(Files.exists(out));
        for(int i=0;i<index;i++) {String name="bad"+i+".ceylon";assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(name)&&d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0),result.diagnostics().toString());}
        var semantic=new ArrayList<SourceUnit>();index=0;
        for(String source:List.of(
                "class X() satisfies Numeric<X>{shared actual X plus(X x)=>x;shared actual X negated=>this;shared actual X times(X x)=>x;}",
                "class X() satisfies Summable<X>{shared actual X plus(X x)=>x;}class Y(){}void bad(){X()+Y();}",
                "class X() satisfies Summable<X>{shared actual X plus(X x)=>x;}class Foreign() satisfies Summable<X>{shared actual X plus(X x)=>x;}",
                "class Fake(){shared Fake plus(Fake x)=>x;}void bad(){Fake()+Fake();}",
                "class X() satisfies Multiplicable<X>{shared actual X times(X x)=>x;}void bad(){times(X(),X());}")) {
            String pkg="semantic"+index++;semantic.add(new SourceUnit(pkg+".ceylon",pkg,source));
        }
        for(int sample:List.of(4,5,6)) {String pkg="semantic"+index++;semantic.add(new SourceUnit(pkg+".ceylon",pkg,numberBad.get(sample)));}
        semantic.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        result=CeylonJvmCompiler.compile(semantic,new JvmCompileOptions(new EntryPoint("app","run"),out),
            app->{throw new AssertionError("Invalid arithmetic reached emission");},stage->{throw new AssertionError("Invalid arithmetic published");});
        assertFalse(result.successful());assertFalse(Files.exists(out));
        for(int i=0;i<index;i++){String name="semantic"+i+".ceylon";assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(name)&&d.origin()==Diagnostic.Origin.SEMANTIC&&d.line()>0&&d.column()>0),result.diagnostics().toString());}
    }

    @Test void numericAbruptCompletionPreservesOriginalAndCollidingUserOrigins() throws Exception {
        String pinned=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit.RESOURCES.get(1).source();
        var inputs=new ArrayList<SourceUnit>();
        for(String mode:List.of("left","right","getter","plus","times")) {
            String source="""
                class Item(shared Integer zero) satisfies Numeric<Item> {
                    shared actual Item plus(Item other){print("plus");value failure=1/zero;return other;}
                    shared actual Item negated {print("neg");value failure=1/%s;return this;}
                    shared actual Item times(Item other){print("times");value failure=1/zero;return other;}
                    shared actual Item divided(Item other)=>other;
                }
                Item argument(String label,Boolean fail){print(label);if(fail){value zero=0;value failure=1/zero;}return Item(%s);}
                shared void run(){value ignored=%s}
                """.formatted(mode.equals("getter")?"zero":"1",mode.equals("getter")||mode.equals("plus")||mode.equals("times")?"0":"1",
                    mode.equals("plus")?"plus(argument(\"left\",false),argument(\"right\",false));":mode.equals("times")?"times(argument(\"left\",false),argument(\"right\",false));":
                    "argument(\"left\","+mode.equals("left")+")-argument(\"right\","+mode.equals("right")+");");
            // A computed getter uses the admitted expression body plus an ordinary helper.
            source=source.replace("shared actual Item negated {print(\"neg\");value failure=1/"+(mode.equals("getter")?"zero":"1")+";return this;}",
                "shared actual Item negated=>negate(this,"+(mode.equals("getter")?"zero":"1")+");")
                +"Item negate(Item item,Integer zero){print(\"neg\");value failure=1/zero;return item;}";
            inputs.add(new SourceUnit(mode.equals("left")?pinned:mode+".ceylon",mode,source));
        }
        inputs.addAll(numberAbruptInputs());
        var entries=new HashMap<String,String>();Path out=temp.resolve("numeric-abrupt");
        var result=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("left","run"),out),app->{
            for(var f:app.functions()) if(f.result()==ScalarIr.Kind.VOID && f.parameters().isEmpty()) entries.put(f.location().source(),f.binding());
            return new JavaEmitter().emit(app);
        },stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        String map=Files.readString(out.resolve("source-map.tsv"));assertTrue(map.contains("user:"+pinned+"\t"),map);
        try(var loader=new java.net.URLClassLoader(new java.net.URL[]{objects.helper.classes(result).toUri().toURL()},null)) {
            var program=loader.loadClass(result.mainClass());
            for(String mode:List.of("left","right","getter","plus","times")) {
                var method=program.getDeclaredMethod(entries.get(mode.equals("left")?"user:"+pinned:mode+".ceylon"));method.setAccessible(true);
                var bytes=new java.io.ByteArrayOutputStream();var saved=System.out;
                java.lang.reflect.InvocationTargetException failure;
                try(var capture=new java.io.PrintStream(bytes,true,java.nio.charset.StandardCharsets.UTF_8)) {
                    System.setOut(capture); failure=assertThrows(java.lang.reflect.InvocationTargetException.class,()->method.invoke(null));
                } finally {System.setOut(saved);}
                assertInstanceOf(ArithmeticException.class,failure.getCause());
                String expected=mode.equals("left")?"left\n":mode.equals("right")?"left\nright\n":mode.equals("times")?"left\nright\ntimes\n":mode.equals("plus")?"left\nright\nplus\n":"left\nright\nneg\n";
                assertEquals(expected,bytes.toString(java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n"));
                if(!mode.equals("left")&&!mode.equals("right")) {
                    String original=mode.equals("getter")?"/Invertible.ceylon":"/"+mode+".ceylon";
                    int originalLine=mode.equals("getter")?43:17;
                    var lines=map.lines().map(l->l.split("\t")).filter(l->l[1].endsWith(original)&&!l[1].startsWith("user:")&&l[2].equals(""+originalLine)).map(l->Integer.parseInt(l[0])).toList();
                    assertFalse(lines.isEmpty());assertTrue(Arrays.stream(failure.getCause().getStackTrace()).anyMatch(f->f.getFileName().equals("Program.java")&&lines.contains(f.getLineNumber())),failure.getCause()+map);
                }
            }
            verifyNumberAbrupt(program,entries,map);
        }
    }

    private String practicalResource(String name) throws Exception {
        try(var input=getClass().getResourceAsStream("/programs/practical-numbers/"+name)) {
            return new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n");
        }
    }
    @Test void practicalScalarNumbersAndBoundaryVectorsExecute() throws Exception {
        objects.execute(practicalResource("run.ceylon"),practicalResource("expected.txt"));
        objects.execute(practicalResource("edges.ceylon"),"true\n".repeat(4)+"value -0.0\n"+"true\n".repeat(30)
            +"once\nonce\n3.0\n3.0\n2.5\n5.0\n1.0\n8\n8\n6\n18\n9\n1\n");
    }
    @Test void nativeProtocolBoxesShareOriginalBodiesWithSourceWitnesses() throws Exception {
        String source="""
            class Item(shared Integer n) satisfies Numeric<Item>{
                shared actual Item plus(Item other)=>Item(n+other.n);
                shared actual Item negated=>Item(-n);
                shared actual Item times(Item other)=>Item(n*other.n);
                shared actual Item divided(Item other)=>Item(n/other.n);
            }
            N renamed<N>(N x,N y) given N satisfies Numeric<N> => x*y;
            Float mark(Float x){print("receiver");return x;}
            Float through(Float(Float,Float) f,Float x)=>f(x,2.0);
            Summable<Integer> widen(Integer x)=>x;
            Float positive(Invertible<Float> x)=>+x;
            Integer positiveInteger(Invertible<Integer> x)=>+x;
            Float markScalar(String label,Float x){print(label);return x;}
            Float joinViews(Invertible<Float> x,Invertible<Float> y){print("dispatch");return +x + +y;}
            Float(Invertible<Float>,Invertible<Float>) viewCallback(){print("callee");return joinViews;}
            Float choosePositive(Boolean flag,Invertible<Float> x)=>if(flag) then +x else -x;
            Float invoke(Float(Invertible<Float>) f,Invertible<Float> x)=>f(x);
            Invertible<Float> markedView(Invertible<Float> x){print("view");return x;}
            class Holder(Invertible<Float> item){shared Float recovered=>+item;shared Float recover()=>+item;}
            class Stored(){shared Invertible<Float> item=2.0;shared Float recover()=>+item;}
            shared void run(){
                Numeric<Float> v=0.0;print(v.minus(-0.0).strictlyPositive);
                Summable<Integer> i=widen(3);print(i.plus(4));
                Invertible<Float> inverse=v;print(inverse.negated.strictlyNegative);
                Multiplicable<Float> product=v;print(product.times(2.0));
                value method=mark(2.0).times;print(method(3.0));
                value bound=v.minus;print(bound(-0.0).strictlyPositive);
                print(renamed(3.0,4.0));print(through(times<Float>,3.0));
                print(times(Item(6),Item(7)).n);print(times<Integer>(6,7));print(plus(1.0,2.0));
                print(choosePositive(true,inverse));print(choosePositive(false,inverse));print(invoke(positive,inverse));
                Invertible<Integer> integerView=5;print(+integerView);
                print(positive(markedView(inverse)));print(Holder(inverse).recovered);print(Stored().recover());
                value recover=Holder(inverse).recover;print(recover());
                value floatCallback=positive;value integerCallback=positiveInteger;
                print(floatCallback(2.5));print(integerCallback(6));print(positive(2.5));
                print(viewCallback()(markScalar("left",1.5),markScalar("right",2.5)));
            }
            """;
        ScalarIr.Application[] captured={null};
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("native.ceylon","",source)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("native")),
            app->{captured[0]=app;return new JavaEmitter().emit(app);},stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        var run=objects.helper.tool("java","--limit-modules","java.base","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("true\n7\ntrue\n0.0\nreceiver\n6.0\ntrue\n12.0\n6.0\n42\n42\n3.0\n0.0\n-0.0\n0.0\n5\nview\n0.0\n0.0\n2.0\n0.0\n2.5\n6\n2.5\ncallee\nleft\nright\ndispatch\n4.0\n",run.output());
        for(var name:List.of("plus","times")) assertEquals(1,captured[0].functions().stream().filter(x->x.location().source().endsWith("/"+name+".ceylon")).count());
        assertEquals(2,captured[0].boxes().size());
        var box=captured[0].boxes().stream().filter(b->b.primitive()==ScalarIr.Kind.FLOAT).findFirst().orElseThrow();
        // The actual overriding slot invokes the native helper, not the inherited source default.
        assertTrue(box.members().stream().anyMatch(m->m.body().stream().anyMatch(st->st.expression() instanceof ScalarIr.NumericCastExpr c
            && c.operand() instanceof ScalarIr.NativeCall call && call.method().equals("minus"))));
    }

    @Test void nativeFailuresRetainTypesMessagesAndSourceSites() throws Exception {
        var vectors=new LinkedHashMap<String,List<String>>();
        vectors.put("modzero",List.of("7.modulo(0)","java.lang.ArithmeticException","/ by zero"));
        vectors.put("modnegative",List.of("7.modulo(-3)","ceylon.language.AssertionError","modulus must be positive: -3"));
        vectors.put("power",List.of("2^(-1)","ceylon.language.AssertionError","2^-1 cannot be represented as an Integer"));
        vectors.put("powernamed",List.of("2.powerOfInteger(-1)","ceylon.language.AssertionError","2^-1 cannot be represented as an Integer"));
        vectors.put("exactpositive",List.of("9007199254740992.float","ceylon.language.OverflowException","9007199254740992 cannot be coerced into a 64 bit floating point value"));
        vectors.put("exactnegative",List.of("(-9007199254740992).float","ceylon.language.OverflowException","-9007199254740992 cannot be coerced into a 64 bit floating point value"));
        vectors.put("nan",List.of("(0.0/0.0)<=>0.0","ceylon.language.Exception","NaN is not comparable"));
        vectors.put("nanright",List.of("0.0.compare(0.0/0.0)","ceylon.language.Exception","NaN is not comparable"));
        vectors.put("infinite",List.of("infinity.integer","ceylon.language.OverflowException",""));
        vectors.put("notnumber",List.of("(0.0/0.0).integer","ceylon.language.OverflowException",""));
        vectors.put("above",List.of("9223372036854777856.0.integer","ceylon.language.OverflowException",""));
        vectors.put("below",List.of("(-9223372036854777856.0).integer","ceylon.language.OverflowException",""));
        vectors.put("divides",List.of("0.divides(1)","java.lang.ArithmeticException","/ by zero"));
        var inputs=new ArrayList<SourceUnit>();
        vectors.forEach((name,v)->inputs.add(new SourceUnit(name+".ceylon",name,"shared void run(){value ignored="+v.getFirst()+";}")));
        var entries=new HashMap<String,String>();Path out=temp.resolve("native-failures");
        var result=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("modzero","run"),out),app->{
            for(var f:app.functions()) if(f.result()==ScalarIr.Kind.VOID && f.parameters().isEmpty()) entries.put(f.location().source(),f.binding());
            return new JavaEmitter().emit(app);
        },stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        String map=Files.readString(out.resolve("source-map.tsv"));
        assertTrue(Files.readString(out.resolve("native-origins.tsv")).contains("language/runtime/ceylon/language/Integer.java"));
        try(var loader=new java.net.URLClassLoader(new java.net.URL[]{objects.helper.classes(result).toUri().toURL()},null)) {
            var program=loader.loadClass(result.mainClass());
            assertTrue(loader.loadClass("ceylon.language.Exception").isAssignableFrom(loader.loadClass("ceylon.language.OverflowException")));
            assertTrue(Error.class.isAssignableFrom(loader.loadClass("ceylon.language.AssertionError")));
            for(var item:vectors.entrySet()) {
                var method=program.getDeclaredMethod(entries.get(item.getKey()+".ceylon"));method.setAccessible(true);
                var failure=assertThrows(java.lang.reflect.InvocationTargetException.class,()->method.invoke(null)).getCause();
                assertEquals(item.getValue().get(1),failure.getClass().getName());
                if(!item.getValue().get(2).isEmpty()) assertEquals(item.getValue().get(2),failure.getMessage());
                var mapped=map.lines().map(l->l.split("\t")).filter(l->l[1].equals(item.getKey()+".ceylon")).map(l->Integer.parseInt(l[0])).toList();
                assertTrue(Arrays.stream(failure.getStackTrace()).anyMatch(frame->"Program.java".equals(frame.getFileName()) && mapped.contains(frame.getLineNumber())),failure.toString());
            }
        }
    }
    @Test void unsupportedNumericDomainsFailInUnusedDeclarations() throws Exception {
        var sources=new ArrayList<SourceUnit>();int index=0;
        for(var source:List.of(
            "Number<Integer> bad(Integer x)=>x;", "Summable<out Integer> bad(Integer x)=>x;",
            "Float? bad()=>null;", "Boolean bad(Object x)=>1.equals(x);",
            "class X(variable Integer n){shared void bad(){n+=1;}}",
            "Integer bad()=>1.neighbour(2);", "Integer bad()=>1.offset(2);",
            "Integer bad()=>1.hash; Float bad2()=>identity<Float>(1.0);",
            "class Box<T>(shared T item){} Box<Integer> bad()=>Box<Integer>(1);")) {
            var name="bad"+index++;sources.add(new SourceUnit(name+".ceylon",name,source));
        }
        sources.add(new SourceUnit("entry.ceylon","app","shared void run(){}"));
        Path out=temp.resolve("numeric-rejected");
        var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),out),
            app->{throw new AssertionError("Unsupported native use reached emission");},stage->{throw new AssertionError("Unsupported native use published");});
        assertFalse(result.successful());assertFalse(Files.exists(out));
        for(int i=0;i<index;i++){var name="bad"+i+".ceylon";assertTrue(result.diagnostics().stream().anyMatch(d->d.sourceName().equals(name)&&d.line()>0&&d.column()>0),result.diagnostics().toString());}
    }

    @Test void nativeSequencingAndExceptionalUpdatesKeepSourceOrigins() throws Exception {
        var inputs=new ArrayList<SourceUnit>();
        String collision=org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers.PINS.get(1).source();
        for(var mode:List.of("left","right","retained","compound","division","viewleft","viewright")) {
            String calculation=switch(mode){
                case "left" -> "argument(\"left\",true)+argument(\"right\",false)";
                case "right" -> "plus(argument(\"left\",false),argument(\"right\",true))";
                case "retained" -> "operation(argument(\"left\",false),argument(\"right\",true))";
                case "viewleft" -> "viewOperation(argument(\"left\",true),argument(\"right\",false))";
                case "viewright" -> "viewOperation(argument(\"left\",false),argument(\"right\",true))";
                case "compound" -> "i+=fail()";
                default -> "i/=zero()";
            };
            String source="""
                Float argument(String label,Boolean fail){print(label);if(fail){value z=0;value ignored=1/z;}return 1.5;}
                Float joinViews(Invertible<Float> x,Invertible<Float> y){print("dispatch");return +x + +y;}
                Integer fail(){print("rhs");value z=0;return 1/z;}
                Integer zero(){print("rhs");return 0;}
                shared void run(){print(1.0.finite);variable Integer i=3;value operation=times<Float>;value viewOperation=joinViews;value ignored=%s;print(i);}
                """.formatted(calculation);
            inputs.add(new SourceUnit(mode.equals("left")?collision:mode+".ceylon",mode,source));
        }
        var entries=new HashMap<String,String>();Path output=temp.resolve("native-abrupt");
        var result=CeylonJvmCompiler.compile(inputs,new JvmCompileOptions(new EntryPoint("left","run"),output),app->{
            for(var f:app.functions()) if(f.result()==ScalarIr.Kind.VOID&&f.parameters().isEmpty()) entries.put(f.location().source(),f.binding());
            return new JavaEmitter().emit(app);
        },stage->{});
        assertTrue(result.successful(),result.diagnostics().toString());
        var map=Files.readString(output.resolve("source-map.tsv"));
        assertTrue(map.contains("user:"+collision+"\t"));assertTrue(map.contains(collision+"\t"));
        try(var loader=new java.net.URLClassLoader(new java.net.URL[]{objects.helper.classes(result).toUri().toURL()},null)) {
            var program=loader.loadClass(result.mainClass());
            for(var mode:List.of("left","right","retained","compound","division","viewleft","viewright")) {
                var method=program.getDeclaredMethod(entries.get(mode.equals("left")?"user:"+collision:mode+".ceylon"));method.setAccessible(true);
                var bytes=new java.io.ByteArrayOutputStream();var saved=System.out;
                try(var capture=new java.io.PrintStream(bytes,true,java.nio.charset.StandardCharsets.UTF_8)) {
                    System.setOut(capture);assertInstanceOf(ArithmeticException.class,assertThrows(java.lang.reflect.InvocationTargetException.class,()->method.invoke(null)).getCause());
                } finally {System.setOut(saved);}
                assertEquals("true\n"+(mode.equals("left")||mode.equals("viewleft")?"left\n":mode.equals("right")||mode.equals("retained")||mode.equals("viewright")?"left\nright\n":"rhs\n"),bytes.toString(java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n"));
            }
        }
    }

}
