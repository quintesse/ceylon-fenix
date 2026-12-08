package org.eclipse.ceylon.fenix.cli;

/** Fresh-JVM entry for compiler API fixtures, with explicit test-owned inputs. */
public final class CompilerTestInvocation {
    public static void main(String[] args) {
        System.exit(CompileCommand.run(args, System.out, System.err));
    }
}
