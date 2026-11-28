package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.eclipse.ceylon.fenix.jvm.AppliedInterfaceGraph.replace;

/** Pinned native constructor spans for authenticated, required unary initializers. */
final class AppliedClassSources {
    private AppliedClassSources() {}

    static String project(String path, byte[] raw) {
        var source = new String(raw, StandardCharsets.UTF_8);
        var lines = source.lines().toList();
        if (path.endsWith("DefaultValueProvider.java")) return source;
        if (path.endsWith("ClassImpl.java")) return classImpl(lines);
        if (path.endsWith("ConstructorDispatch.java")) return dispatch(lines);
        if (path.endsWith("MethodHandleUtil.java")) return handleUtil(lines);
        throw new IllegalArgumentException(path);
    }

    private static String classImpl(List<String> lines) {
        var body = span(lines, 56, 301) + span(lines, 435, 451) + "}\n";
        body = replace(body, span(lines, 115, 120).stripTrailing(), """
                            if (hasConstructors() || hasEnumerated())
                                throw new InvocationException("Expected a registered primary initializer");
                            Reference reference = producedType;""");
        body = replace(body, "this, null,", "this,");
        return span(lines, 1, 10) + """
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
                import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                import org.eclipse.ceylon.compiler.java.metadata.Variance;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.*;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassDeclarationImpl;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                import org.eclipse.ceylon.model.typechecker.model.Class;
                import org.eclipse.ceylon.model.typechecker.model.Parameter;
                import org.eclipse.ceylon.model.typechecker.model.Reference;
                import ceylon.language.Array;
                import ceylon.language.AssertionError;
                import ceylon.language.Entry;
                import ceylon.language.Iterable;
                import ceylon.language.Sequential;
                import ceylon.language.empty_;
                import ceylon.language.meta.model.InvocationException;

                """ + body;
    }

