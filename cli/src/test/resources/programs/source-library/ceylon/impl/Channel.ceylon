import api { Port }
shared class Label(shared String text) {}
shared class Channel(Label stored) satisfies Port<Label,Label> {
    print("channel-init");
    shared actual Label send(Label input) {
        print(input.text);
        return input;
    }
    shared actual Label item => stored;
}
shared object defaults {
    print("object-init");
    shared Label seed = Label("held");
}
shared Channel installed = Channel(defaults.seed);
