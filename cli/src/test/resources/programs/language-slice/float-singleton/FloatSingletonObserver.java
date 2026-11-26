import ceylon.language.Array;
import ceylon.language.Comparable;
import ceylon.language.Exponentiable;
import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Number;
import ceylon.language.ParseException;
import ceylon.language.Singleton;
import ceylon.language.finished_;
import consumer.ArrayConsumer;
import consumer.Builder;
import consumer.CheckedFloatCalls;
import consumer.CheckedFloatOperands;
import consumer.Consumer;
import consumer.Direct;
import consumer.DirectOperands;
import consumer.Extrema;
import consumer.FloatParser;
import consumer.FormatterInputs;
import consumer.Indexed;
import consumer.NativeAggregate;
import consumer.NativeExtrema;
import consumer.ParseResultReader;
import consumer.Operands;
import consumer.PairExtrema;
import java.io.ByteArrayOutputStream;
import java.io.ObjectStreamClass;
import java.io.PrintStream;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.metadata.ConstructorName;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;
import org.eclipse.ceylon.fenix.runtime.NumericValue;
import producer.ArrayProducer;
import producer.Nonempty;
import producer.FloatList;
import producer.ParseResults;
import producer.Producer;
import producer.SizedByLast;
import producer.Values;

public final class FloatSingletonObserver {
    public static void main(String[] args) throws Throwable {
        var runtime = Path.of(args[0]).toRealPath();
        var producer = Path.of(args[1]).toRealPath();
        var consumer = Path.of(args[2]).toRealPath();
        var application = Path.of(args[3]).toRealPath();

        for (var owner : verifyTransport(producer, consumer))
            require(origin(owner).equals(runtime) && owner.getClassLoader() == Float.class.getClassLoader(),
                    "ordinary runtime ownership");

        var registered = RegisteredProgram.register(runtime);
        try (var loader = registered.applicationLoader()) {
            var verifier = Class.forName(FloatSingletonObserver.class.getName(), true, loader);
            require(verifier.getClassLoader() == loader && origin(verifier).equals(application), "registered observer origin");
            var classes = (List<?>) verifier.getMethod("verifyTransport", Path.class, Path.class)
                    .invoke(null, application, application);
            for (var type : classes) {
                var owner = (Class<?>) type;
                require(registered.owns(owner) && origin(owner).equals(runtime), "registered runtime ownership");
            }
            require(!registered.owns(Float.class) && !registered.owns(verifier), "defining loader decides ownership");
        }
        System.out.println("independent Float Singleton transport preserves payload, descriptors and Finished");
    }

    public static List<Class<?>> verifyTransport(Path producerOrigin, Path consumerOrigin) throws Throwable {
        require(origin(Producer.class).equals(producerOrigin), "producer artifact");
        require(origin(Consumer.class).equals(consumerOrigin), "consumer artifact");
        var producer = new Producer();
        var consumer = new Consumer();

        var singleton = producer.one(-0.0);
        var first = singleton.getFirst();
        var cursor = consumer.cursor(singleton);
        var pulled = consumer.pull(cursor);
        require(first == pulled, "first and next share the original runtime Float");
        require(first.getClass() == Float.class
                && Double.doubleToRawLongBits(first.doubleValue()) == Long.MIN_VALUE
                && Double.doubleToRawLongBits(consumer.first(singleton)) == Long.MIN_VALUE, "negative zero survives");

        var element = Float.$TypeDescriptor$;
        var singletonType = singleton.$getType$();
        var cursorType = ((ReifiedType) cursor).$getType$();
        require(element.getKlass() == Float.class && first.$getType$() == element
                && singletonType.getKlass() == Singleton.class && singletonType.arguments().equals(List.of(element))
                && cursorType.getKlass() == ceylon.language.impl.BaseIterator.class && cursorType.arguments().equals(List.of(element)),
                "exact nominal Float singleton and cursor descriptors");

        var finished = finished_.get_();
        require(consumer.pull(cursor) == finished && consumer.pull(cursor) == finished, "repeated canonical Finished");
        require(consumer.recover(cursor) == -1.0, "Ceylon handles Finished before unboxing");
        var positive = producer.one(42.0);
        var recovered = (Float) consumer.pull(consumer.cursor(positive));
        var integer = Integer.instance(42);
        require(recovered == positive.getFirst() && recovered.equals(integer) && integer.equals(recovered)
               && recovered.hashCode() == integer.hashCode(), "traversed Float and Integer equality and hash");
        require(consumer.recover(consumer.cursor(positive)) == 42.5, "Ceylon unboxes and adds to traversed Float");

        verifyProtocols(producer, consumer);
        verifyCompleteFloatOwner();
        verifyCheckedCalls(producer, consumerOrigin);
        verifyStandaloneFloatStreams();
        verifySourceIterable(consumer, producerOrigin, finished);
        verifyAggregates(producer, consumer, finished);
        verifyNativeAggregates(consumer, consumerOrigin, finished);
        verifyPairExtrema(consumerOrigin);
        verifyDirectMembers(consumerOrigin);
        verifyStreamExtrema(producer, producerOrigin, consumerOrigin, finished);
        verifyNativeStreamExtrema(consumerOrigin, finished);
        verifyParseResult(producerOrigin, consumerOrigin);

        var expectedInteger = TypeDescriptor.klass(Integer.class);
        rejects(expectedInteger, first);
        rejects(element, integer);
        rejects(element, Double.valueOf(-0.0));
        rejects(element, null);
        rejects(TypeDescriptor.klass(Singleton.class, element), first);
        var parser = verifyParserInputs();
        var implementation = verifyFloatParser(consumerOrigin);
        var builder = verifyStringBuilder(consumerOrigin);
        var formatter = verifyFormatterInputs(consumerOrigin);
        var sublist = verifyFloatIndexed(producerOrigin, consumerOrigin, finished);
        var arrayCursor = verifyFloatArray(finished);
        verifyFloatArrayOperations(producerOrigin, consumerOrigin);
        var util = Class.forName("org.eclipse.ceylon.compiler.java.Util", false, Float.class.getClassLoader());
        return List.of(first.getClass(), singleton.getClass(), cursor.getClass(), finished.getClass(),
                Number.class, Exponentiable.class, Comparable.class, Iterable.class, Iterator.class, TypeDescriptor.class,
                ParseException.class, parser, implementation, ceylon.language.String.class, builder, formatter, util,
                ceylon.language.List.class, ceylon.language.List$impl.class, sublist,
                Array.class, Array.ofSize_.class, ConstructorName.class, arrayCursor);
    }

