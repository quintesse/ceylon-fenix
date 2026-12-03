import api { Port }
import impl { Channel, Label, installed, defaults }
shared void run() {
    print("start");
    value concrete = installed;
    value input = Label("sent");
    Port<Label,Label> port = concrete;
    print(concrete === installed);
    print(port.item === defaults.seed);
    print(port.forward(input) === input);
    print(concrete.send(input) === input);
    print(port.send(input) === input);
    print(Channel(input).item.text);
}
