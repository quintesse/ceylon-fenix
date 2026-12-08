import ceylon.language { decimalText=formatFloat, Real=Float }

shared class FormatterInputs() {
    shared String repeat(String text, Integer times) => text.repeat(times);
    shared String reverse(String text) => text.reversed;
    shared Range<Character> span(Character first, Character last) => first..last;
    shared Iterator<Character> cursor(Range<Character> span) => span.iterator();
    shared Boolean digits(StringBuilder builder) => builder.containsAny('1'..'9');
    shared String top(Float number, Integer min, Integer max, Character decimal, Character? thousands)
            => decimalText(number, min, max, decimal, thousands);
    shared String statically(Float number, Integer min, Integer max, Character decimal, Character? thousands)
            => Real.format { thousandsSeparator=thousands; decimalSeparator=decimal;
                float=number; maxDecimalPlaces=max; minDecimalPlaces=min; };
    shared String defaults(Float number) => decimalText(number);
    shared String namedDefaults(Float number) => Real.format { float=number; maxDecimalPlaces=2; };
}
