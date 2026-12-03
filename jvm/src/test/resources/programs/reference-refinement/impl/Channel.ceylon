import api { Named, Forward, Fixed }

shared class Label(shared actual String text) satisfies Named {
    shared String stamp => "label " + text;
}

shared class Channel(Label stored) satisfies Forward<Label,Named> & Fixed {
    shared actual Label send(Label input) {
        print("send");
        if (input.text == "fail") { value zero = 0; print(1 / zero); }
        return input;
    }
    shared actual Label item => stored;
    shared actual Label get() => stored;
    shared actual Label held => stored;
}
