import ceylon.language.Boolean;
import ceylon.language.Iterator;
import ceylon.language.ParseException;
import ceylon.language.false_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import ceylon.language.parseBoolean_;
import ceylon.language.true_;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.lang.reflect.ParameterizedType;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.java.language.AbstractArrayIterator;
import org.eclipse.ceylon.compiler.java.language.AbstractIterator;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class NominalRuntimeObserver {
    public static void main(String[] args) throws Exception {
        var yes = true_.get_();
        var no = false_.get_();
        require(Boolean.instance(true) == yes && Boolean.instance(false) == no, "Boolean cases");
        require(Boolean.parse("true") == yes && Boolean.parse("false") == no, "native parse");
        require(parseBoolean_.parseBoolean("true") == yes && parseBoolean_.parseBoolean("false") == no, "Ceylon parse");
        require(parseBoolean_.parseBooleanInternal("true") == yes && parseBoolean_.parseBooleanInternal("false") == no,
                "Ceylon string switch");
        require(yes.booleanValue() && !no.booleanValue(), "Boolean values");
        require(yes.toString().equals("true") && no.toString().equals("false"), "Boolean strings");
        require(yes.hashCode() == 1231 && no.hashCode() == 1237, "Boolean hashes");
        checkFailure(Boolean.parse("TRUE"));
        checkFailure(parseBoolean_.parseBooleanInternal("TRUE"));
        require(parseBoolean_.parseBoolean("TRUE") == null && parseBoolean_.parseBoolean(null) == null,
                "optional parser returns null for invalid and absent input");
        try {
            Boolean.parse(null);
            throw new AssertionError("Missing native null assertion");
        } catch (ceylon.language.AssertionError failure) {
            require("null argument in native code".equals(failure.getMessage()), "native null assertion");
        }
        require(roundTrip(yes) == yes && roundTrip(no) == no, "serialized singleton identity");

        var yesType = yes.$getType$();
        var noType = no.$getType$();
        require(Boolean.$TypeDescriptor$.getKlass() == Boolean.class, "Boolean descriptor owner");
        require(yesType.getKlass() == true_.class && noType.getKlass() == false_.class, "case descriptor owner");
        checkDescriptors(yesType, noType);
        checkIterators(yes, no, yesType, noType);
        checkAbi(Path.of(args[0]).toRealPath());
        System.out.println("nominal");
    }

    private static void checkDescriptors(TypeDescriptor yes, TypeDescriptor no) throws Exception {
        var first = TypeDescriptor.klass(Iterator.class, yes);
        var same = TypeDescriptor.klass(Iterator.class, TypeDescriptor.klass(true_.class));
        require(first.getKlass() == Iterator.class && first.arguments().equals(List.of(yes)), "application inspection");
        require(first.equals(same) && same.equals(first) && first.hashCode() == same.hashCode(), "structural equality");
        require(!first.equals(TypeDescriptor.klass(Iterator.class, no)), "sibling case applications");
        TypeDescriptor[] operands = {yes, no};
        var pair = TypeDescriptor.klass(Map.class, operands);
        operands[0] = no;
        require(pair.arguments().equals(List.of(yes, no)), "defensive argument snapshot");
        require(!pair.equals(TypeDescriptor.klass(Map.class, no, yes)), "argument order");
        fails(UnsupportedOperationException.class, () -> pair.arguments().clear());
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(Iterator.class));
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(true_.class, yes));
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(Iterator.class, yes, no));
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(int.class));
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(Boolean[].class));
        fails(IllegalArgumentException.class, () -> TypeDescriptor.klass(QualifiedMember.class));
        fails(NullPointerException.class, () -> TypeDescriptor.klass(null));
        fails(NullPointerException.class, () -> TypeDescriptor.klass(Iterator.class, (TypeDescriptor) null));
        URL jar = true_.class.getProtectionDomain().getCodeSource().getLocation();
        try (var foreign = new URLClassLoader(new URL[] {jar}, ClassLoader.getPlatformClassLoader())) {
            var peer = foreign.loadClass(true_.class.getName());
            require(peer != true_.class && peer.getName().equals(true_.class.getName()), "separate defining loader");
            require(!yes.equals(TypeDescriptor.klass(peer)), "owner identity includes defining loader");
            require(!first.equals(TypeDescriptor.klass(Iterator.class, TypeDescriptor.klass(peer))), "nested loader identity");
        }
    }

    final class QualifiedMember {}

    private static void checkIterators(true_ yes, false_ no, TypeDescriptor yesType, TypeDescriptor noType) {
        var empty = new AbstractIterator<true_>(yesType) {
            @Override public Object next() { return finished_.get_(); }
        };
        require(empty.$getType$().getKlass() == BaseIterator.class
                && empty.$getType$().arguments().getFirst() == yesType, "AbstractIterator argument forwarding");
        require(empty.next() == finished_.get_() && empty.next() == finished_.get_(), "AbstractIterator subclass exhaustion");
        var indices = new ArrayList<java.lang.Integer>();
        var values = List.<Boolean>of(no, yes);
        var element = TypeDescriptor.klass(Boolean.class);
        var array = new AbstractArrayIterator<Boolean>(element, 1, 2, -1) {
            @Override protected Boolean get(int index) {
                indices.add(index);
                return values.get(index);
            }
        };
        require(array.$getType$().getKlass() == BaseIterator.class
                && array.$getType$().arguments().getFirst() == element, "AbstractArrayIterator argument forwarding");
        require(array.next() == yes && array.next() == no, "reverse iteration");
        require(array.next() == finished_.get_() && array.next() == finished_.get_(), "stable shared Finished");
        require(indices.equals(List.of(1, 0)), "array index order and no read after exhaustion");
        require(!array.$getType$().equals(TypeDescriptor.klass(BaseIterator.class, noType)), "array element descriptor");
        fails(NullPointerException.class, () -> new AbstractIterator<true_>(null) {
            @Override public Object next() { return finished_.get_(); }
        });
    }

    private static void checkAbi(Path runtime) throws Exception {
        var abstractAnnotation = ceylon.language.AbstractAnnotation$annotation$.class;
        var staticAnnotation = ceylon.language.StaticAnnotation$annotation$.class;
        for (var owner : List.of(Boolean.class, true_.class, false_.class, parseBoolean_.class, ParseException.class,
                BaseIterator.class, Iterator.class, finished_.class, TypeDescriptor.class, ReifiedType.class, CaseTypes.class,
                AbstractIterator.class, AbstractArrayIterator.class, abstractAnnotation, staticAnnotation)) {
            require(Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(runtime),
                    "owner loaded from explicit product: " + owner.getName());
        }
        require(Set.of(abstractAnnotation.getAnnotation(Target.class).value())
                .equals(Set.of(ElementType.TYPE, ElementType.CONSTRUCTOR, ElementType.METHOD)),
                "abstract annotation targets");
        require(Set.of(staticAnnotation.getAnnotation(Target.class).value())
                .equals(Set.of(ElementType.TYPE, ElementType.METHOD, ElementType.PARAMETER)), "static annotation targets");
        require(Boolean.class.isAnnotationPresent(abstractAnnotation)
                && Boolean.class.getMethod("parse", String.class).isAnnotationPresent(staticAnnotation), "native annotation linkage");
        require(List.of(Boolean.class.getAnnotation(CaseTypes.class).value())
                .equals(List.of("ceylon.language::true", "ceylon.language::false")), "case metadata");
        var applied = (ParameterizedType) BaseIterator.class.getGenericInterfaces()[0];
        require(applied.getRawType() == Iterator.class
                && applied.getActualTypeArguments()[0].equals(BaseIterator.class.getTypeParameters()[0]), "generic BaseIterator ABI");
        for (var owner : List.of(AbstractIterator.class, AbstractArrayIterator.class)) {
            var parent = (ParameterizedType) owner.getGenericSuperclass();
            require(parent.getRawType() == BaseIterator.class
                    && parent.getActualTypeArguments()[0].equals(owner.getTypeParameters()[0]), "native generic superclass");
        }
        require(Iterator.class.getMethod("next").getReturnType() == Object.class
                && AbstractArrayIterator.class.getMethod("next").getReturnType() == Object.class, "erased iterator result");
        AbstractIterator.class.getConstructor(TypeDescriptor.class);
        AbstractArrayIterator.class.getConstructor(TypeDescriptor.class, int.class, int.class, int.class);
        require(ParseException.class.getSuperclass() == ceylon.language.Exception.class, "Ceylon ParseException superclass");
        ParseException.class.getConstructor(String.class);
    }

    private static Object roundTrip(Object value) throws Exception {
        var serialized = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(serialized)) { output.writeObject(value); }
        try (var input = new ObjectInputStream(new ByteArrayInputStream(serialized.toByteArray()))) {
            return input.readObject();
        }
    }

    private static void checkFailure(Object value) {
        require(value instanceof ParseException failure && "illegal format for Boolean".equals(failure.getMessage()), "parse failure");
    }

    private static void fails(Class<? extends Throwable> type, Runnable action) {
        try { action.run(); }
        catch (Throwable failure) {
            if (type.isInstance(failure)) return;
            throw new AssertionError("Expected " + type.getName(), failure);
        }
        throw new AssertionError("Expected " + type.getName());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
