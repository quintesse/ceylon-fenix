Integer indexed(Integer offset) => (9..5)[offset] else -7;

void runIndexed() {
    print(indexed(1));
    print(indexed(-1));
    print(indexed(5));
}
