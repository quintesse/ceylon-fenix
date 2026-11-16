Comparison reverse(Comparison c) => c.reversed;
shared void run() {
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(reverse(equal).string);
    print(identical(reverse(equal), equal));
    print(reverse(reverse(smaller)) === smaller);
    print(reverse(larger) === larger);
}
