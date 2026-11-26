shared class FormatterInputs() {
    shared String repeat(String text, Integer times) => text.repeat(times);
    shared String reverse(String text) => text.reversed;
    shared Range<Character> span(Character first, Character last) => first..last;
    shared Iterator<Character> cursor(Range<Character> span) => span.iterator();
    shared Boolean digits(StringBuilder builder) => builder.containsAny('1'..'9');
}
