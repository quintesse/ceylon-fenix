import ceylon.language { vmName=className }

String className(String text) => "local " + text;

Finished marked(Finished end) {
    print("evaluated");
    return end;
}

Finished exhausted() {
    {String?*} values = {null, "tail"};
    value mapped = {for (value text in values) text};
    value cursor = mapped.iterator();
    if (!is Finished first=cursor.next()) {
        print(if (exists first) then "unexpected" else "null data");
    }
    if (!is Finished second=cursor.next()) {
        print(if (exists second) then second else "unexpected");
    }
    if (is Finished end=cursor.next()) {
        print(end===finished);
        print(vmName(marked(end)));
        print(end.string);
        if (is Finished again=cursor.next()) {
            print(end===again);
            return again;
        }
    }
    return finished;
}

shared void run() {
    print(vmName(finished));
    print(vmName(null));
    print(finished.string);
    print(className("function"));
    value end = exhausted();
    print(end===finished);
    {String?*} values = {null, "tail"};
    for (value text in values) {
        print(if (exists text) then text else "null data");
    }
    print(values.size);
}
