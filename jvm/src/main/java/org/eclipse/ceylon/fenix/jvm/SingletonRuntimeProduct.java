package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNullRuntime;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

/** Public projection of the checked source-defined Singleton and its captured iterator object. */
final class SingletonRuntimeProduct {
    static final String BINDINGS = "singleton-bindings.tsv";
    private static final String OMITTED_MEMBERS = """
            Singleton members outside %s	Other source refinements, including %s, are outside this projection
            Singleton.string and iterator object string	String interpolation, stringify and outer.string are outside the projection
            Singleton serializable annotation and serialization hooks	The emitted projection has no Ceylon or Java serialization implementation
            Singleton documentation, tagged and unselected annotations	Selected implementation and the generic JVM linkage are retained
            """;
    static final String OMISSIONS = """
            Singleton Element applications outside Integer	The compiler and public constructor admit the closed nonnullable Integer application
            """ + omittedMembers(false);
    static final String FLOAT_BINDINGS = "float-singleton-bindings.tsv";
    static final String FLOAT_RECORD = """
            source	owner	member	logical-signature
            language/src/ceylon/language/Singleton.ceylon	ceylon.language.Singleton	<init>	(Float) -> Singleton<Float>
            language/src/ceylon/language/Singleton.ceylon	ceylon.language.Singleton	getFirst	Float
            language/src/ceylon/language/Singleton.ceylon	ceylon.language.Singleton	iterator	() -> Iterator<Float>
            language/src/ceylon/language/Singleton.ceylon	ceylon.language.Singleton$Cursor	next	() -> Float|Finished
            """;
    static final String BYTE_BINDINGS = "byte-singleton-bindings.tsv";
    static final String BYTE_RECORD = FLOAT_RECORD.replace("Float", "Byte");
    static final String OPTIONAL_BINDINGS = "optional-descriptor-bindings.tsv";
    private SingletonRuntimeProduct() {}

    private static String omittedMembers(boolean map) {
        return OMITTED_MEMBERS.formatted(map ? "first, size, rest, getFromFirst, iterator and map"
                : "first, size, rest, getFromFirst and iterator", map ? "indexed" : "indexed and map");
    }

    static String optionalOmissions(boolean map) {
        return """
                Singleton Element applications outside Integer and Integer?	Public construction admits only the checked Integer and Integer|Null applications
                """ + omittedMembers(map) + """
                Descriptor unions other than Integer|Null	Nested or larger unions, general intersections, variance overrides and tuple descriptors remain outside this projection
                Null metadata and inherited language operations	The single null value uses JVM null and the abstract class supplies nominal identity
                """;
    }

