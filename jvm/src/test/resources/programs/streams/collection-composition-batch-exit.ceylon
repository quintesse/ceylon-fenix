{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] join([Integer+] left, Integer[] right) => left.append(right);
void queryRequired({Integer+} items) {
    print(items.empty);
    print(items.size);
}
shared void run() {
    value items = together({1,2}, {3,4});
    print(items.empty);
    print(items.size);
    for (x in items) { print(x); }
    value material = { for (x in items) x }.sequence();
    value joined = join({0}.sequence(), material);
    value result = ["tag", *joined].append({5}.sequence());
    String head = result.first;
    print(head);
    for (x in result.rest) {
        if (is String x) { print(x); } else { print(x); }
    }
    print({1}.chain({2,3}).empty);
    value required = {1}.chain({2,3});
    print(required.size);
    queryRequired(required);
    queryRequired({4});
}
