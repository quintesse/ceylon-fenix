class PrivateFloatCursor() satisfies Iterator<Float> & {Float*} {
    variable Integer pulls = 0;

    shared actual Iterator<Float> iterator() => this;

    shared actual Float|Finished next() {
        pulls++;
        if (pulls == 1) { return -0.0; }
        return finished;
    }
}

Float|Finished privatePull(Float|Finished item) => item;

void checkPrivateFloatCursor() {
    Iterator<Float> local = PrivateFloatCursor();
    if (!is Finished item = local.next()) {
        assert (item.strictlyNegative);
    } else {
        assert (false);
    }
    variable Integer count = 0;
    for (item in PrivateFloatCursor()) {
        assert (item.strictlyNegative);
        count++;
    }
    assert (count == 1);
    if (exists item = PrivateFloatCursor().first) {
        assert (item.strictlyNegative);
    } else {
        assert (false);
    }
    assert (PrivateFloatCursor().any((Float item) => item.strictlyNegative));
    value sharedCursor = Singleton<Float>(-0.0).iterator();
    if (!is Finished item = privatePull(sharedCursor.next())) {
        assert (item.strictlyNegative);
    } else {
        assert (false);
    }
    if (is Finished end = privatePull(sharedCursor.next())) {
        assert (end === finished);
    } else {
        assert (false);
    }
}

shared void withFloat() {
    combined();
    checkPrivateFloatCursor();
    value one = Singleton<Float>(-0.0);
    print(one.first);
    value cursor = one.iterator();
    value pulled = cursor.next();
    if (!is Finished item = pulled) {
        print(item);
    }
    if (is Finished end = cursor.next()) {
        if (is Finished repeated = cursor.next()) {
            print(end === finished && end === repeated);
        }
    }
    value positive = Singleton<Float>(42.0).iterator();
    if (!is Finished item = positive.next()) {
        print(item + 0.5);
    }
}
