import ceylon.language.Integer;
import ceylon.language.ParseException;
import ceylon.language.parseInteger_;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import producer.IntegerArithmetic;

final class IntegerParserObserver {
    private static final String NO_DIGITS = "illegal format for Integer: no digits";
    private static final String OVERFLOW = "numeric value too large for Integer";
    private static final String SUFFIX_OVERFLOW = "numeric value is too large for Integer";

    static void verify(Path runtime, Path observer, Path producer) throws java.lang.Exception {
        CategoryObserver.origin(Integer.class, runtime);
        CategoryObserver.origin(ParseException.class, runtime);
        CategoryObserver.origin(parseInteger_.class, runtime);
        CategoryObserver.origin(ceylon.language.String.class, runtime);
        CategoryObserver.origin(IntegerParserObserver.class, observer);
        CategoryObserver.origin(IntegerArithmetic.class, producer);
        var internal = Class.forName("ceylon.language.parseIntegerInternal_");
        CategoryObserver.origin(internal, runtime);
        check(!Modifier.isPublic(internal.getModifiers()), "internal holder has package visibility");
        for (var constant : java.util.Map.of("minRadix", 2L, "maxRadix", 36L, "aIntLower", 97L, "aIntUpper", 65L, "zeroInt", 48L).entrySet()) {
            var field = internal.getDeclaredField(constant.getKey());
            var flags = field.getModifiers();
            check(field.getType() == long.class && Modifier.isStatic(flags) && Modifier.isFinal(flags)
                    && !Modifier.isPublic(flags) && !Modifier.isPrivate(flags), "checked package constant " + constant.getKey());
            field.setAccessible(true);
            check(field.getLong(null) == constant.getValue(), "checked initializer " + constant.getKey());
        }
        var parse = Integer.class.getMethod("parse", java.lang.String.class, long.class);
        var union = parse.getAnnotation(org.eclipse.ceylon.compiler.java.metadata.TypeInfo.class);
        var parameters = parse.getParameters();
        check(union.value().equals("ceylon.language::Integer|ceylon.language::ParseException")
                && parameters[0].getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Name.class).value().equals("string")
                && parameters[1].getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Name.class).value().equals("radix")
                && parameters[1].isAnnotationPresent(org.eclipse.ceylon.compiler.java.metadata.Defaulted.class), "original native metadata");
        check(ceylon.language.String.getFirst("") == null
                && ceylon.language.String.getFirst("😀after").intValue() == 0x1f600, "nullable first code point");

        for (var input : java.util.List.of("0", "+0", "-0")) {
            accept(input, 10, 0);
            check(parsed(Integer.parse(input)).longValue() == 0, "default native radix");
        }
        accept("-101", 2, -5);
        accept("fF", 16, 255);
        accept("Ff", 16, 255);
        accept("zZ", 36, 1295);
        accept("Zz", 36, 1295);
        accept("1k", 36, 56);
        for (var suffix : java.util.Map.of("k", 1000L, "M", 1000000L, "G", 1000000000L,
                "T", 1000000000000L, "P", 1000000000000000L).entrySet()) {
            accept("1" + suffix.getKey(), 10, suffix.getValue());
            accept("-1" + suffix.getKey(), 10, -suffix.getValue());
        }
        accept("9223372036854775807", 10, Long.MAX_VALUE);
        accept("-9223372036854775808", 10, Long.MIN_VALUE);
        accept("7fffffffffffffff", 16, Long.MAX_VALUE);
        accept("-8000000000000000", 16, Long.MIN_VALUE);
        reject("9223372036854775808", 10, OVERFLOW);
        reject("-9223372036854775809", 10, OVERFLOW);
        reject("8000000000000000", 16, OVERFLOW);
        reject("-8000000000000001", 16, OVERFLOW);
        accept("9223372036854774k", 10, 9223372036854774000L);
        reject("9223372036854775k", 10, SUFFIX_OVERFLOW);
        for (var input : java.util.List.of("", "+", "-", "k")) reject(input, 10, NO_DIGITS);
        reject("1_0", 10, unexpected("_"));
        reject("١", 10, unexpected("١"));
        reject("1😀9", 10, unexpected("😀"));
        reject("2", 2, unexpected("2"));
        reject("g", 16, unexpected("g"));
        check(Integer.parse$radix("10") == 10 && parseInteger_.parseInteger$radix("10") == 10
                && parseInteger_.parseInteger("10").longValue() == 10
                && parseInteger_.parseInteger("bad") == null, "both checked default suppliers and defaulted wrapper");
        for (long radix : new long[]{1, 37}) {
            illegalRadix(() -> Integer.parse("1", radix), radix);
            illegalRadix(() -> parseInteger_.parseInteger("1", radix), radix);
            check(parseInteger_.parseInteger(null, radix) == null, "null bypasses checked radix validation");
        }
        var integer = parsed(Integer.parse("7f", 16));
        check(integer.$getType$() == Integer.$TypeDescriptor$
                && new IntegerArithmetic().offset(integer.longValue()) == 128, "parsed Integer reaches independent checked arithmetic");
    }

    private static Integer parsed(Object value) {
        check(value != null && value.getClass() == Integer.class, "actual native Integer result");
        return (Integer) value;
    }

    private static void accept(String input, long radix, long expected) {
        check(parsed(Integer.parse(input, radix)).longValue() == expected, input + " at " + radix);
        check(parsed(parseInteger_.parseInteger(input, radix)).longValue() == expected, "wrapper " + input + " at " + radix);
    }

    private static String unexpected(String point) {
        return "illegal format for Integer: unexpected character '" + point + "'";
    }

    private static void reject(String input, long radix, String message) {
        var result = Integer.parse(input, radix);
        check(result != null && result.getClass() == ParseException.class
                && ((ParseException) result).getMessage().equals(message), "original diagnostic for " + input + " => " + result);
        check(parseInteger_.parseInteger(input, radix) == null, "nullable wrapper refuses " + input);
    }

    private static void illegalRadix(Runnable call, long radix) {
        try {
            call.run();
            throw new java.lang.AssertionError("radix accepted: " + radix);
        } catch (ceylon.language.AssertionError problem) {
            check(problem.getMessage().startsWith("Assertion failed: illegal radix" + java.lang.System.lineSeparator())
                    && problem.getMessage().contains("violated minRadix <= radix <= maxRadix"), "original radix assertion");
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new java.lang.AssertionError(label);
    }
}
