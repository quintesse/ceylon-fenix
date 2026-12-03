class Tag(shared String name, shared Integer failureStage) {
    shared Tag marked(String effect) { print(effect); return this; }
}

void failAt(Integer stage, Integer here) {
    if (stage == here) {
        value zero = 0;
        print(1 / zero);
    }
}

Tag superLeft(Tag incoming) {
    print("super-left");
    failAt(incoming.failureStage, 1);
    return incoming;
}

interface View {
    shared formal Tag read();
    shared formal Tag current;
}

class Parent(shared Tag left, shared Tag right) satisfies View {
    print("parent-enter");
    Tag saved = left.marked("parent-store");
    failAt(saved.failureStage, 2);
    print("parent-done");

    shared actual default Tag read() => saved;
    shared actual default Tag current => left;
}

class Child(Tag incoming, shared Tag extra, Boolean pick)
        extends Parent(superLeft(incoming),
            if (pick) then extra.marked("super-right") else incoming.marked("super-alternate")) {
    print("child-enter");
    Tag saved = extra.marked("child-store");
    failAt(saved.failureStage, 3);
    print("child-done");

    shared actual Tag read() => right;
    shared actual Tag current => saved;
    shared Tag own => incoming;
}

Boolean choose(Boolean pick) {
    print("call-pick");
    return pick;
}

Child attempt(Tag incoming, Tag extra, Boolean pick) {
    value child = Child(incoming.marked("call-left"), extra.marked("call-right"), choose(pick));
    print("caller");
    return child;
}

void trigger(Integer stage) {
    attempt(Tag("failed-left", stage), Tag("failed-right", stage), true);
    print("published");
}

shared void run() {
    value firstLeft = Tag("first-left", 0);
    value firstRight = Tag("first-right", 0);
    value secondLeft = Tag("second-left", 0);
    value secondRight = Tag("second-right", 0);

    value first = attempt(firstLeft, firstRight, true);
    value second = attempt(secondLeft, secondRight, false);
    print(!(first === second));
    print(first.own === firstLeft && first.extra === firstRight);
    print(second.own === secondLeft && second.extra === secondRight);

    Parent firstParent = first;
    Parent secondParent = second;
    print(firstParent.left === firstLeft && firstParent.right === firstRight);
    print(secondParent.left === secondLeft && secondParent.right === secondLeft);
    print(firstParent.read() === firstRight && firstParent.current === firstRight);
    print(secondParent.read() === secondLeft && secondParent.current === secondRight);

    View firstView = firstParent;
    View secondView = second;
    print(firstView.read() === firstRight && firstView.current === firstRight);
    print(secondView.read() === secondLeft && secondView.current === secondRight);

    Parent direct = Parent(firstLeft, firstRight);
    View directView = direct;
    print(direct.read() === firstLeft && direct.current === firstLeft);
    print(directView.read() === firstLeft && directView.current === firstLeft);
}
