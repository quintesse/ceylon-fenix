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
        for (String source : List.of(
                "Integer f(Integer? n = null) => 0; shared void run() {}",
                "class C() { shared Integer f(Integer n = 1) => n; } shared void run() {}",
                "class C(Integer n = 1) {} shared void run() {}",
                "Integer f<T>(T input, Integer n = 1) => n; shared void run() {}",
                "Integer f(Integer n = 1)(Integer other) => n + other; shared void run() {}"))
            objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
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
    @Test void namedArgumentsRejectOtherTargetsAndArgumentForms() throws Exception {
        for (String source : List.of(
                "shared void run() { print { val = 1; }; }",
                "class C(Integer n) {} shared void run() { C { n = 1; }; }",
                "class C() { shared Integer f(Integer n) => n; } shared void run() { C().f { n = 1; }; }",
                "T f<T>(T n) => n; shared void run() { f { n = 1; }; }",
                "Integer f(Integer n) => n; shared void run() { f { 1; }; }",
                "Integer f(Integer n) => n; shared void run() { Integer n = 1; f { n; }; }",
                "Integer f(Integer n) => n; shared void run() { f { Integer n = 1; }; }",
                "void f({Integer*} inputs) {} shared void run() { f { 1, 2 }; }"))
            objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void namedArgumentsRejectImplicitEmptyIterableInputs() throws Exception {
        for (var example : List.of(
                List.of("Integer label, {Integer*} inputs", "label = 1;"),
                List.of("{Integer*} inputs", ""))) {
            var result = objects.rejected("""
                void consume(%s) {}
                shared void run() { consume { %s }; }
                """.formatted(example.getFirst(), example.getLast()), Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals("bad.ceylon") && d.line() == 2 && d.column() > 0
                    && d.message().equals("Call requires an explicit argument for parameter 'inputs'")),
                    result.diagnostics().toString());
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
    @Test void listedVariadicRejectsOtherTargetsAndArgumentForms() throws Exception {
        for (String source : List.of(
                "void f(String* values) {} shared void run() { f(\"a\"); }",
                "void f(String+ values) {} shared void run() { f(\"a\"); }",
                "void f<T>(T n, Integer* values) {} shared void run() { f(\"a\", 1); }",
                "void f(Integer n = 1, Integer* values) {} shared void run() { f(); }",
                "class C(Integer* values) {} shared void run() { C(1); }",
                "class C() { shared void f(Integer* values) {} } shared void run() { C().f(1); }",
                "Integer f(Integer* values) => 0; shared void run() { value reference = f; }",
                "void f(Integer* values) {} shared void run() { f { values = [1, 2]; }; }",
                "void f(Integer* values) {} shared void run() { f(*[1, 2]); }",
                "void f(Integer+ values) {} shared void run() { f(*[1, 2]); }",
                "void f(Integer+ values) {} shared void run() { f { values = [1, 2]; }; }",
                "Integer f(Integer+ values) => 0; shared void run() { value reference = f; }"))
            objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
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
    @Test void variadicSpreadRejectsOtherOperandAndTargetShapes() throws Exception {
        for (String source : List.of(
                "void f(Integer* values) {} shared void run() { f(*{1, 2}); }",
                "void f(Integer* values) {} shared void run() { f(*(1..2)); }",
                "void f(Integer* values) {} shared void run() { value tuple = [1, 2]; f(*tuple); }",
                "void f(Integer* values) {} shared void run() { f(*{1, 2}.sequence()); }",
                "void f(Integer* values) {} shared void run() { [Integer+] values = {1, 2}.sequence(); f(*values); }",
                "void f(Integer* values) {} shared void run() { f(*[]); }")) {
            var result = objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.message().equals("Variadic spread requires a checked Integer[] operand")),
                    result.diagnostics().toString());
        }
        var retained = objects.rejected(
                "Integer f(Integer n) => n; shared void run() { value retained = f; retained(*[1]); }",
                Diagnostic.Origin.UNSUPPORTED);
        assertTrue(retained.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.message().equals("SpreadArgument requires a direct Integer variadic call")), retained.diagnostics().toString());
        var result = objects.rejected(
                "void f(Integer n, Integer* values) {} shared void run() { f(*[1, 2]); }", Diagnostic.Origin.UNSUPPORTED);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.message().equals("Listed variadic calls require all fixed arguments")), result.diagnostics().toString());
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
    @Test void nonemptyVariadicSpreadPreservesTupleUseChecks() throws Exception {
        var result = objects.rejected("""
            Integer[] trim(Integer+ values) => values.exceptLast;
            shared void run() {
                [Integer+] saved = [2, 3];
                for (n in trim(1, *saved)) { print(n); }
            }
            """, Diagnostic.Origin.UNSUPPORTED);
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.sourceName().equals("bad.ceylon") && d.line() == 1 && d.column() == 36
                && d.message().contains("A fixed Tuple requires a supported read")), result.diagnostics().toString());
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
    @Test void unsupportedMutableCapturesStayUnpublished() throws Exception {
        for (String body : List.of(
                "variable String text = \"one\"; value read = () => text;",
                "variable Integer count = 1; value listed = { count };",
                "variable Integer count = 1; value comprehension = { for (n in xs) n + count };",
                "variable Integer count = 1; value listed = { (() => count)() };")) {
            var result = objects.rejected("void unused({Integer*} xs) { " + body + " }\nshared void run() {}",
                    Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals("bad.ceylon") && d.line() == 1
                    && d.message().equals("Mutable lexical capture is unsupported")), result.diagnostics().toString());
        }
    }
    @Test void logicalSignaturesRemainDistinctFromErasedCarriers() throws Exception {
        String source="""
            interface Named{}class Label() satisfies Named{}interface Box<out T>{}
            Boolean label(Box<Label> x)=>true;Boolean named(Box<Named> x)=>false;
            shared void run(){value f=label;value g=named;}
            """;
        var result=objects.helper.compile(source);var classes=objects.helper.classes(result);
        String java=Files.readString(classes.getParent().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertEquals(2,java.lines().filter(l->l.startsWith("private interface $sig")).count());
        objects.rejected(source.replace("value g=named;","Boolean(Box<Label>) g=named;"),Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void everySignatureAndClosureBinaryIsInventoried() throws Exception {
        String source="Integer inc(Integer n)=>n+1;shared void run(){value f=inc;print(f(2));}";
        for(var suffix:List.of("", "$$sig0", "$$closure0")) {
            var dependency=temp.resolve("collision"+objects.helper.sequence++);
            objects.helper.javac(dependency,CeylonJvmCompiler.MAIN_CLASS+suffix,
                    "package org.eclipse.ceylon.fenix.generated; public class Program"+suffix+" {}");
            for(var input:List.of(dependency,objects.helper.jar(dependency))){
                var out=temp.resolve("out"+objects.helper.sequence++);
                assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
                    List.of(new SourceUnit("test.ceylon","",source)),RuntimeTestInputs.options(new EntryPoint("","run"),out,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(input))),
                    app->{throw new AssertionError("emission reached");},stage->{throw new AssertionError("publication reached");}));
                assertFalse(Files.exists(out));
            }
        }
    }
    @Test void closureDependenciesAreIsolatedAndRechecked() throws Exception {
        var dependency=temp.resolve("hostile");
        for(String name:List.of("java","org","demo","String","Program$$unused","System","AssertionError"))
            objects.helper.javac(dependency,"org.eclipse.ceylon.fenix.generated."+name,
                    "package org.eclipse.ceylon.fenix.generated; public class "+name+" {}");
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers {public static long next(){return 42;}}");
        String source="import demo {Numbers} shared void run(){value f=()=>Numbers.next();print(f());}";
        for(var input:List.of(dependency,objects.helper.jar(dependency))) objects.execute(source,"42\n",input);
        var rejected=objects.helper.compile("import demo {Numbers} void unused(){value f=(){value javaReference=Numbers.next;return 1;};} shared void run(){}",dependency);
        assertFalse(rejected.successful());assertTrue(rejected.artifacts().isEmpty());
        assertTrue(rejected.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED&&d.line()>0&&d.column()>0));
        var out=temp.resolve("mutated");
        assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","",source)),RuntimeTestInputs.options(new EntryPoint("","run"),out,
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),app->{
                    try{Files.write(dependency.resolve("demo/Numbers.class"),new byte[]{1});}
                    catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
                    return new JavaEmitter().emit(app);
                },stage->{throw new AssertionError("publication reached");}));
        assertFalse(Files.exists(out));
    }
    @Test void closurePublicationPreservesRacingDestination() throws Exception {
        var out=temp.resolve("race");
        assertThrows(FileAlreadyExistsException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","","shared void run(){value f=()=>1;print(f());}")),
            RuntimeTestInputs.options(new EntryPoint("","run"),out),new JavaEmitter()::emit,stage->{
                try{Files.createDirectory(out);Files.writeString(out.resolve("sentinel"),"preserved");}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
            }));
        assertEquals("preserved",Files.readString(out.resolve("sentinel")));
        try(var files=Files.list(temp)){assertFalse(files.anyMatch(f->f.getFileName().toString().startsWith(".fenix-staging-")));}
    }
    @Test void callableMapsAndInitializerControlScopes() throws Exception {
        var result=objects.execute("""
            class C(Integer initial){variable Integer n=initial;
                if(true){value f=(Integer x){variable Integer total=0;for(i in 1..2){total=total+x;}return total;};print(f(3));}
                shared Integer() read()=>()=>n;}
            shared void run(){value c=C(8);print(c.read()());}
            ""","6\n8\n");
        var classes=objects.helper.classes(result);
        var map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t2\t"),map);
        assertTrue(map.contains("test.ceylon\t3\t"),map);
        assertTrue(map.contains("test.ceylon\t4\t"),map);
    }
    @Test void opaqueOwnerAndUnsupportedUntakenClosureRemainBarriers() throws Exception {
        for(String source:List.of(
                "class C<T>(T x){Integer n=1;shared Integer() bad()=>()=>n;}",
                "class C<T>(){shared Integer next(Integer n)=>n;}Integer(Integer) bad<T>(C<T> c)=>c.next;",
                "void unused(){value f=(){if(false){object bad{}}return 1;};}",
                "void unused<T>(T x){value f=(){if(false){print(x);}return 1;};}"))
            objects.rejected(source+" shared void run(){}",Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void classfileCallableLimitIsLocatedBeforeEmission() throws Exception {
        String parameters=java.util.stream.IntStream.range(0,128).mapToObj(i->"Integer n"+i)
                .collect(java.util.stream.Collectors.joining(","));
        var result=objects.rejected("void unused(){value f=("+parameters+")=>1;} shared void run(){}",Diagnostic.Origin.UNSUPPORTED);
        assertTrue(result.diagnostics().stream().anyMatch(d->d.message().contains("parameter-slot limit")),result.diagnostics().toString());
    }
    @Test void closureInternalFailureRetainsEvidence() throws Exception {
        var out=temp.resolve("internal");
        var failure=assertThrows(IllegalStateException.class,()->CeylonJvmCompiler.compile(
                List.of(new SourceUnit("test.ceylon","","shared void run(){value f=()=>1;print(f());}")),
                RuntimeTestInputs.options(new EntryPoint("","run"),out),app->{
                    var emitted=new JavaEmitter().emit(app);
                    return new JavaEmitter.Output(emitted.source()+"invalid Java",emitted.sourceMap(),emitted.referencedTypes());
                },stage->{throw new AssertionError("publication reached");}));
        assertTrue(failure.getMessage().contains("staging retained"));assertFalse(Files.exists(out));
        try(var paths=Files.list(temp)){
            var stage=paths.filter(p->p.getFileName().toString().startsWith(".fenix-staging-")).findFirst().orElseThrow();
            assertTrue(Files.exists(stage.resolve("INTERNAL-FAILURE.txt")));
            assertTrue(Files.readString(stage.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java")).contains("$closure0"));
            assertTrue(Files.readString(stage.resolve("source-map.tsv")).contains("test.ceylon"));
        }
    }
}
