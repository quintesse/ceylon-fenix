package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class OriginalNotCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() { objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup(); }


    @Test void genuineAndHomonymStayDistinctAndAnnotationsIntact() throws Exception {
        var sources = List.of(new SourceUnit("run.ceylon","app", """
            import ceylon.language {invert=not}
            class Sample(){}Boolean yes(Sample x)=>true;
            Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);
            shared void run(){print(not<Sample>(yes)(Sample()));print(invert(yes)(Sample()));}
            """));
        TypecheckResult[] observed = {null};
        var result = CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("mixed")),
                new JavaEmitter()::emit, stage -> {},
                (inputs, dependencies) -> observed[0] = CeylonTypechecker.checkPrepared(inputs, dependencies));
        var run=objects.helper.runJava("-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("true\nfalse\n",run.output());
        var method=(org.eclipse.ceylon.compiler.typechecker.tree.Tree.MethodDeclaration)observed[0].executableLanguageFunction().method();
        assertNotNull(method.getAnnotationList().getAnonymousAnnotation());
        assertEquals(3,method.getAnnotationList().getAnnotations().size());
        assertNotNull(((org.eclipse.ceylon.compiler.typechecker.tree.Tree.ValueParameterDeclaration)
                method.getParameterLists().getFirst().getParameters().getFirst()).getTypedDeclaration().getAnnotationList().getAnonymousAnnotation());
        assertTrue(Files.readString(temp.resolve("mixed/source-map.tsv")).contains(VerifiedLanguageFunction.SOURCE+"\t17\t13"));
    }
    @Test void absentUseEmitsNoLibraryAndDisplayPathCannotGrantTrust() throws Exception {
        var result = objects.execute("shared void run(){print(true);}","true\n");
        assertFalse(Files.readString(objects.helper.classes(result).getParent().resolve("source-map.tsv")).contains(VerifiedLanguageFunction.SOURCE));
        var sources = List.of(new SourceUnit(VerifiedLanguageFunction.SOURCE,"app",
                "class Sample(){}Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);Boolean yes(Sample x)=>true;shared void run(){print(not(yes)(Sample()));}"));
        result=CeylonJvmCompiler.compile(sources,RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("forged")));
        assertTrue(result.successful(),result.diagnostics().toString());
        var map=Files.readString(temp.resolve("forged/source-map.tsv"));
        assertTrue(map.contains("user:"+VerifiedLanguageFunction.SOURCE));
        var run=objects.helper.runJava("-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals("true\n",run.output());
    }
    @Test void originalNotExecutesOnText() throws Exception {
        objects.execute("Boolean yes(String x)=>true;shared void run(){print(not<String>(yes)(\"x\"));}","false\n");
    }

    @Test void userDocumentationCannotGrantTrustedLibraryAdmission() throws Exception {
        objects.rejected("\"doc\" shared void run(){}", org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED);
    }
}
