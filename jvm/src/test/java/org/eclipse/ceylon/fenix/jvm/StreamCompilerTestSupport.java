package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

abstract class StreamCompilerTestSupport {
    @TempDir(factory=JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest();
        objects.temp = temp;
        objects.setup();
    }

    void assertStageFailures(JvmCompileResult result,String cp,int mode,List<String> effects,List<String> failures) throws Exception {
        for(var stage:failures) {
            var run=objects.helper.runJava("-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var lines=run.output().lines().toList();
            int count=effects.indexOf(stage)+1;
            assertEquals(effects.subList(0,count),lines.subList(0,count),run.output());
            assertTrue(lines.get(count).contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());
            assertFalse(lines.contains("bad"),run.output());
        }
    }
}
