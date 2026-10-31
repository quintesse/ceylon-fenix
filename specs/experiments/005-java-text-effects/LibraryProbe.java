import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.fenix.jvm.*;

/** Baseline-only: demonstrate why application packaging is not library compilation. */
public class LibraryProbe {
    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        var lib = new SourceUnit("lib.ceylon", "lib", "shared Integer twice(Integer n)=>n*2;");
        var app = new SourceUnit("app.ceylon", "app", "import lib { twice } shared void run(){print(twice(21));}");
        var result = CeylonJvmCompiler.compile(List.of(lib, app),
            new JvmCompileOptions(new EntryPoint("app", "run"), out.resolve("application")));
        if (!result.successful()) throw new AssertionError(result.diagnostics());
        var extra = new SourceUnit("aaa.ceylon", "app", "Integer before()=>0;");
        var changed = CeylonJvmCompiler.compile(List.of(lib, app, extra),
            new JvmCompileOptions(new EntryPoint("app", "run"), out.resolve("changed")));
        if (!changed.successful()) throw new AssertionError(changed.diagnostics());
        String relative = "src/org/eclipse/ceylon/fenix/generated/Program.java";
        for (var folder : List.of("application", "changed")) {
            System.out.println(folder + ":\n" + Files.readString(out.resolve(folder).resolve(relative)));
        }
        var dependency = new JavaDependencyInputs(List.of(out.resolve("application/classes")));
        var read = CeylonTypechecker.check(List.of(app), dependency);
        System.out.println("IMPORT APPLICATION AS LIBRARY=" + read.successful() + " " + read.diagnostics());
        if (read.successful()) throw new AssertionError("Application unexpectedly exports lib::twice");
    }
}