    private static String dispatch(List<String> lines) {
        return span(lines, 1, 10) + """
                import java.lang.invoke.MethodHandle;
                import java.lang.invoke.MethodHandles;
                import java.lang.invoke.MethodType;
                import java.lang.reflect.Constructor;
                import java.util.ArrayList;
                import java.util.List;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.ConstructorName;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Jpa;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassDeclarationImpl;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                import org.eclipse.ceylon.model.typechecker.model.Parameter;
                import org.eclipse.ceylon.model.typechecker.model.Reference;
                import ceylon.language.Array;
                import ceylon.language.Callable;
                import ceylon.language.Entry;
                import ceylon.language.Iterable;
                import ceylon.language.Sequential;
                import ceylon.language.empty_;
                import ceylon.language.meta.model.Applicable;
                import ceylon.language.meta.model.InvocationException;

                public class ConstructorDispatch<Type, Arguments extends Sequential<? extends Object>>
                        implements Callable<Type>, DefaultValueProvider, Applicable<Type, Arguments> {
                    private final ClassDeclarationImpl freeClass;
                    private final MethodHandle constructor;
                    public final int firstDefaulted;
                    public final int variadicIndex;
                    private final MethodHandle[] dispatch;
                    public final List<org.eclipse.ceylon.model.typechecker.model.Type> parameterProducedTypes;
                    final Sequential<? extends ceylon.language.meta.model.Type<? extends Object>> parameterTypes;

                    public ConstructorDispatch(Reference constructorReference, ClassImpl<Type, ?> appliedClass,
                            List<Parameter> parameters, Object instance) {
                        freeClass = (ClassDeclarationImpl) appliedClass.getDeclaration();
                        this.firstDefaulted = Metamodel.getFirstDefaultedParameter(parameters);
                        this.variadicIndex = Metamodel.getVariadicParameter(parameters);
                        var model = (org.eclipse.ceylon.model.typechecker.model.Class) freeClass.declaration;
                        if (instance != null || !model.isToplevel() || model.hasConstructors() || model.hasEnumerated()
                                || parameters.size() != 1 || firstDefaulted != -1 || variadicIndex != -1)
                            throw new InvocationException("Expected a required unary registered initializer");
                        this.parameterProducedTypes = Metamodel.getParameterProducedTypes(parameters, constructorReference);
                        this.parameterTypes = Metamodel.getAppliedMetamodelSequential(this.parameterProducedTypes);
                        var javaClass = Metamodel.getJavaClass(model);
                        constructor = reflectionToMethodHandle(constructorReference, findConstructor(javaClass, model),
                                javaClass, parameterProducedTypes);
                        dispatch = new MethodHandle[]{constructor};
                    }

                    private static Constructor<?> findConstructor(java.lang.Class<?> javaClass,
                            org.eclipse.ceylon.model.typechecker.model.Class model) {
                        Constructor<?> selected = null;
                        int descriptors = model.getTypeParameters().size();
                        for (Constructor<?> constr : javaClass.getDeclaredConstructors()) {
                            if (constr.isAnnotationPresent(Jpa.class)) continue;
                            var ignore = constr.getAnnotation(Ignore.class);
                            if (ignore != null && ignore.handWritten()) continue;
                            var pts = constr.getParameterTypes();
                            if (constr.isVarArgs() || pts.length != descriptors + 1
                                    || pts[descriptors].isAnnotationPresent(ConstructorName.class)) continue;
                            var physicalParameter = javaClass == ceylon.language.Character.class ? int.class : Object.class;
                            if (pts[descriptors] != physicalParameter || !MethodHandleUtil.isReifiedTypeSupported(constr, false))
                                continue;
                            if (selected != null) throw Metamodel.newModelError("Multiple primary initializers for " + javaClass);
                            selected = constr;
                        }
                        if (selected == null) throw Metamodel.newModelError("No constructor found for: " + javaClass);
                        return selected;
                    }

                    private static MethodHandle reflectionToMethodHandle(Reference constructorReference, Constructor<?> found,
                            java.lang.Class<?> javaClass, List<org.eclipse.ceylon.model.typechecker.model.Type> parameterProducedTypes) {
                        try {
                            found.setAccessible(true);
                            var parameterTypes = found.getParameterTypes();
                            var method = MethodHandles.lookup().unreflectConstructor(found);
                            method = method.asType(MethodType.methodType(Object.class, parameterTypes));
                            var reifiedTypeParameters = constructorReference.getDeclaration().getTypeParameters();
                            int skipParameters = 0;
                            if (!reifiedTypeParameters.isEmpty()) {
                                var typeArguments = new ArrayList<org.eclipse.ceylon.model.typechecker.model.Type>();
                                var typeArgumentMap = constructorReference.collectTypeArguments();
                                for (var tp : reifiedTypeParameters) typeArguments.add(typeArgumentMap.get(tp));
                                method = MethodHandleUtil.insertReifiedTypeArguments(method, 0, typeArguments);
                                skipParameters = reifiedTypeParameters.size();
                            }
                            method = MethodHandleUtil.unboxArguments(method, skipParameters, 0, parameterTypes, parameterProducedTypes);
                            if (!method.type().equals(MethodType.methodType(Object.class, Object.class)))
                                throw Metamodel.newModelError("Invalid unary initializer method handle for " + javaClass);
                            return method;
                        } catch (IllegalAccessException e) {
                            throw Metamodel.newModelError("Problem getting a MH for constructor for: " + javaClass, e);
                        }
                    }

                """ + span(lines, 584, 716) + """
                    @Override
                    public Object getDefaultParameterValue(Parameter parameter, Array<Object> values, int collectedValueCount) {
                        throw new InvocationException("Missing value for non-defaulted parameter " + parameter.getName());
                    }

                """ + span(lines, 764, 783).replace(
                        "(freeConstructor != null ? freeConstructor.declaration : freeClass.declaration)", "freeClass.declaration");
    }

