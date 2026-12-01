Integer square(Integer item) => item * item;

Integer add(Integer partial, Integer item) => partial + item;

{Integer+} squares({Integer+} values) => values.map(square);

void report({Integer+} values) {
    Integer first = values.first;
    print(first);
    print(values.fold(0, add));
}

void summarize({Integer+} values) {
    {Integer+} mapped = squares(values);
    report(mapped);
}

shared void run() {
    summarize(2..4);
    summarize(4..2);
    summarize(3..3);
}
