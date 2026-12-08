Integer fixedValue(Integer marker, String tag, Boolean trace) {
    if (trace && tag != "") { print(marker); }
    return marker;
}
Integer(Integer,String) escapedFixed(Integer offset) => (Integer number,String text) => offset + number;
[Integer,String] fixedInput(Integer marker) => [fixedValue(marker, "input", true), "text"];

String? fixedText(Integer marker, Boolean present) {
    print(marker);
    return present then "present" else null;
}

Integer? fixedMaybe(Integer marker, Boolean trace) {
    if (trace) { print(marker); }
    if (marker>0) { return marker; }
    return null;
}

Integer fixedNestedRead([Integer] source, Boolean read) => read then source[0] else -1;

void fixedNestedObserve([Integer] source, Boolean report) {
    if (report) { print(source[0]); }
}

void ordinaryArgumentSequences() {
    value escaped = escapedFixed(fixedValue(61, "function", true));
    value arguments = fixedInput(62);
    value saved = arguments;
    print(escaped(*saved));
    print(apply { args = fixedInput(64); f = escapedFixed(fixedValue(65, "function", true)); });
    print(unflatten(escaped)(saved));
    print(apply(() => 9, []));
    print(apply((Integer one) => one, [10]));
    print(apply((Integer a,Integer b,Integer c) => a*100 + b*10 + c, [1,2,3]));
    print(apply((Integer a,Integer b,Integer c,Integer d) => a*1000 + b*100 + c*10 + d, [1,2,3,4]));
    print(apply((Integer a,Integer b,Integer c,Integer d,Integer e) => a+b+c+d+e, [1,2,3,4,5]));
    print(apply((Integer? n) => n else -1, [null]));
    print(escaped(*saved));
    value optional = unflatten(fixedText);
    value forwarded = optional;
    print(forwarded([81,true]) else "absent");
    print(forwarded([82,false]) else "absent");
    String(String?) describe = (String? input) => input else "absent";
    print(apply(describe, ["spread"]));
    print(describe(fixedText(83,true)));
    print(describe(fixedText(84,false)));
    Integer([Integer],Boolean) readNested = ([Integer] source, Boolean take) => take then source[0] else 0;
    value supplied = [[85],true];
    print(apply(readNested,supplied));
    [Integer]([Integer],Boolean) echo = ([Integer] source, Boolean take) => [take then source[0] else 0];
    value result = apply(echo,[[86],true]);
    value savedResult = result;
    print(savedResult[0]);
    value unflattened = unflatten(echo)([[87],true]);
    print(unflattened[0]);
    Integer?([Integer?],Boolean) nullableNested = ([Integer?] source, Boolean read) {
        if (read) { return source[0]; }
        return null;
    };
    value presentResult = apply(nullableNested,[[91],true]);
    value absentResult = apply(nullableNested,[[null],true]);
    print(presentResult else -1);
    print(absentResult else -1);
    Integer(Integer?) inspect = (Integer? item) => item else -1;
    print(apply(inspect,[92]));
    print(inspect(fixedMaybe(93,true)));
    print(inspect(fixedMaybe(-94,true)));
    Integer([Integer],Boolean) throughHelper = ([Integer] source, Boolean read) => fixedNestedRead(source,read);
    print(apply(throughHelper,[[95],true]));
    print(fixedNestedRead([96],true));
    Integer([Integer],Boolean) observed = ([Integer] source, Boolean report) {
        fixedNestedObserve(source,report);
        return 98;
    };
    print(apply(observed,[[97],true]));
    fixedNestedObserve([99],true);
}
