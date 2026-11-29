package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.SourcePositions;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.eclipse.ceylon.fenix.jvm.AppliedInterfaceGraph.replace;

/** Original Java bodies and the bounded JVM adaptations reached by the applied interface. */
final class AppliedInterfaceSources {
    private AppliedInterfaceSources() {}

    static String nativeDeclaration(byte[] raw) {
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        return span(lines, 1, 39) + span(lines, 89, 115);
    }

    static String nativeModel(byte[] raw) {
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var result = span(lines, 1, 10) + """
                import ceylon.language.Map;
                import ceylon.language.Sequence;
                import org.eclipse.ceylon.common.Nullable;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
                import org.eclipse.ceylon.compiler.java.metadata.Variance;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                """ + span(lines, 65, 72) + span(lines, 74, 78) + span(lines, 81, 88)
                + span(lines, 96, 106) + span(lines, 108, 111) + "    }\n"
                + span(lines, 129, 161) + span(lines, 1183, 1206) + span(lines, 1339, 1348);
        result = replace(result, "Metamodel.getOrCreateMetamodel(producedType.getDeclaration())",
                "Metamodel.getOrCreateClassOrInterface(producedType.getDeclaration())");
        result = replace(result, span(lines, 132, 135).stripTrailing(), "        checkInit();");
        return result;
    }