    static String emit(VerifiedSequences checked, Map<String, String> generated, boolean optional, boolean map, boolean iterable,
            boolean character, boolean floating, boolean bytes) {
        var indexed = checked.indexed();
        var owner = indexed.singleton();
        var unit = owner.declaration().getUnit();
        var element = indexed.element();
        var captured = indexed.captured();
        var sequence = unit.getSequenceDeclaration();
        require(owner.declaration().isShared() && owner.declaration().isFinal()
                && owner.declaration().getType().getSupertype(sequence).isExactly(
                        sequence.appliedType(null, List.of(element.getType()))), "Sequence application");
        var first = (Tree.AttributeDeclaration) body(owner, "first");
        var size = (Tree.AttributeDeclaration) body(owner, "size");
        var rest = (Tree.AttributeDeclaration) body(owner, "rest");
        var fromFirst = (Tree.MethodDeclaration) body(owner, "getFromFirst");
        var index = fromFirst.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var choose = (Tree.IfExpression) fromFirst.getSpecifierExpression().getExpression().getTerm();
        var condition = (Tree.BooleanCondition) choose.getIfClause().getConditionList().getConditions().getFirst();
        var equality = (Tree.EqualOp) condition.getExpression().getTerm();
        require(first.getDeclarationModel().isActual() && first.getDeclarationModel().getType().isExactly(element.getType())
                && read(first.getSpecifierOrInitializerExpression().getExpression().getTerm(), captured), "first");
        var count = size.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(size.getDeclarationModel().isActual() && size.getDeclarationModel().getType().isExactly(unit.getIntegerType())
                && count instanceof Tree.NaturalLiteral one && one.getText().equals("1"), "size");
        require(rest.getDeclarationModel().isActual() && rest.getDeclarationModel().getType().isExactly(unit.getEmptyType())
                && rest.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.Tuple empty
                && empty.getSequencedArgument() == null, "rest");
        require(fromFirst.getDeclarationModel().getRefinedDeclaration()
                    == unit.getListDeclaration().getDirectMember("getFromFirst", null, false).getRefinedDeclaration()
                && fromFirst.getDeclarationModel().getType().isExactly(unit.getOptionalType(element.getType()))
                && index.getType().isExactly(unit.getIntegerType())
                && choose.getIfClause().getConditionList().getConditions().size() == 1
                && read(equality.getLeftTerm(), index) && equality.getRightTerm() instanceof Tree.NaturalLiteral zero
                && zero.getText().equals("0") && read(choose.getIfClause().getExpression().getTerm(), captured)
                && read(choose.getElseClause().getExpression().getTerm(), unit.getNullValueDeclaration()), "getFromFirst");

        var cursor = indexed.cursor();
        var finished = ((Tree.BaseMemberExpression) cursor.exhausted().getExpression().getTerm()).getDeclaration().getName();
        var state = cursor.done().getDeclarationModel().getName();
        var constructionCheck = optional ? """
                        var integer = TypeDescriptor.klass(Integer.class);
                        var nullable = TypeDescriptor.union(integer, TypeDescriptor.klass(Null.class));
                        if (!(integer.equals(elementType) && %1$s instanceof Integer
                                || nullable.equals(elementType) && (%1$s == null || %1$s instanceof Integer)))
                            throw new IllegalArgumentException("Singleton requires an Integer or Integer? descriptor and matching payload");
                """.formatted(captured.getName()).stripTrailing() : """
                        if (!TypeDescriptor.klass(Integer.class).equals(elementType) || !(%1$s instanceof Integer))
                            throw new IllegalArgumentException("Singleton requires an Integer box and its nominal descriptor");
                """.formatted(captured.getName()).stripTrailing();
        if (character) constructionCheck = constructionCheck
                .replace("|| nullable.equals", "|| TypeDescriptor.klass(Character.class).equals(elementType) && %1$s instanceof Character\n"
                        .formatted(captured.getName()) + "                || nullable.equals")
                .replace("an Integer or Integer? descriptor", "an Integer, Integer? or Character descriptor");
        if (floating) constructionCheck = constructionCheck
                .replace("|| nullable.equals", "|| Float.$TypeDescriptor$.equals(elementType) && %1$s instanceof Float\n"
                        .formatted(captured.getName()) + "                || nullable.equals")
                .replace("an Integer, Integer? or Character descriptor", "an Integer, Integer?, Character or Float descriptor");
        if (bytes) constructionCheck = constructionCheck
                .replace("|| nullable.equals", "|| Byte.$TypeDescriptor$.equals(elementType) && %1$s instanceof Byte\n"
                        .formatted(captured.getName()) + "                || nullable.equals")
                .replace("an Integer, Integer?, Character or Float descriptor", "an Integer, Integer?, Character, Float or Byte descriptor");
        generated.put("ceylon/language/Singleton.java", """
                package ceylon.language;

                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class Singleton<%1$s> implements Sequence<%1$s>, ReifiedType%9$s {
                    private final TypeDescriptor $reified$Element;
                    private final %1$s %2$s;

                    public Singleton(TypeDescriptor elementType, %1$s %2$s) {
                %7$s
                        this.$reified$Element = elementType;
                        this.%2$s = %2$s;
                    }

                    public TypeDescriptor $getType$() {
                        return TypeDescriptor.klass(Singleton.class, $reified$Element);
                    }

                    public %1$s getFirst() { return %2$s; }
                    public long getSize() { return %3$s; }

                    @SuppressWarnings("unchecked")
                    public Sequential<%1$s> getRest() {
                        // The checked [] result is Sequential<Nothing>, covariant in Ceylon.
                        return (Sequential<%1$s>) (Sequential<?>) empty_.get_();
                    }

                    public %1$s getFromFirst(long %4$s) { return %4$s == 0 ? %2$s : null; }

                    public Iterator<%1$s> iterator() { return new Cursor<>($reified$Element, %2$s); }

                    private static final class Cursor<%1$s> extends BaseIterator<%1$s> {
                        private final %1$s %2$s;
                        private boolean %5$s = false;

                        private Cursor(TypeDescriptor elementType, %1$s %2$s) {
                            super(elementType);
                            this.%2$s = %2$s;
                        }

                        public Object next() {
                            if (%5$s) {
                                return %6$s_.get_();
                            } else {
                                %5$s = true;
                                return %2$s;
                            }
                        }
                    }
                %8$s}
                """.formatted(element.getName(), captured.getName(), count.getText(), index.getName(), state, finished,
                        constructionCheck, map ? mapSpecifier(owner, captured, iterable) : "",
                        iterable ? ", Iterable<" + element.getName() + ", java.lang.Void>" : ""));
        return """
                source	selection	owner	member	logical-signature
                language/src/ceylon/language/Singleton.ceylon	captured initializer	ceylon.language.Singleton	<init>	<Element>(Element) -> Singleton<Element>
                language/src/ceylon/language/Singleton.ceylon	original selected refinements	ceylon.language.Singleton	getFirst,getSize,getRest,getFromFirst	Element,Integer,Empty,(Integer) -> Element?
                language/src/ceylon/language/Singleton.ceylon	original object expression	ceylon.language.Singleton	iterator	() -> Iterator<Element>
                language/src/ceylon/language/Singleton.ceylon	iterator captured element and independent Boolean done	ceylon.language.Singleton$Cursor	next	() -> Element|Finished
                language/src/ceylon/language/List.ceylon	inherited checked delegation to getFromFirst	ceylon.language.List	get	(Integer) -> Element?
                """;
    }

