import ceylon.language { add=plus, multiply=times }
class Whole(shared Integer n) satisfies Numeric<Whole> {
    shared actual Whole plus(Whole other) {
        print("add"); return Whole(n + other.n);
    }
    shared actual Whole negated => taggedWhole("neg", -n);
    shared actual Whole times(Whole other) {
        print("mul"); return Whole(n * other.n);
    }
    shared actual Whole divided(Whole other) {
        print("div"); return Whole(n / other.n);
    }
}
Whole taggedWhole(String label, Integer n) { print(label); return Whole(n); }
Numeric<Whole> numeric(Whole x) => x;
Invertible<Whole> invertible(Whole x) => x;
Summable<Whole> summable(Whole x) => x;
Multiplicable<Whole> multiplicable(Whole x) => x;
void specRun() {
    value x = Whole(12);
    value y = Whole(3);
    print((numeric(taggedWhole("left",12)) - taggedWhole("right",3)).n);
    print(invertible(x).minus(y).n);
    print((summable(x) + y).n);
    print((multiplicable(x) * y).n);
    print((numeric(x) / y).n);
    print((-invertible(y)).n);
    value positive = +invertible(x);
    print(positive === x);
    value product = multiply<Whole>;
    print(product(x,y).n);
    print(add(x,y).n);
}

class Pick() satisfies Numeric<Pick> {
    shared actual Pick plus(Pick other) => other;
    shared actual Pick negated => this;
    shared actual Pick times(Pick other) => other;
    shared actual Pick divided(Pick other) => other;
    shared actual Pick minus(Pick other) { print("override"); return other; }
}
class AddOnly() satisfies Summable<AddOnly> { shared actual AddOnly plus(AddOnly other) => other; }
class MultiplyOnly() satisfies Multiplicable<MultiplyOnly> { shared actual MultiplyOnly times(MultiplyOnly other) => other; }
Whole captured(Whole x) {print("capture");return x;}
T renamedAdd<T>(T x,T y) given T satisfies Summable<T> => x+y;
T renamedTimes<T>(T x,T y) given T satisfies Numeric<T> => x*y;
shared void run() {
    specRun();
    value x=Whole(12); value y=Whole(3);
    Summable<Whole> sum=x; Invertible<Whole> inv=x; Multiplicable<Whole> product=x; Numeric<Whole> num=x;
    print(sum.plus(y).n); print(inv.negated.n); print(product.times(y).n); print(num.divided(y).n);
    Whole(Whole) bound=invertible(captured(x)).minus; print("bound ready"); print(bound(y).n); print(bound(y).n);
    print((+captured(x))===x);
    value pick=Pick(); Numeric<Pick> pickView=Pick(); Invertible<Pick> inverseView=pickView;
    print((pickView-pick)===pick); print(inverseView.minus(pick)===pick);
    value addOnly=AddOnly(); print(plus(addOnly,addOnly)===addOnly);
    value addRef=plus<AddOnly>; print(addRef(addOnly,addOnly)===addOnly);
    value multiplyOnly=MultiplyOnly(); print((multiplyOnly*multiplyOnly)===multiplyOnly);
    print(plus<Pick>(pick,pick)===pick); print(times(pick,pick)===pick);
    print(renamedAdd(x,y).n); print(renamedTimes<Whole>(x,y).n);
    print(2+3); print(8-2); print(3*4); print(8/2); print(-2); print(+2); print("a"+"b");
}
