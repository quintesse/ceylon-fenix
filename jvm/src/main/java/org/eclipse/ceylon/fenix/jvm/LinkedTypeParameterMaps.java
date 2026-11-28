package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked caller boundary for registered declarations and their two argument map shapes. */
final class LinkedTypeParameterMaps {
    static final String PKG = "ceylon.language.meta.declaration";
    static final String METAMODEL = "org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel";
    static final Reference TYPE_PARAMETER = ref("TypeParameter");
    static final Reference NESTABLE = ref("NestableDeclaration");
    static final Reference INITIALIZER = ref("ClassWithInitializerDeclaration");
    static final Reference SEQUENTIAL = LinkedDeclarationContainers.SEQUENTIAL;
    private static final Set<String> TYPES = Set.of("TypeParameter", "GenericDeclaration", "NestableDeclaration",
            "ClassOrInterfaceDeclaration", "ClassDeclaration", "ClassWithInitializerDeclaration", "OpenType");

    private LinkedTypeParameterMaps() {}

    static Reference ref(String name) { return new Reference(PKG + "." + name); }

    static boolean standalone(String binary) {
        return binary.startsWith(PKG + ".") && TYPES.contains(binary.substring(PKG.length() + 1));
    }

    static boolean importable(Declaration model, Unit unit) {
        return model != null && TYPES.contains(model.getName()) && model(unit, model.getName()) == model;
    }

    private static Declaration model(Unit unit, String name) {
        return EntryTupleMetamodelProduct.model(unit, PKG, name);
    }

    static Class literal(Tree.ClassLiteral literal) {
        if (!(literal.getDeclaration() instanceof Class target)) return null;
        var unit = literal.getUnit();
        var name = target.getName();
        return (name.equals("Character") || name.equals("Singleton"))
                && target == unit.getLanguageModuleDeclaration(name)
                && !target.hasConstructors() && !target.hasEnumerated() && !target.isAnonymous()
                && literal.getTypeModel().isExactly(unit.getClassDeclarationType(target)) ? target : null;
    }

    private static Reference nominal(Type original, Unit unit) {
        var declaration = original.resolveAliases().getDeclaration();
        return importable(declaration, unit) ? ref(declaration.getName()) : null;
    }

