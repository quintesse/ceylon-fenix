package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Package;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.descriptor;

/** Connects independently checked canonical functions to their authenticated emitted methods. */
final class CheckedStaticBindings {
    static final String MODULE = "ceylon.language";
    static final String VERSION = "1.3.4-SNAPSHOT";
    private static final String PREFIX = MODULE + "::";
    private static final String HEADER = "kind\tsource\tline\tdeclaration\towner\tmember\tdescriptor";

    record Key(String module, String version, String declaration) {}
    private record Attribution(String path, String line, Slot slot) {}
    record Binding(Slot slot, String signature) {}

    private final Map<Key, Binding> bindings;

    CheckedStaticBindings(LanguageRuntime runtime) {
        var found = new LinkedHashMap<Key, Binding>();
        read(runtime, CheckedOrderingRuntimeProduct.BINDINGS, "implementation", found);
        read(runtime, CheckedNumericRuntimeProduct.BINDINGS, "body", found);
        bindings = Map.copyOf(found);
    }

    private static void read(LanguageRuntime runtime, String filename, String acceptedKind, Map<Key, Binding> found) {
        var data = runtime.checkedBindingEntry(filename);
        if (data == null) return;
        var rows = new String(data, StandardCharsets.UTF_8).lines().toList();
        if (rows.isEmpty() || !rows.getFirst().equals(HEADER))
            throw new IllegalStateException("Invalid checked binding record " + filename);
        var candidates = new LinkedHashMap<Key, Attribution>();
        var signatures = new HashMap<Attribution, String>();
        for (int i = 1; i < rows.size(); i++) {
            var row = rows.get(i).split("\t", -1);
            if (row.length != 7) throw new IllegalStateException("Invalid checked binding row in " + filename);
            var slot = new Slot(row[4], row[5], row[6]);
            var attribution = new Attribution(row[1], row[2], slot);
            if (row[0].equals("jvm-signature")) {
                if (signatures.putIfAbsent(attribution, row[3]) != null)
                    throw new IllegalStateException("Ambiguous checked signature: " + slot);
            } else if (row[0].equals(acceptedKind) && row[3].startsWith(PREFIX)) {
                var simple = row[3].substring(PREFIX.length());
                if (!row[1].equals("language/src/ceylon/language/" + simple + ".ceylon")
                        || !slot.owner().equals(MODULE + "." + SourceLibrarySymbols.ownerName(simple, false))
                        || !slot.member().equals(simple)) continue;
                var key = new Key(MODULE, VERSION, row[3]);
                if (candidates.putIfAbsent(key, attribution) != null)
                    throw new IllegalStateException("Ambiguous checked function: " + row[3]);
            }
        }
        for (var candidate : candidates.entrySet()) {
            var attribution = candidate.getValue();
            var slot = attribution.slot();
            var signature = signatures.get(attribution);
            if (signature == null) throw new IllegalStateException("Missing checked generic signature: " + slot);
            var code = runtime.checkedClassEntry(slot.owner());
            if (code == null) throw new IllegalStateException("Missing checked JVM owner: " + slot.owner());
            var owner = ClassFile.of().parse(code);
            if (!owner.thisClass().asSymbol().descriptorString().equals(descriptor(slot.owner()))
                    || !owner.flags().has(AccessFlag.PUBLIC))
                throw new IllegalStateException("Invalid checked JVM owner: " + slot.owner());
            var valid = owner.methods().stream().anyMatch(method -> method.methodName().equalsString(slot.member())
                    && method.methodType().equalsString(slot.descriptor())
                    && method.flags().has(AccessFlag.PUBLIC) && method.flags().has(AccessFlag.STATIC)
                    && method.findAttribute(Attributes.signature()).orElseThrow().signature().equalsString(signature));
            if (!valid || found.putIfAbsent(candidate.getKey(), new Binding(slot, signature)) != null)
                throw new IllegalStateException("Invalid checked JVM static binding: " + slot);
        }
    }

    Binding resolve(Function target, Declaration bound) {
        if (!(target.getContainer() instanceof Package pkg) || !pkg.getNameAsString().equals(MODULE)
                || target != target.getUnit().getLanguageModuleDeclaration(target.getName())
                || bound != target.getUnit().getLanguageModuleDeclaration(bound.getName())) return null;
        var module = pkg.getModule();
        var binding = bindings.get(new Key(module.getNameAsString(), module.getVersion(), target.getQualifiedNameString()));
        if (binding == null) return null;
        var carrier = descriptor(bound.getQualifiedNameString().replace("::", "."));
        var parameter = target.getTypeParameters().getFirst().getName();
        var variable = "T" + parameter + ";";
        var signature = "<" + parameter + "::" + carrier.substring(0, carrier.length() - 1) + "<" + variable + ">;>("
                + variable + variable + ")" + variable;
        return binding.signature().equals(signature) && binding.slot().descriptor().equals("(" + carrier + carrier + ")" + carrier)
                ? binding : null;
    }
}
