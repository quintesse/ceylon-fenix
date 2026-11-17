import ceylon.language { asc=increasing, desc=decreasing, chain=comparing, add=plus, multiply=times }
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("compare");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Comparable<Rank> viewed(Rank rank) => rank;
class Marked() satisfies Comparable<Marked> {
    shared actual Comparison compare(Marked other) { print("compare marked"); return equal; }
    shared actual Boolean smallerThan(Marked other) { print("override"); return false; }
}
Rank mark(String label, Integer n) { print(label); return Rank(n); }
class Natural(shared Integer n) satisfies Comparable<Natural> {
    shared actual Comparison compare(Natural other) {
        print(n); if(n<other.n){return smaller;} if(n>other.n){return larger;} return equal;
    }
}
Natural naturalMark(String label,Integer n) {print(label);return Natural(n);}
class Score(shared String label,shared Integer n,shared Boolean reflexive) satisfies Comparable<Score> {
    shared actual Boolean equals(Object that) {print("eq " + label);return reflexive;}
    shared actual Comparison compare(Score other) {
        print("cmp " + label);if(n<other.n){return smaller;}if(n>other.n){return larger;}return equal;
    }
}
Score scoreMark(String tag,Score score) {print(tag);return score;}
class ProjectedRank(shared Integer n) satisfies Comparable<ProjectedRank> {
    shared actual Comparison compare(ProjectedRank other) {
        print("cmp ``n`` ``other.n``");
        if(n<other.n){return smaller;}if(n>other.n){return larger;}return equal;
    }
}
class Row(shared String label,shared ProjectedRank rank){}
ProjectedRank(Row) choose(String tag) {print("make "+tag);return (Row row){print(tag+" "+row.label);return row.rank;};}
Row projectMark(String label,Integer n) {print("arg "+label);return Row(label,ProjectedRank(n));}
T echo<T>(T x) {print("echo");return x;}
class ChainRank(shared Integer n) satisfies Comparable<ChainRank> {
    shared actual Comparison compare(ChainRank other) {
        if(n<other.n){return smaller;}if(n>other.n){return larger;}return equal;
    }
}
class ChainRow(shared ChainRank primary,shared ChainRank secondary){}
ChainRank first(ChainRow r){print("first ``r.primary.n``");return r.primary;}
ChainRank second(ChainRow r){print("second ``r.secondary.n``");return r.secondary;}
Comparison(ChainRow,ChainRow) install(String label,Comparison(ChainRow,ChainRow) fn){print("make "+label);return fn;}
ChainRow row(String label,Integer a,Integer b){print(label);return ChainRow(ChainRank(a),ChainRank(b));}
shared void run() {
    numberRun();
    numericRun();
    value low = Rank(1);
    value high = Rank(2);
    print(viewed(low).compare(high).string);
    print(viewed(high).largerThan(low));
    print(low.smallerThan(high));
    print(viewed(low).notSmallerThan(low));
    print(high.notLargerThan(low));
    print((viewed(mark("left",1)) <=> mark("right",2)).reversed.string);
    print(Rank(2) > Rank(1));
    print(viewed(Rank(1)) <= Rank(1));
    print(Rank(1) >= Rank(2));
    print(Marked() < Marked());
    print(false && mark("skip",1) < Rank(2));
    print(asc(naturalMark("left",1),naturalMark("right",2)) === smaller);
    print(desc<Natural>(naturalMark("left",1),naturalMark("right",2)) === larger);
    print(asc(Natural(2),Natural(2)) === equal);
    value lo=Score("lo",1,true);value hi=Score("hi",2,true);value tie=Score("tie",1,true);value odd=Score("odd",3,false);
    print(smallest(scoreMark("left",hi),scoreMark("right",lo))===lo);
    print(largest(lo,hi)===hi);print(smallest(lo,tie)===lo);print(largest(lo,tie)===lo);
    print(smallest(odd,hi)===hi);print(largest(odd,hi)===hi);
    value up=byIncreasing(choose("up"));
    value down=byDecreasing<Row,ProjectedRank>(choose("down"));
    print("ready");
    print(up(projectMark("L",1),projectMark("R",2))===smaller);
    print(down(projectMark("L",1),projectMark("R",2))===larger);
    print(up(projectMark("A",3),projectMark("B",3))===equal);
    value x=ProjectedRank(1);value y=ProjectedRank(2);
    value keep=identity<ProjectedRank>;value back=decreasing<ProjectedRank>;
    value factory=byIncreasing<Row,ProjectedRank>;value note=echo<ProjectedRank>;
    print("references ready");print(identity(x)===x);print(keep(y)===y);print(identity<String>("text"));
    print(note(x)===x);print(back(x,y)===larger);
    value order=factory(choose("ref"));print(order(Row("x",x),Row("y",y))===smaller);
    value firstThenSecond=chain<ChainRow>(install("one",byIncreasing(first)),install("two",byDecreasing(second)));
    value emptyOrder=chain<ChainRow>();
    print("ready");
    print(firstThenSecond(row("L",1,4),row("R",2,8)).string);
    print(firstThenSecond(row("L",2,3),row("R",2,8)).string);
    print(firstThenSecond(row("L",2,8),row("R",2,8)).string);
    print(emptyOrder(row("L",1,4),row("R",2,8)).string);
}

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

void numericRun() {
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

Boolean numberMark(String label, Boolean answer) { print(label); return answer; }
NumberWhole numberTagged(String label, Integer n) { print(label); return NumberWhole(n); }
Integer numberPower(Integer n, Integer exponent) {
    variable Integer p=1; variable Integer i=0;
    while (i<exponent) { p=p*n; i=i+1; }
    return p;
}
class NumberWhole(shared Integer n) satisfies Number<NumberWhole> {
    shared actual NumberWhole plus(NumberWhole other) => numberTagged("plus", n+other.n);
    shared actual NumberWhole negated => numberTagged("negated",-n);
    shared actual NumberWhole times(NumberWhole other) => NumberWhole(n*other.n);
    shared actual NumberWhole divided(NumberWhole other) => NumberWhole(n/other.n);
    shared actual Boolean positive => numberMark("positive",n>0);
    shared actual Boolean negative => numberMark("negative",n<0);
    shared actual NumberWhole fractionalPart => NumberWhole(0);
    shared actual NumberWhole wholePart => this;
    shared actual NumberWhole timesInteger(Integer k) => NumberWhole(n*k);
    shared actual NumberWhole plusInteger(Integer k) => NumberWhole(n+k);
    shared actual NumberWhole powerOfInteger(Integer k) => NumberWhole(numberPower(n,k));
}
Number<NumberWhole> numberView(NumberWhole x) => x;
void numberRun() {
    value x=NumberWhole(2); value y=NumberWhole(-3);
    print(numberView(x).magnitude === x); print(numberView(y).magnitude.n);
    print(numberView(x).sign); print(numberView(y).sign); print(numberView(NumberWhole(0)).sign);
    print(numberView(numberTagged("left",2)).compare(numberTagged("right",3))===smaller);
    print((x<=>NumberWhole(2))===equal); print(x>y);
    print(numberView(x).fractionalPart.n); print(numberView(x).wholePart===x);
    print(numberView(x).timesInteger(3).n); print(numberView(x).plusInteger(3).n);
    print(numberView(x).powerOfInteger(3).n);
}
