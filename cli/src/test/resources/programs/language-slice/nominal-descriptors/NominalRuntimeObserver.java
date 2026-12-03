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
import java.lang.reflect.ParameterizedType;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
        require(parseBoolean_.parseBoolean(ceylon.language.String.instance("true")) == yes && parseBoolean_.parseBoolean(ceylon.language.String.instance("false")) == no, "Ceylon parse");
        require(yes.booleanValue() && !no.booleanValue(), "Boolean values");
        require(yes.toString().equals("true") && no.toString().equals("false"), "Boolean strings");
        require(yes.hashCode() == 1231 && no.hashCode() == 1237, "Boolean hashes");
        checkFailure(Boolean.parse("TRUE"));
        require(parseBoolean_.parseBoolean(ceylon.language.String.instance("TRUE")) == null && parseBoolean_.parseBoolean(null) == null,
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
        require(((TypeDescriptor.Class) Boolean.$TypeDescriptor$).getKlass() == Boolean.class, "Boolean descriptor owner");
        require(((TypeDescriptor.Class) yesType).getKlass() == true_.class && ((TypeDescriptor.Class) noType).getKlass() == false_.class, "case descriptor owner");
        checkDescriptors(yesType, noType);
        checkIterators(yes, no, yesType, noType);
        checkAbi(Path.of(args[0]).toRealPath(), Path.of(args[2]).toRealPath());
        System.out.println("nominal");
    }

    private static void checkDescriptors(TypeDescriptor yes, TypeDescriptor no) throws Exception {
        var first = TypeDescriptor.klass(Iterator.class, yes);
        var same = TypeDescriptor.klass(Iterator.class, TypeDescriptor.klass(true_.class));
        require(((TypeDescriptor.Class) first).getKlass() == Iterator.class && List.of(((TypeDescriptor.Class) first).getTypeArguments()).equals(List.of(yes)), "application inspection");
        require(first.equals(same) && same.equals(first) && first.hashCode() == same.hashCode(), "structural equality");
        require(!first.equals(TypeDescriptor.klass(Iterator.class, no)), "sibling case applications");
        require(!TypeDescriptor.klass(Map.class, yes, no).equals(TypeDescriptor.klass(Map.class, no, yes)), "argument order");
        URL jar = true_.class.getProtectionDomain().getCodeSource().getLocation();
        try (var foreign = new URLClassLoader(new URL[] {jar}, ClassLoader.getPlatformClassLoader())) {
            var peer = foreign.loadClass(true_.class.getName());
            require(peer != true_.class && peer.getName().equals(true_.class.getName()), "separate defining loader");
            require(!yes.equals(TypeDescriptor.klass(peer)), "owner identity includes defining loader");
            require(!first.equals(TypeDescriptor.klass(Iterator.class, TypeDescriptor.klass(peer))), "nested loader identity");
        }
    }

    private static void checkIterators(true_ yes, false_ no, TypeDescriptor yesType, TypeDescriptor noType) {
        var empty = new AbstractIterator<true_>(yesType) {
            @Override public Object next() { return finished_.get_(); }
        };
        require(((TypeDescriptor.Class) empty.$getType$()).getKlass() == BaseIterator.class
                && ((TypeDescriptor.Class) empty.$getType$()).getTypeArgument(0) == yesType, "AbstractIterator argument forwarding");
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
        require(((TypeDescriptor.Class) array.$getType$()).getKlass() == BaseIterator.class
                && ((TypeDescriptor.Class) array.$getType$()).getTypeArgument(0) == element, "AbstractArrayIterator argument forwarding");
        require(array.next() == yes && array.next() == no, "reverse iteration");
        require(array.next() == finished_.get_() && array.next() == finished_.get_(), "stable shared Finished");
        require(indices.equals(List.of(1, 0)), "array index order and no read after exhaustion");
        require(!array.$getType$().equals(TypeDescriptor.klass(BaseIterator.class, noType)), "array element descriptor");

    }

    private static void checkAbi(Path runtime, Path model) throws Exception {
        var abstractAnnotation = ceylon.language.AbstractAnnotation$annotation$.class;
        var staticAnnotation = ceylon.language.StaticAnnotation$annotation$.class;
        for (var owner : List.of(Boolean.class, true_.class, false_.class, parseBoolean_.class, ParseException.class,
                BaseIterator.class, Iterator.class, finished_.class, TypeDescriptor.class, ReifiedType.class,
                AbstractIterator.class, AbstractArrayIterator.class, abstractAnnotation, staticAnnotation)) {
            require(Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).equals(runtime),
                    "owner loaded from explicit product: " + owner.getName());
        }
        require(Path.of(CaseTypes.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(model), "case metadata owner");
        require(List.of(Boolean.class.getAnnotation(CaseTypes.class).value())
                .equals(List.of("ceylon.language::true", "ceylon.language::false")), "case metadata");
        var applied = java.util.Arrays.stream(BaseIterator.class.getGenericInterfaces())
                .filter(ParameterizedType.class::isInstance).map(ParameterizedType.class::cast)
                .filter(parent -> parent.getRawType() == Iterator.class).findFirst().orElseThrow();
        require(applied.getActualTypeArguments()[0].equals(BaseIterator.class.getTypeParameters()[0]), "generic BaseIterator ABI");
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

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
