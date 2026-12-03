package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import static org.junit.jupiter.api.Assertions.*;

/** Independent packages/diagnostics amortize bootstrap without masking a case. */
final class RejectionBatch {
    static void reject(Path output, List<String> cases, Predicate<Diagnostic> expected, Path... dependencies) throws Exception {
        var units = new ArrayList<SourceUnit>();
        units.add(new SourceUnit("entry.ceylon", "", "shared void entry(){}"));
        for (int i = 0; i < cases.size(); i++)
            units.add(new SourceUnit("case" + i + "/test.ceylon", "case" + i, cases.get(i)));
        var result = CeylonJvmCompiler.compile(units,
                RuntimeTestInputs.options(new EntryPoint("", "entry"), output, new JavaDependencyInputs(List.of(dependencies))),
                app -> { throw new AssertionError("Rejection reached emission"); },
                stage -> { throw new AssertionError("Rejection reached publication"); });
        assertFalse(result.successful()); assertNull(result.mainClass());
        assertTrue(result.artifacts().isEmpty()); assertFalse(Files.exists(output));
        for (int i = 0; i < cases.size(); i++) {
            String source = "case" + i + "/test.ceylon";
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.sourceName().equals(source)
                    && d.severity() == Diagnostic.Severity.ERROR
                    && d.line() > 0 && d.column() > 0 && expected.test(d)),
                    source + " has no expected diagnostic: " + cases.get(i) + "\n" + result.diagnostics());
        }
    }
}
