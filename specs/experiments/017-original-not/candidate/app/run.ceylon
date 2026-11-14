class Sample(shared String label, shared Boolean accepted) {}

Boolean observe(Sample sample) {
    print(sample.label);
    return sample.accepted;
}

Boolean(Sample) select() {
    print("select");
    return observe;
}

shared void run() {
    value inverted = not<Sample>(select());
    print("ready");
    print(inverted(Sample("first", true)));
    print(inverted(Sample("second", false)));
}
