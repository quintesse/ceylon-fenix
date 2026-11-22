import ceylon.language { split = unzipPairs }

String tracedLabel(String valueToPrint) {
    print("label " + valueToPrint);
    return valueToPrint;
}

Integer tracedReading(Integer item) {
    print("reading pull");
    return item;
}

{[String,Integer]+} argument() {
    print("argument");
    return zipPairs({tracedLabel("first"),tracedLabel("chosen")}, {tracedReading(1),tracedReading(2),tracedReading(3)});
}

[{String+},{Integer+}] columns() => split(argument());
[{String*},{Integer*}] emptyColumns() => unzipPairs(zipPairs<String,Integer,Null,Nothing>(empty, {tracedReading(4)}));

shared void run() {
    value saved = columns();
    print("ready");
    let ([labels, readings] = saved);
    print("labels first");
    for (label in labels) { print(label); }
    print("labels replay");
    for (label in labels) { print(label); }
    print("readings first");
    for (item in readings) { print(item); }
    let ([noLabels, noReadings] = emptyColumns());
    print("empty ready");
    for (label in noLabels) { print(label); } else { print("no labels"); }
    for (item in noReadings) { print(item); } else { print("no readings"); }
    let ([listedLabels, listedReadings] = unzipPairs({["listed",7]}));
    for (label in listedLabels) { print(label); }
    for (item in listedReadings) { print(item); }
}
