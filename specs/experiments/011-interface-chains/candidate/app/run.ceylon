import api { Root, Child, Leaf }
import impl { Plain, FinalItem, Special }
import other { OtherRoot=Root }

class Other() satisfies OtherRoot {}
Root receiver(Root item) {
    print("receiver");
    return item;
}
Integer argument() {
    print("argument");
    return 2;
}
shared void run() {
    value plain=Plain(0);
    Child child=plain;
    Root root=child;
    print(plain.caption);
    print(root.report());
    print(root.vacant());
    print(root.observed(2));
    value last=FinalItem(3);
    Leaf leaf=last;
    Root ancestor=leaf;
    print(ancestor.report());
    print(ancestor.observed(2));
    print(last.tag);
    value special=Special(7);
    Root view=special;
    print(view.report());
    print(view.self().caption);
    print(receiver(view).observed(argument()));
    print(view.empty);
    print(view.empty);
    value snapshot=view.empty;
    print(snapshot);
    print(snapshot);
    print(false && view.empty);
    print(true || view.empty);
    print(Other().caption);
}
