package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.unit;

import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.PlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedPlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSerializationHelpers;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSerializationHelpers.DequeBody;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSerializationHelpers.MapBody;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSerializationHelpers.View;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;

/** Bounded source projection of the Java-backed serialization collections. */
final class SerializationHelpersRuntimeProduct {
    static final String BINDINGS = "serialization-helper-bindings.tsv";
    static final List<String> SOURCES = List.of(VerifiedSerializationHelpers.MAP, VerifiedSerializationHelpers.DEQUE,
            VerifiedSerializationHelpers.BASES);
    static final String OMISSIONS = """
            Other serialization execution\tNativeMap and NativeDeque are linked. Full graph reconstruction, deserialization and the metamodel cycle remain open.
            Serialization helper identity\tSelected views and cursors preserve JVM reference identity. General Identifiable owner projection remains open.
            """;
    private static final String PACKAGE = "ceylon.language.serialization.";
    private static final String MAP = PACKAGE + "NativeMap";
    private static final String DEQUE = PACKAGE + "NativeDeque";
    private static final String BASE = "ceylon.language.impl.BaseIterable";
    private static final String BASE_ITERATOR = "ceylon.language.impl.BaseIterator";
    private static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String ITERABLE = "()Lceylon/language/Iterable;";
    private static final String ITERATOR = "()Lceylon/language/Iterator;";
    private static final String TEXT = "()Ljava/lang/String;";

    record Emission(Map<Branch, Binding> branches, Set<PlatformUse> platformUses, String bindings) {}

