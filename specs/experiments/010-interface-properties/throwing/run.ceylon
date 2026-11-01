import probe { Effects }
interface Sized {
    shared formal Integer size;
    shared default Boolean empty => size==0;
    shared Integer pair => size+later();
    shared Boolean observe() => empty;
}
Integer later() { print("LATER"); return 1; }
class Broken() satisfies Sized { shared actual Integer size => Effects.fail(); }
shared void run() { print(Broken().empty); print("AFTER"); }
