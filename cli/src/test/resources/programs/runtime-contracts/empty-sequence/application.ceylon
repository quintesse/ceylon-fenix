shared void run() {
    Sequential<Nothing> seq = [];
    List<Nothing> list = empty.rest;
    print(seq.size);
    print(list.size);
    print(list.rest is Empty);
    print(className(seq.iterator().next()));
    print(className(emptyIterator.next()));
    seq.iterator().next();
    emptyIterator.next();
}
