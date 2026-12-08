Integer square(Integer n) => n * n;

shared void run() {
    variable Integer n = 1;
    variable Integer total = 0;
    while (n <= 5) {
        total = total + square(n);
        n = n + 1;
    }
    if (total == 55) {
        print("sum of squares: ``total``");
    } else {
        print("unexpected result");
    }
    print("ceylon" + " fenix" == "ceylon fenix");
    print(-7 / 3);
    print(-7 % 3);
}
