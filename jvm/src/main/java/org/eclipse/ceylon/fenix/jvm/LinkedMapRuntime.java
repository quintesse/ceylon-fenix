package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

final class LinkedMapRuntime {
    static final Reference MAP = new Reference(InternalMapRuntimeProduct.MAP_TYPE);
    static final Reference CORRESPONDENCE = new Reference(InternalMapRuntimeProduct.CORRESPONDENCE_TYPE);
    static final Reference COLLECTION = new Reference(InternalMapRuntimeProduct.COLLECTION_TYPE);
    static final Reference ITERABLE = new Reference(LanguageRuntime.ITERABLE);
    static final Reference CURSOR = new Reference(LanguageRuntime.ITERATOR);

    enum Slot {
        GET("get", 1), DEFINES("defines", 1), DEFAULT("getOrDefault", 2), CONTAINS("contains", 1),
        ANY("definesAny", 1), EVERY("definesEvery", 1), ALL("getAll", 1),
        EMPTY("getEmpty", 0), SIZE("getSize", 0), CLONE("$clone", 0), ITERATOR("iterator", 0), KEYS("", -1);

        final String method;
        final int arity;

        Slot(String method, int arity) {
            this.method = method;
            this.arity = arity;
        }
    }

    private LinkedMapRuntime() {}

    static boolean inSignature(org.eclipse.ceylon.model.typechecker.model.Function function) {
        var unit = function.getUnit();
        return face(function.getType(), unit) != null || function.getParameterLists().stream()
                .flatMap(list -> list.getParameters().stream()).anyMatch(parameter -> face(parameter.getType(), unit) != null);
    }

    static Reference face(Type original, Unit unit) {
        var type = original.resolveAliases();
        if (!type.getVarianceOverrides().isEmpty()) return null;
        var owner = type.getDeclaration();
        var args = type.getTypeArgumentList();
        if (owner == unit.getMapDeclaration() || owner == unit.getCorrespondenceDeclaration()) {
            if (args.size() != 2 || !args.getFirst().isSubtypeOf(unit.getObjectType())
                    || box(args.getFirst(), unit) == null || box(args.getLast(), unit) == null) return null;
            return owner == unit.getMapDeclaration() ? MAP : CORRESPONDENCE;
        }
        if (owner == unit.getCollectionDeclaration() && args.size() == 1 && box(args.getFirst(), unit) != null)
            return COLLECTION;
        return null;
    }

    static Reference stream(Type original, Unit unit) {
        var type = original.resolveAliases();
        var owner = type.getDeclaration();
        if (!type.getVarianceOverrides().isEmpty()) return null;
        var args = type.getTypeArgumentList();
        if (owner == unit.getIterableDeclaration() && args.size() == 2 && args.getLast().isSubtypeOf(unit.getNullType())
                && box(args.getFirst(), unit) != null && !args.getFirst().isExactly(unit.getIntegerType())
                && !(args.getLast().isNull() && args.getFirst().isExactly(unit.getOptionalType(unit.getIntegerType()))))
            return ITERABLE;
        if (owner == unit.getIteratorDeclaration() && args.size() == 1 && EntryTupleMetamodelProduct.entry(args.getFirst(), unit))
            return CURSOR;
        return null;
    }

    static String box(Type type, Unit unit) {
        if (type.isObject() || type.isAnything()) return "java.lang.Object";
        if (type.isNothing()) return "java.lang.Void";
        if (EntryTupleMetamodelProduct.entry(type, unit)) return EntryTupleMetamodelProduct.ENTRY_TYPE.binding();
        return switch (EntryTupleMetamodelProduct.component(type, unit)) {
            case Kind kind when kind == Kind.INTEGER -> LanguageRuntime.INTEGER;
            case Kind kind when kind == Kind.CHARACTER -> LanguageRuntime.CHARACTER;
            case Kind kind when kind == Kind.STRING || kind == Kind.NULLABLE_STRING -> LanguageRuntime.STRING;
            case Kind kind when kind == Kind.NULL -> LanguageRuntime.NULL_CLASS;
            case ScalarIr.OptionalValue opt when opt.present() == Kind.INTEGER -> LanguageRuntime.INTEGER;
            case ScalarIr.OptionalValue opt when opt.present() == Kind.CHARACTER -> LanguageRuntime.CHARACTER;
            case ScalarIr.OptionalReference opt -> opt.element().binding();
            case Reference ref -> ref.binding();
            case null, default -> null;
        };
    }

