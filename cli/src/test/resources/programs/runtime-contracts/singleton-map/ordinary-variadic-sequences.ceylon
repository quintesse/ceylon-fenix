Integer applyVariadicArgument(Integer valueInput, Boolean observe) {
    if (observe) { print(valueInput); }
    return valueInput;
}

Integer[] makeVariadicTail(Integer* values) => values;
Integer namedVariadicArgument(Integer first, Integer* rest) => first + (rest[0] else 100);

void ordinaryVariadicSequences() {
    value zero = (Integer* tail) => tail[0] else 100;
    value one = (Integer head, Integer* tail) => head + (tail[0] else 200);
    value two = (Integer first, Integer second, Integer* tail) => first+second+(tail[0] else 200);
    value three = (Integer a, Integer b, Integer c, Integer* tail) => a+b+c+(tail[0] else 300);
    value four = (Integer a, Integer b, Integer c, Integer d, Integer* tail) => a+b+c+d+(tail[0] else 400);
    value nonemptyTail = (Integer+ tail) => tail[0];
    Integer[] emptyArgs = [];
    print(zero(*emptyArgs));
    print(zero(*[1,2]));
    print(apply(one,[20]));
    print(apply(one,[20,2]));
    print(two(*[1,2,3]));
    print(apply(three,[10,20,30,4]));
    print(apply(four,[10,20,30,40]));
    print(unflatten(four)([10,20,30,40,5]));
    print(nonemptyTail(*[8]));
    Integer(Integer) compatible = zero;
    print(apply(compatible,[9]));
    print(compatible(applyVariadicArgument(21,true)));

    value retainedTail = 9..11;
    value tuple = [1,2,*retainedTail];
    print(tuple.size);
    print(tuple.span(0,1).size);
    for (item in tuple[1..3]) { print(item); }
    for (item in tuple.span { end=applyVariadicArgument(1,true); from=applyVariadicArgument(3,true); }) { print(item); }
    for (item in tuple.spanFrom(3)) { print(item); }
    print(tuple.spanFrom(10).empty);
    Integer[] none = [];
    print(none.spanFrom(1).empty);

    value named = namedVariadicArgument;
    print(apply(named,[5,7]));
    print(named(*[5]));
    print(unflatten(named)([5,9]));
    print(namedVariadicArgument(11,2));
    print(namedVariadicArgument(11));
    Integer[] tail = makeVariadicTail(2,3);
    print(namedVariadicArgument(11,*tail));
    print(namedVariadicArgument(11,1,*tail));
}
