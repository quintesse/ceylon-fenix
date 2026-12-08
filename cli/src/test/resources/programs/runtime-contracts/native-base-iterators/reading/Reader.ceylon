import ceylon.language { Pipe=Iterator, End=Finished }

shared class Reader() {
    shared String?|End transfer(Pipe<String?> cursor) => cursor.next();
}
