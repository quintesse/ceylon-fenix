shared class Step(shared Integer amount, shared String label) satisfies Invertible<Step> {
    shared actual Step plus(Step other) {
        print(label + ".plus");
        return Step(amount + other.amount, "result");
    }

    shared actual Step negated => negate();

    Step negate() {
        print(label + ".negated");
        return Step(-amount, "inverse");
    }

    Step take(Step operand) {
        print(operand.label);
        return operand;
    }

    shared Step subtract(Invertible<Step> left, Step right) => left.minus(take(right));

    shared Step subtractSelf(Step right) => minus(take(right));

    shared Step operator(Step left, Step right) => take(left) - take(right);

    shared Step add(Summable<Step> left, Step right) => left.plus(right);

    shared Step negateThrough(Invertible<Step> valueToNegate) => valueToNegate.negated;
}
