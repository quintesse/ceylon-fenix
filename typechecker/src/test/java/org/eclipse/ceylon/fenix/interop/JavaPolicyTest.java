package org.eclipse.ceylon.fenix.interop;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

class JavaPolicyTest {
    @TempDir(factory = JavaInputsTest.WorkspaceTemp.class) Path temp;
    @TestFactory Stream<DynamicTest> excludedOwnersAndWholeAccessibleSurface() {
        var cases = List.of(
            "public class Owner {}", "final class Owner {}", "public interface Owner {}", "public enum Owner { ONE }",
            "public record Owner(long n) {}", "public @interface Owner {}", "public final class Owner<T> {}",
            "public final class Owner extends java.util.ArrayList<Long> {}", "public final class Owner implements Runnable {public void run(){}}",
            "public final class Owner {public long answer(){return 1;}}", "public final class Owner {protected static long answer(){return 1;}}",
            "public final class Owner {public static long x;}", "public final class Owner {protected static long x;}",
            "public final class Owner {public static class Nested {}}", "public final class Owner {protected static class Nested {}}",
            "public final class Owner {public static int answer(){return 1;}}", "public final class Owner {public static short answer(){return 1;}}",
            "public final class Owner {public static byte answer(){return 1;}}", "public final class Owner {public static char answer(){return 'a';}}",
            "public final class Owner {public static float answer(){return 1;}}", "public final class Owner {public static double answer(){return 1;}}",
            "public final class Owner {public static Boolean answer(){return true;}}", "public final class Owner {public static long answer(Boolean n){return 1;}}",
            "public final class Owner {public static void answer(){}}", "public final class Owner {public static String answer(){return null;}}",
            "public final class Owner {public static Long answer(){return null;}}", "public final class Owner {public static long answer(int n){return n;}}",
            "public final class Owner {public static long answer(long[] n){return 1;}}", "public final class Owner {public static long answer(long... n){return 1;}}",
            "public final class Owner {public static long answer() throws Exception{return 1;}}", "public final class Owner {public static <T> long answer(){return 1;}}",
            "public final class Owner {public static native long answer();}",
            "public final class Owner {public static long answer(long n){return n;} public static int answer(int n){return n;}}",
            "public final class Owner {public static long getValue(){return 1;}}", "public final class Owner {public static long is_thing(){return 1;}}",
            "public final class Owner {public static long setValue(long n){return n;}}", "public final class Owner {public static long hash(){return 1;}}",
            "public final class Owner {public static long string(){return 1;}}", "public final class Owner {public static long Method(){return 1;}}",
            "public final class Owner {public static long dollar$name(){return 1;}}", "public final class Owner {public static long function(){return 1;}}"
        );
        return java.util.stream.IntStream.range(0, cases.size()).mapToObj(i -> DynamicTest.dynamicTest("surface-" + i, () -> {
            var root = temp.resolve("case" + i); JavaInputsTest.compile(root, "policy.Owner", "package policy; " + cases.get(i));
            var result = CeylonTypechecker.check(List.of(new SourceUnit("test.ceylon", "", "import policy { Owner } shared void run(){}")), new JavaDependencyInputs(List.of(root)));
            assertFalse(result.successful(), cases.get(i)); assertFalse(result.analysisCompleted());
            assertTrue(result.javaBindings().classPath().isEmpty());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED
                    && d.message().contains(root.toAbsolutePath().toString())), result.diagnostics().toString());
        }));
    }
    @Test void helperSurfaceIsNotAdaptedAndInitializerNeverRuns() throws Exception {
        var root = temp.resolve("classes");
        JavaInputsTest.compile(root, "demo.Owner", "package demo; public final class Owner { static {if(true) throw new Error(\"INITIALIZED\");} private static String helper(){return null;} public static synchronized long answer(){return 1;} }");
        JavaInputsTest.compile(root, "demo.Helper", "package demo; public class Helper<T> { public int field; }");
        var result = CeylonTypechecker.check(List.of(new SourceUnit("test.ceylon", "", "import demo { Owner } shared void run(){print(Owner.answer());}")), new JavaDependencyInputs(List.of(root)));
        assertTrue(result.successful(), result.diagnostics().toString());
        var module = result.units().getFirst().compilationUnit().getUnit().getPackage().getModule();
        assertNull(module.getPackage("demo").getMember("Helper", null, false));
    }
    @Test void sourceConflictReservedNamesAndChangedInputs() throws Exception {
        var root = temp.resolve("classes"); JavaInputsTest.compile(root, "demo.Owner", "package demo; public final class Owner {}");
        var input = new JavaDependencyInputs(List.of(root));
        assertThrows(DependencyInputException.class, () -> PreparedJavaDependencies.prepare(input,
                List.of(new SourceUnit("test.ceylon", "demo", "shared void run(){}"))));
        var prepared = PreparedJavaDependencies.prepare(input, List.of());
        Files.write(root.resolve("demo/Owner.class"), new byte[]{1});
        assertThrows(DependencyInputException.class, prepared::recheck);
        for (String pkg : List.of("ceylon.language.hidden", "java.hidden", "javax.tools")) {
            var path = temp.resolve(pkg);
            // Generate a physical reserved name without asking javac to compile a platform package.
            var bytes = java.lang.classfile.ClassFile.of().build(java.lang.constant.ClassDesc.of(pkg + ".Owner"), b -> {});
            Files.createDirectories(path.resolve(pkg.replace('.', '/'))); Files.write(path.resolve(pkg.replace('.', '/') + "/Owner.class"), bytes);
            assertThrows(DependencyInputException.class, () -> PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(path)), List.of()));
        }
    }
}
