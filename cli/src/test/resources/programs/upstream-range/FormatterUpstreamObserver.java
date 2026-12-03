import ceylon.language.Character;
import ceylon.language.OverflowException;
import ceylon.language.Range;
import ceylon.language.StringBuilder;
import ceylon.language.finished_;
import ceylon.language.span_;
import consumer.FormatterInputs;
import java.nio.file.Path;

public final class FormatterUpstreamObserver {
    public static void main(String[] args) throws Exception {
        var language = Path.of(args[0]);
        origin(FormatterInputs.class, Path.of(args[1]));
        origin(span_.class, language);
        var formatter = new FormatterInputs();
        check(formatter.repeat("x", 2).equals("xx"), "repeat");
        check(formatter.reverse("a\uD83D\uDE0A").equals("\uD83D\uDE0Aa"), "reverse supplementary text");
        check(formatter.top(-12345.625, 2, 2, '.', Character.instance(',')).equals("-12,345.62"), "top-level format");
        check(formatter.statically(23.5, 2, 2, '.', null).equals("23.50"), "Float.format");
        check(formatter.defaults(1.25).equals("1.25"), "positional defaults");
        check(formatter.namedDefaults(1.25).equals("1.25"), "named defaults");
        var text = new StringBuilder();
        text.append("0.0");
        check(!formatter.digits(text), "text without a digit in 1 through 9");
        text.append("3");
        check(formatter.digits(text), "text containing a matching digit");

        verify(formatter, language, 'a', 'c', 'a', 'b', 'c');
        verify(formatter, language, 'c', 'a', 'c', 'b', 'a');
        verify(formatter, language, 0x1f60a, 0x1f608, 0x1f60a, 0x1f609, 0x1f608);
        verify(formatter, language, 0, 0, 0);
        try {
            formatter.span(0x10ffff, 0x10ffff);
            throw new AssertionError("Expected an upstream Unicode overflow");
        } catch (OverflowException expected) {
            origin(expected.getClass(), language);
            check(expected.getMessage().equals("1114112 is not a possible Unicode code point"), "upstream overflow message");
        }
        System.out.println("upstream FormatterInputs owns real Character ranges and cursors");
    }

    private static void verify(FormatterInputs formatter, Path language, int first, int last, int... expected)
            throws Exception {
        Range<Character> range = formatter.span(first, last);
        var cursor = formatter.cursor(range);
        origin(range.getClass(), language);
        origin(cursor.getClass(), language);
        for (int value : expected)
            check(cursor.next() instanceof Character point && point.intValue() == value, "Character code point " + value);
        check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "canonical Finished");
    }

    private static void origin(Class<?> type, Path archive) throws Exception {
        var source = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        check(java.nio.file.Files.isSameFile(archive, source), type.getName() + " loaded from " + source);
    }

    private static void check(boolean condition, String contract) {
        if (!condition) throw new AssertionError(contract);
    }
}
