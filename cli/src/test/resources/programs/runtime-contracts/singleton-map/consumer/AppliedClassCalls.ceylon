import ceylon.language.meta.model { Class, ClassModel, Generic, Applicable, Type }
import ceylon.language.meta.declaration { ClassDeclaration, TypeParameter, Variance }

shared class AppliedClassCalls() {
    shared ClassModel<Singleton<Character>,[Character]> model(Class<Singleton<Character>,[Character]> applied) => applied;
    shared Generic generic(ClassModel<Singleton<Character>,[Character]> applied) => applied;
    shared ClassDeclaration declaration(ClassModel<Singleton<Character>,[Character]> applied) => applied.declaration;
    shared Map<TypeParameter,Type<Anything>> arguments(Class<Singleton<Character>,[Character]> applied) => applied.typeArguments;
    shared Map<TypeParameter,[Type<Anything>,Variance]> variances(Class<Singleton<Character>,[Character]> applied) => applied.typeArgumentWithVariances;
    shared Type<Anything>[] argumentList(Class<Singleton<Character>,[Character]> applied) => applied.typeArgumentList;
    shared [Type<Anything>,Variance][] varianceList(Class<Singleton<Character>,[Character]> applied) => applied.typeArgumentWithVarianceList;

    shared Singleton<Character> positional(Applicable<Singleton<Character>,[Character]> applied, Character[] arguments)
        => applied.apply(*arguments);
    shared Singleton<Character> listed(Applicable<Singleton<Character>,[Character]> applied, Character input)
        => applied.apply(input);
    shared Singleton<Character> spreadTuple(Applicable<Singleton<Character>,[Character]> applied, Character input)
        => applied.apply(*[input]);
    shared Singleton<Character> listedTuple(Applicable<Singleton<Character>,[Character]> applied, Character input)
        => applied.apply([input]);
    shared Singleton<Character> listedSequence(Applicable<Singleton<Character>,[Character]> applied, Character[] arguments)
        => applied.apply(arguments);
    shared Singleton<Character> mixed(Applicable<Singleton<Character>,[Character]> applied, Character input, Character[] arguments)
        => applied.apply(input,*arguments);
    shared void effect(Applicable<Singleton<Character>,[Character]> applied, Character input, Character[] arguments) {
        applied.apply(input,*arguments);
    }
    shared Singleton<Character> two(Applicable<Singleton<Character>,[Character]> applied, Character first, Character next)
        => applied.apply(first,next);
    shared Singleton<Character> zero(Applicable<Singleton<Character>,[Character]> applied) => applied.apply();
    shared Boolean bottomArguments(Type<Singleton<Character>> model) {
        if (is Class<Singleton<Character>,[Nothing]> applied = model) { return applied.typeOf(null) == false; }
        return false;
    }
    shared Boolean characterArguments(Type<Singleton<Character>> model) {
        if (is Class<Singleton<Character>,[Character]> applied = model) { return applied.typeOf(null) == false; }
        return false;
    }
    shared Singleton<Character> concreteSpread(Class<Singleton<Character>,[Character]> applied, Singleton<Character> arguments)
        => applied.apply(*arguments);
    shared Singleton<Character> concreteListed(Class<Singleton<Character>,[Character]> applied, Singleton<Character> arguments)
        => applied.apply(arguments);
    shared Singleton<Character> storedSpread(Class<Singleton<Character>,[Character]> applied, Character input) {
        Character[] stored = [input];
        return applied.apply(*stored);
    }
    shared Singleton<Character> storedListed(Class<Singleton<Character>,[Character]> applied, Character input) {
        Character[] stored = [input];
        return applied.apply(stored);
    }
    shared Singleton<Character> named(Class<Singleton<Character>,[Character]> applied, {<String->Character>*} arguments)
        => applied.namedApply(arguments);
    shared Singleton<Character> call(Class<Singleton<Character>,[Character]> applied, Character input) => applied(input);
    shared Character character(Class<Character,[Character]> applied, Character[] arguments) => applied.apply(*arguments);
    shared Boolean exact(Class<Character,[Character]> model, Type<Character> other) => model.exactly(other);
    shared Type<Character> unionSelf(Class<Character,[Character]> model) => model.union(model);
    shared Boolean containsSingleton(Class<Singleton<Character>,[Character]> model, Singleton<Character> input) => model.typeOf(input);
    shared Boolean containsNull(Class<Character,[Character]> model) => model.typeOf(null);

    shared Singleton<Nothing> bottomApply(Class<Singleton<Nothing>,[Nothing]> applied, Character[] arguments)
        => applied.apply(*arguments);
    shared Singleton<Nothing> bottomNamed(Class<Singleton<Nothing>,[Nothing]> applied, {<String->Character>*} arguments)
        => applied.namedApply(arguments);
}
