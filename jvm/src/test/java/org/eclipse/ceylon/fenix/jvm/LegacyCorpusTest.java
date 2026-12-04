package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LegacyCorpusTest {
    @TempDir Path temp;
    @TestFactory List<DynamicTest> mustPass() throws Exception {
        Set<String> required = LegacyCorpusRunner.mustPass();
        Map<String, LegacyCorpusRunner.Case> cases = new HashMap<>();
        LegacyCorpusRunner.cases().forEach(c -> cases.put(c.id(), c));
        assertTrue(cases.keySet().containsAll(required), "Unknown must-pass case");
        return required.stream().map(id -> DynamicTest.dynamicTest(id, () -> {
            try (var worker = new LegacyCorpusRunner.Worker(0, false, temp.resolve(id))) {
                var result = worker.run(cases.get(id));
                assertTrue(result.passed(), result.cause() + "\n" + result.detail());
            }
        })).toList();
    }
}
