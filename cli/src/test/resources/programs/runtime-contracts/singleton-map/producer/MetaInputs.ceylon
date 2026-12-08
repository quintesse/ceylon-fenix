import ceylon.language.meta.model { Type, TypeArgument }
import ceylon.language.meta.declaration { Variance }

shared class MetaInputs() {
    shared TypeArgument argument(Type<> type, Variance variance) => [type, variance];
    shared Entry<String,Type<>?> named(String key, Type<>? item) => Entry(key,item);
    shared Entry<String,Type<>?> arrow(String key, Type<>? item) => key->item;
    shared [String,Type<>?] pair(Entry<String,Type<>?> input) => input.pair;
    shared String text(Entry<String,Type<>?> input) => input.string;
    shared Integer entryHash(Entry<String,Type<>?> input) => input.hash;
    shared String numericText(Entry<Integer,Integer?> input) => input.string;
    shared Integer numericItem(Entry<Integer,Integer?> input) {
        if (exists item = input.item) { return item; }
        return -1;
    }
    shared Boolean same(Entry<String,Type<>?> left, Entry<String,Type<>?> right) => left == right;
    shared String coalescedText(Entry<String,Type<>?> input) {
        if (exists item = input.coalesced) { return item.string; }
        return "<absent>";
    }
}