    static String metamodel(String base, ClassTree owner, CompilationUnitTree unit, SourcePositions positions, List<String> lines) {
        var source = replace(base, "import java.util.Map;", """
                import java.util.Map;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassOrInterfaceImpl;
                import org.eclipse.ceylon.model.typechecker.model.NothingType;""");
        var dispatch = span(lines, 686, 689).replace("declaration.isToplevel() || isLocalType(declaration)", "declaration.isToplevel()");
        source = replace(source, "        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.NothingType){",
                dispatch + "        }\n        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.NothingType){");
        source = replace(source, "private static <T> ceylon.language.meta.model.Type<T> getAppliedMetamodel(Type pt)",
                "public static <T> ceylon.language.meta.model.Type<T> getAppliedMetamodel(Type pt)");
        source = replace(source, "wrapper instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl declared",
                "wrapper instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassOrInterfaceDeclarationImpl declared");
        source = replace(source, "getOrCreateMetamodel(declared.declaration) != declared",
                "getOrCreateClassOrInterface(declared.declaration) != declared");
        var methods = new StringBuilder();
        methods.append("""
                    public static org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.InterfaceDeclarationImpl getInterfaceDeclaration(Class<?> owner) {
                        return RegisteredLanguageModel.interfaceDeclaration(owner);
                    }

                    public static boolean isRegisteredAppliedInterface(Object value, TypeDescriptor application) {
                        return value instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.InterfaceImpl<?> actual
                                && actual.$getType$().arguments().getFirst().equals(application);
                    }

                    public static boolean isRegisteredMapKey(Object value, TypeDescriptor key) {
                        if (value == null || key == TypeDescriptor.NothingType) return false;
                        if (!(key instanceof TypeDescriptor.Class)) {
                            for (var member : key.getMembers())
                                if (isRegisteredMapKey(value, member)) return true;
                            return false;
                        }
                        var owner = key.getKlass();
                        if (!owner.isInstance(value)) return false;
                        if (!wellFormedMapKey(key)) return false;
                        if (key.arguments().isEmpty()) return true;
                        if (owner == ceylon.language.meta.model.Type.class)
                            return isRegisteredTypeKey((ceylon.language.meta.model.Type<?>) value, key.arguments().getFirst());
                        if (!(value instanceof ReifiedType actual)) return false;
                        var descriptor = actual.$getType$();
                        return wellFormedMapKey(descriptor) && mappedKeySubtype(descriptor, key);
                    }

                    private static boolean isRegisteredTypeKey(ceylon.language.meta.model.Type<?> value, TypeDescriptor expected) {
                        if (value == ceylon.language.meta.model.nothingType_.get_())
                            return mappedKeySubtype(TypeDescriptor.NothingType, expected);
                        var implementation = value.getClass();
                        if (implementation != org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl.class
                                && implementation != org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.InterfaceImpl.class)
                            return false;
                        var applied = (ClassOrInterfaceImpl<?>) value;
                        try {
                            // The existing checked dispatcher uses this conversion to construct the
                            // native model. Validate the semantic target and its reification again
                            // before projecting the implementation onto the Type<Target> interface.
                            var target = getTypeDescriptorForProducedType(getModel(value));
                            return target.equals(applied.$reifiedType) && mappedKeySubtype(target, expected);
                        } catch (IllegalArgumentException unregisteredApplication) {
                            return false;
                        }
                    }

                    private static int covariantKeyArity(Class<?> owner) {
                        if (owner == ceylon.language.Entry.class) return 2;
                        if (owner == ceylon.language.Singleton.class || owner == ceylon.language.meta.model.Type.class) return 1;
                        return 0;
                    }

                    private static boolean wellFormedMapKey(TypeDescriptor descriptor) {
                        if (descriptor == TypeDescriptor.NothingType) return true;
                        if (descriptor instanceof TypeDescriptor.Class) {
                            int arity = covariantKeyArity(descriptor.getKlass());
                            if (arity != 0 && descriptor.arguments().size() != arity) return false;
                            for (var argument : descriptor.arguments()) if (!wellFormedMapKey(argument)) return false;
                        } else {
                            for (var member : descriptor.getMembers()) if (!wellFormedMapKey(member)) return false;
                        }
                        return true;
                    }

                    private static boolean mappedKeySubtype(TypeDescriptor actual, TypeDescriptor expected) {
                        if (actual.equals(expected) || actual == TypeDescriptor.NothingType
                                || expected.equals(TypeDescriptor.klass(ceylon.language.Anything.class))) return true;
                        if (expected == TypeDescriptor.NothingType) return false;
                        if (expected.equals(TypeDescriptor.klass(Object.class)))
                            return !actual.containsNull() && !actual.equals(TypeDescriptor.klass(ceylon.language.Anything.class));
                        if (!(actual instanceof TypeDescriptor.Class)) {
                            for (var member : actual.getMembers()) if (!mappedKeySubtype(member, expected)) return false;
                            return true;
                        }
                        if (!(expected instanceof TypeDescriptor.Class)) {
                            for (var member : expected.getMembers()) if (mappedKeySubtype(actual, member)) return true;
                            return false;
                        }
                        if (actual.equals(ceylon.language.Null.$TypeDescriptor$)
                                || expected.equals(ceylon.language.Null.$TypeDescriptor$)) return false;
                        var owner = expected.getKlass();
                        int arity = covariantKeyArity(owner);
                        // The selected published declarations have only covariant parameters.
                        // Their reified arguments are independent of the closed metamodel inventory.
                        if (arity != 0) {
                            if (actual.getKlass() != owner) return false;
                            var arguments = actual.arguments();
                            var targets = expected.arguments();
                            for (int i = 0; i < arity; i++)
                                if (!mappedKeySubtype(arguments.get(i), targets.get(i))) return false;
                            return true;
                        }
                        if (actual.arguments().isEmpty() && expected.arguments().isEmpty()
                                && java.lang.reflect.Modifier.isFinal(actual.getKlass().getModifiers())
                                && java.lang.reflect.Modifier.isFinal(owner.getModifiers())) return false;
                        return getProducedType(actual).isSubtypeOf(getProducedType(expected));
                    }

                    public static org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassOrInterfaceDeclarationImpl getOrCreateClassOrInterface(Declaration model) {
                        if (model instanceof org.eclipse.ceylon.model.typechecker.model.Interface face)
                            return RegisteredLanguageModel.interfaceDeclaration(face);
                        return getOrCreateMetamodel(model);
                    }

                    public static TypeDescriptor getTypeDescriptorForProducedType(Type type) {
                        if (type.isNothing()) return TypeDescriptor.NothingType;
                        if (type.getQualifyingType() != null || !type.getVarianceOverrides().isEmpty()
                                || RegisteredLanguageModel.physicalClass(type.getDeclaration()) != ceylon.language.Iterator.class
                                || type.getTypeArgumentList().size() != 1 || !type.getTypeArgumentList().getFirst().isNothing())
                            throw new IllegalArgumentException("Expected the registered Iterator<Nothing> application");
                        var argument = getTypeDescriptorForProducedType(type.getTypeArgumentList().getFirst());
                        return TypeDescriptor.klass(ceylon.language.Iterator.class, argument);
                    }

                    private static TypeDescriptor getJavaTypeDescriptor(Class<?> klass) {
                        if (klass.isArray() || klass == Object.class || klass.isMemberClass())
                            throw new IllegalArgumentException("Unbound Java type owner: " + klass.getName());
                """).append(span(lines, 254, 256));
        methods.append(DeclarationContainersProduct.select(owner, unit, positions, lines, "getTypeDescriptor", List.of("Object"), 209, 216)
                .replace("null_.$TypeDescriptor$", "ceylon.language.Null.$TypeDescriptor$"));
        methods.append(DeclarationContainersProduct.select(owner, unit, positions, lines, "getProducedType", List.of("Object"), 357, 362));
        methods.append(span(lines, 1072, 1074)).append(span(lines, 1079, 1083)
                .replace("new NothingType(moduleManager.getModelLoader().getUnit()).getType()", "RegisteredLanguageModel.registeredBottom()"));
        methods.append(span(lines, 1682, 1718)
                .replace("Type instanceType = Metamodel.getProducedType(instance);", """
                        // The admitted Iterator application does not include Null.
                                if (instance == null && RegisteredLanguageModel.physicalClass(producedType.getDeclaration()) == ceylon.language.Iterator.class)
                                    return false;
                                Type instanceType = Metamodel.getProducedType(instance);""")
                .replace("moduleManager.getModelLoader().getUnit()", "RegisteredLanguageModel.registeredUnit()"));
        var arguments = span(lines, 1583, 1618);
        int start = arguments.indexOf("                } else if (val instanceof ceylon.language.meta.declaration.OpenTypeVariable)");
        int end = arguments.indexOf("                } else {", start);
        if (start < 0 || end < 0) throw new IllegalStateException("Unexpected original closed type rendering branch");
        var closedArguments = (arguments.substring(0, start) + arguments.substring(end))
                .replace("!declaration.getTypeParameterDeclarations().getEmpty()", "declaration.getTypeParameterDeclarations().getSize() != 0")
                .replace("Util.assertExists(", "java.util.Objects.requireNonNull(");
        methods.append(closedArguments)
                .append(span(lines, 1620, 1622))
                .append("        if(container == null){\n")
                .append(span(lines, 1632, 1645));
        return replace(source, "    private static IllegalArgumentException newModelError", methods + "\n    private static IllegalArgumentException newModelError");
    }

