Singleton<Integer> makePrivate(Integer item) => Singleton<Integer>(item);
Singleton<Integer> makePublic(Integer item) => Singleton<Integer>(item);
{<Integer->Integer>+} indexPrivate(Singleton<Integer> item) => item.indexed;
Singleton<Integer> unusedPrivate() => Singleton<Integer>(18);
Integer ignoresPrivate(Singleton<Integer> item) => 19;

shared void run() {
    value publicItem = makePublic(42);
    Sequence<Integer> sequence = publicItem;
    print(sequence.size);
    print(sequence.first);
    print(sequence[1] else -1);
    print(publicItem.rest.size);
    value cursor = sequence.iterator();
    if (!is Finished item = cursor.next()) { print(item); }
    print(cursor.next() is Finished);

    value privateItem = makePrivate(17);
    for (index->item in indexPrivate(privateItem)) { print(index); print(item); }
    value strings = Singleton<String?>("seventeen");
    for (index->item in strings.indexed) { print(index); print(item else "missing"); }
    print(ignoresPrivate(Singleton<Integer>(18)));
    value tuple = [24, 25];
    print(tuple.rest.first);
}
