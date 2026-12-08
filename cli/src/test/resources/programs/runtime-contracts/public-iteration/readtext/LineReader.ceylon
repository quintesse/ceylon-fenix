import ceylon.language { Pipe=Iterator, End=Finished, idle=emptyIterator }

shared class LineReader() {
    shared String? one(Pipe<String?> stream) {
        if (!is End symbol = stream.next()) {
            return symbol;
        }
        return "finished";
    }
    shared Pipe<String?> empty() => idle;
    shared Boolean ended(Pipe<String?> stream) {
        if (is End marker = stream.next()) {
            return marker === finished;
        }
        return false;
    }
}
