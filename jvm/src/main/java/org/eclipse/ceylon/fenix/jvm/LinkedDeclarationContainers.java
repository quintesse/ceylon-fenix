package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Public references from a registered declaration graph. */
final class LinkedDeclarationContainers {
    private static final String DECLARATIONS = "ceylon.language.meta.declaration.";
    static final Reference MODULES = new Reference("ceylon.language.meta.modules_");
    static final Reference MODULE = new Reference(DECLARATIONS + "Module");
    static final Reference PACKAGE = new Reference(DECLARATIONS + "Package");
    static final Reference IMPORT = new Reference(DECLARATIONS + "Import");
    static final Reference SEQUENTIAL = new Reference("ceylon.language.Sequential");
    private static final String TEXT = "Ljava/lang/String;";
    private static final String BOOLEAN = "Z";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final Map<String, Reference> DECLARED = Map.of(
            "ceylon.language.meta.declaration::Module", MODULE,
            "ceylon.language.meta.declaration::Package", PACKAGE,
            "ceylon.language.meta.declaration::Import", IMPORT);

    enum Member {
        LIST(MODULES, "getList", null, SEQUENTIAL),
        FIND(MODULES, "find", TEXT.repeat(2), MODULE),
        DEFAULT(MODULES, "getDefault", null, MODULE),
        NAME(ref("Declaration"), "getName", null, TEXT),
        QUALIFIED_NAME(ref("Declaration"), "getQualifiedName", null, TEXT),
        IMPORT_NAME(IMPORT, "getName", null, TEXT),
        VERSION(MODULE, "getVersion", null, TEXT),
        IMPORT_VERSION(IMPORT, "getVersion", null, TEXT),
        MEMBERS(MODULE, "getMembers", null, SEQUENTIAL),
        DEPENDENCIES(MODULE, "getDependencies", null, SEQUENTIAL),
        DIRECT(MODULE, "findPackage", TEXT, PACKAGE),
        IMPORTED(MODULE, "findImportedPackage", TEXT, PACKAGE),
        PACKAGE_CONTAINER(PACKAGE, "getContainer", null, MODULE),
        IMPORT_CONTAINER(IMPORT, "getContainer", null, MODULE),
        PACKAGE_SHARED(PACKAGE, "getShared", null, BOOLEAN),
        IMPORT_SHARED(IMPORT, "getShared", null, BOOLEAN),
        IMPORT_OPTIONAL(IMPORT, "getOptional", null, BOOLEAN),
        SIZE(SEQUENTIAL, "getSize", null, "J"),
        EMPTY(SEQUENTIAL, "getSize", null, "J"),
        ANNOTATED(new Reference("ceylon.language.Annotated"), "annotated", DESCRIPTOR, BOOLEAN),
        HASH(new Reference("ceylon.language.Identifiable"), "hashCode", null, "I"),
        EQUALS(new Reference("ceylon.language.Identifiable"), "equals", OBJECT, BOOLEAN);

        final Slot slot;

        Member(Reference owner, String name, String parameters, Reference result) {
            this(owner, name, parameters, descriptor(result));
        }

        Member(Reference owner, String name, String parameters, String result) {
            slot = new Slot(owner.binding(), name, "(" + (parameters == null ? "" : parameters) + ")" + result);
        }
    }

    static boolean standalone(String name) {
        return name.equals(MODULES.binding()) || DECLARED.values().stream().anyMatch(value -> value.binding().equals(name))
                || name.equals(DECLARATIONS + "Declaration") || name.equals("ceylon.language.Identifiable")
                || name.equals("ceylon.language.Annotated");
    }

    private static Reference ref(String name) { return new Reference(DECLARATIONS + name); }
    private static String descriptor(Reference ref) { return "L" + ref.binding().replace('.', '/') + ";"; }

    static Slot link(LanguageRuntime runtime) {
        if (!runtime.hasDeclarationContainers()) return null;
        var slot = new Slot(MODULES.binding(), "get_", "()" + descriptor(MODULES));
        var evidence = new String(runtime.checkedBindingEntry("registered-declaration-containers.tsv"), StandardCharsets.UTF_8);
        if (evidence.lines().noneMatch(row -> row.startsWith("native-counterpart\t") && row.contains("\t"
                + slot.owner() + "\t" + slot.member() + "\t" + slot.descriptor() + " ")))
            throw new IllegalStateException("Missing checked registered modules accessor");
        verify(runtime, slot, true);
        for (var member : Member.values()) verify(runtime, member.slot, false);
        return slot;
    }

