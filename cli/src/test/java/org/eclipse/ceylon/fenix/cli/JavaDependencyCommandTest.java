package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class JavaDependencyCommandTest {
    static final class WorkspaceTemp implements org.junit.jupiter.api.io.TempDirFactory {
        @Override public Path createTempDirectory(org.junit.jupiter.api.extension.AnnotatedElementContext element,
                org.junit.jupiter.api.extension.ExtensionContext context) throws java.io.IOException {
            Path base = Files.createDirectories(Path.of("build/tmp/java-interop-tests"));
            return Files.createTempDirectory(base, "case-");
        }
    }
    @TempDir(factory = WorkspaceTemp.class) Path temp;
    record Run(int exit,String out,String err) {}
    Run command(boolean compile, String... flags) throws IOException {
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = compile ? CompileCommand.run(CompileCommandTest.withPinnedRuntimeOptions(flags),new PrintStream(out),new PrintStream(err))
                : TypecheckCommand.run(flags,new PrintStream(out),new PrintStream(err));
        return new Run(exit,out.toString(),err.toString());
    }
    @Test void repeatablePathsInputAndSourceExitCategories() throws Exception {
        var source = temp.resolve("test.ceylon"); Files.writeString(source,"import demo { Numbers } shared void run(){print(Numbers.twice(21));}");
        var dependency = Files.createDirectories(temp.resolve("dependency with spaces")); var other = Files.createDirectories(temp.resolve("empty"));
        var java = temp.resolve("Numbers.java"); Files.writeString(java,"package demo; public final class Numbers { public static long twice(long n){return n*2;} }");
        assertEquals(0,ToolProvider.getSystemJavaCompiler().run(null,null,null,"--release","25","-proc:none","-d",dependency.toString(),java.toString()));
        var common = List.of("--java-dependency", dependency.toString(), "--java-dependency", other.toString(),source.toString());
        var check = command(false,common.toArray(String[]::new)); assertEquals(0,check.exit(),check.err()); assertTrue(check.out().contains("explicit Java dependencies"));
        var compile = new ArrayList<>(List.of("--out",temp.resolve("app").toString(),"--entry","run"));compile.addAll(common);
        var result=command(true,compile.toArray(String[]::new));assertEquals(0,result.exit(),result.err());
        var absent=command(false,source.toString());assertEquals(1,absent.exit());assertEquals("",absent.out());
        Files.writeString(source,"import demo { Numbers } shared void run(){print(Numbers.twice(true));}");
        var wrong=command(false,common.toArray(String[]::new));assertEquals(1,wrong.exit());assertEquals("",wrong.out());
        for(boolean compiler:List.of(false,true)) {
            var prefix=compiler?List.of("--out",temp.resolve("never").toString(),"--entry","run"):List.<String>of();
            for(String path:List.of(temp.resolve("missing.jar").toString(),dependency+";"+other,"*","","maven:artifact")) {
                var args=new ArrayList<>(prefix);args.addAll(List.of("--java-dependency",path,source.toString()));
                var failed=command(compiler,args.toArray(String[]::new));assertEquals(2,failed.exit(),failed.err());assertEquals("",failed.out());
            }
            var missing=new ArrayList<>(prefix);missing.add("--java-dependency");assertEquals(2,command(compiler,missing.toArray(String[]::new)).exit());
            var duplicate=new ArrayList<>(prefix);duplicate.addAll(List.of("--java-dependency",dependency.toString(),"--java-dependency",dependency.toString(),source.toString()));
            var failed=command(compiler,duplicate.toArray(String[]::new));assertEquals(2,failed.exit(),failed.err());assertEquals("",failed.out());
        }
        assertFalse(Files.exists(temp.resolve("never")));
        var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();
        assertEquals(2,ParseCommand.run(new String[]{"--java-dependency",dependency.toString(),source.toString()},new PrintStream(out),new PrintStream(err)));
    }
    @Test void generatedBinaryCollisionIsInputErrorForDirectAndHiddenDirectoryAndJarInputs() throws Exception {
        Path dependency = Files.createDirectories(temp.resolve("collision dependency"));
        Path program = temp.resolve("Program.java"), numbers = temp.resolve("Numbers.java");
        Files.writeString(program, """
            package org.eclipse.ceylon.fenix.generated;
            public final class Program {public static long twice(long n){return n*2;}}
            """);
        Files.writeString(numbers, """
            package demo;
            public final class Numbers {
                public static long twice(long n){return org.eclipse.ceylon.fenix.generated.Program.twice(n);}
            }
            """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "-proc:none", "-d", dependency.toString(), program.toString(), numbers.toString()));
        Path jar = temp.resolve("collision.jar");
        try (var stream = new JarOutputStream(Files.newOutputStream(jar)); var files = Files.walk(dependency)) {
            for (var file : files.filter(Files::isRegularFile).sorted().toList()) {
                stream.putNextEntry(new JarEntry(dependency.relativize(file).toString().replace('\\', '/')));
                Files.copy(file, stream); stream.closeEntry();
            }
        }
        int sequence = 0;
        for (var root : List.of(dependency, jar)) {
            for (String source : List.of(
                    "import org.eclipse.ceylon.fenix.generated { Program } shared void run(){print(Program.twice(21));}",
                    "import demo { Numbers } shared void run(){print(Numbers.twice(21));}")) {
                Path ceylon = temp.resolve("test.ceylon"), output = temp.resolve("rejected" + sequence++);
                Files.writeString(ceylon, source);
                var result = command(true, "--out", output.toString(), "--entry", "run",
                        "--java-dependency", root.toString(), ceylon.toString());
                assertEquals(2, result.exit(), result.err());
                assertEquals("", result.out());
                assertTrue(result.err().contains("org.eclipse.ceylon.fenix.generated.Program"), result.err());
                assertTrue(result.err().contains(root.toRealPath().toString()), result.err());
                assertTrue(result.err().contains("!org/eclipse/ceylon/fenix/generated/Program.class:?:?: error:"), result.err());
                assertFalse(result.err().contains("Internal JVM compiler failure"), result.err());
                assertFalse(Files.exists(output));
            }
        }
        try (var files = Files.list(temp)) {
            assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-")));
        }
        Files.move(jar, temp.resolve("released-collision.jar"));
    }
}
