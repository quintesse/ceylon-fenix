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
        var run = objects.helper.runJava("-cp", classes + java.io.File.pathSeparator + dep, result.mainClass());
        assertNotEquals(0, run.exit());
        assertTrue(run.output().startsWith("false\ntrue\nready\nthrow\n"), run.output());
        assertTrue(run.output().contains("IllegalStateException: callback"), run.output());
        assertFalse(run.output().contains("LATER"), run.output());
    }
}
