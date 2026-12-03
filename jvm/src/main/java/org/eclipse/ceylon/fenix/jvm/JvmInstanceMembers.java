package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Public instance slots read from the selected, authenticated JVM classfiles. */
final class JvmInstanceMembers {
    record Slot(String name, String descriptor, boolean staticMethod) {}
    private final Map<String, byte[]> classfiles;
    private final Map<String, Map<Slot, Boolean>> owners = new ConcurrentHashMap<>();
    private final boolean publicOwners;

    JvmInstanceMembers(Map<String, byte[]> classfiles) {
        this(classfiles, true);
        classfiles.forEach((name, _) -> slots(name));
    }

    private JvmInstanceMembers(Map<String, byte[]> classfiles, boolean publicOwners) {
        this.classfiles = Map.copyOf(classfiles);
        this.publicOwners = publicOwners;
    }

    static JvmInstanceMembers forVerifiedArchive(Map<String, byte[]> classfiles) {
        return new JvmInstanceMembers(classfiles, false);
    }

    private Map<Slot, Boolean> slots(String ownerName) {
        return owners.computeIfAbsent(ownerName, name -> {
            var encoded = classfiles.get(name);
            if (encoded == null) return Map.of();
            var owner = ClassFile.of().parse(encoded);
            if (!owner.thisClass().asInternalName().replace('/', '.').equals(name))
                throw new IllegalStateException("Invalid JVM owner " + name);
            if (!owner.flags().has(AccessFlag.PUBLIC)) {
                if (publicOwners) throw new IllegalStateException("Invalid public JVM owner " + name);
                return Map.of();
            }
            var slots = new HashMap<Slot, Boolean>();
            for (var method : owner.methods()) {
                var flags = method.flags();
                if (flags.has(AccessFlag.PUBLIC) && !flags.has(AccessFlag.BRIDGE) && !flags.has(AccessFlag.SYNTHETIC))
                    slots.put(new Slot(method.methodName().stringValue(), method.methodType().stringValue(), flags.has(AccessFlag.STATIC)),
                            flags.has(AccessFlag.ABSTRACT));
            }
            return Map.copyOf(slots);
        });
    }

    boolean contains(String owner, String name, String descriptor) {
        return contains(owner, name, descriptor, false);
    }

    boolean containsStatic(String owner, String name, String descriptor) {
        return contains(owner, name, descriptor, true);
    }

    java.util.List<Slot> abstractMethods(String owner) {
        return slots(owner).entrySet().stream().filter(entry -> entry.getValue() && !entry.getKey().staticMethod())
                .map(Map.Entry::getKey).sorted(java.util.Comparator.comparing(Slot::name).thenComparing(Slot::descriptor)).toList();
    }

    boolean abstractInstance(String owner, String name, String descriptor) {
        return Boolean.TRUE.equals(slots(owner).get(new Slot(name, descriptor, false)));
    }

    private boolean contains(String owner, String name, String descriptor, boolean staticMethod) {
        return slots(owner).containsKey(new Slot(name, descriptor, staticMethod));
    }
}
