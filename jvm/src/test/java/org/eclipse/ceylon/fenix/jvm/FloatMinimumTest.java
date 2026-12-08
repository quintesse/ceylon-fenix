package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class FloatMinimumTest {
    @TempDir Path temp;

    @ParameterizedTest @ValueSource(strings = {"array", "list", "iterable"})
    void minimumHasMathMinSemanticsAcrossStoragePaths(String path) throws Exception {
        String input = switch(path) {
            case "array" -> "Array<Float>(xs)";
            case "list" -> "xs.sequence()";
            default -> "{ for (x in xs) x }";
        };
        var source = """
                Float? minimum({Float*} xs) => Float.min(INPUT);
                shared void run() {
                    assert (exists ordinary = minimum({3.0, 1.0, 2.0}), ordinary == 1.0);
                    assert (!minimum({}) exists);
                    assert (exists nan = minimum({1.0, 0.0/0.0, 2.0}), nan.undefined);
                    assert (exists firstNan = minimum({0.0/0.0, 2.0}), firstNan.undefined);
                    assert (exists negative = minimum({-0.0, 0.0}), negative.strictlyNegative);
                    assert (exists reversed = minimum({0.0, -0.0}), reversed.strictlyNegative);
                    assert (exists positive = minimum({0.0, 0.0}), positive.strictlyPositive);
                    assert (exists infinite = minimum({infinity, -infinity}), infinite == -infinity);
                    assert (exists single = minimum({2.0}), single == 2.0);
                    print("minimum ok");
                }
                """.replace("INPUT", input);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("run.ceylon", "minimum", source)),
                RuntimeTestInputs.options(new EntryPoint("minimum", "run"), temp.resolve("output")));
        assertTrue(result.successful(), result.diagnostics().toString());
        var log = temp.resolve("run.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp",
                RuntimeTestInputs.classPath(temp.resolve("output/classes").toString()), result.mainClass())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), Files.readString(log));
            assertEquals("minimum ok\n", Files.readString(log).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
