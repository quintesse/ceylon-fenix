package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.fenix.interop.JavaStaticTarget;

/** Invocation-owned typed operations. No frontend trees or user names reach the emitter. */
final class ScalarIr {
    sealed interface Kind permits Scalar, Reference, Identity, Erased, Bottom, NonReturning, Variable, Callable, CallbackPack, OptionalReference, OptionalValue, NextResult, UnionValue, IntegerCell, CaughtFailure, ThrowableValue {
        Kind BYTE = Scalar.BYTE, CHARACTER = Scalar.CHARACTER, FLOAT = Scalar.FLOAT, INTEGER = Scalar.INTEGER, BOOLEAN = Scalar.BOOLEAN, STRING = Scalar.STRING,
                NULLABLE_STRING = Scalar.NULLABLE_STRING, NULL = Scalar.NULL, VOID = Scalar.VOID,
                ERASED = Erased.INSTANCE, BOTTOM = Bottom.INSTANCE;
    }
    record OptionalReference(Reference element) implements Kind {}
    // The open Iterable slot uses Object. Closed linked results may use their public box.
    record OptionalValue(Kind present, boolean runtimeBox) implements Kind {
        OptionalValue(Kind present) { this(present, false); }
    }
    static boolean runtimeNumericResult(Kind kind) {
        return kind instanceof NextResult result && result.runtimeNumeric();
    }

    record NextResult(Kind element, boolean runtimeNumeric) implements Kind {
        NextResult(Kind element) { this(element, false); }
    }
    record UnionValue(Set<Kind> cases, boolean nullable, Kind runtimeBox) implements Kind {
        UnionValue { cases = Set.copyOf(cases); }
        UnionValue(Set<Kind> cases, boolean nullable, boolean runtimeFloat) {
            this(cases, nullable, runtimeFloat ? Kind.FLOAT : null);
        }
        boolean runtimeFloat() { return runtimeBox == Kind.FLOAT; }
    }

    static Kind runtimeUnionBox(Kind kind) {
        return kind instanceof UnionValue union ? union.runtimeBox() : null;
    }

    static Reference publicNumericBox(Kind kind) {
        return switch (kind) {
            case Scalar.INTEGER -> new Reference(LanguageRuntime.INTEGER);
            case Scalar.FLOAT -> new Reference(LanguageRuntime.FLOAT);
            case Scalar.BYTE -> new Reference(LanguageRuntime.BYTE);
            default -> throw new IllegalArgumentException("Expected a numeric scalar: " + kind);
        };
    }

    static String publicNumericRead(Kind kind) {
        return switch (kind) {
            case Scalar.INTEGER -> "longValue";
            case Scalar.FLOAT -> "doubleValue";
            case Scalar.BYTE -> "byteValue";
            default -> throw new IllegalArgumentException("Expected a numeric scalar: " + kind);
        };
    }

    static boolean runtimeFloatUnion(Kind kind) {
        return runtimeUnionBox(kind) == Kind.FLOAT;
    }
    // Checked Result|Element with optional owner Absent in the verified reduce family.
    record CaseTest(Expr operand, Kind tested, boolean negative, Location location) implements Expr {
        public Kind type() { return Kind.BOOLEAN; }
    }
    record FinishedTest(Expr operand, Reference singleton, boolean negative, Location location) implements Expr {
        public Kind type() { return Kind.BOOLEAN; }
    }
    enum Scalar implements Kind { BYTE, CHARACTER, FLOAT, INTEGER, BOOLEAN, STRING, NULLABLE_STRING, NULL, VOID }
    enum Identity implements Kind { IDENTIFIABLE }
    enum Erased implements Kind { INSTANCE }
    enum Bottom implements Kind { INSTANCE }
    enum NonReturning implements Kind { INSTANCE }
    // Private closure transport for a captured mutable Integer binding.
    enum IntegerCell implements Kind { INSTANCE }
    // Both checked views use the private JVM Throwable reference carrier.
    enum ThrowableValue implements Kind { PRESENT, OPTIONAL }
    enum CaughtFailure implements Kind {
        OVERFLOW(LanguageRuntime.OVERFLOW_EXCEPTION), ASSERTION(LanguageRuntime.ASSERTION_ERROR),
        JVM_EXCEPTION("java.lang.Exception"), CEYLON_EXCEPTION(LanguageRuntime.EXCEPTION), JVM_THROWABLE("java.lang.Throwable");

