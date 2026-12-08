shared class Producer() {
    shared Singleton<Float> one(Float item) => Singleton<Float>(item);
    shared Number<Float> asNumber(Float item) => item;
}
