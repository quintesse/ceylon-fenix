shared class Producer() {
    shared Boolean(Character,Character?) matching(Character expected)
            => (Character left, Character? right) {
        if (exists present = right) {
            return left == expected && present == left;
        }
        return false;
    };

    shared Boolean(Character?,Character) acceptsNull(Character expected)
            => (Character? left, Character right) {
        if (exists present = left) {
            return false;
        }
        return right == expected;
    };

    shared Boolean(Character,Anything) listShape(Character expected)
            => (Character left, Anything right) => left == expected;
}

shared class NullCursor() satisfies Iterator<Character?> {
    variable Integer position = 0;

    shared actual Character?|Finished next() {
        position = position + 1;
        if (position == 1) {
            return null;
        }
        return finished;
    }
}
