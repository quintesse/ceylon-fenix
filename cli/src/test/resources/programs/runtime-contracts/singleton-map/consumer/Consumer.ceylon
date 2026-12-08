shared class Consumer() {
    shared Singleton<Integer> project(Singleton<Integer> source, Integer collecting(Integer item))
            => source.map<Integer>(collecting);

    shared Singleton<Integer> projectOptional(Singleton<Integer?> source, Integer(Integer?) collecting)
            => source.map(collecting);

    shared Singleton<Integer> projectAliased(Singleton<Integer> source, Integer(Integer?) collecting) {
        Integer(Integer) saved = collecting;
        return source.map(saved);
    }

    shared Integer(Integer) definiteView(Integer(Integer?) collecting) => collecting;

    shared Integer invokeOptional(Integer(Integer?) collecting) => collecting(null);

    shared Iterable<Integer,Null> projectLazy(Iterable<Integer?,Null> source, Integer(Integer?) collecting)
            => source.map<Integer>(collecting);

    shared Iterator<Integer> traverse(Iterable<Integer,Null> source) => source.iterator();

    shared Iterable<Integer?,Null> optionalView(Iterable<Integer,Null> source) => source;

    shared Integer?|Finished pullLazy(Iterable<Integer?,Null> source, Integer(Integer?) collecting) {
        value mapped = source.map<Integer>(collecting);
        Iterable<Integer?,Null> widened = mapped;
        value cursor = widened.iterator();
        return cursor.next();
    }
}
