package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Links native top-level headers to the public static ABI in the selected runtime. */
final class RuntimeTopLevels {
    record Binding(String owner, String member, Kind result, List<Kind> parameters) {}

    private final Map<String, byte[]> owners;
    private final Map<String, JvmInstanceMembers> inspected = new HashMap<>();

    RuntimeTopLevels(Map<String, byte[]> owners) {
        this.owners = Map.copyOf(owners);
    }

    static boolean header(Declaration declaration) {
        return declaration instanceof TypedDeclaration && declaration.isNative() && languageMember(declaration);
    }

    private static boolean languageMember(Declaration declaration) {
        return declaration.isShared()
                && declaration.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Package pkg
                && pkg.getNameAsString().equals("ceylon.language") && pkg.getModule().isLanguageModule();
    }

    static boolean holder(String binaryName) {
        return binaryName.startsWith("ceylon.language.") && binaryName.endsWith("_") && binaryName.indexOf('$') < 0
                && binaryName.lastIndexOf('.') == "ceylon.language".length();
    }

    Binding resolve(Declaration declaration) {
        if (!header(declaration)) return null;
        var typed = (TypedDeclaration) declaration;
        var owner = typed.getQualifiedNameString().replace("::", ".") + "_";
        if (!owners.containsKey(owner)) return null;
        var parameters = new ArrayList<Kind>();
        String name;
        if (typed instanceof Function method) {
            if (!method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1) return null;
            for (var formal : method.getFirstParameterList().getParameters()) {
                var physical = carrier(formal.getType(), method.getUnit());
                if (formal.isDefaulted() || formal.isSequenced() || physical == null) return null;
                parameters.add(physical);
            }
            name = method.getName();
        } else if (typed instanceof Value value && !value.isVariable()) {
            name = "get_";
        } else return null;
        var result = carrier(typed.getType(), typed.getUnit());
        if (result == null || result == Kind.ERASED) return null;
        var descriptor = new StringBuilder("(");
        parameters.forEach(parameter -> descriptor.append(descriptor(parameter)));
        descriptor.append(")").append(descriptor(result));
        var index = inspected.computeIfAbsent(owner, key -> new JvmInstanceMembers(Map.of(key, owners.get(key))));
        return index.containsStatic(owner, name, descriptor.toString())
                ? new Binding(owner, name, result, List.copyOf(parameters)) : null;
    }

    static Reference singleton(Value value, JvmInstanceMembers members) {
        return header(value) ? singletonAccessor(value, members) : null;
    }

    Reference publishedSingleton(Value value) {
        var owner = value.getQualifiedNameString().replace("::", ".") + "_";
        if (!owners.containsKey(owner)) return null;
        var index = inspected.computeIfAbsent(owner, key -> new JvmInstanceMembers(Map.of(key, owners.get(key))));
        return singletonAccessor(value, index);
    }

    private static Reference singletonAccessor(Value value, JvmInstanceMembers members) {
        if (!languageMember(value) || value.isVariable() || value.getType() == null
                || !(value.getType().getDeclaration() instanceof ClassOrInterface object)
                || !object.isAnonymous() || object.getContainer() != value.getContainer()) return null;
        var owner = value.getQualifiedNameString().replace("::", ".") + "_";
        var descriptor = "()L" + owner.replace('.', '/') + ";";
        return members.containsStatic(owner, "get_", descriptor) ? new Reference(owner) : null;
    }

    private static Kind carrier(Type type, Unit unit) {
        if (type == null) return null;
        if (type.isExactly(unit.getIntegerType())) return Kind.INTEGER;
        if (type.isExactly(unit.getFloatType())) return Kind.FLOAT;
        if (type.isExactly(unit.getBooleanType())) return Kind.BOOLEAN;
        if (type.isExactly(unit.getCharacterType())) return Kind.CHARACTER;
        if (type.isExactly(unit.getByteType())) return Kind.BYTE;
        if (type.isExactly(unit.getStringType())) return Kind.STRING;
        return type.isExactly(unit.getAnythingType()) || type.isExactly(unit.getObjectType())
                || type.isExactly(unit.getIdentifiableType()) ? Kind.ERASED : null;
    }

    private static String descriptor(Kind kind) {
        if (kind == Kind.INTEGER) return "J";
        if (kind == Kind.FLOAT) return "D";
        if (kind == Kind.CHARACTER) return "I";
        if (kind == Kind.BYTE) return "B";
        if (kind == Kind.BOOLEAN) return "Z";
        return kind == Kind.STRING ? "Ljava/lang/String;" : "Ljava/lang/Object;";
    }
}
