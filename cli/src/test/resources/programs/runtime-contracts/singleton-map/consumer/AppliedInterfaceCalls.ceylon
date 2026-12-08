import ceylon.language.meta.declaration {
    Declaration, InterfaceDeclaration, NestableDeclaration, Package, TypeParameter, Variance
}
import ceylon.language.meta.model { Declared, Generic, Interface, InterfaceModel, Model, Type }

shared class AppliedInterfaceCalls() {
    shared Generic generic(Interface<Iterator<Nothing>> model) => model;
    shared Model model(Interface<Iterator<Nothing>> applied) => applied;
    shared Declared declared(Model model) => model;
    shared Type<Iterator<Nothing>> type(Interface<Iterator<Nothing>> model) => model;
    shared InterfaceDeclaration interfaceDeclaration(InterfaceModel<Iterator<Nothing>> model) => model.declaration;
    shared NestableDeclaration modelDeclaration(Model model) => model.declaration;
    shared Declaration declaredDeclaration(Declared model) => model.declaration;
    shared Type<Anything>? modelContainer(Model model) => model.container;
    shared Type<Anything>|Package? declaredContainer(Declared model) => model.container;

    shared Map<TypeParameter,Type<Anything>> arguments(Generic model) => model.typeArguments;
    shared Map<TypeParameter,[Type<Anything>,Variance]> variances(Generic model) => model.typeArgumentWithVariances;
    shared Type<Anything>[] argumentsList(Generic model) => model.typeArgumentList;
    shared [Type<Anything>,Variance][] varianceList(Generic model) => model.typeArgumentWithVarianceList;
    shared Map<TypeParameter,Type<Anything>> directArguments(Interface<Iterator<Nothing>> model) => model.typeArguments;
    shared Map<TypeParameter,[Type<Anything>,Variance]> directVariances(Interface<Iterator<Nothing>> model)
        => model.typeArgumentWithVariances;
    shared Type<Anything>[] directArgumentsList(Interface<Iterator<Nothing>> model) => model.typeArgumentList;
    shared [Type<Anything>,Variance][] directVarianceList(Interface<Iterator<Nothing>> model)
        => model.typeArgumentWithVarianceList;
    shared TypeParameter? parameter(InterfaceDeclaration declaration) => declaration.getTypeParameterDeclaration("Element");
    shared Package ownerPackage(InterfaceDeclaration declaration) => declaration.containingPackage;
    shared Boolean containsEmpty(Type<Iterator<Nothing>> model) => model.typeOf(emptyIterator);
    shared Boolean containsCharacter(Type<Iterator<Nothing>> model, Character character) => model.typeOf(character);
    shared Boolean containsNull(Type<Iterator<Nothing>> model) => model.typeOf(null);
    shared Boolean exactly(Type<Iterator<Nothing>> model, Type<Anything> expected) => model.exactly(expected);
    shared Type<Iterator<Nothing>> unionSelf(Type<Iterator<Nothing>> model) => model.union(model);
}
