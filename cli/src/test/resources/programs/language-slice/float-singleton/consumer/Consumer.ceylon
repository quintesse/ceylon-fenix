shared class Consumer() {
    shared Float first(Singleton<Float> source) => source.first;
    shared Iterator<Float> cursor(Singleton<Float> source) => source.iterator();
    shared Float|Finished pull(Iterator<Float> cursor) => cursor.next();
    shared Float recover(Iterator<Float> cursor) {
        if (!is Finished item = cursor.next()) {
            return item + 0.5;
        }
        return -1.0;
    }
}
