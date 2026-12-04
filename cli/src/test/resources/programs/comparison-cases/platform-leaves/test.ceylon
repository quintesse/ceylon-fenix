import ceylon.language { hash=identityHash, upper=infinity, endOfInput=finished }
class Token() {}
Integer identityHash(Identifiable item) { print("local hash"); return 19; }
Float infinity = 2.0;
Token marked(Token item) { print("argument"); return item; }
Finished sentinel() => endOfInput;
shared void run() {
    value token = Token();
    print(identityHash(token));
    print(infinity);
    print(hash { identifiable = marked(token); } == hash(token));
    print(upper > 1.0);
    {String?*} inputs = {null, "tail"};
    value cursor = inputs.iterator();
    if (!is Finished first = cursor.next()) { print(if (exists first) then first else "null data"); }
    if (!is Finished second = cursor.next()) { print(if (exists second) then second else "missing"); }
    if (is Finished end = cursor.next()) { print(end === sentinel()); }
    if (is Finished again = cursor.next()) { print(again === sentinel()); }
}