    private static String handleUtil(List<String> lines) {
        return span(lines, 1, 10) + """
                import java.lang.annotation.Annotation;
                import java.lang.invoke.MethodHandle;
                import java.lang.invoke.MethodHandles;
                import java.lang.invoke.MethodType;
                import java.lang.reflect.Constructor;
                import java.lang.reflect.Method;
                import java.util.List;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                import org.eclipse.ceylon.model.typechecker.model.Type;
                import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;

                public class MethodHandleUtil {
                """ + span(lines, 43, 49) + """
                    public static MethodHandle unboxArguments(MethodHandle method, int skippedParameters, int filterIndex,
                            java.lang.Class<?>[] parameterTypes, List<Type> producedTypes) {
                        var paramType = parameterTypes[skippedParameters];
                        var producedType = producedTypes.getFirst();
                        if (paramType == Object.class) return method;
                        MethodHandle[] filters = new MethodHandle[1];
                        try {
                """ + span(lines, 203, 207).replace("}else if", "if").replace("filters[i]", "filters[0]") + """
                            } else {
                                throw Metamodel.newModelError("Unsupported registered constructor argument " + paramType);
                            }
                        } catch (NoSuchMethodException | IllegalAccessException e) {
                            throw Metamodel.newModelError("Failed to filter parameter", e);
                        }
                        return MethodHandles.filterArguments(method, filterIndex, filters);
                    }

                """ + span(lines, 234, 242) + span(lines, 302, 346) + "}\n";
    }

