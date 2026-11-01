import api { View=Sized }
import impl { Zero, Full, Special }
import other { OtherView=Sized, Other }

View receiver(View item) { print("receiver"); return item; }
shared void run() {
    value zero=Zero();
    View full=Full(3);
    value special=Special();
    View view=special;
    print(zero.empty);
    print(full.empty);
    print(zero.doubled);
    print(zero.caption);
    print(special.observed());
    print(view.observed());
    print(view.occupied);
    print(view.throughMethod);
    print(special.doubled);
    print(view.describe());
    print(receiver(zero).empty);
    print(zero.empty && zero.empty);
    print(false && zero.empty);
    print(true || zero.empty);
    print(view.self().empty);
    OtherView other=Other();
    print(other.empty);
}
