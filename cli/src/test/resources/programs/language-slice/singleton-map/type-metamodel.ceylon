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
    Integer? present = number.item;
    Integer? missing = absent.item;
    print(number.string);
    print(present else -1);
    if (exists item = present) { print(item); }
    print(absent.string);
    print(absent.key);
    print(missing else -1);
    if (exists item = missing) { print(item); } else { print("absent"); }
}
