package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Opcode;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.*;

final class CheckedMappedItemsBody {
    private static final String SOURCE = SummaryRuntimeProduct.MAP;
    private static final String MAPPED = MAP_OWNER + "$MappedItems";
    private static final String MISSING = "ceylon.language.Missing";
    private static final String MAP_JAVA = "ceylon/language/Map.java";
    private static final String ENTRY = "Lceylon/language/Entry;";
    private static final String SET = "Lceylon/language/Set;";
    private static final String LOOKUP_ARGS = "(" + OBJECT + ")";
    private static final String DEFAULT_ARGS = "(" + TYPE + OBJECT + OBJECT + ")";
    private static final Slot GET_DEFAULT = new Slot(MAP_OWNER, "getOrDefault", DEFAULT_ARGS + OBJECT);
    private static final Slot LOOKUP = new Slot(MAP_OWNER, "$mappedLookup$", LOOKUP_ARGS + OBJECT);
    static final Slot MAP_ITEMS = new Slot(MAP_OWNER, "mapItems", "(" + TYPE + CALLABLE + ")" + MAP);
    private static final Slot KEY_TEST = new Slot("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel",
            "isRegisteredMapKey", "(" + OBJECT + TYPE + ")Z");
    private static final String META_TYPE = "Lceylon/language/meta/model/Type;";
    private static final String CHECKED_TYPE = "Lorg/eclipse/ceylon/model/typechecker/model/Type;";
    private static final Slot CONSTRUCT = new Slot(MAPPED, "<init>", "(" + MAP + TYPE + CALLABLE + ")V");

    private final CheckedRuntimeAllocation allocation;
    private final Trace trace;

