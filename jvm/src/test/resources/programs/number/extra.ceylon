interface Ordered<T> of T satisfies Numeric<T>&Comparable<T> given T satisfies Ordered<T> {
    shared default T absolute => below then negated else this of T;
    shared default Integer direction => if(above) then 1 else if(below) then -1 else 0;
    shared formal Boolean above;shared formal Boolean below;
    shared formal T fraction;shared formal T whole;
    shared formal T multiplyInt(Integer n);shared formal T addInt(Integer n);shared formal T powInt(Integer n);
    shared actual default Comparison compare(T other)=>let(difference=this-other) if(difference.above) then larger else if(difference.below) then smaller else equal;
}
class Renamed(shared Integer n) satisfies Ordered<Renamed> {
    shared actual Renamed plus(Renamed other) => Renamed(n+other.n);
    shared actual Renamed negated => Renamed(-n);
    shared actual Renamed times(Renamed other) => Renamed(n*other.n);
    shared actual Renamed divided(Renamed other) => Renamed(n/other.n);
    shared actual Boolean above => n>0;
    shared actual Boolean below => n<0;
    shared actual Renamed fraction => Renamed(0);
    shared actual Renamed whole => this;
    shared actual Renamed multiplyInt(Integer k) => Renamed(n*k);
    shared actual Renamed addInt(Integer k) => Renamed(n+k);
    shared actual Renamed powInt(Integer k) => Renamed(ipow(n,k));
}
class Difference(shared Integer n) satisfies Number<Difference> {
    shared actual Difference minus(Difference other) {print("difference");return Difference(-9);}
    shared actual Difference plus(Difference other) => Difference(n+other.n);
    shared actual Difference negated => Difference(-n);
    shared actual Difference times(Difference other) => Difference(n*other.n);
    shared actual Difference divided(Difference other) => Difference(n/other.n);
    shared actual Boolean positive => mark("positive",n>0);
    shared actual Boolean negative => mark("negative",n<0);
    shared actual Difference fractionalPart => Difference(0);
    shared actual Difference wholePart => this;
    shared actual Difference timesInteger(Integer k) => Difference(n*k);
    shared actual Difference plusInteger(Integer k) => Difference(n+k);
    shared actual Difference powerOfInteger(Integer k) => Difference(ipow(n,k));
}
class NonReflexive(shared Integer n) satisfies Number<NonReflexive> {
    shared actual Boolean equals(Object other){print("equals ``n``");return false;}
    shared actual Comparison compare(NonReflexive other){print("unexpected comparison");return larger;}
    shared actual NonReflexive minus(NonReflexive other) {print("difference");return NonReflexive(-9);}
    shared actual NonReflexive plus(NonReflexive other) => NonReflexive(n+other.n);
    shared actual NonReflexive negated => NonReflexive(-n);
    shared actual NonReflexive times(NonReflexive other) => NonReflexive(n*other.n);
    shared actual NonReflexive divided(NonReflexive other) => NonReflexive(n/other.n);
    shared actual Boolean positive => mark("positive",n>0);
    shared actual Boolean negative => mark("negative",n<0);
    shared actual NonReflexive fractionalPart => NonReflexive(0);
    shared actual NonReflexive wholePart => this;
    shared actual NonReflexive timesInteger(Integer k) => NonReflexive(n*k);
    shared actual NonReflexive plusInteger(Integer k) => NonReflexive(n+k);
    shared actual NonReflexive powerOfInteger(Integer k) => NonReflexive(ipow(n,k));
}
class Override(shared Integer n) satisfies Number<Override> {
    shared actual Override magnitude=>overrideMagnitude(this);
    shared actual Integer sign=>tick();
    shared actual Comparison compare(Override other) {print("override");return larger;}
    shared actual Override plus(Override other) => Override(n+other.n);
    shared actual Override negated => Override(-n);
    shared actual Override times(Override other) => Override(n*other.n);
    shared actual Override divided(Override other) => Override(n/other.n);
    shared actual Boolean positive => n>0;
    shared actual Boolean negative => n<0;
    shared actual Override fractionalPart => Override(0);
    shared actual Override wholePart => this;
    shared actual Override timesInteger(Integer k) => Override(n*k);
    shared actual Override plusInteger(Integer k) => Override(n+k);
    shared actual Override powerOfInteger(Integer k) => Override(ipow(n,k));
}

Override overrideMagnitude(Override x){print("magnitude override");return x;}
Number<Override> overrideView(Override x) {print("receiver");return x;}
Integer tick(){print("tick");return 3;}
Comparison nestedChoice(Boolean first,Boolean second)=>if(first) then larger else if(second) then smaller else equal;
Integer existsScalar(String? text)=>if(exists text) then 1 else 0;
String existsText(String? text)=>if(exists text) then text else "none";
void extra(){
    value no=NonReflexive(1);value other=NonReflexive(2);print(smallest(no,other)===other);
    print(nestedChoice(false,true)===smaller);print(nestedChoice(true,false)===larger);print(nestedChoice(false,false)===equal);
    print(existsScalar(null));print(existsScalar("x"));print(existsText(null));print(existsText("kept"));
    value d=Difference(4);print(d.compare(Difference(1))===smaller);
    value r=Renamed(-2);Ordered<Renamed> renamed=r;
    print(renamed.absolute.n);print(renamed.direction);print(renamed.compare(Renamed(3))===smaller);
    print(renamed.fraction.n);print(renamed.whole===r);print(renamed.multiplyInt(3).n);print(renamed.addInt(3).n);print(renamed.powInt(2).n);

    value x=Override(2);value y=Override(3);
    Number<Override> num=x;Comparable<Override> ord=x;
    print(num.magnitude===x);print(num.sign);print(let(item=x) item===x);
    print(num.compare(y)===larger);print((num<=>y)===larger);print(ord.largerThan(y));
    value method=overrideView(x).plusInteger;print(method(3).n);print(method(4).n);
    print(times(x,y).n);print(smallest(x,y)===x);
    print(let(v=tick()) v+v);print(let(unused=tick()) 7);
    print(let(v=2) let(w=3) w);print(let(v=4) v);
}
