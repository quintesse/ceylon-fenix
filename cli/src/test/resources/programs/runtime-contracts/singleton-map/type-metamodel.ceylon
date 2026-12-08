import ceylon.language.meta { literal=typeLiteral, modules }
import ceylon.language.meta.declaration {
    ClassWithInitializerDeclaration, InterfaceDeclaration, OpenClassOrInterfaceType,
    OpenClassType, OpenInterfaceType, OpenTypeVariable, TypeParameter, Variance
}
import ceylon.language.meta.model { Class, Generic, Interface, Type }

OpenClassType? ordinaryOpenClass(Class<Singleton<Character>, [Character]> applied) {
    if (is OpenClassType face = applied.declaration.openType) { return face; }
    return null;
}

OpenInterfaceType? ordinaryOpenInterface(Interface<Iterator<Nothing>> applied) {
    if (is OpenInterfaceType face = applied.declaration.openType) { return face; }
    return null;
}

String ordinaryOpenMap(OpenClassOrInterfaceType face, TypeParameter key) {
    if (is OpenTypeVariable variable = face.typeArguments[key]) { return variable.declaration.qualifiedName; }
    return "no variable";
}

String ordinaryOpenList(OpenClassOrInterfaceType face, Integer index) {
    if (is OpenTypeVariable variable = face.typeArgumentList[index]) { return variable.declaration.qualifiedName; }
    return "no variable";
}

String ordinaryOpenDefault(TypeParameter key) {
    if (is OpenClassType face = key.defaultTypeArgument) { return face.declaration.qualifiedName; }
    return "no class";
}

Boolean ordinaryLoopEvery(Iterable<Integer?,Null> input, Integer limit)
    => input.every((Integer? item) => (item else 0) >= limit);
Integer ordinaryLoopFind(Iterable<Integer?,Null> input, Integer limit, Boolean last) {
    if (last) { return input.findLast((Integer item) => item >= limit) else -1; }
    return input.find((Integer item) => item >= limit) else -1;
}
Integer ordinaryLoopCount(Iterable<Integer?,Null> input, Integer limit)
    => input.count((Integer? item) => (item else 0) >= limit);
void ordinaryLoopEach(Iterable<Integer?,Null> input, Integer bias) {
    input.each(void (Integer? item) { print((item else 0) + bias); });
}
String ordinaryLoopReduce(Iterable<Integer?,Null> input, String tag) {
    if (is String result = input.reduce<String>((String|Integer? prior, Integer? item) =>
        (if (is String previous = prior) then previous else tag) + (item else 0).string)) {
        return result;
    }
    return "none";
}

Singleton<Character> ordinaryConstructSingleton(Character input) {
    value model = literal<Singleton<Character>>();
    if (is Class<Singleton<Character>,[Character]> applied = model) {
        value direct = applied(input);
        value positional = applied.apply(input);
        value spread = applied.apply(*[input]);
        value named = applied.namedApply(["element"->input]);
        assert (direct.first == input && positional.first == input && spread.first == input && named.first == input);
        return named;
    }
    throw AssertionError("Missing applied Singleton");
}

Character ordinaryConstructCharacter(Character input) {
    value model = literal<Character>();
    if (is Class<Character,[Character]> applied = model) {
        return applied.apply(input);
    }
    throw AssertionError("Missing applied Character");
}

Singleton<Character> ordinaryPositional(Class<Singleton<Character>,[Character]> model,
        Character[] sequence, Character input, Integer route) {
    if (route == 0) { return model.apply(); }
    if (route == 1) { return model.apply(input,input); }
    if (route == 2) { return model.apply([input]); }
    if (route == 3) { return model.apply(sequence); }
    if (route == 4) { return model.apply(*sequence); }
    if (route == 5) { return model.apply(input,*sequence); }
    if (route == 6) { return model.apply([]); }
    if (route == 9) {
        model.apply(input,*sequence);
        return model.apply(input);
    }
    return model.apply(null);
}

