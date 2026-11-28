package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** The direct checked caller shapes for open registered declarations. */
final class LinkedOpenNominal {
    private static final Set<String> OWNERS = Set.of("TypedDeclaration", "OpenType", "OpenClassOrInterfaceType",
            "OpenClassType", "OpenInterfaceType", "OpenTypeVariable");
    static final Reference OPEN = LinkedTypeParameterMaps.ref("OpenType");
    private static final Reference COMMON = LinkedTypeParameterMaps.ref("OpenClassOrInterfaceType");
    private static final Reference CLASS = LinkedTypeParameterMaps.ref("OpenClassType");
    private static final Reference INTERFACE = LinkedTypeParameterMaps.ref("OpenInterfaceType");
    private static final Reference VARIABLE = LinkedTypeParameterMaps.ref("OpenTypeVariable");
    private static final Reference TYPED = LinkedTypeParameterMaps.ref("TypedDeclaration");
    private static final Reference VARIANCE = LinkedTypeParameterMaps.ref("Variance");
    static final Reference SEQUENTIAL = LinkedTypeParameterMaps.SEQUENTIAL;
    static final Reference PAIR = EntryTupleMetamodelProduct.PAIR_TYPE;

    private LinkedOpenNominal() {}

    static boolean standalone(String binary) {
        var prefix = LinkedTypeParameterMaps.PKG + ".";
        return binary.startsWith(prefix) && OWNERS.contains(binary.substring(prefix.length()));
    }

    private static Declaration model(Unit unit, String name) {
        return EntryTupleMetamodelProduct.model(unit, LinkedTypeParameterMaps.PKG, name);
    }

    static boolean importable(Declaration declaration, Unit unit) {
        return declaration != null && (OWNERS.contains(declaration.getName()) || declaration.getName().equals("OpenTypeArgument"))
                && declaration == model(unit, declaration.getName());
    }

    private static Reference nominal(Type raw, Unit unit) {
        var owner = raw.resolveAliases().getDeclaration();
        return importable(owner, unit) && OWNERS.contains(owner.getName()) ? LinkedTypeParameterMaps.ref(owner.getName()) : null;
    }

