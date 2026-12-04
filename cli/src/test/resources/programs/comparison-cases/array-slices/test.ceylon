void read(Integer[] values) {
    print(values.size);
    for (n in values) { print(n); }
}
shared void run() {
    Integer[] saved = {9,4,7,2}.sequence();
    read(saved);
    read(saved.span(9223372036854775807,-9223372036854775808));
    read(saved[-2:4]);
    value head = {29}.sequence().measure(-1,2);
    print(head[0] else -1);
    print(head[1] else -1);
    print(head.first else -1);
    print(head.last else -1);
    print(head.getFromFirst(0) else -1);
    print(head.get(0) else -1);
}
