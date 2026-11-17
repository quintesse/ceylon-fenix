package org.eclipse.ceylon.fenix.runtime;
/** Private compiler/runtime seam implemented by the sole per-application numeric boxes. */
public interface NumericValue {
    boolean $integer();
    long $long();
    double $double();
}
