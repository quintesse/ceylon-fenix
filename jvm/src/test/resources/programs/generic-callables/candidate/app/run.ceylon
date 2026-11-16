import data { Label, Code }
import flow { flip, both, keep, apply, forward, third }

Boolean accept(Label item) { print(item.text); return true; }
Boolean reject(Label item) { print("reject"); return false; }
Boolean(Label) select() { print("select"); return accept; }
Label echo(Label item) { print("echo"); return item; }
Label argument(String text) { print(text); return Label(text); }

shared void run() {
    value label = Label("label");
    value inverted = flip<Label>(select());
    print("ready");
    print(inverted(label));
    print(both<Label>(reject, accept)(label));
    print(both<Label>(accept, accept)(label));
    value saved = keep<Label>(label);
    value other = keep<Code>(Code(7));
    print(saved().text);
    print(other().number);
    print(apply<Label>(echo, label).text);
    print(forward<Label>(accept)(label));
    value stage = third<Label>(argument("first"));
    print("between");
    value last = stage(argument("second"));
    print("later");
    print(last(argument("third")).text);
    if (false) { print(inverted(argument("UNTAKEN"))); }
}
