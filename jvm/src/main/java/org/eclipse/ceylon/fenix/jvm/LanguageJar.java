package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Explicit bootstrap entry point; never used by ordinary consumers. */
public final class LanguageJar {
    private LanguageJar() {}

    public static void main(String[] args) throws Exception {
        Path inputs = Path.of(args[0]).toAbsolutePath();
        Path output = Path.of(args[1]).toAbsolutePath();
        Path support = Path.of(args[2]).toAbsolutePath();
        Files.createDirectories(output);
        Path jar = output.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        Files.deleteIfExists(jar);
        var sources = new ArrayList<SourceUnit>();
        try (var walk = Files.walk(inputs.resolve("src"))) {
            for (var path : walk.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                String name = inputs.resolve("src").relativize(path).toString().replace('\\', '/');
                sources.add(new SourceUnit(name, name.substring(0, name.lastIndexOf('/')).replace('/', '.'), Files.readString(path)));
            }
        }
        List<Path> nativeSources;
        try (var walk = Files.walk(inputs.resolve("runtime"))) {
            nativeSources = walk.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        var owners = new TreeSet<String>();
        for (var unit : IsolatedJavac.parse(nativeSources)) for (var type : unit.getTypeDecls())
            if (type instanceof com.sun.source.tree.ClassTree declaration)
                owners.add(unit.getPackageName() + "." + declaration.getSimpleName());
        var swapped = Set.copyOf(Files.readAllLines(inputs.resolve("native-swaps.txt")));
        if (sources.size() != 230 || nativeSources.size() != 163 || swapped.size() != 25)
            throw new IOException("Unexpected bootstrap input counts");
        Files.writeString(output.resolve("inputs.txt"), "Ceylon: " + sources.size() + "; emitted files: "
                + (sources.size() - swapped.size()) + "; native Java: " + nativeSources.size() + "\n");
        var dependencies = List.of(support.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"),
                support.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"));
        long start = System.nanoTime();
        try {
            var result = CeylonJvmCompiler.compileLanguage(sources, jar, dependencies,
                    new CeylonJvmCompiler.BootstrapInputs(nativeSources, owners, swapped), new CeylonJvmCompiler.Observer() {
                @Override public void checked(org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult result) throws IOException {
                    Files.writeString(output.resolve("diagnostics.txt"), String.join("\n", result.diagnostics().stream().map(Object::toString).toList()));
                }
                @Override public void generated(String name, String java) throws IOException {
                    Path path = output.resolve("generated").resolve(name.replace('.', '/') + ".java");
                    Files.createDirectories(path.getParent()); Files.writeString(path, java);
                }
                @Override public void javac(List<javax.tools.Diagnostic<? extends javax.tools.JavaFileObject>> diagnostics) throws IOException {
                    Files.writeString(output.resolve("javac.txt"), String.join("\n", diagnostics.stream().map(Object::toString).toList()));
                    var counts = new TreeMap<String, Long>();
                    for (var diagnostic : diagnostics) if (diagnostic.getKind() == javax.tools.Diagnostic.Kind.ERROR) {
                        String origin = diagnostic.getSource() != null && nativeSources.stream()
                                .anyMatch(p -> p.toUri().equals(diagnostic.getSource().toUri())) ? "native" : "generated";
                        counts.merge(origin + "\t" + diagnostic.getCode(), 1L, Long::sum);
                    }
                    var rows = new ArrayList<String>(); rows.add("origin\tjavac-code\tcount");
                    counts.forEach((key, value) -> rows.add(key + "\t" + value));
                    Files.write(output.resolve("javac-counts.tsv"), rows);
                }
            });
            if (!result.successful()) throw new IOException("Language bootstrap failed; see " + output.resolve("diagnostics.txt"));
            LanguageRuntime.recordBuiltInventory(jar);
            System.out.println("Language JAR: " + jar);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            Files.writeString(output.resolve("timing.txt"), millis + " ms\n");
            System.out.println("Language bootstrap: " + millis + " ms");
        }
    }
}
