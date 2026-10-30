package org.eclipse.ceylon.fenix.jvm;
/** Logical Ceylon declaration names (escaped source identifiers use their normalized name). */
public record EntryPoint(String packageName, String functionName) {
    public EntryPoint {
        if (packageName == null || functionName == null || functionName.isEmpty()
                || functionName.codePoints().anyMatch(c -> c != '_' && !Character.isLetterOrDigit(c)
                    && Character.getType(c) != Character.LETTER_NUMBER
                    && Character.getType(c) != Character.OTHER_NUMBER))
            throw new IllegalArgumentException("Supply a valid logical entry package and function name");
    }
}
