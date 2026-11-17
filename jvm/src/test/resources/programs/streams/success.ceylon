class BitIterator(Integer length) satisfies Iterator<Boolean> {
    variable Integer index=0;
    shared actual Boolean|Finished next() {
        if (index>=length) { return finished; }
        value result=index%2==0;
        index++;
        return result;
    }
}
class Bits(Integer length) satisfies {Boolean*} {
    shared actual Iterator<Boolean> iterator() => BitIterator(length);
}
class TextIterator() satisfies Iterator<String?> {
    variable Integer index=0;
    shared actual String?|Finished next() {
        index++;
        if (index==1) { return null; }
        if (index==2) { return "tail"; }
        return finished;
    }
}
class Texts() satisfies {String?*} {
    shared actual Iterator<String?> iterator() => TextIterator();
}
shared void run() {
    value bits=Bits(4);
    print(any(bits)); print(every(bits)); print(count(bits));
    print(any(Bits(0))); print(every(Bits(0))); print(count(Bits(0)));
    print(bits.empty); print(Bits(0).empty); print(bits.size);
    print(bits.count((Boolean b)=>b));
    print(bits.any((Boolean b)=>!b)); print(bits.every((Boolean b)=>b));
    bits.each((Boolean b) { print(b); });
    for (text in Texts()) {
        if (exists text) { print(text); } else { print("null item"); }
    }
    print(Texts().size);
    value cursor=BitIterator(2);
    while (!is Finished item=cursor.next()) { print(item); }
    print(cursor.next() is Finished);
}
