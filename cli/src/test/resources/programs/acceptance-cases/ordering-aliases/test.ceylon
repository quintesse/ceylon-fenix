import ceylon.language { Order=Comparable, choose=smallest, low=smaller }
class Item(shared String label, shared Integer score) satisfies Order<Item> {
    shared actual Boolean equals(Object other) { print("equal " + label); return true; }
    shared actual Comparison compare(Item other) {
        print("compare " + label);
        return score <=> other.score;
    }
}
Item effect(String label, Item item) { print(label); return item; }
String smallest(String item) => "local " + item;
shared void run() {
    print(smallest("owner"));
    value left = Item("left",5);
    value right = Item("right",3);
    value chosen = choose { y=effect("y",right); x=effect("x",left); };
    print(chosen.label);
    value retained = choose<Item>;
    print(retained(right,left).label);
    print(low.reversed.string);
}
