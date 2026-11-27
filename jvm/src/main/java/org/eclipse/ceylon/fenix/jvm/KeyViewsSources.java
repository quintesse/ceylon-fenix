package org.eclipse.ceylon.fenix.jvm;

final class KeyViewsSources {
    private static final String HEADER = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            """;

    static String set(String metadata, String factory) {
        return HEADER + """
                %s
                public interface Set<Element> extends Collection<Element> {
                    TypeDescriptor $setElement$();
                    @Override default boolean contains(java.lang.Object element) { return Collection.super.contains(element); }
                    @Override default Set<Element> $clone() { return set_.%s($setElement$(), this); }
                    default boolean superset(Set<?> set) {
                        var iterator = ((Iterable<?,?>) set).iterator();
                        for (java.lang.Object element; (element = iterator.next()) != finished_.get_();) {
                            if (!contains(element)) return false;
                        }
                        return true;
                    }
                    default boolean subset(Set<?> set) {
                        var iterator = ((Iterable<?,?>) this).iterator();
                        for (java.lang.Object element; (element = iterator.next()) != finished_.get_();) {
                            if (!set.contains(element)) return false;
                        }
                        return true;
                    }
                    static boolean $equals$(Set<?> self, java.lang.Object candidate) {
                        if (candidate instanceof Set<?> set && ((Collection<?>) set).getSize() == ((Collection<?>) self).getSize()) {
                            var iterator = ((Iterable<?,?>) self).iterator();
                            for (java.lang.Object element; (element = iterator.next()) != finished_.get_();) {
                                if (!set.contains(element)) return false;
                            }
                            return true;
                        }
                        return false;
                    }
                    static long $hash$(Set<?> self) {
                        long hash = 0;
                        var iterator = ((Iterable<?,?>) self).iterator();
                        for (java.lang.Object element; (element = iterator.next()) != finished_.get_();) {
                            hash += element.hashCode();
                        }
                        return hash;
                    }
                    default long getHash() { return $hash$(this); }
                }
                """.formatted(metadata, factory);
    }

    static String correspondence() {
        return HEADER + """
                final class CorrespondenceKeys<Key> implements Category<Key> {
                    private final Correspondence<Key,?> owner;
                    CorrespondenceKeys(Correspondence<Key,?> owner) { this.owner = owner; }
                    @Override public boolean contains(Key element) { return owner.defines(element); }
                    @Override public Category$impl<Key> $ceylon$language$Category$impl() { return new Category$impl<>(this); }
                    @Override public boolean containsEvery(Iterable<? extends Key,?> elements) {
                        return $ceylon$language$Category$impl().containsEvery(elements);
                    }
                    @Override public boolean containsAny(Iterable<? extends Key,?> elements) {
                        return $ceylon$language$Category$impl().containsAny(elements);
                    }
                }
                """;
    }

    static String map(String getKey, String map, String iterator, String factory) {
        return HEADER + """
                final class MapKeys<Key,Item> implements Set<Key>, ReifiedType {
                    private final Map<Key,Item> owner;
                    MapKeys(Map<Key,Item> owner) { this.owner = owner; }
                    @Override public TypeDescriptor $setElement$() { return owner.$mapKey$(); }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Set.class, $setElement$()); }
                    @Override public boolean contains(java.lang.Object key) { return owner.defines(key); }
                    @Override public long getSize() { return ((Collection<?>) owner).getSize(); }
                    @Override public boolean getEmpty() { return ((Collection<?>) owner).getEmpty(); }
                    @Override public Iterator<? extends Key> iterator() {
                        var key = $setElement$();
                        var entry = TypeDescriptor.klass(Entry.class, key, owner.$correspondenceItem$());
                        var projection = new AbstractCallable<Key>(key, set_.$one(entry), "Entry.key", (short)-1) {
                            @Override public Key $call$(java.lang.Object value) {
                                return ((Entry<? extends Key,?>) value).%s();
                            }
                        };
                        Iterable<Entry<? extends Key,? extends Item>,Null> source = owner;
                        return source.%s(key, projection).%s();
                    }
                    @Override public Set<Key> $clone() { return set_.%s($setElement$(), this); }
                    @Override public boolean equals(java.lang.Object other) { return Set.$equals$(this, other); }
                    @Override public int hashCode() { return (int) Set.$hash$(this); }
                }
                """.formatted(getKey, map, iterator, factory);
    }

    static String iterableSet(String identity, String choosing, String summarize, String keys, String iterator) {
        return HEADER + """
                final class IterableSet<Element> implements Set<Element>, ReifiedType {
                    private final TypeDescriptor element;
                    private final Map<Element,Element> elements;
                    IterableSet(TypeDescriptor element, Iterable<? extends Element,?> stream, Callable<? extends Element> choosing) {
                        this.element = element;
                        var grouping = new AbstractCallable<Element>(element, set_.$one(element), "identity", (short)-1) {
                            @Override public Element $call$(java.lang.Object argument) {
                                return identity_.%s(element, (Element) argument);
                            }
                        };
                        var optional = TypeDescriptor.union(element, TypeDescriptor.klass(Null.class));
                        var accumulating = new AbstractCallable<Element>(element, set_.$two(optional, element), "set accumulator", (short)-1) {
                            @Override public Element $call$(java.lang.Object current, java.lang.Object item) {
                                return current == null ? (Element) item : choosing.%s(current, item);
                            }
                        };
                        elements = stream.%s(element, element, element, grouping, accumulating);
                    }
                    @Override public TypeDescriptor $setElement$() { return element; }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Set.class, element); }
                    @Override public boolean contains(java.lang.Object element) { return elements.defines(element); }
                    @Override public long getSize() { return ((Collection<?>) elements).getSize(); }
                    @Override public boolean getEmpty() { return ((Collection<?>) elements).getEmpty(); }
                    @Override public Iterator<? extends Element> iterator() {
                        Iterable<Element,Null> keys = elements.%s();
                        return keys.%s();
                    }
                    @Override public Set<Element> $clone() { return this; }
                    @Override public boolean equals(java.lang.Object other) { return Set.$equals$(this, other); }
                    @Override public int hashCode() { return (int) Set.$hash$(this); }
                }
                """.formatted(identity, choosing, summarize, keys, iterator);
    }

    static String factory(String full, String omitted, String supplier) {
        return HEADER + """
                public final class set_ {
                    private set_() {}
                    public static <Element> Set<Element> %1$s(TypeDescriptor element, Iterable<? extends Element,?> stream,
                            Callable<? extends Element> choosing) {
                        return new IterableSet<>(element, stream, choosing);
                    }
                    public static <Element> Set<Element> %2$s(TypeDescriptor element, Iterable<? extends Element,?> stream) {
                        return %1$s(element, stream, %3$s(element));
                    }
                    public static <Element> Callable<Element> %3$s(TypeDescriptor element) {
                        return new AbstractCallable<Element>(element, $two(element, element), "set choosing", (short)-1) {
                            @Override public Element $call$(java.lang.Object earlier, java.lang.Object later) {
                                return (Element) earlier;
                            }
                        };
                    }
                    static TypeDescriptor $one(TypeDescriptor first) {
                        return TypeDescriptor.klass(Tuple.class, first, first, TypeDescriptor.klass(Empty.class));
                    }
                    static TypeDescriptor $two(TypeDescriptor first, TypeDescriptor second) {
                        return TypeDescriptor.klass(Tuple.class, TypeDescriptor.union(first,second), first, $one(second));
                    }
                }
                """.formatted(full, omitted, supplier);
    }

    static String identity(String member) {
        return HEADER + """
                public final class identity_ {
                    private identity_() {}
                    public static <Value> Value %s(TypeDescriptor value, Value argument) { return argument; }
                }
                """.formatted(member);
    }
}
