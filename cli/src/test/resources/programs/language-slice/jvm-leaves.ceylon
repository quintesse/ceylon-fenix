import ceylon.language { hash = identityHash, upper = infinity }

class Tag(shared String label) {}
Tag makeTag() => Tag("same object");
Integer hashOfTag(Identifiable tag) => hash(tag);

shared void run() {
    value tag = makeTag();
    value sameTag = tag;
    print(hashOfTag(tag) == hashOfTag(sameTag));
    print(upper > 1.0);
}
