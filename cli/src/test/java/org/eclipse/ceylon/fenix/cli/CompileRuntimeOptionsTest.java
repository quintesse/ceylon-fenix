package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CompileRuntimeOptionsTest {
    @TempDir Path temp;
    @Test void missingRuntimeIsAnInputErrorForApplicationsAndLibraries() throws Exception {
        Path source = Files.writeString(temp.resolve("run.ceylon"), "shared void run(){}");
        for (boolean library : List.of(false, true)) {
            Path output = temp.resolve(library ? "library.jar" : "application");
            var arguments = new ArrayList<>(List.of("--out", output.toString(), "--source-root", temp.toString()));
            arguments.addAll(library ? List.of("--library") : List.of("--entry", "run")); arguments.add(source.toString());
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            assertEquals(2, CompileCommand.run(arguments.toArray(String[]::new), new PrintStream(out), new PrintStream(err)));
            assertEquals("", out.toString()); assertTrue(err.toString().contains("--language-runtime"));
            assertFalse(Files.exists(output));
        }
    }
    @Test void namedSourceModulesCompileTogetherThroughCli() throws Exception {
        Path sources=Files.createDirectory(temp.resolve("sources"));
        var arguments=new ArrayList<>(List.of("--source-root",sources.toString(),"--out",temp.resolve("modules").toString(),"--entry","app::run"));
        var inputs=Map.of(
                "helper/module.ceylon","module helper \"1\" {}",
                "helper/package.ceylon","shared package helper;",
                "helper/answer.ceylon","shared Integer answer => 42;",
                "app/module.ceylon","module app \"1\" { import helper \"1\"; }",
                "app/package.ceylon","shared package app;",
                "app/run.ceylon","import helper { answer } shared void run(){print(answer);}");
        for(var entry:inputs.entrySet()) {
            Path file=sources.resolve(entry.getKey());Files.createDirectories(file.getParent());
            Files.writeString(file,entry.getValue());arguments.add(file.toString());
        }
        var out=new ByteArrayOutputStream();var err=new ByteArrayOutputStream();
        int result=CompileCommand.run(CompileCommandTest.withPinnedRuntimeOptions(arguments.toArray(String[]::new)),new PrintStream(out),new PrintStream(err));
        assertEquals(0,result,err.toString());assertEquals("",err.toString());
        var cp=new ArrayList<String>();cp.add(temp.resolve("modules/classes").toString());
        String[] runtime=CompileCommandTest.withPinnedRuntimeOptions();
        for(int n=1;n<runtime.length;n+=2)cp.add(runtime[n]);
        Path log=temp.resolve("run.log");String main=out.toString().split("main class: ")[1].strip();
        var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8","-cp",String.join(File.pathSeparator,cp),main)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(0,process.exitValue(),Files.readString(log));assertEquals("42\n",Files.readString(log).replace("\r\n","\n"));
        } finally {if(process.isAlive())process.destroyForcibly();}
    }
}
