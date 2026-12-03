class Pulls(String label, {Integer*} values) satisfies Iterator<Integer> {
    value source = values.iterator();
    shared actual Integer|Finished next() {
        print(label);
        return source.next();
    }
}

class Source(String label, {Integer*} values) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print("open " + label);
        return Pulls(label, values);
    }
}

class InterruptedCursor(Boolean first) satisfies Iterator<Integer> {
    variable Integer calls = 0;
    shared actual Integer|Finished next() {
        calls++;
        print("raw " + calls.string);
        if (first && calls == 1) { return 1; }
        if (calls == 3) { return 2; }
        return finished;
    }
}

class Interrupted(Boolean first) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() => InterruptedCursor(first);
}

Integer failedValue() {
    print("seed");
    return 1 / 0;
}

class FailedOpen() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print("opening");
        value failure = 1 / 0;
        return {failure}.iterator();
    }
}

{[Integer,Integer]*} adjacent({Integer*} source) => source.paired;
{[Integer?,Integer?]*} nullable({Integer?*} source) => source.paired;
Iterator<[Integer,Integer]> open({[Integer,Integer]*} pairs) => pairs.iterator();
[] emptyValue() => empty;
[] exactEmpty() => empty.paired;
{[Integer,Integer]*} widenedEmpty() => adjacent(empty);

shared void failOpen() {
    value pairs = adjacent(FailedOpen());
    print("built");
    open(pairs);
    print("unexpected");
}

shared void failSeed() {
    value pairs = adjacent({failedValue(),2});
    print("built");
    open(pairs);
    print("unexpected");
}

void pull(Iterator<[Integer,Integer]> cursor) {
    if (!is Finished pair = cursor.next()) {
        let ([head,tip] = pair);
        print(head*10+tip);
    } else {
        print("finished");
    }
}

shared void run() {
    value paired = adjacent(Source("source", {1,2,3}));
    print("built");
    value first = open(paired);
    print("first opened");
    value second = open(paired);
    print("second opened");
    pull(first);
    pull(first);
    pull(second);
    pull(first);
    pull(first);
    pull(second);
    print("direct");
    for (pair in {1,2,3}.paired) {
        let ([head,tip] = pair);
        print(head*10+tip);
    }
    print("nullable");
    for (pair in nullable({null,2,null})) {
        let ([head,tip] = pair);
        print(head else -1);
        print(tip else -1);
    }
    print("single");
    for (pair in {1}.paired) { print("unexpected"); }
    print("empty");
    for (pair in exactEmpty()) { print("unexpected"); }
    for (pair in widenedEmpty()) { print("unexpected"); }
    print("after exhaustion");
    value interrupted = open(adjacent(Interrupted(true)));
    pull(interrupted);
    pull(interrupted);
    pull(interrupted);
    print("after empty seed");
    value initiallyEmpty = open(adjacent(Interrupted(false)));
    pull(initiallyEmpty);
    pull(initiallyEmpty);
}
