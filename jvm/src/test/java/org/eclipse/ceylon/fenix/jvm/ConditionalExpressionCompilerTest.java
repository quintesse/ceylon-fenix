package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

class ConditionalExpressionCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }
    private void assertLogicalPrefixLoweredOnce(String operator, int operands) {
        var prefixLocation = new Location("chain.ceylon", 1, 3);
        var literal = new BooleanLiteral(true, prefixLocation);
        Expr original = new SelectExpr(Kind.BOOLEAN, literal, literal, literal, prefixLocation);
        for (int i = 1; i < operands; i++) {
            var location = new Location("chain.ceylon", i + 1, 5);
            original = new BinaryExpr(Kind.BOOLEAN, operator.equals("&&") ? BinaryOperator.AND : BinaryOperator.OR,
                    original, new BooleanLiteral(true, location), location);
        }
        var statement = new Statement("return", null, null, original, List.of(), List.of(), prefixLocation);
        var function = new Function("chain", Kind.BOOLEAN, List.of(), List.of(statement), prefixLocation);
        var lowered = new ExpressionRegions().lower(new Application(List.of(function), "chain"))
                .functions().getFirst().body().getFirst().expression();
        assertEquals(Kind.BOOLEAN, lowered.type());
        var region = assertInstanceOf(RegionExpr.class, lowered).region();
        assertEquals(2, region.statements().size());
        // Only the prefix select allocates a temporary. Repeated traversal consumes
        // identities even when its earlier results are discarded. Check a short
        // chain before a long one so the old defect fails deterministically first.
        var declaration = region.statements().getFirst();
        assertEquals("$e0", declaration.binding());
        assertEquals(prefixLocation, declaration.location());
        assertEquals(Kind.BOOLEAN, declaration.type());
        var value = region.value();
        for (int i = operands - 1; i > 0; i--) {
            var expected = assertInstanceOf(BinaryExpr.class, original);
            var actual = assertInstanceOf(BinaryExpr.class, value);
            assertEquals(expected.operator(), actual.operator());
            assertEquals(expected.type(), actual.type());
            assertEquals(expected.location(), actual.location());
            assertEquals(expected.right(), actual.right());
            original = expected.left(); value = actual.left();
        }
        assertEquals("$e0", assertInstanceOf(LocalRead.class, value).binding());
        assertEquals(Kind.BOOLEAN, value.type()); assertEquals(prefixLocation, value.location());
    }
    @Test void longLogicalChainsLowerEachOperandOnce() {
        for (String operator : List.of("&&", "||"))
            for (int operands : List.of(8, 256)) assertLogicalPrefixLoweredOnce(operator, operands);
    }
    @Test void longLogicalChainsKeepConditionalEffectsOrderedAndLazy() throws Exception {
        // Fail before executing long source chains if duplicate traversal returns.
        for (String operator : List.of("&&", "||")) assertLogicalPrefixLoweredOnce(operator, 8);
        String and = " && true".repeat(64), or = " || false".repeat(64);
        objects.execute("""
            Boolean mark(String label,Boolean result){print(label);return result;}
            shared void run(){
                print(true AND);
                print(false OR);
                print((if(mark("and-condition",true)) then mark("and-first",true) else mark("BAD",false)) AND
                    && (if(mark("and-next",true)) then mark("and-taken",true) else mark("BAD",false)) AND
                    && mark("and-last",true));
                print(mark("and-stop",false) AND
                    && (if(mark("BAD",true)) then mark("BAD",true) else false) && mark("BAD",true));
                print((if(mark("or-condition",false)) then mark("BAD",true) else mark("or-first",false)) OR
                    || (if(mark("or-next",false)) then mark("BAD",true) else mark("or-taken",false)) OR
                    || mark("or-last",true));
                print(mark("or-stop",true) OR
                    || (if(mark("BAD",true)) then mark("BAD",true) else false) || mark("BAD",true));
            }
            """.replace(" AND", and).replace(" OR", or),
            "true\nfalse\nand-condition\nand-first\nand-next\nand-taken\nand-last\ntrue\nand-stop\nfalse\nor-condition\nor-first\nor-next\nor-taken\nor-last\ntrue\nor-stop\ntrue\n");
    }
    @Test void booleanRegionsComposeInExistingContexts() throws Exception {
        objects.execute("""
            Integer mark(String s,Integer n){print(s);return n;}
            Integer sum(Integer a,Integer b)=>a+b;
            interface I {shared default Integer n=>if(true) then 1 else 9; shared Boolean flag=>if(false) then true else false;}
            class C(shared Integer x) satisfies I {shared actual Integer n=>if(x>0) then x else 0;}
            shared void run(){
                variable Integer x=if(true) then 2 else 9;
                x=if(false) then 8 else x+1;
                print(C(if(true) then x else 0).n);
                print(C(1).flag);
                print(sum(mark("left",1),if(true) then mark("right",2) else mark("BAD",3)));
                print(mark("arith",4)+(if(false) then 9 else mark("rhs",5)));
                print("t:``if(true) then x else 0``");
                print(false && (if(true) then mark("BAD",1)>0 else false));
                print(true || (if(true) then mark("BAD",1)>0 else false));
                if(if(true) then true else false){print("if");}
                while(if(x>0) then true else false){x=x-1;if(x>0){continue;}print("last");}
                print(if(false) then "bad" else if(true) then "nested" else "bad");
            }
            """, "3\nfalse\nleft\nright\n3\narith\nrhs\n9\nt:3\nfalse\ntrue\nif\nlast\nnested\n");
    }

    @Test void callReceiversAndCallablesPrecedeArgumentRegions() throws Exception {
        objects.execute("""
            class Box(Integer base) { shared Integer add(Integer n)=>base+n; }
            Box receiver(){print("receiver");return Box(10);}
            Integer(Integer) callable(){print("callable");return (Integer n)=>20+n;}
            Integer argument(String label){print(label);return 2;}
            shared void run(){
                print(receiver().add(if(true) then argument("member argument") else argument("BAD")));
                print(callable()(if(false) then argument("BAD") else argument("indirect argument")));
            }
            """, "receiver\nmember argument\n12\ncallable\nindirect argument\n22\n");
    }

    @Test void singletonSwitchExpressionsPreserveNarrowingAndEvaluationOrder() throws Exception {
        objects.execute("""
            abstract class Signal() of red | green {}
            object red extends Signal() { shared String label() => "stop"; }
            object green extends Signal() { shared String label() => "go"; }
            String label(Signal s) => switch (s)
                case (red) let (text = s.label()) text
                case (package.green) let (text = s.label()) text;
            Signal read(Signal s) { print("select"); return s; }
            Signal failSelector() { print("selector failed"); throw OverflowException("selector"); }
            Integer failArm() { print("arm failed"); throw OverflowException("arm"); }
            Integer mark(String tag, Integer n) { print(tag); return n; }
            Integer sum(Integer a, Integer b, Integer c) { print("callee"); return a+b+c; }
            shared void run() {
                print(label(red)); print(label(green));
                print(sum(mark("before", 1),
                    switch (read(green)) case (red) failArm() case (green) mark("chosen", 2),
                    mark("after", 3)));
                print(switch (read(red)) case (red) true case (green) false);
                print(false && (switch (read(green)) case (red) true case (green) false));
                try {
                    print(sum(mark("before failure", 1),
                        switch (read(red)) case (red) failArm() case (green) mark("BAD", 2),
                        mark("BAD", 3)));
                } catch (OverflowException failure) { print("caught arm"); }
                try {
                    print(switch (failSelector()) case (red) mark("BAD", 1) case (green) mark("BAD", 2));
                } catch (OverflowException failure) { print("caught selector"); }
            }
            """, "stop\ngo\nbefore\nselect\nchosen\nafter\ncallee\n6\nselect\ntrue\nfalse\nbefore failure\nselect\narm failed\ncaught arm\nselector failed\ncaught selector\n");
    }

    @Test void singletonSwitchExpressionsRejectUnsupportedCasesAndResultsBeforePublication() throws Exception {
        String header = "import ceylon.language { low=smaller }\n";
        var missing = objects.rejected(header + """
            String label(Comparison c) => switch (c) case (low) "down" case (equal) "same";
            shared void run() {}
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(missing.diagnostics().stream().anyMatch(d -> d.line() == 2 && d.column() > 0
                && d.message().contains("case types must cover all cases")), missing.diagnostics().toString());
        var duplicate = objects.rejected(header + """
            String label(Comparison c) =>
                switch (c) case (low) "down" case (equal) "same" case (larger) "up" case (smaller) "duplicate";
            shared void run() {}
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(duplicate.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                && d.message().contains("disjoint")), duplicate.diagnostics().toString());

        var rejected = List.of(
                Map.entry("switch (c) case (low | equal) 0 case (larger) 1", "one named singleton"),
                Map.entry("switch (c) case (low) 0 else 1", "without else"),
                Map.entry("switch (c) case (is Comparison) 0", "one named singleton"),
                Map.entry("switch (value chosen = c) case (low) 0 case (equal) 1 case (larger) 2", "without a new binding"),
                Map.entry("switch (c) case (low) 0 case (equal) 1 case (larger) \"up\"", "non-null Integer, Boolean or String"),
                Map.entry("switch (c) case (low) null case (equal) \"same\" case (larger) \"up\"", "non-null Integer, Boolean or String"),
                Map.entry("switch (c) case (low) low case (equal) equal case (larger) larger", "non-null Integer, Boolean or String"),
                Map.entry("switch (c) case (low) 1.0 case (equal) 2.0 case (larger) 3.0", "non-null Integer, Boolean or String"));
        for (var example : rejected) {
            var result = objects.rejected(header + "void label(Comparison c) { value result =\n"
                    + example.getKey() + "; }\nshared void run() {}", Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                    && d.message().contains(example.getValue())), example.getKey() + result.diagnostics());
        }
    }

    @Test void exactTypeSwitchesSnapshotSelectorsAndNarrowOnlyTheSelectedArm() throws Exception {
        objects.execute("""
            class Label(shared String text) {}
            class Note(shared String text) {}
            Integer|Label read(Boolean integer) {
                print("select");
                if (integer) { return 7; }
                return Label("label");
            }
            void classify(Boolean integer) {
                switch (read(integer))
                case (Integer) { print("integer"); }
                case (Label) { print("reference"); }
            }
            void display(Integer|Label item) {
                switch (item)
                case (is Integer) { print(item + 1); }
                case (is Label) { print(item.text); }
            }
            String describe(Integer|Label item) =>
                switch (item) case (is Label) item.text case (Integer) item.string;
            String describeOther(Label|Note item) =>
                switch (item) case (Label) item.text case (Note) item.text;
            String mark(String tag, String item) { print(tag); return item; }
            String fail() { print("fail"); throw OverflowException("chosen arm"); }
            String join(String left, String middle, String right) => left + middle + right;
            shared void run() {
                classify(true);
                classify(false);
                display(read(true));
                display(read(false));
                print(describe(read(true)));
                print(describe(read(false)));
                print(describeOther(Note("note")));
                print(join(mark("before", "["),
                    switch (read(false)) case (Integer) fail() case (Label) mark("chosen", "ok"),
                    mark("after", "]")));
                try {
                    print(join(mark("before", "["),
                        switch (read(true)) case (Integer) fail() case (Label) mark("BAD", "bad"),
                        mark("BAD", "]")));
                } catch (OverflowException failure) { print("caught"); }
            }
            """, """
            select
            integer
            select
            reference
            select
            8
            select
            label
            select
            7
            select
            label
            note
            before
            select
            chosen
            after
            [ok]
            before
            select
            fail
            caught
            """);
    }

    @Test void exactTypeSwitchesRejectUnsupportedShapesBeforePublication() throws Exception {
        String types = "class Label() {}\n";
        for (var example : List.of(
                Map.entry("Integer|String item", "switch (item) case (Integer) 0 case (String) 1"),
                Map.entry("Integer|Label|Null item", "switch (item) case (Integer) 0 case (Label) 1 case (Null) 2"))) {
            var source = types + "Integer rejected(" + example.getKey() + ") =>\n    "
                    + example.getValue() + ";\nshared void run() {}";
            var result = objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("two disjoint alternatives")),
                    example.getValue() + result.diagnostics());
        }
        for (var example : List.of(
                Map.entry("switch (item) case (Integer|Label) 0", "distinct exact alternative"),
                Map.entry("switch (item) case (1) 0 case (Integer) 1 case (Label) 2", "one named singleton or one type"),
                Map.entry("switch (item) case (Integer) 0 else 1", "without else"),
                Map.entry("switch (value selected = item) case (Integer) 0 case (Label) 1", "without a new binding"))) {
            var source = types + "Integer rejected(Integer|Label item) =>\n    "
                    + example.getKey() + ";\nshared void run() {}";
            var result = objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains(example.getValue())),
                    example.getKey() + result.diagnostics());
        }
        for (var example : List.of(
                Map.entry("switch (item) case (Integer) 0", "case types must cover all cases"),
                Map.entry("switch (item) case (Integer) 0 case (Label) 1 case (is Integer) 2", "disjoint"))) {
            var source = types + "Integer rejected(Integer|Label item) =>\n    "
                    + example.getKey() + ";\nshared void run() {}";
            var result = objects.rejected(source, Diagnostic.Origin.SEMANTIC);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                    && d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains(example.getValue())),
                    example.getKey() + result.diagnostics());
        }
    }

    @Test void nothingResultsOutsideAdmittedValuePositionsFailBeforePublication() throws Exception {
        var frontend = objects.rejected("Nothing wrong() => \"value\";\nshared void run() {}",
                Diagnostic.Origin.SEMANTIC);
        assertTrue(frontend.diagnostics().stream().anyMatch(d -> d.line() == 1
                && d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("Nothing")),
                frontend.diagnostics().toString());
        var backend = objects.rejected("""
            Nothing stop(String label) { throw AssertionError(label); }
            String? nullableResult() => stop("nullable");
            void twoArms(Boolean flag) { print(if (flag) then stop("one") else stop("two")); }
            String namedCall() => stop { label = "named"; };
            void save() { value stored = stop("stored"); }
            void reference() { value callback = stop; }
            shared void run() {}
            """, Diagnostic.Origin.UNSUPPORTED);
        for (var failure : Map.of(2, "value position", 3, "normally completing arm",
                4, "direct positional use", 5, "direct positional use", 6, "function values").entrySet()) {
            assertTrue(backend.diagnostics().stream().anyMatch(d -> d.line() == failure.getKey() && d.column() > 0
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains(failure.getValue())),
                    backend.diagnostics().toString());
        }
        for (var firstArm : List.of("stop()", "id(stop())")) {
            var nested = objects.rejected("""
                Nothing stop() { throw AssertionError("stop"); }
                String id(String text) => text;
                String pick(Boolean flag) => if (flag) then %s else id(stop());
                shared void run() {}
                """.formatted(firstArm), Diagnostic.Origin.UNSUPPORTED);
            assertTrue(nested.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() == 30
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("normally completing arm")),
                    nested.diagnostics().toString());
        }
        objects.execute("""
            Nothing stop() { print("stop"); throw OverflowException("stop"); }
            String id(String text) { print("BAD"); return text; }
            String pick(Boolean flag) => if (flag) then id(stop()) else "ok";
            shared void run() {
                print(pick(false));
                try { print(pick(true)); }
                catch (OverflowException failure) { print("caught"); }
            }
            """, "ok\nstop\ncaught\n");
    }

    @Test void snapshotsDefaultsAndPrimitivePairsAreLazy() throws Exception {
        objects.execute("""
            String? read(String? s){print("read");return s;}
            String? choose(String? s)=>if(exists s) then s else s;
            shared void run(){
                print((true then 7) else 9);print((false then false) else true);
                String? absent=false then "BAD";print(absent else "none");
                print(if(exists s=read("outer")) then
                    (if(exists inner=read("inner")) then inner else "BAD") else "BAD");
                print(choose(null) else "null-view");
                print(read(null) else (read(null) else "end"));
                print(if(exists s=read(null)) then s else "empty");
            }
            """, "7\ntrue\nnone\nread\nread\ninner\nnull-view\nread\nread\nend\nread\nempty\n");
    }
    @Test void newlyAdmittedNullableTextNegativesBecomeExecutionControls() throws Exception {
        objects.execute("""
            shared void run(){String? s=null; value x=s else "x";
                value y=if(exists s) then s else "y";print(x);print(y);}
            """, "x\ny\n");
    }
    @Test void optionalSourceReferencesKeepSelectionLazyAndPreserveIdentity() throws Exception {
        objects.execute("""
            class Label(shared String text) {}
            Boolean mark(Boolean available) { print("test"); return available; }
            Label found(Label item) { print("found"); return item; }
            Label? find(Boolean available, Label item) =>
                if (mark(available)) then found(item) else null;
            Label? reverse(Boolean absent, Label item) =>
                if (absent) then null else item;
            Label fallback(Label item) { print("fallback"); return item; }
            Label resolve(Boolean available, Label present, Label other) =>
                find(available, present) else fallback(other);
            Nothing stop() { print("throw"); throw OverflowException("fallback"); }
            Label require(Boolean available, Label item) => find(available, item) else stop();
            shared void run() {
                Label present = Label("present");
                Label other = Label("other");
                print(identical(resolve(true, present, other), present));
                print(identical(resolve(false, present, other), other));
                print((reverse(true, present) else (reverse(false, other) else stop())).text);
                print(((if (true) then find(true, present) else null) else stop()).text);
                print(require(true, present).text);
                try { print(require(false, present).text); }
                catch (OverflowException failure) { print("caught"); }
            }
            """, "test\nfound\ntrue\ntest\nfallback\ntrue\nother\ntest\nfound\npresent\ntest\nfound\npresent\ntest\nthrow\ncaught\n");
    }
    @Test void optionalSourceReferenceOperatorsRejectOtherReferenceCarriersBeforePublication() throws Exception {
        String types = """
            class Label() {}
            class Other() {}
            """;
        for (var example : List.of(
                Map.entry("value result = if (flag) then Label() else item;", "Conditional branches require"),
                Map.entry("value result = maybe else another;", "Defaulting requires"),
                Map.entry("value result = maybe else Other();", "Defaulting requires"),
                Map.entry("value result = flag then Label();", "Standalone then requires"))) {
            var source = types + "void rejected(Boolean flag, Label item, Label? maybe, Label? another) {\n"
                    + "    " + example.getKey() + "\n}\nshared void run() {}";
            var result = objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 4 && d.column() > 0
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains(example.getValue())),
                    example.getKey() + result.diagnostics());
        }
    }
    @Test void uncheckedTextJoinsRetainPhysicalNullability() throws Exception {
        var dependency = temp.resolve("effects");
        objects.helper.javac(dependency, "demo.Raw", """
            package demo; public final class Raw {
                public static String absent(){System.out.println("read");return null;}
            }
            """);
        objects.execute("""
            import demo {Raw}
            shared void run(){String? s=if(true) then Raw.absent() else "bad";
                print(s else "null"); value inferred=if(false) then "bad" else Raw.absent();
                print(inferred else "inferred");
                String? fallback=Raw.absent() else Raw.absent();print(fallback else "nullable");}
            """, "read\nnull\nread\ninferred\nread\nread\nnullable\n", dependency);
        for (var body : List.of("String s=if(true) then Raw.absent() else \"x\";",
                "String? s=true then Raw.absent();", "print(true then Raw.absent() else \"x\");",
                "String s=switch (1<=>2) case (smaller) Raw.absent() case (equal) \"same\" case (larger) \"up\";")) {
            var result = objects.helper.compile("import demo {Raw} shared void run(){"+body+"}", dependency);
            org.junit.jupiter.api.Assertions.assertFalse(result.successful(), result.diagnostics().toString());
            org.junit.jupiter.api.Assertions.assertTrue(result.artifacts().isEmpty());
        }
    }
    @Test void everyCanonicalBinaryCollisionStopsBeforeEmission() throws Exception {
        String referenceSource="interface A {shared Integer n=>if(true) then 1 else 2;} class C() satisfies A {} shared void run(){print(C().n);}";
        for (var suffix : List.of("", "$$t0", "$$t1", "$$fixedTuple")) {
            var source = suffix.equals("$$fixedTuple") ? "shared void run(){print([1,\"two\"].size);}" : referenceSource;
            var dependency=temp.resolve("collision"+objects.helper.sequence++);
            var binary=CeylonJvmCompiler.MAIN_CLASS+suffix;
            objects.helper.javac(dependency,binary,"package org.eclipse.ceylon.fenix.generated; public class Program"+suffix+" {}");
            for (var input : List.of(dependency,objects.helper.jar(dependency))) {
                var output=temp.resolve("collision-out"+objects.helper.sequence++);
                assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
                        List.of(new SourceUnit("test.ceylon","",source)),RuntimeTestInputs.options(new EntryPoint("","run"),output,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(input))),
                        app->{throw new AssertionError("collision emitted");},stage->{throw new AssertionError("collision published");}));
                assertFalse(Files.exists(output));
            }
        }
    }
    @Test void regionsResistHostileDependencyNamesAndRecheckMutation() throws Exception {
        var dependency=temp.resolve("hostile");
        for(String name:List.of("java","org","demo","String","Program$$unused","System","AssertionError"))
            objects.helper.javac(dependency,"org.eclipse.ceylon.fenix.generated."+name,
                "package org.eclipse.ceylon.fenix.generated; public class "+name+" {}");
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers {public static long next(){return 42;}}");
        String source="""
            import demo {Numbers}
            interface String {shared default Integer number()=>if(true) then Numbers.next() else 0;}
            interface Child satisfies String {shared actual Integer number()=>true then Numbers.next() else 0; shared String up()=>this;}
            interface Leaf satisfies Child {}
            interface Program {shared String self(String other)=>other;}
            class System() satisfies Leaf & Program {}
            shared void run(){value item=System(); print(item.self(item.up()).number());}
            """;
        for(var input:List.of(dependency,objects.helper.jar(dependency))) objects.execute(source,"42\n",input);
        var output=temp.resolve("mutated-output");
        assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","",source)),RuntimeTestInputs.options(new EntryPoint("","run"),output,
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
            app->{
                try {Files.write(dependency.resolve("demo/Numbers.class"),new byte[]{1});}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
                return new JavaEmitter().emit(app);
            },stage->fail("mutated dependency published")));
        assertFalse(Files.exists(output));
    }
    @Test void regionPublicationCannotReplaceRacingDestination() throws Exception {
        var output=temp.resolve("race");
        assertThrows(FileAlreadyExistsException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","","interface A {shared Integer n=>if(true) then 1 else 2;} interface B satisfies A {} class C() satisfies B {} shared void run(){print(C().n);}")),
            RuntimeTestInputs.options(new EntryPoint("","run"),output),new JavaEmitter()::emit,
            stage->{try {Files.createDirectory(output); Files.writeString(output.resolve("sentinel"),"preserved");}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}}));
        assertEquals("preserved",Files.readString(output.resolve("sentinel")));
        try(var files=Files.list(temp)){assertFalse(files.anyMatch(f->f.getFileName().toString().startsWith(".fenix-staging-")));}
    }

}
