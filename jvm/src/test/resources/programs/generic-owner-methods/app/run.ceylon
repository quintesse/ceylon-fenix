import api { Pick, Forward, Named, Label }
import impl { Chooser, Fixed }
import other { OtherLabel=Label }

Pick<Named> receiver(Pick<Named> pick) {
    print("receiver");
    return pick;
}

Label argument(Label next) {
    print("argument");
    return next;
}

shared void run() {
    value item = Label("owner");
    value next = Label("explicit");
    value distinct = OtherLabel("inferred");
    value chooser = Chooser<Named>("chooser");
    Forward<Named> exact = chooser;
    Pick<Named> view = exact;
    print(chooser.use<Label>(item, next) === next);
    print(view.use<Label>(item, next) === next);
    print(view.use(item, distinct) === distinct);
    print(exact.choose(item, next) === next);

    value retained = receiver(view).use<Label>;
    print("retained");
    print(retained(item, argument(next)) === next);
    print(retained(item, next) === next);

    value concrete = Fixed("fixed");
    Pick<Named> fixed = concrete;
    print(fixed.use<OtherLabel>(item, distinct).text);
    print(fixed.choose(item, next).text);
    value fixedReference = concrete.use<OtherLabel>;
    print(fixedReference(item, distinct) === distinct);
}
