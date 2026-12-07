package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;

/** Run a documentation consumer while invocation-owned lazy binary models remain open. */
public final class DocumentationModels {
    private DocumentationModels() {}
    public static void withModels(List<SourceUnit> sources, JavaDependencyInputs inputs, Path language,
            boolean bootstrap, List<Path> nativeSources, Consumer<TypecheckResult> consumer) throws IOException {
        var dependencies = PreparedJavaDependencies.prepare(inputs, sources);
        var owners = new TreeSet<String>();
        if (bootstrap) {
            for (var unit : IsolatedJavac.parse(nativeSources)) for (var type : unit.getTypeDecls())
                if (type instanceof com.sun.source.tree.ClassTree declaration)
                    owners.add(unit.getPackageName() + "." + declaration.getSimpleName());
        }
        var runtime = bootstrap ? Map.<String, byte[]>of() : LanguageRuntime.prepare(language, dependencies).modelClasses();
        try (var natives = bootstrap ? new JavaSourceMirrors(nativeSources, dependencies.classPath(), owners) : null;
             var models = new ClassFileModelInputs(dependencies, runtime, bootstrap ? owners : null, natives)) {
            consumer.accept(bootstrap ? CeylonTypechecker.checkLanguageSources(sources, models)
                    : CeylonTypechecker.checkPrepared(sources, dependencies, models));
        }
    }
}
