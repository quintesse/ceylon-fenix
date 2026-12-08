import ceylon.language.meta.declaration { ClassWithInitializerDeclaration, GenericDeclaration, NestableDeclaration, OpenType, TypeParameter, Variance }
import ceylon.language.meta.model { Type }

shared class TypeArgumentCalls() {
    shared ClassWithInitializerDeclaration singleton() => `class Singleton`;
    shared ClassWithInitializerDeclaration character() => `class Character`;
    shared TypeParameter[] parameters(GenericDeclaration owner) => owner.typeParameterDeclarations;
    shared TypeParameter? parameter(GenericDeclaration owner, String name) => owner.getTypeParameterDeclaration(name);
    shared NestableDeclaration container(TypeParameter parameterModel) => parameterModel.container;
    shared OpenType? defaultType(TypeParameter parameterModel) => parameterModel.defaultTypeArgument;
    shared OpenType[] caseTypes(TypeParameter parameterModel) => parameterModel.caseTypes;
    shared OpenType[] satisfiedTypes(TypeParameter parameterModel) => parameterModel.satisfiedTypes;
    shared Variance variance(TypeParameter parameterModel) => parameterModel.variance;
    shared String firstName(GenericDeclaration owner) {
        for (parameter in owner.typeParameterDeclarations) { return parameter.name; }
        return "empty";
    }
    shared Type<Anything>? find(Map<TypeParameter,Type<Anything>> arguments, TypeParameter key) => arguments[key];
    shared Boolean defines(Map<TypeParameter,Type<Anything>> arguments, TypeParameter key) => arguments.defines(key);
    shared Type<Anything>? first(Map<TypeParameter,Type<Anything>> arguments) {
        for (entry in arguments) { return entry.item; }
        return null;
    }
    shared TypeParameter? firstKey(Map<TypeParameter,Type<Anything>> arguments) {
        for (entry in arguments) { return entry.key; }
        return null;
    }
    shared [Type<Anything>,Variance]? variant(Map<TypeParameter,[Type<Anything>,Variance]> arguments, TypeParameter key) => arguments[key];
    shared [Type<Anything>,Variance]? firstVariant(Map<TypeParameter,[Type<Anything>,Variance]> arguments) {
        for (entry in arguments) { return entry.item; }
        return null;
    }

    shared Correspondence<TypeParameter,Type<Anything>> correspondence(Map<TypeParameter,Type<Anything>> arguments) => arguments;
    shared Type<Anything>? correspondenceGet(Correspondence<TypeParameter,Type<Anything>> source, TypeParameter key) => source.get(key);
    shared Type<Anything>? correspondenceIndex(Correspondence<TypeParameter,Type<Anything>> source, TypeParameter key) => source[key];
    shared Boolean correspondenceDefines(Correspondence<TypeParameter,Type<Anything>> source, TypeParameter key) => source.defines(key);

    shared Correspondence<TypeParameter,[Type<Anything>,Variance]> varianceCorrespondence(
        Map<TypeParameter,[Type<Anything>,Variance]> arguments) => arguments;
    shared [Type<Anything>,Variance]? varianceCorrespondenceGet(
        Correspondence<TypeParameter,[Type<Anything>,Variance]> source, TypeParameter key) => source.get(key);
    shared [Type<Anything>,Variance]? varianceCorrespondenceIndex(
        Correspondence<TypeParameter,[Type<Anything>,Variance]> source, TypeParameter key) => source[key];
    shared Boolean varianceCorrespondenceDefines(
        Correspondence<TypeParameter,[Type<Anything>,Variance]> source, TypeParameter key) => source.defines(key);
}
