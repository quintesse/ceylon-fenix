import ceylon.language { Real=Float { low=smallest, high=largest, readFloat=parse,
        display=format, least=min, greatest=max, addFloats=sum, multiplyFloats=product } }

shared interface CheckedFloatOperands {
    shared formal Float receiver();
    shared formal Float right();
    shared formal Object argument();
}

shared class CheckedFloatCalls() {
    shared Float construct(Float item) => Real { float=item; };
    shared Float pair(CheckedFloatOperands input) => low { y=input.right(); x=input.receiver(); };
    shared Float otherPair(Float left, Float right) => high(left, right);
    shared Float subtract(CheckedFloatOperands input) => input.receiver().minus { other=input.right(); };
    shared Boolean equal(CheckedFloatOperands input) => input.receiver().equals { that=input.argument(); };
    shared Boolean matches(Float item, Object other) => item.equals(other);
    shared Object forward(Object item) {
        Object saved = item;
        return saved;
    }
    shared Object boxFloat(Float item) => item;
    shared Object boxInteger(Integer item) => item;
    shared Object boxByte(Byte item) => item;
    shared Object boxString(String item) => item;
    shared Object boxCharacter(Character item) => item;
    shared Object boxBoolean(Boolean item) => item;
    shared Float|ParseException parseAlias(String text) => readFloat { string=text; };
    shared String formatAlias(Float item) => display { maxDecimalPlaces=2; float=item; };
    shared Float? minAlias(Array<Float> items) => least { floats=items; };
    shared Float? maxAlias(List<Float> items) => greatest(items);
    shared Float sumAlias(Array<Float> items) => addFloats { floats=items; };
    shared Float productAlias(Array<Float> items) => multiplyFloats(items);
}
