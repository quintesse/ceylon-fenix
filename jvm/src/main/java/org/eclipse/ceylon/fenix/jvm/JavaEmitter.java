package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Java text is emitted exclusively from admitted typed operations. */
final class JavaEmitter {
    // Leave headroom below the classfile UTF-8 limit for javac's concat recipes.
    private static final long MAX_CONCAT_CONSTANT_BYTES = 60000;
    record Output(String source, String sourceMap, Set<String> referencedTypes) {
        Output(String source, String sourceMap) { this(source, sourceMap, Set.of()); }
        Output { referencedTypes = Set.copyOf(referencedTypes); }
    }
    private final Set<String> referencedTypes = new TreeSet<>();
    private String reference(String binaryName) {
        referencedTypes.add(binaryName);
        return binaryName;
    }
    private final StringBuilder text = new StringBuilder();
    private final StringBuilder map = new StringBuilder();
    private int deferredFloats;
    private int line = 1;
    private String instance = "this";
    private String genericReturn;
    private Set<String> publishedProducerNames = Set.of();
    private NativeCallableSlots nativeCallableSlots;
    private SourceLibrarySymbols.Linkage library;
    private boolean checkPlatformResult;
    private boolean directReturns;
    private void line(String value, Location location) {
        if (location != null) map.append(line).append("\t").append(location.source().replace("\t", "\\t"))
                .append("\t").append(location.line()).append("\t").append(location.column()).append("\n");
        text.append(value).append("\n"); line++;
    }
    record IterableComprehension(String factory, String classes) {}

    static IterableComprehension emitIterableComprehension(Tree.MethodDeclaration syntax, String viewName) {
        var checked = CheckedPredicateBody.lowerProjection(syntax);
        var emitter = new JavaEmitter();
        var result = checked.result();
        var absent = checked.absent();
        var callbacks = checked.callbacks();
        var parameters = callbacks.stream().map(callback -> projectionCallback(callback, null, null)).toList();
        var names = String.join(", ", callbacks.stream().map(Parameter::binding).toList());
        var arguments = names.isEmpty() ? "" : ", " + names;
        var publicParameters = String.join(", ", parameters);
        var factory = """

                    static <%s,%s,%s> Iterable<%s,%s> %s(Iterable<%s,%s> receiver,
                            TypeDescriptor resultType, TypeDescriptor absentType%s) {
                        return new %s<>(receiver, resultType, absentType%s);
                    }
                """.formatted(checked.element(), absent, result, result, absent, syntax.getDeclarationModel().getName(),
                checked.element(), absent, publicParameters.isEmpty() ? "" : ", " + publicParameters, viewName, arguments);
        var fields = String.join("", callbacks.stream().map(callback ->
                "private final " + projectionCallback(callback, result, "R") + ";\n").toList());
        var assignments = String.join("", callbacks.stream().map(callback ->
                "this." + callback.binding() + " = " + callback.binding() + ";\n").toList());
        var captures = String.join(", ", callbacks.stream().map(callback -> projectionCallback(callback, result, "R")).toList());
        var classes = """
                final class %1$s<R, A> extends ceylon.language.impl.BaseIterable<R, A> {
                    private final Iterable<?, A> source;
                    private final TypeDescriptor resultType;
                    private final TypeDescriptor absentType;
                %2$s

                    %1$s(Iterable<?, A> source, TypeDescriptor resultType, TypeDescriptor absentType%3$s) {
                        super(resultType, absentType);
                        this.source = source;
                        this.resultType = resultType;
                        this.absentType = absentType;
                %4$s    }

                    @Override public TypeDescriptor $getType$() {
                        return TypeDescriptor.klass(Iterable.class, resultType, absentType);
                    }

                    @Override public Iterator<R> iterator() {
                        return new Cursor<>(resultType, %5$s%6$s);
                    }

                    private static final class Cursor<R> extends BaseIterator<R> {
                        private final Iterator<?> source;
                %7$s        private boolean exhausted;

                        Cursor(TypeDescriptor resultType, Iterator<?> source%3$s) {
                            super(resultType);
                            this.source = source;
                %8$s        }

                        public java.lang.Object next() {
                            if (exhausted) return %9$s;
                            var element = %10$s;
                            if (element == %9$s) {
                                exhausted = true;
                                return element;
                            }
                            return %11$s;
                        }
                    }
                }
                """.formatted(viewName, fields.indent(4).stripTrailing(), captures.isEmpty() ? "" : ", " + captures,
                assignments.indent(8), emitter.expression(checked.open()), arguments, fields.indent(8),
                assignments.indent(12), emitter.expression(checked.finished()), emitter.expression(checked.pull()),
                emitter.expression(checked.yielded()));
        return new IterableComprehension(factory, classes);
    }

    private static String projectionCallback(Parameter callback, String declaredResult, String physicalResult) {
        var result = ((Reference) ((Reference) callback.type()).arguments().getFirst()).binding();
        var argument = declaredResult == null ? " extends " + result
                : declaredResult.equals(result) ? " extends " + physicalResult : "";
        return "Callable<?" + argument + "> " + callback.binding();
    }

    static Map<String, Output> emitLibrary(Application app, SourceLibrarySymbols.Linkage library,
            NativeCallableSlots nativeSlots, PublishedProtocols protocols) {
        var output = new TreeMap<String, Output>();
        var cells = new TreeSet<String>();
        var producerNames = app.producers().stream().map(Producer::binding)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        for (var object : app.objects()) {
            var owner = Objects.requireNonNull(library.objects().get(object.type()), "No source symbol for " + object.type() + " at " + object.location());
            var emitter = libraryEmitter(library, owner.packageName());
            emitter.publishedProducerNames = producerNames;
            emitter.nativeCallableSlots = nativeSlots;
            var closures = nativeSlots != null && owner.shape() == SourceLibrarySymbols.Shape.INTERFACE ? List.<Closure>of()
                    : app.closures().stream().filter(closure -> object.type().equals(closure.libraryOwner())).toList();
            emitter.libraryObject(object, owner, closures, protocols);
            output.put(owner.binaryName(), emitter.output());
            if (object.singleton() instanceof FirstAccessObject) cells.add(owner.packageName());
        }
        if (nativeSlots != null) for (var closure : app.closures()) {
            var owner = library.objects().get(closure.libraryOwner());
            if (owner == null || owner.shape() != SourceLibrarySymbols.Shape.INTERFACE) continue;
            var emitter = libraryEmitter(library, owner.packageName());
            emitter.nativeCallableSlots = nativeSlots;
            emitter.publicFixedClosure(closure, false);
            output.put(owner.packageName() + "." + closure.binding(), emitter.output());
        }
        for (var producer : app.producers()) {
            var owner = Objects.requireNonNull(library.objects().get(producer.iterable()));
            var emitter = libraryEmitter(library, owner.packageName());
            emitter.nativeCallableSlots = nativeSlots;
            emitter.producer(producer, false);
            output.put(owner.packageName() + "." + producer.binding(), emitter.output());
        }
        for (var value : app.values()) {
            var owner = Objects.requireNonNull(library.values().get(value.initializer().binding()));
            var emitter = libraryEmitter(library, owner.packageName());
            emitter.libraryValue(value, owner);
            output.put(owner.binaryName(), emitter.output());
            cells.add(owner.packageName());
        }
        for (var pkg : cells) {
            var emitter = libraryEmitter(library, pkg);
            emitter.firstAccess(false);
            output.put(pkg + "." + FIRST_ACCESS, emitter.output());
        }
        return output;
    }
    private static JavaEmitter libraryEmitter(SourceLibrarySymbols.Linkage library, String pkg) {
        var emitter = new JavaEmitter();
        emitter.library = library;
        emitter.line("package " + pkg + ";", null);
        return emitter;
    }
    private Output output() { return new Output(text.toString(), map.toString(), referencedTypes); }
    private String logicalType(SourceLibrarySymbols.TypeUse type) {
        referencedTypes.addAll(type.references());
        return type.javaName();
    }
    private static String visibility(boolean shared) { return shared ? "public " : ""; }
    private void libraryObject(ObjectType object, SourceLibrarySymbols.DeclarationShape owner, List<Closure> closures,
            PublishedProtocols protocols) {
        boolean iface = owner.shape() == SourceLibrarySymbols.Shape.INTERFACE;
        var declaration = SourceLibrarySymbols.applied(owner.name(), owner.variables().stream()
                .map(SourceLibrarySymbols.TypeVariable::name).toList());
        var superclass = object.superclass() == null ? "" : " extends " + type(object.superclass());
        var parentTypes = new ArrayList<>(owner.physicalParents().stream().map(this::logicalType).toList());
        var parents = parentTypes.isEmpty() ? "" : (iface ? " extends " : " implements ") + String.join(", ", parentTypes);
        var kind = iface ? "interface " : object.abstractClass() ? "abstract class " : "final class ";
        line(visibility(owner.shared()) + kind + declaration + superclass + parents + " {", object.location());
        emitCondition();
        if (!iface) {
            emitRuntimeProtocolDefaults(owner, protocols);
            boolean singleton = object.singleton() != null;
            var constructor = owner.constructor();
            var parameters = new ArrayList<String>();
            for (int i = 0; i < object.parameters().size(); i++)
                parameters.add(logicalType(constructor.get(i).type()) + " " + object.parameters().get(i).binding());
            objectConstructor(object, owner.name(), singleton ? "private " : visibility(owner.shared()), parameters);
            for (var state : object.state())
                if (state.getter() != null) libraryMember(state.getter(), false);
            if (object.singleton() instanceof FirstAccessObject first)
                firstAccessAccessor(owner.name(), owner.name(), visibility(owner.shared()), "get_", "$cell",
                        first.sourceName(), owner.name() + "::new", object.location());
            else if (object.hasSingletonHolder()) {
                singletonAccessor(owner.name(), object.singletonHolder(), "get_", visibility(owner.shared()), object.location());
                singletonStorage(owner.name(), object.singletonHolder(), object.location());
            }
        }
        streamAbsence(object);
        for (var member : object.members())
            libraryMember(member, iface);
        for (var closure : closures) {
            if (nativeCallableSlots != null && closure.signature().binding().equals(PUBLIC_UNARY_CALLABLE))
                publicFixedClosure(closure, true);
            else erasedClosure(closure, false);
        }
        if (checkPlatformResult) {
            line("private static <T> T $checkPlatformResult(T result) {", null);
            line("if (result == null) throw new " + reference(LanguageRuntime.ASSERTION_ERROR)
                    + "(\"null value returned from native call not assignable to Object\");", null);
            line("return result;", null);
            line("}", null);
        }
        line("}", null);
    }
    private void emitRuntimeProtocolDefaults(SourceLibrarySymbols.DeclarationShape owner, PublishedProtocols protocols) {
        var defaults = owner.physicalParents().stream().map(parent -> protocols.companion(parent.erasure()))
                .filter(Objects::nonNull).toList();
        emitRuntimeProtocolDefaults(owner.name(), defaults, (name, arity) ->
                library.implementations().values().stream().anyMatch(member ->
                        member.owner().equals(owner.binaryName()) && member.javaName().equals(name)
                                && member.parameters().size() == arity));
    }

