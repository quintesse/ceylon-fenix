import ceylon.language.meta.declaration {
    ClassDeclaration, InterfaceDeclaration, OpenClassOrInterfaceType,
    OpenClassType, OpenInterfaceType, OpenType, OpenTypeArgument,
    OpenTypeVariable, TypeParameter, Variance
}
import ceylon.language.meta.model { Class, Interface }

shared class OpenNominalCalls() {
    shared OpenClassType? openClass(Class<Singleton<Character>, [Character]> applied) {
        if (is OpenClassType face = applied.declaration.openType) {
            return face;
        }
        return null;
    }

    shared OpenInterfaceType? openInterface(Interface<Iterator<Nothing>> applied) {
        if (is OpenInterfaceType face = applied.declaration.openType) {
            return face;
        }
        return null;
    }

    shared ClassDeclaration classDeclaration(OpenClassType face) => face.declaration;
    shared InterfaceDeclaration interfaceDeclaration(OpenInterfaceType face) => face.declaration;
    shared TypeParameter variableDeclaration(OpenTypeVariable face) => face.declaration;

    shared OpenClassType? extended(OpenClassOrInterfaceType face) => face.extendedType;
    shared OpenInterfaceType[] satisfied(OpenClassOrInterfaceType face) => face.satisfiedTypes;
    shared Map<TypeParameter, OpenType> arguments(OpenClassOrInterfaceType face) => face.typeArguments;
    shared OpenType[] argumentList(OpenClassOrInterfaceType face) => face.typeArgumentList;
    shared Map<TypeParameter, OpenTypeArgument> variances(OpenClassOrInterfaceType face) => face.typeArgumentWithVariances;
    shared OpenTypeArgument[] varianceList(OpenClassOrInterfaceType face) => face.typeArgumentWithVarianceList;
    shared OpenType? mapLookup(Map<TypeParameter, OpenType> arguments, TypeParameter key) => arguments[key];
    shared OpenTypeArgument? mapVariance(Map<TypeParameter, OpenTypeArgument> arguments, TypeParameter key) => arguments.get(key);
    shared OpenType? listLookup(OpenType[] arguments, Integer index) => arguments[index];
    shared OpenTypeArgument? listVariance(OpenTypeArgument[] arguments, Integer index) => arguments[index];
    shared String mapVariable(OpenClassOrInterfaceType face, TypeParameter key) {
        if (is OpenTypeVariable variable = face.typeArguments[key]) {
            return variable.declaration.qualifiedName;
        }
        return "no variable";
    }
    shared String listVariable(OpenClassOrInterfaceType face, Integer index) {
        if (is OpenTypeVariable variable = face.typeArgumentList[index]) {
            return variable.declaration.qualifiedName;
        }
        return "no variable";
    }
    shared String defaultClass(TypeParameter key) {
        if (is OpenClassType face = key.defaultTypeArgument) {
            return face.declaration.qualifiedName;
        }
        return "no class";
    }
    shared OpenType argument(OpenTypeArgument pair) => pair[0];
    shared Variance variance(OpenTypeArgument pair) => pair[1];
    shared Boolean equal(OpenType first, OpenType second) => first == second;
    shared Integer hashOf(OpenType face) => face.hash;
    shared String render(OpenType face) => face.string;
}
