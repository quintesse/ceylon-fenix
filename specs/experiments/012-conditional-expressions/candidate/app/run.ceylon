import api { Caption }

class Item(shared String name) satisfies Caption {
    shared actual String? text() {
        print("read:" + name);
        return if (name == "none") then null else name;
    }
}
Boolean mark(String label, Boolean result) {
    print(label);
    return result;
}
Integer number(String label, Integer result) {
    print(label);
    return result;
}
String text(String label, String result) {
    print(label);
    return result;
}
String? maybe(String label) {
    print(label);
    return null;
}
Integer sum(Integer left, Integer right) => left + right;

shared void run() {
    Caption item = Item("ready");
    print(item.caption);
    print(Item("none").caption);
    print(item.score(true));
    print(if (mark("condition", true))
          then number("then", 7) else number("UNTAKEN", 8));
    print(mark("operator", false)
          then number("UNTAKEN", 1) else number("else", 9));
    String? absent = null;
    print(absent else text("fallback", "fallback"));
    String? present = "present";
    print(present else text("UNTAKEN", "bad"));
    String? selected = mark("then-only", false)
            then text("UNTAKEN", "bad");
    print(selected else "none");
    print(sum(number("left", 1),
              if (mark("nested", true))
              then number("right", 2) else number("UNTAKEN", 3)));
    print(false && (if (mark("UNTAKEN", true)) then true else false));
    print(if (exists s = maybe("null-read")) then s else "empty");
    print((maybe("default-read") else text("recover", "ok")) + "!");
}
