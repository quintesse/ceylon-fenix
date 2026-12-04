class Cursor(Boolean forward) satisfies Iterator<String> {
    variable Integer state = 0;
    shared actual String|Finished next() {
        state++;
        print(state);
        if (state == 1) {
            if (forward) { return next(); }
            return "text 😀";
        }
        if (state == 2 && forward) { return "text 😀"; }
        return finished;
    }
}
void observe(Iterator<String> cursor) {
    if (!is Finished text = cursor.next()) { print(text); }
    if (is Finished end = cursor.next()) { print(end === finished); }
    if (is Finished end = cursor.next()) { print(end === finished); }
}
shared void run() {
    observe(Cursor(false));
    observe(Cursor(true));
}
