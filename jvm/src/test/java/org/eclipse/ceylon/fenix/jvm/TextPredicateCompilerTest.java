package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** String transport and the original predicate bodies, with observable effects. */
class TextPredicateCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }

    @Test void originalTextBodiesAndShortCircuitEffects() throws Exception {
        String source, expected;
        try (var in = getClass().getResourceAsStream("/programs/text-predicates/candidate/app/run.ceylon")) {
            source = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        try (var in = getClass().getResourceAsStream("/programs/text-predicates/candidate.expected.txt")) {
            expected = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var result = objects.execute(source, expected);
        var map = Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv"));
        for (String name : List.of("not", "and", "or", "identical")) {
            var descriptor = VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d -> d.name().equals(name)).findFirst().orElseThrow();
            assertTrue(map.contains(descriptor.source()), descriptor.name());
        }
    }

    @Test void bothPredicateSlotsRequireExactProjectedSubstitution() throws Exception {
        String template = """
            class Box<T>(T x){}
            Boolean yes(Box<String> x)=>true;
            Boolean wide(Box<out String> x)=>true;
            void unused(){
                %s;
            }
            shared void run(){}
            """;
        var control = objects.helper.compile(template.formatted("and<Box<String>>(yes,yes)"));
        objects.helper.classes(control);
        // Each case has exactly one mismatched callback; another error cannot mask it.
        for (String op : List.of("not", "and", "or")) {
            for (int slot = 0; slot < (op.equals("not") ? 1 : 2); slot++) {
                var arguments = new ArrayList<>(Collections.nCopies(op.equals("not") ? 1 : 2, "yes"));
                arguments.set(slot, "wide");
                String call = op + "<Box<String>>(" + String.join(",", arguments) + ")";
                var result = objects.rejected(template.formatted(call),
                        Diagnostic.Origin.UNSUPPORTED);
                assertTrue(result.diagnostics().stream().anyMatch(d -> d.sourceName().equals("bad.ceylon")
                        && d.severity() == Diagnostic.Severity.ERROR
                        && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.line() == 5 && d.column() == 5
                        && d.message().contains("Unsupported value carrier for scalar consumption")),
                        call + ": " + result.diagnostics());
            }
        }
    }

    @Test void sharedOriginalBodiesKeepTextAndReferenceCapturesDistinct() throws Exception {
        objects.execute("""
            class Sample(){} Boolean ref(Sample x)=>true; Boolean text(String x)=>x!="";
            T() keep<T>(T x)=>()=>x;
            T()()(T) nested<T>(T first)=>(T second)=>()=>()=>first;
            shared void run(){value a=keep<String>("first");value b=keep<String>("second");
              print(b());print(a());print(nested<String>("saved")("shadow")()());
              print(not<String>(text)(""));print(not<Sample>(ref)(Sample()));
              print(and<String>(text,text)("x"));print(or<Sample>(ref,ref)(Sample()));}
            """, "second\nfirst\nsaved\ntrue\nfalse\ntrue\ntrue\n");
    }

    @Test void skippedCallbackCannotThrowAndThrownCallbackStopsLaterEffects() throws Exception {
        var dep = temp.resolve("effects");
        objects.helper.javac(dep, "demo.Fail", """
            package demo; public final class Fail {
              public static boolean fail(){System.out.println("throw");throw new IllegalStateException("callback");}
            }
            """);
        var result = objects.helper.compile("""
            import demo {Fail} Boolean yes(String x)=>true; Boolean no(String x)=>false;
            Boolean bomb(String x)=>Fail.fail();
            shared void run(){print(and<String>(no,bomb)("x"));print(or<String>(yes,bomb)("x"));
              print("ready");and<String>(yes,bomb)("x");print("LATER");}
            """, dep);
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "-cp", classes + java.io.File.pathSeparator + dep, result.mainClass());
        assertNotEquals(0, run.exit());
        assertTrue(run.output().startsWith("false\ntrue\nready\nthrow\n"), run.output());
        assertTrue(run.output().contains("IllegalStateException: callback"), run.output());
        assertFalse(run.output().contains("LATER"), run.output());
    }
}