    private static Class<?> verifyFloatArray(Object finished) {
        long nanBits = 0x7ff8123456789abcL;
        var source = new double[] {-0.0, 1.5, Double.longBitsToDouble(nanBits)};
        var array = Array.instanceForFloats(source);
        require(array.toArray() == source && array.getSize() == 3 && !array.getEmpty()
                && array.$getType$().getKlass() == Array.class
                && array.$getType$().arguments().getFirst() == Float.$TypeDescriptor$, "real Float Array owner and backing");
        require(array.getFromFirst(-1) == null && array.getFromFirst(Long.MAX_VALUE) == null
                && Double.doubleToRawLongBits(array.getFromFirst(0).doubleValue()) == Long.MIN_VALUE
                && Double.doubleToRawLongBits(array.getFromFirst(2).doubleValue()) == nanBits, "boxed Float index results");
        var before = array.iterator();
        var after = array.iterator();
        require(before != after && Double.doubleToRawLongBits(((Float) before.next()).doubleValue()) == Long.MIN_VALUE
                && ((ReifiedType) before).$getType$().arguments().getFirst() == Float.$TypeDescriptor$,
                "separate descriptor-carrying Array cursors");
        var tail = array.getRest();
        var copied = new Array<>(Float.$TypeDescriptor$, array);
        source[1] = 8.5;
        require(tail.getSize() == 2 && tail.getFromFirst(0).doubleValue() == 8.5
                && ((Float) before.next()).doubleValue() == 8.5
                && Double.doubleToRawLongBits(((Float) before.next()).doubleValue()) == nanBits
                && before.next() == finished && before.next() == finished
                && Double.doubleToRawLongBits(((Float) after.next()).doubleValue()) == Long.MIN_VALUE,
                "live alias, rest, independent iteration and canonical Finished");
        require(copied.toArray() != source && copied.getFromFirst(1).doubleValue() == 1.5, "native Array-to-Array copy");

        var plain = new Array<>(Float.$TypeDescriptor$, new Values(2, false));
        require(plain.toArray() instanceof double[] && plain.getSize() == 2
                && Double.doubleToRawLongBits(plain.getFromFirst(0).doubleValue()) == Long.MIN_VALUE
                && plain.getFromFirst(1).doubleValue() == 2.75, "plain source Iterable materialization");
        var list = new FloatList(2.5, 3);
        var indexCalls = new Indexed();
        var listTail = indexCalls.tail(list);
        var listCopy = new Array<>(Float.$TypeDescriptor$, indexCalls.widen(listTail));
        require(listCopy.getSize() == 2 && listCopy.getFromFirst(0).doubleValue() == 2.5
                && listCopy.getFromFirst(1).doubleValue() == -2.0 && list.getIndexedReads() == 23
                && list.getIteratorOpens() == 0, "List constructor consumes captured tail indexes");
        try {
            new Array<>(Float.$TypeDescriptor$, list.getIterable());
            throw new AssertionError("source List constructor ignored the throwing cursor");
        } catch (ArithmeticException expected) {
            require(list.getSizeReads() == 3 && list.getIteratorOpens() == 1 && list.getIndexedReads() == 23,
                    "native List constructor reads size then opens one cursor");
        }

        float[] binary32 = {-0.0f, 2.5f};
        var javaFloats = Array.instance(binary32);
        var javaDoubles = Array.instance(source);
        require(javaFloats.toArray() == binary32 && javaFloats.iterator().next() instanceof java.lang.Float
                && java.lang.Float.floatToRawIntBits(javaFloats.getFromFirst(0)) == 0x80000000
                && javaFloats.$getType$().arguments().getFirst().equals(TypeDescriptor.klass(java.lang.Float.class))
                && javaDoubles.toArray() == source && javaDoubles.iterator().next() instanceof java.lang.Double
                && javaDoubles.$getType$().arguments().getFirst().equals(TypeDescriptor.klass(java.lang.Double.class)),
                "Java Float and Double factories retain distinct boxes and true primitive backing");
        var repeated = new Array<Float>(Float.$TypeDescriptor$, Array.ofSize_, 1L, Float.instance(-0.0));
        var empty = new Array<Float>(Float.$TypeDescriptor$, Array.ofSize_, -5L, Float.instance(1.0));
        require(Double.doubleToRawLongBits(repeated.getFromFirst(0).doubleValue()) == 0
                && empty.getEmpty() && empty.getSize() == 0 && empty.iterator().next() == finished
                && Array.instanceForFloats(null) == null && Array.instance((float[]) null) == null
                && Array.ofSize_.class.getAnnotation(ConstructorName.class).value().equals("ofSize"),
                "native named constructor, zero fill and empty factories");
        long limit = ceylon.language.runtime_.get_().getMaxArraySize();
        try {
            new Array<Float>(Float.$TypeDescriptor$, Array.ofSize_, limit + 1, Float.instance(1.0));
            throw new AssertionError("oversize Array accepted");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("array size must be no larger than " + limit), "pinned size limit");
        }
        var integer = TypeDescriptor.klass(Integer.class);
        for (var rejected : List.of(integer, TypeDescriptor.nothing(),
                TypeDescriptor.union(integer, TypeDescriptor.klass(ceylon.language.Null.class)))) {
            try {
                new Array<Integer>(rejected, () -> { throw new AssertionError("unsupported descriptor opened input"); });
                throw new AssertionError("unsupported Array descriptor accepted");
            } catch (IllegalArgumentException expected) {
                require(expected.getMessage().contains("descriptor"), "descriptor refusal at Array boundary");
            }
        }
        return before.getClass();
    }

    private static void verifyFloatArrayOperations(Path producerOrigin, Path consumerOrigin) throws Exception {
        require(origin(ArrayProducer.class).equals(producerOrigin) && origin(ArrayConsumer.class).equals(consumerOrigin),
                "independent Array producers and consumers");
        var producer = new ArrayProducer();
        var consumer = new ArrayConsumer();
        var fromStream = producer.copyArray(new Values(2, false));
        var listed = producer.listed(2.5);
        var fromTuple = producer.fromTuple(-0.0, 7.0);
        var sized = producer.sized(2, -0.0);
        require(fromStream.getClass() == Array.class && raw(consumer.read(fromStream, 0).doubleValue()) == Long.MIN_VALUE
                && consumer.indexed(listed, 0).doubleValue() == 2.5 && raw(consumer.read(listed, 1).doubleValue()) == Long.MIN_VALUE
                && raw(consumer.read(sized, 0).doubleValue()) == 0 && consumer.read(sized, Long.MAX_VALUE) == null,
                "separately compiled Array constructor and optional reads");
        require(fromTuple.getSize() == 2 && raw(consumer.read(fromTuple, 0).doubleValue()) == Long.MIN_VALUE
                && consumer.read(fromTuple, 1).doubleValue() == 7.0, "independently compiled fixed Tuple constructor");
        require(consumer.asIterable(sized) == sized && consumer.asList(sized) == sized
                && consumer.asIterable(sized).getFromFirst(1).doubleValue() == 0.0, "widening keeps the Array and List dispatch");
        var copied = producer.copyArray(consumer.asIterable(fromStream));
        consumer.write(fromStream, 0, 1.25);
        require(copied != fromStream && raw(consumer.read(copied, 0).doubleValue()) == Long.MIN_VALUE,
                "copied Array keeps independent storage");
        require(raw(consumer.assigned(sized, 1, -0.0)) == Long.MIN_VALUE
                && raw(consumer.read(sized, 1).doubleValue()) == Long.MIN_VALUE, "assignment returns the stored source value");

        double[] binary64 = {1.0, 2.0};
        Array<Float> wrapped = Array.instanceForFloats(binary64);
        consumer.write(wrapped, 0, -0.0);
        require(wrapped.toArray() == binary64 && raw(binary64[0]) == Long.MIN_VALUE, "Ceylon mutation writes aliased double storage");
        binary64[1] = -3.5;
        require(consumer.indexed(wrapped, 1).doubleValue() == -3.5, "Ceylon observes Java writes");
        Array<java.lang.Double> javaDoubles = Array.instance(binary64);
        require(javaDoubles.set(0, 8.0) == null && consumer.read(wrapped, 0).doubleValue() == 8.0,
                "typed Java Double setter shares the binary64 backing");
        float[] binary32 = {7.0f};
        Array<java.lang.Float> javaFloats = Array.instance(binary32);
        require(javaFloats.set(0, -0.0f) == null && java.lang.Float.floatToRawIntBits(binary32[0]) == 0x80000000,
                "typed Java Float setter updates binary32 backing");
        binary32[0] = 1.25f;
        require(javaFloats.getFromFirst(0) == 1.25f, "Java Float reads retain the distinct box");

        for (long index : new long[] {-1, 2}) {
            try {
                consumer.assigned(wrapped, index, 42.0);
                throw new AssertionError("out of bounds assignment returned a value");
            } catch (ceylon.language.AssertionError error) {
                var expected = index < 0 ? "array index -1 may not be negative"
                        : "array index 2 must be less than size of array 2";
                require(error.getMessage().equals(expected), "original native Array bounds message");
            }
        }
        require(binary64[0] == 8.0 && binary64[1] == -3.5, "failed assignment leaves backing untouched");
    }

    private static Class<?> verifyFloatIndexed(Path producerOrigin, Path consumerOrigin, Object finished) throws Exception {
        require(origin(FloatList.class).equals(producerOrigin) && origin(SizedByLast.class).equals(producerOrigin)
                && origin(Indexed.class).equals(consumerOrigin), "independent indexed producer and consumer artifacts");
        var calls = new Indexed();
        var list = new FloatList(1.5, 3);
        require(list.getList() == list && list.getIterable() == list && calls.widen(list) == list,
                "the public List and Iterable views preserve identity");
        require(calls.size(list) == 3 && list.getSizeReads() == 1, "direct virtual size once");
        var first = calls.byList(list, 0);
        require(Double.doubleToRawLongBits(first.doubleValue()) == Long.MIN_VALUE
                && calls.byIterable(calls.widen(list), 1).doubleValue() == 1.5 && list.getIndexedReads() == 12,
                "both exact JVM owners dispatch to the source index");
        require(calls.byList(list, -1) == null && calls.byIterable(calls.widen(list), 9) == null
                && list.getSizeReads() == 1 && list.getIteratorOpens() == 0, "virtual index misses use no size or cursor");
        var tail = calls.tail(list);
        require(tail.getSize() == 2 && list.getSizeReads() == 3 && calls.widen(tail) == tail,
                "rest reads owner size twice and captures bounds");
        var tail2 = calls.tail(tail);
        require((Object) calls.tail(tail2) == ceylon.language.empty_.get_()
                && calls.byList(tail2, 0).doubleValue() == -2.0 && calls.byList(tail, 2) == null,
                "nested live bounds and canonical empty tail");
        var a = tail.iterator();
        var b = tail.iterator();
        require(calls.byList(tail, 0).doubleValue() == 1.5 && list.change() == 1
                && ((Float) a.next()).doubleValue() == 4.5 && ((Float) b.next()).doubleValue() == 4.5
                && ((Float) a.next()).doubleValue() == -2.0 && a.next() == finished && a.next() == finished
                && calls.byIterable(calls.widen(tail), 0).doubleValue() == 4.5 && list.getIteratorOpens() == 0,
                "live tail and independent indexed cursors");
        var shrinking = new FloatList(3.0, 3);
        var captured = calls.tail(shrinking);
        var cursor = captured.iterator();
        require(shrinking.shrink() == 1 && captured.getSize() == 2 && calls.byList(captured, 0) == null,
                "tail retains bounds and observes a newly missing indexed value");
        var nl = System.lineSeparator();
        var missing = "Assertion failed" + nl + "\tviolated is Element null" + nl
                + "\t\texpression has type ceylon.language::null which is not a subtype of ceylon.language::Float";
        for (int i = 0; i < 2; i++) {
            try {
                cursor.next();
                throw new AssertionError("cursor returned a null Float");
            } catch (ceylon.language.AssertionError error) {
                require(error.getMessage().equals(missing), "original live-tail assertion: " + error.getMessage());
            }
        }
        require(shrinking.getIndexedReads() == 223 && cursor.next() == finished && cursor.next() == finished,
                "each failed Float read advances the checked cursor");
        var one = new SizedByLast(6.0);
        require(calls.size(one) == 1 && one.getLastIndexReads() == 1
                && (Object) calls.tail(one) == ceylon.language.empty_.get_() && one.getLastIndexReads() == 2,
                "checked default size and one probe on a short tail");
        try {
            list.iterator();
            throw new AssertionError("source iterator must throw");
        } catch (ArithmeticException expected) {
            require(list.getIteratorOpens() == 1, "source iterator failure proves dispatch bypass");
        }
        require(calls.byIterable(new Values(2, false), 1).doubleValue() == 2.75
                && calls.byIterable(new Values(2, false), 2) == null
                && calls.byIterable(new Values(2, false), -1) == null
                && calls.byNonempty(new Nonempty(false), 0).getStrictlyNegative(),
                "plain source Iterable default and Nothing absence");
        var opens = new int[1];
        var pulls = new int[1];
        var fault = new IllegalStateException("indexed tail");
        Iterable<Float, ceylon.language.Null> stream = () -> {
            opens[0]++;
            return () -> {
                if (++pulls[0] == 1) return null;
                throw fault;
            };
        };
        require(calls.byIterable(stream, 0) == null && opens[0] == 1 && pulls[0] == 1,
                "matched nullable element returns before the throwing tail");
        pulls[0] = 0;
        try {
            calls.byIterable(stream, -1);
            throw new AssertionError("negative iterable index skipped the original scan");
        } catch (IllegalStateException expected) {
            require(expected == fault && opens[0] == 2 && pulls[0] == 2, "negative scan preserves abrupt pull identity");
        }
        return tail.getClass();
    }

    private static Class<?> verifyFormatterInputs(Path consumerOrigin) throws Exception {
        require(origin(FormatterInputs.class).equals(consumerOrigin), "independent formatter prerequisite caller");
        var inputs = new FormatterInputs();
        var text = new String("a😀");
        require(inputs.repeat(text, 1) == text && inputs.repeat(text, 3).equals("a😀a😀a😀")
                && inputs.repeat(text, -1).isEmpty() && inputs.repeat("", Long.MAX_VALUE).isEmpty(), "native text repeat");
        var one = new String("😀");
        require(inputs.reverse(one) == one && inputs.reverse("a😀1").equals("1😀a"), "code point reversal");
        try {
            inputs.repeat("xx", 1L << 30);
            throw new AssertionError("repeat overflow ignored");
        } catch (ceylon.language.OverflowException expected) {
            require(expected.getMessage().contains("2147483648"), "native text overflow");
        }
        require(spanText(inputs.cursor(inputs.span('1', '9'))).equals("123456789")
                && spanText(inputs.cursor(inputs.span('9', '1'))).equals("987654321")
                && spanText(inputs.cursor(inputs.span(0x1f60a, 0x1f608))).equals("😊😉😈")
                && spanText(inputs.cursor(inputs.span(0, 0))).equals("\0"), "checked Character span traversal");
        try {
            inputs.span(0x10ffff, 0x10ffff);
            throw new AssertionError("span construction did not check successor");
        } catch (ceylon.language.OverflowException expected) {
            require(expected.getMessage().contains("1114112"), "original span constructor overflow");
        }
        var builder = new ceylon.language.StringBuilder().append("0.0");
        require(!inputs.digits(builder) && inputs.digits(builder.append("5")), "real span feeds builder membership");

        var owner = Class.forName("ceylon.language.formatFloat_", false, Float.class.getClassLoader());
        var exponent = owner.getDeclaredMethod("exponent", double.class);
        var scale = owner.getDeclaredMethod("scaleByPowerOfTen", double.class, long.class);
        var round = owner.getDeclaredMethod("halfEven", double.class);
        require(exponent.trySetAccessible() && scale.trySetAccessible() && round.trySetAccessible(), "private checked helpers");
        var lo = (long) exponent.invoke(null, Double.MIN_VALUE);
        var hi = (long) exponent.invoke(null, Double.MAX_VALUE);
        var low = (double) scale.invoke(null, Double.MIN_VALUE, 14 - lo);
        var high = (double) scale.invoke(null, Double.MAX_VALUE, 14 - hi);
        require(lo == -324 && hi == 308 && (double) round.invoke(null, low) == 494065645841247.0
                && (double) round.invoke(null, high) == 179769313486232.0, "min and max format scaling");
        require(Double.doubleToRawLongBits((double) scale.invoke(null, -0.0, 339L)) == Long.MIN_VALUE
                && Double.doubleToRawLongBits((double) round.invoke(null, -0.5)) == Long.MIN_VALUE
                && (double) round.invoke(null, 2.5) == 2.0 && (double) round.invoke(null, 3.5) == 4.0, "signed step and ties to even");
        long payload = 0x7ff8123456789abcL;
        require(Double.doubleToRawLongBits((double) round.invoke(null, Double.longBitsToDouble(payload))) == payload,
                "rounding preserves the native NaN payload");
        verifyPublicFormatter(inputs);
        return owner;
    }

    private static void verifyPublicFormatter(FormatterInputs inputs) {
        // Expected values adapted from the pinned language/test/numbers.ceylon input.
        checkFormatting(inputs, 1234.5678, 1, 9, '.', -1, "1234.5678");
        checkFormatting(inputs, 1234.5678, 4, 4, '.', -1, "1234.5678");
        checkFormatting(inputs, 5678.1234, 1, 9, '.', -1, "5678.1234");
        checkFormatting(inputs, 5678.1234, 4, 4, '.', -1, "5678.1234");
        checkFormatting(inputs, 1234.5678, 2, 2, '.', -1, "1234.57");
        checkFormatting(inputs, 5678.1234, 3, 3, '.', -1, "5678.123");
        checkFormatting(inputs, 1234.1234, 1, 9, '.', -1, "1234.1234");
        checkFormatting(inputs, 1234.1234, 4, 4, '.', -1, "1234.1234");
        checkFormatting(inputs, 0.1234, 1, 9, '.', -1, "0.1234");
        checkFormatting(inputs, 0.1234, 4, 4, '.', -1, "0.1234");
        checkFormatting(inputs, 1234.0, 1, 9, '.', -1, "1234.0");
        checkFormatting(inputs, 1234.0, 0, 9, '.', -1, "1234");
        checkFormatting(inputs, 1234.1234, 6, 9, '.', -1, "1234.123400");
        checkFormatting(inputs, 1234.1234, 0, 2, '.', -1, "1234.12");
        checkFormatting(inputs, 0.0001, 2, 2, '.', -1, "0.00");
        checkFormatting(inputs, 0.0001, 0, 2, '.', -1, "0");
        checkFormatting(inputs, -0.0, 1, 9, '.', -1, "0.0");
        checkFormatting(inputs, 0.0/0, 1, 9, '.', -1, "NaN");
        checkFormatting(inputs, 1.0/0, 1, 9, '.', -1, "Infinity");
        checkFormatting(inputs, -1.0/0, 1, 9, '.', -1, "-Infinity");
        checkFormatting(inputs, 100000.0, 1, 9, '.', -1, "100000.0");
        checkFormatting(inputs, 200000.0, 1, 9, '.', -1, "200000.0");
        checkFormatting(inputs, 300000.0, 1, 9, '.', -1, "300000.0");
        checkFormatting(inputs, 900000.0, 1, 9, '.', -1, "900000.0");
        checkFormatting(inputs, 999999.999, 1, 9, '.', -1, "999999.999");
        checkFormatting(inputs, 1000000000.0, 1, 9, '.', -1, "1000000000.0");
        checkFormatting(inputs, 2000000000.0, 1, 9, '.', -1, "2000000000.0");
        checkFormatting(inputs, 3000000000.0, 1, 9, '.', -1, "3000000000.0");
        checkFormatting(inputs, 9000000000.0, 1, 9, '.', -1, "9000000000.0");
        checkFormatting(inputs, 9999999999.999, 1, 9, '.', -1, "9999999999.999");
        checkFormatting(inputs, -1.234567e+10, 1, 9, '.', -1, "-12345670000.0");
        checkFormatting(inputs, -1.234567e+15, 1, 9, '.', -1, "-1234567000000000.0");
        checkFormatting(inputs, -1.234567e+20, 1, 9, '.', -1, "-123456700000000000000.0");
        checkFormatting(inputs, -1.234e+20, 1, 9, '.', -1, "-123400000000000000000.0");
        checkFormatting(inputs, -1.234e+25, 1, 9, '.', -1, "-12340000000000000000000000.0");
        checkFormatting(inputs, -1.234e+30, 1, 9, '.', -1, "-1234000000000000000000000000000.0");
        checkFormatting(inputs, 0.99, 0, 0, '.', -1, "1");
        checkFormatting(inputs, 0.99, 1, 1, '.', -1, "1.0");
        checkFormatting(inputs, 1.1525, 1, 1, '.', -1, "1.2");
        checkFormatting(inputs, 1.1525, 3, 3, '.', -1, "1.152");
        checkFormatting(inputs, -1.1525, 1, 1, '.', -1, "-1.2");
        checkFormatting(inputs, -1.1525, 3, 3, '.', -1, "-1.152");
        checkFormatting(inputs, 1.111111111111115, 0, 100, '.', -1, "1.11111111111112");
        checkFormatting(inputs, 1.111111111111145, 0, 100, '.', -1, "1.11111111111114");
        checkFormatting(inputs, 0.1, 1, 1, ',', -1, "0,1");
        checkFormatting(inputs, 0.1, 1, 1, '.', ',', "0.1");
        checkFormatting(inputs, 111.1, 1, 1, '.', ',', "111.1");
        checkFormatting(inputs, 1111.1, 1, 1, '.', ',', "1,111.1");
        checkFormatting(inputs, 111111.1, 1, 1, '.', ',', "111,111.1");
        checkFormatting(inputs, 1.0e20, 1, 1, '.', ',', "100,000,000,000,000,000,000.0");
        checkFormatting(inputs, -0.0, 1, 1, '.', -1, "0.0");
        checkFormatting(inputs, -0.01, 1, 1, '.', -1, "0.0");
        checkFormatting(inputs, -0.01, 2, 2, '.', -1, "-0.01");
        checkFormatting(inputs, 1.0e10, 0, 0, '.', -1, "10000000000");
        checkFormatting(inputs, 1.0e20, 0, 0, '.', -1, "100000000000000000000");

        checkFormatting(inputs, Double.MIN_VALUE, 1, 400, '.', -1, "0." + "0".repeat(323) + "494065645841247");
        checkFormatting(inputs, Double.MAX_VALUE, 1, 400, '.', -1, "179769313486232" + "0".repeat(294) + ".0");
        int decimal = 0x1f600;
        int group = 0x1f31f;
        checkFormatting(inputs, -1234.5, 2, 2, decimal, group, "-1🌟234😀50");
        checkFormatting(inputs, -0.0, 2, 2, decimal, -1, "0😀00");
        checkFormatting(inputs, -0.005, 0, 2, decimal, -1, "0");
        checkFormatting(inputs, -1.0, -12, -3, '.', -1, "-1");
        checkFormatting(inputs, -1.5, -2, -1, '.', -1, "-2");
        checkFormatting(inputs, 1.234, 3, -1, '.', -1, "1.234");
        checkFormatting(inputs, 2345.7, 0, 0, decimal, group, "2🌟346");
        checkFormatting(inputs, 2.5, 0, 0, '.', -1, "2");
        checkFormatting(inputs, 3.5, 0, 0, '.', -1, "4");
        checkFormatting(inputs, 0.25, 1, 2, '+', -1, "0+25");
        checkFormatting(inputs, Double.NaN, 0, 0, '.', -1, "NaN");
        checkFormatting(inputs, Double.POSITIVE_INFINITY, 0, 0, '.', -1, "Infinity");
        checkFormatting(inputs, Double.NEGATIVE_INFINITY, 0, 0, '.', -1, "-Infinity");

        var thousands = "Assertion failed: thousandsSeparator may not be '-' or a numeric digit."
                + System.lineSeparator() + "\tviolated !thousandsSeparator.digit\n                && !thousandsSeparator == '-'";
        var invalidDecimal = "Assertion failed: The decimalSeparator may not be '-' or a numeric digit."
                + System.lineSeparator() + "\tviolated !decimalSeparator.digit\n            && !decimalSeparator == '-'";
        var duplicate = "Assertion failed: The same character may not be used for both\n"
                + "thousandsSeparator and decimalSeparator." + System.lineSeparator()
                + "\tviolated thousandsSeparator != decimalSeparator" + System.lineSeparator()
                + "\t\tleft-hand expression is 😀" + System.lineSeparator() + "\t\tright-hand expression is 😀";
        checkInvalidFormatting(inputs, Double.NaN, '-', 0x1d7cf, thousands);
        checkInvalidFormatting(inputs, Double.NEGATIVE_INFINITY, 0x1d7cf, -1, invalidDecimal);
        checkInvalidFormatting(inputs, 0.0, decimal, decimal, duplicate);
        checkInvalidFormatting(inputs, 0.0, '-', '-', thousands);
        checkInvalidFormatting(inputs, 1.0, '7', group, invalidDecimal);
        checkInvalidFormatting(inputs, 1.0, '+', 0x0664, thousands);

        require(inputs.defaults(-1234.5678).equals("-1234.5678")
                && inputs.namedDefaults(-1234.5678).equals("-1234.57")
                && Float.format(1.0).equals("1.0") && Float.format(1.0, 0).equals("1")
                && Float.format(1.125, 0, 2).equals("1.12") && Float.format(1.125, 0, 2, ',').equals("1,12"),
                "separately linked defaults and positional JVM forwarding");
    }

    private static void checkFormatting(FormatterInputs inputs, double number, long min, long max, int decimal,
            int group, String expected) {
        var separator = group == -1 ? null : ceylon.language.Character.instance(group);
        require(inputs.top(number, min, max, decimal, separator).equals(expected)
                && inputs.statically(number, min, max, decimal, separator).equals(expected),
                "public formatter result for " + number + ", precision " + min + ".." + max + ", expected " + expected);
    }

    private static void checkInvalidFormatting(FormatterInputs inputs, double number, int decimal, int group, String expected) {
        var separator = group == -1 ? null : ceylon.language.Character.instance(group);
        for (boolean statically : new boolean[] {false, true}) {
            try {
                if (statically) inputs.statically(number, 0, 0, decimal, separator);
                else inputs.top(number, 0, 0, decimal, separator);
                throw new AssertionError("invalid separator accepted");
            } catch (ceylon.language.AssertionError error) {
                require(error.getMessage().equals(expected), "original separator diagnostic: " + error.getMessage());
            }
        }
    }

    private static String spanText(Iterator<ceylon.language.Character> cursor) {
        var text = new StringBuilder();
        for (Object next; (next = cursor.next()) != finished_.get_();)
            text.appendCodePoint(((ceylon.language.Character) next).intValue());
        require(cursor.next() == finished_.get_(), "span repeats canonical Finished");
        return text.toString();
    }

    private static Class<?> verifyStringBuilder(Path consumerOrigin) throws Exception {
        require(origin(Builder.class).equals(consumerOrigin), "independent builder consumer artifact");
        var calls = new Builder();
        var builder = calls.create();
        var other = calls.create();
        require(builder != other && calls.append(builder, "a", 0x1f600) == builder, "independent storage and fluent identity");
        var snapshot = calls.content(builder);
        require(snapshot.equals("a😀") && calls.content(other).isEmpty(), "supplementary content and isolated storage");
        var cursor = calls.cursor(builder);
        var second = calls.cursor(builder);
        var emoji = ceylon.language.Character.instance(0x1f600);
        require(calls.pull(cursor).equals(ceylon.language.Character.instance('a'))
                && calls.pull(cursor).equals(emoji) && calls.pull(second).equals(ceylon.language.Character.instance('a')),
                "independent cursors and supplementary pull");
        require(calls.pull(cursor) == finished_.get_() && calls.pull(cursor) == finished_.get_(), "canonical cursor exhaustion");
        require(calls.append(builder, "", 0x10ffff) == builder
                && calls.pull(cursor).equals(ceylon.language.Character.instance(0x10ffff))
                && calls.pull(cursor) == finished_.get_() && snapshot.equals("a😀"), "live cursor and immutable snapshot");
        require(calls.contains(builder, 0x1f600) && !calls.containsText(builder, "😀") && !calls.contains(builder, 0xde00),
                "Character membership and UTF-16 distinction");
        require(calls.containsAny(builder, "z😀") && !calls.containsAny(builder, "19") && !calls.empty(builder),
                "String candidates and empty candidates");

        var failure = new AssertionError("candidate tail");
        var missing = ceylon.language.Character.instance('z');
        var early = new BuilderCandidates(ceylon.language.String.instance("a"), missing, emoji, failure);
        require(calls.candidates(builder, early) && early.acquisitions == 1 && early.pulls == 3, "nested membership stops at first match");
        var absent = new BuilderCandidates(missing, ceylon.language.String.instance("😀"));
        require(!calls.candidates(builder, absent) && absent.acquisitions == 1 && absent.pulls == 3, "absent candidates exhaust once");
        var throwing = new BuilderCandidates(missing, failure);
        try {
            calls.candidates(builder, throwing);
            throw new AssertionError("candidate failure ignored");
        } catch (AssertionError actual) {
            require(actual == failure && throwing.acquisitions == 1 && throwing.pulls == 2, "abrupt pull identity");
        }
        return builder.getClass();
    }

    private static final class BuilderCandidates implements Iterable<ceylon.language.Character, ceylon.language.Null>,
            Iterator<ceylon.language.Character> {
        private final Object[] values;
        private int acquisitions;
        private int pulls;

        BuilderCandidates(Object... values) { this.values = values; }

        public Iterator<ceylon.language.Character> iterator() {
            acquisitions++;
            return this;
        }

        public Object next() {
            int item = pulls++;
            if (item >= values.length) return finished_.get_();
            var result = values[item];
            if (result instanceof Error failure) throw failure;
            return result;
        }
    }

    private static Class<?> verifyFloatParser(Path consumerOrigin) throws Exception {
        require(origin(FloatParser.class).equals(consumerOrigin), "independent parser consumer artifact");
        var parser = new FloatParser();
        var suffixes = "PTGMkmunpf";
        int[] exponents = {15, 12, 9, 6, 3, -3, -6, -9, -12, -15};
        for (int i = 0; i < suffixes.length(); i++) {
            var text = "-1.5" + suffixes.charAt(i);
            var expected = Double.parseDouble("-1.5E" + exponents[i]);
            verifyParsed(parser, text, expected);
        }
        verifyParsed(parser, "+.5e+2", 50.0);
        verifyParsed(parser, "+1.e-2", 0.01);
        verifyParsed(parser, "00000.", 0.0);
        verifyParsed(parser, "-0e9", -0.0);
        verifyParsed(parser, "-1e-9999", -0.0);
        verifyParsed(parser, "1E9999", Double.POSITIVE_INFINITY);
        require(parser.optional(null) == null, "nullable parser short circuit");

        for (var text : List.of("", "+", "-.", ".", "1e", "1E+"))
            verifyParseFailure(parser, text, "unexpected end of string");
        for (var invalid : List.of(List.of("1😀9", "😀"), List.of(" 1", " "), List.of("1\t", "\t"),
                List.of("1_0", "_"), List.of("1k!", "!"), List.of("1e+2k", "k"), List.of("NaN", "N"),
                List.of("Infinity", "I"), List.of("0x1.0p0", "x"), List.of("٩", "٩")))
            verifyParseFailure(parser, invalid.getFirst(), "unexpected character '" + invalid.getLast() + "'");
        return Class.forName("ceylon.language.parseFloatInternal_", false, Float.class.getClassLoader());
    }

    private static void verifyParsed(FloatParser parser, String input, double expected) {
        var checked = parser.checked(input);
        var optional = parser.optional(input);
        require(checked instanceof Float number && Double.doubleToRawLongBits(number.doubleValue())
                == Double.doubleToRawLongBits(expected), "checked Float parse " + input);
        require(optional != null && optional.getClass() == Float.class && Double.doubleToRawLongBits(optional.doubleValue())
                == Double.doubleToRawLongBits(expected), "nullable Float parse " + input);
    }

    private static void verifyParseFailure(FloatParser parser, String input, String detail) {
        var expected = "illegal format for Float: " + detail;
        require(parser.checked(input) instanceof ParseException error && error.getClass() == ParseException.class
                && expected.equals(error.getMessage()), "checked parse diagnostic " + input);
        require(expected.equals(parser.message(input)) && parser.optional(input) == null,
                "Ceylon failure arm and nullable parser " + input);
    }

    private static Class<?> verifyParserInputs() throws Exception {
        var owner = Class.forName("ceylon.language.parseFloat_", false, Float.class.getClassLoader());
        var suffix = owner.getDeclaredMethod("parseSuffix", int.class);
        var leaf = owner.getDeclaredMethod("nativeParseFloat", String.class);
        require(suffix.trySetAccessible() && leaf.trySetAccessible(), "private parser method access");
        var suffixes = "PTGMkmunpf";
        long[] exponents = {15, 12, 9, 6, 3, -3, -6, -9, -12, -15};
        for (int i = 0; i < suffixes.length(); i++)
            require(((Long) suffix.invoke(null, suffixes.codePointAt(i))) == exponents[i], "checked suffix " + i);
        try {
            suffix.invoke(null, 0x1f600);
            throw new AssertionError("invalid suffix returned");
        } catch (java.lang.reflect.InvocationTargetException expected) {
            var cause = expected.getCause();
            require(cause.getClass() == ceylon.language.AssertionError.class && cause.getMessage().equals(
                    "Assertion failed: unrecognized SI magnitude" + System.lineSeparator() + "\tviolated false"),
                    "original assertion text");
        }
        require(Double.doubleToRawLongBits((double) leaf.invoke(null, "-0")) == Long.MIN_VALUE,
                "JVM leaf retains negative zero");
        require((double) leaf.invoke(null, "1E309") == Double.POSITIVE_INFINITY, "JVM leaf overflows");
        require(Double.doubleToRawLongBits((double) leaf.invoke(null, "-1e-9999")) == Long.MIN_VALUE,
                "JVM leaf underflows to negative zero");
        try {
            leaf.invoke(null, "bad input");
            throw new AssertionError("malformed conversion returned");
        } catch (java.lang.reflect.InvocationTargetException expected) {
            var cause = expected.getCause();
            require(cause.getClass() == NumberFormatException.class
                    && cause.getMessage().equals("For input string: \"bad input\""), "original platform exception and message");
        }
        return owner;
    }

    private static void verifyPairExtrema(Path consumerOrigin) throws Exception {
        require(origin(PairExtrema.class).equals(consumerOrigin), "pair consumer artifact");
        var pair = new PairExtrema();
        require(pair.minimum(3.25, -2.5) == -2.5 && pair.maximum(3.25, -2.5) == 3.25, "finite extrema");
        require(pair.minimum(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY) == Double.NEGATIVE_INFINITY
                && pair.minimum(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY) == Double.NEGATIVE_INFINITY
                && pair.maximum(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY) == Double.POSITIVE_INFINITY
                && pair.maximum(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY) == Double.POSITIVE_INFINITY,
                "infinite extrema");
        for (double sign : new double[] {1.0, -1.0}) {
            require(Double.doubleToRawLongBits(pair.minimum(sign * 0.0, -sign * 0.0)) == Long.MIN_VALUE
                    && Double.doubleToRawLongBits(pair.maximum(sign * 0.0, -sign * 0.0)) == 0,
                    "signed zero in both orders");
        }
        require(Double.isNaN(pair.minimum(Double.NaN, 7.0)) && Double.isNaN(pair.minimum(7.0, Double.NaN))
                && Double.isNaN(pair.maximum(Double.NaN, 7.0)) && Double.isNaN(pair.maximum(7.0, Double.NaN)),
                "NaN in either operand");

        var pulls = new StringBuilder();
        Operands operands = new Operands() {
            @Override
            public double left() {
                pulls.append('x');
                return 3.25;
            }

            @Override
            public double right() {
                pulls.append('y');
                return -2.5;
            }
        };
        require(pair.pullMinimum(operands) == -2.5 && pulls.toString().equals("xy"),
                "minimum consumes operands once in source order");
        pulls.setLength(0);
        require(pair.pullMaximum(operands) == 3.25 && pulls.toString().equals("xy"),
                "maximum consumes operands once in source order");
    }

    private static void verifyDirectMembers(Path consumerOrigin) throws Exception {
        require(origin(Direct.class).equals(consumerOrigin), "direct consumer artifact");
        var direct = new Direct();
        var negativeZero = direct.make(-0.0);
        require(Double.doubleToRawLongBits(negativeZero) == Long.MIN_VALUE, "constructor retains negative zero");
        Number<Float> constructed = direct.boxed(negativeZero);
        require(constructed instanceof Float && ((Float) constructed).doubleValue() == 0.0
                && ((Float) constructed).getStrictlyNegative(), "constructor crosses Number as the runtime box");
        require(direct.strictNegative(-0.0) && direct.strictPositive(0.0) && !direct.strictPositive(-0.0)
                && !direct.strictNegative(0.0) && !direct.positive(0.0) && !direct.negative(-0.0)
                && direct.sign(-0.0) == 0, "zero predicates");
        require(direct.isFinite(-0.0) && !direct.isUndefined(-0.0) && direct.isUndefined(Double.NaN)
                && !direct.isFinite(Double.NaN) && !direct.isInfinite(Double.NaN)
                && direct.isInfinite(Double.NEGATIVE_INFINITY) && !direct.isFinite(Double.POSITIVE_INFINITY),
                "native floating categories");
        require(direct.text(-0.0).equals("-0.0") && direct.text(Double.NaN).equals("NaN")
                && direct.text(Double.POSITIVE_INFINITY).equals("Infinity"), "native Float text");
        require(direct.plus(2.0, 3.0) == 5.0 && direct.minus(2.0, 3.0) == -1.0
                && direct.times(2.0, 3.0) == 6.0 && direct.divided(3.0, 2.0) == 1.5
                && direct.plusInteger(2.5, 2) == 4.5 && direct.timesInteger(2.5, 2) == 5.0
                && direct.powerOfInteger(2.0, -3) == 0.125, "native arithmetic");
        require(direct.negated(4.0) == -4.0 && direct.magnitude(-3.0) == 3.0
                && direct.whole(-1.25) == -1.0 && direct.fraction(-1.25) == -0.25
                && Double.doubleToRawLongBits(direct.whole(-0.5)) == Long.MIN_VALUE
                && Double.doubleToRawLongBits(direct.fraction(-1.0)) == Long.MIN_VALUE, "native parts");
        require(direct.power(Double.NaN, 0.0) == 1.0
                && Double.isNaN(direct.power(-2.0, 0.5))
                && direct.power(-0.0, -3.0) == Double.NEGATIVE_INFINITY
                && direct.power(-0.0, -2.0) == Double.POSITIVE_INFINITY
                && direct.power(-1.0, Double.POSITIVE_INFINITY) == 1.0, "native power boundaries");
        require(direct.compare(-0.0, 0.0) == ceylon.language.equal_.get_()
                && direct.scalarCompare(2.0, 3.0) == ceylon.language.smaller_.get_()
                && direct.larger(3.0, 2.0) && direct.smaller(2.0, 3.0)
                && direct.notSmaller(2.0, 2.0) && direct.notLarger(2.0, 2.0)
                && !direct.larger(Double.NaN, 2.0) && !direct.smaller(2.0, Double.NaN)
                && !direct.notSmaller(Double.NaN, 2.0) && !direct.notLarger(2.0, Double.NaN),
                "native comparison and NaN ordering");
        require(direct.equalsFloat(-0.0, 0.0) && !direct.equalsFloat(Double.NaN, Double.NaN), "native Float equality");
        for (long integer : new long[] {0, 42, (1L << 53) - 1, -(1L << 53) + 1, 1L << 53, -(1L << 53)}) {
            boolean expected = integer > -(1L << 53) && integer < (1L << 53);
            double floating = integer;
            var boxedInteger = Integer.instance(integer);
            require(direct.equalsInteger(floating, integer) == expected
                    && boxedInteger.equals(Float.instance(floating)) == expected, "mixed equality bound " + integer);
            if (expected) require(direct.floatHash(floating) == boxedInteger.hashCode(), "equal numbers share a signed hash");
        }
        require(direct.floatHash(-0.0) == 0, "negative zero hash");
        require(direct.integral(0x1p63) == Long.MAX_VALUE && direct.integral(-0x1p63) == Long.MIN_VALUE
                && direct.integral(Math.nextDown(0x1p63)) == (long) Math.nextDown(0x1p63)
                && direct.integral(Math.nextUp(-0x1p63)) == (long) Math.nextUp(-0x1p63)
                && direct.integral(-1.5) == -1, "approved Float conversion bounds");
        for (double bad : new double[] {Math.nextUp(0x1p63), Math.nextDown(-0x1p63), Double.NaN,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            expectFloatFailure(() -> direct.integral(bad), ceylon.language.OverflowException.class,
                    bad + " cannot be coerced to a 64 bit integer");
        }
        expectFloatFailure(() -> direct.compare(Double.NaN, 0.0), ceylon.language.Exception.class, "NaN is not comparable");
        expectFloatFailure(() -> direct.scalarCompare(0.0, Double.NaN), ceylon.language.Exception.class, "NaN is not comparable");

        var cause = new IllegalArgumentException("original cause");
        var ceylonMessage = ceylon.language.String.instance("explicit");
        var explicit = new ceylon.language.Exception(ceylonMessage, cause);
        var fromCause = new ceylon.language.Exception(null, cause);
        var bridge = new ceylon.language.Exception("java bridge");
        bridge.initCause(cause);
        var nullBridge = new ceylon.language.Exception((String) null);
        nullBridge.initCause(cause);
        require(explicit.getCause() == cause && explicit.getMessage().equals("explicit")
                && fromCause.getCause() == cause && fromCause.getMessage().equals("original cause")
                && new ceylon.language.Exception().getMessage().isEmpty()
                && bridge.getCause() == cause && bridge.getMessage().equals("java bridge")
                && nullBridge.getCause() == cause && nullBridge.getMessage() == null, "Exception message and cause");

        var effects = new DirectEffects(null);
        require(direct.effectful(effects) == 4.0 && effects.trace.toString().equals("xy"), "once-only receiver and argument");
        var failure = new IllegalStateException("left operand");
        var stopped = new DirectEffects(failure);
        try {
            direct.effectful(stopped);
            throw new AssertionError("expected failing receiver");
        } catch (IllegalStateException actual) {
            require(actual == failure && stopped.trace.toString().equals("x"), "failing receiver skips argument");
        }
    }

    private static final class DirectEffects implements DirectOperands {
        private final StringBuilder trace = new StringBuilder();
        private final RuntimeException failure;

        DirectEffects(RuntimeException failure) {
            this.failure = failure;
        }

        @Override
        public double left() {
            trace.append('x');
            if (failure != null) throw failure;
            return 7.0;
        }

        @Override
        public double right() {
            trace.append('y');
            return 3.0;
        }
    }

    private static void expectFloatFailure(Runnable operation, Class<?> expected, String message) {
        try {
            operation.run();
            throw new AssertionError("expected Float failure");
        } catch (ceylon.language.Exception actual) {
            require(actual.getClass() == expected && actual.getCause() == null && actual.getMessage().equals(message),
                    "Float exception class, message and cause");
        }
    }

    private static void verifySourceIterable(Consumer consumer, Path producerOrigin, Object finished) throws Exception {
        Iterable<Float, ceylon.language.Null> source = new Values(2, false);
        var left = consumer.start(source);
        var right = consumer.start(source);
        require(left != right && origin(source.getClass()).equals(producerOrigin)
                && origin(left.getClass()).equals(producerOrigin) && origin(right.getClass()).equals(producerOrigin),
                "separate source artifact and fresh cursor instances");

        Object[] pulled = new Object[1];
        Iterator<Float> observed = () -> {
            pulled[0] = left.next();
            return pulled[0];
        };
        require(consumer.secondFrom(source) == 2.75, "Ceylon keeps a local cursor through both pulls");
        var first = floatPayload(consumer.pull(observed));
        require(first == pulled[0] && raw(first.doubleValue()) == Long.MIN_VALUE, "raw payload forwarded unchanged");
        require(raw(consumer.read(right)) == Long.MIN_VALUE, "second cursor starts at negative zero");
        require(consumer.read(left) == 2.75, "Ceylon reads the second Float");
        var second = floatPayload(consumer.pull(right));
        require(second.doubleValue() == 2.75, "independent cursor reads the second Float");
        require(consumer.pull(observed) == finished && pulled[0] == finished && consumer.pull(left) == finished
                && consumer.pull(right) == finished && consumer.pull(right) == finished, "repeated canonical Finished");

        var empty = consumer.start(new Values(0, false));
        require(consumer.pull(empty) == finished && consumer.pull(empty) == finished, "empty source cursor");
        var throwing = consumer.start(new Values(2, true));
        require(raw(consumer.read(throwing)) == Long.MIN_VALUE, "throwing source exposes its first value");
        try {
            consumer.read(throwing);
            throw new AssertionError("second pull did not throw");
        } catch (ArithmeticException expected) {
            var trace = java.util.Arrays.asList(expected.getStackTrace());
            require(trace.getFirst().getClassName().equals(throwing.getClass().getName())
                    && trace.getFirst().getMethodName().equals("next")
                    && trace.get(1).getClassName().equals(Consumer.class.getName())
                    && trace.get(1).getMethodName().equals("read"), "second pull exception reaches the Ceylon reader");
        }
    }

    private static Float floatPayload(Object value) {
        require(value instanceof Float item && item.getClass() == Float.class
                && item.$getType$() == Float.$TypeDescriptor$
                && item.$getType$().getKlass() == Float.class, "runtime Float and nominal descriptor");
        return (Float) value;
    }

    private static void verifyAggregates(Producer producer, Consumer consumer, Object finished) {
        require(raw(consumer.sumEmpty()) == 0 && consumer.productEmpty() == 1.0, "Empty aggregate identities");
        var one = producer.one(-0.0);
        require(raw(consumer.sumOne(one)) == 0 && raw(consumer.productOne(one)) == Long.MIN_VALUE,
                "Singleton aggregate signed zero");
        var source = new Values(2, false);
        require(consumer.sum(source) == 2.75 && raw(consumer.product(source)) == Long.MIN_VALUE,
                "Ceylon source Iterable aggregate");
        var emptySource = new Values(0, false);
        require(raw(consumer.sum(emptySource)) == 0 && consumer.product(emptySource) == 1.0, "empty source aggregates");
        try {
            consumer.sum(new Values(2, true));
            throw new AssertionError("Ceylon source aggregate ignored a failing pull");
        } catch (ArithmeticException expected) {
            require(expected.getStackTrace()[0].getMethodName().equals("next"), "source aggregate propagates pull failure");
        }

        int[] calls = new int[2];
        require(raw(consumer.sum(tracked(calls, finished, null, 1e16, 1, -1e16))) == 0
                && calls[0] == 1 && calls[1] == 4, "sum encounter order and exactly one iterator");
        require(consumer.sum(tracked(new int[2], finished, null, 1e16, -1e16, 1)) == 1.0, "reordered addition");
        require(consumer.product(tracked(new int[2], finished, null, 1e308, 1e308, 1e-308)) == Double.POSITIVE_INFINITY
                && Double.isFinite(consumer.product(tracked(new int[2], finished, null, 1e308, 1e-308, 1e308))),
                "multiplication encounter order");

        for (boolean sum : new boolean[] {true, false}) {
            calls = new int[2];
            Iterable<Float, ceylon.language.Null> nan = tracked(calls, finished, null, Double.NaN, 2.75);
            require(Double.isNaN(sum ? consumer.sum(nan) : consumer.product(nan)) && calls[0] == 1 && calls[1] == 3,
                    "aggregate drains after NaN");
            var failure = new IllegalStateException("second pull");
            calls = new int[2];
            Iterable<Float, ceylon.language.Null> failing = tracked(calls, finished, failure, Double.NaN, 2.75, 5.0);
            try {
                if (sum) consumer.sum(failing);
                else consumer.product(failing);
                throw new AssertionError("aggregate ignored a failing pull");
            } catch (IllegalStateException raised) {
                require(raised == failure && calls[0] == 1 && calls[1] == 2, "same exception and no later pulls");
            }
        }
    }

    private static void verifyNativeAggregates(Consumer plain, Path consumerOrigin, Object finished) throws Throwable {
        require(origin(NativeAggregate.class).equals(consumerOrigin), "separate native aggregate consumer artifact");
        var consumer = new NativeAggregate();
        var array = Array.instanceForFloats(new double[] {16_777_216.0, 1.0, -16_777_216.0});
        require(consumer.sumArray(array) == 1.0, "binary64 Array sum");
        double epsilon = Math.scalb(1.0, -23);
        var factors = Array.instanceForFloats(new double[] {1 + epsilon, 1 - epsilon});
        require(raw(consumer.productArray(factors)) == raw(1.0 - Math.scalb(1.0, -46)), "binary64 Array product");

        var method = MethodType.methodType(double.class, Iterable.class);
        var lookup = MethodHandles.publicLookup();
        var sum = lookup.findStatic(Float.class, "sum", method);
        var product = lookup.findStatic(Float.class, "product", method);
        Iterable<?, ?> floatSum = Array.instance(new float[] {16_777_216.0f, 1.0f, -16_777_216.0f});
        Iterable<?, ?> floatProduct = Array.instance(new float[] {(float)(1 + epsilon), (float)(1 - epsilon)});
        require(raw((double)sum.invokeExact(floatSum)) == 0 && (double)product.invokeExact(floatProduct) == 1.0,
                "binary32 Array loop rounds before widening");

        double[] contents = {8.5};
        var zero = Array.instanceForFloats(contents);
        new ArrayConsumer().write(zero, 0, -0.0);
        require(raw(contents[0]) == Long.MIN_VALUE && raw(consumer.sumArray(zero)) == 0
                && raw(consumer.productArray(zero)) == Long.MIN_VALUE, "native Array aggregates see stored signed zero");
        var empty = Array.instanceForFloats(new double[0]);
        require(raw(consumer.sumArray(empty)) == 0 && consumer.productArray(empty) == 1.0, "empty Array identities");

        var indexed = new FloatList(2.75, 3);
        require(consumer.sumList(indexed) == 0.75 && indexed.getSizeReads() == 1
                && indexed.getIndexedReads() == 123 && indexed.getIteratorOpens() == 0,
                "typed source List is sized once and indexed in order without a cursor");
        var one = new FloatList(4.5, 1);
        require(raw(consumer.productList(one)) == Long.MIN_VALUE && one.getSizeReads() == 1
                && one.getIndexedReads() == 1 && one.getIteratorOpens() == 0, "typed source List preserves negative zero");
        for (boolean multiplying : new boolean[] {false, true}) {
            for (double first : new double[] {Double.NaN, -0.0, Double.POSITIVE_INFINITY}) {
                var raised = new IllegalStateException("array aggregate tail");
                var list = new IndexedNumbers(new double[] {first, 1.0, 2.0}, raised);
                try {
                    if (multiplying) consumer.productList(list);
                    else consumer.sumList(list);
                    throw new AssertionError("indexed aggregate suppressed a failure");
                } catch (IllegalStateException failure) {
                    require(failure == raised && list.sizes == 1 && list.reads == 12,
                            "indexed aggregate propagates the same failure in encounter order");
                }
                int[] effects = new int[2];
                Iterable<Float, ceylon.language.Null> iterable = tracked(effects, finished, raised, first, 1);
                try {
                    if (multiplying) plain.product(iterable);
                    else plain.sum(iterable);
                    throw new AssertionError("iterator aggregate suppressed a failure");
                } catch (IllegalStateException failure) {
                    require(failure == raised && effects[0] == 1 && effects[1] == 2,
                            "iterator aggregate propagates the same failure without another pull");
                }
            }
        }
    }

    private static final class IndexedNumbers implements ceylon.language.List<Float>, Iterable<Float, ceylon.language.Null> {
        private final double[] values;
        private final RuntimeException failure;
        private int sizes;
        private long reads;

        private IndexedNumbers(double[] values, RuntimeException failure) {
            this.values = values;
            this.failure = failure;
        }

        public long getSize() {
            sizes++;
            return values.length;
        }

        public Float getFromFirst(long index) {
            reads = reads * 10 + index + 1;
            if (failure != null && index == 1) throw failure;
            return Float.instance(values[(int)index]);
        }

        public ceylon.language.List<? extends Float> getRest() {
            throw new AssertionError("aggregate opened the List tail");
        }

        public Iterator<Float> iterator() {
            throw new AssertionError("indexed aggregate acquired a cursor");
        }
    }

    private static void verifyParseResult(Path producerOrigin, Path consumerOrigin) throws Exception {
        require(origin(ParseResults.class).equals(producerOrigin) && origin(ParseResultReader.class).equals(consumerOrigin),
                "separate parse result producer and consumer");
        var producer = new ParseResults();
        var consumer = new ParseResultReader();
        var text = "invalid Ω 😀";
        var success = producer.success(-0.0);
        var failure = producer.failure(text);
        var typed = producer.exactFailure(text);
        require(raw(floatPayload(success).doubleValue()) == Long.MIN_VALUE
                && raw(consumer.number(success)) == Long.MIN_VALUE
                && raw(consumer.numberFrom(-0.0)) == Long.MIN_VALUE && consumer.message(success).isEmpty(),
                "Float union arm uses the runtime Float box");
        require(failure.getClass() == ParseException.class && typed.getClass() == ParseException.class
                && ParseException.class.getSuperclass() == ceylon.language.Exception.class
                && consumer.number(failure) == 0.0 && consumer.message(failure).equals(text)
                && consumer.exactMessage(typed).equals(text) && consumer.messageFrom(typed).equals(text)
                && ((ParseException) failure).getCause() == null, "failure union arm and checked Unicode message");
        var nominal = TypeDescriptor.klass(ParseException.class);
        require(nominal.getKlass() == failure.getClass() && nominal.arguments().isEmpty()
                && Float.class.getClassLoader() == nominal.getKlass().getClassLoader(), "nominal failure and Float loader identity");
        require(consumer.message(new DerivedParseFailure(text)).equals(text),
                "ParseException admission uses the runtime subtype test");
        for (var arm : List.of(success, failure)) {
            var calls = new int[1];
            require(producer.forward(arm) == arm && consumer.forward(arm) == arm && consumer.next(() -> {
                calls[0]++;
                return arm;
            }) == arm && calls[0] == 1, "both union arms forward the original object");
        }
    }

    private static final class DerivedParseFailure extends ParseException {
        DerivedParseFailure(String message) {
            super(message);
        }
    }

    private static void verifyStreamExtrema(Producer producer, Path producerOrigin, Path consumerOrigin, Object finished)
            throws Exception {
        require(origin(Extrema.class).equals(consumerOrigin) && origin(Nonempty.class).equals(producerOrigin),
                "separately compiled extrema consumer and nonempty producer");
        var extrema = new Extrema();
        require(extrema.leastEmpty() == null
                && raw(extrema.greatestSingleton(producer.one(-0.0))) == Long.MIN_VALUE, "Empty and Singleton extrema");
        var nullable = new Values(2, false);
        var nonempty = new Nonempty(false);
        require(raw(extrema.least(nullable).doubleValue()) == Long.MIN_VALUE
                && extrema.greatest(nullable).doubleValue() == 2.75
                && raw(extrema.leastNonempty(nonempty)) == Long.MIN_VALUE
                && extrema.greatestNonempty(nonempty) == 2.75, "Ceylon producer results");
        require(raw(extrema.widened(nonempty).doubleValue()) == Long.MIN_VALUE
                && (Object) extrema.asNullable(nonempty) == nonempty
                && extrema.total(nonempty) == 2.75, "explicit nullable Absent and covariant identity");
        require(extrema.orElse(new Values(0, false)) == -1.0 && extrema.orElse(nullable) == 2.75,
                "nullable and present source-library Float? branches");
        var once = new int[1];
        require(extrema.from(() -> {
            once[0]++;
            return nullable;
        }).doubleValue() == 0.0 && once[0] == 1, "stream argument evaluated exactly once");

        var nullType = TypeDescriptor.klass(ceylon.language.Null.class);
        var nothing = TypeDescriptor.nothing();
        require(!nothing.containsNull() && nullType.containsNull() && !nothing.equals(nullType)
                && !nothing.equals(TypeDescriptor.union(TypeDescriptor.klass(Integer.class), nullType)), "reified bottom distinct from Null");
        var callback = new FloatIdentity();
        var floatType = Float.$TypeDescriptor$;
        var mappedBottom = nonempty.map(floatType, callback).map(floatType, callback);
        var mappedNullable = nullable.map(floatType, callback);
        require(((ReifiedType) mappedBottom).$getType$().arguments().equals(List.of(floatType, nothing))
                && ((ReifiedType) mappedNullable).$getType$().arguments().equals(List.of(floatType, nullType))
                && extrema.greatestNonempty(mappedBottom) == 2.75, "inherited map preserves both absence carriers");

        double nan = Double.longBitsToDouble(0xfff8000000000042L);
        var throwingTail = new IllegalStateException("extremum throwing tail");
        for (boolean minimum : new boolean[] {true, false}) {
            java.util.function.Function<Iterable<Float, ceylon.language.Null>, Float> optional =
                    minimum ? extrema::least : extrema::greatest;
            java.util.function.ToDoubleFunction<Iterable<Float, Void>> definite =
                    minimum ? extrema::leastNonempty : extrema::greatestNonempty;
            var calls = new int[2];
            require(optional.apply(tracked(calls, finished, null)) == null
                    && calls[0] == 1 && calls[1] == 1, "nullable empty consumes one Finished");
            calls = new int[2];
            try {
                definite.applyAsDouble(tracked(calls, finished, null));
                throw new AssertionError("lying nonempty extremum returned");
            } catch (ceylon.language.AssertionError failure) {
                require(failure.getMessage().equals("Assertion failed" + System.lineSeparator() + "\tviolated is Absent null")
                        && calls[0] == 1 && calls[1] == 1, "linked bottom assertion uses the original message and single pull");
            }
            for (double first : new double[] {-0.0, 0.0}) {
                calls = new int[2];
                require(raw(optional.apply(tracked(calls, finished, null, first, -first)).doubleValue())
                        == (minimum ? Long.MIN_VALUE : 0L)
                        && calls[0] == 1 && calls[1] == 3, "ordered signed zero pulls");
            }
            double decisive = minimum ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
            calls = new int[2];
            require(raw(optional.apply(tracked(calls, finished, null, 2.0, nan, decisive)).doubleValue()) == raw(nan)
                    && calls[0] == 1 && calls[1] == 4, "preserve NaN payload through Finished");
            for (double first : new double[] {nan, decisive, -decisive}) {
                calls = new int[2];
                try {
                    optional.apply(tracked(calls, finished, throwingTail, first, 7.0));
                    throw new AssertionError("native extrema ignored a throwing cursor tail");
                } catch (IllegalStateException actual) {
                    require(actual == throwingTail && calls[0] == 1 && calls[1] == 2, "native extrema propagate the same tail failure");
                }
            }
        }
    }

    private static void verifyNativeStreamExtrema(Path consumerOrigin, Object finished) throws Throwable {
        require(origin(NativeExtrema.class).equals(consumerOrigin), "separate Ceylon Array and List extrema caller");
        var caller = new NativeExtrema();
        var plain = new Extrema();
        var nullable = TypeDescriptor.klass(ceylon.language.Null.class);
        var signature = MethodType.methodType(Object.class, TypeDescriptor.class, Iterable.class);
        double infinity = Double.POSITIVE_INFINITY;
        double nan = Double.longBitsToDouble(0xfff8000000000042L);
        for (boolean minimum : new boolean[] {true, false}) {
            var binary32 = MethodHandles.publicLookup().findStatic(Float.class, minimum ? "min" : "max", signature);
            double decisive = minimum ? -infinity : infinity;
            double zero = minimum ? -0.0 : 0.0;
            double[][] inputs = {{}, {2.0}, {2.0, 1.0}, {1.0, 2.0}, {-0.0, 0.0}, {0.0, -0.0},
                    {-decisive, decisive}, {decisive, nan}, {nan, decisive}};
            Double[] expected = {null, 2.0, minimum ? 1.0 : 2.0, minimum ? 1.0 : 2.0, zero, zero, decisive, nan, nan};
            for (int index = 0; index < inputs.length; index++) {
                var input = inputs[index];
                var doubles = Array.instanceForFloats(input);
                var floats = new float[input.length];
                for (int i = 0; i < input.length; i++) floats[i] = (float) input[i];
                Iterable<?, ?> floatStorage = Array.instance(floats);
                Object erased = binary32.invokeExact(nullable, floatStorage);
                var indexed = new IndexedNumbers(input, null);
                int[] cursor = new int[2];
                Iterable<Float, ceylon.language.Null> stream = tracked(cursor, finished, null, input);
                requireExtremum(expected[index], minimum ? caller.leastArray(doubles) : caller.greatestArray(doubles), true);
                requireExtremum(expected[index], (Float)erased, false);
                requireExtremum(expected[index], minimum ? caller.leastList(indexed) : caller.greatestList(indexed), true);
                requireExtremum(expected[index], minimum ? plain.least(stream) : plain.greatest(stream), true);
                require(indexed.sizes == 1 && indexed.reads == switch (input.length) {
                    case 0 -> 0;
                    case 1 -> 1;
                    default -> 12;
                } && cursor[0] == 1 && cursor[1] == input.length + 1, "complete indexed and cursor traversal");
            }
            var failure = new IllegalStateException("native indexed extremum tail");
            for (double first : new double[] {decisive, nan}) {
                var indexed = new IndexedNumbers(new double[] {first, 3.0, 4.0}, failure);
                try {
                    if (minimum) caller.leastList(indexed);
                    else caller.greatestList(indexed);
                    throw new AssertionError("native extrema ignored a throwing List tail");
                } catch (IllegalStateException raised) {
                    require(raised == failure && indexed.sizes == 1 && indexed.reads == 12, "same indexed tail failure");
                }
            }
            int[] rawEmpty = new int[2];
            Iterable<Float, Void> empty = tracked(rawEmpty, finished, null);
            var raw = minimum ? Float.min(TypeDescriptor.nothing(), empty) : Float.max(TypeDescriptor.nothing(), empty);
            require(raw == null && rawEmpty[0] == 1 && rawEmpty[1] == 1, "raw native call keeps empty-null result");
        }
    }

    private static void requireExtremum(Double expected, Float value, boolean raw64) {
        if (expected == null) require(value == null, "nullable empty extremum");
        else if (Double.isNaN(expected) && !raw64)
            require(value != null && Double.isNaN(value.doubleValue()), "boxed binary32 NaN");
        else require(value != null && raw(value.doubleValue()) == raw(expected), "exact boxed extremum");
    }

    private static final class FloatIdentity extends AbstractCallable<Float> {
        FloatIdentity() {
            super(Float.$TypeDescriptor$, TypeDescriptor.klass(ceylon.language.Tuple.class,
                            Float.$TypeDescriptor$, Float.$TypeDescriptor$, TypeDescriptor.klass(ceylon.language.Empty.class)),
                    "Float identity", (short) -1);
        }

        @Override
        public Float $call$(Object value) {
            return (Float) value;
        }
    }

    private static <Absent> Iterable<Float, Absent> tracked(int[] calls, Object finished,
            RuntimeException failure, double... values) {
        return () -> {
            calls[0]++;
            int[] position = {0};
            return () -> {
                calls[1]++;
                int index = position[0]++;
                if (index == 1 && failure != null) throw failure;
                return index < values.length ? Float.instance(values[index]) : finished;
            };
        };
    }

    private static void verifyStandaloneFloatStreams() throws ReflectiveOperationException {
        var app = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false,
                FloatSingletonObserver.class.getClassLoader());
        var view = Arrays.stream(app.getDeclaredMethods()).filter(method -> method.getReturnType() == Iterable.class
                && Arrays.equals(method.getParameterTypes(), new Class<?>[]{Array.class})).findFirst().orElseThrow();
        view.setAccessible(true);
        var array = Array.instanceForFloats(new double[]{-0.0, 2.0});
        require(view.invoke(null, array) == array, "array and List widening retain the exact native receiver");

        var nested = List.of(app.getDeclaredClasses());
        for (var absence : List.of(ceylon.language.Null.class, Void.class)) {
            var owner = nested.stream().filter(type -> hasStreamParent(type, Iterable.class, Float.class, absence))
                    .findFirst().orElseThrow();
            var iterator = (ParameterizedType) owner.getDeclaredMethod("iterator").getGenericReturnType();
            require(iterator.getRawType() == Iterator.class
                    && Arrays.equals(iterator.getActualTypeArguments(), new Class<?>[]{Float.class}),
                    "standalone producer exposes Iterator<Float> through the checked slot");
        }
        var cursorType = nested.stream().filter(type -> hasStreamParent(type, Iterator.class, Float.class))
                .findFirst().orElseThrow();
        var constructor = cursorType.getDeclaredConstructor(long.class, double.class, boolean.class);
        constructor.setAccessible(true);
        var cursor = (Iterator<?>) constructor.newInstance(1L, -0.0, false);
        var output = new ByteArrayOutputStream();
        var outer = System.out;
        try (var capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            var item = cursor.next();
            require(item instanceof Float box && box.getClass() == Float.class
                    && box.$getType$() == Float.$TypeDescriptor$
                    && Double.doubleToRawLongBits(box.doubleValue()) == Long.MIN_VALUE,
                    "standalone Float cursor yields the actual runtime box and raw negative zero");
            var sentinel = finished_.get_();
            require(cursor.next() == sentinel && cursor.next() == sentinel,
                    "standalone Float cursor returns the same Finished after exhaustion");
        } finally {
            System.setOut(outer);
        }
        require(output.toString(StandardCharsets.UTF_8).lines().toList()
                .equals(List.of("source first", "source finished", "source finished")), "one execution for each explicit pull");
    }

    private static boolean hasStreamParent(Class<?> type, Class<?> owner, Class<?>... arguments) {
        return Arrays.stream(type.getGenericInterfaces()).anyMatch(parent -> parent instanceof ParameterizedType applied
                && applied.getRawType() == owner && Arrays.equals(applied.getActualTypeArguments(), arguments));
    }

    private static void verifyCheckedCalls(Producer producer, Path artifact) throws Exception {
        require(origin(CheckedFloatCalls.class).equals(artifact), "checked Float source library origin");
        var calls = new CheckedFloatCalls();
        require(Double.doubleToRawLongBits(calls.construct(-0.0)) == Long.MIN_VALUE
                && calls.otherPair(2.0, 3.0) == 3.0, "checked constructor and positional alias");
        require(calls.forward(producer) == producer && !calls.matches(1.0, producer),
                "independent source object crosses the exact Object carrier unchanged");
        var boxedFloat = calls.boxFloat(-0.0);
        require(boxedFloat instanceof Float floating && floating.$getType$() == Float.$TypeDescriptor$
                && Double.doubleToRawLongBits(floating.doubleValue()) == Long.MIN_VALUE,
                "Object transports the runtime Float box with raw negative zero");
        require(calls.boxInteger(1).getClass() == Integer.class
                && calls.boxByte((byte) 1).getClass() == ceylon.language.Byte.class
                && calls.boxString("1").getClass() == ceylon.language.String.class
                && calls.boxCharacter('1').getClass() == ceylon.language.Character.class
                && calls.boxBoolean(true) == ceylon.language.Boolean.instance(true),
                "Object transports genuine runtime scalar boxes");
        for (var direction : new long[]{-1L, 1L}) {
            for (var magnitude : new long[]{9007199254740991L, 9007199254740992L, 9007199254740993L}) {
                long integer = direction * magnitude;
                var boxed = calls.boxInteger(integer);
                var nativeFloat = calls.boxFloat((double) integer);
                var expected = magnitude < 9007199254740992L;
                require(calls.matches((double) integer, boxed) == expected
                        && boxed.equals(nativeFloat) == expected
                        && nativeFloat.equals(boxed) == expected, "symmetric M30 precision fence");
            }
        }
        require(!calls.matches(1.0, calls.boxByte((byte) 1))
                && !calls.matches(1.0, calls.boxString("1"))
                && !calls.matches(1.0, calls.boxCharacter('1'))
                && !calls.matches(1.0, calls.boxBoolean(true)), "nonnumeric and distinct Byte boxes");
        require(calls.parseAlias("bad") instanceof ParseException
                && calls.parseAlias("-0.0") instanceof Float zero
                && Double.doubleToRawLongBits(zero.doubleValue()) == Long.MIN_VALUE
                && calls.formatAlias(1.234).equals("1.23"), "imported parser and formatter preserve checked carriers");
        var array = Array.instanceForFloats(new double[]{6.0, 2.0});
        require(calls.minAlias(array).doubleValue() == 2.0 && calls.maxAlias(array).doubleValue() == 6.0
                && calls.sumAlias(array) == 8.0 && calls.productAlias(array) == 12.0, "imported stream operations");

        var probes = new CheckedCallEffects(producer);
        require(calls.pair(probes) == 3.0 && probes.trace.toString().equals("yr"),
                "right named argument written first");
        probes.trace.setLength(0);
        require(calls.subtract(probes) == 5.0 && probes.trace.toString().equals("ry"),
                "instance receiver evaluated before its explicit named argument");
        probes.trace.setLength(0);
        require(!calls.equal(probes) && probes.trace.toString().equals("ro"),
                "Float equals evaluates the receiver and nonnumeric operand once");
        requireAbrupt(probes, 'y', "y", () -> calls.pair(probes));
        requireAbrupt(probes, 'r', "r", () -> calls.subtract(probes));
        requireAbrupt(probes, 'o', "ro", () -> calls.equal(probes));
    }

    private static void requireAbrupt(CheckedCallEffects probes, char failing, String trace, Runnable call) {
        probes.trace.setLength(0);
        probes.failing = failing;
        try {
            call.run();
            throw new AssertionError("Expected original operand exception");
        } catch (IllegalStateException failure) {
            require(failure == probes.failure && probes.trace.toString().equals(trace), "abrupt named call order");
        }
    }

    private static final class CheckedCallEffects implements CheckedFloatOperands {
        final StringBuilder trace = new StringBuilder();
        final IllegalStateException failure = new IllegalStateException("original operand failure");
        final Object item;
        char failing;

        CheckedCallEffects(Object item) { this.item = item; }
        private void observe(char step) {
            trace.append(step);
            if (step == failing) throw failure;
        }
        public double receiver() { observe('r'); return 8.0; }
        public double right() { observe('y'); return 3.0; }
        public Object argument() { observe('o'); return item; }
    }

    private static void verifyCompleteFloatOwner() throws Throwable {
        var negative = Float.instance(-0.0);
        var positive = Float.instance(0.0);
        java.lang.Comparable<Float> javaComparable = negative;
        require(javaComparable.compareTo(positive) < 0 && negative.compare(positive) == ceylon.language.equal_.get_()
                && Float.instance(Double.NaN).compareTo(positive) > 0, "Java comparison and Ceylon comparison remain distinct");
        require(ObjectStreamClass.lookup(Float.class).getSerialVersionUID() == 8699090544995758140L,
                "original Java Serializable contract");

        var bridge = MethodHandles.publicLookup().findVirtual(Float.class, "compareTo",
                MethodType.methodType(int.class, Object.class));
        require((int)bridge.invokeExact(negative, (Object)positive) < 0, "erased Java Comparable bridge");
        try {
            int ignored = (int)bridge.invokeExact(negative, (Object)"wrong carrier");
            throw new AssertionError("Comparable bridge accepted String: " + ignored);
        } catch (ClassCastException expected) {
            require(expected.getMessage().contains("ceylon.language.Float"), "Java bridge checks the original Float type");
        }

        var one = Float.instance(1.0);
        require(one.equals(Integer.instance(1)) && Integer.instance(1).equals(one)
                && one.equals(new CompilerNumber(true, 1)) && one.equals(new CompilerNumber(false, 1))
                && !one.equals("1") && !one.equals(new Object())
                && !Float.instance(0x1.0p53).equals(new CompilerNumber(true, 1L << 53)),
                "native and compiler numeric carriers keep reciprocal equality and the mixed precision bound");
        require(!one.$integer() && one.$long() == 1 && one.$double() == 1.0
                && Float.compare(1.0, 2.0, "lower", "equal", "higher").equals("lower"), "Fenix numeric service slots");
        require(Float.$power$(2.0, 3.0) == 8.0 && Float.$power$(2.0, 3L) == 8.0
                && Float.$power$(2.0f, 3.0f) == 8.0f && Float.instance(2.0).power(Integer.instance(3)).doubleValue() == 8.0,
                "original power helpers and boxed Integer overload");
        require(Float.valueOf("0x1.8p1").doubleValue() == 3.0
                && Float.parse("0x1.8p1") instanceof ParseException
                && Float.parse("1.25") instanceof Float parsed && parsed.doubleValue() == 1.25
                && Float.format(1234.5, 2, 2, ',', ceylon.language.Character.instance('_')).equals("1_234,50"),
                "Java valueOf and genuine Ceylon parse and format holders");
    }

    private record CompilerNumber(boolean $integer, long $long) implements NumericValue {
        public double $double() { return $long; }
    }

    private static void verifyProtocols(Producer producer, Consumer consumer) throws Exception {
        var singleton = producer.one(-0.25);
        var box = singleton.getFirst();
        require(consumer.pull(consumer.cursor(singleton)) == box, "protocol witness shares the Singleton box");
        Number<Float> number = box;
        Exponentiable<Float, Float> power = box;
        require((Object) number == power && box.$getType$() == Float.$TypeDescriptor$, "one box across both views");
        require(consumer.sign(number) == -1 && number.getSign() == -1, "ordinary and Ceylon sign");
        require(consumer.fraction(number) == -0.25 && number.getFractionalPart() == box
                && consumer.fractionAsNumber(number) == number, "native pure fraction reuses box across Ceylon and Java");
        require(consumer.powerOf(power, 2.0) == 0.0625 && power.power(Float.instance(2.0)).doubleValue() == 0.0625,
                "ordinary and Ceylon power");
        require(consumer.powerAsProtocol(power, 2.0) instanceof Float result && result.doubleValue() == 0.0625,
                "power returns the runtime Float through the protocol");
        var direct = producer.asNumber(0.25);
        require(direct.getClass() == Float.class && consumer.sign(direct) == 1, "producer widens one runtime box");

        var bridge = Float.class.getDeclaredMethod("power", Object.class);
        var typed = Float.class.getDeclaredMethod("power", Float.class);
        require(bridge.isBridge() && bridge.isSynthetic() && bridge.getReturnType() == Object.class
                && !typed.isBridge() && typed.getReturnType() == Float.class, "native typed power and erased bridge");

        var zero = Float.instance(-0.0);
        Number<Float> zeroNumber = zero;
        require(consumer.sign(zeroNumber) == 0 && raw(consumer.fraction(zeroNumber)) == Long.MIN_VALUE
                && raw(zeroNumber.getWholePart().doubleValue()) == Long.MIN_VALUE
                && raw(consumer.powerOf(zero, 3.0)) == Long.MIN_VALUE
                && raw(zeroNumber.getMagnitude().doubleValue()) == 0, "signed zero through protocol slots");

        var nan = Float.instance(Double.NaN);
        Number<Float> nanNumber = nan;
        Comparable<Float> ordered = nan;
        require(consumer.sign(nanNumber) == 0 && Double.isNaN(consumer.fraction(nanNumber))
                && Double.isNaN(consumer.powerOf(nan, 2.0)) && consumer.powerOf(nan, 0.0) == 1.0, "NaN through protocol slots");
        try {
            ordered.compare(box);
            throw new AssertionError("compared NaN");
        } catch (ceylon.language.Exception expected) {
            require("NaN is not comparable".equals(expected.getMessage()), "native compare message");
        }
        require(!ordered.largerThan(box) && !ordered.smallerThan(box)
                && !ordered.notLargerThan(box) && !ordered.notSmallerThan(box), "NaN native ordering predicates");
        var infinity = Float.instance(Double.NEGATIVE_INFINITY);
        Number<Float> infiniteNumber = infinity;
        require(consumer.sign(infiniteNumber) == -1 && raw(consumer.fraction(infiniteNumber)) == Long.MIN_VALUE
                && infiniteNumber.getWholePart() == infinity
                && consumer.powerOf(infinity, 2.0) == Double.POSITIVE_INFINITY, "infinity through protocol slots");
    }

    private static long raw(double value) { return Double.doubleToRawLongBits(value); }

    private static void rejects(TypeDescriptor descriptor, Object value) {
        try {
            new Singleton<>(descriptor, value);
            throw new AssertionError("constructor accepted incompatible descriptor or payload");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("matching payload"), "construction rejection diagnostic");
        }
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
