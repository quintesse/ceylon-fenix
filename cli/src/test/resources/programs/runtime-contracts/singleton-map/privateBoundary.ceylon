{Integer?*} keepListed({Integer?*} source) => source;

Iterable<Integer,Null> projectListed(Iterable<Integer?,Null> source, Integer(Integer?) operation)
        => source.map<Integer>(operation);

class ListedProducer() satisfies Iterable<Integer?,Null> {
    shared actual Iterator<Integer?> iterator() {
        {Integer?*} items = {null, 8};
        return items.iterator();
    }
}

class Relay({Integer?*} input) {
    shared {Integer?*} view() => input;
}

{Integer?*} throughMember({Integer?*} input) {
    {Integer?*} saved = input;
    return Relay(saved).view();
}

void display({Integer?*} input) {
    for (item in input) {
        print(item else 0);
    }
}

shared void run() {
    value producer = ListedProducer();
    print(producer.size);
    print(producer.empty);
    print(producer.first else -1);
    print(producer.last else -1);
    print(producer.count((Integer? item) => (item else 0) > 0));

    value open = producer.iterator;
    value boundCursor = open();
    if (!is Finished item = boundCursor.next()) {
        print(item else 0);
    }
    if (!is Finished item = boundCursor.next()) {
        print(item else 0);
    }
    value map = producer.map<Integer>;
    for (item in map((Integer? item) => item else 0)) {
        print(item);
    }
    for (item in producer) {
        print(item else 0);
    }
    value relayed = throughMember(producer);
    display(relayed);
    {Integer?*} listed = {null, 8};
    display(keepListed(listed));

    variable Integer calls = 0;
    value adapted = projectListed(listed, (Integer? item) {
        calls = calls + 1;
        if (exists item) {
            return item;
        }
        print("null element");
        return 99;
    });
    print(calls);
    value cursor = adapted.iterator();
    print(calls);
    if (!is Finished first = cursor.next()) {
        print(first);
    }
    if (!is Finished second = cursor.next()) {
        print(second);
    }
    if (is Finished done = cursor.next()) {
        print(done === finished);
    }
    print(calls);
    display(adapted);
    print(calls);
}