    static boolean pair(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getTupleDeclaration()) return false;
        var args = unit.getTupleElementTypes(type);
        return args.size() == 2 && OPEN.equals(nominal(args.getFirst(), unit))
                && args.getLast().getDeclaration() == model(unit, "Variance")
                && type.isExactly(unit.getTupleType(args, null, -1));
    }

    private static Reference item(Type raw, Unit unit) {
        var kind = nominal(raw, unit);
        return OPEN.equals(kind) || INTERFACE.equals(kind) ? kind : pair(raw, unit) ? PAIR : null;
    }

    private static Reference sequenceItem(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getSequentialDeclaration() ? item(unit.getSequentialElementType(type), unit) : null;
    }

    private static Reference mapItem(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getMapDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var args = type.getTypeArgumentList();
        if (args.size() != 2 || args.getFirst().getDeclaration() != model(unit, "TypeParameter")) return null;
        var value = item(args.getLast(), unit);
        return INTERFACE.equals(value) ? null : value;
    }

    static Kind carrier(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        var owner = nominal(type, unit);
        if (owner != null) return owner;
        if (sequenceItem(type, unit) != null) return SEQUENTIAL;
        if (mapItem(type, unit) != null) return LinkedMapRuntime.MAP;
        if (pair(type, unit)) return PAIR;
        if (type.isUnion()) {
            var present = unit.getDefiniteType(type);
            if (!type.isExactly(unit.getOptionalType(present))) return null;
            var narrowed = nominal(present, unit);
            if (narrowed != null) return new OptionalReference(narrowed);
            if (pair(present, unit)) return new OptionalReference(PAIR);
            if (present.getDeclaration() == model(unit, "Variance")) return new OptionalReference(VARIANCE);
        }
        return null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        var carrier = carrier(raw, unit);
        if (carrier instanceof OptionalReference optional) carrier = optional.element();
        if (!(carrier instanceof Reference reference)) return null;
        var binary = reference.binding();
        var java = binary;
        if (reference.equals(SEQUENTIAL)) java += "<? extends " + javaItem(sequenceItem(raw, unit)) + ">";
        if (reference.equals(LinkedMapRuntime.MAP))
            java += "<? extends " + LinkedTypeParameterMaps.TYPE_PARAMETER.binding() + ",? extends " + javaItem(mapItem(raw, unit)) + ">";
        if (reference.equals(PAIR)) java += "<?,?,?>";
        return new SourceLibrarySymbols.TypeUse(java, binary, raw.asString(), Set.of(binary));
    }

    private static String javaItem(Reference item) {
        return item.equals(PAIR) ? "ceylon.language.Sequence<? extends java.lang.Object>" : item.binding();
    }

    static boolean openView(Kind kind) {
        return kind instanceof Reference reference && List.of(OPEN, COMMON, CLASS, INTERFACE, VARIABLE).contains(reference);
    }

    static boolean widens(Kind actual, Kind expected) {
        if (!(actual instanceof Reference from) || !(expected instanceof Reference to)) return false;
        if (OPEN.equals(to)) return List.of(COMMON, CLASS, INTERFACE, VARIABLE).contains(from);
        if (COMMON.equals(to)) return CLASS.equals(from) || INTERFACE.equals(from);
        if (TYPED.equals(to)) return List.of(LinkedTypeParameterMaps.NESTABLE, LinkedTypeParameterMaps.INITIALIZER,
                LinkedTypeParameterMaps.ref("ClassDeclaration"), LinkedTypeParameterMaps.ref("ClassOrInterfaceDeclaration"),
                LinkedTypeParameterMaps.ref("InterfaceDeclaration")).contains(from);
        return false;
    }

    static Reference test(Type input, Type tested, Unit unit) {
        var resolved = input.resolveAliases();
        var definite = resolved.isUnion() ? unit.getDefiniteType(resolved) : resolved;
        boolean optional = resolved.isUnion() && resolved.isExactly(unit.getOptionalType(definite));
        var source = nominal(optional ? definite : resolved, unit);
        var target = nominal(tested, unit);
        return source != null && target != null && (widens(target, source) || optional && source.equals(target))
                ? target : null;
    }

    static boolean equality(Tree.BinaryOperatorExpression site) {
        var unit = site.getUnit();
        var left = nominal(site.getLeftTerm().getTypeModel(), unit);
        var right = nominal(site.getRightTerm().getTypeModel(), unit);
        return left != null && right != null && !left.equals(TYPED) && !right.equals(TYPED);
    }

    static boolean index(Tree.IndexExpression site) {
        if (site.getAssigned() || !(site.getElementOrRange() instanceof Tree.Element element)) return false;
        var unit = site.getUnit();
        var input = site.getPrimary().getTypeModel();
        var key = element.getExpression().getTypeModel();
        return key.isExactly(unit.getIntegerType()) && (sequenceItem(input, unit) != null || pair(input, unit))
                || mapItem(input, unit) != null && key.getDeclaration() == model(unit, "TypeParameter");
    }

    static boolean indexedMap(Tree.IndexExpression site) {
        return mapItem(site.getPrimary().getTypeModel(), site.getUnit()) != null;
    }

    static LinkedTypeParameterMaps.Member member(Tree.QualifiedMemberExpression site) {
        if (site.getStaticMethodReference() || !(site.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var unit = site.getUnit();
        var type = site.getPrimary().getTypeModel().resolveAliases();
        var declaration = site.getDeclaration();
        if (!(declaration.getContainer() instanceof Declaration root)
                || type.getDeclaration().getMember(declaration.getName(), null, false) != declaration) return null;
        var name = declaration.getName();
        if (root == model(unit, "TypedDeclaration") && name.equals("openType"))
            return new LinkedTypeParameterMaps.Member(TYPED.binding(), "getOpenType", 0);
        var source = nominal(type, unit);
        if (source != null && !source.equals(TYPED)) {
            if (root == unit.getObjectDeclaration() && name.equals("string"))
                return new LinkedTypeParameterMaps.Member(OPEN.binding(), "toString", 0);
            if (root == unit.getObjectDeclaration() && name.equals("hash"))
                return new LinkedTypeParameterMaps.Member(OPEN.binding(), "hashCode", 0);
            if (importable(root, unit) && (name.equals("declaration") || FORMALS.contains(name)))
                return new LinkedTypeParameterMaps.Member(LinkedTypeParameterMaps.ref(root.getName()).binding(), SourceLibrarySymbols.getter(name), 0);
        }
        if (sequenceItem(type, unit) != null && (name.equals("size") || name.equals("empty")))
            return new LinkedTypeParameterMaps.Member(SEQUENTIAL.binding(), "getSize", 0);
        if (mapItem(type, unit) != null && (root == unit.getCorrespondenceDeclaration() || root == unit.getMapDeclaration())
                && (name.equals("get") || name.equals("defines")))
            return new LinkedTypeParameterMaps.Member(LinkedMapRuntime.CORRESPONDENCE.binding(), name, 1);
        return null;
    }

    private static final Set<String> FORMALS = Set.of("extendedType", "satisfiedTypes", "typeArguments", "typeArgumentList",
            "typeArgumentWithVariances", "typeArgumentWithVarianceList");
}
