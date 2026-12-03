Boolean mark(String label, Boolean answer) { print(label); return answer; }
Whole tagged(String label, Integer n) { print(label); return Whole(n); }
Integer ipow(Integer n, Integer exponent) {
    variable Integer p=1; variable Integer i=0;
    while (i<exponent) { p=p*n; i=i+1; }
    return p;
}
class Whole(shared Integer n) satisfies Number<Whole> {
    shared actual Whole plus(Whole other) => tagged("plus", n+other.n);
    shared actual Whole negated => tagged("negated",-n);
    shared actual Whole times(Whole other) => Whole(n*other.n);
    shared actual Whole divided(Whole other) => Whole(n/other.n);
    shared actual Boolean positive => mark("positive",n>0);
    shared actual Boolean negative => mark("negative",n<0);
    shared actual Whole fractionalPart => Whole(0);
    shared actual Whole wholePart => this;
    shared actual Whole timesInteger(Integer k) => Whole(n*k);
    shared actual Whole plusInteger(Integer k) => Whole(n+k);
    shared actual Whole powerOfInteger(Integer k) => Whole(ipow(n,k));
}
Number<Whole> view(Whole x) => x;
shared void run() {
    value x=Whole(2); value y=Whole(-3);
    print(view(x).magnitude === x); print(view(y).magnitude.n);
    print(view(x).sign); print(view(y).sign); print(view(Whole(0)).sign);
    print(view(tagged("left",2)).compare(tagged("right",3))===smaller);
    print((x<=>Whole(2))===equal); print(x>y);
    print(view(x).fractionalPart.n); print(view(x).wholePart===x);
    print(view(x).timesInteger(3).n); print(view(x).plusInteger(3).n);
    print(view(x).powerOfInteger(3).n);
}
