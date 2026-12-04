Boolean zero(Integer n) => n==0;
Integer project(Integer? n) {
    value key = n else -1;
    print(key);
    return key;
}
void show(Integer?[] xs) {
    for (n in xs) { if (exists n) { print(n); } else { print("null"); } }
}
void scenario0() {
    value source = {9,0,4,null,7,0,8}.sequence();
    value tail = source.rest.exceptLast;
    value view = tail.reversed;
    show(view.trim(zero));
    value projected = view.collect(project);
    for (n in projected.reversed.sort((Integer a, Integer b) => a <=> b)) { print(n); }
    show(view);
    show(source);
    show(tail[6..7]);
}

Integer[] keep(Integer[] items) => items;

void scenario1() {
    value saved = keep((3..1).reversed[0..1]);
    value tuple = ["range", *saved];
    for (item in tuple) {
        if (is String item) { print(item); }
        else { print(item); }
    }
}

{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] appendRequired([Integer+] left, Integer[] right) => left.append(right);
Integer[] prependMaybe(Integer[] left, Integer[] right) => left.prepend(right);
void scenario2() {
    value saved = { for (item in together({1,2},{3})) item }.sequence();
    value appended = appendRequired({0}.sequence(), saved);
    value prepended = prependMaybe(saved, {0}.sequence());
    print(appended.size);
    print(appended[1] else -1);
    for (item in appended) { print(item); }
    for (item in prepended) { print(item); }
}

shared void run() {scenario0();scenario1();scenario2();}