    CheckedMappedItemsBody(CheckedRuntimeAllocation allocation, TypeDeclaration map, Trace trace) throws IOException {
        this.allocation = allocation;
        this.trace = trace;
        requireCovariantKey(map.getUnit().getEntryDeclaration(), List.of("Key", "Item"), true);
        requireCovariantKey((TypeDeclaration) map.getUnit().getLanguageModuleDeclaration("Singleton"), List.of("Element"), true);
        requireCovariantKey((TypeDeclaration) EntryTupleMetamodelProduct.model(map.getUnit(), "ceylon.language.meta.model", "Type"),
                List.of("Target"), false);
        var directTypeTest = slot(KEY_TEST.owner(), "isRegisteredTypeKey", "(" + META_TYPE + TYPE + ")Z");
        audit(KEY_TEST, directTypeTest, Opcode.INVOKESTATIC);
        audit(directTypeTest, slot(KEY_TEST.owner(), "getModel", "(" + META_TYPE + ")" + CHECKED_TYPE), Opcode.INVOKESTATIC);
        audit(directTypeTest, slot(KEY_TEST.owner(), "getTypeDescriptorForProducedType", "(" + CHECKED_TYPE + ")" + TYPE),
                Opcode.INVOKESTATIC);
        var method = (Tree.MethodDeclaration) site(map.getDirectMember("mapItems", null, false));
        var methodBody = method.getSpecifierExpression().getExpression().getTerm();
        if (!(methodBody instanceof Tree.ObjectExpression object)) throw CheckedSummaryBody.unsupported(methodBody);
        var declarations = object.getClassBody().getStatements().stream().map(statement -> {
            if (statement instanceof Tree.Declaration declared) return declared;
            if (statement instanceof Tree.SpecifierStatement shortcut) return shortcut;
            throw CheckedSummaryBody.unsupported(statement);
        }).toList();
        if (declarations.size() != 8) throw CheckedSummaryBody.unsupported(object);
        allocation.claimAnchoredOwner(method, CheckedRuntimeAllocation.Writer.SHARED, MAPPED, MAP_JAVA);
        bind(method, MAP_ITEMS, "checked-mapped-items");
        bind(method, CONSTRUCT, "derived-mapped-items-object");
        audit(MAP_ITEMS, CONSTRUCT, Opcode.INVOKESPECIAL);
        var lookup = (Tree.MethodDeclaration) site(map.getDirectMember("lookup", null, false));
        bind(lookup, LOOKUP, "checked-missing-lookup");
        call(lookup, LOOKUP, "getOrDefault", GET_DEFAULT, Opcode.INVOKEINTERFACE);
        var missing = method.getUnit().getPackage().getDirectMember("Missing", null, false);
        var missingSyntax = (Tree.ClassDefinition) site(missing);
        if (missingSyntax.getClassBody().getStatements().size() != 1
                || !(missingSyntax.getClassBody().getStatements().getFirst() instanceof Tree.Enumerated instance)
                || !instance.getIdentifier().getText().equals("instance"))
            throw CheckedSummaryBody.unsupported(missingSyntax);
        var source = allocation.reserveDerivedSource(missing, MISSING);
        IterableTableProduct.derived(allocation, source, missingSyntax, slot(MISSING, "<init>", "()V"), "checked-missing-instance");
        allocation.define(source, """
                package ceylon.language;

                final class Missing {
                    static final Missing instance = new Missing();
                    private Missing() {}
                }
                """);

        for (var name : List.of("get", "getOrDefault")) {
            var refinement = refinement(declarations, name);
            var local = slot(MAPPED, name, (name.equals("get") ? LOOKUP_ARGS : DEFAULT_ARGS) + OBJECT);
            bind(refinement, local, "checked-mapped-refinement");
            audit(local, KEY_TEST, Opcode.INVOKESTATIC);
            call(refinement, local, "lookup", LOOKUP, Opcode.INVOKEINTERFACE);
            call(refinement, local, "mapping", slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT),
                    Opcode.INVOKEINTERFACE);
        }
        var defines = refinement(declarations, "defines");
        bind(defines, slot(MAPPED, "defines", LOOKUP_ARGS + "Z"), "checked-mapped-refinement");
        call(defines, slot(MAPPED, "defines", LOOKUP_ARGS + "Z"), "defines", slot(MAP_OWNER, "defines", LOOKUP_ARGS + "Z"),
                Opcode.INVOKEINTERFACE);
        for (var name : List.of("size", "keys")) {
            var getter = SourceLibrarySymbols.getter(name);
            var signature = name.equals("size") ? "()J" : "()" + SET;
            var refinement = refinement(declarations, name);
            var methodSlot = slot(MAPPED, getter, signature);
            bind(refinement, methodSlot, "checked-mapped-refinement");
            read(refinement, methodSlot, name, slot(MAP_OWNER, getter, signature),
                    slot(name.equals("size") ? "ceylon.language.Collection" : MAP_OWNER, getter, signature));
        }
        var clon = refinement(declarations, "clone");
        var cloneSlot = slot(MAPPED, "$clone", "()" + MAP);
        bind(clon, cloneSlot, "checked-mapped-refinement");
        call(clon, cloneSlot, "clone", slot(MAP_OWNER, "$clone", "()" + MAP), Opcode.INVOKEINTERFACE);
        call(clon, cloneSlot, "mapItems", MAP_ITEMS, Opcode.INVOKEINTERFACE);

