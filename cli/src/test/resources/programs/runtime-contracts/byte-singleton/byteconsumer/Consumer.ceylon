shared class Consumer() {
    shared Byte first(Singleton<Byte> source) => source.first;
    shared Integer unsignedFirst(Singleton<Byte> source) => source.first.unsigned;
    shared Iterator<Byte> cursor(Singleton<Byte> source) => source.iterator();
    shared Byte|Finished pull(Iterator<Byte> cursor) => cursor.next();

    shared Integer signedPull(Iterator<Byte> cursor) {
        if (!is Finished item = cursor.next()) {
            return item.signed;
        }
        return 0;
    }
}
