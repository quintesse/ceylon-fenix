import api { Child, Leaf }
import other { Tagged }

String specialCaption() {
    print("caption:special");
    return "special";
}
Boolean specialEmpty() {
    print("empty:special");
    return true;
}

shared class Plain(shared actual Integer size) satisfies Child {}
shared class FinalItem(shared actual Integer size) satisfies Leaf & Tagged {}
shared class Special(shared actual Integer size) satisfies Child {
    shared actual String caption => specialCaption();
    shared actual Boolean empty => specialEmpty();
    shared actual Integer weight(Integer n) {
        print("weight:special");
        return size+n+100;
    }
}
