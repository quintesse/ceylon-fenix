{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] join([Integer+] left, Integer[] right) => left.append(right);
shared void run() {
    value material = { for (x in together({1,2},{3})) x }.sequence();
    value joined = join({0}.sequence(), material);
    value result = ["tag", *joined].append({4,5}.sequence());
    String head = result.first;
    print(head);
    for (x in result.rest) {
        if (is String x) { print(x); } else { print(x); }
    }
}
