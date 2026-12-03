{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] appendRequired([Integer+] left, Integer[] right) => left.append(right);
Integer[] prependMaybe(Integer[] left, Integer[] right) => left.prepend(right);
shared void run() {
    value saved = { for (item in together({1,2},{3})) item }.sequence();
    value appended = appendRequired({0}.sequence(), saved);
    value prepended = prependMaybe(saved, {0}.sequence());
    print(appended.size);
    print(appended[1] else -1);
    for (item in appended) { print(item); }
    for (item in prepended) { print(item); }
}
