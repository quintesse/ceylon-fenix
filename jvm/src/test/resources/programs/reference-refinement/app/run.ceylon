import api { Port, Named, Forward, Fixed }
import impl { Channel, Label }
import other { OtherChannel=Channel, OtherLabel=Label, OtherPort=Port, OtherNamed=Named }

Channel channel(Label item) {
    print("receiver");
    return Channel(item);
}

Label label(Label item) {
    print("argument");
    return item;
}

shared void run() {
    value held = Label("held");
    value input = Label("input");
    print(channel(held).send(label(input)).stamp);
    print(channel(held).item.text);
    value concrete = Channel(held);
    Forward<Label,Named> inherited = concrete;
    Port<Label,Named> wide = inherited;
    print(wide.send(input).text);
    print(inherited.forward(input).text);
    print(wide.item.text);
    value direct = channel(held).send;
    value retained = wide.send;
    value defaulted = inherited.forward;
    print("retained");
    print(direct(input).stamp);
    print(direct(input) === input);
    print(retained(input).text);
    print(defaulted(input).text);
    print(concrete.get().stamp);
    print(concrete.held.stamp);
    Fixed fixed = concrete;
    print(fixed.get().text);
    print(fixed.held.text);
    OtherPort<OtherLabel,OtherNamed> other = OtherChannel(OtherLabel("other"));
    print(other.send(OtherLabel("wrong")).text);
    print(other.item.text);
}

shared void fail() {
    value held = Label("held");
    print(channel(held).send(label(Label("fail"))).stamp);
    print("unreached");
}
