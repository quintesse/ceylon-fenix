import api { Source }
import impl { Cell }

class Label(shared String name) {}
Label label(String name) { print("arg " + name); return Label(name); }
String tag(String name) { print("tag " + name); return name; }
Cell<Label> receiver(Cell<Label> cell) { print("receiver"); return cell; }
Boolean change(Cell<Label> cell) {
    print("change");
    cell.replace(label("new"));
    return true;
}
void show(String before, Boolean changed, String after) {
    print(before); print(changed); print(after);
}

shared void run() {
    value a = Cell(label("left"), tag("a"));
    value b = Cell(label("right"), tag("b"));
    Source<Label> view = a;
    print(view.item.name);
    receiver(a).replace(label("next"));
    print(view.item.name);
    print(a.original.name);
    print(b.item.name);
    print(a.count);
    print(b.count);
    print(false && change(a));
    show(a.item.name, if (true) then change(a) else false, a.item.name);
    print(a.count);
    if (false) { value unused = Cell(label("BAD"), tag("BAD")); }
}
