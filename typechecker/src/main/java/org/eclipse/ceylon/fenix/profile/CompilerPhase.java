package org.eclipse.ceylon.fenix.profile;

import jdk.jfr.*;

/** Opt-in JFR phase durations. Contains no compiler state or process-global timing sink. */
@Name("org.eclipse.ceylon.fenix.CompilerPhase")
@Label("Ceylon Fenix compiler phase")
@Category("Ceylon Fenix")
@Enabled(false)
@StackTrace(false)
public final class CompilerPhase extends Event implements AutoCloseable {
    @Label("Phase") public String phase;
    private CompilerPhase(String phase) { this.phase = phase; begin(); }
    public static CompilerPhase start(String phase) { return new CompilerPhase(phase); }
    @Override public void close() { end(); commit(); }
}
