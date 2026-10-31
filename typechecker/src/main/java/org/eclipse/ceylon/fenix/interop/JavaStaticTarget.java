package org.eclipse.ceylon.fenix.interop;
import java.util.List;
import java.util.Objects;
public record JavaStaticTarget(String binaryOwner, String methodName, String descriptor,
                               List<JavaPrimitive> parameters, JavaPrimitive result) {
    public JavaStaticTarget {
        Objects.requireNonNull(binaryOwner); Objects.requireNonNull(methodName);
        Objects.requireNonNull(descriptor); Objects.requireNonNull(result);
        parameters = List.copyOf(parameters);
        String expected = "(" + String.join("", parameters.stream().map(p -> p == JavaPrimitive.LONG ? "J" : "Z").toList())
                + ")" + (result == JavaPrimitive.LONG ? "J" : "Z");
        if (!JavaSymbolReader.ownerName(binaryOwner) || !JavaSymbolReader.methodName(methodName) || !descriptor.equals(expected))
            throw new IllegalArgumentException("Invalid physical Java static target: " + binaryOwner + "." + methodName + descriptor);
    }
}
