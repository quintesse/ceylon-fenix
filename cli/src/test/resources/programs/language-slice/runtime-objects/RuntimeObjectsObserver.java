import ceylon.language.runtime_;
import ceylon.language.system_;
import java.nio.charset.Charset;
import java.util.Locale;
import java.util.TimeZone;

public class RuntimeObjectsObserver {
    public static void main(String[] args) throws Exception {
        var originalZone = TimeZone.getDefault();
        var originalLocale = Locale.getDefault();
        var originalVersion = System.getProperty("java.specification.version");
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("GMT"));
            Locale.setDefault(Locale.US);
            var vm = runtime_.get_();
            var host = system_.get_();

            require(vm.getType().equals("jvm") && vm.getName().equals("jvm"), "VM names");
            require(vm.getVersion().equals(originalVersion), "VM version");
            require(vm.getString().equals("runtime [jvm / " + originalVersion + "]"), "runtime rendering");
            require(vm.getIntegerSize() == Long.SIZE && vm.getIntegerAddressableSize() == Long.SIZE, "integer size");
            require(vm.getMinIntegerValue() == Long.MIN_VALUE && vm.getMaxIntegerValue() == Long.MAX_VALUE, "long bounds");
            require(vm.getMaxArraySize() == (long) Integer.MAX_VALUE - 8, "array size");
            require(vm.getMaxExactIntegralFloat() == (1L << 53) - 1, "largest consecutive exact integer");
            require(bits(vm.getMaxFloatValue()) == bits(Double.MAX_VALUE), "maximum float");
            require(bits(vm.getMinFloatValue()) == bits(Double.MIN_VALUE), "minimum float");
            require(bits(vm.getEpsilon()) == bits(Math.ulp(1.0)), "machine epsilon");
            require(vm == runtime_.get_(), "runtime singleton");

            checkClocks(host);
            checkDefaults(host);
            require(host.getCharacterEncoding().equals(Charset.defaultCharset().name()), "charset");
            require(host.getString().equals("system"), "system rendering");

            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
            program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);

            TimeZone.setDefault(TimeZone.getTimeZone("GMT-03:30"));
            Locale.setDefault(Locale.JAPAN);
            System.setProperty("java.specification.version", "dynamic-test");
            require(host == system_.get_() && vm == runtime_.get_(), "canonical objects across changes");
            require(host.getTimezoneOffset() == -12_600_000L && host.getLocale().equals("ja-JP"), "updated defaults");
            require(vm.getVersion().equals("dynamic-test"), "updated VM property");
            require(vm.getString().equals("runtime [jvm / dynamic-test]"), "updated runtime rendering");
            System.clearProperty("java.specification.version");
            try {
                vm.getVersion();
                throw new java.lang.AssertionError("Expected a Ceylon assertion for an unchecked null native result");
            } catch (ceylon.language.AssertionError expected) {
                require(expected.getMessage().contains("null value returned from native call"), "native null diagnostic");
            }
            System.setProperty("java.specification.version", "dynamic-test");
            require(bits(vm.getEpsilon()) == bits(Math.ulp(1.0)), "stable initialized epsilon");
            checkClocks(host);
            checkDefaults(host);
            for (var owner : new Class<?>[] {runtime_.class, system_.class, ceylon.language.InitializationError.class}) {
                require(owner.getProtectionDomain().getCodeSource().getLocation().toString().endsWith("/relocated/environment.jar"),
                        "shared runtime owner " + owner);
            }
        } finally {
            TimeZone.setDefault(originalZone);
            Locale.setDefault(originalLocale);
            System.setProperty("java.specification.version", originalVersion);
        }
    }

    private static void checkClocks(system_ host) {
        long beforeMillis = System.currentTimeMillis();
        long millis = host.getMilliseconds();
        long afterMillis = System.currentTimeMillis();
        require(beforeMillis <= millis && millis <= afterMillis, "bracketed wall clock");
        long beforeNanos = System.nanoTime();
        long nanos = host.getNanoseconds();
        long afterNanos = System.nanoTime();
        require(nanos - beforeNanos >= 0 && afterNanos - nanos >= 0, "bracketed monotonic clock");
    }

    private static void checkDefaults(system_ host) {
        require(host.getTimezoneOffset() == TimeZone.getDefault().getOffset(System.currentTimeMillis()), "timezone offset");
        require(host.getLocale().equals(Locale.getDefault().toLanguageTag()), "locale");
    }

    private static long bits(double value) { return Double.doubleToRawLongBits(value); }
    private static void require(boolean condition, String subject) {
        if (!condition) throw new AssertionError(subject);
    }
}
