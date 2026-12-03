import ceylon.language.Callable;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import org.eclipse.ceylon.compiler.java.language.AbstractArrayIterator;
import org.eclipse.ceylon.compiler.java.language.AbstractIterator;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import reading.Reader;

public final class ObserveRuntimeIterators {
    private static void require(boolean valid, Object detail) {
        if (!valid) throw new AssertionError(detail);
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        for (var type : List.of(BaseIterator.class, Iterator.class, AbstractIterator.class,
                AbstractArrayIterator.class, TypeDescriptor.class))
            require(runtime.equals(origin(type)), type);
        require(Path.of(args[1]).toRealPath().equals(origin(Reader.class)), Reader.class);
        for (var type : List.of(AbstractIterator.class, AbstractArrayIterator.class)) {
            var parent = (ParameterizedType) type.getGenericSuperclass();
            require(parent.getRawType() == BaseIterator.class, parent);
        }

        var textType = TypeDescriptor.klass(String.class);
        var integerType = TypeDescriptor.klass(Long.class);
        var both = TypeDescriptor.union(textType, TypeDescriptor.union(integerType, textType), TypeDescriptor.NothingType);
        var reversed = TypeDescriptor.union(integerType, textType);
        require(both.equals(reversed) && both.hashCode() == reversed.hashCode(), both);
        require(TypeDescriptor.union(TypeDescriptor.NothingType, textType) == textType, textType);
        require(TypeDescriptor.union(TypeDescriptor.NothingType) == TypeDescriptor.NothingType, both);
        require(!TypeDescriptor.klass(Map.class, textType, integerType)
                .equals(TypeDescriptor.klass(Map.class, integerType, textType)), Map.class);
        var callable = TypeDescriptor.klass(Callable.class, textType, both);
        require(callable.getKlass() == Callable.class && callable.arguments().equals(List.of(textType, both)), callable);
        try {
            TypeDescriptor.klass(Callable.class, textType);
            throw new AssertionError("Callable requires both logical arguments");
        } catch (IllegalArgumentException expected) { }
        verifyUnattributedClasses(runtime);

        var end = finished_.get_();
        var exhausted = new AbstractIterator<String>(textType) {
            @Override public Object next() { return end; }
        };
        var reader = new Reader();
        require(reader.transfer(exhausted) == end && reader.transfer(exhausted) == end, exhausted);
        var expectedType = TypeDescriptor.klass(BaseIterator.class, textType);
        require(expectedType.equals(exhausted.$getType$()), exhausted.$getType$());

        var indices = new ArrayList<Integer>();
        var fault = new IllegalArgumentException("indexed failure");
        var text = new String("雪🦆");
        var cursor = new AbstractArrayIterator<String>(textType, Integer.MAX_VALUE, 3, 2) {
            private boolean retry;

            @Override protected String get(int index) {
                indices.add(index);
                if (!retry) {
                    retry = true;
                    throw fault;
                }
                return index == Integer.MAX_VALUE ? null : text;
            }
        };
        require(expectedType.equals(cursor.$getType$()) && indices.isEmpty(), indices);
        try {
            reader.transfer(cursor);
            throw new AssertionError("indexed failure was suppressed");
        } catch (IllegalArgumentException actual) {
            require(actual == fault, actual);
        }
        require(reader.transfer(cursor) == null && reader.transfer(cursor) == text, indices);
        require(reader.transfer(cursor) == text && reader.transfer(cursor) == end && reader.transfer(cursor) == end, indices);
        require(indices.equals(List.of(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE + 2, Integer.MAX_VALUE + 4)), indices);
        System.out.println("checked base iterators preserve signed positions, retries, descriptors and canonical Finished");
    }

    private static void verifyUnattributedClasses(Path runtime) throws Exception {
        byte[] foreign;
        try (var source = ObserveRuntimeIterators.class.getResourceAsStream("/ForeignGeneric.class")) {
            foreign = source.readAllBytes();
        }
        try (var archive = new ZipFile(runtime.toFile())) {
            var loader = new ClassLoader(ClassLoader.getPlatformClassLoader()) {
                @Override protected Class<?> findClass(String name) throws ClassNotFoundException {
                    if (name.equals("ForeignGeneric")) return defineClass(name, foreign, 0, foreign.length);
                    var entry = archive.getEntry(name.replace('.', '/') + ".class");
                    if (entry == null) throw new ClassNotFoundException(name);
                    try (var source = archive.getInputStream(entry)) {
                        var bytes = source.readAllBytes();
                        return defineClass(name, bytes, 0, bytes.length);
                    } catch (IOException failure) {
                        throw new ClassNotFoundException(name, failure);
                    }
                }
            };
            var descriptor = loader.loadClass(TypeDescriptor.class.getName());
            var generic = loader.loadClass("ForeignGeneric");
            var empty = Array.newInstance(descriptor, 0);
            var klass = descriptor.getMethod("klass", Class.class, empty.getClass());
            var text = klass.invoke(null, String.class, empty);
            var single = Array.newInstance(descriptor, 1);
            Array.set(single, 0, text);
            require(klass.invoke(null, generic, single) != null, generic);
            var pair = Array.newInstance(descriptor, 2);
            Array.set(pair, 0, text);
            Array.set(pair, 1, text);
            try {
                klass.invoke(null, generic, pair);
                throw new AssertionError("an unproven class supplied its own logical arity");
            } catch (InvocationTargetException failure) {
                require(failure.getCause() instanceof IllegalArgumentException, failure);
            }
        }
    }
}

@TypeParameters({ @TypeParameter("First"), @TypeParameter("Second") })
final class ForeignGeneric<T> { }
