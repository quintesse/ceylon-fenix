shared class Producer() {
    shared Singleton<Integer?> make(Integer? item) => Singleton<Integer?>(item);
    shared Singleton<Integer?> explicitPresent(Integer item) => Singleton<Integer?>(item);
    shared Singleton<Integer?> widenDefinite(Integer item) => Singleton<Integer>(item);
    shared Sequential<Integer> collapse(Integer? item) => emptyOrSingleton<Integer?>(item);
}
