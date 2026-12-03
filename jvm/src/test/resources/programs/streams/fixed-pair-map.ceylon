String label(String text) {
    print("label pull " + text);
    return text;
}

Integer reading(Integer item) {
    print("reading pull");
    return item;
}

{String+} labels({[String,Integer]+} rows) => rows.map(([String,Integer] row) => row[0]);
{String*} maybeLabels({[String,Integer]*} rows) => rows.map(([String,Integer] row) => row[0]);
{Integer*} maybeReadings({[String,Integer]*} rows) => rows.map(([String,Integer] row) => row[1]);
{[String,Integer]+} keep({[String,Integer]+} rows) => rows;
{[String,Integer]*} noRows() => empty;

{String+} nonemptyView() => labels(keep(keep(zipPairs({"first"}, {1,2}))));
{Integer*} emptyView() => maybeReadings(zipPairs<String,Integer,Null,Nothing>(empty, {1,2}));

shared void run() {
    value rows = zipPairs({label("first"),label("chosen")}, {reading(1),reading(2),reading(3)});
    value text = rows.map(([String,Integer] row) => row[0]);
    value items = rows.map(([String,Integer] row) => row[1]);
    print("constructed");
    value first = text.iterator();
    value second = items.iterator();
    print("opened");
    if (!is Finished item = first.next()) { print(item); }
    if (!is Finished item = second.next()) { print(item); }
    if (!is Finished item = first.next()) { print(item); }
    if (!is Finished item = second.next()) { print(item); }
    if (is Finished item = first.next()) { print("labels end"); }
    if (is Finished item = second.next()) { print("readings end"); }
    print("replay labels");
    for (item in text) { print(item); }
    print("replay readings");
    for (item in items) { print(item); }
    value possiblyEmpty = zipPairs<String,Integer,Null,Nothing>(empty, {reading(8)});
    value noLabels = maybeLabels(possiblyEmpty);
    value noReadings = maybeReadings(possiblyEmpty);
    print("possibly empty constructed");
    for (item in noLabels) { print(item); } else { print("no labels"); }
    for (item in noReadings) { print(item); } else { print("no readings"); }
    for (row in noRows()) { let ([name, item] = row); print(name); } else { print("no rows"); }
}
