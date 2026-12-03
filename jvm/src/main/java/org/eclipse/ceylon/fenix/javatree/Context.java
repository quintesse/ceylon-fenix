package org.eclipse.ceylon.fenix.javatree;

/** Compilation-local services; no dependency on javac internals. */
public final class Context {
    public static final class Key<T> {}
    private final java.util.Map<Object, Object> values = new java.util.HashMap<>();
    @SuppressWarnings("unchecked") public <T> T get(Key<T> key) { return (T) values.get(key); }
    public <T> void put(Key<T> key, T value) { values.put(key, value); }
    public <T> T get(Class<T> key) { return key.cast(values.get(key)); }
    public <T> void put(Class<T> key, T value) { values.put(key, value); }
}