    private void emitRuntimeProtocolDefaults(String owner, List<PublishedProtocols.Companion> defaults,
            java.util.function.BiPredicate<String, Integer> refined) {
        var generated = new HashSet<String>();
        for (var companion : defaults) {
            var implementation = reference(companion.owner());
            var descriptor = reference(LanguageRuntime.TYPE_DESCRIPTOR);
            var companionType = implementation + "<" + owner + ">";
            var field = companion.accessor();
            line("private final " + companionType + " " + field + " = new " + implementation + "<>("
                    + descriptor + ".klass(" + owner + ".class), this);", null);
            line("@Override public " + companionType + " " + companion.accessor() + "() { return " + field + "; }", null);
            for (var method : companion.defaults()) {
                var arguments = new ArrayList<String>();
                var parameters = new ArrayList<String>();
                for (int i = 0; i < method.arguments().size(); i++) {
                    var kind = method.arguments().get(i);
                    var parameter = kind.equals(new Reference(method.owner())) ? owner : type(kind);
                    arguments.add("argument" + i);
                    parameters.add(parameter + " " + arguments.getLast());
                }
                if (refined.test(method.name(), parameters.size())
                        || !generated.add(method.name() + parameters)) continue;
                var result = method.result().equals(new Reference(method.owner())) ? owner : type(method.result());
                line("@Override public " + result + " " + method.name() + "(" + String.join(", ", parameters)
                        + ") { return " + field + "." + method.name() + "(" + String.join(", ", arguments) + "); }", null);
            }
            if (companion.binarySet()) {
                line("@Override public boolean set$bit(long index) { return " + field + ".set$bit(index); }", null);
                line("@Override public " + owner + " set(long index) { return set(index, set$bit(index)); }", null);
            }
        }
    }

    private String librarySlot(String binding) {
        return library == null || binding.equals(STREAM_PERMITS_EMPTY) ? binding
                : Objects.requireNonNull(library.slots().get(binding), "Unlinked public member " + binding);
    }

    private void streamAbsence(ObjectType object) {
        if (object.streamAbsence() == StreamAbsence.OPEN)
            line("public default boolean " + STREAM_PERMITS_EMPTY + "() { return true; }", object.location());
        if (object.streamAbsence() == StreamAbsence.NONEMPTY)
            line((object.formal() ? "public default boolean " : "public boolean ") + STREAM_PERMITS_EMPTY + "() { return false; }", object.location());
    }

