class TextCursor(Integer limit) satisfies Iterator<String?> {
    variable Integer position = 0;
    shared actual String?|Finished next() {
        print("pull");
        if (position >= limit) { return finished; }
        ++position;
        if (position == 1) { return "left"; }
        if (position == 2) { return null; }
        return "right";
    }
}

class TextSource() satisfies {String?+} {
    shared actual Iterator<String?> iterator() {
        print("open");
        return TextCursor(3);
    }
}

class NoText() satisfies {String?*} {
    shared actual Iterator<String?> iterator() {
        print("open empty");
        return TextCursor(0);
    }
}

class FailingCursor() satisfies Iterator<Integer> {
    variable Integer attempts = 0;
    shared actual Integer|Finished next() {
        ++attempts;
        if (attempts == 1) { return 21 / (attempts - 1); }
        if (attempts >= 3) { return finished; }
        return 21;
    }
}

class FailingSource() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() => FailingCursor();
}

{<Integer->Integer>+} failing() {
    {Integer+} input = FailingSource();
    return input.indexed;
}
Iterator<Integer->Integer> open({<Integer->Integer>*} entries) => entries.iterator();
<Integer->Integer>|Finished pull(Iterator<Integer->Integer> cursor) => cursor.next();
Integer entryIndex(Integer->Integer entry) => entry.key;
Integer entryItem(Integer->Integer entry) => entry.item;

{<Integer->String?>+} exact({String?+} source) => source.indexed;
{<Integer->String?>*} maybe({String?*} source) => source.indexed;
{<Integer->String?>+} keep({<Integer->String?>+} entries) => entries;
{<Integer->String?>*} keepMaybe({<Integer->String?>*} entries) => entries;

interface Labelled {
    shared formal String indexed;
}

class Label() satisfies Labelled {
    shared actual String indexed => "homonym";
}

shared void run() {
    Labelled label = Label();
    print(label.indexed);
    for (index->item in {"left", null, "right"}.indexed) {
        print(index);
        print(item else "missing");
    }
    for (index->item in {"text"}.indexed) {
        print(index);
        print(item);
    }
    for (index->item in keep({"direct", null}.indexed)) {
        print(index);
        print(item else "missing");
    }

    for (index->item in keepMaybe({"widened", null}.indexed)) {
        print(index);
        print(item else "missing");
    }

    value view = exact(TextSource());
    print("built");
    value first = view.iterator();
    value second = view.iterator();
    print("opened");
    if (!is Finished left = first.next()) {
        print(left.key);
        print(left.item else "missing");
    }
    if (!is Finished right = second.next()) {
        print(right.key);
        print(right.item else "missing");
    }
    while (!is Finished entry = first.next()) {
        print(entry.key);
        print(entry.item else "missing");
    }
    while (!is Finished entry = second.next()) {
        print(entry.key);
        print(entry.item else "missing");
    }

    value emptyView = maybe(NoText());
    print("built empty");
    for (index->item in emptyView) { print(index); }
    else { print("empty end"); }
}
