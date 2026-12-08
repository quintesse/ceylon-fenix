import ceylon.language { Pipe=Iterator, End=Finished, stop=finished }

shared class Tape(String token) satisfies Pipe<String?> {
    variable Boolean begun = false;
    variable Boolean delivered = false;
    shared Boolean advanced() => begun;

    shared actual String?|End next() {
        if (!begun) {
            begun = true;
            return null;
        }
        if (!delivered) {
            delivered = true;
            return token;
        }
        return stop;
    }
}
