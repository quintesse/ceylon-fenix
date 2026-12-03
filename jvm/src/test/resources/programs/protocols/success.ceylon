class Factor(shared Integer n) satisfies Numeric<Factor> {
    shared actual Factor plus(Factor x) => Factor(n+x.n);
    shared actual Factor negated => Factor(-n);
    shared actual Factor times(Factor x) => Factor(n*x.n);
    shared actual Factor divided(Factor x) => Factor(n/x.n);
}
class Whole(shared Integer n)
        satisfies Integral<Whole> & Exponentiable<Whole,Factor> {
    shared actual String string => "w``n``";
    shared actual Whole plus(Whole x) => Whole(n+x.n);
    shared actual Whole negated => Whole(-n);
    shared actual Whole times(Whole x) => Whole(n*x.n);
    shared actual Whole divided(Whole x) => Whole(n/x.n);
    shared actual Boolean positive => n>0;
    shared actual Boolean negative => n<0;
    shared actual Whole fractionalPart => Whole(0);
    shared actual Whole wholePart => this;
    shared actual Whole timesInteger(Integer k) => Whole(n*k);
    shared actual Whole plusInteger(Integer k) => Whole(n+k);
    shared actual Whole powerOfInteger(Integer k) => Whole(n^k);
    shared actual Whole remainder(Whole x) => Whole(n%x.n);
    shared actual Boolean zero => n==0;
    shared actual Boolean unit => n==1;
    shared actual Whole neighbour(Integer by) => Whole(n+by);
    shared actual Integer offset(Whole x) => n-x.n;
    shared actual Whole power(Factor x) => Whole(n^x.n);
}
class Word(shared Integer n) satisfies Binary<Word> {
    shared actual Word not => Word(n.not);
    shared actual Word leftLogicalShift(Integer k) => Word(n.leftLogicalShift(k));
    shared actual Word rightLogicalShift(Integer k) => Word(n.rightLogicalShift(k));
    shared actual Word rightArithmeticShift(Integer k) => Word(n.rightArithmeticShift(k));
    shared actual Word and(Word x) => Word(n.and(x.n));
    shared actual Word or(Word x) => Word(n.or(x.n));
    shared actual Word xor(Word x) => Word(n.xor(x.n));
    shared actual Boolean get(Integer i) => n.get(i);
    shared actual Word set(Integer i, Boolean bit) {
        print(bit);
        return Word(n.set(i,bit));
    }
    shared actual Word flip(Integer i) => Word(n.flip(i));
}
class Vec(shared Float x) satisfies Scalable<Float,Vec> {
    shared actual Vec scale(Float k) { print("scale"); return Vec(k*x); }
}
Float factor() { print("factor"); return 2.0; }
Scalable<Float,Vec> vector() { print("vector"); return Vec(3.0); }
shared void run() {
    Integral<Whole> i=Whole(-7);
    print(i.modulo(Whole(3)).n); print(Whole(3).divides(Whole(12)));
    Ordinal<Whole> o=Whole(4); print(o.successor.n);
    Enumerable<Whole> e=Whole(4); print(e.predecessor.n); print(e.offsetSign(Whole(9)));
    Exponentiable<Whole,Factor> p=Whole(2); print((p^Factor(4)).n);
    Binary<Word> w=Word(3); print(w.clear(1).n); print(w.set(2).n);
    print((factor() ** vector()).x);
    variable Byte b=255.byte; print((b++).unsigned); print(b.unsigned);
    b|=128.byte; print(b.signed); print(b.rightLogicalShift(1).unsigned);
    print(b.rightArithmeticShift(1).unsigned);
    print((-1).rightLogicalShift(1)); print(Byte(255).hash);
    Integral<Integer> ii=7; print(ii.modulo(3));
    Binary<Byte> bb=b; print(bb.clear(7).unsigned);
}
