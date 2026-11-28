package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.StandardCharsets;

/** Extend the installed graph with authenticated interface and object recipes. */
final class AppliedInterfaceGraph {
    private AppliedInterfaceGraph() {}

    static byte[] extend(byte[] base) {
        var source = new String(base, StandardCharsets.UTF_8);
        source = replace(source, "import org.eclipse.ceylon.model.typechecker.model.Declaration;", """
                import org.eclipse.ceylon.model.typechecker.model.Declaration;
                import org.eclipse.ceylon.model.typechecker.model.Interface;
                import org.eclipse.ceylon.model.typechecker.model.Value;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.InterfaceDeclarationImpl;""");
        source = replace(source, "Map<Declaration, ClassWithInitializerDeclarationImpl> classWrappers) implements", """
                Map<Declaration, ClassWithInitializerDeclarationImpl> classWrappers,
                    Map<Class<?>, TypeDeclaration> additionalTypes,
                    Map<Class<?>, Declaration> additionalMembers,
                    Map<Interface, InterfaceDeclarationImpl> interfaceWrappers) implements""");
        source = replace(source, "if (!declarations.containsKey(owner))", "if (!declarations.containsKey(owner) && !additionalTypes.containsKey(owner))");
        source = replace(source, "if (owner == module) {", """
                if (owner == module) {
                    for (var binding : additionalTypes.entrySet()) {
                        if (!binding.getKey().getName().equals(binaryName)) continue;
                        var type = binding.getValue();
                        var member = additionalMembers.get(binding.getKey());
                        var pkg = owners.get(binding.getKey());
                        if (pkg.getModule() == module && pkg.getDirectMember(member.getName(), null, false) == member
                                && type.getUnit() == member.getUnit() && member.getUnit().getPackage() == pkg
                                && (member == type || member instanceof Value value && value.getType().getDeclaration() == type))
                            return type;
                    }""");
        source = replace(source, "var arity = declarations.get(owner).getTypeParameters().size();", """
                var registered = additionalTypes.containsKey(owner) ? additionalTypes.get(owner) : declarations.get(owner);
                            var arity = registered.getTypeParameters().size();
                            if (registered instanceof Interface && (arguments.size() != 1 || arguments.getFirst() != TypeDescriptor.NothingType))
                                throw new IllegalArgumentException("Expected the registered Iterator<Nothing> argument");""");
        source = replace(source, "throw new IllegalArgumentException(\"Unbound semantic declaration: \" + member.getName());", """
                for (var entry : additionalTypes.entrySet())
                                if (entry.getValue() == member) return entry.getKey();
                            throw new IllegalArgumentException("Unbound semantic declaration: " + member.getName());""");
        source = replace(source, "synchronized ModuleImpl moduleWrapper(Module member)", """
                synchronized InterfaceDeclarationImpl interfaceWrapper(Interface member) {
                            var physical = physicalClass(member);
                            if (physical != ceylon.language.Iterator.class
                                    || findTypeDeclaration(module, physical.getName()) != member)
                                throw new IllegalArgumentException("Unbound interface declaration: " + member.getName());
                            moduleWrapper(owners.get(physical).getModule());
                            return interfaceWrappers.computeIfAbsent(member, InterfaceDeclarationImpl::new);
                        }

                        synchronized ModuleImpl moduleWrapper(Module member)""");
        source = replace(source, "if (selected.hasConstructors() || selected.hasEnumerated() || selected.isAnonymous())",
                "if (selected == null || selected.hasConstructors() || selected.hasEnumerated() || selected.isAnonymous())");
        source = replace(source, "var binary = entry.getKey();\n            var fields = entry.getValue();", """
                var binary = entry.getKey();
                            var fields = entry.getValue();
                            if (fields.containsKey("shape")) continue;""");
        source = replace(source, "        graph = new Graph(Collections.unmodifiableMap(owners)", """
                        var additionalTypes = new IdentityHashMap<Class<?>, TypeDeclaration>();
                        var additionalMembers = new IdentityHashMap<Class<?>, Declaration>();
                        addInterfaceShapes(nominal, initializers, owners, additionalTypes, additionalMembers);
                        graph = new Graph(Collections.unmodifiableMap(owners)""");
        source = replace(source, "base, List.of(language, base), new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>());", """
                base, List.of(language, base), new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>(),
                                Collections.unmodifiableMap(additionalTypes), Collections.unmodifiableMap(additionalMembers),
                                new IdentityHashMap<>());""");
        source = replace(source, "    private static org.eclipse.ceylon.model.typechecker.model.Class declaration", SHAPES +
                "\n    private static org.eclipse.ceylon.model.typechecker.model.Class declaration");
        source = replace(source, "public static void checkTypeParameter(TypeParameter parameter) {", """
                    public static InterfaceDeclarationImpl interfaceDeclaration(Interface model) {
                        return requiredGraph().interfaceWrapper(model);
                    }

                    public static InterfaceDeclarationImpl interfaceDeclaration(Class<?> owner) {
                        var installed = requiredGraph();
                        if (owner != ceylon.language.Iterator.class
                                || !(installed.additionalTypes().get(owner) instanceof Interface model))
                            throw new IllegalArgumentException("Unbound interface owner: " + owner.getName());
                        return installed.interfaceWrapper(model);
                    }

                    public static Type registeredBottom() { return new org.eclipse.ceylon.model.typechecker.model.NothingType(requiredGraph().module().getUnit()).getType(); }
                    public static Unit registeredUnit() { return requiredGraph().module().getUnit(); }

                    public static void checkTypeParameter(TypeParameter parameter) {""");
        source = replace(source, "if (physicalClass(enclosing) != ceylon.language.Singleton.class", """
                var owner = physicalClass(enclosing);
                        if ((owner != ceylon.language.Singleton.class && owner != ceylon.language.Iterator.class)""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    private static final String SHAPES = """
                private static void addInterfaceShapes(Map<Class<?>, Map<String,String>> facts, Package pkg,
                        Map<Class<?>, Package> owners, Map<Class<?>, TypeDeclaration> types, Map<Class<?>, Declaration> members) {
                    var interfaceClass = ceylon.language.Iterator.class;
                    var singletonClass = ceylon.language.emptyIterator_.class;
                    var face = facts.get(interfaceClass);
                    var object = facts.get(singletonClass);
                    if (face == null || object == null
                            || !face.equals(Map.of("shape", "interface", "name", "Iterator",
                                "source", "language/src/ceylon/language/Iterator.ceylon", "recipe", "Element:out:Anything"))
                            || !object.equals(Map.of("shape", "object", "name", "emptyIterator",
                                "source", "language/src/ceylon/language/Empty.ceylon", "recipe", "ceylon.language::Iterator<Nothing>"))
                            || interfaceClass.getClassLoader() != RegisteredLanguageModel.class.getClassLoader()
                            || singletonClass.getClassLoader() != interfaceClass.getClassLoader()
                            || !interfaceClass.isAssignableFrom(singletonClass))
                        throw new IllegalArgumentException("Missing verified registered Iterator and emptyIterator recipes");
                    var declaration = new Interface();
                    declaration.setName(face.get("name"));
                    declaration.setShared(true);
                    declaration.setContainer(pkg);
                    declaration.setScope(pkg);
                    var interfaceUnit = unit(pkg, face.get("source"));
                    declaration.setUnit(interfaceUnit);
                    var element = new TypeParameter();
                    element.setName("Element");
                    element.setCovariant(true);
                    element.setDeclaration(declaration);
                    element.setContainer(declaration);
                    element.setScope(declaration);
                    element.setUnit(interfaceUnit);
                    element.setExtendedType(interfaceUnit.getAnythingType());
                    declaration.setTypeParameters(List.of(element));
                    interfaceUnit.addDeclaration(declaration);
                    pkg.addMember(declaration);

                    var anonymous = new org.eclipse.ceylon.model.typechecker.model.Class();
                    var singleton = new Value();
                    var objectUnit = unit(pkg, object.get("source"));
                    anonymous.setName(object.get("name"));
                    anonymous.setAnonymous(true);
                    anonymous.setFinal(true);
                    anonymous.setContainer(pkg);
                    anonymous.setScope(pkg);
                    anonymous.setUnit(objectUnit);
                    var bottom = new org.eclipse.ceylon.model.typechecker.model.NothingType(pkg.getModule().getUnit()).getType();
                    anonymous.setSatisfiedTypes(List.of(declaration.appliedType(null, List.of(bottom))));
                    singleton.setName(object.get("name"));
                    singleton.setShared(true);
                    singleton.setContainer(pkg);
                    singleton.setScope(pkg);
                    singleton.setUnit(objectUnit);
                    singleton.setType(anonymous.getType());
                    objectUnit.addDeclaration(anonymous);
                    objectUnit.addDeclaration(singleton);
                    pkg.addMember(singleton);

                    owners.put(interfaceClass, pkg);
                    owners.put(singletonClass, pkg);
                    types.put(interfaceClass, declaration);
                    types.put(singletonClass, anonymous);
                    members.put(interfaceClass, declaration);
                    members.put(singletonClass, singleton);
                }
            """;

    static String replace(String source, String needle, String value) {
        if (!source.contains(needle) || source.indexOf(needle) != source.lastIndexOf(needle))
            throw new IllegalStateException("Unexpected applied interface source around " + needle);
        return source.replace(needle, value);
    }
}
