package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LegacyCorpusTest {
    @TempDir Path temp;
    LegacyCorpusRunner.Worker worker;
    @AfterEach void closeWorker() { if (worker != null) worker.close(); }
    @TestFactory List<DynamicTest> smoke() throws Exception {
        // Full must-pass enforcement belongs to :jvm:corpus. Keep this sample stable
        // as the must-pass list grows, and amortize JVM startup across the sample.
        Set<String> required = new LinkedHashSet<>(Files.readAllLines(
                LegacyCorpusRunner.INPUT.resolve("smoke.txt")).stream()
                .map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#")).toList());
        Map<String, LegacyCorpusRunner.Case> cases = new HashMap<>();
        LegacyCorpusRunner.cases().forEach(c -> cases.put(c.id(), c));
        assertTrue(cases.keySet().containsAll(required), "Unknown smoke case");
        worker = new LegacyCorpusRunner.Worker(0, false, temp);
        return required.stream().map(id -> DynamicTest.dynamicTest(id, () -> {
            var result = worker.run(cases.get(id));
            assertTrue(result.passed(), result.cause() + "\n" + result.detail());
        })).toList();
    }
}
