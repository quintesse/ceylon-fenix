package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Java slots from the same authenticated native source used to compile Callable. */
record NativeCallableSlots(List<NativeCallableSlots.Slot> methods) {
    record Slot(String name, String result, List<String> parameters) {
        Slot { parameters = List.copyOf(parameters); }
        boolean acceptsFixedArity(int arity) {
            return name.equals("$call$") && parameters.size() == arity
                    && parameters.stream().allMatch("java.lang.Object"::equals);
        }
    }

    static NativeCallableSlots read(Path source) throws IOException {
        var unit = IsolatedJavac.parse(List.of(source)).getFirst();
        var declaration = (ClassTree) unit.getTypeDecls().getFirst();
        var methods = declaration.getMembers().stream().filter(MethodTree.class::isInstance)
                .map(MethodTree.class::cast).map(method -> new Slot(method.getName().toString(),
                        method.getReturnType().toString(), method.getParameters().stream()
                                .map(parameter -> parameter.getType().toString().replaceAll("(?<![.\\w])Object(?![\\w])", "java.lang.Object"))
                                .toList())).toList();
        return new NativeCallableSlots(methods);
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