    static void listMethods(Map<String, String> generated) {
        generated.compute("ceylon/language/List$impl.java", (path, source) -> {
            int close = source.lastIndexOf("\n}");
            if (close < 0) throw new IllegalStateException("Missing selected List companion");
            return source.substring(0, close) + """

                        static boolean listEquals(List<?> list, java.lang.Object other) {
                            if (other instanceof String || !(other instanceof List<?> that)) return false;
                            long size = list.getSize();
                            if (size != that.getSize()) return false;
                            var here = list.iterator();
                            var there = that.iterator();
                            for (long index = 0; index < size; index++) {
                                var a = here.next();
                                var b = there.next();
                                if (a != null ? b == null || !a.equals(b) : b != null) return false;
                            }
                            return true;
                        }

                        static long listHash(List<?> list) {
                            long hash = 1;
                            var iterator = list.iterator();
                            for (java.lang.Object element; (element = iterator.next()) != finished_.get_();) {
                                hash = hash * 31 + elementHash(element);
                            }
                            return hash;
                        }

                        static long elementHash(java.lang.Object element) {
                            if (element instanceof List<?> list && !(element instanceof String)) return listHash(list);
                            if (element instanceof Entry<?, ?> entry) return entry.getHash();
                            return element == null ? 0 : element.hashCode();
                        }

                        @Override public boolean equals(java.lang.Object other) { return listEquals(owner, other); }
                        public long getHash() { return listHash(owner); }
                        @Override public int hashCode() { return (int) getHash(); }""" + source.substring(close);
        });
    }

    static void listOwner(Map<String, String> generated, String source, String name) {
        var methods = name.equals("Singleton") ? """
                    @Override public boolean equals(java.lang.Object other) {
                        if (other instanceof String || !(other instanceof List<?> that) || that.getSize() != 1) return false;
                        var first = that.getFromFirst(0);
                        var element = getFirst();
                        return element == null ? first == null : first != null && first.equals(element);
                    }
                    public long getHash() { return 31 + List$impl.elementHash(getFirst()); }
                """ : """
                    @Override public boolean equals(java.lang.Object other) { return List$impl.listEquals(this, other); }
                    public long getHash() { return List$impl.listHash(this); }
                """;
        generated.compute(source, (path, body) -> {
            var start = body.indexOf("class " + name);
            if (start < 0 || !(body.charAt(start + 6 + name.length()) == '<' || body.charAt(start + 6 + name.length()) == ' '))
                throw new IllegalStateException("Missing selected List owner " + path + ": " + name);
            var brace = body.indexOf('{', start);
            return body.substring(0, brace + 1) + "\n" + methods
                    + "    @Override public int hashCode() { return (int) getHash(); }\n" + body.substring(brace + 1);
        });
    }

    static byte[] tupleMethods(byte[] source, byte[] pinned) {
        var nativeLines = new String(pinned, StandardCharsets.UTF_8).lines().toList();
        var nativeMethods = span(nativeLines, 1551, 1560);
        if (!nativeMethods.contains("$ceylon$language$List$impl().equals(obj)")
                || !nativeMethods.contains("$ceylon$language$List$impl().hashCode()"))
            throw new IllegalStateException("Unexpected original Tuple equality bridge");
        var generated = new String(source, StandardCharsets.UTF_8);
        int at = generated.lastIndexOf("\n}");
        return (generated.substring(0, at) + "\n" + nativeMethods + """

                    public long getHash() { return $ceylon$language$List$impl().getHash(); }

                    private List$impl<Element> $ceylon$language$List$impl() {
                        return new List$impl<>($reifiedElement, this);
                    }
                """ + generated.substring(at)).getBytes(StandardCharsets.UTF_8);
    }

    private static String span(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }
}
