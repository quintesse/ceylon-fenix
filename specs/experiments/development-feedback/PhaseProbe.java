import java.nio.file.*;
import java.util.*;
import java.lang.management.ManagementFactory;
import jdk.jfr.*;
import jdk.jfr.consumer.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.jvm.*;

/** Small fresh-process / warm-invocation profile, with invocation-owned compiler inputs. */
public class PhaseProbe {
    @Name("org.eclipse.ceylon.fenix.ProfileInvocation") @StackTrace(false)
    static class Invocation extends Event { public int index; }
    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[0]); Files.createDirectories(output);
        int count = Integer.parseInt(args[1]);
        String mode = args[2];
        String source = switch (mode) {
            case "syntax" -> "shared void run(){print([1]);}";
            case "semantic" -> "shared void run(){absent();}";
            case "success" -> "interface A {shared Integer n=>42;} interface B satisfies A {} class C() satisfies B {} shared void run(){print(C().n);}";
            default -> throw new IllegalArgumentException(mode);
        };
        boolean noRecording = args.length >= 4 && args[3].equals("none");
        try (var recording = noRecording ? null : new Recording(Configuration.getConfiguration("profile"))) {
            if (recording != null) {
            recording.enable(Invocation.class).withThreshold(java.time.Duration.ZERO);
            if (args.length < 4 || args[3].equals("enabled"))
                recording.enable("org.eclipse.ceylon.fenix.CompilerPhase").withThreshold(java.time.Duration.ZERO);
            recording.start();
            }
            for (int i = 0; i < count; i++) {
                var invocation = new Invocation(); invocation.index = i; invocation.begin();
                long started = System.nanoTime();
                long cpu = ((com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getProcessCpuTime();
                var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("probe.ceylon", "", source)),
                        new JvmCompileOptions(new EntryPoint("", "run"), output.resolve("application-" + i)));
                invocation.end(); invocation.commit();
                if (result.successful() != mode.equals("success")) throw new AssertionError(result.diagnostics());
                if (!result.successful() && result.diagnostics().stream().noneMatch(d -> d.line()>0 && d.column()>0)) throw new AssertionError("unlocated");
                System.out.printf(Locale.ROOT, "sample\t%s\t%d\t%.3f\t%.3f%n", mode, i,
                        (System.nanoTime()-started)/1e6,
                        (((com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getProcessCpuTime()-cpu)/1e6);
            }
            if (recording != null) { recording.stop(); recording.dump(output.resolve("profile.jfr")); }
        }
        if (noRecording) return;
        var sums = new TreeMap<String, Double>();
        var events = RecordingFile.readAllEvents(output.resolve("profile.jfr"));
        for (var event : events)
            if (event.getEventType().getName().equals("org.eclipse.ceylon.fenix.CompilerPhase"))
                sums.merge(event.getString("phase"), event.getDuration().toNanos()/1e6, Double::sum);
        for (var invocation : events) if (invocation.getEventType().getName().equals("org.eclipse.ceylon.fenix.ProfileInvocation")) {
            var phases = new TreeMap<String, Double>();
            for (var event : events) if (event.getEventType().getName().equals("org.eclipse.ceylon.fenix.CompilerPhase")
                    && !event.getStartTime().isBefore(invocation.getStartTime()) && !event.getEndTime().isAfter(invocation.getEndTime()))
                phases.merge(event.getString("phase"), event.getDuration().toNanos()/1e6, Double::sum);
            for (var entry : phases.entrySet()) System.out.printf(Locale.ROOT,"invocation_phase\t%s\t%d\t%s\t%.3f%n",mode,invocation.getInt("index"),entry.getKey(),entry.getValue());
        }
        for (var entry : sums.entrySet()) System.out.printf(Locale.ROOT,"phase\t%s\t%.3f%n",entry.getKey(),entry.getValue());
    }
}
