package org.eclipse.ceylon.fenix.interop;
/** Exact admitted physical parameter carriers. */
public enum JavaParameterKind {
    LONG("J"), BOOLEAN("Z"), STRING("Ljava/lang/String;");
    private final String descriptor;
    JavaParameterKind(String descriptor) { this.descriptor = descriptor; }
    public String descriptor() { return descriptor; }
}
