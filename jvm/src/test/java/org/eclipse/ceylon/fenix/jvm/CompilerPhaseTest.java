package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import jdk.jfr.Recording;
import jdk.jfr.consumer.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CompilerPhaseTest {
    @TempDir Path temp;
    List<RecordedEvent> compile(String source, boolean enabled, int count) throws Exception {
        Path recording = temp.resolve("profile-" + UUID.randomUUID() + ".jfr");
        try (var profile = new Recording()) {
            if (enabled) profile.enable("org.eclipse.ceylon.fenix.CompilerPhase").withThreshold(Duration.ZERO);
            profile.start();
            for (int i = 0; i < count; i++) {
                var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("probe.ceylon", "", source)),
                        RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("output-" + UUID.randomUUID())));
                assertEquals(source.contains("print(42)"), result.successful(), result.diagnostics().toString());
            }
            profile.stop(); profile.dump(recording);
        }
        return RecordingFile.readAllEvents(recording).stream()
                .filter(e -> e.getEventType().getName().equals("org.eclipse.ceylon.fenix.CompilerPhase")).toList();
    }
    @Test void eventsAreOptInAndSyntaxAdmissionNeverBootstraps() throws Exception {
        String syntax = "shared void run(){print([*[2]]);}";
        assertTrue(compile(syntax, false, 1).isEmpty());
        var events = compile(syntax, true, 1);
        assertEquals(List.of("admission.syntax"), events.stream().map(e -> e.getString("phase")).toList());
    }
    @Test void repeatedChecksStillReadParseAndAnalyseFreshBootstrap() throws Exception {
        var events = compile("shared void run(){absent();}", true, 2);
        assertEquals(400, events.stream().filter(e -> e.getString("phase").equals("bootstrap.parse")).count());
        assertEquals(402, events.stream().filter(e -> e.getString("phase").equals("bootstrap.resource")).count());
        assertEquals(2, events.stream().filter(e -> e.getString("phase").equals("bootstrap.analysis")).count());
    }
    @Test void successfulCompilationRecordsBackendWithoutChangingResult() throws Exception {
        var events = compile("shared void run(){print(42);}", true, 1);
        var phases = events.stream().map(e -> e.getString("phase")).toList();
        assertTrue(phases.containsAll(List.of("lowering", "emission", "javac", "publication")), phases.toString());
    }
}
