package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedInitializationError;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedJvmLeaves;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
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
    private SourceLibrarySymbols.Linkage library;
    private Map<Reference, String> comparisonOwners = Map.of();
    private Variable extremumElement;
    private String staticTypeParameter = "Element";
    private boolean checkPlatformResult;
    private boolean publicFloatCursors;
    private boolean directReturns;
    private void line(String value, Location location) {
        if (location != null) map.append(line).append("\t").append(location.source().replace("\t", "\\t"))
                .append("\t").append(location.line()).append("\t").append(location.column()).append("\n");
        text.append(value).append("\n"); line++;
    }
    static Map<String, String> emitFinished(Expr getter) {
        return Map.of("ceylon/language/Finished.java", """
                package ceylon.language;
                public abstract sealed class Finished permits finished_ {
                    Finished() {}
                    public abstract java.lang.String getString();
                }
                """, "ceylon/language/finished_.java", """
                package ceylon.language;
                public final class finished_ extends Finished {
                    private static final finished_ INSTANCE = new finished_();
                    private finished_() {}
                    public static Finished get_() { return INSTANCE; }
                    @Override public java.lang.String getString() { return %s; }
                }
                """.formatted(new JavaEmitter().expression(getter)));
    }
    static Map<String, String> emitComparison(List<ComparisonOwner> owners) {
        return emitComparison(owners, "");
    }
    static Map<String, String> emitComparison(List<ComparisonOwner> owners, String metadata) {
        return emitComparison(owners, metadata, owners.stream().collect(java.util.stream.Collectors.toMap(
                ComparisonOwner::name, owner -> "ceylon/language/" + owner.name() + ".java")));
    }

    static Map<String, String> emitComparison(List<ComparisonOwner> owners, String metadata, Map<String, String> paths) {
        var names = new LinkedHashMap<Reference, String>();
        for (var owner : owners) names.put(owner.object().type(), "ceylon.language." + owner.name());
        var cases = owners.stream().filter(owner -> owner.object().hasSingletonHolder())
                .map(ComparisonOwner::name).toList();
        var generated = new TreeMap<String, String>();
        for (var owner : owners) {
            var emitter = new JavaEmitter();
            emitter.comparisonOwners = names;
            emitter.line("package ceylon.language;", null);
            if (owner.object().abstractClass()) metadata.lines().forEach(line -> emitter.line(line, null));
            emitter.comparisonOwner(owner, cases);
            generated.put(Objects.requireNonNull(paths.get(owner.name()), owner.name()), emitter.output().source());
        }
        return generated;
    }
    private void comparisonOwner(ComparisonOwner owner, List<String> cases) {
        var object = owner.object();
        var name = owner.name();
        var header = object.abstractClass()
                ? "public abstract sealed class " + name + " permits " + String.join(", ", cases)
                : "public final class " + name + " extends " + type(object.superclass());
        line(header + " {", object.location());
        emitCondition();
        objectConstructor(object, name, object.hasSingletonHolder() ? "private " : "",
                object.parameters().stream().map(p -> type(p.type()) + " " + p.binding()).toList());
        for (var state : object.state())
            functionBody(state.getter(), "public " + type(state.getter().result()) + " getString()", false);
        for (var member : object.members())
            functionBody(member, "public " + type(member.result()) + " getReversed()", false);
        if (object.hasSingletonHolder()) {
            line("public static " + name + " get_() { return $holder.$value; }", object.location());
            line("private static final class $holder {", null);
            line("private static final " + name + " $value = new " + name + "();", object.location());
            line("}", null);
        }
        line("}", null);
    }
    static String emitComparable(ObjectType comparable) {
        var emitter = new JavaEmitter();
        emitter.line("package ceylon.language;", null);
        emitter.line("public interface Comparable {", comparable.location());
        emitter.emitCondition();
        for (var member : comparable.members()) emitter.function(member, false, true);
        emitter.line("}", null);
        return emitter.output().source();
    }
    static Map<String, String> emitGenericComparable(ObjectType comparable, String other) {
        return emitGenericComparable(comparable, other, "");
    }
    static Map<String, String> emitGenericComparable(ObjectType comparable, String other, String metadata) {
        return emitGenericComparable(comparable, other, metadata, "ceylon/language/Comparable.java", "ceylon/language/Comparable$impl.java");
    }

    static Map<String, String> emitGenericComparable(ObjectType comparable, String other, String metadata, String source, String companionSource) {
        var declaration = "<" + other + " extends java.lang.Object & Comparable<" + other + ">>";
        var application = "<" + other + ">";
        var emitter = new JavaEmitter();
        emitter.line("package ceylon.language;", null);
        metadata.lines().forEach(line -> emitter.line(line, null));
        emitter.line("public interface Comparable" + declaration + " {", comparable.location());
        emitter.line("default Comparable$impl" + application + " $ceylon$language$Comparable$impl() {"
                + " return new Comparable$impl<>(this); }", null);
        var companion = new JavaEmitter();
        companion.instance = "this.$owner";
        companion.line("package ceylon.language;", null);
        companion.line("public final class Comparable$impl" + declaration + " {", comparable.location());
        companion.line("private final Comparable" + application + " $owner;", null);
        companion.line("public Comparable$impl(Comparable" + application + " owner) { this.$owner = owner; }", null);
        companion.emitCondition();
        for (var member : comparable.members()) {
            var parameter = member.parameters().getFirst().binding();
            var signature = emitter.type(member.result()) + " " + member.binding() + "(" + other + " " + parameter + ")";
            if (member.bodyKind() == BodyKind.ABSTRACT) emitter.line(signature + ";", member.location());
            else {
                emitter.line("default " + signature + " { return $ceylon$language$Comparable$impl()."
                        + member.binding() + "(" + parameter + "); }", member.location());
                companion.functionBody(member, "public " + signature, false);
            }
        }
        emitter.line("}", null);
        companion.line("}", null);
        return Map.of(source, emitter.output().source(), companionSource, companion.output().source());
    }
    static Map<String, String> emitNumber(ObjectType number,
            org.eclipse.ceylon.model.typechecker.model.Interface model) {
        return emitNumericInterface(number, model, null, false, null);
    }
    static Map<String, String> emitCheckedNumericInterface(ObjectType lowered,
            org.eclipse.ceylon.model.typechecker.model.Interface model, Expr defaultBit, CheckedRuntimeAllocation allocation) {
        return emitNumericInterface(lowered, model, defaultBit, true, allocation);
    }

    private static Map<String, String> emitNumericInterface(ObjectType lowered,
            org.eclipse.ceylon.model.typechecker.model.Interface model, Expr defaultBit, boolean checkedMetadata,
            CheckedRuntimeAllocation allocation) {
        var name = model.getName();
        var bounds = NumberRuntimeProduct.parameters(model);
        var parameters = model.getTypeParameters().stream().map(p -> p.getName()).toList();
        var application = "<" + String.join(", ", parameters) + ">";
        var applied = name + application;
        var support = allocation == null ? null : allocation.companionSlots(model);
        var accessor = support == null ? "$ceylon$language$" + name + "$impl" : support.accessor().member();
        var companionType = support == null ? name + "$impl" : support.simpleName();
        var hasCompanion = defaultBit != null || lowered.members().stream().anyMatch(m -> m.bodyKind() != BodyKind.ABSTRACT);
        if (allocation != null && hasCompanion != (support != null))
            throw new IllegalStateException("Checked companion allocation disagrees with the body of " + model.getQualifiedNameString());
        var emitter = new JavaEmitter();
        var companion = new JavaEmitter();
        var header = NumberRuntimeProduct.header(model);
        int newline = header.indexOf('\n');
        emitter.line(header.substring(0, newline), null);
        if (checkedMetadata) CheckedEmissionRuntimeProduct.checkedTypeMetadata(model).lines().forEach(line -> emitter.line(line, null));
        emitter.line(header.substring(newline + 1) + " {", lowered.location());
        if (hasCompanion) {
            emitter.line("default " + companionType + application + " " + accessor + "() { return new "
                    + companionType + "<>(this); }", null);
            companion.instance = "this.$owner";
            companion.line("package ceylon.language;", null);
            companion.line("public final class " + companionType + bounds + " {", lowered.location());
            companion.line("private final " + applied + " $owner;", null);
            companion.line("public " + companionType + "(" + applied + " owner) { this.$owner = owner; }", null);
            companion.emitCondition();
        }
        var regions = new ExpressionRegions();
        for (var loweredMember : lowered.members()) {
            var member = model.getMembers().stream().filter(candidate -> candidate instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed
                    && LinkedNumericProtocols.javaName(typed).equals(loweredMember.binding())).findFirst().orElse(null);
            if (member == null && loweredMember.binding().equals("getString") && name.equals("Integral")) {
                emitter.line("java.lang.String getString();", loweredMember.location());
                continue;
            }
            var checked = (org.eclipse.ceylon.model.typechecker.model.TypedDeclaration) Objects.requireNonNull(member, loweredMember.binding());
            var arguments = loweredMember.parameters().stream().map(Parameter::binding).toList();
            var signature = NumberRuntimeProduct.signature(checked, arguments, checkedMetadata);
            if (loweredMember.bodyKind() == BodyKind.ABSTRACT) emitter.line(signature + ";", loweredMember.location());
            else {
                emitter.line("default " + signature + " { return " + accessor + "()." + loweredMember.binding()
                        + "(" + String.join(", ", arguments) + "); }", loweredMember.location());
                companion.genericReturn = checked.getType().getDeclaration()
                        instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter type ? type.getName() : null;
                companion.functionBody(regions.function(loweredMember), "public " + signature, false);
            }
            if (defaultBit != null && checked.getName().equals("set")) {
                var index = arguments.getFirst();
                var setter = (org.eclipse.ceylon.model.typechecker.model.Function) checked;
                var bit = setter.getFirstParameterList().getParameters().getLast().getModel();
                var slots = Objects.requireNonNull(allocation).defaultArgument(bit);
                var supplier = slots.supplier().member();
                var forwarder = slots.forwarder().member();
                var overload = slots.overload().member();
                emitter.line("default boolean " + forwarder + "(long " + index + ") { return "
                        + accessor + "()." + supplier + "(" + index + "); }", loweredMember.location());
                emitter.line("default " + parameters.getFirst() + " " + overload + "(long " + index
                        + ") { return " + allocation.member(setter).member() + "(" + index + ", " + forwarder + "(" + index + ")); }",
                        loweredMember.location());
                companion.line("public boolean " + supplier + "(long " + index + ") { return "
                        + companion.expression(defaultBit) + "; }", defaultBit.location());
            }
        }
        emitter.line("}", null);
        var sources = new TreeMap<String, String>();
        sources.put(allocation == null ? "ceylon/language/" + name + ".java" : allocation.source(model), emitter.output().source());
        if (hasCompanion) {
            companion.line("}", null);
            sources.put(allocation == null ? "ceylon/language/" + companionType + ".java" : allocation.companionSource(model),
                    companion.output().source());
        }
        return sources;
    }

    static String emitExtremum(String name, Function function) { return emitExtremum(name, function, false); }
    static String emitExtremum(String name, Function function, boolean recursiveBound) {
        return emitBoundedBinaryHolder(name, LanguageRuntime.COMPARABLE, "Element", function, recursiveBound);
    }

    static String emitCheckedNumericHolder(String name, String bound, String parameter, Function function) {
        return emitBoundedBinaryHolder(name, bound, parameter, function, true);
    }

    private static String emitBoundedBinaryHolder(String name, String bound, String typeParameter, Function function,
            boolean recursiveBound) {
        var emitter = new JavaEmitter();
        emitter.extremumElement = (Variable) function.result();
        emitter.staticTypeParameter = typeParameter;
        emitter.line("package ceylon.language;", null);
        emitter.line("public final class " + name + "_ {", function.location());
        emitter.line("private " + name + "_() {}", null);
        emitter.emitCondition();
        var parameters = String.join(", ", function.parameters().stream()
                .map(parameter -> emitter.type(parameter.type()) + " " + parameter.binding()).toList());
        emitter.functionBody(function, "public static <" + typeParameter + " extends " + bound
                + (recursiveBound ? "<" + typeParameter + ">" : "") + "> " + typeParameter + " "
                + name + "(" + parameters + ")", false);
        emitter.line("}", null);
        return emitter.output().source();
    }

    static String emitCheckedDefault(Function function, String signature) {
        var emitter = new JavaEmitter();
        emitter.directReturns = true;
        emitter.functionBody(function, signature, false);
        return emitter.output().source();
    }

    record IterableComprehension(String instanceMethod, String staticMethod, String classes) {}

    static IterableComprehension emitIterableComprehension(Tree.MethodDeclaration syntax, String viewName,
            String staticEntry, boolean receiverAbsence) {
        var checked = CheckedPredicateBody.lowerProjection(syntax);
        var emitter = new JavaEmitter();
        var result = checked.result();
        var absent = checked.absent();
        var callbacks = checked.callbacks();
        var parameters = callbacks.stream().map(callback -> projectionCallback(callback, null, null)).toList();
        var names = String.join(", ", callbacks.stream().map(Parameter::binding).toList());
        var arguments = names.isEmpty() ? "" : ", " + names;
        var mapped = viewName + "<>(";
        var publicParameters = String.join(", ", parameters);
        var method = """
                    default <%s> Iterable<%s, %s> %s(TypeDescriptor resultType%s) {
                        return %s;
                    }
                """.formatted(result, result, absent, syntax.getDeclarationModel().getName(),
                publicParameters.isEmpty() ? "" : ", " + publicParameters,
                staticEntry == null ? "new " + mapped + "this, resultType" + arguments + ")"
                        : staticEntry + "(this, resultType" + arguments + ")");
        var helper = staticEntry == null ? "" : """

                    static <%s,%s,%s> Iterable<%s,%s> %s(Iterable<%s,%s> receiver, TypeDescriptor resultType%s) {
                        return new %sreceiver, resultType%s);
                    }
                """.formatted(checked.element(), absent, result, result, absent, staticEntry, checked.element(), absent,
                publicParameters.isEmpty() ? "" : ", " + publicParameters, mapped, arguments);
        var fields = String.join("", callbacks.stream().map(callback ->
                "private final " + projectionCallback(callback, result, "R") + ";\n").toList());
        var assignments = String.join("", callbacks.stream().map(callback ->
                "this." + callback.binding() + " = " + callback.binding() + ";\n").toList());
        var captures = String.join(", ", callbacks.stream().map(callback -> projectionCallback(callback, result, "R")).toList());
        var descriptorBody = receiverAbsence
                ? "        return TypeDescriptor.klass(Iterable.class, resultType, $mappedAbsentType$());"
                : """
                        // The admitted receivers inheriting the default have checked Absent=Null.
                        return TypeDescriptor.klass(Iterable.class, resultType, TypeDescriptor.klass(Null.class));"""
                        .indent(8).stripTrailing();
        var absenceAccessor = receiverAbsence ? """
                    public TypeDescriptor $mappedAbsentType$() {
                        return source.$mappedAbsentType$();
                    }

                """ : "";
        var classes = """
                final class %1$s<R, A> implements Iterable<R, A>, ReifiedType {
                    private final Iterable<?, A> source;
                    private final TypeDescriptor resultType;
                %2$s

                    %1$s(Iterable<?, A> source, TypeDescriptor resultType%3$s) {
                        this.source = source;
                        this.resultType = resultType;
                %4$s    }

                    public TypeDescriptor $getType$() {
                %12$s
                    }

                %13$s    public Iterator<R> iterator() {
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
                emitter.expression(checked.yielded()), descriptorBody, absenceAccessor);
        return new IterableComprehension(method, helper, classes);
    }

    private static String projectionCallback(Parameter callback, String declaredResult, String physicalResult) {
        var result = ((Reference) ((Reference) callback.type()).arguments().getFirst()).binding();
        var argument = declaredResult == null ? " extends " + result
                : declaredResult.equals(result) ? " extends " + physicalResult : "";
        return "Callable<?" + argument + "> " + callback.binding();
    }

    static String emitProjectionSpecifier(Tree.MethodDeclaration syntax, Declaration captured, boolean publicIterable) {
        var emitter = new JavaEmitter();
        var expression = emitter.expression(CheckedPredicateBody.lowerProjectionSpecifier(syntax, captured));
        var model = syntax.getDeclarationModel();
        var result = model.getTypeParameters().getFirst().getName();
        var callback = CheckedPredicateBody.projectionBinding(model.getFirstParameterList().getParameters().getFirst().getName(), 0);
        var iterable = model.getType().getSupertype(model.getUnit().getIterableDeclaration());
        boolean erased = iterable.getTypeArgumentList().getFirst().isNothing();
        if (erased && !publicIterable) throw new IllegalStateException("Missing public Iterable refinement slot");
        var absent = iterable.getTypeArgumentList().getLast().getDeclaration().getName();
        if (erased) return """
                    @Override
                    @SuppressWarnings("unchecked")
                    default <%1$s> Iterable<%1$s, %5$s> %2$s(
                            org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor resultType,
                            Callable<? extends %1$s> %3$s) {
                        // Empty has no elements, which makes the Ceylon Nothing view valid for every Result.
                        return (Iterable<%1$s, %5$s>) (Iterable<?, %5$s>) %4$s;
                    }
                """.formatted(result, model.getName(), callback, expression, absent);
        return """

                    public <%1$s> %2$s<%1$s> %3$s(TypeDescriptor resultType, Callable<? extends %1$s> %4$s) {
                        return %5$s;
                    }
                """.formatted(result, model.getType().getDeclaration().getName(), model.getName(), callback, expression);
    }

    static String emitCheckedProducer(CheckedPredicateBody.ObjectBody producer) {
        var emitter = new JavaEmitter();
        emitter.directReturns = true;
        var name = producer.name().substring(producer.name().lastIndexOf('.') + 1);
        var base = producer.generalView()
                ? producer.cursor() ? "ceylon.language.impl.BaseIterator<java.lang.Object>" : "ceylon.language.impl.BaseIterable<java.lang.Object,Null>"
                : producer.cursor() ? "ceylon.language.impl.BaseIterator<Element>" : "ceylon.language.impl.BaseIterable<Element,Null>";
        var at = producer.methods().getFirst().body().location();
        var renderType = producer.generalView() ? "$viewType" : "$elementType";
        emitter.line("final class " + name + "<Element> extends " + base + " {", at);
        emitter.emitCondition();
        if (!producer.cursor()) emitter.line("private final TypeDescriptor " + renderType + ";", at);
        for (var capture : producer.captures())
            emitter.line("private final " + emitter.checkedParameter(capture) + ";", at);
        for (var field : producer.fields())
            emitter.line("private " + emitter.checkedParameter(field.binding())
                    + (producer.generalView() ? "" : " = " + emitter.expression(field.initial())) + ";", at);
        var parameters = producer.captures().stream().map(emitter::checkedParameter).toList();
        var absence = producer.generalView() && !producer.cursor() ? ", TypeDescriptor $absent" : "";
        emitter.line(name + "(TypeDescriptor $descriptor" + absence
                + (parameters.isEmpty() ? "" : ", " + String.join(", ", parameters)) + ") {", at);
        emitter.line(producer.cursor() ? "super($descriptor);" : producer.generalView()
                ? "super($descriptor, $absent);" : "super($descriptor, Null.$TypeDescriptor$);", at);
        if (!producer.cursor()) emitter.line("this." + renderType + " = $descriptor;", at);
        for (var capture : producer.captures())
            emitter.line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        if (producer.generalView()) for (var field : producer.fields())
            emitter.line("this." + field.binding().binding() + " = " + emitter.expression(field.initial()) + ";", at);
        emitter.line("}", at);
        if (!producer.cursor() && producer.methods().stream().noneMatch(method -> method.body().binding().equals("toString")))
            emitter.line("@Override public java.lang.String toString() { return Iterable.$predicateString$(" + renderType + ", this); }", at);
        var regions = new ExpressionRegions();
        for (var method : producer.methods()) {
            var function = regions.function(method.body());
            emitter.functionBody(function, "@Override public " + emitter.type(function.result()) + " " + function.binding() + "()", false);
        }
        emitter.line("}", at);
        return emitter.output().source();
    }

    static String emitCheckedStandaloneCallback(Closure closure) {
        var emitter = new JavaEmitter();
        emitter.directReturns = true;
        emitter.summaryClosure(closure, true);
        return emitter.output().source();
    }

    static String emitCheckedHolder(String pkg, String owner, Function function) {
        var emitter = new JavaEmitter();
        emitter.line("package " + pkg + ";", null);
        emitter.line("public final class " + owner + " {", function.location());
        emitter.line("private " + owner + "() {}", null);
        emitter.emitCondition();
        var parameters = function.parameters().stream().map(emitter::checkedParameter).toList();
        var signature = "public static " + emitter.type(function.result()) + " " + function.binding()
                + "(" + String.join(", ", parameters) + ")";
        emitter.functionBody(function, signature, false);
        emitter.line("}", null);
        return emitter.output().source();
    }

    record CheckedStaticMethod(Function function, boolean shared) {}
    record CheckedStaticField(String name, Kind type, Expr initializer) {}

    static String emitCheckedHolder(String pkg, String owner, boolean shared, List<CheckedStaticMethod> methods,
                                    List<CheckedStaticField> fields) {
        var emitter = new JavaEmitter();
        // Let javac verify both completion and definite assignment for checked holder bodies.
        emitter.directReturns = true;
        emitter.line("package " + pkg + ";", null);
        emitter.line((shared ? "public " : "") + "final class " + owner + " {", null);
        emitter.line("private " + owner + "() {}", null);
        emitter.emitCondition();
        for (var field : fields)
            emitter.line("static final " + emitter.type(field.type()) + " " + field.name() + " = "
                    + emitter.expression(field.initializer()) + ";", field.initializer().location());
        for (var method : methods) {
            var function = method.function();
            var signature = (method.shared() ? "public " : "") + "static " + emitter.type(function.result()) + " "
                    + function.binding() + "(" + String.join(", ",
                            function.parameters().stream().map(emitter::checkedParameter).toList()) + ")";
            emitter.functionBody(function, signature, false);
        }
        emitter.line("}", null);
        return emitter.output().source();
    }

    private String checkedParameter(Parameter parameter) {
        var carrier = type(parameter.type());
        if (parameter.type() instanceof Reference applied && !applied.arguments().isEmpty()) {
            var arguments = applied.arguments().stream().map(argument -> "? extends " + type(argument)).toList();
            carrier += "<" + String.join(", ", arguments) + ">";
        }
        return carrier + " " + parameter.binding();
    }
    static Output emitJvmLeaf(VerifiedJvmLeaves.Body body) {
        var emitter = new JavaEmitter();
        var leaf = body.leaf();
        var owner = leaf.owner().substring("ceylon.language.".length());
        var target = body.platform().owner() + "." + body.platform().name();
        emitter.line("package ceylon.language;", null);
        emitter.line("public final class " + owner + " {",
                new Location(leaf.source(), body.implementation().getIdentifier().getToken().getLine(),
                        body.implementation().getIdentifier().getToken().getCharPositionInLine() + 1));
        emitter.line("    private " + owner + "() {}", null);
        if (leaf == VerifiedJvmLeaves.Leaf.IDENTITY_HASH) {
            var argument = body.argument().getIdentifier().getText();
            emitter.line("    public static long " + leaf.member() + "(java.lang.Object " + argument + ") {", null);
            target = "(long) " + target + "(" + argument + ")";
        } else {
            emitter.line("    public static double " + leaf.member() + "() {", null);
        }
        var token = body.member().getIdentifier().getToken();
        emitter.line("        return " + target + ";",
                new Location(leaf.source(), token.getLine(), token.getCharPositionInLine() + 1));
        emitter.line("    }", null);
        emitter.line("}", null);
        return emitter.output();
    }
    static String emitIterator(org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit iterator) {
        var model = iterator.declaration();
        return "package ceylon.language;\npublic interface " + model.getName() + "<"
                + model.getTypeParameters().getFirst().getName() + "> {\n"
                + "    java.lang.Object " + iterator.owners().getLast().getDeclarationModel().getName() + "();\n}\n";
    }
    static Output emitInitializationError(VerifiedInitializationError error) {
        var emitter = new JavaEmitter();
        emitter.line("/* Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others", null);
        emitter.line(" * SPDX-License-Identifier: Apache-2.0 */", null);
        emitter.line("package ceylon.language;", null);
        emitter.line("public class InitializationError extends " + emitter.reference(LanguageRuntime.ASSERTION_ERROR) + " {", null);
        emitter.line("    public InitializationError(" + emitter.reference("java.lang.String") + " description) {", null);
        emitter.line("        super(description);", new Location(VerifiedInitializationError.SOURCE,
                error.delegationLine(), error.delegationColumn()));
        emitter.line("    }", null);
        emitter.line("}", null);
        return emitter.output();
    }
    static Map<String, Output> emitLibrary(Application app, SourceLibrarySymbols.Linkage library) {
        var output = new TreeMap<String, Output>();
        var cells = new TreeSet<String>();
        for (var object : app.objects()) {
            var owner = Objects.requireNonNull(library.objects().get(object.type()));
            var emitter = libraryEmitter(library, owner.packageName());
            var closures = app.closures().stream().filter(closure -> object.type().equals(closure.libraryOwner())).toList();
            var enumerations = app.listedProducers().stream().filter(producer -> producer.nativeListing() != null
                    && object.type().equals(producer.nativeListing().libraryOwner())).toList();
            emitter.libraryObject(object, owner, closures, enumerations);
            output.put(owner.binaryName(), emitter.output());
            if (object.singleton() instanceof FirstAccessObject) cells.add(owner.packageName());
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
            List<ListedProducer> enumerations) {
        boolean iface = owner.shape() == SourceLibrarySymbols.Shape.INTERFACE;
        var declaration = SourceLibrarySymbols.applied(owner.name(), owner.variables().stream()
                .map(SourceLibrarySymbols.TypeVariable::name).toList());
        var parents = owner.parents().isEmpty() ? "" : " implements "
                + String.join(", ", owner.parents().stream().map(this::logicalType).toList());
        boolean floatList = owner.parents().stream().anyMatch(parent -> parent.logical().equals("List<Float>"));
        if (floatList) parents += ", " + linkedIterableType(LinkedIterable.FLOAT, false);
        line(visibility(owner.shared()) + (iface ? "interface " : "final class ") + declaration + parents + " {",
                object.location());
        emitCondition();
        if (!iface) {
            var absence = library.iterableAbsence().get(object.type());
            if (absence != null) emitIterableAbsence(object, absence);
            if (owner.parents().stream().anyMatch(parent -> parent.logical().equals("Iterable<Float,Nothing>")))
                emitNonemptyMapAbsence(object);
            if (floatList) {
                var slots = object.members().stream().map(member -> library.implementations().get(member.implementation()).javaName()).toList();
                if (!slots.contains("getSize")) {
                    line("public long getSize() {", object.location());
                    line("var lastIndex = getLastIndex();", null);
                    line("return 1 + (lastIndex == null ? -1 : lastIndex.longValue());", null);
                    line("}", null);
                }
                if (!slots.contains("getRest")) {
                    line("public " + reference(LanguageRuntime.LIST) + "<? extends " + reference(LanguageRuntime.FLOAT) + "> getRest() {", object.location());
                    line("return new " + reference(ListPrefixRuntimeProduct.OWNER) + "<>(" + reference(LanguageRuntime.FLOAT)
                            + ".$TypeDescriptor$, this).getRest();", null);
                    line("}", null);
                }
            }
            boolean singleton = object.singleton() instanceof FirstAccessObject;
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
        }
        for (var member : object.members()) libraryMember(member, iface);
        for (var closure : closures) nativeClosure(closure);
        for (var producer : enumerations) listedProducer(producer);
        if (checkPlatformResult) {
            line("private static <T> T $checkPlatformResult(T result) {", null);
            line("if (result == null) throw new " + reference(LanguageRuntime.ASSERTION_ERROR)
                    + "(\"null value returned from native call not assignable to Object\");", null);
            line("return result;", null);
            line("}", null);
        }
        line("}", null);
    }
    private void nativeClosure(Closure closure) {
        if (LinkedArgumentSequences.registered(closure.signature()) || LinkedSummary.callback(closure.signature()) || LinkedIterableLoops.callback(closure.signature())
                || LinkedIterableNested.callback(closure.signature()) || LinkedIterableAccumulators.callback(closure.signature())) {
            summaryClosure(closure);
            return;
        }
        if (LinkedCallable.binary(closure.signature())) {
            binaryClosure(closure);
            return;
        }
        var at = closure.location();
        var integer = reference(LanguageRuntime.INTEGER);
        var typeDescriptor = reference(LanguageRuntime.TYPE_DESCRIPTOR);
        var element = descriptor(LanguageRuntime.INTEGER);
        var nullableElement = typeDescriptor + ".union(" + element + ", " + descriptor(LanguageRuntime.NULL_CLASS) + ")";
        boolean optional = LinkedCallable.optionalInput(closure.signature());
        boolean optionalResult = LinkedCallable.optionalResult(closure.signature());
        var input = optional ? nullableElement : element;
        var result = optionalResult ? nullableElement : element;
        var tuple = descriptor(LanguageRuntime.TUPLE, input, input, descriptor(LanguageRuntime.EMPTY));
        line("private static final class " + closure.binding() + " extends "
                + reference(LanguageRuntime.ABSTRACT_CALLABLE) + "<" + integer + "> {", at);
        for (var capture : closure.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line("private " + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        line("super(" + result + ", " + tuple + ", \"" + LinkedCallable.logical(closure.signature()) + "\", (short)-1);", at);
        for (var capture : closure.captures())
            line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        line("@Override public " + integer + " $call$(" + reference("java.lang.Object") + " argument) {", at);
        var cast = "((" + integer + ")argument)";
        var unboxed = cast + ".longValue()";
        var operand = optional ? library != null ? cast
                : "argument == null ? null : new " + boxName(Kind.INTEGER) + "(" + unboxed + ")" : unboxed;
        var invocation = "$invoke(" + operand + ")";
        line("return " + (optionalResult ? invocation : integer + ".instance(" + invocation + ")") + ";", at);
        line("}", null);
        instance = closure.ownerCapture() ? "this.$owner" : "this";
        var parameter = closure.body().parameters().getFirst();
        functionBody(closure.body(), "private " + (optionalResult ? integer : "long") + " $invoke("
                + type(parameter.type()) + " " + parameter.binding() + ")", false);
        instance = "this";
        line("}", null);
    }

    private void summaryClosure(Closure closure) {
        summaryClosure(closure, false);
    }

    private void summaryClosure(Closure closure, boolean standalone) {
        var at = closure.location();
        var signature = closure.signature();
        var result = signature.result().carrier();
        boolean fixed = LinkedArgumentSequences.registered(signature);
        var resultBox = reference(fixed ? LinkedArgumentSequences.box(result)
                : LinkedIterableNested.callback(signature) ? LanguageRuntime.ITERABLE : LinkedSummary.box(result));
        var inputs = closure.body().parameters();
        var arguments = fixed ? expression(closure.nativeArgumentsDescriptor()) : summaryArguments(inputs);
        line((standalone ? "final class " : "private static final class ") + closure.binding() + " extends "
                + reference(LanguageRuntime.ABSTRACT_CALLABLE) + "<" + resultBox + "> {", at);
        for (var capture : closure.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line((standalone ? "" : "private ") + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        var nativeResult = closure.nativeResultDescriptor();
        var resultDescriptor = nativeResult == null ? summaryDescriptor(result) : expression(nativeResult);
        var logical = fixed ? "Fixed argument sequence callable"
                : nativeResult == null ? LinkedSummary.logical(signature) : "Iterable collecting callback";
        int index = LinkedArgumentSequences.variadic(signature) ? inputs.size() - 1 : -1;
        line("super(" + resultDescriptor + ", " + arguments + ", \"" + logical + "\", (short)" + index + ");", at);
        for (var capture : closure.captures()) line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        if (index >= 0) variadicClosureBridges(closure, index, resultBox);
        else {
            var formals = new ArrayList<String>();
            var operands = new ArrayList<String>();
            boolean variadicSlot = fixed && inputs.size() > 3;
            for (int i = 0; i < inputs.size(); i++) {
                var name = variadicSlot ? "arguments[" + i + "]" : "argument" + i;
                if (!variadicSlot) formals.add(reference("java.lang.Object") + " " + name);
                operands.add(fixed ? argumentSequenceUnbox(inputs.get(i).type(), name) : summaryUnbox(inputs.get(i).type(), name));
            }
            if (variadicSlot) formals.add(reference("java.lang.Object") + "... arguments");
            line("@Override public " + resultBox + " $call$(" + String.join(", ", formals) + ") {", at);
            if (variadicSlot) line("if (arguments.length != " + inputs.size() + ") throw new UnsupportedOperationException();", at);
            if (result == Kind.VOID) {
                line("$invoke(" + String.join(", ", operands) + ");", at);
                line("return null;", at);
            } else {
                line("var result = $invoke(" + String.join(", ", operands) + ");", at);
                line("return " + (fixed ? argumentSequenceBox(result, "result")
                        : nativeResult == null ? summaryBox(result, "result") : "result") + ";", at);
            }
            line("}", null);
        }
        instance = closure.ownerCapture() ? "this.$owner" : "this";
        functionBody(closure.body(), "private " + type(result) + " $invoke(" + String.join(", ", inputs.stream()
                .map(input -> type(input.type()) + " " + input.binding()).toList()) + ")", false);
        instance = "this";
        line("}", null);
    }

    private void variadicClosureBridges(Closure closure, int index, String resultBox) {
        var at = closure.location();
        var inputs = closure.body().parameters();
        var signature = closure.signature();
        var object = reference("java.lang.Object");
        var sequential = reference(LanguageRuntime.SEQUENTIAL);
        var empty = reference(LanguageRuntime.EMPTY_SINGLETON) + ".get_()";
        var tuple = reference(LanguageRuntime.TUPLE);
        var element = expression(closure.nativeTailElementDescriptor());
        var formals = new ArrayList<String>();
        var operands = new ArrayList<String>();
        for (int i = 0; i < index; i++) {
            formals.add(object + " argument" + i);
            var operand = index < 4 ? "argument" + i : "arguments[" + i + "]";
            operands.add(argumentSequenceUnbox(inputs.get(i).type(), operand));
        }
        formals.add(sequential + "<?> tail");
        line("@Override public " + resultBox + " $callvariadic$("
                + (index < 4 ? String.join(", ", formals) : object + "... arguments") + ") {", at);
        if (index >= 4) {
            line("if (arguments.length != " + (index + 1) + ") throw new UnsupportedOperationException();", at);
            line("var tail = (" + sequential + "<?>) arguments[" + index + "];", at);
        }
        operands.add(LinkedArgumentSequences.nonempty(signature) ? "(" + reference(LanguageRuntime.SEQUENCE) + ") tail" : "tail");
        line("var result = $invoke(" + String.join(", ", operands) + ");", at);
        line("return " + argumentSequenceBox(signature.result().carrier(), "result") + ";", at);
        line("}", null);

        int required = LinkedArgumentSequences.nonempty(signature) ? index + 1 : index;
        for (int arity = required; arity <= 3; arity++) {
            var supplied = java.util.stream.IntStream.range(0, arity).mapToObj(i -> "argument" + i).toList();
            var items = supplied.subList(index, arity);
            var tail = items.isEmpty() ? empty : tuple + ".instance(" + element + ", new " + object + "[]{"
                    + String.join(", ", items) + "}, " + empty + ")";
            var call = new ArrayList<>(supplied.subList(0, index));
            call.add(tail);
            line("@Override public " + resultBox + " $call$("
                    + String.join(", ", supplied.stream().map(name -> object + " " + name).toList())
                    + ") { return $callvariadic$(" + String.join(", ", call) + "); }", at);
        }
        line("@Override public " + resultBox + " $call$(" + object + "... arguments) {", at);
        line("if (arguments.length < " + required + ") throw new UnsupportedOperationException();", at);
        line("var tail = arguments.length == " + index + " ? " + empty + " : " + tuple + ".instance("
                + element + ", java.util.Arrays.copyOfRange(arguments, " + index + ", arguments.length), " + empty + ");", at);
        if (index >= 4) {
            line("var packed = java.util.Arrays.copyOf(arguments, " + (index + 1) + ");", at);
            line("packed[" + index + "] = tail;", at);
            line("return $callvariadic$(packed);", at);
        } else {
            var prefix = java.util.stream.IntStream.range(0, index).mapToObj(i -> "arguments[" + i + "]")
                    .collect(java.util.stream.Collectors.joining(", "));
            line("return $callvariadic$(" + (prefix.isEmpty() ? "" : prefix + ", ") + "tail);", at);
        }
        line("}", null);
    }

    private String summaryArguments(List<Parameter> inputs) {
        var types = inputs.stream().map(input -> summaryDescriptor(input.type())).toList();
        var empty = descriptor(LanguageRuntime.EMPTY);
        var first = types.getFirst();
        var tail = types.size() == 1 ? empty : descriptor(LanguageRuntime.TUPLE, types.getLast(), types.getLast(), empty);
        var elements = types.size() == 1 ? first : reference(LanguageRuntime.TYPE_DESCRIPTOR)
                + ".union(" + first + "," + types.getLast() + ")";
        return descriptor(LanguageRuntime.TUPLE, elements, first, tail);
    }

    private String argumentSequenceUnbox(Kind kind, String value) {
        if (kind == Kind.BOOLEAN) return "((" + reference(LanguageRuntime.BOOLEAN) + ")(" + value + ")).booleanValue()";
        if (LinkedArgumentSequences.SEQUENCE.equals(kind)) return "(" + type(kind) + ")(" + value + ")";
        if (kind == Kind.NULL) return value;
        return summaryUnbox(kind, value);
    }

    private String argumentSequenceBox(Kind kind, String value) {
        return kind == Kind.NULL || LinkedArgumentSequences.SEQUENCE.equals(kind) ? value : summaryBox(kind, value);
    }

    private String summaryDescriptor(Kind kind) {
        var owner = descriptor(LinkedSummary.box(kind));
        if (kind == Kind.VOID || kind == Kind.ERASED) return descriptor(LanguageRuntime.ANYTHING);
        if (kind instanceof UnionValue union) return reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".union("
                + descriptor(LanguageRuntime.STRING) + "," + descriptor(LanguageRuntime.INTEGER)
                + (union.nullable() ? "," + descriptor(LanguageRuntime.NULL_CLASS) : "") + ")";
        return LinkedSummary.nullable(kind) ? reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".union(" + owner + ", "
                + descriptor(LanguageRuntime.NULL_CLASS) + ")" : owner;
    }

    private String summaryUnbox(Kind kind, String value) {
        if (kind instanceof UnionValue)
            return value + " instanceof " + reference(LanguageRuntime.STRING) + " text ? text.toString() : " + value;
        var cast = "((" + reference(LinkedSummary.box(kind)) + ")(" + value + "))";
        if (kind == Kind.INTEGER) return cast + ".longValue()";
        if (kind == Kind.CHARACTER) return cast + ".intValue()";
        if (kind == Kind.STRING) return cast + ".toString()";
        if (kind == Kind.NULLABLE_STRING) return value + " == null ? null : " + cast + ".toString()";
        if (kind instanceof OptionalValue optional && optional.present() == Kind.INTEGER
                && !optional.runtimeBox() && !sharedIntegerBox(optional.present()))
            return value + " == null ? null : new " + boxName(Kind.INTEGER) + "(" + cast + ".longValue())";
        return cast;
    }

    private String summaryBox(Kind kind, String value) {
        var owner = reference(LinkedSummary.box(kind));
        if (kind == Kind.INTEGER || kind == Kind.CHARACTER || kind == Kind.STRING || kind == Kind.BOOLEAN)
            return owner + ".instance(" + value + ")";
        if (kind == Kind.NULLABLE_STRING) return value + " == null ? null : " + owner + ".instance(" + value + ")";
        if (kind instanceof OptionalValue optional && optional.present() == Kind.INTEGER
                && !optional.runtimeBox() && !sharedIntegerBox(optional.present()))
            return value + " == null ? null : " + owner + ".instance(" + value + ".$value)";
        return value;
    }

    private void binaryClosure(Closure closure) {
        var at = closure.location();
        var bool = reference(NominalRuntimeProduct.BOOLEAN);
        var signature = closure.signature();
        var left = signature.parameters().getFirst().carrier();
        var right = signature.parameters().getLast().carrier();
        var leftType = predicateDescriptor(left);
        var rightType = predicateDescriptor(right);
        var elementType = left == Kind.ERASED || right == Kind.ERASED ? predicateDescriptor(Kind.ERASED)
                : left.equals(LinkedString.OPTIONAL_CHARACTER) || right.equals(LinkedString.OPTIONAL_CHARACTER)
                    ? predicateDescriptor(LinkedString.OPTIONAL_CHARACTER) : leftType;
        var tail = descriptor(LanguageRuntime.TUPLE, rightType, rightType, descriptor(LanguageRuntime.EMPTY));
        var arguments = descriptor(LanguageRuntime.TUPLE, elementType, leftType, tail);
        line("private static final class " + closure.binding() + " extends "
                + reference(LanguageRuntime.ABSTRACT_CALLABLE) + "<" + bool + "> {", at);
        for (var capture : closure.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line("private " + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        line("super(" + descriptor(NominalRuntimeProduct.BOOLEAN) + ", " + arguments + ", \""
                + LinkedCallable.logical(signature) + "\", (short)-1);", at);
        for (var capture : closure.captures())
            line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        var object = reference("java.lang.Object");
        line("@Override public " + bool + " $call$(" + object + " left, " + object + " right) {", at);
        line("return " + bool + ".instance($invoke(" + predicateOperand(left, "left")
                + ", " + predicateOperand(right, "right") + "));", at);
        line("}", null);
        instance = closure.ownerCapture() ? "this.$owner" : "this";
        var inputs = closure.body().parameters().stream()
                .map(parameter -> type(parameter.type()) + " " + parameter.binding()).toList();
        functionBody(closure.body(), "private boolean $invoke(" + String.join(", ", inputs) + ")", false);
        instance = "this";
        line("}", null);
    }

    private String descriptor(String owner, String... parameters) {
        return reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".klass(" + reference(owner) + ".class"
                + (parameters.length == 0 ? "" : ", " + String.join(", ", parameters)) + ")";
    }

    private String predicateDescriptor(Kind kind) {
        if (kind == Kind.ERASED) return descriptor(LanguageRuntime.ANYTHING);
        var character = descriptor(LanguageRuntime.CHARACTER);
        return kind == Kind.CHARACTER ? character
                : reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".union(" + character + ", "
                    + descriptor(LanguageRuntime.NULL_CLASS) + ")";
    }

    private String predicateOperand(Kind kind, String name) {
        if (kind == Kind.ERASED) return name;
        var character = "((" + reference(LanguageRuntime.CHARACTER) + ")" + name + ")";
        return kind == Kind.CHARACTER ? character + ".intValue()" : character;
    }
    private void libraryMember(Function function, boolean iface) {
        var shape = Objects.requireNonNull(library.implementations().get(function.implementation()));
        var parameters = new ArrayList<String>();
        for (int i = 0; i < function.parameters().size(); i++)
            parameters.add(logicalType(shape.parameters().get(i)) + " " + function.parameters().get(i).binding());
        var prefix = shape.shared() ? "public " : "private ";
        if (iface && function.bodyKind() != BodyKind.ABSTRACT) prefix += "default ";
        var signature = prefix + logicalType(shape.result()) + " " + shape.javaName() + "("
                + String.join(", ", parameters) + ")";
        functionBody(function, signature, iface);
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
    Output emit(Application app) {
        publicFloatCursors = app.objects().stream().flatMap(object -> object.interfaces().stream())
                .anyMatch(parent -> LinkedIterable.floatTransport(parent) || LinkedSingleton.Numeric.FLOAT.cursor.equals(parent));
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
        for(var box:app.boxes()) {
            var name=boxName(box.primitive());
            line("private static final class "+name+" implements "+reference(box.primitive()==Kind.BYTE?"org.eclipse.ceylon.fenix.runtime.ByteValue":"org.eclipse.ceylon.fenix.runtime.NumericValue")
                +(box.interfaces().isEmpty()?"":", "+String.join(", ",box.interfaces().stream().map(this::type).toList()))+" {",null);
            line("private final "+type(box.primitive())+" $value;",null);
            line("private "+name+"("+type(box.primitive())+" value) { $value=value; }",null);
            if(box.primitive()==Kind.BYTE) line("public byte $byte() { return $value; }",null);
            else line("public boolean $integer() { return "+(box.primitive()==Kind.INTEGER)+"; }",null);
            line("public long $long() { return (long)$value; }",null);
            line("public double $double() { return (double)$value; }",null);
            for(var member:box.members()) function(member,false,false);
            line("}",null);
        }
        for (var closure : app.closures()) {
            if (LinkedCallable.nativeSignature(closure.signature())) {
                nativeClosure(closure);
                continue;
            }
            line("private static final class " + closure.binding() + " implements " + type(closure.signature()) + " {", closure.location());
            for (var capture : closure.captures())
                line("private final " + type(capture.type()) + " " + capture.binding() + ";", closure.location());
            line("private " + closure.binding() + "(" + String.join(", ", closure.captures().stream()
                    .map(p -> type(p.type()) + " " + p.binding()).toList()) + ") {", closure.location());
            for (var capture : closure.captures()) line("this." + capture.binding() + " = " + capture.binding() + ";", closure.location());
            line("}", null);
            instance = closure.ownerCapture() ? "this.$owner" : "this";
            function(closure.body(), false, false);
            for (var shorter : closure.shorterBodies()) function(shorter, false, false);
            instance = "this";
            line("}", null);
        }
        for (var producer : app.producers()) producer(producer);
        for (var producer : app.listedProducers()) listedProducer(producer);
        if (app.array() != null) array(app.array());
        if (app.fixedTuple() != null) fixedTuple(app.fixedTuple());
        var extended = new HashSet<Reference>();
        for (var object : app.objects()) if (object.superclass() != null) extended.add(object.superclass());
        for (var object : app.objects()) {
            var name = object.type().binding();
            reference(CeylonJvmCompiler.MAIN_CLASS);
            var declaration = object.formal() ? "interface " : object.abstractClass() ? "abstract class "
                    : extended.contains(object.type()) ? "class " : "final class ";
            line("private static " + declaration + name
                    + (object.superclass() == null ? "" : " extends " + type(object.superclass()))
                    + (object.interfaces().isEmpty() ? "" : (object.formal() ? " extends " : " implements ")
                            + String.join(", ", object.interfaces().stream().map(this::implementedInterface).toList())) + " {", object.location());
            if (!object.formal()) {
                objectConstructor(object, name, "private ", object.parameters().stream()
                        .map(p -> type(p.type()) + " " + p.binding()).toList());
                for (var state : object.state()) if (state.getter() != null) function(state.getter(), false, false);
            }
            if (object.interfaces().contains(LinkedIterable.FLOAT_NONEMPTY)) emitNonemptyMapAbsence(object);
            if (!object.formal() && object.interfaces().stream().anyMatch(LinkedIterable::integerTransport))
                emitIterableAbsence(object, true);
            if (!object.formal() && object.interfaces().contains(LinkedIterable.INTEGER_NONEMPTY))
                emitIterableAbsence(object, false);
            if (object.streamAbsence() == StreamAbsence.OPEN)
                line("public default boolean " + STREAM_PERMITS_EMPTY + "() { return true; }", object.location());
            if (object.streamAbsence() == StreamAbsence.NONEMPTY)
                line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", object.location());
            for (var f : object.members()) function(f, false, object.formal());
            if (object.singleton() instanceof FirstAccessObject singleton)
                firstAccessAccessor(object.type(), "$instance", "$cell", singleton.sourceName(), name + "::new",
                        object.location());
            else if (object.hasSingletonHolder())
                line("private static " + name + " $instance() { return " + object.singletonHolder() + ".$value; }", object.location());
            line("}", null);
            if (object.hasSingletonHolder()) {
                line("private static final class " + object.singletonHolder() + " {", null);
                line("private static final " + name + " $value = new " + name + "();", object.location());
                line("}", null);
            }
        }
        for (var f : app.functions()) function(f, true, false);
        if (app.usesFirstAccess()) firstAccess(true);
        for (var value : app.values()) topLevelValue(value);
        if (app.copiesProcessArguments()) emitProcessArgumentCopy(app.array());
        if (app.stringIterableBridge() != null) emitStringIterableBridge(app.stringIterableBridge());
        if (app.callsUpstreamFrequencies()) emitUpstreamFrequencies();
        var storeArguments = app.readsProcessArguments()
                ? reference("org.eclipse.ceylon.compiler.java.Util") + ".storeArgs(args); " : "";
        line("public static void main(" + reference("java.lang.String") + "[] args) { "
                + storeArguments + app.entry() + "(); }", null);
        line("}", null);
        return output();
    }
    private void emitProcessArgumentCopy(ArrayOwner array) {
        var sequence = array.sequence();
        line("private static " + type(sequence.sequential()) + " " + LinkedRuntimeIteration.COPY_ARGUMENTS
                + "(" + type(LinkedRuntimeIteration.STRINGS) + " arguments) {", null);
        line("if (arguments.getEmpty()) return " + singleton(sequence.empty()) + ";", null);
        var object = reference("java.lang.Object");
        line(object + "[] elements = new " + object + "[" + reference("java.lang.Math")
                + ".toIntExact(arguments.getSize())];", null);
        line("for (int i = 0; i < elements.length; i++) elements[i] = arguments.getFromFirst(i).toString();", null);
        line("return new " + type(sequence.arraySequence()) + "(new " + type(array.type()) + "(elements, false));", null);
        line("}", null);
    }
    private void emitStringIterableBridge(IterableBridge bridge) {
        var string = reference(LanguageRuntime.STRING);
        var absent = reference(LanguageRuntime.NULL);
        var object = reference("java.lang.Object");
        // The upstream BaseIterable inherits legacy methods with erased return signatures.
        line("@java.lang.SuppressWarnings(\"unchecked\")", null);
        line("private static " + reference(LanguageRuntime.ITERABLE) + "<? extends " + string + ", ?> "
                + UpstreamFrequencies.STRING_VIEW
                + "(" + type(bridge.source()) + " source) {", null);
        line("return new " + reference(LinkedRuntimeIteration.BASE_ITERABLE) + "<" + string + ", " + absent + ">("
                + descriptor(LanguageRuntime.STRING) + ", " + descriptor(LanguageRuntime.NULL) + ") {", null);
        line("public " + reference(LanguageRuntime.ITERATOR) + "<" + string + "> iterator() {", null);
        line("var cursor = source." + bridge.iteratorSlot() + "();", null);
        line("return new " + reference(LinkedRuntimeIteration.BASE_ITERATOR) + "<" + string + ">("
                + descriptor(LanguageRuntime.STRING) + ") {", null);
        line("public " + object + " next() {", null);
        line(object + " element = cursor." + bridge.nextSlot() + "();", null);
        line("return element == " + reference(LanguageRuntime.SINGLETON) + ".get_() ? element : " + string
                + ".instance((" + reference("java.lang.String") + ") element);", null);
        line("}", null);
        line("};", null);
        line("}", null);
        line("};", null);
        line("}", null);
    }

    private void emitUpstreamFrequencies() {
        var iterable = reference(LanguageRuntime.ITERABLE);
        var map = reference(UpstreamFrequencies.MAP_OWNER);
        var integer = reference(LanguageRuntime.INTEGER);
        // Lowering has checked that the receiver element is exactly the applied Map key.
        line("@java.lang.SuppressWarnings(\"unchecked\")", null);
        line("private static <Key> " + map + "<? extends Key, ? extends " + integer + "> "
                + UpstreamFrequencies.CALL + "(" + iterable + "<?, ?> source) {", null);
        line("return ((" + iterable + "<? extends Key, ?>) source).frequencies();", null);
        line("}", null);
    }
    private String implementedInterface(Reference owner) {
        return LinkedIterable.projected(owner) ? linkedIterableType(owner, false) : type(owner);
    }

    private String linkedIterableType(Kind carrier, boolean wildcardAbsent) {
        var absence = LinkedIterable.FLOAT_NONEMPTY.equals(carrier) || LinkedIterable.INTEGER_NONEMPTY.equals(carrier) ? "java.lang.Void" : LanguageRuntime.NULL_CLASS;
        return reference(LanguageRuntime.ITERABLE) + "<" + reference(LinkedIterable.floatTransport(carrier)
                ? LanguageRuntime.FLOAT : LanguageRuntime.INTEGER)
                + "," + (wildcardAbsent ? "?" : reference(absence)) + ">";
    }

    private void emitNonemptyMapAbsence(ObjectType object) {
        var descriptor = reference(LanguageRuntime.TYPE_DESCRIPTOR);
        line("public " + descriptor + " " + LinkedIterable.MAPPED_ABSENCE
                + "() { return " + descriptor + ".nothing(); }", object.location());
    }

    private void emitIterableAbsence(ObjectType object, boolean optional) {
        var type = reference(LanguageRuntime.TYPE_DESCRIPTOR);
        var value = optional ? descriptor(LanguageRuntime.NULL_CLASS) : type + ".nothing()";
        line("public " + type + " " + IterableLoopsProduct.ABSENCE + "() { return " + value + "; }", object.location());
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
        var interfaces = nonempty + (tuple.append() == null ? "" : ", " + type(tuple.append().capability()));
        if (tuple.split() != null) interfaces += ", " + type(tuple.split().capability());
        line("private static final class " + owner + " implements " + interfaces + " {", null);
        line("private final " + element + "[] prefix;", null);
        line("private final boolean[] nullable;", null);
        line("private final " + sequence + " terminal;", null);
        line("private " + owner + "(" + element + "[] prefix, boolean[] nullable) { this(prefix, nullable, " + empty + "); }", null);
        line("private " + owner + "(" + element + "[] prefix, boolean[] nullable, " + sequence + " terminal) {", null);
        line("if (prefix.length + terminal." + tuple.size() + "() == 0) throw new " + reference("ceylon.language.AssertionError")
                + "(\"Tuple may not have zero elements\");", null);
        line("this.prefix = prefix;", null);
        line("this.nullable = nullable;", null);
        line("this.terminal = terminal;", null);
        line("}", null);
        line("private static " + owner + " pack(" + element + "[] prefix, boolean[] nullable, " + sequence + " terminal) {", null);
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
        if (tuple.leading() != null) {
            line("public " + owner + " " + tuple.leading() + "(" + element + " head, boolean nullable) {", null);
            line("return pack(new " + element + "[]{head}, new boolean[]{nullable}, this);", null);
            line("}", null);
        }
        line("public long " + tuple.size() + "() { return prefix.length + terminal." + tuple.size() + "(); }", null);
        line("public " + element + " " + tuple.first() + "() { return " + tuple.index() + "(0); }", null);
        line("public " + element + " " + tuple.last() + "() { return terminal." + tuple.emptyRead()
                + "() ? prefix[prefix.length - 1] : terminal." + tuple.last() + "(); }", null);
        line("public " + element + " " + tuple.index() + "(long index) {", null);
        line("return index < 0 ? null : index < prefix.length ? prefix[(int) index] : terminal."
                + tuple.index() + "(index - prefix.length);", null);
        line("}", null);
        line((tuple.rest().equals("rest") ? "private " : "public ") + sequence + " " + tuple.rest() + "() {", null);
        line("if (" + tuple.size() + "() == 1) return " + empty + ";", null);
        line("return prefix.length == 1 ? terminal : new " + owner + "("
                + array + ".copyOfRange(prefix, 1, prefix.length), "
                + array + ".copyOfRange(nullable, 1, nullable.length), terminal);", null);
        line("}", null);
        line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", null);
        line("public boolean " + tuple.admitsNull() + "() {", null);
        line("for (boolean position : nullable) if (position) return true;", null);
        line("return terminal instanceof " + nonempty + " tail && tail." + tuple.admitsNull() + "();", null);
        line("}", null);
        if (tuple.conversion() != null) {
            // The native Tuple path uses a raw int narrowing and indexed reads.
            line("public " + owner + " " + tuple.conversion() + "() {", null);
            line("if (terminal == " + empty + ") return this;", null);
            line("int offset = prefix.length;", null);
            line("int size = (int) terminal." + tuple.size() + "();", null);
            line(element + "[] copy = new " + element + "[offset + size];", null);
            line(reference("java.lang.System") + ".arraycopy(prefix, 0, copy, 0, offset);", null);
            line("for (int i = 0; i < size; i++) copy[offset + i] = terminal." + tuple.index() + "(i);", null);
            line("boolean[] positions = " + array + ".copyOf(nullable, copy.length);", null);
            line("if (size > 0 && terminal instanceof " + nonempty + " tail && tail." + tuple.admitsNull()
                    + "()) " + array + ".fill(positions, offset, copy.length, true);", null);
            line("return new " + owner + "(copy, positions);", null);
            line("}", null);
        }
        if (tuple.append() != null) tupleAppend(tuple, owner, sequence, iterator, element, array);
        if (tuple.slices().stream().anyMatch(slice -> slice != TupleSlice.MEASURE))
            tupleSpan(tuple, owner, sequence, empty, element, array);
        if (tuple.slices().contains(TupleSlice.PREFIX)) {
            var at = TupleSlice.PREFIX.location;
            line("public " + sequence + " " + TupleSlice.PREFIX.binding + "(long to) {", at);
            line("return to < 0 ? " + empty + " : " + TupleSlice.INCLUSIVE.binding + "(0, to);", at);
            line("}", at);
        }
        if (tuple.slices().contains(TupleSlice.SUFFIX)) {
            var at = TupleSlice.SUFFIX.location;
            line("public " + sequence + " " + TupleSlice.SUFFIX.binding + "(long from) {", at);
            line("long size = " + tuple.size() + "();", at);
            line("return from >= size ? " + empty + " : " + TupleSlice.INCLUSIVE.binding + "(from, size - 1);", at);
            line("}", at);
        }
        if (tuple.split() != null) {
            var split = tuple.split();
            line("public " + sequence + " " + split.prefix() + "(long to) { return "
                    + TupleSlice.PREFIX.binding + "(to); }", TupleSlice.PREFIX.location);
            line("public " + sequence + " " + split.suffix() + "(long from) { return "
                    + TupleSlice.SUFFIX.binding + "(from); }", TupleSlice.SUFFIX.location);
        }
        if (tuple.slices().contains(TupleSlice.MEASURE)) tupleMeasure(tuple, owner, sequence, empty, element, array);
        line("public " + iterator + " " + tuple.open() + "() { return new " + cursor + "(prefix, terminal." + tuple.open() + "()); }", null);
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
    // Pinned native Tuple.span, with an optional dispatch slot for the proven open terminal.
    private void tupleSpan(FixedTupleOwner tuple, String owner, String sequence, String empty,
                           String element, String arrays) {
        var at = TupleSlice.INCLUSIVE.location;
        var math = reference("java.lang.Math");
        line("public " + sequence + " " + TupleSlice.INCLUSIVE.binding + "(long from, long end) {", at);
        checkedInt("first", "from", at);
        line("long fromIndex = first;", at);
        line("long toIndex = end;", at);
        line("long lastIndex = " + tuple.size() + "() - 1;", at);
        line("boolean reverse = toIndex < fromIndex;", at);
        line("if (reverse) { long swap = fromIndex; fromIndex = toIndex; toIndex = swap; }", at);
        line("if (toIndex < 0 || fromIndex > lastIndex) return " + empty + ";", at);
        line("fromIndex = " + math + ".max(fromIndex, 0);", at);
        line("toIndex = " + math + ".min(toIndex, lastIndex);", at);
        if (tuple.terminalSpan() != null) {
            var span = tuple.terminalSpan();
            line("if (toIndex >= prefix.length && !terminal." + tuple.emptyRead() + "()) {", at);
            line("var tail = (" + type(span.capability()) + ") terminal;", at);
            line("long tailEnd = toIndex - prefix.length;", at);
            line("if (fromIndex >= prefix.length) {", at);
            line("long start = fromIndex - prefix.length;", at);
            line("return reverse ? tail." + span.span() + "(tailEnd, start) : tail." + span.span() + "(start, tailEnd);", at);
            line("}", at);
            line(element + "[] values = " + arrays + ".copyOfRange(prefix, (int) fromIndex, prefix.length);", at);
            line("boolean[] positions = " + arrays + ".copyOfRange(nullable, (int) fromIndex, prefix.length);", at);
            line("var result = new " + owner + "(values, positions, tail." + span.span() + "(0, tailEnd));", at);
            line("return reverse ? result." + span.reverse() + "() : result;", at);
            line("}", at);
        }
        line("int start = (int) fromIndex;", at);
        line("int stop = (int) toIndex + 1;", at);
        line("if (!reverse) return new " + owner + "(" + arrays + ".copyOfRange(prefix, start, stop), "
                + arrays + ".copyOfRange(nullable, start, stop));", at);
        line(element + "[] values = new " + element + "[stop - start];", at);
        line("boolean[] positions = new boolean[values.length];", at);
        line("for (int source = stop - 1, target = 0; source >= start; source--, target++) {", at);
        line("values[target] = prefix[source];", at);
        line("positions[target] = nullable[source];", at);
        line("}", at);
        line("return new " + owner + "(values, positions);", at);
        line("}", at);
    }
    // The crossing branch also runs at the prefix boundary, with a zero-length terminal measure.
    private void tupleMeasure(FixedTupleOwner tuple, String owner, String sequence, String empty,
                              String element, String arrays) {
        var at = TupleSlice.MEASURE.location;
        line("public " + sequence + " " + TupleSlice.MEASURE.binding + "(long from, long length) {", at);
        line("if (from < 0) { length = length + from; from = 0; }", at);
        line("long lastIndex = " + tuple.size() + "() - 1;", at);
        line("if (from > lastIndex || length <= 0) return " + empty + ";", at);
        line("long count = length > lastIndex - from ? lastIndex - from + 1 : length;", at);
        line("long end = from + count;", at);
        line("if (end >= prefix.length && from >= prefix.length) return terminal." + tuple.terminalMeasure()
                + "(from - prefix.length, count);", at);
        checkedInt("start", "from", at);
        checkedInt("stop", reference("java.lang.Math") + ".min(end, prefix.length)", at);
        line(element + "[] values = " + arrays + ".copyOfRange(prefix, start, stop);", at);
        line("boolean[] positions = " + arrays + ".copyOfRange(nullable, start, stop);", at);
        line("if (end < prefix.length) return new " + owner + "(values, positions);", at);
        line(sequence + " tail = terminal." + tuple.terminalMeasure() + "(0, count - (prefix.length - start));", at);
        line("return new " + owner + "(values, positions, tail);", at);
        line("}", at);
    }
    // Pinned native Tuple.append, using private sequence slots and checked element nullability.
    private void tupleAppend(FixedTupleOwner tuple, String owner, String sequence, String iterator,
                             String element, String arrays) {
        var append = tuple.append();
        var binding = append.binding();
        line("public " + owner + " " + binding + "(" + sequence + " elements, boolean admitsNull) {", null);
        line("if (terminal." + tuple.emptyRead() + "()) {", null);
        line("int length = prefix.length;", null);
        checkedInt("count", "elements." + tuple.size() + "()", null);
        line(element + "[] copy = new " + element + "[length + count];", null);
        line(reference("java.lang.System") + ".arraycopy(prefix, 0, copy, 0, length);", null);
        line("int position = length;", null);
        line(iterator + " cursor = elements." + tuple.open() + "();", null);
        line(element + " item;", null);
        line("while ((item = cursor." + tuple.next() + "()) != " + singleton(append.finished()) + ") copy[position++] = item;", null);
        line("boolean[] positions = " + arrays + ".copyOf(nullable, copy.length);", null);
        line("if (admitsNull) " + arrays + ".fill(positions, length, copy.length, true);", null);
        line("return new " + owner + "(copy, positions);", null);
        line("}", null);
        line("return new " + owner + "(prefix, nullable, ((" + type(append.capability()) + ") terminal)."
                + binding + "(elements, admitsNull));", null);
        line("}", null);
    }

    /********************************************************************************
     * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
     *
     * This program and the accompanying materials are made available under the
     * terms of the Apache License, Version 2.0 which is available at
     * http://www.apache.org/licenses/LICENSE-2.0
     *
     * SPDX-License-Identifier: Apache-2.0
     ********************************************************************************/
    // Adapted from ceylon.language.Array's native stream path and ArrayIterator.
    private void array(ArrayOwner array) {
        var name = type(array.type());
        var cursor = type(array.iterator());
        var finished = singleton(array.finished());
        var sequence = array.sequence();
        var indexedList = array.indexedList();
        line("private static final class " + name
                + (indexedList == null ? "" : " implements " + type(indexedList)) + " {", array.constructor());
        line("private final java.lang.Object[] elements;", array.constructor());
        if (sequence != null) {
            line("private final boolean admitsNull;", array.constructor());
            line("private " + name + "(java.lang.Object[] elements, boolean admitsNull) {", sequence.location());
            line("this.elements = elements;", sequence.location());
            line("this.admitsNull = admitsNull;", sequence.location());
            line("}", null);
            line((indexedList == null ? "private" : "public") + " boolean " + ArrayOwner.ADMITS_NULL
                    + "() { return admitsNull; }", sequence.location());
        }
        line("private " + name + "(" + type(array.iterable()) + " source"
                + (sequence == null ? "" : ", boolean admitsNull") + ") {", array.constructor());
        if (sequence != null) line("this.admitsNull = admitsNull;", array.constructor());
        line("final java.util.ArrayList<java.lang.Object> list = new java.util.ArrayList<>();", array.constructor());
        line(cursor + " iterator = source." + array.iteratorSlot() + "();", array.constructor());
        line("java.lang.Object elem;", array.constructor());
        line("while ((elem = iterator." + array.nextSlot() + "()) != " + finished + ") {", array.constructor());
        line("list.add(elem);", array.constructor());
        line("}", null);
        line("elements = list.toArray();", array.constructor());
        line("}", null);
        for (var copy : array.listCopies()) arrayListCopy(array, copy);
        if (array.viewListInput() != null) {
            // The same constructor site can receive an ordinary sequence from another caller.
            line("private static " + name + " " + ArrayOwner.COPY_VIEW + "(" + type(sequence.sequential())
                    + " source, boolean admitsNull) {", array.constructor());
            line("return source instanceof " + type(array.viewListInput()) + " view ? new " + name
                    + "(view, admitsNull) : new " + name + "(source, admitsNull);", array.constructor());
            line("}", null);
        }
        if (array.tupleConversion()) {
            // Both callers provide an immutable boxed backing by the time it reaches the Tuple.
            var tuple = type(FIXED_TUPLE);
            line("private " + tuple + " " + ArrayOwner.TO_TUPLE + "() {", null);
            line("if (elements.length == 0) throw new " + reference("ceylon.language.AssertionError")
                    + "(\"array must not be empty\");", null);
            line("boolean[] positions = new boolean[elements.length];", null);
            line("if (admitsNull) " + reference("java.util.Arrays") + ".fill(positions, true);", null);
            line("return new " + tuple + "(elements, positions);", null);
            line("}", null);
        }
        line("public boolean " + ArrayOwner.EMPTY + "() { return elements.length == 0; }", array.empty());
        line("public long " + ArrayOwner.SIZE + "() { return elements.length; }", array.size());
        line("public " + cursor + " " + ArrayOwner.ITERATOR + "() { return new ArrayIterator(); }", array.cursor());
        line("private final class ArrayIterator implements " + cursor + " {", array.cursor());
        line("private int index = 0;", array.cursor());
        line("public java.lang.Object " + array.nextSlot() + "() {", array.cursor());
        line("if (index < elements.length) {", array.cursor());
        line("return elements[index++];", array.cursor());
        line("} else {", null);
        line("return " + finished + ";", array.cursor());
        line("}", null);
        line("}", null);
        line("}", null);
        if (sequence != null) {
            var at = sequence.location();
            line("public " + type(sequence.sequential()) + " " + sequence.sequenceSlot() + "(boolean elementAdmitsNull) {", at);
            line("if (" + ArrayOwner.EMPTY + "()) return " + singleton(sequence.empty()) + ";", at);
            line("return new " + type(sequence.arraySequence()) + "(new " + name + "(elements.clone(), admitsNull));", at);
            line("}", null);
            for (var method : sequence.methods()) arrayMethod(name, sequence, method);
        }
        line("}", null);
    }
    // The pinned native createArrayFromList allocates from size and takes one iterator.
    private void arrayListCopy(ArrayOwner array, ArrayListCopy copy) {
        var at = array.constructor();
        var size = "source." + copy.sizeSlot() + "()";
        var iterator = type(array.iterator()) + " iterator = source." + array.iteratorSlot() + "();";
        line("private " + type(array.type()) + "(" + type(copy.source()) + " source, boolean admitsNull) {", at);
        line("this.admitsNull = admitsNull;", at);
        if (copy.checkLength()) {
            checkedInt("length", size, at);
            line(iterator, at);
            line("elements = new java.lang.Object[length];", at);
        } else {
            line("elements = new java.lang.Object[(int) " + size + "];", at);
            line(iterator, at);
        }
        line("for (int i = 0; i < elements.length; i++) elements[i] = iterator." + array.nextSlot() + "();", at);
        line("}", null);
    }
    private void checkedInt(String result, String expression, Location at) {
        var wide = result + "$wide";
        line("long " + wide + " = " + expression + ";", at);
        line("int " + result + " = (int) " + wide + ";", at);
        line("if (" + result + " != " + wide + ") throw new " + reference("ceylon.language.OverflowException")
                + "(" + wide + " + \" cannot be safely converted into a 32-bit integer\");", at);
    }

    private void arrayMethod(String owner, ArraySequenceBridge sequence, ArrayMethod method) {
        var at = method.location();
        var binding = method.binding();
        var callback = method.callback() == null ? "" : type(method.callback()) + " callback";
        var operation = method.operation();
        switch (operation) {
            case FIRST -> line("public java.lang.Object " + binding + "() { return elements.length > 0 ? elements[0] : null; }", at);
            case LAST -> line("public java.lang.Object " + binding + "() { return elements.length > 0 ? elements[elements.length - 1] : null; }", at);
            case GET_FROM_FIRST -> {
                line("public java.lang.Object " + binding + "(long index) {", at);
                line("return index < 0 || index >= elements.length ? null : elements[(int) index];", at);
                line("}", null);
            }
            case SPAN_FROM, SPAN_TO -> {
                boolean suffix = operation == ArrayOperation.SPAN_FROM;
                line("private " + owner + " " + binding + "(long bound) {", at);
                if (suffix) {
                    line("int from = (int) java.lang.Math.clamp(bound, 0L, elements.length);", at);
                    line("int to = elements.length;", at);
                } else {
                    line("int from = 0;", at);
                    line("int to = (int) (java.lang.Math.clamp(bound, -1L, elements.length - 1L) + 1L);", at);
                }
                line("return new " + owner + "(java.util.Arrays.copyOfRange(elements, from, to), admitsNull);", at);
                line("}", null);
            }
            case SPAN -> {
                line("private " + owner + " " + binding + "(long from, long to) {", at);
                line("boolean descending = from > to;", at);
                line("long lower = descending ? to : from;", at);
                line("long upper = descending ? from : to;", at);
                line("int start = (int) java.lang.Math.clamp(lower, 0L, elements.length);", at);
                line("int end = (int) (java.lang.Math.clamp(upper, -1L, elements.length - 1L) + 1L);", at);
                line("java.lang.Object[] copy = java.util.Arrays.copyOfRange(elements, start, end);", at);
                line("if (descending) {", at);
                line("for (int left = 0, right = copy.length - 1; left < right; left++, right--) {", at);
                line("java.lang.Object item = copy[left];", at);
                line("copy[left] = copy[right];", at);
                line("copy[right] = item;", at);
                line("}", null);
                line("}", null);
                line("return new " + owner + "(copy, admitsNull);", at);
                line("}", null);
            }
            case MEASURE -> {
                // The original ArraySequence.measure guard establishes positive overlap.
                line("private " + owner + " " + binding + "(long from, long length) {", at);
                line("long end = from + length;", at);
                line("int startOffset = (int) java.lang.Math.max(from, 0L);", at);
                line("int endOffset = (int) java.lang.Math.min(end, elements.length);", at);
                line("return new " + owner + "(java.util.Arrays.copyOfRange(elements, startOffset, endOffset), admitsNull);", at);
                line("}", null);
            }
            case EACH -> {
                line("public void " + binding + "(" + callback + ") {", at);
                line("for (java.lang.Object elem : elements) callback.$invoke(elem);", at);
                line("}", null);
            }
            case COUNT -> {
                line("public long " + binding + "(" + callback + ") {", at);
                line("int count = 0;", at);
                line("for (java.lang.Object elem : elements) if (callback.$invoke(elem)) count++;", at);
                line("return count;", at);
                line("}", null);
            }
            case ANY, EVERY -> {
                boolean every = operation == ArrayOperation.EVERY;
                line("public boolean " + binding + "(" + callback + ") {", at);
                line("for (java.lang.Object elem : elements) if (" + (every ? "!" : "") + "callback.$invoke(elem)) return " + !every + ";", at);
                line("return " + every + ";", at);
                line("}", null);
            }
            case FIND, FIND_LAST -> {
                line("public java.lang.Object " + binding + "(" + callback + ") {", at);
                line(operation == ArrayOperation.FIND
                        ? "for (int i = 0; i < elements.length; i++) {"
                        : "for (int i = elements.length - 1; i >= 0; i--) {", at);
                line("java.lang.Object elem = elements[i];", at);
                line("if (elem != null && callback.$invoke(elem)) return elem;", at);
                line("}", null);
                line("return null;", at);
                line("}", null);
            }
            case REDUCE -> {
                line("public java.lang.Object " + binding + "(" + callback + ") {", at);
                line("if (elements.length == 0) return null;", at);
                line("java.lang.Object partial = elements[0];", at);
                line("for (int i = 1; i < elements.length; i++) partial = callback.$invoke(partial, elements[i]);", at);
                line("return partial;", at);
                line("}", null);
            }
            case SORT -> {
                var ordering = sequence.ordering();
                line("private " + type(sequence.sequential()) + " " + binding + "(" + callback + ") {", at);
                line("if (elements.length == 0) return " + singleton(sequence.empty()) + ";", at);
                line("var copy = new " + owner + "(elements.clone(), admitsNull);", at);
                line("copy." + ArrayOwner.SORT_IN_PLACE + "(callback);", at);
                line("return new " + type(sequence.arraySequence()) + "(copy);", at);
                line("}", null);
                var nativeAt = ordering.sortInPlace();
                line("private void " + ArrayOwner.SORT_IN_PLACE + "(" + callback + ") {", nativeAt);
                line("java.util.Arrays.sort(elements, (left, right) -> {", nativeAt);
                line("var order = callback.$invoke(left, right);", nativeAt);
                line("return order == " + singleton(ordering.larger()) + " ? 1 : order == "
                        + singleton(ordering.smaller()) + " ? -1 : 0;", nativeAt);
                line("});", null);
                line("}", null);
            }
        }
    }
    private void producer(Producer p) {
        producerConstructor(p.binding(),p.iterable(),p.captures(),p.location());
        // The verified map comprehension retains its Iterable receiver as $owner.
        if (p.resultApplication().streamAbsence() == StreamAbsence.OPEN)
            line("public boolean " + STREAM_PERMITS_EMPTY + "() { return this.$owner."
                + STREAM_PERMITS_EMPTY + "(); }", p.location());
        if (p.resultApplication().streamAbsence() == StreamAbsence.NONEMPTY)
            line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", p.location());
        instance=p.ownerCapture()?"this.$owner":"this";
        line("public "+type(p.iterator())+" "+p.iteratorSlot()+"() {",p.location());
        var initialization=expression(p.initialization());
        line("return new $cursor("+initialization+");",p.initialization().location());
        line("}",null);
        line("private final class $cursor implements "+type(p.iterator())+" {",p.location());
        boolean ownedIndexes = p.source() == ProducerSource.OWNED_INDEXES;
        if (ownedIndexes) {
            line("private final long $limit;",p.location());
            line("private long $position;",p.location());
            line("private $cursor(long size) { $limit=size; }",p.location());
        } else {
            line("private final "+type(p.iterator())+" $source;",p.location());
            line("private $cursor("+type(p.iterator())+" source) { $source=source; }",p.location());
        }
        line("public java.lang.Object "+p.nextSlot()+"() {",p.location());
        line("while (true) {",p.location());
        if (ownedIndexes) {
            line("if ($position >= $limit) return "+singleton(p.finished())+";",p.location());
            line("final long $pulled = $position++;",p.location());
        } else {
            line("java.lang.Object $pulled=$source."+p.nextSlot()+"();",p.location());
            line("if ($pulled == "+singleton(p.finished())+") return $pulled;",p.location());
        }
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
    private void listedProducer(ListedProducer p) {
        if (p.nativeListing() != null) {
            nativeListing(p);
            return;
        }
        producerConstructor(p.binding(),p.iterable(),p.captures(),p.location());
        line("public boolean " + STREAM_PERMITS_EMPTY + "() { return false; }", p.location());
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
    private void nativeListing(ListedProducer producer) {
        var listing = producer.nativeListing();
        var at = producer.location();
        var name = producer.binding();
        line("private static final class " + name + " extends " + reference(IterableEnumerationProduct.LAZY)
                + "<" + reference(listing.box()) + ", " + reference(LanguageRuntime.NULL_CLASS) + "> {", at);
        for (var capture : producer.captures())
            line("private final " + type(capture.type()) + " " + capture.binding() + ";", at);
        line("private " + name + "(" + String.join(", ", producer.captures().stream()
                .map(capture -> type(capture.type()) + " " + capture.binding()).toList()) + ") {", at);
        var absent = listing.nonempty() ? reference(LanguageRuntime.TYPE_DESCRIPTOR) + ".NothingType"
                : reference(LanguageRuntime.NULL_CLASS) + ".$TypeDescriptor$";
        line("super(" + expression(listing.element()) + ", " + absent + ", " + producer.values().size() + ", " + listing.spread() + ");", at);
        for (var capture : producer.captures())
            line("this." + capture.binding() + " = " + capture.binding() + ";", at);
        line("}", null);
        line("@Override protected java.lang.Object $evaluate$(int index) {", at);
        line("switch (index) {", at);
        instance = producer.ownerCapture() ? name + ".this.$owner" : name + ".this";
        for (int index = 0; index < producer.values().size(); index++) {
            var value = producer.values().get(index);
            line("case " + index + ": {", value.location());
            line("return " + expression(value) + ";", value.location());
            line("}", null);
        }
        instance = "this";
        line("default: throw new java.lang.AssertionError(index);", at);
        line("}", null); line("}", null); line("}", null);
    }
    private void producerConstructor(String binding,Reference iterable,List<Parameter> captures,Location location) {
        line("private static final class "+binding+" implements "+type(iterable)+" {",location);
        for(var capture:captures)line("private final "+type(capture.type())+" "+capture.binding()+";",location);
        line("private "+binding+"("+String.join(", ",captures.stream().map(c->type(c.type())+" "+c.binding()).toList())+") {",location);
        for(var capture:captures)line("this."+capture.binding()+" = "+capture.binding()+";",location);
        line("}",null);
    }
    private void function(Function f, boolean top, boolean formal) {
        String signature = (top ? "private static " : formal && f.bodyKind() != BodyKind.ABSTRACT ? "public default " : "public ") + type(f.result()) + " " + f.binding() + "("
                + String.join(", ", f.parameters().stream().map(p -> type(p.type()) + " " + p.binding()).toList()) + ")";
        functionBody(f, signature, formal);
    }
    private void functionBody(Function f, String signature, boolean formal) {
        if (f.bodyKind() == BodyKind.ABSTRACT) {
            line((formal ? "" : "abstract ") + signature + ";", f.location());
            return;
        }
        line(signature + " {", f.location());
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
        if (k instanceof NextResult || k instanceof UnionValue || k instanceof ReductionValue || k instanceof DefaultedElement)
            return reference("java.lang.Object");
        if (k instanceof OptionalReference p) return type(p.element());
        if (k instanceof OptionalValue p) {
            if (p.runtimeBox()) return reference(publicNumericBox(p.present()).binding());
            if (p.present() == Kind.CHARACTER) return reference(LanguageRuntime.CHARACTER);
            if (sharedIntegerBox(p.present())) return reference(LanguageRuntime.INTEGER);
            if (numeric(p.present())) return boxName(p.present());
            return reference(p.present()==Kind.BOOLEAN ? "java.lang.Boolean" : "java.lang.Object");
        }
        if (k instanceof CallbackPack p) return type(p.element()) + "[]";
        if (k == IntegerCell.INSTANCE) return "long[]";
        if (k instanceof CaughtFailure failure) return reference(failure.owner);
        if (k instanceof ThrowableValue) return reference("java.lang.Throwable");
        if (k instanceof Callable c) {
            if (ReifiedIterableMembers.refinementCallback(c))
                return reference(LanguageRuntime.CALLABLE) + "<?>";
            if (LinkedCallable.nativeSignature(c))
                return reference(LanguageRuntime.CALLABLE) + "<" + (LinkedIterableLoops.upstreamPredicate(c) ? "? extends " : "")
                        + reference(LinkedCallable.javaResult(c)) + ">";
            reference(CeylonJvmCompiler.MAIN_CLASS);
            return c.binding();
        }
        if (LinkedIterable.projected(k)) return linkedIterableType(k, library == null);
        if (publicFloatCursors && LinkedSingleton.Numeric.FLOAT.cursor.equals(k))
            return reference(LanguageRuntime.ITERATOR) + "<" + reference(LanguageRuntime.FLOAT) + ">";
        if (LinkedNativeThrowables.SUPPRESSED.equals(k))
            return reference(LanguageRuntime.SEQUENTIAL) + "<" + reference("java.lang.Throwable") + ">";
        if (LinkedRuntimeIteration.STRINGS.equals(k))
            return reference(LanguageRuntime.SEQUENTIAL) + "<? extends " + reference(LanguageRuntime.STRING) + ">";
        if (LinkedRuntimeIteration.ERASED_ITERABLE.equals(k))
            return reference(LanguageRuntime.ITERABLE) + "<?, ?>";
        if (UpstreamFrequencies.map(k)) {
            var applied = (Reference) k;
            return reference(applied.binding()) + "<" + applied.arguments().stream()
                    .map(argument -> "? extends " + type(argument)).collect(java.util.stream.Collectors.joining(", ")) + ">";
        }
        // Iterator.next() is erased. Check the Entry owner before unboxing the checked fields.
        if (UpstreamFrequencies.entry(k)) return reference(UpstreamFrequencies.ENTRY_OWNER) + "<?, ?>";
        if (LinkedSummary.INTEGER_ARRAY.equals(k))
            return reference(FloatArrayRuntimeProduct.OWNER) + "<" + reference(LanguageRuntime.INTEGER) + ">";
        if (LinkedSearchableList.CHARACTERS.equals(k))
            return reference(FloatArrayRuntimeProduct.OWNER) + "<" + reference(LanguageRuntime.CHARACTER) + ">";
        if (LinkedFloatArray.CARRIER.equals(k))
            return reference(FloatArrayRuntimeProduct.OWNER) + "<" + reference(LanguageRuntime.FLOAT) + ">";
        if (DeferredFloat.TYPE.equals(k) || LinkedFloatArray.SIZE_MARKER.equals(k)) return reference(((Reference) k).binding());
        if (LinkedFloatIndex.LIST.equals(k)) return reference(LanguageRuntime.LIST) + "<" + reference(LanguageRuntime.FLOAT) + ">";
        if (k == OBJECT) return reference(OBJECT.binding());
        if (k instanceof Reference r) {
            if (r.equals(LinkedRuntimeIteration.CHARACTER_RANGE))
                return reference(r.binding()) + "<" + reference(LanguageRuntime.CHARACTER) + ">";
            if (r.binding().equals(LinkedRuntimeIteration.BASE_ITERABLE) || r.binding().equals(LinkedRuntimeIteration.BASE_ITERATOR))
                return reference(r.binding()) + "<" + r.arguments().stream().map(this::type).collect(java.util.stream.Collectors.joining(", ")) + ">";
            if (!comparisonOwners.isEmpty())
                return reference(Objects.requireNonNull(comparisonOwners.get(r), "Unlinked Comparison reference " + r));
            if (library != null) {
                if (LanguageRuntime.standaloneReference(r.binding()))
                    return reference(r.binding());
                var owner = Objects.requireNonNull(library.objects().get(r), "Unlinked library reference " + r);
                return reference(owner.binaryName());
            }
            if (LanguageRuntime.standaloneReference(r.binding()))
                return reference(r.binding());
            reference(CeylonJvmCompiler.MAIN_CLASS);
            return r.binding();
        }
        if (k.equals(extremumElement)) return staticTypeParameter;
        if (k == Kind.ERASED || k == Kind.BOTTOM || k == Identity.IDENTIFIABLE || k instanceof Variable) return reference("java.lang.Object");
        return switch ((Scalar)k) { case BYTE -> "byte"; case CHARACTER -> "int"; case FLOAT -> "double"; case INTEGER -> "long"; case BOOLEAN -> "boolean";
            case STRING, NULLABLE_STRING, NULL -> reference("java.lang.String"); case VOID -> "void"; };
    }
    private String singleton(Reference owner) {
        if (library != null || !comparisonOwners.isEmpty()) return type(owner) + ".get_()";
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
                    line("java.lang.Object "+result+" = "+iterator+"."+s.loop().next+"();",s.location());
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
                    var returned = "return " + (genericReturn == null ? e : "(" + genericReturn + ") (" + e + ")") + ";";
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
                var boxed = x.operand().type() instanceof OptionalValue optional && optional.runtimeBox()
                        ? optional.present() : runtimeUnionBox(x.operand().type());
                var carrier=boxed == x.tested()
                        ? reference(publicNumericBox(boxed).binding())
                        : sharedIntegerBox(x.tested())?reference(LanguageRuntime.INTEGER):numeric(x.tested())?boxName(x.tested())
                    :x.tested()==Kind.BOOLEAN?reference("java.lang.Boolean")
                    :x.tested()==Kind.CHARACTER?reference(LanguageRuntime.CHARACTER):type(x.tested());
                yield (x.negative()?"!(":"(")+"("+reference("java.lang.Object")+")("+operand+") instanceof "+carrier+")";
            }
            case FinishedTest x -> "("+expression(x.operand())+(x.negative()?" != ":" == ")+singleton(x.singleton())+")";
            case PackExpr x -> "new " + type(x.type().element()) + "[]{" + arguments(x.elements()) + "}";
            case ObjectArray x -> "new " + reference("java.lang.Object") + "[]{" + arguments(x.elements()) + "}";
            case FloatLiteral x -> "java.lang.Double.longBitsToDouble("+Long.toString(Double.doubleToRawLongBits(x.value()))+"L)";
            case NativeCall x -> mapped(x,reference(x.owner()==Kind.INTEGER?LanguageRuntime.INTEGER:x.owner()==Kind.BYTE?LanguageRuntime.BYTE:LanguageRuntime.FLOAT)+"."+x.method()+"("+arguments(x.arguments())+")");
            case ClassNameCall x -> {
                var argument = expression(x.argument());
                if (x.argument().type() == Kind.INTEGER)
                    argument = reference(LanguageRuntime.INTEGER) + ".instance(" + argument + ")";
                yield mapped(x, reference(LanguageRuntime.CLASS_NAME) + ".className(" + argument + ")");
            }
            case IntegerLiteral x -> Long.toString(x.value()) + "L";
            case CharacterLiteral x -> mapped(x, java.lang.Integer.toString(x.codePoint()));
            case BooleanLiteral x -> Boolean.toString(x.value());
            case StringLiteral x -> quote(x.value());
            case LineSeparator x -> reference("java.lang.System") + ".lineSeparator()";
            case NullLiteral x -> "null";
            case LocalRead x -> x.binding();
            case IntegerCellRead x -> x.binding() + "[0]";
            case ThisExpr x -> instance;
            case FieldRead x -> instance + "." + x.binding();
            case SingletonRead x -> x.singleton().binding().equals(LanguageRuntime.SINGLETON)
                    ? "((" + type(x.singleton()) + ") " + singleton(x.singleton()) + ")" : singleton(x.singleton());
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
            case ConstructExpr x -> mapped(x, "new " + (LinkedFloatArray.CARRIER.equals(x.type()) ? reference(x.binding()) + "<>"
                    : library != null && !LinkedCallable.nativeSignature(x.type()) && !LinkedIterableLoops.STREAM.equals(x.type()) ? type(x.type())
                    : x.binding().contains(".") ? reference(x.binding()) : x.binding()) + "(" + arguments(x.arguments()) + ")");
            case TupleExpr x -> tupleExpression(x);
            case DirectCall x -> mapped(x, (library == null ? x.binding()
                    : reference(Objects.requireNonNull(library.values().get(x.binding())).binaryName()) + ".get_")
                    + "(" + arguments(x.arguments()) + ")");
            case NominalDescriptor x -> mapped(x, reference(LanguageRuntime.TYPE_DESCRIPTOR)
                    + ".klass(" + reference(x.owner()) + ".class"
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
            case MemberCall x -> mapped(x, "(" + expression(x.receiver()) + ")."
                    + (library == null ? x.binding() : Objects.requireNonNull(library.slots().get(x.binding())))
                    + "(" + arguments(x.arguments()) + ")");
            case RuntimeMemberCall x -> mapped(x, "(" + expression(x.receiver()) + ")." + x.method()
                    + "(" + arguments(x.arguments()) + ")");
            case SuperCall x -> mapped(x, type(x.owner()) + ".super." + x.binding() + "(" + arguments(x.arguments()) + ")");
            case IndirectCall x -> {
                var callee = "(" + expression(x.callable()) + ")";
                if (!LinkedCallable.nativeSignature(x.callable().type()))
                    yield mapped(x, callee + ".$invoke(" + arguments(x.arguments()) + ")");
                if (LinkedNativeThrowables.writer(x.callable().type()))
                    yield mapped(x, callee + ".$call$(" + summaryBox(Kind.STRING, expression(x.arguments().getFirst())) + ")");
                if (LinkedIterablePredicates.callback(x.callable().type())) {
                    var parameter = ((Callable) x.callable().type()).parameters().getFirst().carrier();
                    yield mapped(x, callee + ".$call$(" + summaryBox(parameter, expression(x.arguments().getFirst())) + ").booleanValue()");
                }
                if (ReifiedIterableMembers.refinementCallback(x.callable().type())) {
                    var parameters = ((Callable) x.callable().type()).parameters();
                    var operands = new ArrayList<String>();
                    for (int i = 0; i < parameters.size(); i++) {
                        var carrier = parameters.get(i).carrier();
                        var argument = expression(x.arguments().get(i));
                        operands.add(carrier instanceof Variable ? argument : summaryBox(carrier, argument));
                    }
                    yield mapped(x, callee + ".$call$(" + String.join(", ", operands) + ")");
                }
                if (LinkedCallable.binary(x.callable().type()))
                    yield mapped(x, callee + ".$call$(" + arguments(x.arguments()) + ").booleanValue()");
                var input = expression(x.arguments().getFirst());
                if (!LinkedCallable.optionalInput(x.callable().type()))
                    input = reference(LanguageRuntime.INTEGER) + ".instance(" + input + ")";
                yield mapped(x, callee + ".$call$(" + input + ")"
                        + (LinkedCallable.optionalResult(x.callable().type()) ? "" : ".longValue()"));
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
                if (sharedIntegerBox(source) && !numeric(target))
                    yield mapped(x, reference(LanguageRuntime.INTEGER) + ".instance(" + value + ")");
                if (!numeric(source) && sharedIntegerBox(target))
                    yield mapped(x, "((" + reference(LanguageRuntime.INTEGER) + ")(" + value + ")).longValue()");
                if(numeric(source) && !numeric(target)) yield mapped(x,"new "+boxName(source)+"("+value+")");
                if(!numeric(source) && numeric(target)) yield mapped(x,"(("+boxName(target)+")("+value+")).$value");
                yield mapped(x,"(("+type(target)+")("+value+"))");
            }
            case CharacterCast x -> {
                var owner = reference(LanguageRuntime.CHARACTER);
                var value = expression(x.operand());
                yield mapped(x, x.type() == Kind.CHARACTER
                        ? "((" + owner + ")(" + value + ")).intValue()" : owner + ".instance(" + value + ")");
            }
            case CastExpr x -> mapped(x,"(("+type(x.type())+")("+expression(x.operand())+"))");
            case PrintExpr x -> reference("java.lang.System") + ".out.println(" + expression(x.operand()) + ")";
            case RegionExpr x -> {
                statements(x.region().statements());
                yield expression(x.region().value());
            }
            case SelectExpr x -> throw new IllegalStateException("Unlowered conditional expression");
        };
    }
    private static boolean numeric(Kind k) { return k==Kind.INTEGER || k==Kind.FLOAT || k==Kind.BYTE; }
    private boolean sharedIntegerBox(Kind kind) { return library != null && library.sharedIteration() && kind == Kind.INTEGER; }
    private static String boxName(Kind k) { return k==Kind.INTEGER?"$integerBox":k==Kind.BYTE?"$byteBox":"$floatBox"; }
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
