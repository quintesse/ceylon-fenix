interface Pipeline<Element, Absent> satisfies Iterable<Element, Absent>
        given Absent satisfies Null {
    shared default Iterable<Result, Absent> composed<Result>(
            Element firstStep(Element item), Result secondStep(Element item))
            => { for (item in this) secondStep(firstStep(item)) };

    shared default Iterable<Result, Absent> direct<Result>(
            Element firstStep(Element item), Result secondStep(Element item))
            => { for (item in this) secondStep(item) };
}
