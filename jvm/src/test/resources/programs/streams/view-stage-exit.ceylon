Boolean zero(Integer n) => n==0;
Integer project(Integer? n) {
    value key = n else -1;
    print(key);
    return key;
}
void show(Integer?[] xs) {
    for (n in xs) { if (exists n) { print(n); } else { print("null"); } }
}
shared void run() {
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
