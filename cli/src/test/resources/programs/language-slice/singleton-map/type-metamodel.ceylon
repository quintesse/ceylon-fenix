import ceylon.language.meta { literal=typeLiteral }

shared void run() {
    value first = literal<Nothing>();
    value again = literal<Nothing>();
    print(first.string);
    print(first == again);
    print(first.typeOf(null));
    print(first.exactly(again));
    print(first.supertypeOf(again));
    print(first.subtypeOf(again));
    print(first.union<Nothing>(again) == again);
    print(first.intersection<Nothing>(again) == first);
}
