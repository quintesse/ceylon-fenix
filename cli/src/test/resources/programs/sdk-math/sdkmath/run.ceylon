import ceylon.math.whole { wholeNumber }
import ceylon.math.decimal { decimalNumber }

shared void run() {
    value power = wholeNumber(2) ^ wholeNumber(100);
    assert (power.string == "1267650600228229401496703205376");
    value quotient = decimalNumber(7) / decimalNumber(2);
    assert (quotient == decimalNumber(3.5));
    print("math: " + power.string + " / " + quotient.string);
}