    static Type sequenceElement(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() != unit.getSequentialDeclaration()) return null;
        var element = unit.getSequentialElementType(type);
        var carrier = nominal(element, unit);
        return TYPE_PARAMETER.equals(carrier) || ref("OpenType").equals(carrier) ? element : null;
    }

    static Kind carrier(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        var face = nominal(type, unit);
        if (face != null) return face;
        if (sequenceElement(type,unit) != null) return SEQUENTIAL;
        if (entry(type,unit)) return EntryTupleMetamodelProduct.ENTRY_TYPE;
        if (type.isUnion()) {
            if (type.getCaseTypes().size()==2 && type.getCaseTypes().stream()
                    .allMatch(member -> member.getDeclaration()==model(unit,"NestableDeclaration")
                            || member.getDeclaration()==model(unit,"Package")))
                return Kind.ERASED;
            var present = unit.getDefiniteType(type);
            if (type.isExactly(unit.getOptionalType(present))) {
                var item = nominal(present, unit);
                if (item != null) return new OptionalReference(item);
                if (mapItem(present,unit) != null) return new OptionalReference(mapItem(present,unit));
            }
        }
        return null;
    }

    static Reference mapItem(Type type, Unit unit) {
        if (EntryTupleMetamodelProduct.pair(type,unit)) {
            var elements = unit.getTupleElementTypes(type);
            if (elements.size() == 2 && closedAnything(elements.getFirst(),unit)
                    && elements.getLast().getDeclaration() == model(unit,"Variance")) return EntryTupleMetamodelProduct.PAIR_TYPE;
            return null;
        }
        return closedAnything(type,unit) ? EntryTupleMetamodelProduct.CLOSED_TYPE : null;
    }

    private static boolean closedAnything(Type type, Unit unit) {
        var declaration = EntryTupleMetamodelProduct.model(unit,"ceylon.language.meta.model","Type");
        var resolved = type.resolveAliases();
        return resolved.getDeclaration() == declaration && resolved.getTypeArgumentList().size() == 1
                && resolved.getTypeArgumentList().getFirst().isAnything() && resolved.getVarianceOverrides().isEmpty();
    }

    static Reference map(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        var declaration = type.getDeclaration();
        if (declaration != unit.getMapDeclaration() && declaration != unit.getCorrespondenceDeclaration()) return null;
        var args = type.getTypeArgumentList();
        if (args.size()!=2 || !type.getVarianceOverrides().isEmpty()
                || !TYPE_PARAMETER.equals(nominal(args.getFirst(),unit)) || mapItem(args.getLast(),unit) == null) return null;
        return declaration==unit.getMapDeclaration() ? LinkedMapRuntime.MAP : LinkedMapRuntime.CORRESPONDENCE;
    }

    static boolean entry(Type raw, Unit unit) {
        var type = raw.resolveAliases();
        if (type.getDeclaration()!=unit.getEntryDeclaration() || !type.getVarianceOverrides().isEmpty()) return false;
        var args = type.getTypeArgumentList();
        return args.size()==2 && TYPE_PARAMETER.equals(nominal(args.getFirst(),unit)) && mapItem(args.getLast(),unit)!=null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var mapping = map(type,unit);
        if (mapping != null) {
            var item = mapItem(type.resolveAliases().getTypeArgumentList().getLast(),unit);
            var value = item.equals(EntryTupleMetamodelProduct.CLOSED_TYPE) ? item.binding()+"<?>" : item.binding()+"<?,?,?>";
            var keyVariance = mapping == LinkedMapRuntime.CORRESPONDENCE ? "? super " : "? extends ";
            return new SourceLibrarySymbols.TypeUse(mapping.binding()+"<"+keyVariance+TYPE_PARAMETER.binding()+",? extends "+value+">",
                    mapping.binding(), type.asString(),Set.of(mapping.binding(), TYPE_PARAMETER.binding(),item.binding()));
        }
        var carrier=carrier(type,unit);
        if (carrier == Kind.ERASED) return new SourceLibrarySymbols.TypeUse("java.lang.Object","java.lang.Object",type.asString(),Set.of("java.lang.Object"));
        if (carrier instanceof OptionalReference optional) carrier=optional.element();
        if (!(carrier instanceof Reference reference)) return null;
        var element=sequenceElement(type,unit);
        if (element!=null) {
            var typeName=nominal(element,unit).binding();
            return new SourceLibrarySymbols.TypeUse(reference.binding()+"<? extends "+typeName+">",reference.binding(),type.asString(),Set.of(reference.binding(),typeName));
        }
        return new SourceLibrarySymbols.TypeUse(reference.binding(),reference.binding(),type.asString(),Set.of(reference.binding()));
    }

    static boolean widens(Kind actual, Kind expected) {
        if (!(actual instanceof Reference a) || !(expected instanceof Reference b) || !standalone(a.binding()) || !standalone(b.binding())) return false;
        if (a.equals(b)) return true;
        var ancestry=List.of(INITIALIZER, ref("ClassDeclaration"), ref("ClassOrInterfaceDeclaration"), NESTABLE);
        int from=ancestry.indexOf(a), to=ancestry.indexOf(b);
        return from>=0 && (to>from || (from<=2 && b.equals(ref("GenericDeclaration"))));
    }

    record Member(String owner,String method, int arity) {}
    static Member member(Tree.QualifiedMemberExpression site) {
        var type=site.getPrimary().getTypeModel().resolveAliases();
        if (site.getStaticMethodReference() || !(site.getMemberOperator() instanceof Tree.MemberOp)
                || !(type.getDeclaration() instanceof ClassOrInterface model)) return null;
        var declaration=site.getDeclaration();
        var name=declaration.getName();
        if (model.getMember(name,null,false)!=declaration) return null;
        var unit=site.getUnit();
        if (sequenceElement(type,unit)!=null)
            return name.equals("size") || name.equals("empty") ? new Member(SEQUENTIAL.binding(),"getSize",0) : null;
        return nominal(type,unit)==null ? null : declarationMember(site);
    }

    static Member declarationMember(Tree.QualifiedMemberExpression site) {
        var declaration = site.getDeclaration();
        var unit = site.getUnit();
        var name = declaration.getName();
        if (!(declaration.getContainer() instanceof Declaration root)) return null;
        if (root==model(unit,"Declaration") && (name.equals("name") || name.equals("qualifiedName")))
            return new Member(PKG+".Declaration",SourceLibrarySymbols.getter(name),0);
        if (root==unit.getLanguageModuleDeclaration("Annotated") && name.equals("annotated"))
            return new Member("ceylon.language.Annotated","annotated",0);
        if (root==model(unit,"GenericDeclaration"))
            return name.equals("getTypeParameterDeclaration") ? new Member(ref(root.getName()).binding(),name,1)
                    : name.equals("typeParameterDeclarations") ? new Member(ref(root.getName()).binding(),"getTypeParameterDeclarations",0) : null;
        var supported= switch (root.getName()) {
            case "TypeParameter" -> Set.of("container","variance","defaulted","defaultTypeArgument","caseTypes","satisfiedTypes");
            case "NestableDeclaration" -> Set.of("container","containingPackage","containingModule","toplevel","actual","formal","default","shared","static");
            case "ClassDeclaration" -> Set.of("anonymous","annotation","abstract","serializable","final");
            case "ClassOrInterfaceDeclaration" -> Set.of("isAlias");
            default -> Set.<String>of();
        };
        return importable(root,unit) && supported.contains(name) ? new Member(ref(root.getName()).binding(),SourceLibrarySymbols.getter(name),0) : null;
    }

    static boolean sequenceIndex(Tree.IndexExpression expression) {
        return !expression.getAssigned() && expression.getElementOrRange() instanceof Tree.Element element
                && sequenceElement(expression.getPrimary().getTypeModel(), expression.getUnit()) != null
                && element.getExpression().getTypeModel().isExactly(expression.getUnit().getIntegerType());
    }
}
