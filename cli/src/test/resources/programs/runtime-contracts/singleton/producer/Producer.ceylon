shared class Producer() {
    shared Singleton<Integer> make(Integer item) => Singleton<Integer>(item);
}
