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

    static java.lang.reflect.Method sourceMethod(Class<?> program, ScalarIr.Application app,
            String fixture, String marker) {
        var line = fixture.lines().takeWhile(source -> !source.contains(marker)).count() + 1;
        var binding = app.functions().stream().filter(f -> f.location().source().equals("test.ceylon")
                && f.location().line() == line).findFirst().orElseThrow().binding();
        var method = Arrays.stream(program.getDeclaredMethods()).filter(m -> m.getName().equals(binding)).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    static String sequenceSizeSlot(Class<?> sequence) {
        var methods = Arrays.stream(sequence.getMethods())
                .filter(method -> method.getParameterCount() == 0 && method.getReturnType() == long.class)
                .toList();
        assertEquals(1, methods.size(), () -> "Expected one emitted size slot on " + sequence.getName() + ": " + methods);
        return methods.getFirst().getName();
    }

    static Object fieldValue(Object owner, String name) throws ReflectiveOperationException {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    static Class<?> privateClass(Class<?> program, ScalarIr.Kind type) throws ClassNotFoundException {
        return program.getClassLoader().loadClass(program.getName() + "$" + ((ScalarIr.Reference) type).binding());
    }

    void assertStageFailures(JvmCompileResult result,String cp,int mode,List<String> effects,List<String> failures) throws Exception {
        for(var stage:failures) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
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
