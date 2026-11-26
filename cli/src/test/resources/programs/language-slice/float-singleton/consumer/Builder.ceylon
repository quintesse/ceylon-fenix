import ceylon.language { TextBuilder=StringBuilder }

shared class Builder() {
    shared StringBuilder create() => TextBuilder();

    shared StringBuilder append(StringBuilder input, String text, Character item)
            => input.append(text).appendCharacter(item);

    shared String content(StringBuilder input) => input.string;
    shared Boolean contains(StringBuilder input, Character item) => input.contains(item);
    shared Boolean containsText(StringBuilder input, String item) => input.contains(item);
    shared Boolean containsAny(StringBuilder input, String items) => input.containsAny(items);
    shared Boolean candidates(StringBuilder input, Iterable<Character,Null> items) => input.containsAny(items);
    shared Boolean empty(StringBuilder input) => input.containsAny([]);
    shared Iterator<Character> cursor(StringBuilder input) => input.iterator();
    shared Character|Finished pull(Iterator<Character> cursor) => cursor.next();
}