        var iterator = refinement(declarations, "iterator");
        var iteratorSlot = slot(MAPPED, "iterator", "()" + ITERATOR);
        bind(iterator, iteratorSlot, "checked-mapped-refinement");
        var iterableMap = slot(MAP_OWNER, "map", "(" + TYPE + CALLABLE + ")" + ITERABLE);
        call(iterator, iteratorSlot, "map", iterableMap, Opcode.INVOKEINTERFACE,
                slot(OWNER, iterableMap.member(), iterableMap.descriptor()));
        call(iterator, iteratorSlot, "iterator", slot(OWNER, "iterator", "()" + ITERATOR), Opcode.INVOKEINTERFACE);
        var mapEntry = refinement(declarations, "mapEntry");
        allocation.claimAnchoredOwner(mapEntry, CheckedRuntimeAllocation.Writer.SHARED, MAPPED + "$EntryMapper", MAP_JAVA);
        var apply = slot(MAPPED + "$EntryMapper", "$call$", "(" + OBJECT + ")" + ENTRY);
        bind(mapEntry, apply, "checked-mapped-entry-callback");
        call(mapEntry, apply, "mapping", slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT),
                Opcode.INVOKEINTERFACE);
        audit(apply, slot("ceylon.language.Entry", "getKey", "()" + OBJECT), Opcode.INVOKEVIRTUAL);
        audit(apply, slot("ceylon.language.Entry", "getItem", "()" + OBJECT), Opcode.INVOKEVIRTUAL);
        audit(apply, slot("ceylon.language.Entry", "<init>", "(" + TYPE + TYPE + OBJECT + OBJECT + ")V"), Opcode.INVOKESPECIAL);
    }

    private static Slot slot(String owner, String name, String desc) { return new Slot(owner, name, desc); }

    private void requireCovariantKey(TypeDeclaration model, List<String> names, boolean finalClass) {
        var site = allocation.graph().root(model);
        var parameters = model.getTypeParameters();
        if ((finalClass ? !model.isFinal() : !(model instanceof org.eclipse.ceylon.model.typechecker.model.Interface))
                || !parameters.stream().map(Declaration::getName).toList().equals(names)
                || parameters.stream().anyMatch(parameter -> !parameter.isCovariant() || parameter.isContravariant()))
            throw new IllegalStateException(site.location() + ": unexpected applied key covariance");
    }

    private Node site(Declaration declaration) {
        return allocation.graph().sites(declaration).stream().filter(site -> site.executable())
                .findFirst().orElseThrow().syntax();
    }

    private static Node refinement(List<? extends Node> declarations, String name) {
        return declarations.stream().filter(node -> switch (node) {
            case Tree.Declaration declaration -> declaration.getDeclarationModel().getName().equals(name);
            case Tree.SpecifierStatement shorthand -> shorthand.getDeclaration().getName().equals(name);
            default -> false;
        }).findFirst().orElseThrow(() -> new IllegalStateException("Missing mapped refinement " + name));
    }

    private void bind(Node node, Slot slot, String role) {
        allocation.contribution(node, slot, role);
        allocation.requireDerived(node, slot);
        trace.row(role, SOURCE, node, slot, allocation.graph().site(node).declaration().getQualifiedNameString());
    }

    private void audit(Slot from, Slot to, Opcode opcode) {
        allocation.checkDerivedInvocation(from, to, opcode);
    }

    private void call(Node node, Slot from, String name, Slot target, Opcode opcode) {
        call(node, from, name, target, opcode, target);
    }

    private void call(Node node, Slot from, String name, Slot target, Opcode opcode, Slot provider) {
        node.visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression invocation) {
                if (invocation.getPrimary() instanceof Tree.MemberOrTypeExpression member
                        && member.getDeclaration().getName().equals(name)) {
                    allocation.contributionCall(node, invocation, member.getDeclaration(), from, target, opcode, provider);
                    trace.row("invoke", SOURCE, invocation, from, target.symbol() + target.descriptor());
                }
                super.visit(invocation);
            }
        });
        auditIfExact(from, target, provider, opcode);
    }

    private void auditIfExact(Slot from, Slot target, Slot provider, Opcode opcode) {
        if (target.equals(provider)) audit(from, target, opcode);
        else allocation.checkInheritedInvocation(from, target, provider, opcode);
    }

    private void read(Node node, Slot from, String name, Slot target, Slot provider) {
        node.visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if (member.getDeclaration() instanceof Value value && value.getName().equals(name)) {
                    allocation.contributionCall(node, member, value, from, target, Opcode.INVOKEINTERFACE, provider);
                    trace.row("read", SOURCE, member, from, target.symbol() + target.descriptor());
                }
                super.visit(member);
            }
        });
        auditIfExact(from, target, provider, Opcode.INVOKEINTERFACE);
    }

    String augment(String java) {
        return IterableViewProduct.append(java, MEMBERS);
    }

    void verify(Path classes) throws IOException {
        var models = new HashMap<String, java.lang.classfile.ClassModel>();
        for (var slot : List.of(MAP_ITEMS, LOOKUP, CONSTRUCT))
            if (CheckedOrderingRuntimeProduct.verify(classes, models, slot).code().isEmpty())
                throw new IOException("Missing original mapped Map body " + slot);
    }

    private static final String MEMBERS = """
                private java.lang.Object $mappedLookup$(java.lang.Object key) {
                    return getOrDefault(TypeDescriptor.klass(Missing.class), key, Missing.instance);
                }

                default <Result> Map<Key,Result> mapItems(TypeDescriptor result, Callable<? extends Result> mapping) {
                    return new MappedItems<>(this, result, mapping);
                }

                final class MappedItems<Key,Item,Result> implements Map<Key,Result> {
                    private final Map<Key,Item> outer;
                    private final TypeDescriptor result;
                    private final Callable<? extends Result> mapping;

                    MappedItems(Map<Key,Item> outer, TypeDescriptor result, Callable<? extends Result> mapping) {
                        this.outer = outer;
                        this.result = result;
                        this.mapping = mapping;
                    }

                    @Override public TypeDescriptor $mapKey$() { return outer.$mapKey$(); }
                    @Override public TypeDescriptor $correspondenceItem$() { return result; }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Map.class, $mapKey$(), result); }

                    @Override public boolean defines(java.lang.Object key) { return outer.defines(key); }

                    @Override public Result get(java.lang.Object key) {
                        if (!org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.isRegisteredMapKey(key, $mapKey$())) return null;
                        var item = outer.$mappedLookup$(key);
                        return item == Missing.instance ? null : mapping.$call$(key, item);
                    }

                    @Override public <Default> java.lang.Object getOrDefault(TypeDescriptor defaultType, java.lang.Object key, Default fallback) {
                        if (!org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.isRegisteredMapKey(key, $mapKey$())) return fallback;
                        var item = outer.$mappedLookup$(key);
                        return item == Missing.instance ? fallback : mapping.$call$(key, item);
                    }

                    private static final class EntryMapper<Key,Item,Result>
                            extends org.eclipse.ceylon.compiler.java.language.AbstractCallable<Entry<Key,Result>> {
                        private final TypeDescriptor key;
                        private final TypeDescriptor result;
                        private final Callable<? extends Result> mapping;

                        EntryMapper(TypeDescriptor key, TypeDescriptor item, TypeDescriptor result, Callable<? extends Result> mapping) {
                            super(TypeDescriptor.klass(Entry.class, key, result), set_.$one(TypeDescriptor.klass(Entry.class, key, item)),
                                    "mapEntry", (short) -1);
                            this.key = key;
                            this.result = result;
                            this.mapping = mapping;
                        }

                        @Override public Entry<Key,Result> $call$(java.lang.Object value) {
                            var entry = (Entry<Key,Item>) value;
                            return new Entry<>(key, result, entry.getKey(), mapping.$call$(entry.getKey(), entry.getItem()));
                        }
                    }

                    @Override public Iterator<? extends Entry<? extends Key,? extends Result>> iterator() {
                        var key = $mapKey$();
                        var mapper = new EntryMapper<Key,Item,Result>(key, outer.$correspondenceItem$(), result, mapping);
                        return outer.map(TypeDescriptor.klass(Entry.class, key, result), mapper).iterator();
                    }

                    @Override public long getSize() { return outer.getSize(); }
                    @Override public Set<Key> getKeys() { return outer.getKeys(); }
                    @Override public Map<? extends Key,? extends Result> $clone() { return outer.$clone().mapItems(result, mapping); }
                    @Override public boolean equals(java.lang.Object other) { return $mapEquals$(other); }
                    @Override public int hashCode() { return (int) getHash(); }
                }
            """;
}
