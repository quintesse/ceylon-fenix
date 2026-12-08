import ceylon.language { decimalText=formatFloat, Real=Float }

String formatFloat(Float number) => "local formatter";

Float formatNumber(String label, Float number) {
    print(label);
    return number;
}

Integer formatPlaces(String label, Integer places) {
    print(label);
    return places;
}

Character? formatGroup(String label, Character? point) {
    print(label);
    return point;
}

Integer formatFailure() {
    print("abrupt precision");
    throw OverflowException("precision failure");
}

shared void withFormatter() {
    withFormatterInputs();
    print(formatFloat(1.0));
    print(decimalText(1234.5));
    print(decimalText { decimalSeparator=','; float=-1234.5; });
    print(Real.format(formatNumber("positional float", -0.0),
        formatPlaces("positional min", 2), formatPlaces("positional max", 2),
        formattingEndpoint("positional decimal", '😀'), formatGroup("positional group", null)));
    print(Real.format {
        thousandsSeparator=formatGroup("named group", '🌟');
        float=formatNumber("named float", -1234.5);
        maxDecimalPlaces=formatPlaces("named max", 2);
        decimalSeparator=formattingEndpoint("named decimal", '😀');
        minDecimalPlaces=formatPlaces("named min", 2);
    });
    print(Real.format(0.0 / 0.0));
    print(decimalText(-1.0 / 0.0));
    try {
        print(decimalText {
            float=formatNumber("abrupt float", 1.0);
            maxDecimalPlaces=formatFailure();
            minDecimalPlaces=formatPlaces("unreachable", 2);
        });
    } catch (OverflowException failure) {
        print("precision failure");
    }
}
