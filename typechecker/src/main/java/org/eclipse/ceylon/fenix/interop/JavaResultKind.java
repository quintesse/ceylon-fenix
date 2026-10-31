package org.eclipse.ceylon.fenix.interop;
/** Exact admitted physical results; void has no value carrier. */
public enum JavaResultKind {
    LONG("J"), BOOLEAN("Z"), VOID("V");
    private final String descriptor;
    JavaResultKind(String descriptor) { this.descriptor = descriptor; }
    public String descriptor() { return descriptor; }
}
