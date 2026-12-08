package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;

/** SDK stretch acceptance: original collection tests through source-built ceylon.test. */
public final class SdkCollectionSuite {
    public static void main(String[] args) throws Exception {
        Path output = Files.createDirectories(Path.of("build/sdk-collection-suite").toAbsolutePath());
        long start = System.nanoTime();
        SdkModules.compile("ceylon.test", List.of("ceylon.collection", "ceylon.file"));
        var units = new ArrayList<SourceUnit>();
        Path sources = Path.of("src/test/resources/sdk-tests");
        try (var files = Files.walk(sources)) {
            for (var file : files.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                String name = sources.relativize(file).toString().replace('\\', '/');
                units.add(new SourceUnit(name, name.substring(0, name.lastIndexOf('/')).replace('/', '.'), Files.readString(file)));
            }
        }
        units.add(new SourceUnit("test/ceylon/collection/fenixRun.ceylon", "test.ceylon.collection", """
                import ceylon.test { createTestRunner, TestState }
                shared void fenixRun() {
                    value result = createTestRunner([`module`]).run();
                    print("FENIX_SDK_TESTS run=``result.runCount`` success=``result.successCount`` failures=``result.failureCount`` errors=``result.errorCount`` skipped=``result.skippedCount`` aborted=``result.abortedCount``");
                    for (testResult in result.results) {
                        if (testResult.state == TestState.failure || testResult.state == TestState.error) {
                            print(testResult);
                            if (exists error = testResult.exception) { print(error); }
                        }
                    }
                    assert(result.isSuccess);
                }
                """));
        var dependencies = List.of("ceylon.collection", "ceylon.file", "ceylon.test").stream()
                .map(name -> SdkModules.OUTPUT.resolve(name).resolve(name + ".jar")).toList();
        Path jar = output.resolve("tests.jar"); Files.deleteIfExists(jar);
        var compiled = CeylonJvmCompiler.compileLibrary(units, RuntimeTestInputs.libraryOptions(jar, new JavaDependencyInputs(dependencies)));
        Files.writeString(output.resolve("diagnostics.txt"), compiled.diagnostics().toString());
        if (!compiled.successful()) throw new IOException("SDK collection tests did not compile: " + compiled.diagnostics());
        var inputs = new ArrayList<>(dependencies); inputs.add(jar);
        String path = String.join(File.pathSeparator, RuntimeTestInputs.classPath(inputs).stream().map(Path::toString).toList());
        for (boolean modular : List.of(false, true)) {
            Path log = output.resolve(modular ? "module-path.log" : "classpath.log");
            var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-ea", "-Xmx768m"));
            command.addAll(modular ? List.of("-p", path, "-m", "test.ceylon.collection/test.ceylon.collection.fenixRun_")
                    : List.of("-cp", path, "test.ceylon.collection.fenixRun_"));
            var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if (!process.waitFor(300, TimeUnit.SECONDS)) { process.destroyForcibly().waitFor(); throw new IOException("SDK collection tests timed out"); }
            System.out.print(Files.readString(log));
            if (process.exitValue() != 0) throw new AssertionError("SDK collection tests failed: " + log);
        }
        Files.writeString(output.resolve("timing.txt"), (System.nanoTime() - start) / 1_000_000 + " ms\n");
    }
}