        final String owner;
        CaughtFailure(String owner) { this.owner = owner; }
    }
    // Invocation-owned declaration identity, never a frontend model or source spelling.
    record Variable(String declaration, int position) implements Kind {}
    record Reference(String binding, List<Kind> arguments) implements Kind {
        Reference(String binding) { this(binding, List.of()); }
        Reference { arguments = List.copyOf(arguments); }
    }
    static final Reference FIXED_TUPLE = new Reference("$fixedTuple");
    static final OptionalReference OPTIONAL_FIXED_TUPLE = new OptionalReference(FIXED_TUPLE);
    static final Reference OBJECT = new Reference("java.lang.Object");
    static final Reference FIXED_TUPLE_CURSOR = new Reference("$fixedTupleCursor");
    record FixedTupleOwner(Reference sequence, Reference sequential, Reference empty, Reference iterator,
                           String index, String open, String next, String admitsNull, String cardinality, String publicTailCursor) {}
    // Logical applications are retained independently of their erased carriers.
    enum Projection { INVARIANT, IN, OUT }
    // Callable equality retains singleton Boolean types despite their shared primitive carrier.
    enum BooleanDomain { GENERAL, TRUE, FALSE }
    enum StreamAbsence { NONE, MAY_BE_EMPTY, NONEMPTY, OPEN }
    static final String PUBLIC_UNARY_CALLABLE = "$publicUnaryCallable";
    static final String STREAM_PERMITS_EMPTY = "$permitsEmpty";
    record Logical(Kind carrier, List<Logical> arguments, List<Projection> projections, BooleanDomain booleanDomain,
                   boolean presentStreamElement, StreamAbsence streamAbsence) {
        Logical(Kind carrier, List<Logical> arguments, List<Projection> projections) {
            this(carrier, arguments, projections, BooleanDomain.GENERAL, false, StreamAbsence.NONE);
        }
        Logical(Kind carrier, List<Logical> arguments) { this(carrier, arguments, List.of()); }
        Logical { arguments = List.copyOf(arguments); projections = List.copyOf(projections); }
    }
    record CallbackPack(Callable element) implements Kind {}
    record PackExpr(CallbackPack type, List<Expr> elements, Location location) implements Expr {
        PackExpr { elements = List.copyOf(elements); }
    }
    record Callable(String binding, Logical result, List<Logical> parameters, int requiredArity) implements Kind {
        Callable(String binding, Logical result, List<Logical> parameters) { this(binding, result, parameters, parameters.size()); }
        Callable { parameters = List.copyOf(parameters); }
        boolean ranged() { return requiredArity < parameters.size(); }
        boolean acceptsArity(int arity) { return requiredArity <= arity && arity <= parameters.size(); }
    }
    record Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                   boolean ownerCapture, Location location, Reference libraryOwner, List<Function> shorterBodies,
                   Expr nativeResultDescriptor, Expr nativeArgumentsDescriptor, Expr nativeTailElementDescriptor,
                   Expr resultNullability) {
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location, Reference libraryOwner, List<Function> shorterBodies,
                Expr nativeResultDescriptor, Expr nativeArgumentsDescriptor, Expr nativeTailElementDescriptor) {
            this(binding, signature, captures, body, ownerCapture, location, libraryOwner, shorterBodies,
                    nativeResultDescriptor, nativeArgumentsDescriptor, nativeTailElementDescriptor, null);
        }
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location, Reference libraryOwner, List<Function> shorterBodies,
                Expr nativeResultDescriptor, Expr nativeArgumentsDescriptor) {
            this(binding, signature, captures, body, ownerCapture, location, libraryOwner, shorterBodies,
                    nativeResultDescriptor, nativeArgumentsDescriptor, null);
        }
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location, Reference libraryOwner, List<Function> shorterBodies,
                Expr nativeResultDescriptor) {
            this(binding, signature, captures, body, ownerCapture, location, libraryOwner, shorterBodies,
                    nativeResultDescriptor, null);
        }
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location) {
            this(binding, signature, captures, body, ownerCapture, location, null);
        }
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location, Reference libraryOwner) {
            this(binding, signature, captures, body, ownerCapture, location, libraryOwner, List.of(), null);
        }
        Closure(String binding, Callable signature, List<Parameter> captures, Function body,
                boolean ownerCapture, Location location, Reference libraryOwner, List<Function> shorterBodies) {
            this(binding, signature, captures, body, ownerCapture, location, libraryOwner, shorterBodies, null);
        }
        Closure { captures = List.copyOf(captures); shorterBodies = List.copyOf(shorterBodies); }
    }
    // Deferred regions retain typed slots and captures, never frontend trees.
    enum ProducerSource { ITERATOR, OWNED_INDEXES }
    record Producer(String binding, Reference iterable, Reference iterator, String iteratorSlot, String nextSlot,
                    Reference finished, List<Parameter> captures, boolean ownerCapture, ProducerSource source, Expr initialization,
                    Parameter element, Expr recovery, Expr guard, Capture presence, Expr yielded, Location location,
                    Logical sourceApplication, Logical resultApplication, Expr elementNullability) {
        Producer { captures=List.copyOf(captures); }
    }
    record NativeListing(String box, Expr element, boolean nonempty, boolean spread, Reference libraryOwner) {}
    record ListedProducer(String binding, Reference iterable, Reference iterator, String iteratorSlot, String nextSlot,
                          Reference finished, List<Parameter> captures, boolean ownerCapture, List<Expr> values,
                          Location location, NativeListing nativeListing, Expr elementNullability) {
        ListedProducer { captures=List.copyOf(captures); values=List.copyOf(values); }
    }
    record State(String field, Kind type, boolean mutable, Location location, Function getter) {}
    static final String FIRST_ACCESS = "$FirstAccess";
    record TopLevelValue(String name, Function initializer, boolean stored) {}
    sealed interface SingletonOwnership permits SingletonHolder, FirstAccessObject {}
    enum SingletonHolder implements SingletonOwnership { INSTANCE }
    record FirstAccessObject(String sourceName) implements SingletonOwnership {}
    record SuperInvocation(List<Expr> arguments, List<Statement> prelude, Location location) {
        SuperInvocation { arguments = List.copyOf(arguments); prelude = List.copyOf(prelude); }
    }
    record ObjectType(Reference type, boolean formal, boolean abstractClass, Reference superclass,
                      List<Reference> interfaces, SuperInvocation superInvocation,
                      List<State> state, List<Parameter> parameters, List<Statement> initializer, List<Function> members,
                      StreamAbsence streamAbsence, Location location, SingletonOwnership singleton) {
        ObjectType(Reference type, boolean formal, boolean abstractClass, Reference superclass,
                   List<Reference> interfaces, SuperInvocation superInvocation, List<State> state, List<Parameter> parameters,
                   List<Statement> initializer, List<Function> members, StreamAbsence streamAbsence, Location location) {
            this(type, formal, abstractClass, superclass, interfaces, superInvocation, state, parameters, initializer,
                    members, streamAbsence, location, null);
        }
        boolean hasSingletonHolder() { return singleton == SingletonHolder.INSTANCE; }
        String singletonHolder() { return type.binding() + "$holder"; }
        ObjectType { interfaces = List.copyOf(interfaces); state = List.copyOf(state); parameters = List.copyOf(parameters); initializer = List.copyOf(initializer); members = List.copyOf(members); }
    }
    record ComparisonOwner(String name, ObjectType object) {}
    record Location(String source, int line, int column) {}
    record Region(List<Statement> statements, Expr value) {
        Region { statements = List.copyOf(statements); }
        boolean abrupt() { return value == null; }
    }
    sealed interface Expr {
        Kind type();
        Location location();
    }
    enum UnaryOperator {
        POSITIVE("+"), NEGATIVE("-"), NOT("!");
        final String symbol;
        UnaryOperator(String symbol) { this.symbol = symbol; }
    }
    enum BinaryOperator {
        ADD("+"), SUBTRACT("-"), MULTIPLY("*"), DIVIDE("/"), REMAINDER("%"),
        LESS("<"), GREATER(">"), LESS_EQUAL("<="), GREATER_EQUAL(">="),
        EQUAL("=="), NOT_EQUAL("!="), AND("&&"), OR("||");
        final String symbol;
        BinaryOperator(String symbol) { this.symbol = symbol; }
    }
    record IntegerLiteral(long value, Location location) implements Expr {
        public Kind type() { return Kind.INTEGER; }
    }
    record CharacterLiteral(int codePoint, Location location) implements Expr {
        public Kind type() { return Kind.CHARACTER; }
    }
    record FloatLiteral(double value, Location location) implements Expr {
        public Kind type() { return Kind.FLOAT; }
    }
    record NativeCall(Kind type, Kind owner, String method, List<Expr> arguments, Location location,
                      Long constantInteger) implements Expr {
        NativeCall(Kind type, Kind owner, String method, List<Expr> arguments, Location location) {
            this(type, owner, method, arguments, location, null);
        }
        NativeCall { arguments=List.copyOf(arguments); }
    }
    record BooleanLiteral(boolean value, Location location) implements Expr {
        public Kind type() { return Kind.BOOLEAN; }
    }
    record StringLiteral(String value, Location location) implements Expr {
        public Kind type() { return Kind.STRING; }
    }
    record NullLiteral(Location location) implements Expr {
        public Kind type() { return Kind.NULL; }
    }
    record LocalRead(Kind type, String binding, Location location) implements Expr {}
    record IntegerCellRead(String binding, Location location) implements Expr {
        public Kind type() { return Kind.INTEGER; }
    }
    record ThisExpr(Kind type, Location location) implements Expr {}
    record FieldRead(Kind type, String binding, Expr receiver, Location location) implements Expr {
        FieldRead(Kind type, String binding, Location location) { this(type, binding, null, location); }
    }
    record SingletonRead(Reference singleton, Location location) implements Expr {
        public Kind type() { return singleton; }
    }
    record UnaryExpr(Kind type, UnaryOperator operator, Expr operand, Location location) implements Expr {
        UnaryExpr { java.util.Objects.requireNonNull(operator); java.util.Objects.requireNonNull(operand); }
    }
    record BinaryExpr(Kind type, BinaryOperator operator, Expr left, Expr right, Location location) implements Expr {
        BinaryExpr {
            java.util.Objects.requireNonNull(operator);
            java.util.Objects.requireNonNull(left); java.util.Objects.requireNonNull(right);
        }
    }
    record IdentityExpr(Expr left, Expr right, Location location) implements Expr {
        public Kind type() { return Kind.BOOLEAN; }
    }
    record StringTemplate(List<Expr> parts, Location location) implements Expr {
        StringTemplate { parts = List.copyOf(parts); }
        public Kind type() { return Kind.STRING; }
    }
    record LineSeparator(Location location) implements Expr {
        @Override public Kind type() { return Kind.STRING; }
    }
    record PresentExpr(Expr operand, Location location) implements Expr {
        public Kind type() { return Kind.BOOLEAN; }
    }
    record SelectExpr(Kind type, Expr condition, Expr whenTrue, Expr whenFalse, Location location) implements Expr {}
    record ConstructExpr(Kind type, String binding, List<Expr> arguments, Location location) implements Expr {
        ConstructExpr { arguments = List.copyOf(arguments); }
    }
    record TupleExpr(List<Expr> prefix, List<Expr> nullable, Expr terminal, Location location) implements Expr {
        TupleExpr { prefix = List.copyOf(prefix); nullable = List.copyOf(nullable); }
        public Kind type() { return FIXED_TUPLE; }
    }
    record DirectCall(Kind type, String binding, List<Expr> arguments, Location location) implements Expr {
        DirectCall { arguments = List.copyOf(arguments); }
    }
    record NominalDescriptor(String owner, List<Expr> arguments, Location location) implements Expr {
        static final Reference TYPE = new Reference(LanguageRuntime.TYPE_DESCRIPTOR);
        NominalDescriptor { arguments = List.copyOf(arguments); }
        NominalDescriptor(String owner, Location location) { this(owner, List.of(), location); }
        public Kind type() { return TYPE; }
    }
    record RuntimeField(Kind type, String owner, String field, Location location) implements Expr {}
    record ObjectArray(List<Expr> elements, Location location) implements Expr {
        ObjectArray { elements = List.copyOf(elements); }
        public Kind type() { return Kind.ERASED; }
    }
    record DeferredFloat(Region body, Location location) implements Expr {
        static final Reference TYPE = new Reference("java.util.function.DoubleSupplier");
        public Kind type() { return TYPE; }
    }
    record RuntimeCall(Kind type, String owner, String method, List<Expr> arguments, Location location) implements Expr {
        RuntimeCall { arguments = List.copyOf(arguments); }
    }
    record PlatformAccess(Kind type, org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member target,
                          Expr receiver, List<Expr> arguments, Location location) implements Expr {
        PlatformAccess { arguments = List.copyOf(arguments); }
    }
    record MemberCall(Kind type, Expr receiver, String binding, List<Expr> arguments, Location location,
                      Kind storedResult) implements Expr {
        MemberCall(Kind type, Expr receiver, String binding, List<Expr> arguments, Location location) {
            this(type, receiver, binding, arguments, location, type);
        }

        MemberCall { java.util.Objects.requireNonNull(receiver); arguments = List.copyOf(arguments); }
    }
    record RuntimeMemberCall(Kind type, Expr receiver, String method, List<Expr> arguments, Location location) implements Expr {
        RuntimeMemberCall { arguments = List.copyOf(arguments); }
    }
    record SuperCall(Kind type, Reference owner, String binding, List<Expr> arguments, Location location) implements Expr {
        SuperCall { arguments = List.copyOf(arguments); }
    }
    record IndirectCall(Kind type, Expr callable, List<Expr> arguments, Location location) implements Expr {
        IndirectCall { java.util.Objects.requireNonNull(callable); arguments = List.copyOf(arguments); }
    }
    record ExternalStaticCall(Kind type, JavaStaticTarget target, List<Expr> arguments, Location location) implements Expr {
        ExternalStaticCall { java.util.Objects.requireNonNull(target); arguments = List.copyOf(arguments); }
    }
    record NumericCastExpr(Kind type, Expr operand, Location location) implements Expr {}
    record CharacterCast(Kind type, Expr operand, Location location) implements Expr {}
    record CastExpr(Kind type, Expr operand, Location location) implements Expr {}
    record PrintExpr(Expr operand, Location location) implements Expr {
        public Kind type() { return Kind.VOID; }
    }
    record RegionExpr(Region region, Location location) implements Expr {
        public Kind type() { return region.value().type(); }
    }
    record Capture(String binding, Expr value, Kind view, Kind other, Expr test) {
        Capture(String binding,Expr value,Kind present) { this(binding,value,present,Kind.NULL,null); }
    }
    // Each source loop owns one target; transfers retain that exact object.
    record RuntimeUnboxing(Reference owner, String method) {}
    static final class Loop {
        final int id;
        boolean tracksExhaustion;
        RuntimeUnboxing unboxing;
        String next;
        Reference finished;
        Loop(int id) { this.id = id; }
    }
    record IntegerSpan(Expr first, Expr last, boolean ascending, String binding) {}
    record Statement(String operation, String binding, Kind type, Expr expression,
                     List<Statement> body, List<Statement> alternative, Location location, List<Capture> captures, Loop loop,
                     IntegerSpan span) {
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location, Capture capture, Loop loop) {
            this(operation, binding, type, expression, body, alternative, location,
                    capture == null ? List.of() : List.of(capture), loop, null);
        }
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location, Capture capture) {
            this(operation, binding, type, expression, body, alternative, location, capture, null);
        }
        Statement(String operation, String binding, Kind type, Expr expression,
                  List<Statement> body, List<Statement> alternative, Location location) {
            this(operation, binding, type, expression, body, alternative, location, null);
        }
        Statement { body = List.copyOf(body); alternative = List.copyOf(alternative); captures = List.copyOf(captures); }
    }
    record Parameter(Kind type, String binding) {}

    static List<Statement> updateStatements(Expr old, LocalRead savedOld, Expr updated, LocalRead savedUpdate,
                                            String operation, String destination) {
        var at = savedOld.location();
        return List.of(new Statement("local", savedOld.binding(), savedOld.type(), old, List.of(), List.of(), at),
                new Statement("local", savedUpdate.binding(), savedUpdate.type(), updated, List.of(), List.of(), at),
                new Statement(operation, destination, null, savedUpdate, List.of(), List.of(), at));
    }
    enum BodyKind { ABSTRACT, IMPLEMENTED, OVERRIDABLE }
    // Dispatch slot and source implementation identity are deliberately independent.
    record Function(String binding, Kind result, List<Parameter> parameters,
                    List<Statement> body, Location location, BodyKind bodyKind, String implementation) {
        Function(String binding, Kind result, List<Parameter> parameters, List<Statement> body, Location location) {
            this(binding, result, parameters, body, location, BodyKind.IMPLEMENTED, binding);
        }
        Function { parameters = List.copyOf(parameters); body = List.copyOf(body); }
    }
    record NativeBox(Kind primitive, List<Reference> interfaces, List<Function> members) {
        NativeBox { interfaces=List.copyOf(interfaces); members=List.copyOf(members); }
    }
    record ArrayListCopy(Reference source, String sizeSlot, NativeArraySource.Body body) {}
    record ArrayListSlots(String size, String empty, String indexed) {}
    record ArrayPredicate(String slot, NativeArraySource.Body source) {}
    record ArrayElementRead(String slot, NativeArraySource.Body source) {}
    record ArraySlice(String slot, String sourceName, NativeArraySource.Body source) {}
    record ArrayOrdering(String slot, Callable callback, Reference comparison, Map<String, Reference> cases,
                         String mutationName, NativeArraySource.Body source, String storageName, NativeArraySource.Body storage,
                         ArrayOrderSnapshot snapshot) {
        ArrayOrdering { cases = Map.copyOf(cases); }
    }
    record ArrayOrderSnapshot(String slot, String copyName, NativeArraySource.Body copy, String cloneName,
                              NativeArraySource.Body cloneBody, NativeArraySource.Body body, Reference sequence,
                              Reference sequential, Reference empty) {}
    record ArrayOwner(Reference type, Reference iterable, Reference iterator, String iteratorSlot, String nextSlot,
                      Reference finished, Location constructor, Location empty, Location size, Location cursor, Location indexed,
                      Reference indexedList, List<ArrayListCopy> listCopies, Reference viewListInput, boolean retainsElementNullability,
                      ArrayListSlots listSlots, NativeArraySource.Body actualCopy,
                      Callable predicateType, List<ArrayPredicate> predicates, List<ArraySlice> slices, ArrayOrdering ordering,
                      List<ArrayElementRead> elementReads) {
        ArrayOwner {
            listCopies = List.copyOf(listCopies);
            predicates = List.copyOf(predicates);
            slices = List.copyOf(slices);
            elementReads = List.copyOf(elementReads);
        }
        static final String EMPTY = "$empty";
        static final String SIZE = "$size";
        static final String ITERATOR = "$iterator";
        static final String INDEXED = "$indexed";
    }
    static final String SEQUENCE_ADMITS_NULL = "$sequenceAdmitsNull";
    static final String CALLABLE_RESULT_ADMITS_NULL = "$callableResultAdmitsNull";
    record IterationRead(String publicSlot, String privateSlot, Kind physicalResult) {}
    record IterationBridge(String binding, Reference privateOwner, Reference privateCursor, String slot, String cursorBridge,
                           boolean toPublic, boolean cursor, boolean nonempty, Kind element, List<IterationRead> reads,
                           Reference privateEmpty) {
        IterationBridge { reads = List.copyOf(reads); }
    }
    record Application(List<Function> functions, String entry, List<ObjectType> objects, List<TopLevelValue> values,
                       List<Callable> signatures, List<Closure> closures, List<NativeBox> boxes, List<Producer> producers,
                       List<ListedProducer> listedProducers, ArrayOwner array, FixedTupleOwner fixedTuple,
                       boolean readsProcessArguments, List<IterationBridge> iterationBridges,
                       Reference privateIterationDispatch, Reference privateCursorDispatch) {
        Application(List<Function> functions, String entry, List<ObjectType> objects) {
            this(functions, entry, objects, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, null,
                    false, List.of(), null, null);
        }
        Application(List<Function> functions, String entry) { this(functions, entry, List.of()); }
        Application { functions = List.copyOf(functions); objects = List.copyOf(objects);
            values = List.copyOf(values);
            signatures = List.copyOf(signatures); closures = List.copyOf(closures); boxes=List.copyOf(boxes); producers=List.copyOf(producers);
            listedProducers=List.copyOf(listedProducers); iterationBridges=List.copyOf(iterationBridges); }
        boolean usesFirstAccess() {
            return values.stream().anyMatch(TopLevelValue::stored)
                    || objects.stream().anyMatch(object -> object.singleton() instanceof FirstAccessObject);
        }
    }
}
