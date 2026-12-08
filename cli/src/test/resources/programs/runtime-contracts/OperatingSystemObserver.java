import ceylon.language.operatingSystem_;
import ceylon.language.process_;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class OperatingSystemObserver {
    private record Classification(String property, String expected) {}

    private static void origin(Class<?> type, Path expected) throws Exception {check(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(expected.toRealPath()),type.getName());}
    static void verify(Path runtime, Path observer) throws Exception {
        origin(OperatingSystemObserver.class, observer);
        origin(operatingSystem_.class, runtime);
        origin(process_.class, runtime);
        origin(ceylon.language.String.class, runtime);

        var keys = List.of("os.name", "os.version", "file.separator", "path.separator", "line.separator", "fenix.system.property");
        var saved = new LinkedHashMap<String, String>();
        for (var key : keys) saved.put(key, System.getProperty(key));
        var defaultLocale = Locale.getDefault();
        var formatLocale = Locale.getDefault(Locale.Category.FORMAT);
        var displayLocale = Locale.getDefault(Locale.Category.DISPLAY);
        var newline = System.lineSeparator();

        try {
            // Obtaining the singleton and using another getter must succeed while both separators are absent.
            System.clearProperty("file.separator");
            System.clearProperty("path.separator");
            var system = operatingSystem_.get_();
            check(system == operatingSystem_.get_() && system.getNewline().equals(newline), "initial canonical holder");
            check(system.getName().equals(classify(saved.get("os.name"))), "independent name getter without separators");
            for (var key : keys) property(key, saved.get(key));

            var realName = classify(saved.get("os.name"));
            var realVersion = Objects.requireNonNullElse(saved.get("os.version"), "Unknown");
            check(system.getName().equals(realName) && system.getVersion().equals(realVersion)
                    && system.getNewline().equals(newline)
                    && system.toString().equals("operating system [" + realName + " / " + realVersion + "]"),
                    "actual JVM properties and platform newline");
            for (var key : List.of("file.separator", "path.separator")) {
                java.util.function.Supplier<String> getter = key.equals("file.separator") ? system::getFileSeparator : system::getPathSeparator;
                if (saved.get(key) == null) assertMissing(getter, key, newline);
                else check(getter.get().equals(saved.get(key)), "actual JVM " + key);
            }

            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            for (var example : List.of(new Classification("WIN", "windows"), new Classification("Darwin", "windows"),
                    new Classification("Mac Linux", "mac"), new Classification("Linux FreeBSD", "linux"),
                    new Classification("GNU nix", "unix"), new Classification("FreeBSD", "unix"),
                    new Classification("OpenBSD", "unix"), new Classification("NetBSD", "unix"),
                    new Classification("SunOS", "unix"), new Classification("Solaris", "other"),
                    new Classification("", "other"), new Classification(null, "other"))) {
                property("os.name", example.property());
                check(system.getName().equals(example.expected()), "classification of " + example.property());
            }
            check(ceylon.language.String.getLowercased("\u0130").equals("i\u0307"), "native dotted-I combination");

            property("os.name", "Linux FreeBSD");
            property("os.version", "version-233");
            check(system.getVersion().equals("version-233")
                    && system.toString().equals("operating system [linux / version-233]"), "distinctive version and rendering");
            property("os.name", "Mac Linux");
            property("os.version", "");
            check(system.getVersion().isEmpty() && system.toString().equals("operating system [mac / ]"), "empty version");
            property("os.version", null);
            check(system.getVersion().equals("Unknown") && system.toString().equals("operating system [mac / Unknown]"),
                    "missing version");
            check(operatingSystem_.get_() == system, "same instance after changes");

            try {
                for (var value : List.of("<file>", "")) {
                    property("file.separator", value);
                    check(system.getFileSeparator().equals(value), "raw file separator");
                }
                property("file.separator", null);
                check(system.getVersion().equals("Unknown"), "unrelated getter after removing file separator");
                assertMissing(system::getFileSeparator, "file.separator", newline);
            } finally {
                property("file.separator", saved.get("file.separator"));
            }
            try {
                for (var value : List.of("<path>", "")) {
                    property("path.separator", value);
                    check(system.getPathSeparator().equals(value), "raw path separator");
                }
                property("path.separator", null);
                check(system.getName().equals("mac"), "unrelated getter after removing path separator");
                assertMissing(system::getPathSeparator, "path.separator", newline);
            } finally {
                property("path.separator", saved.get("path.separator"));
            }
            property("line.separator", "<invalid newline>");
            check(system.getNewline().equals(newline), "JVM newline is independent of later property changes");

            var key = "fenix.system.property";
            property(key, null);
            check(process_.get_().propertyValue("") == null && process_.get_().propertyValue(key) == null, "empty and missing property keys");
            property(key, "present");
            check(process_.get_().propertyValue(key).toString().equals("present"), "Java property value bridge");
        } finally {
            for (var key : keys) property(key, saved.get(key));
            Locale.setDefault(defaultLocale);
            Locale.setDefault(Locale.Category.FORMAT, formatLocale);
            Locale.setDefault(Locale.Category.DISPLAY, displayLocale);
        }
    }

    private static String classify(String host) {
        if (host == null) return "other";
        var normalized = host.toLowerCase(Locale.ROOT);
        if (normalized.contains("win")) return "windows";
        if (normalized.contains("mac")) return "mac";
        if (normalized.contains("linux")) return "linux";
        return List.of("nix", "freebsd", "openbsd", "netbsd", "sunos").stream().anyMatch(normalized::contains)
                ? "unix" : "other";
    }

    private static void assertMissing(java.util.function.Supplier<String> getter, String key, String newline) {
        try {
            getter.get();
            throw new AssertionError("missing separator passed the source assertion: " + key);
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().equals("Assertion failed" + newline + "\tviolated exists result \n"
                    + "            = process.propertyValue(\"" + key + "\")"), "located original assertion text: " + key);
        }
    }

    private static void property(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
