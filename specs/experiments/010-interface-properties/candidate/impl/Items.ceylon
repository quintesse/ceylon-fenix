import api { View=Sized }
import ceylon.language { expose=shared, replacement=actual }

Integer readSize(String name, Integer result) {
    print("read:"+name);
    return result;
}
Boolean readEmpty() { print("override:empty"); return true; }
expose class Zero() satisfies View {
    expose replacement Integer size => readSize("zero",0);
}
expose class Full(expose replacement Integer size) satisfies View {}
expose class Special() satisfies View {
    expose replacement Integer size => readSize("special",9);
    expose replacement Boolean empty => readEmpty();
    expose replacement Integer doubled => 99;
    expose replacement String caption => "special";
}
