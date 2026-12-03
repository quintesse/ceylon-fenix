import api { Named, Sink, Forward, Parcel }
import impl { Label, Writer, Receiver, Box, ParcelWriter }
import other { OtherLabel=Label }

Sink<Label> narrow(Sink<Named> sink) => sink;
Parcel<Named> widen(Parcel<Label> parcel) => parcel;
Receiver<Label> receiverView(Receiver<Named> receiver) => receiver;
Parcel<Sink<Label>> nestedView(Parcel<Sink<Named>> parcel) => parcel;
Sink<Parcel<Label>> nestedSinkView(Sink<Parcel<Named>> sink) => sink;
Box<Named> classOutputView(Box<Label> box) => box;
Box<Sink<Label>> nestedClassView(Box<Sink<Named>> box) => box;

shared void run() {
    value label = Label("chosen");
    Sink<Named> writer = Writer("wide");
    Sink<Label> narrowed = narrow(writer);
    narrowed.put(label);

    Forward<Named> first = Writer("forward");
    Forward<Label> inherited = first;
    inherited.accept(label);

    Receiver<Named> input = Receiver<Named>("class primary");
    Receiver<Label> classView = receiverView(input);
    classView.accept(label);
    Receiver<OtherLabel> independent = Receiver<OtherLabel>("class other");
    independent.put(OtherLabel("distinct package"));

    Box<Label> exactBox = Box<Label>(label);
    Box<Named> classOutput = classOutputView(exactBox);
    Parcel<Label> exact = exactBox;
    Parcel<Named> broad = widen(exact);
    print(exact.item === label);
    print(broad.item.text);
    print(broad.take().text);
    print(classOutput.item.text);

    value boxed = Box<Sink<Named>>(writer);
    Parcel<Sink<Named>> parcel = boxed;
    Parcel<Sink<Label>> nested = nestedView(parcel);
    nested.item.put(label);
    nestedSinkView(ParcelWriter()).put(exact);
    nestedClassView(boxed).item.put(label);
}
