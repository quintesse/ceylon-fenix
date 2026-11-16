import ceylon.language { either=or }

class Sample(shared String label, shared Boolean leftFlag, shared Boolean rightFlag) {}

Boolean left(Sample x) {
    print("L ``x.label``");
    return x.leftFlag;
}

Boolean right(Sample x) {
    print("R ``x.label``");
    return x.rightFlag;
}

Boolean(Sample) selectLeft() {
    print("select L");
    return left;
}

Boolean(Sample) selectRight() {
    print("select R");
    return right;
}

shared void run() {
    value both = and<Sample>(selectLeft(), selectRight());
    print("and ready");
    value anyMatch = either(selectLeft(), selectRight());
    print("or ready");
    value ff = Sample("FF", false, false);
    value ft = Sample("FT", false, true);
    value tf = Sample("TF", true, false);
    value tt = Sample("TT", true, true);
    print(both(ff));
    print(anyMatch(ff));
    print(both(ft));
    print(anyMatch(ft));
    print(both(tf));
    print(anyMatch(tf));
    print(both(tt));
    print(anyMatch(tt));
}
