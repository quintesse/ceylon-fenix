package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import static org.junit.jupiter.api.Assertions.*;

class ConditionalExpressionCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }

    @Test void longLogicalChainsKeepConditionalEffectsOrderedAndLazy() throws Exception {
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

    @Test void nothingResultsOutsideAdmittedValuePositionsFailBeforePublication() throws Exception {
        var frontend = objects.rejected("Nothing wrong() => \"value\";\nshared void run() {}",
                Diagnostic.Origin.SEMANTIC);
        assertTrue(frontend.diagnostics().stream().anyMatch(d -> d.line() == 1
                && d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("Nothing")),
                frontend.diagnostics().toString());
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
                print(s else "null"); String? inferred=if(false) then "bad" else Raw.absent();
                print(inferred else "inferred");
                String? fallback=Raw.absent() else Raw.absent();print(fallback else "nullable");}
            """, "read\nnull\nread\ninferred\nread\nread\nnullable\n", dependency);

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
        assertFalse(Files.exists(output));
    }

}