    private SerializationHelpersRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, Map<String, String> generated) {
        var bodies = VerifiedSerializationHelpers.verify(unit(selection, VerifiedSerializationHelpers.MAP),
                unit(selection, VerifiedSerializationHelpers.DEQUE), unit(selection, VerifiedSerializationHelpers.BASES));
        var base = bodies.base().declaration().getDeclarationModel().getName();
        generated.put(path(BASE), """
                package ceylon.language.impl;

                import ceylon.language.Iterable;
                import ceylon.language.Null;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public abstract class %1$s<Element, Absent extends Null> implements Iterable<Element, Absent>, ReifiedType {
                    protected final TypeDescriptor elementType;
                    private final TypeDescriptor absentType;

                    public %1$s(TypeDescriptor elementType, TypeDescriptor absentType) {
                        this.elementType = java.util.Objects.requireNonNull(elementType, "Element descriptor");
                        this.absentType = java.util.Objects.requireNonNull(absentType, "Absent descriptor");
                    }

                    public TypeDescriptor $getType$() { return TypeDescriptor.klass(%1$s.class, elementType, absentType); }
                }
                """.formatted(base));
        var map = bodies.map();
        generated.put(path(MAP), mapSource(map));
        var deque = bodies.deque();
        generated.put(path(DEQUE), dequeSource(deque));

        var bindings = new IdentityHashMap<Branch, Binding>();
        var ledger = new StringBuilder("kind\tsource\tline\towner\tmember\tdescriptor\tattribution\n");
        var baseSource = VerifiedSerializationHelpers.BASES;
        var mapSource = VerifiedSerializationHelpers.MAP;
        var dequeSource = VerifiedSerializationHelpers.DEQUE;
        bind(bindings, ledger, baseSource, bodies.base(), BASE, "<init>", "(" + TYPE + TYPE + ")V", "Checked BaseIterable<Element,Absent>, Absent satisfies Null");
        bind(bindings, ledger, baseSource, bodies.baseIterator(), BASE_ITERATOR, "<init>", "(" + TYPE + ")V", "Existing original BaseIterator<Element>");
        row(ledger, "reification", baseSource, 11, BASE, "$getType$", "()" + TYPE, "Base descriptor carries Element and Absent");
        bind(bindings, ledger, mapSource, map.owner(), MAP, "<init>", "(" + TYPE + TYPE + ")V", "Package-local owner with Key and Element descriptors");
        row(ledger, "reification", mapSource, 28, MAP, "$getType$", "()" + TYPE, "Original parameter order Key then Element");
        bind(bindings, ledger, mapSource, map.field(), MAP, name(map.field()), "Ljava/util/HashMap;", "Fresh Java storage");
        bind(bindings, ledger, mapSource, map.put(), MAP, name(map.put()), "(" + OBJECT + OBJECT + ")V", "Discard previous value from Java put");
        bind(bindings, ledger, mapSource, map.get(), MAP, name(map.get()), "(" + OBJECT + ")" + OBJECT, "Original key and nullable Java result");
        bind(bindings, ledger, mapSource, map.contains(), MAP, name(map.contains()), "(" + OBJECT + ")Z", "Original key; distinguish null presence");
        bind(bindings, ledger, mapSource, map.size(), MAP, getter(map.size()), "()J", "Widen Java int to Ceylon Integer");
        bind(bindings, ledger, mapSource, map.string(), MAP, getter(map.string()), TEXT, "Checked Object.string on backing map");
        for (var view : List.of(map.items(), map.keys())) {
            var name = viewName(view);
            bind(bindings, ledger, mapSource, view.getter(), MAP, getter(view.getter()), ITERABLE, "Fresh identifiable view");
            bind(bindings, ledger, mapSource, view.iterator(), MAP + "$" + name, name(view.iterator()), ITERATOR, "Acquire Java cursor when iterator() is called");
            bind(bindings, ledger, mapSource, view.next(), MAP + "$" + name + "Cursor", name(view.next()), "()" + OBJECT, "Java next or canonical Finished");
            row(ledger, "reification", mapSource, view.viewLine(), MAP + "$" + name, "$getType$", "()" + TYPE,
                    "BaseIterable<" + view.element() + ",Null>; reference identity");
            row(ledger, "reification", mapSource, view.cursorLine(), MAP + "$" + name + "Cursor", "$getType$", "()" + TYPE,
                    "BaseIterator<" + view.element() + ">; reference identity");
        }
        bind(bindings, ledger, dequeSource, deque.owner(), DEQUE, "<init>", "()V", "Package-local owner with fresh Java storage");
        bind(bindings, ledger, dequeSource, deque.field(), DEQUE, name(deque.field()), "Ljava/util/Deque;", "ArrayDeque<Anything> adhering to Deque");
        for (var push : List.of(deque.front(), deque.back()))
            bind(bindings, ledger, dequeSource, push, DEQUE, name(push), "(" + OBJECT + ")V", "Delegate to Java and preserve null rejection");
        bind(bindings, ledger, dequeSource, deque.pop(), DEQUE, name(deque.pop()), "()" + OBJECT, "Nullable poll result");
        bind(bindings, ledger, dequeSource, deque.empty(), DEQUE, getter(deque.empty()), "()Z", "Inherited Collection property through Deque receiver");
        bind(bindings, ledger, dequeSource, deque.string(), DEQUE, getter(deque.string()), TEXT, "Checked Object.string on backing deque");
        row(ledger, "language-use", mapSource, map.stringUse().getToken().getLine(), MAP, getter(map.string()), TEXT,
                "ceylon.language::Object.string via HashMap.toString()");
        row(ledger, "language-use", dequeSource, deque.stringUse().getToken().getLine(), DEQUE, getter(deque.string()), TEXT,
                "ceylon.language::Object.string via Deque.toString() with Java Object dispatch");
        for (var selected : bodies.platformUses()) {
            var use = selected.use();
            var key = use.member().key();
            row(ledger, "platform-use", selected.expression().getUnit() == deque.owner().declaration().getUnit() ? dequeSource : mapSource,
                    use.line(), key.owner(), key.name(), key.descriptor(), use.member().declaringOwner() + " @ " + use.classLocation());
        }
        return new Emission(bindings, bodies.platformUses().stream().map(SelectedPlatformUse::use).collect(Collectors.toUnmodifiableSet()),
                ledger.toString());
    }

    private static String mapSource(MapBody body) {
        var field = name(body.field());
        var owner = name(body.owner());
        return """
                package ceylon.language.serialization;

                import ceylon.language.Iterable;
                import ceylon.language.Iterator;
                import ceylon.language.Null;
                import ceylon.language.finished_;
                import ceylon.language.impl.BaseIterable;
                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                final class %1$s<Key, Element> implements ReifiedType {
                    private final TypeDescriptor keyType;
                    private final TypeDescriptor elementType;
                    private final %2$s<Key, Element> %3$s = new %2$s<>();

                    %1$s(TypeDescriptor keyType, TypeDescriptor elementType) {
                        this.keyType = java.util.Objects.requireNonNull(keyType, "Key descriptor");
                        this.elementType = java.util.Objects.requireNonNull(elementType, "Element descriptor");
                    }

                    public TypeDescriptor $getType$() { return TypeDescriptor.klass(%1$s.class, keyType, elementType); }
                    public void %4$s(Key key, Element value) { %3$s.%5$s(key, value); }
                    public Element %6$s(Key key) { return %3$s.%7$s(key); }
                    public boolean %8$s(Key key) { return %3$s.%9$s(key); }
                    public long %10$s() { return %3$s.%11$s(); }
                    public java.lang.String %12$s() { return %3$s.toString(); }
                    public Iterable<Element, Null> %13$s() { return new %14$s(elementType); }
                    public Iterable<Key, Null> %15$s() { return new %16$s(keyType); }

                %17$s
                %18$s
                }
                """.formatted(owner, body.constructor().use().member().key().owner(), field, name(body.put()), platformName(body.store()),
                name(body.get()), platformName(body.lookup()), name(body.contains()), platformName(body.containsKey()),
                getter(body.size()), platformName(body.mapSize()), getter(body.string()), getter(body.items().getter()), viewName(body.items()),
                getter(body.keys().getter()), viewName(body.keys()), viewSource(body.items(), field), viewSource(body.keys(), field));
    }

    private static String viewSource(View view, String field) {
        return """
                    private final class %1$s extends BaseIterable<%2$s, Null> {
                        private %1$s(TypeDescriptor type) { super(type, TypeDescriptor.klass(Null.class)); }

                        @Override
                        public Iterator<%2$s> %3$s() {
                            return new %1$sCursor<>(this.elementType, %4$s.%5$s().%6$s());
                        }
                    }

                    private static final class %1$sCursor<Value> extends BaseIterator<Value> {
                        private final java.util.Iterator<Value> cursor;

                        private %1$sCursor(TypeDescriptor type, java.util.Iterator<Value> cursor) {
                            super(type);
                            this.cursor = cursor;
                        }

                        @Override
                        public java.lang.Object %7$s() {
                            return cursor.%8$s() ? cursor.%9$s() : finished_.get_();
                        }
                    }
                """.formatted(viewName(view), view.element(), name(view.iterator()), field, platformName(view.collection()),
                platformName(view.open()), name(view.next()), platformName(view.hasNext()), platformName(view.pull()));
    }

    private static String dequeSource(DequeBody body) {
        return """
                package ceylon.language.serialization;

                final class %1$s {
                    private final %2$s<java.lang.Object> %3$s = new %4$s<>();

                    %1$s() {}
                    public void %5$s(java.lang.Object element) { %3$s.%6$s(element); }
                    public void %7$s(java.lang.Object element) { %3$s.%8$s(element); }
                    public java.lang.Object %9$s() { return %3$s.%10$s(); }
                    public boolean %11$s() { return %3$s.%12$s(); }
                    public java.lang.String %13$s() { return %3$s.toString(); }
                }
                """.formatted(name(body.owner()), body.addFirst().use().member().key().owner(), name(body.field()),
                body.constructor().use().member().key().owner(), name(body.front()), platformName(body.addFirst()),
                name(body.back()), platformName(body.addLast()), name(body.pop()), platformName(body.poll()),
                getter(body.empty()), platformName(body.isEmpty()), getter(body.string()));
    }

    private static String name(SelectedDeclaration declaration) { return declaration.declaration().getDeclarationModel().getName(); }
    private static String getter(SelectedDeclaration declaration) { return SourceLibrarySymbols.getter(name(declaration)); }
    private static String platformName(SelectedPlatformUse site) { return site.use().member().key().name(); }
    private static String viewName(View view) { return getter(view.getter()).substring(3); }
    private static String path(String owner) { return owner.replace('.', '/') + ".java"; }

    private static void bind(Map<Branch, Binding> bindings, StringBuilder ledger, String source, SelectedDeclaration site,
                             String owner, String member, String descriptor, String attribution) {
        bindings.put(site.branch(), new Binding(owner, member, descriptor, attribution));
        row(ledger, "declaration", source, site.branch().line(), owner, member, descriptor, attribution);
    }

    private static void row(StringBuilder ledger, String kind, String source, int line,
                            String owner, String member, String descriptor, String attribution) {
        ledger.append(kind).append('\t').append(source).append('\t').append(line).append('\t').append(owner)
                .append('\t').append(member).append('\t').append(descriptor).append('\t').append(attribution).append('\n');
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var map = loader.loadClass(MAP);
        var deque = loader.loadClass(DEQUE);
        var base = loader.loadClass(BASE);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var iterable = loader.loadClass("ceylon.language.Iterable");
        var nullType = loader.loadClass("ceylon.language.Null");
        if (Modifier.isPublic(map.getModifiers()) || Modifier.isPublic(deque.getModifiers())
                || !Modifier.isAbstract(base.getModifiers()) || !iterable.isAssignableFrom(base)
                || !List.of(base.getTypeParameters()[1].getBounds()).equals(List.of(nullType))
                || map.getDeclaredMethod("getKeys").getReturnType() != iterable
                || map.getDeclaredMethod("getItems").getReturnType() != iterable)
            throw new IllegalStateException("Unexpected selected serialization helper ABI");
        map.getDeclaredConstructor(descriptor, descriptor);
        deque.getDeclaredConstructor();
        base.getConstructor(descriptor, descriptor);
        for (var view : List.of("Items", "Keys")) {
            if (loader.loadClass(MAP + "$" + view).getSuperclass() != base
                    || loader.loadClass(MAP + "$" + view + "Cursor").getSuperclass() != loader.loadClass(BASE_ITERATOR))
                throw new IllegalStateException("Unexpected selected serialization view " + view);
        }
    }
}
