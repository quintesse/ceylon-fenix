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
    @Test void canonicalClassesAndJar() throws Exception {
        Path root=Path.of("../specs/experiments/017-original-not");
        var sources=new ArrayList<SourceUnit>();
        try(var paths=Files.walk(root.resolve("candidate"))){
            for(var path:paths.filter(p->p.toString().endsWith(".ceylon")).sorted().toList()){
                var relative=root.resolve("candidate").relativize(path);
                sources.add(new SourceUnit(relative.toString(),relative.getParent().toString().replace('\\','.'),Files.readString(path)));
            }
        }
        var result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("canonical")));
        var classes=objects.helper.classes(result);
        var expected=Files.readString(root.resolve("candidate.expected.txt")).replace("\r\n","\n");
        var run=objects.helper.tool("java","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(expected,run.output());
        Path jar=temp.resolve("canonical.jar");
        var pack=objects.helper.tool("jar","--create","--file",jar.toString(),"--main-class",result.mainClass(),"-C",classes.toString(),".");
        assertEquals(0,pack.exit(),pack.output());
        var launch=objects.helper.tool("java","-jar",jar.toString());
        assertEquals(0,launch.exit(),launch.output());assertEquals(expected,launch.output());
    }

    @Test void genuineAndHomonymStayDistinctAndAnnotationsIntact() throws Exception {
        var sources = List.of(new SourceUnit("run.ceylon","app", """
            import ceylon.language {invert=not}
            class Sample(){}Boolean yes(Sample x)=>true;
            Boolean not<in Value>(Boolean(Value) p)(Value val)=>p(val);
            shared void run(){print(not<Sample>(yes)(Sample()));print(invert(yes)(Sample()));}
            """));
        TypecheckResult[] observed = {null};
        var result = CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("mixed")),
                new JavaEmitter()::emit, stage -> {}, inputs -> observed[0] = CeylonTypechecker.check(inputs));
        var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("true\nfalse\n",run.output());
        var method=observed[0].executableLanguageFunction().method();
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
        result=CeylonJvmCompiler.compile(sources,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("forged")));
        assertTrue(result.successful(),result.diagnostics().toString());
        var map=Files.readString(temp.resolve("forged/source-map.tsv"));
        assertTrue(map.contains("user:"+VerifiedLanguageFunction.SOURCE));
        var run=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals("true\n",run.output());
    }
    @Test void originalNotExecutesOnText() throws Exception {
        objects.execute("Boolean yes(String x)=>true;shared void run(){print(not<String>(yes)(\"x\"));}","false\n");
    }
    @Test void ordinaryMetadataAndOutOfDomainUsesStillFailBeforeEmission() throws Exception {
        for (String source : List.of(
                "\"doc\" shared void run(){}",
                "tagged(\"Functions\") shared void run(){}",
                "void bad(\"doc\" Boolean p){}shared void run(){}",
                "Boolean yes(Integer x)=>true;shared void run(){print(not<Integer>(yes)(1));}",
                "Boolean yes(Boolean x)=>true;shared void run(){print(not<Boolean>(yes)(true));}",
                "Boolean yes(String? x)=>true;shared void run(){print(not<String?>(yes)(null));}")) {
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("bad.ceylon","app",source)),
                    new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("bad-"+UUID.randomUUID())),
                    app -> {throw new AssertionError("emission on rejected source");},stage -> {throw new AssertionError("publication");});
            assertFalse(result.successful());assertTrue(result.diagnostics().stream().anyMatch(d->d.line()>0 && d.column()>0));
            assertTrue(result.artifacts().isEmpty());
        }
    }
}
