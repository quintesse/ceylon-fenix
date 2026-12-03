Integer? project(Integer n) {
    print(n);
    if (n == -1) { return null; }
    return n;
}
Boolean zero(Integer n) => n == 0;
Boolean seven(Integer n) => n == 7;
Comparison descendingNullLast(Integer? x, Integer? y) {
    if (exists x) {
        if (exists y) { return y <=> x; }
        return smaller;
    }
    if (exists y) { return larger; }
    return equal;
}
shared void run() {
    {Integer*} input = {-1,0,4,-1,7,0,-1};
    Integer?[] saved = input.collect<Integer?>(project);
    Integer?[] trimmed = saved.trim(zero);
    print("trimmed");
    print(trimmed.lastIndex else -1);
    print(trimmed.firstIndexWhere(seven) else -1);
    for (index in trimmed.indexesWhere(seven)) { print(index); }
    value sorted = trimmed.sort(descendingNullLast);
    for (item in sorted) { print(item else -1); }
    for (item in trimmed) { print(item else -1); }
}
