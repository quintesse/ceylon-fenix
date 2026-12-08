Byte measuredByte(Byte byteValue, String label) {
    print(label);
    return byteValue;
}

Integer measuredIndex(Integer index) {
    print("index");
    return index;
}

shared void run() {
    value wrapped = Byte(255);
    value again = Byte(-1);
    value high = Byte(128);
    print(wrapped.signed);
    print(wrapped.unsigned);
    print(high.hash);
    print(Byte(-9223372036854775808).signed);
    print(Byte(9223372036854775807).signed);
    print(wrapped == again && again == wrapped && wrapped.equals(again));
    print(wrapped != high && !wrapped.equals(high)
            && wrapped != -1 && -1 != wrapped && wrapped != -1.0 && -1.0 != wrapped);
    print(wrapped.equals(-1));
    print((-1).equals(wrapped));
    print(wrapped.equals(-1.0));
    print((-1.0).equals(wrapped));
    print(42 == 42.0 && 42.0 == 42 && 42.hash == 42.0.hash);
    print(high.rightLogicalShift(9223372036854775807).unsigned);
    print(high.rightArithmeticShift(-9223372036854775808).signed);
    print(high.leftLogicalShift(1).unsigned);
    print(high.get(-1));
    print(high.get(7));
    print(high.get(8));
    print(high.set(measuredIndex(0)).unsigned);
    print(high.set(measuredIndex(7), false).unsigned);

    Binary<Byte> bits = measuredByte(high, "binary receiver");
    print(bits.set(measuredIndex(0)).unsigned);
    print(bits.set(measuredIndex(7), false).unsigned);
    print(bits.clear(measuredIndex(7)).unsigned);
    print(bits.xor(measuredByte(Byte(129), "binary operand")).unsigned);
    value bound = bits.set;
    print(bound(measuredIndex(1)).unsigned);
    Summable<Byte> addition = measuredByte(wrapped, "sum receiver");
    print(addition.plus(measuredByte(Byte(2), "sum operand")).unsigned);
    Invertible<Byte> subtraction = Byte(0);
    print(subtraction.minus(measuredByte(Byte(1), "minus operand")).unsigned);
    print(subtraction.negated.unsigned);
    Enumerable<Byte> cyclic = wrapped;
    Ordinal<Byte> ordinal = cyclic;
    print(ordinal.successor.unsigned);
    print(ordinal.predecessor.unsigned);
    print(cyclic.neighbour(1).unsigned);
    print(cyclic.offset(measuredByte(Byte(0), "offset operand")));
    print(cyclic.offsetSign(again));
    print(cyclic.offsetSign(high));
    {Byte+} bytes = {wrapped, high};
    for (item in bytes) {
        print(item.unsigned);
    }
}
