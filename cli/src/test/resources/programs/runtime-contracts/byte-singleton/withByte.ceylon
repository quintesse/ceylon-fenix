class PrivateByteCursor() satisfies Iterator<Byte> & {Byte*} {
    variable Boolean done = false;

    shared actual Iterator<Byte> iterator() => this;

    shared actual Byte|Finished next() {
        if (done) { return finished; }
        done = true;
        return Byte(511);
    }
}

Byte|Finished privateBytePull(Byte|Finished item) => item;

void checkPrivateByteCursor() {
    Iterator<Byte> local = PrivateByteCursor();
    if (!is Finished item = local.next()) {
        assert (item.signed == -1);
    } else {
        assert (false);
    }
    variable Integer count = 0;
    for (item in PrivateByteCursor()) {
        assert (item.unsigned == 255);
        count++;
    }
    assert (count == 1);
    if (exists item = PrivateByteCursor().first) {
        assert (item.signed == -1);
    } else {
        assert (false);
    }
    assert (PrivateByteCursor().any((Byte item) => item.unsigned == 255));
    value sharedCursor = Singleton<Byte>(Byte(-1)).iterator();
    if (!is Finished item = privateBytePull(sharedCursor.next())) {
        assert (item.signed == -1);
    } else {
        assert (false);
    }
    if (is Finished end = privateBytePull(sharedCursor.next())) {
        assert (end === finished);
    } else {
        assert (false);
    }
    value cursor = Singleton<Byte>(Byte(128)).iterator();
    variable Byte|Finished saved = cursor.next();
    if (!is Finished item = saved) {
        assert (item.signed == -128);
    } else {
        assert (false);
    }
    saved = cursor.next();
    if (is Finished end = saved) {
        assert (end === finished);
    } else {
        assert (false);
    }
}

shared void withByte() {
    withFloat();
    checkPrivateByteCursor();
    value singleton = Singleton<Byte>(Byte(-1));
    print(singleton.first.unsigned);
    value cursor = singleton.iterator();
    value pulled = cursor.next();
    if (!is Finished item = pulled) {
        print(item.signed);
        print(item.clear(0).unsigned);
        value wrapped = Singleton<Byte>(Byte(511));
        print(item == wrapped.first && wrapped.first == item && item.hash == wrapped.first.hash);
    }
    if (is Finished end = cursor.next()) {
        if (is Finished repeated = cursor.next()) {
            print(end === finished && end === repeated);
        }
    }
}
