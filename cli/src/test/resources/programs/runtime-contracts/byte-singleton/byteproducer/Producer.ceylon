shared class Producer() {
    shared Singleton<Byte> one(Byte item) => Singleton<Byte>(item);
}
