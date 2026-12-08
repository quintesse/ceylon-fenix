import ceylon.language { Floating=Float { render=format }, oldRender=formatFloat }

Integer firstCallableDefault(Integer supplied) {
    print("ordinary first default");
    return supplied + 1;
}

Integer secondCallableDefault(Integer supplied) {
    print("ordinary second default");
    return supplied * 3;
}

Integer otherCallableDefault(Integer supplied) {
    print("ordinary other default");
    return supplied + 10;
}

Integer defaultedCallableA(Integer supplied, Integer left=firstCallableDefault(supplied), Integer right=secondCallableDefault(left))
        => supplied + left + right;

Integer defaultedCallableB(Integer supplied, Integer left=otherCallableDefault(supplied), Integer right=secondCallableDefault(left))
        => supplied + left + right;

shared void withFormatterCallables() {
    withFloatCallables();
    value ranged = render;
    value forwarded = ranged;
    print(forwarded(3.5));
    print(ranged(3.5,2));
    print(ranged(3.5,1,2));
    print(ranged(3.5,1,2,','));
    print(ranged(1234.5,1,2,',',null));
    print(ranged(1234.5,1,2,',',' '));
    String(Float) unary = forwarded;
    String(Float,Integer) binary = ranged;
    String(Float,Integer,Integer) ternary = Float.format;
    String(Float,Integer,Integer,Character) quaternary = ranged;
    String(Float,Integer,Integer,Character,Character?) quinary = ranged;
    String(Float,Integer,Integer,Character,Character) grouped = ranged;
    String(Float,Integer,Integer,Character,Null) ungrouped = ranged;
    print(unary(4.0));
    print(binary(4.0,2));
    print(ternary(4.0,1,2));
    print(quaternary(4.0,2,2,','));
    print(quinary(1234.5,1,2,',','🌟'));
    print(grouped(1234.5,1,2,',',' '));
    print(ungrouped(1234.5,1,2,',',null));
    value legacy = oldRender;
    print(legacy(3.5));
    print(legacy(3.5,1,2,','));
    print(legacy(1234.5,1,2,',',null));
    print(ranged(formatNumber("callable float",1234.5), formatPlaces("callable min",2), formatPlaces("callable max",2),
        formattingEndpoint("callable decimal",'😀'), formatGroup("callable group",'🌟')));
    try {
        print(ranged(formatNumber("callable abrupt float",1.0), formatFailure(), formatPlaces("unreachable callable max",2)));
    } catch (OverflowException failure) {
        print("callable precision failure");
    }
    value ordinaryA = defaultedCallableA;
    value ordinaryB = defaultedCallableB;
    Integer(Integer) oneA = ordinaryA;
    Integer(Integer) oneB = ordinaryB;
    print(oneA(2));
    print(ordinaryA(2,4));
    print(ordinaryA(2,4,5));
    print(oneB(2));
}