    static String metamodel(String source, List<String> lines) {
        source = replace(source, "import java.util.Map;", """
                import java.util.Map;
                import java.util.ArrayList;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.model.typechecker.model.Functional;
                import org.eclipse.ceylon.model.typechecker.model.Parameter;
                import ceylon.language.Array;
                import ceylon.language.Callable;
                import ceylon.language.finished_;
                import ceylon.language.meta.model.InvocationException;
                import ceylon.language.meta.model.IncompatibleTypeException;""");
        source = replace(source, "        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Interface)", """
                        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class selected && declaration.isToplevel()
                                && selected.getFirstParameterList() != null && RegisteredLanguageModel.isAppliedClass(selected)) {
                            TypeDescriptor reifiedArguments = getTypeDescriptorForArguments(selected.getUnit(), selected, pt);
                            TypeDescriptor reifiedType = getTypeDescriptorForProducedType(pt);
                            return new org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl(reifiedType, reifiedArguments, pt, null, null);
                        }
                        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Interface)""");
        source = replace(source, "if (type.isNothing()) return TypeDescriptor.NothingType;", """
                        if (type.isNothing()) return TypeDescriptor.NothingType;
                        if (RegisteredLanguageModel.isAppliedClass(type.getDeclaration())) {
                            var owner = RegisteredLanguageModel.physicalClass(type.getDeclaration());
                            var arguments = type.getTypeArgumentList();
                            if (type.getQualifyingType() == null && type.getVarianceOverrides().isEmpty()) {
                                if (owner == ceylon.language.Character.class && arguments.isEmpty()) return TypeDescriptor.klass(owner);
                                if (owner == ceylon.language.Singleton.class && arguments.size() == 1
                                        && (arguments.getFirst().isNothing() || RegisteredLanguageModel.isRegisteredCharacter(arguments.getFirst())))
                                    return TypeDescriptor.klass(owner, getTypeDescriptorForProducedType(arguments.getFirst()));
                            }
                            throw new IllegalArgumentException("Unexpected registered applied class");
                        }""");
        source = replace(source, "argument == null || !argument.isNothing()", """
                argument == null || !(argument.isNothing()
                                || RegisteredLanguageModel.physicalClass(closed.getDeclaration()) == ceylon.language.Singleton.class
                                    && RegisteredLanguageModel.isRegisteredCharacter(argument))""");
        source = replace(source, "if (instance == null && RegisteredLanguageModel.physicalClass(producedType.getDeclaration()) == ceylon.language.Iterator.class)", """
                if (instance == null && (RegisteredLanguageModel.isAppliedClass(producedType.getDeclaration())
                                || RegisteredLanguageModel.physicalClass(producedType.getDeclaration()) == ceylon.language.Iterator.class))""");
        var validation = span(lines, 1799, 1845) + span(lines, 1861, 1903);
        validation = validation.replace("Anything.$TypeDescriptor$", "TypeDescriptor.klass(ceylon.language.Anything.class)")
                .replace("Metamodel.getProducedType(value)", "invocationArgument(value, parameter.getName())")
                .replace("Metamodel.getProducedType(arg)", "invocationArgument(arg, java.lang.Integer.toString(i))");
        var models = span(lines, 626, 637).replace(
                span(lines, 635, 636).stripTrailing(), """
                        return new ceylon.language.ArraySequence<>(TD_ClosedTypeOfAnything,
                                new Array<>(TD_ClosedTypeOfAnything, new ceylon.language.impl.BaseIterable<>(
                                        TD_ClosedTypeOfAnything, ceylon.language.Null.$TypeDescriptor$) {
                                    @Override public Iterator<ceylon.language.meta.model.Type<?>> iterator() {
                                        return new Iterator<>() {
                                            private int index;
                                            @Override public Object next() { return index < ret.length ? ret[index++] : finished_.get_(); }
                                        };
                                    }
                                }));""");
        return replace(source, "    private static IllegalArgumentException newModelError",
                span(lines, 1265, 1286) + span(lines, 1331, 1338) + models + validation + """
                    public static TypeDescriptor getTypeDescriptorForArguments(org.eclipse.ceylon.model.typechecker.model.Unit unit,
                            Functional declaration, Reference reference) {
                        var types = getParameterProducedTypes(declaration.getFirstParameterList().getParameters(), reference);
                        if (types.size() != 1 || unit != reference.getDeclaration().getUnit())
                            throw new IllegalArgumentException("Expected the registered unary initializer argument tuple");
                        var element = getTypeDescriptorForProducedType(types.getFirst());
                        return TypeDescriptor.klass(ceylon.language.Tuple.class, element, element, TypeDescriptor.klass(ceylon.language.Empty.class));
                    }

                    private static Type invocationArgument(Object value, String argument) {
                        try { return getProducedType(value); }
                        catch (IllegalArgumentException e) {
                            throw new IncompatibleTypeException("Invalid argument " + argument + ", unsupported runtime type");
                        }
                    }

                    public static boolean isRegisteredAppliedClass(Object value, TypeDescriptor type, TypeDescriptor arguments) {
                        if (!(value instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl<?,?> actual)) return false;
                        var character = TypeDescriptor.klass(ceylon.language.Character.class);
                        var bottom = TypeDescriptor.NothingType;
                        var empty = TypeDescriptor.klass(ceylon.language.Empty.class);
                        var characterArguments = TypeDescriptor.klass(ceylon.language.Tuple.class, character, character, empty);
                        var bottomArguments = TypeDescriptor.klass(ceylon.language.Tuple.class, bottom, bottom, empty);
                        if (!arguments.equals(characterArguments) && !arguments.equals(bottomArguments)) return false;
                        if (!type.equals(character) && !type.equals(TypeDescriptor.klass(ceylon.language.Singleton.class, character))
                                && !type.equals(TypeDescriptor.klass(ceylon.language.Singleton.class, bottom))) return false;
                        var descriptors = actual.$getType$().arguments();
                        return (arguments.equals(bottomArguments) || arguments.equals(descriptors.getLast()))
                                && getModel(actual).isSubtypeOf(getProducedType(type));
                    }

                    public static Sequential<?> initializerArguments(TypeDescriptor element, boolean spread, Object... arguments) {
                        if (arguments.length == 0) return empty_.get_();
                        if (!spread) return ceylon.language.Tuple.instance(element, arguments);
                        int last = arguments.length - 1;
                        var tail = (Sequential<?>) arguments[last];
                        if (last == 0) return tail;
                        return ceylon.language.Tuple.instance(element, java.util.Arrays.copyOf(arguments, last), tail);
                    }

                    @SafeVarargs
                    public static ceylon.language.Iterable<? extends ceylon.language.Entry<? extends ceylon.language.String, ?>, ?>
                            initializerNamedArguments(ceylon.language.Entry<ceylon.language.String, ceylon.language.Character>... items) {
                        if (items.length == 0) return (ceylon.language.Iterable) empty_.get_();
                        var descriptor = TypeDescriptor.klass(ceylon.language.Entry.class,
                                TypeDescriptor.klass(ceylon.language.String.class), TypeDescriptor.klass(ceylon.language.Character.class));
                        return new ceylon.language.impl.BaseIterable<>(descriptor, Null.$TypeDescriptor$) {
                            @Override public Iterator<ceylon.language.Entry<ceylon.language.String, ceylon.language.Character>> iterator() {
                                return new Iterator<>() {
                                    private int index;
                                    @Override public Object next() { return index < items.length ? items[index++] : finished_.get_(); }
                                };
                            }
                        };
                    }

                    public static IllegalArgumentException newModelError""");
    }

