package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Exact caller types for registered Map.items and the closed Generic lists. */
final class LinkedMapItems {
    static final Reference GENERIC = new Reference(MapItemsRuntimeProduct.GENERIC);
    private static final Set<String> GENERIC_LISTS = Set.of("typeArgumentList", "typeArgumentWithVarianceList");

    private LinkedMapItems() {}

    static boolean importable(Declaration declaration, Unit unit) {
        return declaration != null && declaration == EntryTupleMetamodelProduct.model(unit, "ceylon.language.meta.model", "Generic");
    }

    private static String referenceItem(Type type, Unit unit) {
        var item = LinkedTypeParameterMaps.mapItem(type, unit);
        if (item == null) return null;
        return item.equals(EntryTupleMetamodelProduct.CLOSED_TYPE) ? item.binding() + "<?>"
                : "ceylon.language.Sequence<? extends java.lang.Object>";
    }

    static Reference carrier(Type type, Unit unit) {
        var resolved = type.resolveAliases();
        if (importable(resolved.getDeclaration(), unit)) return GENERIC;
        var args = resolved.getTypeArgumentList();
        if (args.size() != 1 || !resolved.getVarianceOverrides().isEmpty() || referenceItem(args.getFirst(), unit) == null)
            return null;
        if (resolved.getDeclaration() == unit.getSequentialDeclaration()) return LinkedTypeParameterMaps.SEQUENTIAL;
        if (resolved.getDeclaration() == unit.getCollectionDeclaration()) return LinkedMapRuntime.COLLECTION;
        return null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var carrier = carrier(type, unit);
        if (carrier == null) return null;
        var binary = carrier.binding();
        if (carrier == GENERIC) return new SourceLibrarySymbols.TypeUse(binary, binary, type.asString(), Set.of(binary));
        var element = type.resolveAliases().getTypeArgumentList().getFirst();
        var nominal = LinkedTypeParameterMaps.mapItem(element, unit);
        return new SourceLibrarySymbols.TypeUse(binary + "<? extends " + referenceItem(element, unit) + ">",
                binary, type.asString(), Set.of(binary, nominal.binding()));
    }

    static Type sequenceElement(Type type, Unit unit) {
        return type != null && carrier(type, unit) == LinkedTypeParameterMaps.SEQUENTIAL
                ? type.resolveAliases().getTypeArgumentList().getFirst() : null;
    }

    static Type traversalElement(Type type, Unit unit) {
        var carrier = type == null ? null : carrier(type, unit);
        return carrier == LinkedTypeParameterMaps.SEQUENTIAL || carrier == LinkedMapRuntime.COLLECTION
                ? type.resolveAliases().getTypeArgumentList().getFirst() : null;
    }

    static boolean sequenceIndex(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element element
                && sequenceElement(index.getPrimary().getTypeModel(), index.getUnit()) != null
                && element.getExpression().getTypeModel().isExactly(index.getUnit().getIntegerType());
    }

    static LinkedTypeParameterMaps.Member member(Tree.QualifiedMemberExpression site) {
        if (site.getStaticMethodReference() || !(site.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var type = site.getPrimary().getTypeModel().resolveAliases();
        var unit = site.getUnit();
        var declaration = site.getDeclaration();
        var name = declaration.getName();
        if (type.getDeclaration().getMember(name, null, false) != declaration) return null;
        var receiver = carrier(type, unit);
        if (receiver == GENERIC && GENERIC_LISTS.contains(name))
            return new LinkedTypeParameterMaps.Member(GENERIC.binding(), SourceLibrarySymbols.getter(name), 0);
        if (name.equals("items") && declaration == unit.getMapDeclaration().getDirectMember("items", null, false)
                && LinkedMapRuntime.face(type, unit, true) == LinkedMapRuntime.MAP
                && materializableItem(type.getTypeArgumentList().getLast(), unit))
            return new LinkedTypeParameterMaps.Member(LinkedMapRuntime.MAP.binding(), "getItems", 0);
        if (receiver == LinkedTypeParameterMaps.SEQUENTIAL && List.of("size", "empty").contains(name))
            return new LinkedTypeParameterMaps.Member(receiver.binding(), "getSize", 0);
        if (receiver == LinkedMapRuntime.COLLECTION)
            return switch (name) {
                case "size", "empty" -> new LinkedTypeParameterMaps.Member(receiver.binding(), "getSize", 0);
                case "clone" -> new LinkedTypeParameterMaps.Member(receiver.binding(), "$clone", 0);
                case "contains" -> new LinkedTypeParameterMaps.Member(receiver.binding(), "contains", 1);
                default -> null;
            };
        return null;
    }

    private static boolean materializableItem(Type type, Unit unit) {
        if (type.isObject() || type.isAnything() || type.isNothing() || type.isNull() || referenceItem(type, unit) != null)
            return true;
        var present = unit.getDefiniteType(type);
        return (type.isExactly(present) || type.isExactly(unit.getOptionalType(present)))
                && (present.isExactly(unit.getIntegerType()) || present.isExactly(unit.getStringType())
                    || present.isExactly(unit.getCharacterType()));
    }
}
