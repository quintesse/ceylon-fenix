package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.nio.file.*;
import java.util.*;
import javax.tools.ToolProvider;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.fenix.jvm.*;

/** Review-only measurements. Compiled into ignored build output, never production. */
public class TimingProbe {
    static final List<SourceUnit> HELLO = List.of(new SourceUnit("hello.ceylon", "", "shared void run() { print(\"Hello\"); }"));
    public static void main(String[] args) throws Exception {
        if (args[0].equals("resources")) {
            for (int i=0;i<7;i++) {
                long start=System.nanoTime(); int bytes=0;
                String root=LanguageBootstrap.ROOT;
                List<String> names;
                try(var stream=LanguageBootstrap.class.getClassLoader().getResourceAsStream(root+"sources.txt")) {
                    names=new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().toList();
                }
                for(var name:names) try(var stream=LanguageBootstrap.class.getClassLoader().getResourceAsStream(root+name)) {
                    var text=new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8); bytes+=text.length();
                }
                System.out.printf(Locale.ROOT,"resource_read[%d] files=%d chars=%d ms=%.1f%n",i,names.size(),bytes,(System.nanoTime()-start)/1e6);
            }
            return;
        }
        if (args[0].equals("cli")) {
            System.exit(org.eclipse.ceylon.fenix.cli.TypecheckCommand.run(
                    Arrays.copyOfRange(args, 1, args.length), System.out, System.err));
        }
        Path output = Files.createDirectories(Path.of(args[0]));
        for (int i = 0; i < 7; i++) {
            long[] bootstrap = {0};
            long start = System.nanoTime();
            var result = CeylonTypechecker.check(HELLO, () -> {
                long b = System.nanoTime();
                var model = LanguageBootstrap.load();
                bootstrap[0] = System.nanoTime() - b;
                return model;
            }, units -> {});
            if (!result.successful()) throw new AssertionError(result.diagnostics());
            double total = (System.nanoTime() - start) / 1e6;
            System.out.printf(Locale.ROOT, "check[%d] total_ms=%.1f bootstrap_ms=%.1f other_ms=%.1f%n", i, total, bootstrap[0]/1e6, total-bootstrap[0]/1e6);
        }
        long parseStart = System.nanoTime();
        for (int i = 0; i < 100; i++)
            if (!CeylonParserFacade.parse("hello.ceylon", HELLO.getFirst().source()).successful()) throw new AssertionError();
        System.out.printf(Locale.ROOT, "parse_mean_ms=%.3f%n", (System.nanoTime()-parseStart)/1e8);
        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            var bad = List.of(new SourceUnit("bad.ceylon", "", "class Box() {} shared void run() {}"));
            var result = CeylonJvmCompiler.compile(bad, new JvmCompileOptions(new EntryPoint("", "run"), output.resolve("reject"+i)));
            if (result.successful()) throw new AssertionError();
            System.out.printf(Locale.ROOT, "syntax_rejected_compile[%d]_ms=%.1f%n", i, (System.nanoTime()-start)/1e6);
        }
        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            var result = CeylonJvmCompiler.compile(HELLO, new JvmCompileOptions(new EntryPoint("", "run"), output.resolve("app"+i)));
            if (!result.successful()) throw new AssertionError(result.diagnostics());
            System.out.printf(Locale.ROOT, "compile[%d]_ms=%.1f%n", i, (System.nanoTime()-start)/1e6);
        }
        Path java = output.resolve("Bare.java");
        Files.writeString(java, "class Bare { public static void main(String[] a) { System.out.println(\"Hello\"); } }");
        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            if (ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none", "-d", output.toString(), java.toString()) != 0)
                throw new AssertionError();
            System.out.printf(Locale.ROOT, "javac_only[%d]_ms=%.1f%n", i, (System.nanoTime()-start)/1e6);
        }
    }
}
