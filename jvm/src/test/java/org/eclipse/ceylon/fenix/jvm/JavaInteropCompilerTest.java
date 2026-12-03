package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.jar.*;
import javax.tools.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;

class JavaInteropCompilerTest {
    static final class WorkspaceTemp implements org.junit.jupiter.api.io.TempDirFactory {
        @Override public Path createTempDirectory(org.junit.jupiter.api.extension.AnnotatedElementContext element,
                org.junit.jupiter.api.extension.ExtensionContext context) throws java.io.IOException {
            Path base = Files.createDirectories(Path.of("build/tmp/java-interop-tests"));
            return Files.createTempDirectory(base, "case-");
        }
    }
    @TempDir(factory = WorkspaceTemp.class) Path temp;
    int sequence;
    void javac(Path root, String name, String code, Path... dependencies) throws Exception {
        Files.createDirectories(root); Path src = Files.createDirectories(temp.resolve("sources" + sequence++)).resolve(name.substring(name.lastIndexOf('.')+1) + ".java");
        Files.writeString(src, code);
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var fm = compiler.getStandardFileManager(null, null, null)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, RuntimeTestInputs.classPath(List.of(dependencies)));
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(root));
            assertTrue(compiler.getTask(null, fm, null, List.of("--release", "25", "-proc:none"), null, fm.getJavaFileObjects(src)).call());
        }
    }
    Path fixture() throws Exception {
        var root = temp.resolve("dependency with spaces");
        javac(root, "demo.Numbers", "package demo; public final class Numbers {public static long twice(long n){return n*2;}}");
        javac(root, "demo.Logic", "package demo; public final class Logic { public static boolean flip(boolean n){return !n;} public static boolean positive(long n){return n>0;} public static long choose(boolean b,long y,long n){return b?y:n;} }");
        javac(root, "demo.Order", "package demo; public final class Order {private static long count; public static long next(){return ++count;} public static long pair(long a,long b){return a*10+b;}}");
        return root;
    }
    Path jar(Path root) throws Exception {
        var jar = temp.resolve("dependency.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar)); var files = Files.walk(root)) {
            for (var file : files.filter(Files::isRegularFile).sorted().toList()) {
                out.putNextEntry(new JarEntry(root.relativize(file).toString().replace('\\','/'))); Files.copy(file,out); out.closeEntry();
            }
        }
        return jar;
    }
    JvmCompileResult compile(String source, Path... deps) throws Exception {
        return CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("app" + sequence++), new JavaDependencyInputs(List.of(deps))));
    }
    record Run(int exit, String output) {}
    Run runJava(String... arguments) throws Exception {
        var args = new ArrayList<>(List.of(arguments));
        for (int i = 0; i < args.size(); i++) {
            if (args.get(i).equals("-cp") || args.get(i).equals("--class-path")) {
                args.set(i + 1, RuntimeTestInputs.classPath(args.get(i + 1)));
                break;
            }
            if (args.get(i).equals("-jar")) {
                var path = args.get(i + 1);
                try (var jar = new JarFile(path)) {
                    var main = jar.getManifest().getMainAttributes().getValue(Attributes.Name.MAIN_CLASS);
                    assertNotNull(main, "Packaged program must declare its main class");
                    args.set(i, "-cp");
                    args.set(i + 1, RuntimeTestInputs.classPath(path));
                    args.add(i + 2, main);
                }
                break;
            }
        }
        return tool("java", args.toArray(String[]::new));
    }

    Run tool(String executable, String... args) throws Exception {
        var cmd = new ArrayList<String>(); cmd.add(Path.of(System.getProperty("java.home"),"bin",executable).toString()); cmd.addAll(List.of(args));
        var log = temp.resolve("process" + sequence++ + ".log");
        var process = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Timed out: " + cmd); }
        return new Run(process.exitValue(), Files.readString(log).replace("\r\n","\n"));
    }
    Path classes(JvmCompileResult result) {
        assertTrue(result.successful(), result.diagnostics().toString());
        return result.artifacts().stream().filter(p -> p.getFileName().toString().equals("source-map.tsv")).findFirst().orElseThrow().getParent().resolve("classes");
    }
    @Test void directoryJarBooleanOrderAndPhysicalInvokestatic() throws Exception {
        var root = fixture(); var jar = jar(root);
        String source = """
            import demo { N=Numbers, Logic, Order }
            shared void run() {
                print(N.twice(21)); print(Logic.flip(false)); print(Logic.positive(21));
                print(Logic.choose(true,42,7)); print(Logic.choose(false,42,7));
                print(Order.pair(Order.next(),Order.next())); print(Order.next());
                print(false && Logic.positive(Order.next())); print(true || Logic.positive(Order.next()));
                print(Order.next()); N.twice(1); print(N.twice(N.twice(2)));
                print(N.twice(9223372036854775807)); print(N.twice(-9223372036854775808));
            }
            """;
        for (var dependency : List.of(root, jar)) {
            var result = compile(source, dependency); var classes = classes(result);
            var run = runJava("-cp", classes + File.pathSeparator + dependency, result.mainClass());
            assertEquals(0, run.exit(), run.output()); assertEquals("42\ntrue\ntrue\n42\n7\n12\n3\nfalse\ntrue\n4\n8\n-2\n0\n", run.output());
            assertFalse(Files.exists(classes.resolve("demo")));
            var bytecode = tool("javap", "-c", "-p", "-classpath", classes.toString(), result.mainClass());
            assertEquals(0, bytecode.exit()); assertTrue(bytecode.output().contains("demo/Numbers.twice:(J)J"), bytecode.output());
            assertTrue(bytecode.output().contains("demo/Logic.choose:(ZJJ)J"));
            var missing = runJava("-cp", classes.toString(), result.mainClass());
            assertNotEquals(0, missing.exit()); assertTrue(missing.output().contains("NoClassDefFoundError: demo/Numbers"));
        }
        Files.move(jar, temp.resolve("released.jar"));
    }
    @Test void splitPackageRootsAliasesAndReversedOrders() throws Exception {
        var one = temp.resolve("one"); var two = temp.resolve("two");
        javac(one,"demo.One","package demo; public final class One {public static long twice(long n){return n*2;}}");
        javac(two,"demo.Two","package demo; public final class Two {public static long twice(long n){return n*3;}}");
        var first = new SourceUnit("run.ceylon", "", "import demo { A=One, B=Two } shared void run(){print(A.twice(21)+B.twice(14)+twice(1));}");
        var second = new SourceUnit("helper.ceylon", "", "Integer twice(Integer n)=>n;");
        for (boolean reverse : List.of(false,true)) {
            var result = CeylonJvmCompiler.compile(reverse?List.of(second,first):List.of(first,second),
                    RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("app"+sequence++),new JavaDependencyInputs(reverse?List.of(two,one):List.of(one,two))));
            var run = runJava("-cp",classes(result)+File.pathSeparator+one+File.pathSeparator+two,result.mainClass());
            assertEquals(0,run.exit(),run.output()); assertEquals("85\n",run.output());
        }
    }
    @Test void initializationAndBytecodeOnlyRuntimeDependencies() throws Exception {
        var support = temp.resolve("support"); var root = temp.resolve("classes");
        javac(support,"hidden.Helper","package hidden; public class Helper {public static long answer(){return 42;}}");
        javac(root,"demo.Owner","package demo; public final class Owner {public static long answer(){return hidden.Helper.answer();}}",support);
        javac(root,"demo.Bomb","package demo; public final class Bomb {static {if(true)throw new Error(\"INITIALIZED\");} public static long answer(){return 1;}}");
        var result = compile("import demo { Owner } shared void run(){print(Owner.answer());}",root);
        var missing = runJava("-cp",classes(result)+File.pathSeparator+root,result.mainClass());
        assertNotEquals(0,missing.exit()); assertTrue(missing.output().contains("hidden/Helper"));
        var linked = runJava("-cp",classes(result)+File.pathSeparator+root+File.pathSeparator+support,result.mainClass());
        assertEquals(0,linked.exit(),linked.output()); assertEquals("42\n",linked.output());
        var bomb = compile("import demo { Bomb } shared void run(){print(Bomb.answer());}",root);
        var exploding = runJava("-cp",classes(bomb)+File.pathSeparator+root,bomb.mainClass());
        assertNotEquals(0,exploding.exit()); assertTrue(exploding.output().contains("INITIALIZED"));
    }
    @Test void dependencyPreflightBeforeSyntaxAndChangedRootBeforeJavac() throws Exception {
        var missing = RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("missing-app"),new JavaDependencyInputs(List.of(temp.resolve("missing"))));
        assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","","object nope {}")),missing));
        var root = fixture(); var output = temp.resolve("changed-app");
        var options = RuntimeTestInputs.options(new EntryPoint("","run"),output,new JavaDependencyInputs(List.of(root)));
        assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","","import demo { Numbers } shared void run(){print(Numbers.twice(21));}")), options,
                app -> { try {Files.write(root.resolve("demo/Numbers.class"),new byte[]{1});} catch(IOException e){throw new UncheckedIOException(e);} return new JavaEmitter().emit(app); }, stage -> {}));
        assertFalse(Files.exists(output));
        assertFalse(Files.exists(temp.resolve("missing-app")));
    }
    @Test void rejectedJavaUsesPublishNoApplication() throws Exception {
        var root = fixture();
        javac(root,"bad.Owner","package bad; public final class Owner {public static CharSequence answer(){return null;}}");
        for (var text : List.of("import bad { Owner } shared void run(){}",
                "import demo { Numbers } shared void run(){value n=Numbers();}",
                "import demo { Numbers } shared void run(){value f=Numbers.twice;}",
                "import demo { Numbers } void consume(Numbers? n){} shared void run(){}",
                "import demo { Numbers } shared void run(){print(Numbers.twice(true));}",
                "import demo { Numbers } shared void run(){print(Numbers.twice());}",
                "import demo { Numbers } shared void run(){print(Numbers.missing(21));}",
                "import demo { Numbers { twice } } shared void run(){}", "import demo { ... } shared void run(){}")) {
            Path output=temp.resolve("rejected"+sequence++);
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",text)),
                    RuntimeTestInputs.options(new EntryPoint("","run"),output,new JavaDependencyInputs(List.of(root))));
            assertFalse(result.successful(),text);assertNull(result.mainClass());assertTrue(result.artifacts().isEmpty());assertFalse(Files.exists(output));
        }
    }
    private void bindingPackageCall(String pkg, String source) throws Exception {
        var root = temp.resolve("binding dependency");
        javac(root, pkg + ".Numbers", "package " + pkg
                + "; public final class Numbers {public static long twice(long n){return n*2;}}");
        for (var dependency : List.of(root)) {
            var result = compile(source, dependency);
            var run = runJava("-cp", classes(result) + File.pathSeparator + dependency, result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals("42\n", run.output());
        }
    }
    @Test void generatedLocalBindingsDoNotShadowJavaPackages() throws Exception {
        bindingPackageCall("b1", """
            import b1 { Numbers }
            shared void run() {
                value n = 21;
                print(Numbers.twice(n));
            }
            """);
    }
    @Test void generatedParameterBindingsDoNotShadowJavaPackages() throws Exception {
        // Two top-level function bindings precede the first parameter binding.
        bindingPackageCall("b2", """
            import b2 { Numbers }
            Integer calculate(Integer n) => Numbers.twice(n);
            shared void run() { print(calculate(21)); }
            """);
    }
    @Test void generatedApplicationBinaryCollisionRejectsDirectAndHiddenDependencies() throws Exception {
        var root = temp.resolve("colliding dependency");
        javac(root, CeylonJvmCompiler.MAIN_CLASS, """
            package org.eclipse.ceylon.fenix.generated;
            public final class Program { public static long twice(long n) { return n*2; } }
            """);
        javac(root, "demo.Numbers", """
            package demo;
            public final class Numbers {
                public static long twice(long n) { return org.eclipse.ceylon.fenix.generated.Program.twice(n); }
            }
            """, root);
        for (var dependency : List.of(root, jar(root))) {
            for (String source : List.of(
                    "import org.eclipse.ceylon.fenix.generated { Program } shared void run(){print(Program.twice(21));}",
                    "import demo { Numbers } shared void run(){print(Numbers.twice(21));}")) {
                var inputs = new JavaDependencyInputs(List.of(dependency));
                var sources = List.of(new SourceUnit("test.ceylon", "", source));
                // The reservation is specific to application generation, not Java owner admission.
                var checked = CeylonTypechecker.check(sources, inputs);
                assertTrue(checked.successful(), checked.diagnostics().toString());
                Path output = temp.resolve("collision-app" + sequence++);
                var error = assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compile(sources,
                        RuntimeTestInputs.options(new EntryPoint("", "run"), output, inputs),
                        app -> { throw new AssertionError("Collision must be rejected before emission"); },
                        stage -> { throw new AssertionError("Collision must be rejected before publication"); }));
                assertEquals(1, error.diagnostics().size());
                var diagnostic = error.diagnostics().getFirst();
                assertEquals(org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.DEPENDENCY, diagnostic.origin());
                assertEquals(org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Severity.ERROR, diagnostic.severity());
                assertTrue(diagnostic.message().contains(CeylonJvmCompiler.MAIN_CLASS), diagnostic.toString());
                assertTrue(diagnostic.sourceName().contains(dependency.toRealPath().toString()), diagnostic.toString());
                assertTrue(diagnostic.sourceName().endsWith("!org/eclipse/ceylon/fenix/generated/Program.class"));
                assertFalse(Files.exists(output));
                try (var files = Files.list(temp)) {
                    assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-")));
                }
            }
        }
    }
    @Test void otherBinaryNamesInGeneratedPackageRemainSupported() throws Exception {
        bindingPackageCall("org.eclipse.ceylon.fenix.generated", """
            import org.eclipse.ceylon.fenix.generated { Numbers }
            shared void run(){print(Numbers.twice(21));}
            """);
    }
    @Test void firstAccessReservesItsBinariesAndSharesTheNativeAssertionOwner() throws Exception {
        var dependency = temp.resolve("first-access-helper");
        var helper = CeylonJvmCompiler.MAIN_CLASS + "$" + ScalarIr.FIRST_ACCESS;
        javac(dependency, helper, """
                package org.eclipse.ceylon.fenix.generated;
                public final class Program$$FirstAccess {}
                """);
        var computed = classes(compile("Integer computed => 42; shared void run() { print(computed); }", dependency));
        assertFalse(Files.exists(computed.resolve("ceylon/language")));
        assertFalse(Files.exists(computed.resolve(helper.replace('.', '/') + ".class")));
        String source = "Integer stored = 2^3; shared void run() { print(stored); }";
        var collision = assertThrows(DependencyInputException.class, () -> compile(source, dependency));
        assertTrue(collision.diagnostics().getFirst().message().contains(helper));
        String object = "object item { shared Integer count = 42; } shared void run() { print(item.count); }";
        var objectCollision = assertThrows(DependencyInputException.class, () -> compile(object, dependency));
        assertTrue(objectCollision.diagnostics().getFirst().message().contains(helper));
        for (String name : List.of("InitializationError", "AssertionError")) {
            var forged = temp.resolve("forged-" + name);
            javac(forged, "ceylon.language." + name, "package ceylon.language; public class " + name + " {}");
            var reserved = assertThrows(DependencyInputException.class, () -> compile(source, forged));
            assertTrue(reserved.diagnostics().getFirst().message().contains("Reserved binary package: ceylon.language"));
        }
        try (var files = Files.list(temp)) {
            assertEquals(1, files.filter(path -> path.getFileName().toString().startsWith("app")).count());
        }

        var compiled = compile(source);
        var classes = classes(compiled);
        for (String name : List.of("InitializationError", "AssertionError", "Integer"))
            assertFalse(Files.exists(classes.resolve("ceylon/language/" + name + ".class")));
        var run = runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("8\n", run.output());

        var unrelated = temp.resolve("unused-trivial-holder");
        var holder = CeylonJvmCompiler.MAIN_CLASS + "$$t0$holder";
        javac(unrelated, holder, """
                package org.eclipse.ceylon.fenix.generated;
                public final class Program$$t0$holder {}
                """);
        var objectApp = compile(object, unrelated);
        var objectClasses = classes(objectApp);
        assertFalse(Files.exists(objectClasses.resolve(holder.replace('.', '/') + ".class")));
        var objectRun = runJava("-cp", objectClasses.toString(), objectApp.mainClass());
        assertEquals(0, objectRun.exit(), objectRun.output());
        assertEquals("42\n", objectRun.output());
    }
    @Test void defaultPackageHelperCannotObstructOwnerPackage() throws Exception {
        packagePrefixHelper("demo");
    }
    @Test void nestedPackageHelperCannotObstructOwnerPackage() throws Exception {
        packagePrefixHelper("alpha.demo");
    }
    private void packagePrefixHelper(String prefix) throws Exception {
        var root = temp.resolve("prefix dependency");
        var helper = temp.resolve("separately compiled helper");
        int dot = prefix.lastIndexOf('.');
        String declaration = dot < 0 ? "" : "package " + prefix.substring(0, dot) + ";";
        javac(helper, prefix, declaration + " public final class demo {public static long answer(){return 42;}}");
        // Compile separately: Java source rules forbid this class/package combination.
        // Reflection in the dependency body proves the unimported helper stays available.
        javac(root, prefix + ".Numbers", "package " + prefix + "; public final class Numbers {"
                + "public static long answer(){try{return (Long)Class.forName(\"" + prefix
                + "\").getMethod(\"answer\").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}}");
        var relative = Path.of(prefix.replace('.', '/') + ".class");
        Files.createDirectories(root.resolve(relative).getParent());
        Files.copy(helper.resolve(relative), root.resolve(relative));
        var sources = List.of(new SourceUnit("app/run.ceylon", "app", "import " + prefix
                + " { Numbers } shared void run(){print(Numbers.answer());}"));
        var archive = jar(root);
        for (var dependency : List.of(root, archive)) {
            var inputs = new JavaDependencyInputs(List.of(dependency));
            var checked = CeylonTypechecker.check(sources, inputs);
            assertTrue(checked.successful(), checked.diagnostics().toString());
            var result = CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("app", "run"),
                    temp.resolve("prefix-app" + sequence++), inputs));
            var run = runJava("-cp", classes(result) + File.pathSeparator + dependency, result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals("42\n", run.output());
        }
        Files.move(archive, temp.resolve("released-prefix.jar"));
    }
    private void shadowingHelper(String name, String source) throws Exception {
        var root = temp.resolve("shadowing dependency");
        javac(root, "org.eclipse.ceylon.fenix.generated." + name,
                "package org.eclipse.ceylon.fenix.generated; public final class " + name
                        + " {public static long answer(){return 42;}}");
        String body = name.equals("demo") ? "org.eclipse.ceylon.fenix.generated.demo.answer()" : "n*2";
        javac(root, "demo.Numbers", "package demo; public final class Numbers {public static long twice(long n){return " + body + ";}}", root);
        for (var dependency : List.of(root)) {
            var result = compile(source, dependency);
            var run = runJava("-cp", classes(result) + File.pathSeparator + dependency, result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals("42\n", run.output());
        }
    }
    @Test void dependencyStringCannotChangeMainSignature() throws Exception {
        shadowingHelper("String", "shared void run(){print(42);}");
    }
    @Test void dependencyAssertionErrorCannotChangeEpilogue() throws Exception {
        shadowingHelper("AssertionError", "Integer answer()=>42; shared void run(){print(answer());}");
    }
    @Test void dependencyJavaCannotCapturePlatformPackage() throws Exception {
        shadowingHelper("java", "shared void run(){print(42);}");
    }
    @Test void dependencyTypeCannotCaptureExternalPackage() throws Exception {
        shadowingHelper("demo", "import demo { Numbers } shared void run(){print(Numbers.twice(21));}");
    }
    @Test void collidingPrefixesPreserveDistinctPhysicalOwnersAndPlatformStrings() throws Exception {
        var root = temp.resolve("multiple prefixes");
        for (String name : List.of("java", "one", "two", "org", "String", "System", "StringBuilder", "AssertionError"))
            javac(root, "org.eclipse.ceylon.fenix.generated." + name,
                    "package org.eclipse.ceylon.fenix.generated; public final class " + name + " {}");
        javac(root, "one.Numbers", "package one; public final class Numbers {public static long answer(){return 20;}}");
        javac(root, "two.Numbers", "package two; public final class Numbers {public static long answer(){return 22;}}");
        javac(root, "org.eclipse.ceylon.fenix.generated.Numbers", "package org.eclipse.ceylon.fenix.generated; public final class Numbers {public static long answer(){return 42;}}");
        String large = "a".repeat(35000);
        String source = """
            import one { A=Numbers }
            import two { B=Numbers }
            import org.eclipse.ceylon.fenix.generated { C=Numbers }
            String answer()=>"42";
            shared void run(){
                value text="LARGE"+"LARGE";
                print(answer()); print(A.answer()+B.answer()); print(C.answer());
            }
            """.replace("LARGE", large);
        for (var dependency : List.of(root, jar(root))) {
            var result = compile(source, dependency);
            var run = runJava("-cp", classes(result) + File.pathSeparator + dependency, result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals("42\n42\n42\n", run.output());
            Path generated = result.artifacts().stream().filter(p -> p.toString().endsWith("Program.java")).findFirst().orElseThrow();
            assertTrue(Files.readString(generated).contains("new java.lang.StringBuilder()"));
        }
    }

    Path textFixture() throws Exception {
        var root=temp.resolve("text-dependency");
        javac(root,"demo.Text","""
            package demo;
            public final class Text {
                private static long counter;
                public static void store(String path,String text){
                    try {java.nio.file.Files.writeString(java.nio.file.Path.of(path),text);}
                    catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
                }
                public static long size(String text){return text.length();}
                public static boolean same(String a,String b){return a.equals(b);}
                public static long next(){return ++counter;}
                public static void mixed(String s,long n,boolean b){System.out.println(s+":"+n+":"+b);}
                public static void done(){System.out.println("done");}
                public static void fail(){throw new IllegalStateException("VOID BODY");}
                public static long boom(){throw new IllegalArgumentException("ARGUMENT");}
            }
            """);
        return root;
    }
    @Test void textEffectsAndFidelityInBothFormats() throws Exception {
        var root=textFixture();
        String fidelity="\\\"\\\\u0041\\t\\r\\n\\{#01F600}e\\{#0301}";
        String expected="\"\\u0041\t\r\n😀é";
        for(var dependency:List.of(root,jar(root))) {
            Path report=temp.resolve("report"+sequence+".txt").toAbsolutePath();
            String source="""
                import demo {T=Text}
                import ceylon.language { Text=String }
                Text text()=>"total: ``6*7``";
                void finish()=>T.done();
                shared void run(){
                    String content=text();
                    T.store("PATH",content);
                    T.mixed("order: ``T.next()``",T.next(),false && T.same("x","x"));
                    print(true || T.same("x","y")); print(T.next());
                    print(T.same("FIDELITY","FIDELITY"));
                    T.store("PATH2","FIDELITY");
                    print(T.size("")); T.size("discard"); T.same("a","a"); finish();
                }
                """.replace("PATH2",report.toString().replace("\\","\\\\")+".fidelity")
                   .replace("PATH",report.toString().replace("\\","\\\\")).replace("FIDELITY",fidelity);
            var result=compile(source,dependency); var output=classes(result);
            assertFalse(Files.exists(report));
            var run=runJava("-cp",output+File.pathSeparator+dependency,result.mainClass());
            assertEquals(0,run.exit(),run.output()); assertEquals("order: 1:2:false\ntrue\n3\ntrue\n0\ndone\n",run.output());
            assertEquals("total: 42",Files.readString(report));
            assertArrayEquals(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),Files.readAllBytes(Path.of(report+".fidelity")));
            assertFalse(Files.exists(output.resolve("demo")));
            var bytecode=tool("javap","-c","-p","-classpath",output.toString(),result.mainClass());
            assertTrue(bytecode.output().contains("demo/Text.store:(Ljava/lang/String;Ljava/lang/String;)V"),bytecode.output());
            var missing=runJava("-cp",output.toString(),result.mainClass());
            assertNotEquals(0,missing.exit()); assertTrue(missing.output().contains("NoClassDefFoundError"));
        }
    }
    @Test void nullablePrintUsesTheRuntimeAndJavaVoidValueUsesNeverReachJavac() throws Exception {
        var root=textFixture();
        var printed = compile("import demo {T=Text} shared void run(){print(null); String? s=\"x\"; print(s);}", root);
        var execution = runJava("-cp", classes(printed) + File.pathSeparator + root, printed.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("<null>\nx\n", execution.output());
        for(String body:List.of(
                "value x=T.done();", "Anything x=T.done();", "print(T.done());", "T.mixed(\"x\",T.done(),true);",
                "if(T.done()){}", "value x=T.done()+1;", "return T.done();")) {
            String source="import demo {T=Text} shared void run(){"+body+"}";
            var result=compile(source,root);
            assertFalse(result.successful(),body); assertTrue(result.artifacts().isEmpty()); assertNull(result.mainClass());
            assertTrue(result.diagnostics().stream().anyMatch(d->d.line()==1 && d.column()>0),result.diagnostics().toString());

        }
        assertNoStaging();
    }
    void assertNoStaging() throws Exception {
        try(var files=Files.list(temp)) {
            assertFalse(files.anyMatch(p->p.getFileName().toString().startsWith(".fenix-staging-")));
        }
    }
    @Test void textOwnersAndSourceFunctionsRetainIdentityAcrossBatchAndRootOrder() throws Exception {
        var one=temp.resolve("text-one"); var two=temp.resolve("text-two");
        javac(one,"one.Text","package one; public final class Text {public static long size(String s){return s.length();}}");
        javac(two,"two.Text","package two; public final class Text {public static long size(String s){return s.length()*10;}}");
        var first=new SourceUnit("run.ceylon","","import one {A=Text} import two {B=Text} shared void run(){print(A.size(text())+B.size(text()));}");
        var second=new SourceUnit("text.ceylon","","String text()=>\"42\";");
        for(boolean reverse:List.of(false,true)) {
            var result=CeylonJvmCompiler.compile(reverse?List.of(second,first):List.of(first,second),
                    RuntimeTestInputs.options(new EntryPoint("","run"),temp.resolve("app"+sequence++),new JavaDependencyInputs(reverse?List.of(two,one):List.of(one,two))));
            var run=runJava("-cp",classes(result)+File.pathSeparator+one+File.pathSeparator+two,result.mainClass());
            assertEquals(0,run.exit(),run.output()); assertEquals("22\n",run.output());
        }
    }
    @Test void exceptionsAndThrowingArgumentsPreserveEffectOrder() throws Exception {
        var root=textFixture();
        for(var dependency:List.of(root,jar(root))) {
            for(String body:List.of("T.fail(); T.done();", "T.mixed(\"first\",T.boom(),T.same(\"x\",\"x\")); T.done();")) {
                var result=compile("import demo {T=Text} shared void run(){"+body+"}",dependency);
                var run=runJava("-cp",classes(result)+File.pathSeparator+dependency,result.mainClass());
                assertEquals(1,run.exit(),run.output());
                assertTrue(run.output().contains(body.startsWith("T.fail")?"IllegalStateException: VOID BODY":"IllegalArgumentException: ARGUMENT"),run.output());
                assertFalse(run.output().contains("done\n")); assertFalse(run.output().contains("first:"));
            }
        }
    }
    @Test void typedCatchPropagatesTheOriginalUnmatchedJavaFailure() throws Exception {
        var root = temp.resolve("original-failure");
        javac(root, "demo.Fault", """
                package demo;
                public final class Fault {
                    private static final IllegalStateException ORIGINAL = new IllegalStateException("original");
                    private static final IllegalStateException CLEANUP = new IllegalStateException("cleanup");
                    private static final java.util.List<String> EFFECTS = new java.util.ArrayList<>();
                    private static boolean failDuringCleanup;
                    public static void mark(String label) { EFFECTS.add(label); }
                    public static void fail() { throw ORIGINAL; }
                    public static void cleanup() {
                        mark("cleanup");
                        if (failDuringCleanup) throw CLEANUP;
                    }
                }
                """);
        var compiled = compile("""
                import demo { Fault }
                shared void run() {
                    try {
                        Fault.mark("before");
                        Fault.fail();
                        Fault.mark("after failure");
                    } catch (OverflowException caught) {
                        Fault.mark("handler");
                    } finally {
                        Fault.cleanup();
                    }
                    Fault.mark("after handler");
                }
                """, root);
        try (var loader = RuntimeTestInputs.loader(classes(compiled), root)) {
            var utility = loader.loadClass("demo.Fault");
            var entry = loader.loadClass(compiled.mainClass()).getMethod("main", String[].class);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> entry.invoke(null, (Object) new String[0]));
            var original = utility.getDeclaredField("ORIGINAL");
            var effects = utility.getDeclaredField("EFFECTS");
            var cleanup = utility.getDeclaredField("CLEANUP");
            var failDuringCleanup = utility.getDeclaredField("failDuringCleanup");
            for (var field : List.of(original, effects, cleanup, failDuringCleanup)) assertTrue(field.trySetAccessible());
            assertSame(original.get(null), failure.getCause());
            assertEquals(List.of("before", "cleanup"), effects.get(null));
            failDuringCleanup.setBoolean(null, true);
            var cleanupFailure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> entry.invoke(null, (Object) new String[0]));
            assertSame(cleanup.get(null), cleanupFailure.getCause());
            assertEquals(0, cleanupFailure.getCause().getSuppressed().length);
            assertEquals(List.of("before", "cleanup", "before", "cleanup"), effects.get(null));
        }
    }
    @Test void textCallsSurviveAllGeneratedTypeAndPackageCaptures() throws Exception {
        var root=textFixture();
        for(String name:List.of("java","org","demo","String","AssertionError","StringBuilder"))
            javac(root,"org.eclipse.ceylon.fenix.generated."+name,"package org.eclipse.ceylon.fenix.generated; public final class "+name+" {}");
        javac(root,"demo","public final class demo {}");
        javac(root,"alpha.demo","package alpha; public final class demo {}");
        javac(root,"alpha.demo.Text","package alpha.demo; public final class Text {public static long size(java.lang.String s){return s.length();}}");
        String source="import demo {T=Text} import alpha.demo {U=Text} String identity(String text)=>text; shared void run(){T.mixed(identity(\"42\"),U.size(\"42\"),true);}";
        for(var dependency:List.of(root,jar(root))) {
            var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","user",source)), RuntimeTestInputs.options(new EntryPoint("user","run"),temp.resolve("app"+sequence++),new JavaDependencyInputs(List.of(dependency))));
            var run=runJava("-cp",classes(result)+File.pathSeparator+dependency,result.mainClass());
            assertEquals(0,run.exit(),run.output()); assertEquals("42:2:true\n",run.output());
        }
    }
}
