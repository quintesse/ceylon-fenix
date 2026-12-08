package org.eclipse.ceylon.fenix.cli;

/** Fresh-JVM entry for frontend fixtures, including damaged input archives. */
public final class TypecheckTestInvocation {
    public static void main(String[] args) {
        System.exit(TypecheckCommand.run(args, System.out, System.err));
    }
}