    private void publicFixedClosure(Closure closure, boolean nested) {
        var at = closure.location();
        var result = closure.body().result();
        var boxed = reference(UpstreamCallable.box(result));
        var inputs = closure.body().parameters();
        if (nativeCallableSlots.methods().stream().filter(slot -> slot.acceptsFixedArity(inputs.size())).count() != 1)
            throw new IllegalStateException("No unique native Callable slot for the checked closure arity");
        line((nested ? "private static " : "") + "final class " + closure.binding() + " implements " + reference(LanguageRuntime.CALLABLE)
                + "<" + boxed + "> {", at);
        emitCondition();
        for (var capture : closure.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line(closure.binding() + "(" + String.join(", ", closure.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        for (var capture : closure.captures())
            line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        for (var slot : nativeCallableSlots.methods()) {
            var input = new ArrayList<String>();
            var recovered = new ArrayList<String>();
            for (int i = 0; i < slot.parameters().size(); i++) {
                var name = "argument" + i;
                input.add(slot.parameters().get(i) + " " + name);
                if (slot.acceptsFixedArity(inputs.size())) recovered.add(erasedUnbox(inputs.get(i).type(), name));
            }
            var output = slot.result().equals("short") ? slot.result() : boxed;
            line("@Override public " + output + " " + slot.name() + "(" + String.join(", ", input) + ") {", at);
            if (slot.acceptsFixedArity(inputs.size())) {
                line("var result = $invoke(" + String.join(", ", recovered) + ");", at);
                line("return " + erasedBox(result, "result") + ";", at);
            } else if (slot.result().equals("short")) {
                line("return -1;", at);
            } else {
                line("throw new java.lang.UnsupportedOperationException();", at);
            }
            line("}", null);
        }
        line("@Override public String toString() { return " + quote(UpstreamCallable.logical(closure.signature())) + "; }", at);
        instance = closure.ownerCapture() ? "this.$owner" : "this";
        functionBody(closure.body(), "private " + type(result) + " $invoke(" + String.join(", ", inputs.stream()
                .map(input -> type(input.type()) + " " + input.binding()).toList()) + ")", false);
        instance = "this";
        line("}", null);
    }

    private void erasedClosure(Closure closure, boolean standalone) {
        var at = closure.location();
        var signature = closure.signature();
        var result = signature.result().carrier();
        var resultBox = upstreamBoxType(result);
        var inputs = closure.body().parameters();
        line((standalone ? "final class " : "private static final class ") + closure.binding() + " extends "
                + reference(LanguageRuntime.ABSTRACT_CALLABLE) + "<" + resultBox + "> {", at);
        for (var capture : closure.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line((standalone ? "" : "private ") + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        line("super(" + erasedDescriptor(result) + ", " + erasedArguments(inputs) + ", "
                + quote(UpstreamCallable.logical(signature)) + ", (short)-1);", at);
        for (var capture : closure.captures())
            line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        var formals = new ArrayList<String>();
        var operands = new ArrayList<String>();
        for (int i = 0; i < inputs.size(); i++) {
            var name = "argument" + i;
            formals.add(reference("java.lang.Object") + " " + name);
            operands.add(erasedUnbox(inputs.get(i).type(), name));
        }
        line("@Override public " + resultBox + " $call$(" + String.join(", ", formals) + ") {", at);
        line("var result = $invoke(" + String.join(", ", operands) + ");", at);
        line("return " + erasedBox(result, "result") + ";", at);
        line("}", null);
        instance = closure.ownerCapture() ? "this.$owner" : "this";
        functionBody(closure.body(), "private " + type(result) + " $invoke(" + String.join(", ", inputs.stream()
                .map(input -> type(input.type()) + " " + input.binding()).toList()) + ")", false);
        instance = "this";
        line("}", null);
    }

    private String erasedArguments(List<Parameter> inputs) {
        var types = inputs.stream().map(input -> erasedDescriptor(input.type())).toList();
        var empty = descriptor(LanguageRuntime.EMPTY);
        var first = types.getFirst();
        var tail = types.size() == 1 ? empty : descriptor(LanguageRuntime.TUPLE, types.getLast(), types.getLast(), empty);
        var elements = types.size() == 1 ? first : reference(LanguageRuntime.TYPE_DESCRIPTOR)
                + ".union(" + first + "," + types.getLast() + ")";
        return descriptor(LanguageRuntime.TUPLE, elements, first, tail);
    }

    private String erasedDescriptor(Kind kind) {
        var owner = descriptor(UpstreamCallable.box(kind));
        if (kind == Kind.VOID || kind == Kind.ERASED) return descriptor(LanguageRuntime.ANYTHING);
        if (kind instanceof UnionValue union) return reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".union("
                + descriptor(LanguageRuntime.STRING) + "," + descriptor(LanguageRuntime.INTEGER)
                + (union.nullable() ? "," + descriptor(LanguageRuntime.NULL_CLASS) : "") + ")";
        return UpstreamCallable.nullable(kind) ? reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".union(" + owner + ", "
                + descriptor(LanguageRuntime.NULL_CLASS) + ")" : owner;
    }

    private String directTarget(String binding) {
        if (library == null) return binding;
        return reference(Objects.requireNonNull(library.values().get(binding)).binaryName()) + ".get_";
    }

    private String erasedUnbox(Kind kind, String value) {
        if (kind instanceof UnionValue)
            return value + " instanceof " + reference(LanguageRuntime.STRING) + " text ? text.toString() : " + value;
        var cast = "((" + upstreamBoxType(kind) + ")(" + value + "))";
        if (kind == Kind.BOOLEAN) return cast + ".booleanValue()";
        if (kind == Kind.INTEGER) return cast + ".longValue()";
        if (kind == Kind.BYTE) return cast + ".byteValue()";
        if (kind == Kind.FLOAT) return cast + ".doubleValue()";
        if (kind == Kind.CHARACTER) return cast + ".intValue()";
        if (kind == Kind.STRING) return cast + ".toString()";
        if (kind == Kind.NULLABLE_STRING) return value + " == null ? null : " + cast + ".toString()";
        if (kind instanceof OptionalValue optional && optional.present() == Kind.INTEGER
                && !optional.runtimeBox())
            return library == null ? cast : value + " == null ? null : java.lang.Long.valueOf(" + cast + ".longValue())";
        return cast;
    }

    private String erasedBox(Kind kind, String value) {
        var owner = upstreamBoxType(kind);
        if (kind == Kind.INTEGER || kind == Kind.BYTE || kind == Kind.FLOAT || kind == Kind.CHARACTER || kind == Kind.STRING || kind == Kind.BOOLEAN)
            return owner + ".instance(" + value + ")";
        if (kind == Kind.NULLABLE_STRING) return value + " == null ? null : " + owner + ".instance(" + value + ")";
        if (kind instanceof OptionalValue optional && optional.present() == Kind.INTEGER
                && !optional.runtimeBox() && library != null)
            return value + " == null ? null : " + owner + ".instance(" + value + ".longValue())";
        return value;
    }

    private String descriptor(String owner, String... parameters) {
        var name = owner.contains(".") ? reference(owner) : type(new Reference(owner));
        return reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".klass(" + name + ".class"
                + (parameters.length == 0 ? "" : ", " + String.join(", ", parameters)) + ")";
    }

    private String upstreamBoxType(Kind kind) {
        var owner = UpstreamCallable.box(kind);
        return owner.contains(".") ? reference(owner) : type(new Reference(owner));
    }

    private void libraryMember(Function function, boolean iface) {
        var shape = Objects.requireNonNull(library.implementations().get(function.implementation()));
        var parameters = new ArrayList<String>();
        var recoveries = new ArrayList<String>();
        for (int i = 0; i < function.parameters().size(); i++) {
            var parameter = function.parameters().get(i);
            var external = shape.parameters().get(i);
            var internal = shape.bodyParameters().get(i);
            var input = parameter.binding();
            if (!external.javaName().equals(internal.javaName())) {
                input += "$erased";
                var type = logicalType(internal);
                recoveries.add(type + " " + parameter.binding() + " = (" + type + ") " + input + ";");
            }
            parameters.add(logicalType(external) + " " + input);
        }
        var prefix = shape.shared() ? "public " : "private ";
        boolean implemented = function.bodyKind() != BodyKind.ABSTRACT;
        if (iface && implemented) prefix += "default ";
        var result = shape.result();
        boolean erasedResult = !result.javaName().equals(result.erasure());
        if (!recoveries.isEmpty() || erasedResult) line("@SuppressWarnings(" + quote("unchecked") + ")", function.location());
        if (!shape.typeParameters().isEmpty())
            prefix += "<" + String.join(", ", shape.typeParameters()) + "> ";
        var signature = prefix + logicalType(shape.result()) + " " + shape.javaName() + "("
                + String.join(", ", parameters) + ")";
        if (erasedResult) genericReturn = logicalType(result);
        functionBody(function, signature, iface, recoveries);
        genericReturn = null;
    }

    private void libraryValue(TopLevelValue value, SourceLibrarySymbols.DeclarationShape owner) {
        var initializer = value.initializer();
        var at = initializer.location();
        var result = logicalType(owner.valueType());
        var storage = switch (initializer.result()) {
            case Scalar.CHARACTER -> reference("java.lang.Integer");
            case Scalar.INTEGER -> reference("java.lang.Long");
            case Scalar.BOOLEAN -> reference("java.lang.Boolean");
            default -> result;
        };
        line(visibility(owner.shared()) + "final class " + owner.name() + " {", at);
        emitCondition();
        line("private " + owner.name() + "() {}", at);
        firstAccessAccessor(result, storage, visibility(owner.shared()), "get_", "$cell", value.name(),
                owner.name() + "::$initialize", at);
        functionBody(initializer, "private static " + result + " $initialize()", false);
        line("}", null);
    }
    private void emitCondition() {
        // Preserve Ceylon reachability without changing evaluation.
        line("private static boolean " + conditionName() + "(boolean b) { return b; }", null);
    }
    private String conditionName() { return library == null ? "condition" : "$condition"; }
    private boolean narrowsAppliedResult;

    private boolean historicalRuntime;
    private boolean readsErasedBoolean;
    private boolean testsErasedBoolean;

    Output emit(Application app) {
        historicalRuntime = app.historicalRuntime();
        line("package org.eclipse.ceylon.fenix.generated;", null);
        line("public final class Program {", null);
        emitCondition();
        for (var signature : app.signatures()) {
            reference(CeylonJvmCompiler.MAIN_CLASS);
            var slots = java.util.stream.IntStream.rangeClosed(signature.requiredArity(), signature.parameters().size())
                    .mapToObj(arity -> type(signature.result().carrier()) + " $invoke("
                            + String.join(", ", java.util.stream.IntStream.range(0, arity)
                                .mapToObj(i -> type(signature.parameters().get(i).carrier()) + " $arg" + i).toList()) + ");")
                    .toList();
            line("private interface " + signature.binding() + " { " + String.join(" ", slots) + " }", null);
        }
        var elementNullability = app.objects().stream().filter(ObjectType::formal)
                .flatMap(object -> object.members().stream())
                .anyMatch(member -> member.binding().equals(SEQUENCE_ADMITS_NULL) && member.bodyKind() != BodyKind.ABSTRACT);
        var elementDescriptors = app.objects().stream().filter(ObjectType::formal)
                .flatMap(object -> object.members().stream())
                .anyMatch(member -> member.binding().equals(SEQUENCE_ELEMENT_DESCRIPTOR));
        if (app.closures().stream().anyMatch(closure -> closure.resultNullability() != null)
                || app.producers().stream().anyMatch(producer -> producer.elementNullability() instanceof RuntimeCall)
                || app.listedProducers().stream().anyMatch(producer -> producer.elementNullability() instanceof RuntimeCall)
                || elementDescriptors) {
            line("private interface $ReifiedCallback {", null);
            line("boolean " + CALLABLE_RESULT_ADMITS_NULL + "();", null);
            if (elementDescriptors) {
                var descriptor = reference(LanguageRuntime.TYPE_DESCRIPTOR);
                line("default " + descriptor + " " + CALLABLE_RESULT_DESCRIPTOR + "() { return "
                        + CALLABLE_RESULT_ADMITS_NULL + "() ? " + descriptor(LanguageRuntime.ANYTHING)
                        + " : " + descriptor(UpstreamIteration.OBJECT_DESCRIPTOR_OWNER) + "; }", null);
                line("}", null);
                line("private static " + descriptor + " " + CALLABLE_RESULT_DESCRIPTOR + "(java.lang.Object callback) {", null);
                line("return callback instanceof $ReifiedCallback reified ? reified." + CALLABLE_RESULT_DESCRIPTOR
                        + "() : " + descriptor(LanguageRuntime.ANYTHING) + ";", null);
            }
            line("}", null);
            line("private static boolean " + CALLABLE_RESULT_ADMITS_NULL + "(java.lang.Object callback) {", null);
            line("return callback instanceof $ReifiedCallback reified && reified." + CALLABLE_RESULT_ADMITS_NULL + "();", null);
            line("}", null);
        }
        for (var closure : app.closures()) {
            if (UpstreamCallable.accepts(closure.signature())) {
                erasedClosure(closure, false);
                continue;
            }
            var reified = closure.resultNullability() != null ? ", $ReifiedCallback" : "";
            line("private static final class " + closure.binding() + " implements " + type(closure.signature()) + reified + " {", closure.location());
            for (var capture : closure.captures())
                line("private final " + type(capture.type()) + " " + capture.binding() + ";", closure.location());
            line("private " + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                    .map(p -> type(p.type()) + " " + p.binding()).toList()) + ") {", closure.location());
            for (var capture : closure.captures()) line("this." + capture.binding() + " = " + capture.binding() + ";", closure.location());
            line("}", null);
            if (closure.resultNullability() != null) line("public boolean " + CALLABLE_RESULT_ADMITS_NULL
                    + "() { return " + expression(closure.resultNullability()) + "; }", closure.location());
            if (elementDescriptors && closure.resultNullability() != null && closure.nativeResultDescriptor() != null)
                line("public " + reference(LanguageRuntime.TYPE_DESCRIPTOR) + " " + CALLABLE_RESULT_DESCRIPTOR
                        + "() { return " + expression(closure.nativeResultDescriptor()) + "; }", closure.location());
            instance = closure.ownerCapture() ? "this.$owner" : "this";
            function(closure.body(), false, false);
            for (var shorter : closure.shorterBodies()) function(shorter, false, false);
            instance = "this";
            line("}", null);
        }
        for (var producer : app.producers()) producer(producer, elementNullability);
        for (var producer : app.listedProducers()) listedProducer(producer);
        if (app.fixedTuple() != null) fixedTuple(app.fixedTuple());
        var extended = new HashSet<Reference>();
        for (var object : app.objects()) if (object.superclass() != null) extended.add(object.superclass());
        for (var object : app.objects()) {
            var name = object.type().binding();
            reference(CeylonJvmCompiler.MAIN_CLASS);
            var declaration = object.formal() ? "interface " : object.abstractClass() ? "abstract class "
                    : extended.contains(object.type()) ? "class " : "final class ";
            var appliedSelf = object.formal() && object.interfaces().stream()
                    .anyMatch(contract -> contract.arguments().contains(PROTOCOL_SELF));
            var parameters = appliedSelf ? "<$Self extends " + name + "<$Self>>" : "";
            line("private static " + declaration + name + parameters
                    + (object.superclass() == null ? "" : " extends " + type(object.superclass()))
                    + (object.interfaces().isEmpty() ? "" : (object.formal() ? " extends " : " implements ")
                            + String.join(", ", object.interfaces().stream().map(this::implementedInterface).toList())) + " {", object.location());
            if (!object.formal()) {
                objectConstructor(object, name, "private ", object.parameters().stream()
                        .map(p -> type(p.type()) + " " + p.binding()).toList());
                for (var state : object.state()) if (state.getter() != null) function(state.getter(), false, false);
                emitRuntimeProtocolDefaults(name, object.protocolDefaults(), (method, arity) ->
                        object.members().stream().anyMatch(member -> member.binding().equals(method)
                                && member.parameters().size() == arity));
            }
            streamAbsence(object);
            for (var f : object.members()) function(f, false, object.formal());
            if (object.singleton() instanceof FirstAccessObject singleton)
                firstAccessAccessor(object.type(), "$instance", "$cell", singleton.sourceName(), name + "::new",
                        object.location());
            else if (object.hasSingletonHolder())
                singletonAccessor(name, object.singletonHolder(), "$instance", "private ", object.location());
            line("}", null);
            if (object.hasSingletonHolder()) singletonStorage(name, object.singletonHolder(), object.location());
        }
        for (var f : app.functions()) function(f, true, false);
        if (app.usesFirstAccess()) firstAccess(true);
        for (var value : app.values()) topLevelValue(value);
        if (app.privateIterationDispatch() != null) emitIterationSources(app.privateIterationDispatch(), false);
        if (app.privateCursorDispatch() != null) emitIterationSources(app.privateCursorDispatch(), true);
        for (var bridge : app.iterationBridges()) emitIterationBridge(bridge, elementNullability, elementDescriptors);
        for (var bridge : app.arrayInputs()) arrayInputBridge(bridge, app.privateIterationDispatch());
        if (narrowsAppliedResult) {
            line("@java.lang.SuppressWarnings(\"unchecked\")", null);
            line("private static <T> T $narrowApplied(java.lang.Object value) { return (T) value; }", null);
        }
        if (readsErasedBoolean) {
            line("private static boolean $readBoolean(" + reference("java.lang.Object") + " value) {", null);
            line("return value instanceof " + reference(LanguageRuntime.BOOLEAN) + " boxed ? boxed.booleanValue() : ("
                    + reference("java.lang.Boolean") + ") value;", null);
            line("}", null);
        }
        if (testsErasedBoolean) {
            line("private static boolean $isBoolean(" + reference("java.lang.Object") + " value) {", null);
            line("return value instanceof " + reference(LanguageRuntime.BOOLEAN) + " || value instanceof "
                    + reference("java.lang.Boolean") + ";", null);
            line("}", null);
        }
        var storeArguments = app.readsProcessArguments()
                ? reference("org.eclipse.ceylon.compiler.java.Util") + ".storeArgs(args); " : "";
        line("public static void main(" + reference("java.lang.String") + "[] args) { "
                + storeArguments + app.entry() + "(); }", null);
        line("}", null);
        return output();
    }

    private String implementedInterface(Reference contract) {
        var type = type(contract);
        if (contract.arguments().isEmpty() || !type.equals(contract.binding())) return type;
        return type + "<" + contract.arguments().stream().map(this::type)
                .collect(java.util.stream.Collectors.joining(", ")) + ">";
    }
    private void emitIterationSources(Reference privateOwner, boolean cursor) {
        var absence = reference(LanguageRuntime.NULL);
        var descriptorType = reference(LanguageRuntime.TYPE_DESCRIPTOR);
        var owner = type(privateOwner);
        var suffix = cursor ? "CursorView" : "IterationView";
        var publicOwner = reference(cursor ? LanguageRuntime.ITERATOR : LanguageRuntime.ITERABLE);
        var publicBase = reference(cursor ? UpstreamIteration.BASE_ITERATOR : UpstreamIteration.BASE_ITERABLE);
        var typeArguments = cursor ? "Element" : "Element, " + absence;
        // The pinned BaseIterable implements several parameterized methods with erased return signatures.
        if (!cursor) line("@java.lang.SuppressWarnings(\"unchecked\")", null);
        line("private abstract static class $Public" + suffix + "<Element> extends " + publicBase + "<" + typeArguments + "> {", null);
        line("private final " + owner + " $source;", null);
        line("private final int $elementCarrier;", null);
        var absenceParameter = cursor ? "" : descriptorType + " absence, ";
        line("private $Public" + suffix + "(" + descriptorType + " element, " + absenceParameter + owner + " source, int elementCarrier) {", null);
        line("super(element" + (cursor ? "" : ", absence") + ");", null);
        line("$source = source;", null);
        line("$elementCarrier = elementCarrier;", null);
        line("}", null);
        line("}", null);
        line("private abstract static class $Private" + suffix + " implements " + owner + " {", null);
        line("private final " + publicOwner + " $source;", null);
        line("private final int $elementCarrier;", null);
        line("private $Private" + suffix + "(" + publicOwner + " source, int elementCarrier) {", null);
        line("$source = source;", null);
        line("$elementCarrier = elementCarrier;", null);
        line("}", null);
        line("}", null);
        if (!cursor) {
            line("private static " + owner + " $privateIterationSource(" + publicOwner + " receiver) {", null);
            line("return receiver instanceof $PublicIterationView view ? view.$source : null;", null);
            line("}", null);
        }
    }

    private void arrayInputBridge(ArrayInputBridge bridge, Reference privateIteration) {
        var iterable = reference(LanguageRuntime.ITERABLE);
        var iterator = reference(LanguageRuntime.ITERATOR);
        var object = reference("java.lang.Object");
        var descriptor = reference(LanguageRuntime.TYPE_DESCRIPTOR);
        var integer = reference(LanguageRuntime.INTEGER);
        line("private static " + iterable + " " + bridge.binding() + "(" + type(bridge.iterable())
                + " source, " + descriptor + " element) {", null);
        if (privateIteration != null)
            line("if (source instanceof $PrivateIterationView view) return view.$source;", null);
        if (bridge.sequenceOwner() != null)
            line("if (source instanceof " + type(bridge.sequenceOwner()) + " sequence) return sequence."
                    + bridge.sequenceListField() + ";", null);
        // A private checked List must reach Array's size-first constructor path.
        for (var list : bridge.lists()) {
            line("if (source instanceof " + type(list) + " values) {", null);
            line("return new " + reference("ceylon.language.impl.BaseList") + "<" + object + ">(element) {", null);
            line("public long getSize() { return values." + bridge.sizeSlot() + "(); }", null);
            line("public " + integer + " getLastIndex() { long size = getSize(); return size == 0 ? null : "
                    + integer + ".instance(size - 1); }", null);
            line("public " + object + " getFromFirst(long index) { var item = values." + bridge.indexSlot()
                    + "(index); return " + arrayInputElement(bridge, "item") + "; }", null);
            arrayInputCursor(bridge, iterator, object);
            line("};", null);
            line("}", null);
        }
        line("return new " + reference(UpstreamIteration.BASE_ITERABLE) + "<" + object + ", " + object + ">(element, "
                + descriptor(LanguageRuntime.NULL) + ") {", null);
        arrayInputCursor(bridge, iterator, object);
        line("};", null);
        line("}", null);
    }

    private void arrayInputCursor(ArrayInputBridge bridge, String iterator, String object) {
        line("public " + iterator + "<" + object + "> iterator() {", null);
        line("var cursor = source." + bridge.iteratorSlot() + "();", null);
        line("return new " + reference(UpstreamIteration.BASE_ITERATOR) + "<" + object + ">(element) {", null);
        line("public " + object + " next() { var item = cursor." + bridge.nextSlot() + "(); return "
                + arrayInputElement(bridge, "item") + "; }", null);
        line("};", null);
        line("}", null);
    }

    private String arrayInputElement(ArrayInputBridge bridge, String item) {
        if (!bridge.box().equals("java.lang.Object")) return arrayInputBox(bridge.box(), item, item);
        // Open private cursor slots can return host values or already-boxed runtime values.
        var result = item;
        for (var owner : List.of(LanguageRuntime.STRING, LanguageRuntime.INTEGER, LanguageRuntime.FLOAT,
                LanguageRuntime.BYTE, LanguageRuntime.BOOLEAN, LanguageRuntime.CHARACTER))
            result = arrayInputBox(owner, item, result);
        return result;
    }

    private String arrayInputBox(String owner, String item, String otherwise) {
        var box = reference(owner);
        var host = switch (owner) {
            case LanguageRuntime.INTEGER -> "java.lang.Long";
            case LanguageRuntime.FLOAT -> "java.lang.Double";
            case LanguageRuntime.BYTE -> "java.lang.Byte";
            case LanguageRuntime.BOOLEAN -> "java.lang.Boolean";
            case LanguageRuntime.CHARACTER -> "java.lang.Integer";
            case LanguageRuntime.STRING -> "java.lang.String";
            default -> throw new IllegalStateException("Unsupported Array input box " + owner);
        };
        return item + " instanceof " + reference(host) + " ? " + box + ".instance((" + host + ") "
                + item + ") : " + otherwise;
    }

    private void emitIterationBridge(IterationBridge bridge, boolean elementNullability, boolean elementDescriptors) {
        var object = reference("java.lang.Object");
        var publicOwner = reference(bridge.cursor() ? LanguageRuntime.ITERATOR : LanguageRuntime.ITERABLE);
        var privateOwner = type(bridge.privateOwner());
        var result = bridge.toPublic() ? publicOwner : privateOwner;
        var input = bridge.toPublic() ? privateOwner : publicOwner;
        var element = erasedDescriptor(bridge.element());
        var publicElement = reference(UpstreamCallable.box(bridge.element()));
        var suffix = bridge.cursor() ? "CursorView" : "IterationView";
        int elementCarrier = bridge.element() instanceof OptionalValue optional ? (optional.runtimeBox() ? 2 : 1)
                : bridge.element() == Kind.STRING ? 3 : bridge.element() == Kind.NULLABLE_STRING ? 4 : 0;
        if (bridge.toPublic() && !bridge.cursor()) line("@java.lang.SuppressWarnings(\"unchecked\")", null);
        line("private static " + result + " " + bridge.binding() + "(" + input + " source) {", null);
        if (bridge.privateEmpty() != null) {
            var privateEmpty = type(bridge.privateEmpty());
            var publicEmpty = reference(LanguageRuntime.EMPTY_SINGLETON);
            if (bridge.toPublic()) line("if (source instanceof " + privateEmpty + ") return " + publicEmpty + ".get_();", null);
            else line("if (source instanceof " + publicEmpty + ") return " + singleton(bridge.privateEmpty()) + ";", null);
        }
        // A public cursor view can wrap a private slot whose erased payload uses runtime boxes.
        // Pull through the reverse cursor when a private caller requests its own physical carrier.
        if (bridge.toPublic() || !bridge.cursor())
            line("if (source instanceof $" + (bridge.toPublic() ? "Private" : "Public") + suffix
                    + " view && view.$elementCarrier == " + elementCarrier + ") return view.$source;", null);
        if (bridge.cursor()) {
            if (bridge.toPublic()) line("return new $PublicCursorView<" + publicElement + ">(" + element + ", source, " + elementCarrier + ") {", null);
            else line("return new $PrivateCursorView(source, " + elementCarrier + ") {", null);
            line("public " + object + " " + (bridge.toPublic() ? "next" : bridge.slot()) + "() {", null);
            var next = bridge.toPublic() ? bridge.slot() : "next";
            line(object + " item = source." + next + "();", null);
            line("if (item == null || item == " + reference(LanguageRuntime.SINGLETON) + ".get_()) return item;", null);
            emitIterationElement(bridge, publicElement);
            line("}", null);
        } else if (bridge.toPublic()) {
            var absent = bridge.nonempty() ? reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".NothingType" : descriptor(LanguageRuntime.NULL);
            line("return new $PublicIterationView<" + publicElement + ">(" + element + ", " + absent + ", source, " + elementCarrier + ") {", null);
            line("public " + reference(LanguageRuntime.ITERATOR) + " iterator() { return "
                    + bridge.cursorBridge() + "(source." + bridge.slot() + "()); }", null);
        } else {
            line("return new $PrivateIterationView(source, " + elementCarrier + ") {", null);
            line("public " + type(bridge.privateCursor()) + " " + bridge.slot() + "() { return "
                    + bridge.cursorBridge() + "(source.iterator()); }", null);
            if (bridge.nonempty()) line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", null);
            if (elementNullability && bridge.element() instanceof OptionalValue)
                line("public boolean " + SEQUENCE_ADMITS_NULL + "() { return true; }", null);
            if (elementDescriptors)
                line("public " + reference(LanguageRuntime.TYPE_DESCRIPTOR) + " " + SEQUENCE_ELEMENT_DESCRIPTOR
                        + "() { return " + element + "; }", null);
        }
        for (var read : bridge.reads()) emitIterationRead(bridge, read, publicElement, object);
        line("};", null);
        line("}", null);
    }

    private void emitIterationRead(IterationBridge bridge, IterationRead read, String publicElement, String object) {
        var binding = bridge.toPublic() ? read.publicSlot() : read.privateSlot();
        var delegate = bridge.toPublic() ? read.privateSlot() : read.publicSlot();
        if (read.physicalResult() != Kind.ERASED) {
            line("public " + type(read.physicalResult()) + " " + binding + "() { return source." + delegate + "(); }", null);
            return;
        }
        line("public " + (bridge.toPublic() ? publicElement : object) + " " + binding + "() {", null);
        line(object + " item = source." + delegate + "();", null);
        line("if (item == null) return null;", null);
        emitIterationElement(bridge, publicElement);
        line("}", null);
    }

    private void emitIterationElement(IterationBridge bridge, String publicElement) {
        boolean text = bridge.element() == Kind.STRING || bridge.element() == Kind.NULLABLE_STRING;
        if (bridge.toPublic()) {
            line("if (item instanceof " + publicElement + " boxed) return boxed;", null);
            var host = text ? reference("java.lang.String") : reference("java.lang.Long");
            line("return " + publicElement + ".instance((" + host + ") item);", null);
        } else if (text) {
            line("return ((" + publicElement + ") item).toString();", null);
        } else if (bridge.element() instanceof OptionalValue optional && optional.runtimeBox()) {
            line("return (" + publicElement + ") item;", null);
        } else {
            line("return " + (library == null ? "item" : "java.lang.Long.valueOf(((" + publicElement + ") item).longValue())") + ";", null);
        }
    }

    private void singletonAccessor(String type, String holder, String name, String visibility, Location site) {
        line(visibility + "static " + type + " " + name + "() { return " + holder + ".$value; }", site);
    }

    private void singletonStorage(String type, String holder, Location site) {
        line("private static final class " + holder + " {", null);
        line("private static final " + type + " $value = new " + type + "();", site);
        line("}", null);
    }

    private void objectConstructor(ObjectType object, String name, String visibility, List<String> parameters) {
        for (var state : object.state())
            line("private " + (state.mutable() ? "" : "final ") + type(state.type()) + " " + state.field() + ";", state.location());
        line(visibility + name + "(" + String.join(", ", parameters) + ") {", object.location());
        if (object.superInvocation() != null) {
            var invocation = object.superInvocation();
            statements(invocation.prelude());
            var arguments = invocation.arguments().stream().map(arg -> mapped(arg, expression(arg))).toList();
            line("super(" + String.join(", ", arguments) + ");", invocation.location());
        }
        statements(object.initializer());
        line("}", null);
    }
    private void topLevelValue(TopLevelValue value) {
        var initializer = value.initializer();
        if (!value.stored()) {
            function(initializer, true, false);
            return;
        }
        var accessor = initializer.binding();
        var initialize = accessor + "$initialize";
        firstAccessAccessor(initializer.result(), accessor, accessor + "$cell", value.name(),
                "Program::" + initialize, initializer.location());
        function(new Function(initialize, initializer.result(), initializer.parameters(), initializer.body(),
                initializer.location(), initializer.bodyKind(), initializer.implementation()), true, false);
    }
    private void firstAccessAccessor(Kind result, String accessor, String cell, String sourceName, String initializer,
            Location location) {
        var boxed = switch (result) {
            case Scalar.BYTE -> reference("java.lang.Byte");
            case Scalar.CHARACTER -> reference("java.lang.Integer");
            case Scalar.FLOAT -> reference("java.lang.Double");
            case Scalar.INTEGER -> reference("java.lang.Long");
            case Scalar.BOOLEAN -> reference("java.lang.Boolean");
            default -> type(result);
        };
        firstAccessAccessor(type(result), boxed, "private ", accessor, cell, sourceName, initializer, location);
    }
    private void firstAccessAccessor(String result, String boxed, String visibility, String accessor, String cell,
            String sourceName, String initializer, Location location) {
        line("private static final " + FIRST_ACCESS + "<" + boxed + "> " + cell + " = new " + FIRST_ACCESS
                + "<>(" + quote(sourceName) + ", " + initializer + ");", location);
        line(visibility + "static " + result + " " + accessor + "() { return " + cell + ".get(); }", location);
    }
    private void firstAccess(boolean nested) {
        var error = reference(LanguageRuntime.INITIALIZATION_ERROR);
        var string = reference("java.lang.String");
        var throwable = reference("java.lang.Throwable");
        var supplier = reference("java.util.function.Supplier");
        """
                %sfinal class %s<T> {
                    private static final int UNINITIALIZED = 0, INITIALIZING = 1, INITIALIZED = 2, FAILED = 3;
                    private final %s description;
                    private final %s<T> initialize;
                    private int state = UNINITIALIZED;
                    private T value;
                    private %s failure;
                    %s%s(%s description, %s<T> initialize) {
                        this.description = description;
                        this.initialize = initialize;
                    }
                    %ssynchronized T get() {
                        if (state == INITIALIZED) return value;
                        if (state == FAILED) return rethrow(failure);
                        if (state == INITIALIZING)
                            throw new %s("Cyclic initialization trying to read the value of '" + description + "' before it was set");
                        state = INITIALIZING;
                        try {
                            value = initialize.get();
                            state = INITIALIZED;
                            return value;
                        } catch (%s thrown) {
                            failure = thrown;
                            state = FAILED;
                            throw thrown;
                        }
                    }
                    // Preserve the original throwable at a generated accessor that declares no throws clause.
                    @java.lang.SuppressWarnings("unchecked")
                    private static <T, E extends %s> T rethrow(%s failure) throws E {
                        throw (E) failure;
                    }
                }""".formatted(nested ? "private static " : "", FIRST_ACCESS, string, supplier, throwable,
                nested ? "private " : "", FIRST_ACCESS, string, supplier, nested ? "private " : "",
                error, throwable, throwable, throwable).lines().forEach(source -> line(source, null));
    }
    // Adapted from the pinned native Tuple and TupleIterator. Only physical
    // Tuple storage is flattened. The terminal sequence is retained.
    private void fixedTuple(FixedTupleOwner tuple) {
        var owner = type(FIXED_TUPLE);
        var element = reference("java.lang.Object");
        var array = reference("java.util.Arrays");
        var cursor = type(FIXED_TUPLE_CURSOR);
        var iterator = type(tuple.iterator());
        var sequence = type(tuple.sequential());
        var nonempty = type(tuple.sequence());
        var empty = singleton(tuple.empty());
        boolean nativeTail = tuple.publicTailCursor() != null;
        var terminal = nativeTail ? reference("java.lang.Object") : sequence;
        var publicList = reference(LanguageRuntime.LIST);
        var privateTail = nativeTail ? "((" + sequence + ") terminal)" : "terminal";
        line("private static final class " + owner + " implements " + nonempty + " {", null);
        line("private final " + element + "[] prefix;", null);
        line("private final boolean[] nullable;", null);
        line("private final " + terminal + " terminal;", null);
        line("private " + owner + "(" + element + "[] prefix, boolean[] nullable) { this(prefix, nullable, " + empty + "); }", null);
        line("private " + owner + "(" + element + "[] prefix, boolean[] nullable, " + terminal + " terminal) {", null);
        var vacant = "prefix.length == 0 && terminal == " + empty;
        // The native Tuple constructor checks the combined cardinality before publishing a retained tail.
        if (nativeTail) vacant = "terminal instanceof " + publicList + " tail ? prefix.length + tail.getSize() == 0 : " + vacant;
        line("if (" + vacant + ") throw new " + reference("ceylon.language.AssertionError")
                + "(\"Tuple may not have zero elements\");", null);
        line("this.prefix = prefix;", null);
        line("this.nullable = nullable;", null);
        line("this.terminal = terminal;", null);
        line("}", null);
        line("private static " + owner + " pack(" + element + "[] prefix, boolean[] nullable, " + terminal + " terminal) {", null);
        line("if (terminal instanceof " + owner + " tail) {", null);
        line("int length = prefix.length;", null);
        line("prefix = " + array + ".copyOf(prefix, length + tail.prefix.length);", null);
        line("nullable = " + array + ".copyOf(nullable, length + tail.nullable.length);", null);
        line(reference("java.lang.System") + ".arraycopy(tail.prefix, 0, prefix, length, tail.prefix.length);", null);
        line(reference("java.lang.System") + ".arraycopy(tail.nullable, 0, nullable, length, tail.nullable.length);", null);
        line("terminal = tail.terminal;", null);
        line("}", null);
        line("return new " + owner + "(prefix, nullable, terminal);", null);
        line("}", null);
        line("public " + element + " " + tuple.index() + "(long index) {", null);
        line("if (index < 0) return null;", null);
        line("if (index < prefix.length) return prefix[(int) index];", null);
        if (nativeTail)
            line("if (terminal instanceof " + publicList + " tail) return tail.getFromFirst(index - prefix.length);", null);
        line("return " + privateTail + "." + tuple.index() + "(index - prefix.length);", null);
        line("}", null);
        if (tuple.cardinality() != null) {
            line("public long " + tuple.cardinality() + "() {", null);
            if (nativeTail)
                line("if (terminal instanceof " + publicList + " tail) return prefix.length + tail.getSize();", null);
            line("return prefix.length + (terminal == " + empty
                    + " ? 0 : ((" + nonempty + ") terminal)." + tuple.cardinality() + "()); }", null);
        }
        line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", null);
        line("public boolean " + tuple.admitsNull() + "() {", null);
        line("for (boolean position : nullable) if (position) return true;", null);
        line("return terminal instanceof " + nonempty + " tail && tail." + tuple.admitsNull() + "();", null);
        line("}", null);
        line("public " + iterator + " " + tuple.open() + "() {", null);
        if (nativeTail)
            line("if (terminal instanceof " + publicList + " tail) return new " + cursor
                    + "(prefix, " + tuple.publicTailCursor() + "(tail.iterator()));", null);
        line("return new " + cursor + "(prefix, " + privateTail + "." + tuple.open() + "()); }", null);
        line("}", null);
        line("private static final class " + cursor + " implements " + iterator + " {", null);
        line("private final " + element + "[] prefix;", null);
        line("private final " + iterator + " terminal;", null);
        line("private int index;", null);
        line("private " + cursor + "(" + element + "[] prefix, " + iterator + " terminal) { this.prefix = prefix; this.terminal = terminal; }", null);
        line("public " + element + " " + tuple.next() + "() {", null);
        line("return index < prefix.length ? prefix[index++] : terminal." + tuple.next() + "();", null);
        line("}", null);
        line("}", null);
    }
    private void producer(Producer p, boolean elementNullability) {
        producerConstructor(p.binding(),p.iterable(),p.captures(),p.location());
        // The verified map comprehension retains its Iterable receiver as $owner.
        if (p.resultApplication().streamAbsence() == StreamAbsence.OPEN)
            line("public boolean " + STREAM_PERMITS_EMPTY + "() { return this.$owner."
                + STREAM_PERMITS_EMPTY + "(); }", p.location());
        if (p.resultApplication().streamAbsence() == StreamAbsence.NONEMPTY)
            line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", p.location());
        if (elementNullability && p.elementNullability() != null)
            line("public boolean " + SEQUENCE_ADMITS_NULL + "() { return " + expression(p.elementNullability()) + "; }", p.location());
        emitProducerDescriptor(p.elementDescriptor(), p.location());
        instance=p.ownerCapture()?"this.$owner":"this";
        line("public "+type(p.iterator())+" "+librarySlot(p.iteratorSlot())+"() {",p.location());
        var initialization=expression(p.initialization());
        line("return new $cursor("+initialization+");",p.initialization().location());
        line("}",null);
        line("private final class $cursor implements "+type(p.iterator())+" {",p.location());
        line("private final "+type(p.iterator())+" $source;",p.location());
        line("private $cursor("+type(p.iterator())+" source) { $source=source; }",p.location());
        line("public java.lang.Object "+librarySlot(p.nextSlot())+"() {",p.location());
        line("while (true) {",p.location());
        line("java.lang.Object $pulled=$source."+librarySlot(p.nextSlot())+"();",p.location());
        line("if ($pulled == "+singleton(p.finished())+") return $pulled;",p.location());
        instance=p.ownerCapture()?p.binding()+".this.$owner":p.binding()+".this";
        var recovered=expression(p.recovery());
        line("final "+type(p.element().type())+" "+p.element().binding()+" = "+recovered+";",p.recovery().location());
        if(p.presence()!=null) {
            var capture=p.presence();
            var location=capture.value().location();
            captureSnapshot(capture,location);
            line("if (!("+captureTest(capture)+")) continue;",location);
            capturedView(capture,capture.view(),location);
        }
        if(p.guard()!=null) {
            var guard=expression(p.guard());line("if (!("+guard+")) continue;",p.guard().location());
        }
        var yielded=expression(p.yielded());line("return "+yielded+";",p.yielded().location());
        line("}",null);line("}",null);line("}",null);line("}",null);instance="this";
    }
    private void emitProducerDescriptor(Expr element, Location at) {
        if (element != null) line("public " + reference(LanguageRuntime.TYPE_DESCRIPTOR) + " "
                + SEQUENCE_ELEMENT_DESCRIPTOR + "() { return " + expression(element) + "; }", at);
    }

    private void listedProducer(ListedProducer p) {
        producerConstructor(p.binding(),p.iterable(),p.captures(),p.location());
        line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", p.location());
        if (p.elementNullability() != null)
            line("public boolean " + SEQUENCE_ADMITS_NULL + "() { return " + expression(p.elementNullability()) + "; }", p.location());
        emitProducerDescriptor(p.elementDescriptor(), p.location());
        line("public "+type(p.iterator())+" "+p.iteratorSlot()+"() { return new $cursor(); }",p.location());
        line("private final class $cursor implements "+type(p.iterator())+" {",p.location());
        line("private int $position;",p.location());
        line("public java.lang.Object "+p.nextSlot()+"() {",p.location());
        line("switch ($position) {",p.location());
        instance=p.ownerCapture()?p.binding()+".this.$owner":p.binding()+".this";
        for(int i=0;i<p.values().size();i++) {
            var value=p.values().get(i);
            line("case "+i+": {",value.location());
            line("$position++;",value.location());
            var evaluated=expression(value);
            line("return "+evaluated+";",value.location());
            line("}",null);
        }
        line("default: return "+singleton(p.finished())+";",p.location());
        line("}",null);line("}",null);line("}",null);line("}",null);instance="this";
    }
    private void producerConstructor(String binding,Reference iterable,List<Parameter> captures,Location location) {
        line((library == null ? "private static " : "") + "final class "+binding+" implements "+type(iterable)+" {",location);
        for(var capture:captures)line("private final "+type(capture.type())+" "+capture.binding()+";",location);
        line((library == null ? "private " : "") + binding+"("+String.join(", ",captures.stream().map(c->type(c.type())+" "+c.binding()).toList())+") {",location);
        for(var capture:captures)line("this."+capture.binding()+" = "+capture.binding()+";",location);
        line("}",null);
    }
    private void function(Function f, boolean top, boolean formal) {
        String signature = (top ? "private static " : formal && f.bodyKind() != BodyKind.ABSTRACT ? "public default " : "public ") + type(f.result()) + " " + f.binding() + "("
                + String.join(", ", f.parameters().stream().map(p -> type(p.type()) + " " + p.binding()).toList()) + ")";
        functionBody(f, signature, formal);
    }
    private void functionBody(Function f, String signature, boolean formal) {
        functionBody(f, signature, formal, List.of());
    }

    private void functionBody(Function f, String signature, boolean formal, List<String> parameterRecoveries) {
        if (f.bodyKind() == BodyKind.ABSTRACT) {
            line((formal ? "" : "abstract ") + signature + ";", f.location());
            return;
        }
        line(signature + " {", f.location());
        for (var recovery : parameterRecoveries) line(recovery, f.location());
        statements(f.body());
        if (!directReturns && f.result() != Kind.VOID && f.result() != NonReturning.INSTANCE)
            line("throw new " + reference("java.lang.AssertionError") + "(\"Unreachable Ceylon function epilogue\");", f.location());
        line("}", null);
    }
    private String platformAccess(PlatformAccess access) {
        var target = access.target();
        var key = target.key();
        var owner = reference(key.owner());
        var qualifier = target.isStatic() ? owner : "((" + owner + ") (" + expression(access.receiver()) + "))";
        var expression = qualifier + "." + key.name();
        if (!target.field()) {
            var arguments = new ArrayList<String>();
            for (int i = 0; i < access.arguments().size(); i++) {
                var type = switch (target.parameterTypes().get(i)) {
                    case "I" -> "int";
                    case "J" -> "long";
                    case "D" -> "double";
                    case "F" -> "float";
                    case "Ljava/lang/String;" -> reference("java.lang.String");
                    case "Ljava/lang/Object;" -> reference("java.lang.Object");
                    default -> throw new IllegalStateException("Unadmitted platform parameter: " + key);
                };
                arguments.add("(" + type + ") (" + expression(access.arguments().get(i)) + ")");
            }
            expression += "(" + String.join(", ", arguments) + ")";
        }
        if (target.resultType().startsWith("L")) {
            checkPlatformResult = true;
            expression = "$checkPlatformResult(" + expression + ")";
        } else if (target.resultType().equals("I")) {
            expression = "(long) (" + expression + ")";
        }
        return mapped(access, expression);
    }

    private String type(Kind k) {
        // A private implementation signature allows a call in a Java throw
        // statement. The checked Ceylon body exits before any value can return.
        if (k == NonReturning.INSTANCE) return reference("java.lang.RuntimeException");
        if (k instanceof NextResult || k instanceof UnionValue)
            return reference("java.lang.Object");
        if (k instanceof OptionalReference p) return type(p.element());
        if (k instanceof OptionalValue p) {
            if (p.runtimeBox()) return reference(publicNumericBox(p.present()).binding());
            if (p.present() == Kind.CHARACTER) return reference(LanguageRuntime.CHARACTER);
            if (numeric(p.present())) return library != null ? hostScalarBox(p.present()) : reference(publicNumericBox(p.present()).binding());
            return reference(p.present()==Kind.BOOLEAN ? "java.lang.Boolean" : "java.lang.Object");
        }
        if (k instanceof CallbackPack p) return type(p.element()) + "[]";
        if (k == IntegerCell.INSTANCE) return "long[]";
        if (k instanceof CaughtFailure failure) return reference(failure.owner);
        if (k instanceof ThrowableValue) return reference("java.lang.Throwable");
        if (k instanceof Callable c) {
            if (nativeCallableSlots != null && !UpstreamCallable.accepts(c))
                return reference(LanguageRuntime.CALLABLE) + "<?>";

            if (c.binding().equals(PUBLIC_UNARY_CALLABLE))
                return reference(LanguageRuntime.CALLABLE) + "<?>";

            if (ReifiedIterableMembers.refinementCallback(c))
                return reference(LanguageRuntime.CALLABLE) + "<?>";
            if (UpstreamCallable.accepts(c))
                return reference(LanguageRuntime.CALLABLE) + "<"
                        + (c.result().carrier() == Kind.BOOLEAN ? "? extends " : "")
                        + upstreamBoxType(c.result().carrier()) + ">";
            reference(CeylonJvmCompiler.MAIN_CLASS);
            return c.binding();
        }
        if (UpstreamIteration.STRING_SEQUENCE.equals(k))
            return reference(LanguageRuntime.SEQUENTIAL) + "<? extends " + reference(LanguageRuntime.STRING) + ">";
        if (UpstreamIteration.ERASED_ITERABLE.equals(k))
            return reference(LanguageRuntime.ITERABLE) + "<?, ?>";
        if (PublicAppliedTypes.map(k)) {
            var applied = (Reference) k;
            return reference(applied.binding()) + "<" + applied.arguments().stream()
                    .map(argument -> "? extends " + type(argument)).collect(java.util.stream.Collectors.joining(", ")) + ">";
        }
        // Iterator.next() is erased. Check the Entry owner before unboxing the checked fields.
        if (PublicAppliedTypes.entry(k)) return reference(PublicAppliedTypes.ENTRY) + "<?, ?>";
        if (k == OBJECT) return reference(OBJECT.binding());
        if (k instanceof Reference r) {
            if (r.binding().equals(LanguageRuntime.TYPE_DESCRIPTOR + "$Generic"))
                return reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".Generic";
            if (r.equals(UpstreamIteration.CHARACTER_RANGE))
                return reference(r.binding()) + "<" + reference(LanguageRuntime.CHARACTER) + ">";
            if (r.binding().equals(UpstreamIteration.BASE_ITERABLE) || r.binding().equals(UpstreamIteration.BASE_ITERATOR))
                return reference(r.binding()) + "<" + r.arguments().stream().map(this::type).collect(java.util.stream.Collectors.joining(", ")) + ">";
            if (library != null) {
                if (LanguageRuntime.standaloneReference(r.binding())
                        || Set.of("java.lang.Long", "java.lang.Double", "java.lang.Byte").contains(r.binding()))
                    return reference(r.binding());
                var owner = Objects.requireNonNull(library.objects().get(r), "Unlinked library reference " + r);
                return reference(owner.binaryName());
            }
            if (LanguageRuntime.standaloneReference(r.binding()))
                return reference(r.binding());
            reference(CeylonJvmCompiler.MAIN_CLASS);
            return r.binding();
        }
        if (k == Kind.ERASED || k == Kind.BOTTOM || k == Identity.IDENTIFIABLE || k instanceof Variable) return reference("java.lang.Object");
        return switch ((Scalar)k) { case BYTE -> "byte"; case CHARACTER -> "int"; case FLOAT -> "double"; case INTEGER -> "long"; case BOOLEAN -> "boolean";
            case STRING, NULLABLE_STRING, NULL -> reference("java.lang.String"); case VOID -> "void"; };
    }
    private String singleton(Reference owner) {
        if (library != null) return type(owner) + ".get_()";
        return LanguageRuntime.standaloneSingleton(owner.binding())
                ? reference(owner.binding()) + ".get_()" : owner.binding() + ".$instance()";
    }
    private void statements(List<Statement> body) {
        for (var s : body) {
            String e = s.expression() == null || s.operation().equals("while") ? "" : expression(s.expression());
            switch (s.operation()) {
                case "stream" -> {
                    String iterator="$iterator"+s.loop().id,result="$next"+s.loop().id,exhausted="$exhausted"+s.loop().id;
                    line("{",s.location());
                    line(type(s.expression().type())+" "+iterator+" = "+e+";",s.location());
                    line("boolean "+exhausted+" = true;",s.location());
                    line(label(s.loop())+": while (" + conditionName() + "(true)) {",s.location());
                    line("java.lang.Object "+result+" = "+iterator+"."+librarySlot(s.loop().next)+"();",s.location());
                    line("if (" + conditionName() + "("+result+" == "+singleton(s.loop().finished)+")) { break; }",s.location());
                    Expr raw=new LocalRead(Kind.ERASED,result,s.location());
                    Expr converted;
                    if (s.type() == Kind.CHARACTER) converted = new CharacterCast(s.type(), raw, s.location());
                    else if (s.loop().unboxing != null) converted = new RuntimeMemberCall(s.type(),
                            new CastExpr(s.loop().unboxing.owner(), raw, s.location()), s.loop().unboxing.method(), List.of(), s.location());
                    else if (numeric(s.type())) converted = new NumericCastExpr(s.type(), raw, s.location());
                    else converted = new CastExpr(s.type(), raw, s.location());
                    line("final "+type(s.type())+" "+s.binding()+" = "+expression(converted)+";",s.location());
                    statements(s.body());line("}",null);
                    if(!s.alternative().isEmpty()) { line("if (" + conditionName() + "("+exhausted+")) {",s.location());statements(s.alternative());line("}",null); }
                    line("}",null);
                }
                case "pack" -> {
                    String cursor = "$cursor" + s.loop().id;
                    String exhausted = "$exhausted" + s.loop().id;
                    String pack = "$pack" + s.loop().id;
                    line("{", s.location());
                    line(type(s.expression().type()) + " " + pack + " = " + e + ";", s.location());
                    line("boolean " + exhausted + " = true;", s.location());
                    line(label(s.loop()) + ": for (int " + cursor + " = 0; " + conditionName() + "(" + cursor + " < " + pack + ".length); " + cursor + "++) {", s.location());
                    line("final " + type(s.type()) + " " + s.binding() + " = " + pack + "[" + cursor + "];", s.location());
                    statements(s.body()); line("}", null);
                    if (!s.alternative().isEmpty()) {
                        line("if (" + conditionName() + "(" + exhausted + ")) {", s.location()); statements(s.alternative()); line("}", null);
                    }
                    line("}", null);
                }
                case "span" -> {
                    var span = s.span();
                    String cursor = "$cursor" + s.loop().id;
                    String more = "$more" + s.loop().id;
                    String last = "$last" + s.loop().id;
                    String exhausted = "$exhausted" + s.loop().id;
                    line("{", s.location());
                    line("long " + cursor + " = " + expression(span.first()) + ";", span.first().location());
                    line("final long " + last + " = " + expression(span.last()) + ";", span.last().location());
                    line("boolean " + more + " = true;", s.location());
                    if (s.loop().tracksExhaustion) line("boolean " + exhausted + " = true;", s.location());
                    line(label(s.loop()) + ": for (; " + conditionName() + "(" + more + "); "
                            + more + " = " + cursor + " != " + last + ", "
                            + cursor + " = " + more + " ? " + cursor + " + "
                            + (span.ascending() ? "1L" : "-1L") + " : " + cursor + ") {", s.location());
                    line("final long " + span.binding() + " = " + cursor + ";", s.location());
                    statements(s.body()); line("}", null);
                    if (!s.alternative().isEmpty()) {
                        line("if (" + conditionName() + "(" + exhausted + ")) {", s.location());
                        statements(s.alternative());
                        line("}", null);
                    }
                    line("}", null);
                }
                case "break", "continue" -> line("if (" + conditionName() + "(true)) { " + (s.operation().equals("break") && s.loop().tracksExhaustion ? "$exhausted" + s.loop().id + " = false; " : "") + s.operation() + " "
                        + label(s.loop()) + "; }", s.location());
                case "view" -> { /* Identity alias of an already captured condition value. */ }
                case "ifExists" -> {
                    var capture = s.captures().getFirst();
                    captureSnapshot(capture,s.location());
                    line("if (" + conditionName() + "(" + captureTest(capture) + ")) {", s.location());
                    capturedView(capture,capture.view(),s.location());
                    statements(s.body()); line("}", null);
                    if (!s.alternative().isEmpty()) {
                        line("else {", s.location()); capturedView(capture,capture.other(),s.location()); statements(s.alternative()); line("}", null);
                    }
                }
                case "ifOrdered" -> {
                    String matched = s.captures().getFirst().binding() + "$matched";
                    boolean hasAlternative = !s.alternative().isEmpty();
                    if (hasAlternative) line("boolean " + matched + " = false;", s.location());
                    line("{", s.location());
                    for (var capture : s.captures()) {
                        var location = capture.test().location();
                        captureSnapshot(capture, location);
                        line("if (" + conditionName() + "(" + captureTest(capture) + ")) {", location);
                        capturedView(capture, capture.view(), location);
                    }
                    if (hasAlternative) line(matched + " = true;", s.location());
                    statements(s.body());
                    for (var capture : s.captures()) line("}", null);
                    line("}", null);
                    if (hasAlternative) {
                        line("if (" + conditionName() + "(!" + matched + ")) {", s.location());
                        statements(s.alternative()); line("}", null);
                    }
                }
                case "whileExists" -> {
                    line(label(s.loop()) + ": while (" + conditionName() + "(true)) {", s.location());
                    for (var capture : s.captures()) {
                        var location = capture.test() == null ? s.location() : capture.test().location();
                        captureSnapshot(capture, location);
                        line("if (" + conditionName() + "(!(" + captureTest(capture) + "))) { break; }", location);
                        capturedView(capture, capture.view(), location);
                    }
                    statements(s.body()); line("}", null);
                }
                case "declare" -> line(type(s.type()) + " " + s.binding() + ";", s.location());
                case "local" -> line(type(s.type()) + " " + s.binding() + " = " + e + ";", s.location());
                case "integerCell" -> line("final long[] " + s.binding() + " = new long[]{" + e + "};", s.location());
                case "store" -> line(instance + "." + s.binding() + " = " + e + ";", s.location());
                case "assign" -> line(s.binding() + " = " + e + ";", s.location());
                case "assignIntegerCell" -> line(s.binding() + "[0] = " + e + ";", s.location());
                case "discard" -> line(type(s.expression().type())+" $discard"+line+" = "+e+";",s.location());
                case "throw" -> line("throw " + e + ";",s.location());
                case "throwMapped" -> line("if (" + conditionName() + "(true)) { "
                        + reference("org.eclipse.ceylon.compiler.java.Util") + ".rethrow(" + e + "); }", s.location());
                case "unreachable" -> line("throw new " + reference("java.lang.AssertionError")
                        + "(\"Unreachable exhaustive switch fallthrough\");", s.location());
                // Keep the synthetic nonvoid epilogue reachable for javac as with source returns.
                case "throwExplicit" -> line("if (" + conditionName() + "(true)) { throw " + e + "; }", s.location());
                case "try" -> {
                    line("try {", s.location());
                    statements(s.body());
                    for (var clause : s.alternative()) {
                        switch (clause.operation()) {
                            case "catch" -> line("} catch (" + type(clause.type()) + " " + clause.binding() + ") {", clause.location());
                            case "finally" -> line("} finally {", clause.location());
                            default -> throw new IllegalStateException("Unknown try clause " + clause.operation());
                        }
                        statements(clause.body());
                    }
                    line("}", null);
                }
                case "eval" -> line(e + ";", s.location());
                case "scope" -> {
                    line("{", s.location());
                    statements(s.body());
                    line("}", null);
                }
                case "return" -> {
                    var returned = "return " + (genericReturn == null ? e
                            : "(" + genericReturn + ") (" + reference("java.lang.Object") + ") (" + e + ")") + ";";
                    line(directReturns ? returned : "if (" + conditionName() + "(true)) { " + returned + " }", s.location());
                }
                case "while" -> {
                    line(label(s.loop()) + ": while (" + conditionName() + "(true)) {", s.location());
                    String test = expression(s.expression());
                    line("if (" + conditionName() + "(!(" + test + "))) { break; }", s.location());
                    statements(s.body()); line("}", null);
                }
                case "if" -> {
                    line("if (" + conditionName() + "(" + e + ")) {", s.location());
                    statements(s.body()); line("}", null);
                    if (!s.alternative().isEmpty()) {
                        line("else {", s.location()); statements(s.alternative()); line("}", null);
                    }
                }
                default -> throw new IllegalStateException("Unknown IR statement " + s.operation());
            }
        }
    }
    private void captureSnapshot(Capture capture, Location location) {
        line(type(capture.value().type())+" "+capture.binding()+" = "+expression(capture.value())+";",location);
    }
    private String captureTest(Capture capture) {
        return capture.test()==null ? capture.binding()+" != null" : expression(capture.test());
    }
    private void capturedView(Capture capture, Kind kind, Location location) {
        if(capture.test()!=null) {
            Expr value=new LocalRead(capture.value().type(),capture.binding(),location);
            Expr converted=kind==Kind.NULL?new NullLiteral(location)
                :kind==Kind.CHARACTER?new CharacterCast(kind,value,location)
                :numeric(kind)?new NumericCastExpr(kind,value,location):new CastExpr(kind,value,location);
            line("final "+type(kind)+" "+capture.binding()+"$view = "+expression(converted)+";",location);
        }
    }
    private String label(Loop loop) { return "$loop" + loop.id; }
    private String expression(Expr e) {
        return switch (e) {
            case CaseTest x -> {
                var operand=expression(x.operand());
                if(x.tested()==Kind.NULL) yield "("+operand+(x.negative()?" != null)":" == null)");
                if (historicalRuntime && x.tested() == Kind.BOOLEAN) {
                    testsErasedBoolean = true;
                    yield (x.negative() ? "!" : "") + "$isBoolean(" + operand + ")";
                }
                var boxed = x.operand().type() instanceof OptionalValue optional && optional.runtimeBox()
                        ? optional.present() : runtimeUnionBox(x.operand().type());
                var carrier=boxed == x.tested()
                        ? reference(publicNumericBox(boxed).binding())
                        : numeric(x.tested())?reference(publicNumericBox(x.tested()).binding())
                    :x.tested()==Kind.BOOLEAN?reference("java.lang.Boolean")
                    :x.tested()==Kind.CHARACTER?reference(LanguageRuntime.CHARACTER):type(x.tested());
                yield (x.negative()?"!(":"(")+"("+reference("java.lang.Object")+")("+operand+") instanceof "+carrier+")";
            }
            case FinishedTest x -> "("+expression(x.operand())+(x.negative()?" != ":" == ")+singleton(x.singleton())+")";
            case PackExpr x -> "new " + type(x.type().element()) + "[]{" + arguments(x.elements()) + "}";
            case ObjectArray x -> "new " + reference("java.lang.Object") + "[]{" + arguments(x.elements()) + "}";
            case FloatLiteral x -> "java.lang.Double.longBitsToDouble("+Long.toString(Double.doubleToRawLongBits(x.value()))+"L)";
            case NativeCall x -> library != null && x.constantInteger() != null
                    ? mapped(x, x.constantInteger() + "L")
                    : mapped(x, reference(x.owner() == Kind.INTEGER ? LanguageRuntime.INTEGER
                            : x.owner() == Kind.BYTE ? LanguageRuntime.BYTE : LanguageRuntime.FLOAT)
                            + "." + x.method() + "(" + arguments(x.arguments()) + ")");
            case IntegerLiteral x -> Long.toString(x.value()) + "L";
            case CharacterLiteral x -> mapped(x, java.lang.Integer.toString(x.codePoint()));
            case BooleanLiteral x -> Boolean.toString(x.value());
            case StringLiteral x -> quote(x.value());
            case LineSeparator x -> reference("java.lang.System") + ".lineSeparator()";
            case NullLiteral x -> library == null ? mapped(x, "null") : "null";
            case LocalRead x -> x.binding();
            case IntegerCellRead x -> x.binding() + "[0]";
            case ThisExpr x -> instance;
            case FieldRead x -> (x.receiver() == null ? instance : "(" + expression(x.receiver()) + ")") + "." + x.binding();
            case SingletonRead x -> {
                var value = x.singleton().binding().equals(LanguageRuntime.SINGLETON)
                        ? "((" + type(x.singleton()) + ") " + singleton(x.singleton()) + ")" : singleton(x.singleton());
                yield library == null ? mapped(x, value) : value;
            }
            case UnaryExpr x -> "(" + x.operator().symbol + "(" + expression(x.operand()) + "))";
            case BinaryExpr x -> {
                var left = expression(x.left()); var right = expression(x.right());
                if (x.type() == Kind.STRING) yield concatenation(x, List.of(left, right));
                if ((x.operator() == BinaryOperator.EQUAL || x.operator() == BinaryOperator.NOT_EQUAL) && x.left().type() == Kind.STRING)
                    yield "(" + (x.operator() == BinaryOperator.NOT_EQUAL ? "!" : "") + "(" + left + ").equals(" + right + "))";
                yield "(" + left + " " + x.operator().symbol + " " + right + ")";
            }
            case IdentityExpr x -> mapped(x, "((" + reference("java.lang.Object") + ")(" + expression(x.left()) + ") == ("
                    + reference("java.lang.Object") + ")(" + expression(x.right()) + "))");
            case StringTemplate x -> {
                var args = x.parts().stream().map(this::expression).toList();
                var parts = new ArrayList<String>();
                for (int i = 0; i < args.size(); i++) {
                    var operand = x.parts().get(i);
                    // The first String operand forces concatenation even for numeric templates.
                    if (i == 0 || !(operand instanceof StringLiteral literal) || !literal.value().isEmpty())
                        parts.add(args.get(i));
                }
                yield concatenation(x, parts);
            }
            case PresentExpr x -> "(" + expression(x.operand()) + " != null)";
            case ConstructExpr x -> mapped(x, "new " + (library != null && !publishedProducerNames.contains(x.binding())
                    && !(nativeCallableSlots != null && x.type() instanceof Callable)
                    && !UpstreamCallable.accepts(x.type()) ? type(x.type())
                    : x.binding().contains(".") ? reference(x.binding()) : x.binding()) + "(" + arguments(x.arguments()) + ")");
            case TupleExpr x -> tupleExpression(x);
            case DirectCall x -> mapped(x, directTarget(x.binding()) + "(" + arguments(x.arguments()) + ")");
            case NominalDescriptor x -> mapped(x, reference(LanguageRuntime.TYPE_DESCRIPTOR)
                    + ".klass(" + (x.owner().contains(".") ? reference(x.owner()) : type(new Reference(x.owner()))) + ".class"
                    + (x.arguments().isEmpty() ? "" : ", " + arguments(x.arguments())) + ")");
            case RuntimeField x -> mapped(x, reference(x.owner()) + "." + x.field());
            case DeferredFloat x -> {
                var name = "$floatElement" + deferredFloats++;
                line(type(x.type()) + " " + name + " = () -> {", x.location());
                statements(x.body().statements());
                if (x.body().value() != null)
                    line("return " + expression(x.body().value()) + ";", x.location());
                line("};", x.location());
                yield name;
            }
            case RuntimeCall x -> mapped(x, reference(x.owner()) + "." + x.method() + "(" + arguments(x.arguments()) + ")");
            case PlatformAccess x -> platformAccess(x);
            case MemberCall x -> {
                var binding = librarySlot(x.binding());
                var call = "(" + expression(x.receiver()) + ")." + binding + "("
                        + arguments(x.arguments()) + ")";
                if (x.type().equals(x.storedResult())) yield mapped(x, call);
                if (numeric(x.type())) {
                    var number = publicNumericBox(x.type());
                    yield mapped(x, "((" + reference(number.binding()) + ")(" + call + "))." + publicNumericRead(x.type()) + "()");
                }
                yield mapped(x, "((" + type(x.type()) + ")(" + call + "))");
            }
            case RuntimeMemberCall x -> mapped(x, "(" + expression(x.receiver()) + ")." + x.method()
                    + "(" + arguments(x.arguments()) + ")");
            case SuperCall x -> mapped(x, type(x.owner()) + ".super." + x.binding() + "(" + arguments(x.arguments()) + ")");
            case IndirectCall x -> {
                var callee = "(" + expression(x.callable()) + ")";
                if (nativeCallableSlots != null && x.callable().type() instanceof Callable signature
                        && !UpstreamCallable.accepts(signature)) {
                    var call = callee + ".$call$(" + arguments(x.arguments()) + ")";
                    if (x.type() == Kind.BOOLEAN)
                        yield mapped(x, "((" + reference(LanguageRuntime.BOOLEAN) + ") " + call + ").booleanValue()");
                    yield mapped(x, call);
                }
                if (UpstreamCallable.accepts(x.callable().type())) {
                    var signature = (Callable) x.callable().type();
                    var operands = new ArrayList<String>();
                    for (int i = 0; i < x.arguments().size(); i++)
                        operands.add(erasedBox(signature.parameters().get(i).carrier(), expression(x.arguments().get(i))));
                    var call = callee + ".$call$(" + String.join(", ", operands) + ")";
                    yield mapped(x, erasedUnbox(signature.result().carrier(), call));
                }
                if (ReifiedIterableMembers.refinementCallback(x.callable().type())) {
                    var parameters = ((Callable) x.callable().type()).parameters();
                    var operands = new ArrayList<String>();
                    for (int i = 0; i < parameters.size(); i++) {
                        var carrier = parameters.get(i).carrier();
                        var argument = expression(x.arguments().get(i));
                        operands.add(carrier instanceof Variable ? argument : erasedBox(carrier, argument));
                    }
                    yield mapped(x, callee + ".$call$(" + String.join(", ", operands) + ")");
                }
                yield mapped(x, callee + ".$invoke(" + arguments(x.arguments()) + ")");
            }
            case ExternalStaticCall x -> reference(x.target().binaryOwner()) + "." + x.target().methodName()
                    + "(" + arguments(x.arguments()) + ")";
            case NumericCastExpr x -> {
                var source=x.operand().type(); var target=x.type(); var value=expression(x.operand());
                if (target instanceof NextResult next && next.runtimeNumeric() && next.element().equals(source)) {
                    yield mapped(x, reference(publicNumericBox(source).binding()) + ".instance(" + value + ")");
                }
                if (source instanceof NextResult next && next.runtimeNumeric() && next.element().equals(target)
                        || runtimeUnionBox(source) == target) {
                    yield mapped(x, "((" + reference(publicNumericBox(target).binding()) + ")(" + value + "))."
                            + publicNumericRead(target) + "()");
                }
                if (target instanceof OptionalValue optional && optional.runtimeBox() && source == optional.present())
                    yield mapped(x, reference(publicNumericBox(source).binding()) + ".instance(" + value + ")");
                if (source instanceof OptionalValue optional && optional.runtimeBox() && target == optional.present())
                    yield mapped(x, "(" + value + ")." + publicNumericRead(target) + "()");
                if(numeric(source) && !numeric(target)) yield mapped(x, library != null
                        ? hostScalarBox(source) + ".valueOf(" + value + ")"
                        : reference(publicNumericBox(source).binding()) + ".instance(" + value + ")");
                if(!numeric(source) && numeric(target)) yield mapped(x, library != null
                        ? "((" + hostScalarBox(target) + ")(" + value + "))." + hostScalarRead(target) + "()"
                        : "((" + reference(publicNumericBox(target).binding()) + ")(" + value + "))." + publicNumericRead(target) + "()");
                yield mapped(x,"(("+type(target)+")("+value+"))");
            }
            case CharacterCast x -> {
                var owner = reference(LanguageRuntime.CHARACTER);
                var value = expression(x.operand());
                yield mapped(x, x.type() == Kind.CHARACTER
                        ? "((" + owner + ")(" + value + ")).intValue()" : owner + ".instance(" + value + ")");
            }
            case CastExpr x -> {
                if (historicalRuntime && x.type() == Kind.BOOLEAN && x.operand().type() != Kind.BOOLEAN) {
                    readsErasedBoolean = true;
                    yield mapped(x, "$readBoolean(" + expression(x.operand()) + ")");
                }
                if (PublicAppliedTypes.map(x.type())) {
                    narrowsAppliedResult = true;
                    yield mapped(x, "Program.<" + type(x.type()) + ">$narrowApplied(" + expression(x.operand()) + ")");
                }
                yield mapped(x, "((" + type(x.type()) + ")(" + expression(x.operand()) + "))");
            }
            case PrintExpr x -> reference("java.lang.System") + ".out.println(" + expression(x.operand()) + ")";
            case RegionExpr x -> {
                statements(x.region().statements());
                yield expression(x.region().value());
            }
            case SelectExpr x -> throw new IllegalStateException("Unlowered conditional expression");
        };
    }
    private static boolean numeric(Kind k) { return k==Kind.INTEGER || k==Kind.FLOAT || k==Kind.BYTE; }
    private String hostScalarBox(Kind kind) {
        return reference(kind == Kind.INTEGER ? "java.lang.Long" : kind == Kind.FLOAT ? "java.lang.Double" : "java.lang.Byte");
    }
    private static String hostScalarRead(Kind kind) {
        return kind == Kind.INTEGER ? "longValue" : kind == Kind.FLOAT ? "doubleValue" : "byteValue";
    }
    private String tupleExpression(TupleExpr tuple) {
        var owner = type(FIXED_TUPLE);
        var prefix = "new " + reference("java.lang.Object") + "[]{" + arguments(tuple.prefix()) + "}, new boolean[]{"
                + arguments(tuple.nullable()) + "}";
        return mapped(tuple, tuple.terminal() == null ? "new " + owner + "(" + prefix + ")"
                : owner + ".pack(" + prefix + ", " + expression(tuple.terminal()) + ")");
    }
    private String arguments(List<Expr> arguments) {
        return String.join(", ", arguments.stream().map(this::expression).toList());
    }
    private String mapped(Expr e, String emitted) {
        // Multiple source operands may share a generated Java line. These are
        // source anchors, not a claim of precise runtime stack/column recovery.
        var location = e.location();
        if(location==null) return emitted;
        map.append(line).append("\t").append(location.source().replace("\t", "\\t"))
                .append("\t").append(location.line()).append("\t").append(location.column()).append("\n");
        return emitted;
    }
    private String concatenation(Expr e, List<String> parts) {
        if (concatConstantBytes(e) > MAX_CONCAT_CONSTANT_BYTES)
            return "(new " + reference("java.lang.StringBuilder") + "()" + String.join("", parts.stream().map(a -> ".append(" + a + ")").toList()) + ".toString())";
        return "(" + String.join(" + ", parts) + ")";
    }
    private static boolean isConcatenation(Expr e) {
        return e instanceof StringTemplate || e instanceof BinaryExpr && e.type() == Kind.STRING;
    }
    // Bound both folded constants and the literal text in invokedynamic recipes.
    // A nested builder fallback breaks folding and contributes no recipe constant.
    private static long concatConstantBytes(Expr e) {
        if (e instanceof StringLiteral literal)
            return literal.value().chars().map(c -> c == 0 ? 2 : c <= 127 ? 1 : c <= 2047 ? 2 : 3).asLongStream().sum();
        if (isConcatenation(e)) {
            var operands = e instanceof BinaryExpr binary ? List.of(binary.left(), binary.right()) : ((StringTemplate)e).parts();
            long bytes = 0;
            for (var operand : operands) {
                long part = concatConstantBytes(operand);
                if (!isConcatenation(operand) || part <= MAX_CONCAT_CONSTANT_BYTES) bytes += part;
            }
            return bytes;
        }
        if (e instanceof IntegerLiteral || e instanceof BooleanLiteral || e instanceof UnaryExpr || e instanceof BinaryExpr)
            return e.type() == Kind.INTEGER ? 20 : e.type() == Kind.BOOLEAN ? 5 : 0;
        return 0;
    }
    // Keep generated source readable. Escaping every literal backslash also keeps
    // following 'u' text safe from Java's earlier Unicode-escape preprocessing.
    static String quote(String value) {
        var b = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                case '\b' -> b.append("\\b");
                case '\f' -> b.append("\\f");
                default -> {
                    if (Character.isHighSurrogate(c) && i + 1 < value.length()
                            && Character.isLowSurrogate(value.charAt(i + 1))) {
                        b.append(c).append(value.charAt(++i));
                    } else if (Character.isISOControl(c) || Character.isSurrogate(c)
                            || Character.getType(c) == Character.FORMAT
                            || c == '\u2028' || c == '\u2029') {
                        // Octal avoids introducing a Java source line terminator for controls.
                        if (c < 256) b.append(String.format(Locale.ROOT, "\\%03o", (int)c));
                        else b.append(String.format(Locale.ROOT, "\\u%04x", (int)c));
                    } else b.append(c);
                }
            }
        }
        return b.append('"').toString();
    }
}
