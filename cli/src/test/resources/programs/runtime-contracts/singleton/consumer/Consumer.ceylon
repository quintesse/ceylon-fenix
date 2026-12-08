shared class Consumer() {
    shared Integer size(Sequence<Integer> items) => items.size;
    shared Integer first(Sequence<Integer> items) => items.first;
    shared Integer? at(Sequence<Integer> items, Integer index) => items[index];
    shared Integer? fromFirst(Singleton<Integer> items, Integer index) => items.getFromFirst(index);
    shared Empty rest(Singleton<Integer> items) => items.rest;
    shared Iterator<Integer> cursor(Sequence<Integer> items) => items.iterator();
    shared Integer|Finished pull(Iterator<Integer> cursor) => cursor.next();
    shared Sequence<Integer> widen(Singleton<Integer> items) => items;
}
