package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.*;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.TableSwitchInstruction;
import java.lang.classfile.instruction.LookupSwitchInstruction;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

/** Evidence-producing classification; the original JarAbi inventories stay unchanged. */
public final class JarAbiAudit {
    private static final String ERASURE = "Java-inexpressible generic inheritance, erased";
    private JarAbiAudit() {}
    private record Site(String owner, String kind, String name) {}

    private static Map<String, ClassModel> classes(Path jar) throws Exception {
        var result = new TreeMap<String, ClassModel>();
        try (var archive = new JarFile(jar.toFile())) {
            for (var entry : archive.stream().filter(e -> e.getName().endsWith(".class")).toList())
                try (var input = archive.getInputStream(entry)) {
                    result.put(entry.getName(), ClassFile.of().parse(input.readAllBytes()));
                }
        }
        return result;
    }
    private static String owner(String key) { return key.split(" ")[1]; }
    private static String member(String owner, MethodModel m) {
        return "method " + owner + " " + m.methodName().stringValue() + " " + m.methodType().stringValue();
    }
    private static int flags(String value) { return Integer.parseInt(value.substring(2), 16); }
    private static boolean anonymous(ClassModel c) {
        return c.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                .anyMatch(i -> i.innerClass().equals(c.thisClass()) && i.innerName().isEmpty());
    }
    private static String version(ClassModel c) { return c.majorVersion() + "." + c.minorVersion(); }
    private static List<String> captureShape(ClassModel c) {
        var shape = new ArrayList<String>();
        c.fields().forEach(f -> shape.add(f.fieldName().stringValue() + ":" + f.fieldType().stringValue()));
        c.methods().stream().filter(m -> m.methodName().equalsString("<init>"))
                .forEach(m -> shape.add(m.methodType().stringValue()));
        return shape.stream().sorted().toList();
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 4) throw new IllegalArgumentException("JarAbiAudit before.jar after.jar sites.tsv report-directory");
        var before = JarAbi.inventory(Path.of(args[0])); var after = JarAbi.inventory(Path.of(args[1]));
        var oldClasses = classes(Path.of(args[0])); var newClasses = classes(Path.of(args[1]));
        var sites = Files.readAllLines(Path.of(args[2])).stream().filter(s -> !s.isBlank() && !s.startsWith("#"))
                .map(s -> { var p = s.split("\t"); return new Site(p[0].replace('.', '/') + ".class", p[1], p[2]); }).toList();
        var output = Files.createDirectories(Path.of(args[3]));
        var evidence = new ArrayList<String>();
        var enumMaps = enumSwitchHelpers(oldClasses, newClasses, evidence);
        var tokens = new HashSet<String>();
        for (var e : oldClasses.entrySet()) {
            var c = e.getValue();
            if (newClasses.containsKey(e.getKey()) || (c.flags().flagsMask() & ClassFile.ACC_SYNTHETIC) == 0
                    || !c.fields().isEmpty() || !c.methods().isEmpty() || !c.interfaces().isEmpty()
                    || c.superclass().isEmpty() || !c.superclass().get().asInternalName().equals("java/lang/Object")) continue;
            String descriptor = "L" + c.thisClass().asInternalName() + ";";
            var accessors = new ArrayList<String>();
            for (var parent : oldClasses.entrySet()) for (var m : parent.getValue().methods()) {
                if (!m.methodName().equalsString("<init>") || (m.flags().flagsMask() & ClassFile.ACC_SYNTHETIC) == 0
                        || !m.methodType().stringValue().endsWith(descriptor + ")V")) continue;
                var modern = newClasses.get(parent.getKey());
                String original = m.methodType().stringValue().replace(descriptor + ")V", ")V");
                if (modern == null || modern.findAttribute(Attributes.nestHost()).isEmpty()
                        || modern.methods().stream().noneMatch(n -> n.methodName().equalsString("<init>")
                            && n.methodType().equalsString(original) && (n.flags().flagsMask() & ClassFile.ACC_PRIVATE) != 0)) continue;
                accessors.add(parent.getKey() + " " + m.methodType().stringValue() + " -> private " + original
                        + ", NestHost=" + modern.findAttribute(Attributes.nestHost()).get().nestHost().asInternalName());
            }
            if (!accessors.isEmpty()) {
                tokens.add(e.getKey()); evidence.add("nestmate-access-token\t" + e.getKey() + "\t" + accessors);
            }
        }
        var bridges = new HashSet<String>();
        for (var entry : newClasses.entrySet()) {
            var c = entry.getValue(); var old = oldClasses.get(entry.getKey());
            if (old == null || (c.flags().flagsMask() & ClassFile.ACC_INTERFACE) == 0 || old.majorVersion() >= 52) continue;
            for (var m : c.methods()) {
                if ((m.flags().flagsMask() & (ClassFile.ACC_BRIDGE | ClassFile.ACC_SYNTHETIC))
                        != (ClassFile.ACC_BRIDGE | ClassFile.ACC_SYNTHETIC) || m.code().isEmpty()) continue;
                String key = member(entry.getKey(), m);
                if (before.containsKey(key + "\tflags")) continue;
                var calls = m.code().get().elementStream().filter(e -> e instanceof InvokeInstruction)
                        .map(e -> (InvokeInstruction)e).toList();
                if (calls.size() != 1) continue;
                var call = calls.getFirst().method();
                // A compiler bridge forwards to an existing, narrower declaration,
                // including a declaration inherited from another language interface.
                String target = "method " + call.owner().asInternalName() + ".class " + call.nameAndType().name().stringValue()
                        + " " + call.nameAndType().type().stringValue();
                if (!call.nameAndType().name().equals(m.methodName()) || !before.containsKey(target + "\tflags")) continue;
                bridges.add(key); evidence.add("interface-covariance-bridge\t" + key + "\t" + target
                        + "; class versions " + version(old) + " -> " + version(c));
            }
        }
        var counts = new TreeMap<String, Integer>(); var classified = new ArrayList<String>();
        for (var d : JarAbi.compare(before, after)) {
            String[] parts = d.key().split("\t", 2); String key = parts[0], property = parts[1], path = owner(key);
            String category = "unexplained/" + d.kind() + "/" + property;
            var old = oldClasses.get(path); var modern = newClasses.get(path);
            if (enumMaps.contains(path) && key.startsWith("class ")) category = "javac-version: private enum switch helpers";
            else if (tokens.contains(path) && key.startsWith("class ")) category = "javac-version: nestmate access tokens";
            else if (bridges.contains(key) && d.kind().equals("method-added")) category = "javac-version: interface covariance bridges";
            else if (key.startsWith("class ") && (property.equals("flags") || property.equals("inner-flags"))
                    && old != null && modern != null && anonymous(old) && anonymous(modern)
                    && d.before() != null && d.after() != null && (flags(d.before()) ^ flags(d.after())) == ClassFile.ACC_FINAL
                    && (flags(d.before()) & ClassFile.ACC_FINAL) != 0) {
                category = "javac-version: anonymous final flags";
                evidence.add("anonymous-final-flag\t" + key + "\t" + property + ": " + d.before() + " -> " + d.after()
                        + "; both InnerClasses entries have no inner name");
            } else if (key.startsWith("class ") && property.equals("inner-flags") && old != null && modern != null
                    && anonymous(old) && anonymous(modern) && d.before() != null && d.after() != null
                    && (flags(d.before()) ^ flags(d.after())) == ClassFile.ACC_STATIC
                    && (flags(d.before()) & ClassFile.ACC_STATIC) != 0 && captureShape(old).equals(captureShape(modern))) {
                category = "javac-version: anonymous static inner flags";
                evidence.add("anonymous-static-inner-flag\t" + key + "\t" + d.before() + " -> " + d.after()
                        + "; no inner name on either side; identical fields/constructor descriptors=" + captureShape(old));
            } else for (var site : sites) {
                if (!site.owner.equals(path)) continue;
                if (site.kind.equals("supertype") && key.startsWith("class ") && (property.equals("interfaces") || property.equals("signature"))) category = ERASURE;
                if (site.kind.equals("projection") && key.startsWith("class ") && property.equals("signature")) category = ERASURE;
                if (site.kind.equals("member") && key.startsWith("method ") && key.split(" ")[2].equals(site.name)) category = ERASURE;
            }
            counts.merge(category, 1, Integer::sum); classified.add(category + "\t" + d.line());
        }
        Files.write(output.resolve("classified.tsv"), classified);
        Files.write(output.resolve("evidence.tsv"), evidence);
        var versions = new ArrayList<String>();
        for (var entry : oldClasses.entrySet()) if (newClasses.containsKey(entry.getKey())) {
            var c = newClasses.get(entry.getKey());
            if (!version(entry.getValue()).equals(version(c))) versions.add(entry.getKey() + "\t" + version(entry.getValue()) + "\t" + version(c));
        }
        Files.write(output.resolve("class-versions.tsv"), versions);
        Files.write(output.resolve("counts.tsv"), counts.entrySet().stream().map(e -> e.getKey() + "\t" + e.getValue()).toList());
        erasures(output.resolve("java-visible-erasures.md"), sites, before, after);
        ClassMatchAudit.main(new String[]{args[0], args[1], output.resolve("class-matches").toString(), output.resolve("classified.tsv").toString()});
        System.out.println("Raw ABI properties: " + JarAbi.compare(before, after).size() + "; " + counts
                + "; separate matched class-version changes: " + versions.size());
    }

    private static Set<String> enumSwitchHelpers(Map<String, ClassModel> before, Map<String, ClassModel> after,
            List<String> evidence) {
        var result = new HashSet<String>();
        for (var entry : before.entrySet()) {
            var helper = entry.getValue();
            if (after.containsKey(entry.getKey()) || (helper.flags().flagsMask() & ClassFile.ACC_SYNTHETIC) == 0
                    || helper.fields().size() != 1 || helper.methods().stream().anyMatch(m -> !m.methodName().equalsString("<clinit>"))) continue;
            var field = helper.fields().getFirst();
            if (!field.fieldName().stringValue().startsWith("$SwitchMap$") || !field.fieldType().equalsString("[I")) continue;
            String encoded = field.fieldName().stringValue().substring("$SwitchMap$".length());
            var enums = before.values().stream().filter(c -> (c.flags().flagsMask() & ClassFile.ACC_ENUM) != 0
                    && c.thisClass().asInternalName().replace('/', '$').equals(encoded)).toList();
            if (enums.size() != 1) continue;
            var type = enums.getFirst(); var modernType = after.get(type.thisClass().asInternalName() + ".class");
            if (modernType == null || !captureShape(type).equals(captureShape(modernType))
                    || type.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                        .noneMatch(i -> i.innerClass().equals(type.thisClass()) && (i.flagsMask() & ClassFile.ACC_PRIVATE) != 0)) continue;
            var proofs = new ArrayList<String>(); boolean valid = true;
            for (var owner : before.entrySet()) for (var method : owner.getValue().methods()) {
                if (owner.getKey().equals(entry.getKey()) || method.code().isEmpty()
                        || method.code().get().elementStream().noneMatch(e -> e instanceof FieldInstruction access
                        && access.field().owner().asInternalName().equals(helper.thisClass().asInternalName()))) continue;
                var modern = after.get(owner.getKey());
                var replacement = modern == null ? Optional.<MethodModel>empty() : modern.methods().stream()
                        .filter(m -> m.methodName().equalsString(method.methodName().stringValue())
                                && m.methodType().equalsString(method.methodType().stringValue())).findFirst();
                if (replacement.isEmpty() || replacement.get().code().isEmpty()) { valid = false; continue; }
                var code = replacement.get().code().get();
                boolean ordinal = code.elementStream().anyMatch(e -> e instanceof InvokeInstruction call
                        && call.method().owner().asInternalName().equals(type.thisClass().asInternalName())
                        && call.method().nameAndType().name().equalsString("ordinal"));
                boolean directSwitch = code.elementStream().anyMatch(e -> e instanceof TableSwitchInstruction || e instanceof LookupSwitchInstruction);
                boolean stillMapped = code.elementStream().anyMatch(e -> e instanceof FieldInstruction access
                        && access.field().owner().asInternalName().equals(helper.thisClass().asInternalName()));
                if (!ordinal || !directSwitch || stillMapped) valid = false;
                proofs.add(member(owner.getKey(), method) + " -> direct " + type.thisClass().asInternalName() + ".ordinal + switch");
            }
            if (valid && !proofs.isEmpty()) {
                result.add(entry.getKey()); evidence.add("private-enum-switch-helper\t" + entry.getKey()
                        + "\tprivate enum fields/constructors unchanged; " + proofs);
            }
        }
        return result;
    }

    private static void erasures(Path output, List<Site> sites, Map<String, String> before, Map<String, String> after) throws Exception {
        var text = new ArrayList<String>(List.of("# Java-visible erasures", "",
                "Generated by `:jvm:auditLanguageAbi --offline` from the complete JarAbi inventories and",
                "`jvm/src/language/java-erasure-sites.tsv`. Copy its report's `java-visible-erasures.md` here.", "",
                "Java signatures are rendered from the generic Signature attribute, or the descriptor when absent.",
                "The complete attributes remain in the JarAbi report. The Ceylon-model comparison is zero.",
                "A removed redundant direct supertype remains inherited through the retained generic parent.",
                "The Ranged self-bound wildcard is a variance projection, listed separately from erasures.", ""));
        String owner = "";
        for (var site : sites.stream().sorted(Comparator.comparing(Site::owner).thenComparing(Site::name)).toList()) {
            if (!owner.equals(site.owner)) {
                owner = site.owner; text.add(""); text.add("## `" + owner.replace('/', '.').replaceFirst("\\.class$", "") + "`"); text.add("");
                text.add("| Site | Historical Java signature | New Java signature |"); text.add("| --- | --- | --- |");
            }
            text.add("| " + site.kind + " `" + site.name + "` | `" + signature(before, site) + "` | `" + signature(after, site) + "` |");
        }
        long projections = sites.stream().filter(s -> s.kind.equals("projection")).count();
        text.add(""); text.add("Total: **" + (sites.size()-projections) + " erased sites**, plus **" + projections + " variance projection**.");
        text.add("Native metadata addition: `ClassInitializerConstructor.getType` receives its missing `@TypeInfo`,");
        text.add("exported from the pinned model before erasure; javac copies it to the bridge. All existing metadata stays unchanged.");
        Files.write(output, text);
    }
    private static String signature(Map<String, String> inventory, Site site) {
        if (!site.kind.equals("member")) {
            var signature = ClassSignature.parseFrom(unquote(inventory.get("class " + site.owner + "\tsignature")));
            if (site.kind.equals("projection")) return parameter(signature.typeParameters().stream()
                    .filter(p -> p.identifier().equals(site.name)).findFirst().orElseThrow());
            return signature.superinterfaceSignatures().stream().filter(s -> s.classDesc().descriptorString()
                    .equals("L" + site.name.replace('.', '/') + ";")).map(JarAbiAudit::render).findFirst()
                    .orElseGet(() -> "inherited via " + String.join(" & ", signature.superinterfaceSignatures().stream()
                        .map(JarAbiAudit::render).toList()));
        }
        var methods = inventory.keySet().stream().filter(k -> k.startsWith("method " + site.owner + " " + site.name + " ")
                && k.endsWith("\tflags") && (flags(inventory.get(k)) & ClassFile.ACC_BRIDGE) == 0).toList();
        if (methods.size() != 1) throw new IllegalStateException("Expected one non-bridge method for " + site + ": " + methods);
        String key = methods.getFirst().replaceFirst("\\tflags$", "");
        var signature = MethodSignature.parseFrom(unquote(inventory.getOrDefault(key + "\tsignature", key.split(" ")[3])));
        String parameters = signature.typeParameters().isEmpty() ? "" : "<" + String.join(", ", signature.typeParameters().stream()
                .map(JarAbiAudit::parameter).toList()) + "> ";
        return parameters + render(signature.result()) + " " + site.name + "(" + String.join(", ", signature.arguments().stream()
                .map(JarAbiAudit::render).toList()) + ")";
    }
    private static String parameter(Signature.TypeParam parameter) {
        var bounds = new ArrayList<String>();
        parameter.classBound().map(JarAbiAudit::render).filter(b -> !b.equals("Object")).ifPresent(bounds::add);
        parameter.interfaceBounds().stream().map(JarAbiAudit::render).forEach(bounds::add);
        return parameter.identifier() + (bounds.isEmpty() ? "" : " extends " + String.join(" & ", bounds));
    }
    private static String render(Signature signature) {
        return switch (signature) {
            case Signature.BaseTypeSig primitive -> java.lang.constant.ClassDesc.ofDescriptor("" + primitive.baseType()).displayName();
            case Signature.ArrayTypeSig array -> render(array.componentSignature()) + "[]";
            case Signature.TypeVarSig variable -> variable.identifier();
            case Signature.ClassTypeSig type -> type.outerType().map(t -> render(t) + ".").orElse("")
                    + type.className().replace('/', '.').replaceFirst("^java\\.lang\\.", "")
                    + (type.typeArgs().isEmpty() ? "" : "<" + String.join(", ", type.typeArgs().stream().map(a -> {
                        if (a instanceof Signature.TypeArg.Unbounded) return "?";
                        var bound = (Signature.TypeArg.Bounded)a;
                        return switch (bound.wildcardIndicator()) {
                            case EXTENDS -> "? extends "; case SUPER -> "? super "; case NONE -> "";
                        } + render(bound.boundType());
                    }).toList()) + ">");
        };
    }
    private static String unquote(String value) { return value.startsWith("\"") ? value.substring(1, value.length()-1) : value; }
}
