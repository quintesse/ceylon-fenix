package org.eclipse.ceylon.fenix.interop;

import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JavaInputsTest {
    static final class WorkspaceTemp implements org.junit.jupiter.api.io.TempDirFactory {
        @Override public Path createTempDirectory(org.junit.jupiter.api.extension.AnnotatedElementContext element,
                org.junit.jupiter.api.extension.ExtensionContext context) throws java.io.IOException {
            Path base = Files.createDirectories(Path.of("build/tmp/java-interop-tests"));
            return Files.createTempDirectory(base, "case-");
        }
    }
    @TempDir(factory = WorkspaceTemp.class) Path temp;
    static void compile(Path root, String name, String text, Path... cp) throws Exception {
        Files.createDirectories(root);
        Path src = Files.createDirectories(root.resolveSibling(root.getFileName() + "-source")).resolve(name.substring(name.lastIndexOf('.') + 1) + ".java");
        Files.writeString(src, text);
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var fm = compiler.getStandardFileManager(null, null, null)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of(cp));
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(root));
            assertTrue(compiler.getTask(null, fm, null, List.of("--release", "25", "-proc:none"), null, fm.getJavaFileObjects(src)).call());
        }
    }
    Path fixture() throws Exception {
        Path root = temp.resolve("classes with spaces");
        compile(root, "demo.Numbers", "package demo; public final class Numbers { public static long twice(long n){return n*2;} }"); return root;
    }
    Path jar(Path root, String name, String... attributes) throws Exception {
        Path out = temp.resolve(name); var manifest = new Manifest(); manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        for (int i = 0; i < attributes.length; i += 2) manifest.getMainAttributes().putValue(attributes[i], attributes[i+1]);
        try (var stream = new JarOutputStream(Files.newOutputStream(out), manifest); var files = Files.walk(root)) {
            for (var file : files.filter(Files::isRegularFile).sorted().toList()) {
                stream.putNextEntry(new JarEntry(root.relativize(file).toString().replace('\\', '/'))); Files.copy(file, stream); stream.closeEntry();
            }
        }
        return out;
    }
    PreparedJavaDependencies prepare(Path... paths) throws Exception { return PreparedJavaDependencies.prepare(new JavaDependencyInputs(List.of(paths)), List.of()); }
    @Test void linkedEntriesCannotExpandDependencyRoots() throws Exception {
        Path root = Files.createDirectory(temp.resolve("root"));
        Path outside = Files.createDirectory(temp.resolve("outside"));
        Path link = root.resolve("link");
        if (System.getProperty("os.name").startsWith("Windows")) {
            var process = new ProcessBuilder("cmd.exe", "/c", "mklink", "/J", link.toString(), outside.toString())
                    .redirectErrorStream(true).start();
            if (!process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly(); fail("Junction creation timed out");
            }
            assertEquals(0, process.exitValue(), new String(process.getInputStream().readAllBytes()));
        } else Files.createSymbolicLink(link, outside);
        try {
            var error = assertThrows(DependencyInputException.class, () -> prepare(root));
            assertTrue(error.getMessage().contains("Symlink/reparse"), error.getMessage());
        } finally { Files.delete(link); }
    }
    @Test void directoryJarFactsAndReleasedHandles() throws Exception {
        Path root = fixture(), jar = jar(root, "numbers.jar");
        var automatic = jar(root, "automatic.jar", "Automatic-Module-Name", "demo.utility", "Class-Path", "");
        for (var input : List.of(root, jar, automatic)) {
            var prepared = prepare(input); var facts = JavaSymbolReader.read(prepared, Set.of("demo.Numbers"));
            assertNull(facts.get("demo.Numbers").problem()); assertEquals("(J)J", facts.get("demo.Numbers").methods().getFirst().descriptor());
            prepared.recheck();
        }
        Files.move(jar, temp.resolve("moved.jar"));
    }
    @Test void canonicalConflictsAndInvalidFormats() throws Exception {
        var root = fixture(); var jar = jar(root, "numbers.jar");
        assertThrows(DependencyInputException.class, () -> prepare(root, root.resolve(".")));
        assertThrows(DependencyInputException.class, () -> prepare(root, root.resolve("demo")));
        assertThrows(DependencyInputException.class, () -> prepare(root, jar));
        assertThrows(DependencyInputException.class, () -> prepare(temp.resolve("missing")));
        var bad = temp.resolve("bad.jar"); Files.writeString(bad, "bad");
        assertThrows(DependencyInputException.class, () -> prepare(bad));
        assertThrows(DependencyInputException.class, () -> prepare(jar(root, "linked.jar", "Class-Path", "numbers.jar")));
        assertThrows(DependencyInputException.class, () -> prepare(jar(root, "blank-linked.jar", "Class-Path", " ")));
        assertThrows(DependencyInputException.class, () -> prepare(jar(root, "mr.jar", "Multi-Release", "true")));
        var bytes = Files.readAllBytes(root.resolve("demo/Numbers.class")); bytes[6] = 0; bytes[7] = 70;
        Files.write(root.resolve("demo/Numbers.class"), bytes);
        assertThrows(DependencyInputException.class, () -> prepare(root));
    }
    @Test void missingVersusUnsupportedAndDemandDrivenReading() throws Exception {
        Path root = fixture(), support = temp.resolve("support");
        compile(support, "absent.Gone", "package absent; public class Gone {}");
        compile(root, "broken.Uses", "package broken; public final class Uses { public static absent.Gone missing(){return null;} }", support);
        compile(root, "bad.Strings", "package bad; public final class Strings { public static CharSequence echo(String s){return s;} }");
        var facts = JavaSymbolReader.read(prepare(root), Set.of("demo.Numbers", "broken.Uses", "bad.Strings"));
        assertNull(facts.get("demo.Numbers").problem());
        assertTrue(facts.get("broken.Uses").missing(), facts.toString());
        assertTrue(facts.get("broken.Uses").problem().contains("absent.Gone"));
        assertFalse(facts.get("bad.Strings").missing()); assertNotNull(facts.get("bad.Strings").problem());
    }
    @Test void missingReferencesAcrossAccessibleSignatureClosure() throws Exception {
        var support = temp.resolve("support");
        compile(support, "absent.Gone", "package absent; public class Gone {}");
        compile(support, "absent.Face", "package absent; public interface Face {}");
        compile(support, "absent.Problem", "package absent; public class Problem extends Exception {}");
        int index = 0;
        for (String body : List.of("extends absent.Gone {}", "implements absent.Face {}", "{ public absent.Gone field; }",
                "{ public static long answer(absent.Gone[] n){return 1;} }", "{ public static long answer() throws absent.Problem{return 1;} }",
                "{ public static java.util.List<absent.Gone> answer(){return null;} }", "{ public static <T extends absent.Gone> long answer(){return 1;} }")) {
            var root = temp.resolve("closure" + index++);
            compile(root, "demo.Owner", "package demo; public final class Owner " + body, support);
            var fact = JavaSymbolReader.read(prepare(root), Set.of("demo.Owner")).get("demo.Owner");
            assertTrue(fact.missing(), fact.toString()); assertTrue(fact.problem().contains("absent."));
            assertTrue(fact.methods().isEmpty());
        }
    }
    @Test void signatureReferencesWithObstructedPackagesRemainRealTypes() throws Exception {
        var root = temp.resolve("signature-prefixes");
        var helper = temp.resolve("prefix-helper");
        compile(helper, "alpha.demo", "package alpha; public class demo {}");
        compile(root, "alpha.demo.Value", "package alpha.demo; public class Value {}");
        compile(root, "api.Owner", "package api; public final class Owner {public static alpha.demo.Value answer(){return null;}}", root);
        Files.createDirectories(root.resolve("alpha"));
        Files.copy(helper.resolve("alpha/demo.class"), root.resolve("alpha/demo.class"));
        var archive = jar(root, "signature-prefixes.jar");
        for (var input : List.of(root, archive)) {
            var fact = JavaSymbolReader.read(prepare(input), Set.of("api.Owner")).get("api.Owner");
            assertFalse(fact.missing(), fact.toString());
            assertTrue(fact.problem().contains("unsupported method signature/name/flags api.Owner.answer()Lalpha/demo/Value;"), fact.toString());
            assertTrue(fact.methods().isEmpty());
        }
        // Removing only the actual referenced class must still report a missing signature reference.
        Files.delete(root.resolve("alpha/demo/Value.class"));
        var missingArchive = jar(root, "missing-signature-prefixes.jar");
        for (var input : List.of(root, missingArchive)) {
            var fact = JavaSymbolReader.read(prepare(input), Set.of("api.Owner")).get("api.Owner");
            assertTrue(fact.missing(), fact.toString());
            assertTrue(fact.problem().contains("missing referenced class alpha.demo.Value in api.Owner.answer"), fact.toString());
            assertTrue(fact.methods().isEmpty());
        }
        Files.move(archive, temp.resolve("released-signature.jar"));
        Files.move(missingArchive, temp.resolve("released-missing-signature.jar"));
    }
    @Test void rawSyntheticMembersCannotDisappearFromWholeOwnerAdmission() throws Exception {
        var root = Files.createDirectories(temp.resolve("raw/demo"));
        var cf = java.lang.classfile.ClassFile.of();
        for (boolean field : List.of(false,true)) {
            var bytes = cf.build(java.lang.constant.ClassDesc.of("demo.Owner"), b -> {
                b.withFlags(0x11);
                if (field) b.withField("field", java.lang.constant.ConstantDescs.CD_long, 0x1009);
                else b.withMethod("answer", java.lang.constant.MethodTypeDesc.of(java.lang.constant.ConstantDescs.CD_long), 0x1009,
                        m -> m.withCode(c -> c.lconst_1().lreturn()));
            });
            Files.write(root.resolve("Owner.class"),bytes);
            var fact = JavaSymbolReader.read(prepare(root.getParent()),Set.of("demo.Owner")).get("demo.Owner");
            assertNotNull(fact.problem()); assertTrue(fact.problem().contains(field?"field":"synthetic"),fact.toString());
            assertTrue(fact.methods().isEmpty());
        }
    }
    @Test void duplicateZipEntriesAndPathMismatchesAreInputErrors() throws Exception {
        var root = fixture(); var file = temp.resolve("duplicate.jar");
        try(var out = new JarOutputStream(Files.newOutputStream(file))) {
            for(var entry : List.of("demo/Numbers.class","demo/Another.class")) {
                out.putNextEntry(new JarEntry(entry));out.write(Files.readAllBytes(root.resolve("demo/Numbers.class")));out.closeEntry();
            }
        }
        byte[] bytes=Files.readAllBytes(file);
        byte[] from="demo/Another.class".getBytes(java.nio.charset.StandardCharsets.UTF_8), to="demo/Numbers.class".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for(int i=0;i<=bytes.length-from.length;i++) if(Arrays.equals(bytes,i,i+from.length,from,0,from.length)) System.arraycopy(to,0,bytes,i,to.length);
        Files.write(file,bytes);
        var error=assertThrows(DependencyInputException.class,()->prepare(file));assertTrue(error.getMessage().contains("Duplicate ZIP entry"),error.toString());
    }
}