    static byte[] graph(byte[] raw) {
        var source = new String(raw, StandardCharsets.UTF_8);
        source = replace(source, "        return declaration;\n    }\n\n    private static Module module", """
                        var initializerName = fields.get("initializer-parameter");
                        if (initializerName != null) {
                            var parameter = new org.eclipse.ceylon.model.typechecker.model.Parameter();
                            parameter.setName(initializerName);
                            parameter.setDeclaration(declaration);
                            var value = new Value();
                            value.setName(initializerName);
                            value.setContainer(declaration);
                            value.setScope(declaration);
                            value.setUnit(unit);
                            var expected = fields.get("initializer-type");
                            if (expected.equals("Character") && declaration.getName().equals("Character"))
                                value.setType(declaration.getType());
                            else if (expected.equals("Element") && declaration.getName().equals("Singleton"))
                                value.setType(declaration.getTypeParameters().getFirst().getType());
                            else throw new IllegalArgumentException("Unsupported registered initializer parameter " + expected);
                            value.setInitializerParameter(parameter);
                            parameter.setModel(value);
                            var parameters = new org.eclipse.ceylon.model.typechecker.model.ParameterList();
                            parameters.setFirst(true);
                            parameters.getParameters().add(parameter);
                            declaration.setParameterList(parameters);
                            declaration.addMember(value);
                            unit.addDeclaration(value);
                        }
                        return declaration;
                    }

                    public static boolean isAppliedClass(TypeDeclaration model) {
                        return requiredGraph().declarations().values().stream().anyMatch(type -> type == model && type.getParameterList() != null);
                    }

                    public static boolean isRegisteredCharacter(Type argument) {
                        var character = requiredGraph().declarations().get(ceylon.language.Character.class);
                        return argument.getDeclaration() == character && argument.getQualifyingType() == null
                                && argument.getTypeArgumentList().isEmpty() && argument.getVarianceOverrides().isEmpty();
                    }

                    private static Module module""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    static byte[] util(byte[] base, byte[] raw) {
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var source = new String(base, StandardCharsets.UTF_8);
        int close = source.lastIndexOf('}');
        var helpers = span(lines, 8, 11).replace("apply(Callable<", "apply(ceylon.language.Callable<")
                .replace("Sequential<?", "ceylon.language.Sequential<?")
                .replace("TypeDescriptor variadic", "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor variadic");
        return (source.substring(0, close) + helpers + """
                            if (variadicParameterIndex != -1 || arguments.getSize() != 1 || variadicElementType != null)
                                throw new IllegalArgumentException("Expected required unary registered invocation");
                """ + span(lines, 12, 12) + "    }\n}\n").getBytes(StandardCharsets.UTF_8);
    }

    static String span(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }
}
