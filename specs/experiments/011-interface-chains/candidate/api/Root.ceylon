shared interface Root {
    shared formal Integer size;
    shared default String caption => "root";
    shared default Boolean empty => size==0;
    shared default Integer weight(Integer n) => size+n;
    shared String report() => caption;
    shared Boolean vacant() => empty;
    shared Integer observed(Integer n) => weight(n);
    shared Root self() => this;
}

shared interface Child satisfies Root {
    shared actual default String caption => "child";
    shared actual default Boolean empty => size==0;
    shared actual default Integer weight(Integer n) => size+n+10;
}

shared interface Leaf satisfies Child {
    shared actual String caption => "leaf";
}
