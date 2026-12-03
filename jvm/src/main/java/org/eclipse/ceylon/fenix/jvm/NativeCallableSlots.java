package org.eclipse.ceylon.fenix.jvm;

import java.util.List;

/** Callable method slots from the authenticated runtime classfile. */
record NativeCallableSlots(List<NativeCallableSlots.Slot> methods) {
    record Slot(String name, String result, List<String> parameters) {
        Slot { parameters = List.copyOf(parameters); }
        boolean acceptsFixedArity(int arity) {
            return name.equals("$call$") && parameters.size() == arity
                    && parameters.stream().allMatch("java.lang.Object"::equals);
        }
    }

    static NativeCallableSlots read(JvmInstanceMembers members) {
        return new NativeCallableSlots(members.abstractMethods(LanguageRuntime.CALLABLE).stream().map(method -> {
            var type = java.lang.constant.MethodTypeDesc.ofDescriptor(method.descriptor());
            var result = type.returnType().descriptorString().equals("S") ? "short" : "Return";
            return new Slot(method.name(), result, type.parameterList().stream()
                    .map(parameter -> javaType(parameter.descriptorString())).toList());
        }).toList());
    }

    private static String javaType(String descriptor) {
        if (descriptor.startsWith("[")) return javaType(descriptor.substring(1)) + "[]";
        if (!descriptor.startsWith("L") || !descriptor.endsWith(";"))
            throw new IllegalStateException("Unsupported native Callable method descriptor " + descriptor);
        return descriptor.substring(1, descriptor.length() - 1).replace('/', '.');
    }

    NativeCallableSlots { methods = List.copyOf(methods); }
}