    private static void verify(LanguageRuntime runtime, Slot slot, boolean isStatic) {
        var owner = ClassFile.of().parse(runtime.checkedClassEntry(slot.owner()));
        if (!owner.thisClass().asSymbol().descriptorString().equals("L" + slot.owner().replace('.', '/') + ";")
                || owner.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                        && method.methodType().equalsString(slot.descriptor()) && method.flags().has(AccessFlag.PUBLIC)
                        && method.flags().has(AccessFlag.STATIC) == isStatic))
            throw new IllegalStateException("Registered declaration container disagrees with " + slot);
    }

    static boolean importable(Declaration model, Unit unit) {
        if (model == null) return false;
        var name = model.getName();
        var pkg = model.getUnit().getPackage().getNameAsString();
        return (DECLARED.containsKey(model.getQualifiedNameString()) || model.getQualifiedNameString().equals("ceylon.language.meta::modules"))
                && EntryTupleMetamodelProduct.model(unit, pkg, name) == model;
    }

    static boolean singleton(Tree.BaseMemberExpression expression) {
        return expression.getDeclaration() == EntryTupleMetamodelProduct.model(expression.getUnit(), "ceylon.language.meta", "modules");
    }

    private static Reference exact(Type type) {
        var declaration = type.resolveAliases().getDeclaration();
        if (declaration == null) return null;
        var candidate = DECLARED.get(declaration.getQualifiedNameString());
        return candidate != null && importable(declaration, type.getDeclaration().getUnit()) ? candidate : null;
    }

    static boolean equality(Tree.BinaryOperatorExpression expression) {
        return exact(expression.getLeftTerm().getTypeModel()) != null && exact(expression.getRightTerm().getTypeModel()) != null;
    }

    static Type sequenceElement(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        var owner = type.getDeclaration();
        if (owner != unit.getSequentialDeclaration() && owner != unit.getSequenceDeclaration()) return null;
        var element = unit.getSequentialElementType(type);
        return element != null && exact(element) != null ? element : null;
    }

    static Kind carrier(Type input, Unit unit) {
        var type = input.resolveAliases();
        var value = exact(type);
        if (value != null) return value;
        if (type.isUnion() && unit.isOptionalType(type)) {
            var definite = unit.getDefiniteType(type);
            if (type.isExactly(unit.getOptionalType(definite))) {
                var face = exact(definite);
                if (face != null) return new OptionalReference(face);
            }
        }
        if (sequenceElement(type, unit) != null) return SEQUENTIAL;
        var declaration = type.getDeclaration();
        if (declaration != null && declaration.getName().equals("modules")
                && EntryTupleMetamodelProduct.model(unit, "ceylon.language.meta", "modules")
                        instanceof org.eclipse.ceylon.model.typechecker.model.Value singleton
                && singleton.getTypeDeclaration() == declaration) return MODULES;
        return null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var kind = carrier(type, unit);
        if (kind instanceof OptionalReference optional) kind = optional.element();
        if (!(kind instanceof Reference reference) || reference == MODULES) return null;
        var element = sequenceElement(type, unit);
        if (element == null)
            return new SourceLibrarySymbols.TypeUse(reference.binding(), reference.binding(), type.asString(), Set.of(reference.binding()));
        var binary = exact(element).binding();
        return new SourceLibrarySymbols.TypeUse(reference.binding() + "<? extends " + binary + ">", reference.binding(),
                type.asString(), Set.of(reference.binding(), binary));
    }

    static boolean index(Tree.IndexExpression expression) {
        if (!(expression.getElementOrRange() instanceof Tree.Element element) || expression.getAssigned()) return false;
        var unit = expression.getUnit();
        return sequenceElement(expression.getPrimary().getTypeModel(), unit) != null
                && element.getExpression().getTypeModel().isExactly(unit.getIntegerType());
    }

    static Member member(Tree.QualifiedMemberExpression access) {
        var primary = access.getPrimary();
        var type = primary.getTypeModel().resolveAliases();
        if (!(type.getDeclaration() instanceof ClassOrInterface owner) || access.getStaticMethodReference()
                || !(access.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var raw = carrier(type, access.getUnit());
        var face = primary instanceof Tree.BaseMemberExpression base && singleton(base) ? MODULES : raw;
        if (face == null || face instanceof OptionalReference) return null;
        var declaration = access.getDeclaration();
        var name = declaration.getName();
        if (owner.getMember(name, null, false) != declaration) return null;
        if (face == MODULES) return switch (name) {
            case "list" -> Member.LIST;
            case "find" -> Member.FIND;
            case "default" -> Member.DEFAULT;
            default -> null;
        };
        if (face == SEQUENTIAL) return switch (name) {
            case "size" -> Member.SIZE;
            case "empty" -> Member.EMPTY;
            default -> null;
        };
        return switch (name) {
            case "name" -> face == IMPORT ? Member.IMPORT_NAME : Member.NAME;
            case "qualifiedName" -> face == IMPORT ? null : Member.QUALIFIED_NAME;
            case "version" -> face == MODULE ? Member.VERSION : face == IMPORT ? Member.IMPORT_VERSION : null;
            case "members" -> face == MODULE ? Member.MEMBERS : null;
            case "dependencies" -> face == MODULE ? Member.DEPENDENCIES : null;
            case "findPackage" -> face == MODULE ? Member.DIRECT : null;
            case "findImportedPackage" -> face == MODULE ? Member.IMPORTED : null;
            case "container" -> face == PACKAGE ? Member.PACKAGE_CONTAINER : face == IMPORT ? Member.IMPORT_CONTAINER : null;
            case "shared" -> face == PACKAGE ? Member.PACKAGE_SHARED : face == IMPORT ? Member.IMPORT_SHARED : null;
            case "optional" -> face == IMPORT ? Member.IMPORT_OPTIONAL : null;
            case "annotated" -> Member.ANNOTATED;
            case "hash" -> Member.HASH;
            case "equals" -> Member.EQUALS;
            default -> null;
        };
    }
}
