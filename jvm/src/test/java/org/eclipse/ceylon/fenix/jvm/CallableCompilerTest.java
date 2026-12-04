package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Production callable execution and fail-closed admission. */
class CallableCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() { objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup(); }

    @Test void referencesAndExactTransport() throws Exception {
        objects.execute("""
            Integer inc(Integer n)=>n+1;
            Integer zero()=>7;
            Integer many(Integer a,Integer b,Integer c,Integer d)=>a+b+c+d;
            Integer apply(Integer(Integer) f,Integer n)=>f(n);
            interface Step {shared formal Integer next(Integer n);}
            class Counter() satisfies Step {variable Integer n=0;shared actual Integer next(Integer x){n=n+x;return n;}}
            shared void run(){value f=inc;print(apply(f,2));value z=zero;print(z());value m=many;print(m(1,2,3,4));
                Step c=Counter();value g=c.next;print(g(1));print(g(1));variable Integer(Integer) h=f;h=g;print(h(2));}
            """, "3\n7\n10\n1\n2\n4\n");
    }
    @Test void positionalDefaultsUseEarlierValuesAndStopAtFirstFailure() throws Exception {
        objects.execute("""
            Integer mark(String label, Integer n) { print(label); return n; }
            Integer fail(String label) { print(label); throw OverflowException(label); }
            Integer report(Integer left, Integer right,
                    Integer middle = mark("middle", left + right),
                    Integer end = mark("end", middle + 1)) {
                print("body");
                return end;
            }
            void stop(Integer left, Integer right = fail("default failed"),
                    Integer later = mark("unreachable default", right)) {
                print("unreachable body");
            }
            void scalarDefaults(String text = "ready", Boolean yes = true, Float real = 1.5,
                    Byte octet = 42.byte) {
                if (yes) { print(text); print(real); print(octet.unsigned); }
            }
            shared void run() {
                print(report(mark("left", 2), mark("right", 3)));
                print(report(mark("partial left", 4), mark("partial right", 5), mark("explicit middle", 6)));
                print(report(mark("full left", 7), mark("full right", 8),
                        mark("full middle", 9), mark("full end", 10)));
                try {
                    report(mark("before failure", 11), fail("argument failed"), mark("unreachable argument", 12));
                } catch (OverflowException e) { print("caught argument"); }
                try {
                    stop(mark("before default failure", 13));
                } catch (OverflowException e) { print("caught default"); }
                scalarDefaults();
            }
            """, """
            left
            right
            middle
            end
            body
            6
            partial left
            partial right
            explicit middle
            end
            body
            7
            full left
            full right
            full middle
            full end
            body
            10
            before failure
            argument failed
            caught argument
            before default failure
            default failed
            caught default
            ready
            1.5
            42
            """);
    }
    @Test void positionalDefaultsRejectOtherDeclarationAndReferenceForms() throws Exception {
        objects.execute("""
            Integer f(Integer n = 1) => n;
            shared void run() {
                value reference = f;
                Integer() zero = reference;
                Integer(Integer) one = reference;
                print(reference());
                print(reference(7));
                print(zero());
                print(one(9));
            }
            """, "1\n7\n1\n9\n");
    }
    @Test void namedArgumentsEvaluateInWrittenOrderBeforeOmittedDefaults() throws Exception {
        objects.execute("""
            Integer mark(String label, Integer n) { print(label); return n; }
            Integer fail(String label) { print(label); throw OverflowException(label); }
            Integer required(Integer left, Integer right) => left * 10 + right;
            Integer report(Integer first, Integer middle = mark("middle default", first + 1),
                    Integer last = mark("last default", middle + 1)) {
                print("body");
                return first * 100 + middle * 10 + last;
            }
            void stop(Integer first, Integer second = fail("default failure"),
                    Integer later = mark("unreachable default", second)) {
                print("unreachable body");
            }
            shared void run() {
                print(required { right = mark("required right", 2); left = mark("required left", 1); });
                print(report { last = mark("supplied last", 9); first = mark("supplied first", 3); });
                print(report { last = mark("full last", 3); middle = mark("full middle", 2);
                    first = mark("full first", 1); });
                try {
                    report { last = fail("argument failure"); first = mark("unreachable argument", 7); };
                } catch (OverflowException e) { print("caught argument"); }
                try {
                    stop { first = mark("before default failure", 7); };
                } catch (OverflowException e) { print("caught default"); }
            }
            """, """
            required right
            required left
            12
            supplied last
            supplied first
            middle default
            body
            349
            full last
            full middle
            full first
            body
            123
            argument failure
            caught argument
            before default failure
            default failure
            caught default
            """);
    }
    @Test void namedArgumentsKeepCheckerDiagnosticsForDuplicatesAndMissingInputs() throws Exception {
        for (var example : List.of(
                List.of("left = 1; left = 2; right = 3;", "duplicate argument for parameter: 'left'"),
                List.of("right = 3;", "missing named argument to required parameter 'Integer left'"))) {
            var result = objects.rejected("""
                Integer joined(Integer left, Integer right) => left * 10 + right;
                shared void run() { print(joined { %s }); }
                """.formatted(example.getFirst()), Diagnostic.Origin.SEMANTIC);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC
                    && d.sourceName().equals("bad.ceylon") && d.line() == 2 && d.column() > 0
                    && d.message().contains(example.getLast())), result.diagnostics().toString());
        }
    }

    @Test void listedVariadicUsesEmptyTailWithoutANonemptyCall() throws Exception {
        var result = objects.execute("""
            Integer unused(Integer* values) => 42;
            Integer unusedNonempty(Integer+ values) => values.first;
            Integer runEmpty(Integer seed, Integer* values) {
                variable Integer total = seed;
                for (n in values) { total = total + n; }
                return total;
            }
            shared void run() {
                print(runEmpty(5));
                Integer[] empty = [];
                print(runEmpty(5, *empty));
            }
            """, "5\n5\n");
        var classes = objects.helper.classes(result);
        assertFalse(Files.exists(classes.resolve("org/eclipse/ceylon/fenix/generated/Program$$fixedTuple.class")));
    }

    @Test void listedNonemptyVariadicKeepsTypedFirstAndReplaysSavedValues() throws Exception {
        objects.execute("""
            Integer mark(String label, Integer n) { print(label); return n; }
            Integer fail() { print("failed tail"); throw OverflowException("tail"); }
            Integer headOnly(Integer+ values) => values.first;
            Integer tally(Integer seed, Integer+ values) {
                Integer head = values.first;
                print("body");
                print(head);
                variable Integer total = seed;
                for (n in values) { print(n); total += n; }
                for (n in values) { print(n); total += n; }
                return total;
            }
            shared void run() {
                print(headOnly(7));
                print(tally(mark("fixed", 10), mark("single", 2)));
                print(tally(mark("fixed", 20), mark("first", 3), mark("second", 4)));
                try {
                    tally(mark("before failure", 5), mark("first evaluated", 6),
                        fail(), mark("unreachable tail", 7));
                } catch (OverflowException e) { print("caught"); }
            }
            """, """
            7
            fixed
            single
            body
            2
            2
            2
            14
            fixed
            first
            second
            body
            3
            3
            4
            3
            4
            34
            before failure
            first evaluated
            failed tail
            caught
            """);
    }
    @Test void listedNonemptyVariadicKeepsLocatedMissingTailDiagnostic() throws Exception {
        var result = objects.rejected("""
            Integer requiredTail(Integer seed, Integer+ values) => values.first;
            shared void run() { print(requiredTail(1)); }
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC
                && d.sourceName().equals("bad.ceylon") && d.line() == 2 && d.column() > 0
                && d.message().contains("Integer+ values")), result.diagnostics().toString());
    }
    @Test void variadicSpreadForwardsSavedTailsAndKeepsArgumentOrder() throws Exception {
        objects.execute("""
            Integer mark(String label, Integer n) { print(label); return n; }
            Integer stop() { print("failed listed"); throw OverflowException("listed"); }
            Integer[] tail(String label, Integer[] saved) { print(label); return saved; }
            Integer[] failedTail() { print("failed spread"); throw OverflowException("spread"); }
            Integer tally(Integer seed, Integer* values) {
                print("body");
                variable Integer sum = seed;
                for (n in values) { print(n); sum += n; }
                for (n in values) { print(n); sum += n; }
                return sum;
            }
            Integer forward(Integer* values) => tally(0, *values);
            shared void run() {
                Integer[] none = [];
                Integer[] saved = {3, 4}.sequence();
                print(tally(mark("fixed empty", 10), *tail("empty", none)));
                print(tally(20, 2, *none));
                print(forward(*saved));
                print(tally(mark("fixed", 30), mark("listed", 2),
                    *(let (items = tail("spread", saved)) items)));
                try {
                    tally(mark("fixed before spread failure", 40), mark("listed before spread failure", 5),
                        *failedTail());
                } catch (OverflowException e) { print("caught spread"); }
                try {
                    tally(0, stop(), *tail("unreachable spread", saved));
                } catch (OverflowException e) { print("caught listed"); }
            }
            """, """
            fixed empty
            empty
            body
            10
            body
            2
            2
            24
            body
            3
            4
            3
            4
            14
            fixed
            listed
            spread
            body
            2
            3
            4
            2
            3
            4
            48
            fixed before spread failure
            listed before spread failure
            failed spread
            caught spread
            failed listed
            caught listed
            """);
    }

    @Test void nonemptyVariadicSpreadKeepsLocatedPossiblyEmptyTailDiagnostic() throws Exception {
        var result = objects.rejected("""
            Integer first(Integer seed, Integer+ values) => values.first;
            shared void run() {
                Integer[] maybe = [];
                print(first(1, *maybe));
            }
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC
                && d.sourceName().equals("bad.ceylon") && d.line() == 4 && d.column() == 20
                && d.message().contains("'Integer[]' is not assignable to '[Integer+]'")), result.diagnostics().toString());
    }

    @Test void returnedNestedAndTransitiveCapture() throws Exception {
        objects.execute("""
            Integer(Integer) offset(Integer n)=>(Integer x)=>n+x;
            Integer()(Integer) nested(Integer first)=>(Integer inner)=>()=>first+inner;
            Integer(Integer) wrap(Integer(Integer) f)=>(Integer x){return f(x);};
            shared void run(){value a=offset(2);value b=offset(9);print(a(3));print(a(4));print(b(1));
                print(nested(10)(2)());print(wrap(a)(5));print(((Integer x)=>x+1)(7));}
            """, "5\n6\n10\n12\n7\n8\n");
    }
    @Test void liveOwnerStateAndNestedOwner() throws Exception {
        objects.execute("""
            class C(Integer initial){variable Integer n=initial;
                shared Integer() reader()=>()=>this.n;
                shared Integer()() nested()=>()=>()=>n;
                shared Integer() shadow(Integer n)=>()=>n+this.n;
                shared Integer(Integer) writer()=>(Integer x){n=n+x;return this.n;};}
            shared void run(){value c=C(1);value read=c.reader();value nested=c.nested();value put=c.writer();
                print(read());print(put(3));print(read());print(nested()());print(c.shadow(10)());}
            """, "1\n4\n4\n4\n14\n");
    }
    @Test void canonicalUnchanged() throws Exception {
        Path root=Path.of(getClass().getResource("/programs/callable-capture").toURI());
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root.resolve("candidate"))){
            for(var path:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()){
                var relative=root.resolve("candidate").relativize(path);
                sources.add(new SourceUnit(relative.toString(),relative.getParent().toString().replace('\\','.'),Files.readString(path)));
            }
        }
        var result=CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("canonical")));
        var classes=objects.helper.classes(result);
        var run=objects.helper.runJava("-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());
        assertEquals(Files.readString(root.resolve("candidate.expected.txt")).replace("\r\n","\n"),run.output());
    }
    @Test void mutableIntegerCaptureSharesStateAndSurvivesReturn() throws Exception {
        objects.execute("""
                Integer(Integer) counter(Integer seed) {
                    variable Integer count = seed;
                    value read = () => count;
                    value add = (Integer delta) {
                        count = count + delta;
                        return count;
                    };
                    count = count + 1;
                    print(read());
                    print(add(2));
                    print(read());
                    return add;
                }
                shared void run() {
                    value left = counter(10);
                    value right = counter(100);
                    print(left(5));
                    print(right(7));
                    print(left(1));
                }
                """, "11\n13\n13\n101\n103\n103\n18\n110\n19\n");
    }
    @Test void mutableIntegerCapturePreservesNestedWritesAndUpdateOrder() throws Exception {
        objects.execute("""
                Integer seed() { print(7); return 3; }
                shared void run() {
                    variable value count = seed();
                    count++;
                    value maker = () => () => count * 100 + count++ * 10 + ++count;
                    value set = (Integer n) { count = n; };
                    value update = maker();
                    print(update());
                    print(count += count++);
                    set(20);
                    print(count);
                    print(update());
                    variable Integer() left = () => 0;
                    variable Integer() right = () => 0;
                    for (i in 1..2) {
                        variable Integer item = i;
                        value increment = () => item++;
                        if (i == 1) { left = increment; } else { right = increment; }
                    }
                    print(left());
                    print(left());
                    print(right());
                    print(right());
                }
                """, "7\n446\n12\n20\n2222\n1\n2\n2\n3\n");
    }

    @Test void closureDependenciesAreIsolatedAndRechecked() throws Exception {
        var dependency=temp.resolve("hostile");
        for(String name:List.of("java","org","demo","String","Program$$unused","System","AssertionError"))
            objects.helper.javac(dependency,"org.eclipse.ceylon.fenix.generated."+name,
                    "package org.eclipse.ceylon.fenix.generated; public class "+name+" {}");
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers {public static long next(){return 42;}}");
        String source="import demo {Numbers} shared void run(){value f=()=>Numbers.next();print(f());}";
        for(var input:List.of(dependency,objects.helper.jar(dependency))) objects.execute(source,"42\n",input);
            var output=temp.resolve("mutated");
        assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
                List.of(new SourceUnit("test.ceylon","",source)),RuntimeTestInputs.options(new EntryPoint("","run"),output,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
                new CeylonJvmCompiler.Observer(){
                    private boolean mutated;
                    @Override public void generated(String name,String java) throws java.io.IOException {
                        if(!mutated){mutated=true;Files.write(dependency.resolve("demo/Numbers.class"),new byte[]{1});}
                    }
                }));
        assertFalse(Files.exists(output));
    }

    @Test void callableMapsAndInitializerControlScopes() throws Exception {
        var result=objects.execute("""
            class C(Integer initial){variable Integer n=initial;
                if(true){value f=(Integer x){variable Integer total=0;for(i in 1..2){total=total+x;}return total;};print(f(3));}
                shared Integer() read()=>()=>n;}
            shared void run(){value c=C(8);print(c.read()());}
            ""","6\n8\n");
        var classes=objects.helper.classes(result);
    }

}