    static String emitNull(VerifiedNullRuntime checked, Map<String, String> generated, boolean reified) {
        var name = checked.owner().getName();
        generated.put("ceylon/language/" + name + ".java", """
                package ceylon.language;

                /** The type of the one language value carried as JVM null. */
                public abstract class %s {
                %s    private %s() {}
                }
                """.formatted(name, reified ? """
                    public static final org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor $TypeDescriptor$ =
                            org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor.klass(Null.class);
                """ : "", name));
        return """
                selection	owner	member	logical-signature
                checked Null and its single null case	ceylon.language.Null	class	Null
                bounded descriptor projection	org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor	union	(Integer,Null) or (Null,Integer) -> Integer|Null
                retained checked application	ceylon.language.Singleton	$getType$	Singleton<Integer?>
                retained captured application	ceylon.language.impl.BaseIterator	$getType$	BaseIterator<Integer?>
                """;
    }

    private static Tree.Statement body(VerifiedSequences.Owner owner, String name) {
        var declaration = owner.declaration().getDirectMember(name, null, false);
        return ((Tree.ClassDefinition) owner.syntax()).getClassBody().getStatements().stream()
                .filter(statement -> VerifiedSequences.declaration(statement) == declaration).findFirst().orElseThrow();
    }

    private static boolean read(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static String mapSpecifier(VerifiedSequences.Owner owner, org.eclipse.ceylon.model.typechecker.model.Declaration captured, boolean iterable) {
        var map = owner.declaration().getDirectMember("map", null, false);
        var syntax = ((Tree.ClassDefinition) owner.syntax()).getClassBody().getStatements().stream()
                .filter(statement -> VerifiedSequences.declaration(statement) == map)
                .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
        return JavaEmitter.emitProjectionSpecifier(syntax, captured, iterable);
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var singleton = loader.loadClass(LanguageRuntime.SINGLETON_CLASS);
        var sequence = loader.loadClass(LanguageRuntime.SEQUENCE);
        var list = loader.loadClass(LanguageRuntime.LIST);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        var item = integer.getMethod("instance", long.class).invoke(null, 42L);
        var element = descriptor.getMethod("klass", Class.class, descriptor.arrayType())
                .invoke(null, integer, java.lang.reflect.Array.newInstance(descriptor, 0));
        var value = singleton.getConstructor(descriptor, Object.class).newInstance(element, item);
        var type = singleton.getMethod("$getType$").invoke(value);
        require(sequence.isInstance(value)
                && descriptor.getMethod("getKlass").invoke(type) == singleton
                && descriptor.getMethod("arguments").invoke(type).equals(List.of(element))
                && sequence.getMethod("getFirst").invoke(value) == item
                && singleton.getMethod("getSize").invoke(value).equals(1L)
                && list.getMethod("get", long.class).invoke(value, 0L) == item, "JVM binding");
    }

    static void verifyOptional(ClassLoader loader) throws ReflectiveOperationException {
        var singleton = loader.loadClass(LanguageRuntime.SINGLETON_CLASS);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        var nil = loader.loadClass(LanguageRuntime.NULL_CLASS);
        var descriptorArray = descriptor.arrayType();
        var klass = descriptor.getMethod("klass", Class.class, descriptorArray);
        var noArguments = java.lang.reflect.Array.newInstance(descriptor, 0);
        var intType = klass.invoke(null, integer, noArguments);
        var nilType = klass.invoke(null, nil, noArguments);
        var alternatives = java.lang.reflect.Array.newInstance(descriptor, 2);
        java.lang.reflect.Array.set(alternatives, 0, nilType);
        java.lang.reflect.Array.set(alternatives, 1, intType);
        var optional = descriptor.getMethod("union", descriptorArray).invoke(null, alternatives);
        var value = singleton.getConstructor(descriptor, Object.class).newInstance(optional, null);
        var cursor = singleton.getMethod("iterator").invoke(value);
        var next = loader.loadClass(LanguageRuntime.ITERATOR).getMethod("next");
        var finished = loader.loadClass(LanguageRuntime.SINGLETON).getMethod("get_").invoke(null);
        var arguments = descriptor.getMethod("arguments");
        require(arguments.invoke(singleton.getMethod("$getType$").invoke(value)).equals(List.of(optional))
                && arguments.invoke(loader.loadClass("ceylon.language.impl.BaseIterator").getMethod("$getType$").invoke(cursor))
                        .equals(List.of(optional))
                && next.invoke(cursor) == null && next.invoke(cursor) == finished && next.invoke(cursor) == finished,
                "optional JVM binding");
    }

    static void verifyFloat(ClassLoader loader) throws ReflectiveOperationException {
        verifyNumeric(loader, LanguageRuntime.FLOAT, double.class, -0.0);
    }

    static void verifyByte(ClassLoader loader) throws ReflectiveOperationException {
        verifyNumeric(loader, LanguageRuntime.BYTE, byte.class, (byte) -1);
    }

    private static void verifyNumeric(ClassLoader loader, String binary, Class<?> primitive, Object payload)
            throws ReflectiveOperationException {
        var singleton = loader.loadClass(LanguageRuntime.SINGLETON_CLASS);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var numeric = loader.loadClass(binary);
        var element = numeric.getField("$TypeDescriptor$").get(null);
        var item = numeric.getMethod("instance", primitive).invoke(null, payload);
        var value = singleton.getConstructor(descriptor, Object.class).newInstance(element, item);
        var cursor = singleton.getMethod("iterator").invoke(value);
        var next = loader.loadClass(LanguageRuntime.ITERATOR).getMethod("next");
        var finished = loader.loadClass(LanguageRuntime.SINGLETON).getMethod("get_").invoke(null);
        var arguments = descriptor.getMethod("arguments");
        require(arguments.invoke(singleton.getMethod("$getType$").invoke(value)).equals(List.of(element))
                && arguments.invoke(loader.loadClass("ceylon.language.impl.BaseIterator").getMethod("$getType$").invoke(cursor))
                        .equals(List.of(element))
                && singleton.getMethod("getFirst").invoke(value) == item && next.invoke(cursor) == item
                && next.invoke(cursor) == finished && next.invoke(cursor) == finished, binary + " JVM binding");
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected checked Singleton " + location);
    }
}
