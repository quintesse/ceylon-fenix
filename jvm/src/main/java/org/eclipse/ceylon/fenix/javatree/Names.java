package org.eclipse.ceylon.fenix.javatree;

public final class Names {
    private final java.util.Map<String, Name> names = new java.util.HashMap<>();
    public final Name empty = fromString(""), init = fromString("<init>"),
            _this = fromString("this"), _super = fromString("super"), length = fromString("length");
    public static Names instance(Context context) {
        Names result = context.get(Names.class);
        if (result == null) { result = new Names(); context.put(Names.class, result); }
        return result;
    }
    public Name fromString(String value) { return names.computeIfAbsent(value, Name::new); }
}