    static SourceLibrarySymbols.TypeUse signature(Type type, Unit unit) {
        var carrier = face(type, unit);
        if (carrier == null) carrier = stream(type, unit);
        if (carrier == null) return null;
        var name = carrier.binding();
        var arguments = type.resolveAliases().getTypeArgumentList().stream().map(arg -> box(arg, unit)).toList();
        var references = new TreeSet<String>(arguments);
        references.add(name);
        var javaArguments = carrier == MAP || carrier == COLLECTION
                ? arguments.stream().map(argument -> "? extends " + argument).toList()
                : carrier == CORRESPONDENCE ? List.of("? super " + arguments.getFirst(), "? extends " + arguments.getLast())
                : arguments;
        var element = type.resolveAliases().getTypeArgumentList().getFirst();
        if (carrier == ITERABLE && EntryTupleMetamodelProduct.entry(element, unit)) {
            var entryArguments = element.getTypeArgumentList().stream().map(component -> box(component, unit)).toList();
            if (entryArguments.stream().anyMatch(java.util.Objects::isNull)) return null;
            references.addAll(entryArguments);
            javaArguments = List.of(arguments.getFirst() + "<" + String.join(",", entryArguments) + ">", arguments.getLast());
        }
        return new SourceLibrarySymbols.TypeUse(name + "<" + String.join(",", javaArguments) + ">", name,
                type.asString(), references);
    }

    static Reference face(Type original, Unit unit, boolean typeParameterMaps) {
        return face(original, unit, typeParameterMaps, false);
    }

    static Reference face(Type original, Unit unit, boolean typeParameterMaps, boolean iterableTables) {
        if (iterableTables && LinkedIterableTables.groupMap(original, unit)) return MAP;
        var checked = typeParameterMaps ? LinkedTypeParameterMaps.map(original, unit) : null;
        return checked != null ? checked : face(original, unit);
    }

    static Slot slot(Tree.QualifiedMemberExpression member) { return slot(member, false); }

    static Slot slot(Tree.QualifiedMemberExpression member, boolean typeParameterMaps) {
        return slot(member, typeParameterMaps, false);
    }

    static Slot slot(Tree.QualifiedMemberExpression member, boolean typeParameterMaps, boolean iterableTables) {
        var unit = member.getUnit();
        var checkedMap = typeParameterMaps ? LinkedTypeParameterMaps.map(member.getPrimary().getTypeModel(), unit) : null;
        var receiver = checkedMap == null ? face(member.getPrimary().getTypeModel(), unit, false, iterableTables) : checkedMap;
        if (receiver == null || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp))
            return null;
        var declared = member.getDeclaration();
        var name = declared.getName();
        var applied = member.getPrimary().getTypeModel().resolveAliases();
        if (applied.getDeclaration().getMember(name, null, false) != declared) return null;
        if (checkedMap != null) return switch (name) {
            case "get" -> Slot.GET;
            case "defines" -> Slot.DEFINES;
            case "size" -> receiver == MAP ? Slot.SIZE : null;
            case "empty" -> receiver == MAP ? Slot.EMPTY : null;
            default -> null;
        };
        if (name.equals("keys") && receiver != COLLECTION) return Slot.KEYS;
        if (receiver == MAP || receiver == CORRESPONDENCE) {
            switch (name) {
                case "get": return Slot.GET;
                case "defines": return Slot.DEFINES;
                case "definesAny": return Slot.ANY;
                case "definesEvery": return Slot.EVERY;
                case "getAll": return Slot.ALL;
                case "getOrDefault": return receiver == MAP ? Slot.DEFAULT : null;
                default: break;
            }
        }
        if (receiver != CORRESPONDENCE) {
            return switch (name) {
                case "contains" -> Slot.CONTAINS;
                case "empty" -> Slot.EMPTY;
                case "size" -> Slot.SIZE;
                case "clone" -> Slot.CLONE;
                case "iterator" -> Slot.ITERATOR;
                default -> null;
            };
        }
        return null;
    }

    static boolean index(Tree.IndexExpression index) { return index(index, false); }

    static boolean index(Tree.IndexExpression index, boolean typeParameterMaps) {
        return index(index, typeParameterMaps, false);
    }

    static boolean index(Tree.IndexExpression index, boolean typeParameterMaps, boolean iterableTables) {
        var face = face(index.getPrimary().getTypeModel(), index.getUnit(), typeParameterMaps, iterableTables);
        return (face == MAP || face == CORRESPONDENCE) && !index.getAssigned()
                && index.getElementOrRange() instanceof Tree.Element;
    }
}
