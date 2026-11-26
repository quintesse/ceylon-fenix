package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFloatParser;

/** JVM projection of the checked private suffix switch and native conversion. */
final class FloatParserRuntimeProduct {
    static final String OWNER = "ceylon.language.parseFloat_";
    static final String UTIL = "org.eclipse.ceylon.compiler.java.Util";
    static final String BINDINGS = "float-parser-inputs-bindings.tsv";
    static final String RECORD = """
            role\towner\tmember\tdescriptor\tdeclared throws
            checked private suffix\tceylon.language.parseFloat_\tparseSuffix\t(I)J\t
            checked private JVM implementation\tceylon.language.parseFloat_\tnativeParseFloat\t(Ljava/lang/String;)D\t
            measured java.base leaf\tjava.lang.Double\tparseDouble\t(Ljava/lang/String;)D\tjava.lang.NumberFormatException
            native code point slice\tceylon.language.String\tmeasure\t(Ljava/lang/String;JJ)Ljava/lang/String;\t
            native Character membership\tceylon.language.String\tcontains\t(Ljava/lang/String;Ljava/lang/Object;)Z\t
            native code point cursor\tceylon.language.String\titerator\t(Ljava/lang/String;)Lceylon/language/Iterator;\t
            native Throwable message\torg.eclipse.ceylon.compiler.java.Util\tthrowableMessage\t(Ljava/lang/Throwable;)Ljava/lang/String;\t
            """.replace("\t\n", "\n");

    private FloatParserRuntimeProduct() {}

    static void emit(VerifiedFloatParser parser, Map<String, String> sources, String wrapper) {
        var source = new StringBuilder("""
                package ceylon.language;

                final class parseFloat_ {
                    private parseFloat_() {}

                    static long parseSuffix(int suffix) {
                        return switch (suffix) {
                """);
        for (var arm : parser.suffixes())
            source.append("            case ").append(arm.character()).append(" -> ")
                    .append(arm.exponent()).append("L;\n");
        source.append("            default -> throw new AssertionError(")
                .append(JavaEmitter.quote("Assertion failed: " + parser.assertion()))
                .append(" + java.lang.System.lineSeparator() + \"\\tviolated false\");\n        };\n    }\n\n")
                .append("    static double nativeParseFloat(java.lang.String string) {\n        return ")
                .append(parser.leaf().key().owner()).append('.').append(parser.leaf().key().name())
                .append("(string);\n    }\n").append(wrapper).append("}\n");
        if (!wrapper.isEmpty()) source.insert(source.indexOf("final class"), "public ");
        sources.put(OWNER.replace('.', '/') + ".java", source.toString());
    }

    static void verify(ClassLoader loader, boolean publicWrapper) throws ReflectiveOperationException {
        var owner = loader.loadClass(OWNER);
        if (Modifier.isPublic(owner.getModifiers()) != publicWrapper)
            throw new IllegalStateException("Unexpected Float parser owner visibility");
        var lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup());
        lookup.findStatic(owner, "parseSuffix", MethodType.methodType(long.class, int.class));
        lookup.findStatic(owner, "nativeParseFloat", MethodType.methodType(double.class, String.class));
        var string = loader.loadClass(LanguageRuntime.STRING);
        var publicLookup = MethodHandles.publicLookup();
        publicLookup.findStatic(loader.loadClass(UTIL), "throwableMessage",
                MethodType.methodType(String.class, Throwable.class));
        publicLookup.findStatic(string, "measure", MethodType.methodType(String.class, String.class, long.class, long.class));
        publicLookup.findStatic(string, "contains", MethodType.methodType(boolean.class, String.class, Object.class));
        publicLookup.findStatic(string, "iterator", MethodType.methodType(loader.loadClass(LanguageRuntime.ITERATOR), String.class));
    }
}
