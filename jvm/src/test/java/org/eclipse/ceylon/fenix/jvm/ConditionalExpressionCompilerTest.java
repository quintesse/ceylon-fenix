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
                "String? s=true then Raw.absent();", "print(true then Raw.absent() else \"x\");")) {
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
                        List.of(new SourceUnit("test.ceylon","",source)),new JvmCompileOptions(new EntryPoint("","run"),output,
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
            List.of(new SourceUnit("test.ceylon","",source)),new JvmCompileOptions(new EntryPoint("","run"),output,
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
            new JvmCompileOptions(new EntryPoint("","run"),output),new JavaEmitter()::emit,
            stage->{try {Files.createDirectory(output); Files.writeString(output.resolve("sentinel"),"preserved");}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}}));
        assertEquals("preserved",Files.readString(output.resolve("sentinel")));
        try(var files=Files.list(temp)){assertFalse(files.anyMatch(f->f.getFileName().toString().startsWith(".fenix-staging-")));}
    }

}
