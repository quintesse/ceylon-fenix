import ceylon.language.Callable;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.java.language.AbstractArrayIterator;
import org.eclipse.ceylon.compiler.java.language.AbstractIterator;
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

        var textType = ceylon.language.String.$TypeDescriptor$;
        var integerType = TypeDescriptor.klass(Long.class);
        var both = TypeDescriptor.union(textType, TypeDescriptor.union(integerType, textType), TypeDescriptor.NothingType);
        var reversed = TypeDescriptor.union(integerType, textType);
        require(both.equals(reversed) && both.hashCode() == reversed.hashCode(), both);
        require(!TypeDescriptor.klass(Map.class, textType, integerType)
                .equals(TypeDescriptor.klass(Map.class, integerType, textType)), Map.class);
        var callable = (TypeDescriptor.Class) TypeDescriptor.klass(Callable.class, textType, both);
        require(callable.getKlass() == Callable.class
                && List.of(callable.getTypeArguments()).equals(List.of(textType, both)), callable);

        var end = finished_.get_();
        var exhausted = new AbstractIterator<ceylon.language.String>(textType) {
            @Override public Object next() { return end; }
        };
        var reader = new Reader();
        require(reader.transfer(exhausted) == end && reader.transfer(exhausted) == end, exhausted);
        var expectedType = TypeDescriptor.klass(BaseIterator.class, textType);
        require(expectedType.equals(exhausted.$getType$()), exhausted.$getType$());

        var indices = new ArrayList<Integer>();
        var fault = new IllegalArgumentException("indexed failure");
        var text = new String("雪🦆");
        var boxedText = new AbstractIterator<ceylon.language.String>(textType) {
            @Override public Object next() { return ceylon.language.String.instance(text); }
        };
        require(reader.transfer(boxedText) == text, "runtime String boundary");
        var cursor = new AbstractArrayIterator<ceylon.language.String>(textType, Integer.MAX_VALUE, 3, 2) {
            private boolean retry;

            @Override protected ceylon.language.String get(int index) {
                indices.add(index);
                if (!retry) {
                    retry = true;
                    throw fault;
                }
                return index == Integer.MAX_VALUE ? null : ceylon.language.String.instance(text);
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

}
