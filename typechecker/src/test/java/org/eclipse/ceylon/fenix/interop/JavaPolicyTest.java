package org.eclipse.ceylon.fenix.interop;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;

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
            "public final class Owner {public static CharSequence answer(){return null;}}",
            "public final class Owner {public static long answer(Object s){return 1;}}",
            "public final class Owner {public static long answer(CharSequence s){return 1;}}",
            "public final class Owner {public static long answer(String[] s){return 1;}}",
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

    @Test void rawAnnotationsOnReferenceSurfaceAndPrimitiveControls() throws Exception {
        int index=0;
        for (String retention : List.of("RUNTIME", "CLASS")) {
            var annotationRoot = temp.resolve("annotations"+index);
            JavaInputsTest.compile(annotationRoot, "mark.Mark", "package mark; import java.lang.annotation.*; @Retention(RetentionPolicy."+retention+") @Target({ElementType.TYPE,ElementType.METHOD,ElementType.PARAMETER,ElementType.PACKAGE}) public @interface Mark {}");
            JavaInputsTest.compile(annotationRoot, "mark.Use", "package mark; import java.lang.annotation.*; @Retention(RetentionPolicy."+retention+") @Target(ElementType.TYPE_USE) public @interface Use {}");
            for (String body : List.of(
                    "@mark.Mark public final class Owner { public static void write(String s){} }",
                    "public final class Owner { @mark.Mark public static void write(String s){} }",
                    "public final class Owner { public static void write(@mark.Mark String s){} }",
                    "public final class Owner { public static void write(@mark.Use String s){} }",
                    "public final class Owner { public static void write(String s,@mark.Mark long n){} }",
                    "@mark.Mark public final class Owner { public static String read(){return null;} }",
                    "public final class Owner { @mark.Mark public static String read(){return null;} }",
                    "public final class Owner { public static @mark.Use String read(){return null;} }",
                    "public final class Owner { public static String read(@mark.Mark long n){return null;} }")) {
                var root=temp.resolve("annotated"+index++);
                JavaInputsTest.compile(root, "policy.Owner", "package policy; "+body, annotationRoot);
                assertReferenceRejectedBothFormats(root, "annotations on String-bearing");
            }
            var root=temp.resolve("package"+index++);
            JavaInputsTest.compile(root,"policy.Owner","package policy; public final class Owner {public static void write(String s){} }");
            JavaInputsTest.compile(root,"policy.package-info","@mark.Mark package policy;",annotationRoot);
            assertReferenceRejectedBothFormats(root,"annotations on String-bearing");
            var resultRoot = temp.resolve("result-package"+index++);
            JavaInputsTest.compile(resultRoot,"policy.Owner","package policy; public final class Owner {public static String read(){return null;} }");
            JavaInputsTest.compile(resultRoot,"policy.package-info","@mark.Mark package policy;",annotationRoot);
            assertReferenceRejectedBothFormats(resultRoot,"annotations on String-bearing");
            // Annotation classes are intentionally absent from every checked root.
            var primitive=temp.resolve("primitive"+index++);
            JavaInputsTest.compile(primitive,"policy.Owner","package policy; @mark.Mark public final class Owner {@mark.Mark public static long answer(@mark.Mark long n){return n;} }",annotationRoot);
            var control=CeylonTypechecker.check(List.of(new SourceUnit("control.ceylon","","import policy {Owner} shared void run(){print(Owner.answer(1));}")),new JavaDependencyInputs(List.of(primitive)));
            assertTrue(control.successful(),control.diagnostics().toString());
            var privateRoot=temp.resolve("private"+index++);
            JavaInputsTest.compile(privateRoot,"policy.Owner","package policy; public final class Owner {@mark.Mark private static void hidden(String s){} @mark.Mark public static long answer(){return 1;} public static void write(String s){} }",annotationRoot);
            var privateControl=CeylonTypechecker.check(List.of(new SourceUnit("control.ceylon","","import policy {Owner} shared void run(){Owner.write(\"x\");}")),new JavaDependencyInputs(List.of(privateRoot)));
            assertTrue(privateControl.successful(),privateControl.diagnostics().toString());
        }
    }
    @Test void lookalikeStringIsKnownUnsupportedAndMissingStringIsDependencyError() throws Exception {
        var root=temp.resolve("lookalike");
        JavaInputsTest.compile(root,"policy.String","package policy; public final class String {}");
        JavaInputsTest.compile(root,"policy.Owner","package policy; public final class Owner {public static void write(String s){} public static String read(){return null;} }",root);
        assertReferenceRejectedBothFormats(root,"unsupported method signature");
        Files.delete(root.resolve("policy/String.class"));
        var facts=JavaSymbolReader.read(PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(root)),List.of()),Set.of("policy.Owner"));
        assertTrue(facts.get("policy.Owner").missing());
        assertTrue(facts.get("policy.Owner").problem().contains("policy.String"));
    }
    @Test void resultOnlyPackageAnnotationsAcrossRootsAndOrders() throws Exception {
        var annotations = temp.resolve("annotations");
        JavaInputsTest.compile(annotations, "mark.Mark", "package mark; import java.lang.annotation.*; @Retention(RetentionPolicy.CLASS) @Target(ElementType.PACKAGE) public @interface Mark {}");
        var owner = temp.resolve("owner"); var descriptor = temp.resolve("descriptor");
        JavaInputsTest.compile(owner, "policy.Owner", "package policy; public final class Owner {public static String read(){return null;}}");
        JavaInputsTest.compile(descriptor, "policy.package-info", "@mark.Mark package policy;", annotations);
        for (var roots : List.of(List.of(owner,descriptor), List.of(descriptor,owner))) {
            var result = CeylonTypechecker.check(List.of(new SourceUnit("result.ceylon", "", "import policy {Owner} shared void run(){}")), new JavaDependencyInputs(roots));
            assertFalse(result.successful());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin()==Diagnostic.Origin.UNSUPPORTED
                    && d.message().contains("annotations on String-bearing")), result.diagnostics().toString());
        }
    }
    private void assertReferenceRejectedBothFormats(Path root,String message) throws Exception {
        var helper = new JavaInputsTest(); helper.temp=temp;
        Path archive = helper.jar(root, root.getFileName()+".jar");
        for (var input : List.of(root,archive)) {
            var result=CeylonTypechecker.check(List.of(new SourceUnit("annotation.ceylon","","import policy {Owner} shared void run(){}")),new JavaDependencyInputs(List.of(input)));
            assertFalse(result.successful()); assertFalse(result.analysisCompleted());
            assertTrue(result.diagnostics().stream().anyMatch(d->d.origin()==org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED && d.line()==1 && d.column()>0 && d.message().contains(message)),result.diagnostics().toString());
        }
        Files.move(archive,archive.resolveSibling("released-"+archive.getFileName()));
    }
}