Singleton<Character> ordinaryStoredPositional(Class<Singleton<Character>,[Character]> model,
        Character input, Integer route) {
    if (route == 0) {
        Character[] stored = [input];
        return model.apply(*stored);
    }
    if (route == 1) {
        Character[] stored = [input];
        return model.apply(stored);
    }
    if (route == 2) {
        value concrete = Singleton(input);
        return model.apply(*concrete);
    }
    if (route == 3) {
        value concrete = Singleton(input);
        return model.apply(concrete);
    }
    if (route == 4) {
        Character[] widened = Singleton(input);
        return model.apply(*widened);
    }
    if (route == 5) {
        value concrete = Singleton(input);
        Character[] widened = concrete;
        return model.apply(*widened);
    }
    if (route == 6) {
        value concrete = Singleton(input);
        Character[] widened = concrete;
        return model.apply(widened);
    }
    if (route == 8) {
        Character[] emptyArguments = [];
        return model.apply(*emptyArguments);
    }
    if (route == 9) {
        Character[] emptyArguments = [];
        return model.apply(emptyArguments);
    }
    value exact = [input];
    return model.apply(*exact);
}

Boolean ordinaryClassVariance(Type<Singleton<Character>> input, Integer route) {
    if (route == 0) {
        if (is Class<Singleton<Character>,[Nothing]> narrowed = input) { return narrowed.typeOf(null) == false; }
    }
    else {
        if (is Class<Singleton<Character>,[Character]> narrowed = input) { return narrowed.typeOf(null) == false; }
    }
    return false;
}

Type<Iterator<Nothing>> ordinaryAppliedInterface() => literal<Iterator<Nothing>>();
InterfaceDeclaration ordinaryIteratorDeclaration() => `interface Iterator`;

String ordinaryNarrowInterface(Type<Iterator<Nothing>> input) {
    if (is Interface<Iterator<Nothing>> applied = input) {
        return applied.declaration.qualifiedName;
    }
    return "missing";
}

Boolean ordinaryInterfaceContainsEmpty(Type<Iterator<Nothing>> input) => input.typeOf(emptyIterator);
Boolean ordinaryInterfaceContainsNull() => literal<Iterator<Nothing>>().typeOf(null);
Type<Iterator<Nothing>> ordinaryInterfaceUnion(Type<Iterator<Nothing>> input) => input.union(input);

Type<Anything>? ordinaryTypeArguments(Generic input) {
    for (item in input.typeArgumentList) { return item; }
    return null;
}

[Type<Anything>,Variance]? ordinaryVariantArguments(Generic input) {
    for (item in input.typeArgumentWithVarianceList) { return item; }
    return null;
}

[Type<Anything>,Variance]? ordinaryPairItems(Collection<[Type<Anything>,Variance]> input) {
    for (item in input) { return item; }
    return null;
}

Boolean ordinaryPairContains(Collection<[Type<Anything>,Variance]> input, [Type<Anything>,Variance] pair)
    => input.contains(pair);

Integer ordinaryLookup(Map<String,Integer?> table, Object key) {
    Integer? found = table[key];
    return found else -1;
}

String ordinaryFirst(Collection<String> source) {
    for (participant in source) { return participant; }
    return "empty";
}

Integer ordinaryCharacterDefault(Map<String,Integer?> table, Object key, Character fallback) {
    value chosen = table.getOrDefault<Character>(key,fallback);
    if (is Integer chosen) { return chosen; }
    if (is Character chosen) { return chosen.integer; }
    return -1;
}

String ordinaryStringDefault(Map<String,Integer?> table, Object key, String fallback) {
    value chosen = table.getOrDefault<String>(key,fallback);
    if (is Integer chosen) { return chosen.string; }
    if (is String chosen) { return chosen; }
    return "present null";
}

String ordinaryCharacterOrString(Map<String,String?> table, Character fallback, Object key) {
    value chosen = table.getOrDefault<Character>(key,fallback);
    if (is Character chosen) { return chosen.string; }
    if (is String chosen) { return chosen; }
    return "present null";
}

Map<String,Integer?> ordinarySummary(Iterable<Integer,Null> source, Integer bias) {
    return source.summarize<String,Integer?>(
        (Integer element) => if (element==0) then null else "present",
        (Integer? previous, Integer element) => (previous else bias) + element);
}

