package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.spi.ToolProvider;

/** Runs independent fixture commands in an external JVM, with a deadline for each invocation. */
final class FixtureToolWorker implements AutoCloseable {
    record Result(int exit, String out, String err) {}

    private final Path workingDirectory;
    private final Path compilerLib;
    private final int requestsPerWorker;
    private final long timeout = Long.getLong("fenix.test.processTimeoutSeconds", 45L);
    private Process process;
    private DataOutputStream requests;
    private int requestsHandled;

    FixtureToolWorker(Path workingDirectory, Path compilerLib, int requestsPerWorker) {
        this.workingDirectory = workingDirectory;
        this.compilerLib = compilerLib;
        this.requestsPerWorker = requestsPerWorker;
    }

    Result run(String tool, List<String> arguments, Path caseDirectory) throws Exception {
        if (requestsHandled == requestsPerWorker) close();
        if (process == null) start();
        var stdout = Files.createTempFile(caseDirectory, "fixture-out-", ".txt");
        var stderr = Files.createTempFile(caseDirectory, "fixture-err-", ".txt");
        try {
            requests.writeUTF(tool);
            requests.writeInt(arguments.size());
            for (var argument : arguments) requests.writeUTF(argument);
            requests.writeUTF(stdout.toString());
            requests.writeUTF(stderr.toString());
            requests.flush();
            var current = process;
            var completion = new FutureTask<>(() -> new DataInputStream(current.getInputStream()).readInt());
            Thread.startVirtualThread(completion);
            int exit = completion.get(timeout, TimeUnit.SECONDS);
            requestsHandled++;
            return new Result(exit, Files.readString(stdout).replace("\r\n", "\n"), Files.readString(stderr));
        } catch (Exception failure) {
            var message = new IOException("Fixture command failed for " + tool + "\n"
                    + Files.readString(stdout) + Files.readString(stderr)
                    + Files.readString(workingDirectory.resolve("worker-stderr.txt")), failure);
            process.destroyForcibly();
            try {
                close();
            } catch (Exception cleanup) {
                message.addSuppressed(cleanup);
            }
            throw message;
        }
    }

    private void start() throws Exception {
        var helperClasses = Path.of(FixtureToolWorker.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var classPath = compilerLib == null ? helperClasses.toString() : helperClasses + File.pathSeparator + compilerLib + "/*";
        var javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java");
        var command = new java.util.ArrayList<String>(); command.add(javaExecutable.toString());
        command.addAll(List.of("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        for (String key : new String[]{"fenix.language.runtime", "fenix.language.comparison.sha256"})
            if (System.getProperty(key) != null) command.add("-D"+key+"="+System.getProperty(key));
        command.addAll(List.of("-Duser.home="+workingDirectory,"-cp",classPath,FixtureToolWorker.class.getName()));
        var builder = new ProcessBuilder(command)
                .directory(workingDirectory.toFile())
                .redirectError(workingDirectory.resolve("worker-stderr.txt").toFile());
        for (var key : new String[]{"CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"})
            builder.environment().remove(key);
        builder.environment().put("HOME", workingDirectory.toString());
        builder.environment().put("USERPROFILE", workingDirectory.toString());
        process = builder.start();
        requests = new DataOutputStream(new BufferedOutputStream(process.getOutputStream()));
    }

    @Override
    public void close() throws Exception {
        if (process == null) return;
        try {
            requests.close();
            if (!process.waitFor(timeout, TimeUnit.SECONDS))
                throw new IOException("Fixture worker did not exit within " + timeout + " seconds");
            if (process.exitValue() != 0)
                throw new IOException("Fixture worker exited with " + process.exitValue() + "\n"
                        + Files.readString(workingDirectory.resolve("worker-stderr.txt")));
        } finally {
            if (process.isAlive()) process.destroyForcibly();
            process = null;
            requestsHandled = 0;
        }
    }

    public static void main(String[] args) throws IOException {
        var requests = new DataInputStream(new BufferedInputStream(System.in));
        var console = System.out;
        var diagnostics = System.err;
        var responses = new DataOutputStream(console);
        while (true) {
            String tool;
            try {
                tool = requests.readUTF();
            } catch (EOFException done) {
                return;
            }
            var arguments = new String[requests.readInt()];
            for (int i = 0; i < arguments.length; i++) arguments[i] = requests.readUTF();
            int exit;
            try (var stdout = new PrintStream(Files.newOutputStream(Path.of(requests.readUTF())), true);
                    var stderr = new PrintStream(Files.newOutputStream(Path.of(requests.readUTF())), true)) {
                System.setOut(stdout);
                System.setErr(stderr);
                if (tool.equals("compile")) {
                    exit = CompileCommand.run(arguments, stdout, stderr);
                } else {
                    exit = ToolProvider.findFirst(tool).orElseThrow().run(stdout, stderr, arguments);
                }
            } finally {
                System.setOut(console);
                System.setErr(diagnostics);
            }
            responses.writeInt(exit);
            responses.flush();
        }
    }
}
