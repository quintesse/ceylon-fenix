package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipInputStream;

/** Execute installed bits, without the test JVM's compiler classes or runtime environment. */
final class DistributionProcess {
    record Result(int exit, String out, String err) {}
    static Path unpack(Path archive, Path directory) throws IOException {
        Files.createDirectories(directory);
        try (var zip = new ZipInputStream(Files.newInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                Path path = directory.resolve(entry.getName()).normalize();
                if (!path.startsWith(directory)) throw new IOException("Archive entry escapes its root");
                if (entry.isDirectory()) Files.createDirectories(path);
                else { Files.createDirectories(path.getParent()); Files.copy(zip, path); }
            }
        }
        try (var files = Files.list(directory)) { return files.filter(Files::isDirectory).findFirst().orElseThrow(); }
    }
    static Result run(Path home, Path cwd, boolean script, List<String> arguments) throws Exception {
        return run(home, cwd, script, arguments, 90);
    }
    static Result run(Path home, Path cwd, boolean script, List<String> arguments, long timeoutSeconds) throws Exception {
        var command = new ArrayList<String>();
        boolean windowsScript = script && File.separatorChar == '\\';
        if (script) {
            if (windowsScript) {
                // cmd /s removes the outer pair; the script and each operand keep their quotes.
                String line = "\"" + quote(home.resolve("bin/ceylon.bat").toString()) + " "
                        + String.join(" ", arguments.stream().map(DistributionProcess::quote).toList()) + "\"";
                command.addAll(List.of("cmd.exe", "/d", "/s", "/c", line));
            }
            else command.addAll(List.of("sh", home.resolve("bin/ceylon").toString()));
        } else {
            command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
            command.addAll(List.of("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
            command.addAll(List.of("-Dceylon.home=" + home, "-Dceylon.runtime.lib=" + home.resolve("lib"),
                    "-cp", home.resolve("lib") + File.separator + "*", "org.eclipse.ceylon.common.tools.CeylonTool"));
        }
        if (!windowsScript) command.addAll(arguments);
        Path stdout = Files.createTempFile(cwd, "ceylon-out-", ".txt"), stderr = Files.createTempFile(cwd, "ceylon-err-", ".txt");
        var builder = new ProcessBuilder(command).directory(cwd.toFile()).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        for (String key : List.of("CLASSPATH", "FENIX_RUNTIME_LIB", "JAVA_OPTS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"))
            builder.environment().remove(key);
        builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
        if (script) builder.environment().put("JAVA_OPTS", "-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8");
        var process = builder.start();
        try {
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) throw new IOException("Distribution command timed out: " + arguments);
            return new Result(process.exitValue(), Files.readString(stdout).replace("\r\n", "\n"), Files.readString(stderr).replace("\r\n", "\n"));
        } finally { process.destroyForcibly(); Files.deleteIfExists(stdout); Files.deleteIfExists(stderr); }
    }
    private static String quote(String argument) { return "\"" + argument.replace("\"", "\"\"") + "\""; }
}
