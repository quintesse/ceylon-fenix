package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Public instance slots read from the selected, authenticated JVM classfiles. */
final class JvmInstanceMembers {
    private record Slot(String name, String descriptor, boolean staticMethod) {}
    private final Map<String, Set<Slot>> owners;

    JvmInstanceMembers(Map<String, byte[]> classfiles) {
        owners = classfiles.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, file -> {
            var owner = ClassFile.of().parse(file.getValue());
            if (!owner.thisClass().asInternalName().replace('/', '.').equals(file.getKey())
                    || !owner.flags().has(AccessFlag.PUBLIC))
                throw new IllegalStateException("Invalid public JVM owner " + file.getKey());
            var slots = new HashSet<Slot>();
            for (var method : owner.methods()) {
                var flags = method.flags();
                if (flags.has(AccessFlag.PUBLIC) && !flags.has(AccessFlag.BRIDGE) && !flags.has(AccessFlag.SYNTHETIC))
                    slots.add(new Slot(method.methodName().stringValue(), method.methodType().stringValue(), flags.has(AccessFlag.STATIC)));
            }
            return Set.copyOf(slots);
        }));
    }

    boolean contains(String owner, String name, String descriptor) {
        return contains(owner, name, descriptor, false);
    }

    boolean containsStatic(String owner, String name, String descriptor) {
        return contains(owner, name, descriptor, true);
    }

    private boolean contains(String owner, String name, String descriptor, boolean staticMethod) {
        var methods = owners.get(owner);
        return methods != null && methods.contains(new Slot(name, descriptor, staticMethod));
    }
}
