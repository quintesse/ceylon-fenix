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

    Entry<String,Integer?> number = Entry("n",17);
    Entry<Integer,Integer?> absent = 17->null;
    print(number.string);
    print(number.item else -1);
    if (exists item = number.item) { print(item); }
    print(absent.string);
    print(absent.key);
    print(absent.item else -1);
    if (exists item = absent.item) { print(item); } else { print("absent"); }
}
