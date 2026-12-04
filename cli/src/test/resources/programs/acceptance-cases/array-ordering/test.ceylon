Comparison verdict(Integer left, Integer right) => left <=> right;
shared void run() {
    print(verdict(1,2) === smaller);
    value ordered = {3,1,2}.sequence().sort(verdict);
    for (n in ordered) { print(n); }
    value vacant = Array<Integer>({ for (n in {1}) if (n>9) n });
    print(vacant.sort((Integer x,Integer y) {
        print("unexpected");
        return x <=> y;
    }).empty);
}
