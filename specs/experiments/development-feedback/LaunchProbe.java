import java.io.*;
import java.util.*;
import org.eclipse.ceylon.fenix.cli.CompileCommand;

/** Timing probe only: exercises the real command entry point without Gradle. */
public class LaunchProbe {
    public static void main(String[] args) throws Exception {
        if (args[0].equals("once")) {
            System.exit(CompileCommand.run(Arrays.copyOfRange(args, 1, args.length), System.out, System.err));
        }
        try (var sink = new PrintStream(OutputStream.nullOutputStream())) {
            for (int i = 0; i < 8; i++) {
                long start = System.nanoTime();
                int exit = CompileCommand.run(Arrays.copyOfRange(args, 2, args.length), sink, sink);
                if (exit != Integer.parseInt(args[1])) throw new AssertionError("Unexpected exit " + exit);
                System.out.println((System.nanoTime() - start) / 1e9);
            }
        }
    }
}