Map<String,Integer?> ordinaryFactory(Iterable<String->Integer?,Null> source, Integer bias, Integer scale) {
    return map<String,Integer?>(source, (Integer? earlier, Integer? later)
        => (earlier else bias)*scale + (later else bias));
}

Map<String,Integer> ordinaryArray(Array<Integer> input)
    => input.summarize<String,Integer>((Integer e) => "bucket",
        (Integer? prior, Integer e) => if (exists prior) then prior+e else e);

Map<String,Integer> ordinarySized(Integer count) {
    Array<Integer> input = Array<Integer>.ofSize(count, 6);
    return input.summarize<String,Integer>((Integer e) => "bucket",
        (Integer? prior, Integer e) => if (exists prior) then prior+e else e);
}

Character? ordinaryOptionalCharacter(Map<String,Character?> input, String key)
    => input.get(key);

Set<String> ordinaryKeys(Map<String,Integer?> values) => values.keys;
Category<Object> ordinaryCorrespondenceKeys(Correspondence<Object,Integer?> values) => values.keys;
Set<String> ordinarySet(Iterable<String,Null> input) => set<String>(input);
String? ordinaryIdentity(String? input) => identity<String?>(input);
Set<String> ordinarySetIdentity(Set<String> input) => identity<Set<String>>(input);
Boolean ordinarySetDiffers(Set<String> left, Set<String> right) => left != right;

class KeyIdentityToken(shared Integer number) {}
Integer ordinaryPrivateIdentity(Integer number) {
    value token = KeyIdentityToken(number);
    KeyIdentityToken same = identity<KeyIdentityToken>(token);
    return same.number;
}

shared void run() {
    value first = literal<Nothing>();
    value again = literal<Nothing>();
    print(first.string);
    print(first == again);
    print(first.typeOf(null));
    print(first.exactly(again));
    print(first.supertypeOf(again));
    print(first.subtypeOf(again));
    print(first.union<Nothing>(again) == again);
    print(first.intersection<Nothing>(again) == first);

    Entry<String,Integer?> number = Entry("n",17);
    Entry<Integer,Integer?> absent = 17->null;
    Integer? present = number.item;
    Integer? missing = absent.item;
    print(number.string);
    print(present else -1);
    if (exists item = present) { print(item); }
    print(absent.string);
    print(absent.key);
    print(missing else -1);
    if (exists item = missing) { print(item); } else { print("absent"); }
    declarationContainers();
    typeParameterDeclarations();
    ordinaryArgumentSequences();
    ordinaryVariadicSequences();
}

void declarationContainers() {
    print(modules.list.size);
    for (mod in modules.list) { print(mod.name); print(mod.version); }
    if (exists lang = modules.find("ceylon.language", "1.3.4-SNAPSHOT")) {
        print(lang.qualifiedName);
        print(lang.members.size);
        print(lang.annotated<Annotation>());
        for (pkg in lang.members) { print(pkg.name); print(pkg.\ishared); }
        if (exists pkg = lang.findImportedPackage("java.lang")) {
            print(pkg.container.name);
            print(pkg.annotated<Annotation>());
        }
        if (exists dep = lang.dependencies[0]) {
            print(dep.name);
            print(dep.optional);
            print(dep.\ishared);
            print(dep.container.name);
        }
    }
    if (exists missing = modules.find("unknown", "7")) { print(missing.name); }
    else { print("missing"); }
    if (exists defaultModule = modules.\idefault) { print(defaultModule.name); }
    else { print("no default"); }
}

void typeParameterDeclarations() {
    ClassWithInitializerDeclaration a = `class Character`;
    ClassWithInitializerDeclaration b = `class Singleton`;
    print(a.name);
    print(a.typeParameterDeclarations.empty);
    print(a.annotated<Annotation>());
    print(b.name);
    for (p in b.typeParameterDeclarations) { print(p.qualifiedName); print(p.defaulted); }
    if (exists element = b.getTypeParameterDeclaration("Element")) {
        print(element.container.name);
        print(element.container.containingPackage.name);
        print(element.container.containingModule.version);
        print(element.caseTypes.size);
    }
}
