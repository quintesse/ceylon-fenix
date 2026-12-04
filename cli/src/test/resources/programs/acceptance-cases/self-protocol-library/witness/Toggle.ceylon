import ceylon.language { Bits=Binary, Positions=Ordinal, Inverse=Invertible }
shared class Toggle(shared Boolean selected) satisfies Bits<Toggle> {
    shared actual Toggle not => Toggle(!selected);
    shared actual Toggle leftLogicalShift(Integer count) => this;
    shared actual Toggle rightLogicalShift(Integer count) => this;
    shared actual Toggle rightArithmeticShift(Integer count) => this;
    shared actual Toggle and(Toggle other) => other;
    shared actual Toggle or(Toggle other) => this;
    shared actual Toggle xor(Toggle other) => other;
    shared actual Boolean get(Integer position) => selected;
    shared actual Toggle flip(Integer position) => not;
    shared actual Toggle set(Integer position, Boolean enabled) {
        print(enabled);
        return Toggle(enabled);
    }
    Bits<Toggle> receiving(Bits<Toggle> view) { print("receiver"); return view; }
    Boolean flag() { print("flag"); return false; }
    Integer position() { print("position"); return 0; }
    shared Toggle explicit(Bits<Toggle> view)
            => receiving(view).set { bit = flag(); index = position(); };
    shared Toggle inherited(Bits<Toggle> view)
            => receiving(view).set { index = position(); };
}
shared class Counter(shared Integer stored) satisfies Positions<Counter> {
    shared actual Counter successor => Counter(stored + 1);
    shared actual Counter predecessor => Counter(stored - 1);
    shared Counter step(Positions<Counter> view) => view.successor;
}
shared class Ledger(shared Integer amount) satisfies Inverse<Ledger> {
    shared actual Ledger plus(Ledger other) => Ledger(amount + other.amount);
    shared actual Ledger negated => Ledger(-amount);
    shared actual Ledger minus(Ledger other) => Ledger(27);
    shared Ledger through(Inverse<Ledger> left, Ledger other) => left.minus(other);
}
