import demo { N=Numbers, Logic, Order }
shared void run() {
    print(N.twice(21));
    print(Logic.flip(false));
    print(Logic.positive(21));
    print(Logic.choose(true, 42, 7));
    print(Order.pair(Order.next(), Order.next()));
    print(Order.next());
}
