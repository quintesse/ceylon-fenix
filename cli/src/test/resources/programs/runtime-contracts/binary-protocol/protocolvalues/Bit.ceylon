shared class Bit(shared Boolean stored) satisfies Binary<Bit> {
    shared actual Bit not => complement();

    Bit complement() {
        if (stored) { return Bit(false); }
        return Bit(true);
    }

    shared actual Bit leftLogicalShift(Integer shift) {
        if (shift == 0) { return this; }
        return Bit(false);
    }

    shared actual Bit rightLogicalShift(Integer shift) => leftLogicalShift(shift);

    shared actual Bit rightArithmeticShift(Integer shift) => this;

    shared actual Bit and(Bit other) {
        if (stored) { return other; }
        return this;
    }

    shared actual Bit or(Bit other) {
        if (stored) { return this; }
        return other;
    }

    shared actual Bit xor(Bit other) {
        if (stored) { return other.not; }
        return other;
    }

    shared actual Boolean get(Integer index) => index == 0 && stored;

    shared actual Bit set(Integer index, Boolean bit) {
        if (bit) { print("set.true"); }
        else { print("set.false"); }
        if (index == 0) { return Bit(bit); }
        return this;
    }

    shared actual Bit flip(Integer index) {
        if (index == 0) { return complement(); }
        return this;
    }

    Integer mark(Integer index) {
        print("index");
        return index;
    }

    Boolean markBit(Boolean bit) {
        print("bit");
        return bit;
    }

    Binary<Bit> markReceiver(Binary<Bit> view) {
        print("receiver");
        return view;
    }

    shared Bit clearSelf(Integer index) => clear(mark(index));

    shared Bit setSelf(Integer index) => set(mark(index));

    shared Bit clearThrough(Binary<Bit> view, Integer index) => markReceiver(view).clear(mark(index));

    shared Bit omitted(Binary<Bit> view, Integer index) => markReceiver(view).set(mark(index));

    shared Bit explicit(Binary<Bit> view, Integer index, Boolean bit)
            => markReceiver(view).set(mark(index), markBit(bit));

    shared Bit selfSlot(Binary<Bit> view, Bit other) => view.xor(other);

    shared Boolean readSlot(Binary<Bit> view, Integer index) => view.get(index);
}
