[String,Integer]? keepLabel([String,Integer]? row) => row;

[Integer,Integer?]? keepReading([Integer,Integer?]? row) {
    return row;
}

[String,Integer] observedLabel() {
    print("label evaluated");
    return ["chosen",2];
}

[Integer,Integer?] observedReading(Integer? reading) {
    print("reading evaluated");
    return [2,reading];
}

void showReading([Integer,Integer?]? row) {
    if (exists row) {
        let ([index, reading] = row);
        Integer checkedIndex = index;
        Integer? checkedReading = reading;
        print(checkedIndex);
        if (exists checkedReading) { print(checkedReading); }
        else { print("missing reading"); }
    } else {
        Null absent = row;
        value passed = keepReading(absent);
        if (exists passed) { print("unexpected pair"); }
        else { print("no pair"); }
    }
}

shared void run() {
    value row = keepLabel(observedLabel());
    if (exists row) {
        let ([label, index] = row);
        String checkedLabel = label;
        Integer checkedIndex = index;
        print(checkedLabel);
        print(checkedIndex);
    }
    showReading(keepReading(observedReading(null)));
    showReading(keepReading(null));
}
