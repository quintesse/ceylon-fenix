import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Character;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.List;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.emptyIterator_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.meta.declaration.InterfaceDeclaration;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.Type;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.typeLiteral_;
import consumer.AppliedInterfaceCalls;
import java.util.Arrays;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.InterfaceImpl;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class AppliedInterfaceActuals {
    public static Object[] verify() throws Exception {
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, AppliedInterfaceActuals.class.getClassLoader());
        var descriptor = TypeDescriptor.klass(Iterator.class, TypeDescriptor.NothingType);
        var actual = (InterfaceImpl<?>) method(program, Type.class).invoke(null);
        var independent = (InterfaceImpl<?>) typeLiteral_.typeLiteral(descriptor);
        var declaration = actual.getDeclaration();
        var declaredIterator = (InterfaceDeclaration) method(program, InterfaceDeclaration.class).invoke(null);
        var bottom = nothingType_.get_();
        var receiver = emptyIterator_.get_();
        var character = Character.instance('x');
        var calls = new AppliedInterfaceCalls();
        check(actual != independent && actual.equals(independent) && independent.equals(actual)
                && actual.hashCode() == independent.hashCode() && actual.getDeclaration() == independent.getDeclaration()
                && declaration == declaredIterator && declaration == Metamodel.getInterfaceDeclaration(Iterator.class)
                && declaration.getName().equals("Iterator") && declaration.getQualifiedName().equals("ceylon.language::Iterator")
                && declaration.toString().equals("interface ceylon.language::Iterator")
                && actual.toString().equals("ceylon.language::Iterator<Nothing>"), "ordinary literal and distinct structural wrappers");
        check(method(program, String.class, Type.class).invoke(null, actual).equals("ceylon.language::Iterator")
                && (boolean) method(program, boolean.class, Type.class).invoke(null, actual)
                && !(boolean) method(program, boolean.class).invoke(null)
                && ((Type<?>) method(program, Type.class, Type.class).invoke(null, actual)).exactly(actual)
                && Metamodel.isRegisteredAppliedInterface(actual, descriptor)
                && !Metamodel.isRegisteredAppliedInterface(actual, TypeDescriptor.klass(Iterator.class, TypeDescriptor.klass(Character.class))),
                "checked ordinary reified narrowing and positive instance");
        var model = calls.model(actual);
        var declared = calls.declared(model);
        var generic = calls.generic(actual);
        check(model == actual && declared == actual && generic == actual && calls.type(actual) == actual
                && calls.interfaceDeclaration(actual) == declaration && calls.modelDeclaration(model) == declaration
                && calls.declaredDeclaration(declared) == declaration && calls.modelContainer(model) == null
                && calls.declaredContainer(declared) == null, "real covariant faces and top-level container bridges");

        var element = declaration.getTypeParameterDeclaration("Element");
        var applied = Metamodel.getModel(actual);
        var object = Metamodel.getProducedType(receiver);
        check(actual.$getType$().arguments().getFirst().equals(descriptor) && Metamodel.getTypeDescriptor(receiver).getKlass() == emptyIterator_.class
                && object.getDeclaration().isAnonymous() && object.getDeclaration().getSatisfiedTypes().getFirst().isExactly(applied)
                && element.getContainer() == declaration && element.getVariance() == covariant_.get_() && !element.getDefaulted()
                && calls.parameter(declaration) == element && calls.ownerPackage(declaration) == declaration.getContainingPackage(),
                "registered anonymous class and actual interface parameter");
        var arguments = calls.arguments(generic);
        var variations = calls.variances(generic);
        var pair = (Tuple<?, ?, ?>) variations.get(element);
        check(arguments == actual.getTypeArguments() && variations == actual.getTypeArgumentWithVariances()
                && arguments.getSize() == 1 && variations.getSize() == 1 && arguments.get(element) == bottom
                && pair.getFromFirst(0) == bottom && pair.getFromFirst(1) == invariant_.get_()
                && calls.argumentsList(generic).getFromFirst(0) == bottom && calls.varianceList(generic).getFromFirst(0) == pair
                && calls.directArguments(actual) == arguments && calls.directVariances(actual) == variations
                && calls.directArgumentsList(actual).getFromFirst(0) == bottom && calls.directVarianceList(actual).getFromFirst(0) == pair
                && independent.getTypeArgumentWithVariances().get(element) != pair
                && independent.getTypeArgumentWithVariances().get(element).equals(pair)
                && variations.hashCode() == independent.getTypeArgumentWithVariances().hashCode(),
                "production Generic views, shallow tuple identity and structural map equality");
        check(calls.containsEmpty(actual) && !calls.containsCharacter(actual, 'x') && !calls.containsNull(actual)
                && actual.typeOf(receiver) && !actual.typeOf(character) && receiver.next() == finished_.get_()
                && !actual.typeOf(null) && calls.unionSelf(actual).exactly(actual)
                && actual.exactly(independent) && calls.exactly(actual, independent)
                && actual.supertypeOf(independent) && actual.subtypeOf(independent)
                && actual.supertypeOf(bottom) && !actual.subtypeOf(bottom) && !actual.exactly(bottom)
                && actual.union(TypeDescriptor.NothingType, bottom).exactly(actual)
                && actual.intersection(TypeDescriptor.NothingType, bottom) == bottom
                && actual.union(descriptor, independent).exactly(actual)
                && actual.intersection(descriptor, independent).exactly(actual),
                "actual semantic Type relations and canonical bottom");
        var integer = TypeDescriptor.klass(Integer.class);
        var nullable = TypeDescriptor.union(integer, ceylon.language.Null.$TypeDescriptor$);
        var withNull = Tuple.pair(integer, nullable, Integer.instance(17), null);
        var equal = Tuple.pair(integer, nullable, Integer.instance(17), null);
        var reversed = Tuple.pair(nullable, integer, null, Integer.instance(17));
        check(withNull != equal && withNull.equals(equal) && withNull.hashCode() == equal.hashCode()
                && !withNull.equals(reversed) && !withNull.equals(ceylon.language.String.instance("17"))
                && withNull.getHash() == (31L + Integer.instance(17).hashCode()) * 31,
                "checked ordered nullable List equality and long hash");
        var number = Integer.instance(137);
        var tuple = Tuple.pair(integer, integer, number, number);
        var array = new Array<>(integer, Array.ofSize_, 2, number);
        var longer = new Array<>(integer, Array.ofSize_, 3, number);
        var sequence = new ArraySequence<>(integer, array);
        equalList(tuple, array);
        equalList(tuple, sequence);
        equalList(tuple, longer.getRest());
        equalList(tuple, sequence.getReversed());
        equalList(tuple, new ArraySequence<>(integer, longer).getRest());
        equalList(tuple.getRest(), new Singleton<>(integer, number));
        equalList(empty_.get_(), new Array<Integer>(integer, Array.ofSize_, 0, number));
        var absent = Tuple.pair(nullable, nullable, null, null);
        equalList(absent, new ArraySequence<>(nullable, new Array<Integer>(nullable, Array.ofSize_, 2, null)));
        equalList(absent.getRest(), new Singleton<>(nullable, (Integer) null));
        var characterType = TypeDescriptor.klass(Character.class);
        var characters = Tuple.pair(characterType, characterType, character, character);
        var text = ceylon.language.String.instance("xx");
        check(!characters.equals(text) && !text.equals(characters), "String exclusion in both directions");
        return new Object[]{actual, declaration, element, receiver};
    }

    private static void equalList(List<?> left, List<?> right) {
        check(left != right && left.equals(right) && right.equals(left) && left.hashCode() == right.hashCode(),
                "reciprocal List equality and hashing: " + left.getClass().getName() + " / " + right.getClass().getName());
    }

    private static java.lang.reflect.Method method(Class<?> owner, Class<?> result, Class<?>... arguments) {
        var method = Arrays.stream(owner.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == result
                && Arrays.equals(candidate.getParameterTypes(), arguments)).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
