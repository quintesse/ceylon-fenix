package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Exact checked caller shapes for the registered Iterator<Nothing> application. */
final class LinkedAppliedInterface {
    private static final String MODEL = "ceylon.language.meta.model";
    private static final String DECL = "ceylon.language.meta.declaration";
    static final Reference APPLIED = new Reference(MODEL + ".Interface");
    static final Reference DECLARATION = new Reference(DECL + ".InterfaceDeclaration");
    private static final Reference BASE_DECLARATION = new Reference(DECL + ".Declaration");
    static final Reference CURSOR = new Reference(LanguageRuntime.ITERATOR);
    private static final Set<String> FACES = Set.of("Interface", "InterfaceModel", "ClassOrInterface", "Model", "Declared");
    private static final Set<String> TYPE_METHODS = Set.of("typeOf", "exactly", "supertypeOf", "subtypeOf", "union", "intersection");
    private static final List<String> API = List.of(APPLIED.binding(), MODEL + ".InterfaceModel", MODEL + ".ClassOrInterface",
            MODEL + ".Model", MODEL + ".Declared");

    private LinkedAppliedInterface() {}

    static boolean standalone(String binding) {
        return API.contains(binding) || DECLARATION.binding().equals(binding) || LinkedMapItems.GENERIC.binding().equals(binding);
    }

    private static boolean is(Declaration declaration, Unit unit, String pkg, String name) {
        return declaration != null && declaration == EntryTupleMetamodelProduct.model(unit, pkg, name);
    }

    static boolean importable(Declaration declaration, Unit unit) {
        return declaration != null && ((FACES.contains(declaration.getName()) && is(declaration, unit, MODEL, declaration.getName()))
                || is(declaration, unit, DECL, "InterfaceDeclaration") || is(declaration, unit, DECL, "Declaration"));
    }

    static boolean iterator(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        return type.getDeclaration() == unit.getIteratorDeclaration() && type.getTypeArgumentList().size() == 1
                && type.getTypeArgumentList().getFirst().isNothing() && type.getVarianceOverrides().isEmpty();
    }

    static Reference face(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        var declaration = type.getDeclaration();
        if (is(declaration, unit, DECL, "InterfaceDeclaration")) return DECLARATION;
        var name = declaration.getName();
        if (name == null || !FACES.contains(name) || !is(declaration, unit, MODEL, name)) return null;
        var arguments = type.getTypeArgumentList();
        if (!arguments.isEmpty() && (arguments.size() != 1
                || !(arguments.getFirst().isAnything() || iterator(arguments.getFirst(), unit))
                || !type.getVarianceOverrides().isEmpty())) return null;
        return new Reference(MODEL + "." + name);
    }

    static boolean closedType(Type raw, Unit unit) {
        if (raw == null) return false;
        var type = raw.resolveAliases();
        return is(type.getDeclaration(), unit, MODEL, "Type") && type.getTypeArgumentList().size() == 1
                && type.getVarianceOverrides().isEmpty()
                && iterator(type.getTypeArgumentList().getFirst(), unit);
    }

    static Kind carrier(Type type, Unit unit) {
        if (closedType(type, unit)) return EntryTupleMetamodelProduct.CLOSED_TYPE;
        if (is(type.resolveAliases().getDeclaration(), unit, DECL, "Declaration")) return BASE_DECLARATION;
        var face = face(type, unit);
        if (face != null) return face;
        var raw = type.resolveAliases();
        if (raw.isUnion() && raw.getCaseTypes().size() == 3 && raw.getCaseTypes().stream().allMatch(arm ->
                arm.isNull() || is(arm.getDeclaration(), unit, MODEL, "Type") || is(arm.getDeclaration(), unit, DECL, "Package")))
            return Kind.ERASED;
        return null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        var kind = carrier(raw, unit);
        if (kind == Kind.ERASED) return new SourceLibrarySymbols.TypeUse("java.lang.Object", "java.lang.Object", raw.asString(), Set.of("java.lang.Object"));
        if (!(kind instanceof Reference reference)) return null;
        var binary = reference.binding();
        var java = switch (binary) {
            case MODEL + ".Type", MODEL + ".Interface", MODEL + ".InterfaceModel", MODEL + ".ClassOrInterface" -> binary + "<?>";
            default -> binary;
        };
        return new SourceLibrarySymbols.TypeUse(java, binary, raw.asString(), Set.of(binary));
    }

    static boolean widens(Kind from, Kind to) {
        if (!(from instanceof Reference a) || !(to instanceof Reference b)) return false;
        int first = API.indexOf(a.binding());
        int second = API.indexOf(b.binding());
        if (first >= 0 && second > first) return true;
        if (first >= 0 && first < 3 && (b.equals(EntryTupleMetamodelProduct.CLOSED_TYPE) || b.equals(LinkedMapItems.GENERIC))) return true;
        return a.equals(DECLARATION) && Set.of(DECL + ".ClassOrInterfaceDeclaration", DECL + ".NestableDeclaration",
                DECL + ".GenericDeclaration", DECL + ".Declaration").contains(b.binding());
    }

    static boolean emptyIterator(Tree.BaseMemberExpression member) {
        return member.getDeclaration() == member.getUnit().getLanguageModuleDeclaration("emptyIterator");
    }

    static boolean interfaceLiteral(Tree.InterfaceLiteral literal) {
        return literal.getDeclaration() == literal.getUnit().getIteratorDeclaration();
    }

    static boolean interfaceTest(Type tested, Unit unit) {
        return APPLIED.equals(face(tested, unit)) && !tested.getTypeArgumentList().isEmpty()
                && iterator(tested.getTypeArgumentList().getFirst(), unit);
    }

    static LinkedTypeParameterMaps.Member member(Tree.QualifiedMemberExpression site) {
        if (site.getStaticMethodReference() || !(site.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var receiver = site.getPrimary().getTypeModel().resolveAliases();
        var source = site.getUnit();
        var declaration = site.getDeclaration();
        var name = declaration.getName();
        if (receiver.getDeclaration().getMember(name, null, false) != declaration) return null;
        var face = face(receiver, source);
        if (declaration.getContainer() == EntryTupleMetamodelProduct.model(source, MODEL, "Generic")
                && ((face != null && API.indexOf(face.binding()) >= 0 && API.indexOf(face.binding()) < 3)
                    || receiver.getDeclaration() == declaration.getContainer()))
            return new LinkedTypeParameterMaps.Member(LinkedMapItems.GENERIC.binding(), SourceLibrarySymbols.getter(name), 0);
        if (DECLARATION.equals(face)) return LinkedTypeParameterMaps.declarationMember(site);
        if (face == null) return null;
        if (name.equals("declaration") || name.equals("container"))
            return new LinkedTypeParameterMaps.Member(face.binding(), SourceLibrarySymbols.getter(name), 0);
        return null;
    }

    static boolean typeMethod(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        var declaration = member.getDeclaration();
        if (declaration == null || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !TYPE_METHODS.contains(declaration.getName())
                || declaration.getContainer() != EntryTupleMetamodelProduct.model(unit, MODEL, "Type")) return false;
        var type = member.getPrimary().getTypeModel().resolveAliases();
        var applied = type.getSupertype((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) declaration.getContainer());
        var face = face(type, unit);
        var argument = applied == null ? null : applied.getTypeArgumentList().getFirst();
        return argument != null && (iterator(argument, unit) || argument.isAnything() || argument.isNothing())
                && (face == null || API.indexOf(face.binding()) >= 0 && API.indexOf(face.binding()) < 3);
    }
}
