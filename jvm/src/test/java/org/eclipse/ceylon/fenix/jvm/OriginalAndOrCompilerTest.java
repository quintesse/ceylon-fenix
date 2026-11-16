package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class OriginalAndOrCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() { objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup(); }
    @Test void canonicalClassesAndJar() throws Exception {
        Path root=Path.of(getClass().getResource("/programs/reference-predicates").toURI());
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

    @Test void unusedAliasedImportsSelectNoneOneOrAllOriginalPredicates() throws Exception {
        for(int mask : List.of(0, 2, 15)){
            String imports="";
            for(int i=0;i<VerifiedLanguageFunction.DESCRIPTORS.size();i++)if((mask&(1<<i))!=0)imports+=(imports.isEmpty()?"":",")+"alias"+i+"="+VerifiedLanguageFunction.DESCRIPTORS.get(i).name();
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("run.ceylon","app",(imports.isEmpty()?"":"import ceylon.language {"+imports+"} ")+"shared void run(){print(true);}")),
                    new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("subset-"+mask)));
            assertTrue(result.successful(),result.diagnostics().toString());
            String map=Files.readString(temp.resolve("subset-"+mask+"/source-map.tsv"));
            for(int i=0;i<VerifiedLanguageFunction.DESCRIPTORS.size();i++)assertEquals((mask&(1<<i))!=0,map.contains("\t"+VerifiedLanguageFunction.DESCRIPTORS.get(i).source()+"\t"));
        }
    }
}
