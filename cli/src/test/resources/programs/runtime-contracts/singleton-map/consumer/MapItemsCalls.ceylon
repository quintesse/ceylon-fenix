import ceylon.language.meta.declaration { TypeParameter, Variance }
import ceylon.language.meta.model { Generic, Type }

shared class MapItemsCalls() {
    shared Collection<Integer?> items(Map<String,Integer?> source) => source.items;
    shared Integer size(Collection<Integer?> source) => source.size;
    shared Collection<Integer?> copy(Collection<Integer?> source) => source.clone();

    shared Collection<Type<Anything>> typeItems(Map<TypeParameter,Type<Anything>> source) => source.items;
    shared Collection<Type<Anything>> typeCopy(Collection<Type<Anything>> source) => source.clone();
    shared Collection<[Type<Anything>,Variance]> varianceItems(Map<TypeParameter,[Type<Anything>,Variance]> source)
            => source.items;
    shared Integer typeSize(Generic source) => source.typeArgumentList.size;
    shared Integer varianceSize(Generic source) => source.typeArgumentWithVarianceList.size;
    shared Type<Anything>? firstType(Generic source) => source.typeArgumentList[0];
    shared [Type<Anything>,Variance]? firstVariance(Generic source) => source.typeArgumentWithVarianceList[0];

    shared Type<Anything>? traverseType(Generic source) {
        for (item in source.typeArgumentList) { return item; }
        return null;
    }

    shared [Type<Anything>,Variance]? traverseVariance(Generic source) {
        for (item in source.typeArgumentWithVarianceList) { return item; }
        return null;
    }

    shared [Type<Anything>,Variance]? traverseItems(Collection<[Type<Anything>,Variance]> source) {
        for (item in source) { return item; }
        return null;
    }

    shared Boolean containsPair(Collection<[Type<Anything>,Variance]> source, [Type<Anything>,Variance] pair)
            => source.contains(pair);
}
