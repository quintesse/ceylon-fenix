import ceylon.language.Character;
import ceylon.language.Iterator;
import ceylon.language.Singleton;
import ceylon.language.empty_;
import ceylon.language.meta.declaration.ClassDeclaration;
import ceylon.language.meta.declaration.InterfaceDeclaration;
import ceylon.language.meta.declaration.OpenClassOrInterfaceType;
import ceylon.language.meta.declaration.OpenClassType;
import ceylon.language.meta.declaration.OpenInterfaceType;
import ceylon.language.meta.declaration.OpenType;
import ceylon.language.meta.declaration.OpenTypeVariable;
import ceylon.language.meta.declaration.TypeParameter;
import ceylon.language.meta.declaration.TypedDeclaration;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.typeLiteral_;
import consumer.OpenNominalCalls;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.ModelError;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.OpenClassOrInterfaceTypeImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.OpenClassTypeImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.OpenInterfaceTypeImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.OpenTypeVariableImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.InterfaceImpl;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class OpenNominalActuals {
    public static Object[] verify() throws Exception {
        var characterDescriptor = TypeDescriptor.klass(Character.class);
        var singletonDescriptor = TypeDescriptor.klass(Singleton.class, characterDescriptor);
        var iteratorDescriptor = TypeDescriptor.klass(Iterator.class, TypeDescriptor.NothingType);
        var singleton = (ClassImpl<?, ?>) typeLiteral_.typeLiteral(singletonDescriptor);
        var iterator = (InterfaceImpl<?>) typeLiteral_.typeLiteral(iteratorDescriptor);
        var calls = new OpenNominalCalls();
        var openSingleton = calls.openClass(singleton);
        var openIterator = calls.openInterface(iterator);
        check(openSingleton instanceof OpenClassTypeImpl && openIterator instanceof OpenInterfaceTypeImpl
                && calls.classDeclaration(openSingleton) == singleton.getDeclaration()
                && calls.interfaceDeclaration(openIterator) == iterator.getDeclaration(), "actual open producers and declaration refinements");
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var ordinaryClass = ordinary(program, OpenClassType.class, ceylon.language.meta.model.Class.class);
        var ordinaryInterface = ordinary(program, OpenInterfaceType.class, ceylon.language.meta.model.Interface.class);
        check(ordinaryClass.invoke(null, singleton).equals(openSingleton)
                && ordinaryInterface.invoke(null, iterator).equals(openIterator), "ordinary checked inherited openType and exact narrowing");
        var first = verifyFace(openSingleton, singleton.getDeclaration(), calls, "Singleton");
        var second = verifyFace(openIterator, iterator.getDeclaration(), calls, "Iterator");
        check(first != second && !first.equals(second), "formal Element is declaration-local");
        var ordinaryMap = ordinary(program, String.class, OpenClassOrInterfaceType.class, TypeParameter.class);
        var ordinaryList = ordinary(program, String.class, OpenClassOrInterfaceType.class, long.class);
        var ordinaryDefault = ordinary(program, String.class, TypeParameter.class);
        var qualified = "ceylon.language::Singleton.Element";
        check(qualified.equals(calls.mapVariable(openSingleton, first))
                && qualified.equals(ordinaryMap.invoke(null, openSingleton, first))
                && "no variable".equals(calls.mapVariable(openSingleton, second))
                && "no variable".equals(ordinaryMap.invoke(null, openSingleton, second)),
                "nullable map lookup narrows a real variable and skips a missing key");
        check(qualified.equals(calls.listVariable(openSingleton, 0))
                && qualified.equals(ordinaryList.invoke(null, openSingleton, 0L))
                && "no variable".equals(calls.listVariable(openSingleton, 1))
                && "no variable".equals(ordinaryList.invoke(null, openSingleton, 1L)),
                "nullable list lookup narrows a real variable and skips a missing index");
        var gotCharacter = (ClassImpl<?, ?>) singleton.getTypeArguments().get(first);
        check(gotCharacter.$getType$().arguments().getFirst().equals(characterDescriptor)
                && iterator.getTypeArguments().get(second) == nothingType_.get_(), "applied arguments retain their closed identity");

        var object = calls.extended(openSingleton);
        check(object.getDeclaration() == calls.extended(openIterator).getDeclaration()
                && object.getDeclaration().getQualifiedName().equals("ceylon.language::Object")
                && object.getDeclaration().getContainingPackage() == singleton.getDeclaration().getContainingPackage()
                && object.getExtendedType().getDeclaration().getQualifiedName().equals("ceylon.language::Anything"),
                "real Object and Anything ancestors share the installed graph");
        check((Object) calls.satisfied(openIterator) == empty_.get_(), "canonical empty Iterator direct interfaces");
        var faces = calls.satisfied(openSingleton);
        var sequence = faces.getFromFirst(0);
        check(faces.getSize() == 1 && sequence.getDeclaration().getQualifiedName().equals("ceylon.language::Sequence")
                && sequence.getExtendedType().getDeclaration() == object.getDeclaration(), "substituted Sequence direct edge");
        var element = sequence.getDeclaration().getTypeParameterDeclaration("Element");
        var owner = (OpenTypeVariable) calls.mapLookup(calls.arguments(sequence), element);
        check(element != first && element == sequence.getDeclaration().getTypeParameterDeclarations().getFromFirst(0)
                && element.getContainer() == sequence.getDeclaration() && owner.getDeclaration() == first
                && element.getDefaulted() && element.getVariance() == covariant_.get_()
                && ((OpenClassType) element.getDefaultTypeArgument()).getDeclaration() == object.getExtendedType().getDeclaration()
                && element.getSatisfiedTypes().getSize() == 0 && element.getCaseTypes().getSize() == 0, "Sequence formal and its actual Anything default");
        check("ceylon.language::Anything".equals(calls.defaultClass(element))
                && "ceylon.language::Anything".equals(ordinaryDefault.invoke(null, element))
                && "no class".equals(calls.defaultClass(first))
                && "no class".equals(ordinaryDefault.invoke(null, first)),
                "nullable default narrows the actual class and skips a parameter with no default");
        var ancestors = sequence.getSatisfiedTypes();
        var sequential = (OpenClassOrInterfaceTypeImpl) ancestors.getFromFirst(0);
        var iterable = (OpenClassOrInterfaceTypeImpl) ancestors.getFromFirst(1);
        check(ancestors.getSize() == 2 && sequential.producedType.getDeclaration().getName().equals("Sequential")
                && iterable.producedType.getDeclaration().getName().equals("Iterable")
                && iterable.producedType.getTypeArgumentList().getLast().isNothing(), "real lazy direct Sequence ancestor recipes");
        refuse(() -> iterable.getTypeArguments(), "Unsupported registered open hierarchy");
        var openCharacter = (OpenClassType) gotCharacter.getDeclaration().getOpenType();
        var characterFaces = openCharacter.getSatisfiedTypes();
        check(openCharacter.getExtendedType().getDeclaration() == object.getDeclaration() && characterFaces.getSize() == 2
                && ((OpenClassOrInterfaceTypeImpl) characterFaces.getFromFirst(0)).producedType.getDeclaration().getName().equals("Comparable")
                && ((OpenClassOrInterfaceTypeImpl) characterFaces.getFromFirst(1)).producedType.getDeclaration().getName().equals("Enumerable"),
                "checked Character direct ancestors");

        var model = ((OpenClassOrInterfaceTypeImpl) openSingleton).producedType.getDeclaration();
        var foreign = new org.eclipse.ceylon.model.typechecker.model.TypeParameter();
        foreign.setName("Element");
        foreign.setDeclaration(model);
        foreign.setContainer(model);
        foreign.setScope(model);
        foreign.setUnit(model.getUnit());
        refuse(() -> Metamodel.getMetamodel(foreign.getType()), "Unsupported registered open hierarchy");
        var forgedVariable = new OpenTypeVariableImpl(foreign);
        refuse(forgedVariable::getDeclaration, "Unsupported registered open hierarchy");
        refuse(forgedVariable::toString, "Unsupported registered open hierarchy");
        var canonical = new OpenTypeVariableImpl(model.getTypeParameters().getFirst());
        check(canonical.getDeclaration() == first && canonical.toString().equals(qualified),
                "direct native variable accepts the canonical parameter");
        var functionOwned = new org.eclipse.ceylon.model.typechecker.model.TypeParameter();
        functionOwned.setName("Element");
        var function = new org.eclipse.ceylon.model.typechecker.model.Function();
        functionOwned.setContainer(function);
        var functionVariable = new OpenTypeVariableImpl(functionOwned);
        refuse(functionVariable::getDeclaration, "Function-owned open parameters are outside the registered scope");
        check(openSingleton.getClass().getClassLoader() == TypedDeclaration.class.getClassLoader()
                && openIterator.getClass().getClassLoader() == TypedDeclaration.class.getClassLoader()
                && OpenNominalCalls.class.getClassLoader() != TypedDeclaration.class.getClassLoader(), "strict actual defining owners");
        return new Object[]{openSingleton, openIterator, first, second, object.getDeclaration(), element};
    }

    private static ceylon.language.meta.declaration.TypeParameter verifyFace(OpenClassOrInterfaceType face,
            ceylon.language.meta.declaration.ClassOrInterfaceDeclaration declaration, OpenNominalCalls calls, String name) {
        var key = declaration.getTypeParameterDeclaration("Element");
        var direct = ((TypedDeclaration) declaration).getOpenType();
        var map = calls.arguments(face);
        var variances = calls.variances(face);
        var value = calls.mapLookup(map, key);
        var pair = (ceylon.language.Tuple<?, ?, ?>) calls.mapVariance(variances, key);
        var fromList = calls.listLookup(calls.argumentList(face), 0);
        var listedVariances = calls.varianceList(face);
        var tupleFromList = calls.listVariance(listedVariances, 0);
        var open = (OpenTypeVariable) value;
        var qualified = "ceylon.language::" + name + ".Element";
        check(map == face.getTypeArguments() && variances == face.getTypeArgumentWithVariances()
                && map.getSize() == 1 && map.iterator().next() instanceof ceylon.language.Entry<?, ?> entry && entry.getKey() == key,
                "actual open maps and canonical key");
        check(value instanceof OpenTypeVariableImpl && calls.variableDeclaration(open) == key && open.getDeclaration() == key
                && key.getContainer() == declaration && key.getVariance() == covariant_.get_() && !key.getDefaulted(),
                "canonical variable declaration and declared variance");
        check(fromList == value && tupleFromList == pair && calls.argument(pair) == value
                && calls.variance(pair) == invariant_.get_() && pair.getFromFirst(1) == invariant_.get_(),
                "matching open lists and invariant tuple positions");
        var tupleType = ((ReifiedType) pair).$getType$();
        var tail = tupleType.arguments().getLast();
        check(tupleType.getKlass() == ceylon.language.Tuple.class
                && tupleType.arguments().get(1).equals(((ReifiedType) open).$getType$())
                && tail.arguments().get(1).getKlass() == invariant_.get_().getClass()
                && ((ReifiedType) listedVariances).$getType$().arguments().getFirst().equals(Metamodel.TD_OpenTypeArgument),
                "native tuple elements and declared open argument-list reification");
        check(calls.equal(face, direct) && face.equals(direct) && direct.equals(face)
                && calls.hashOf(face) == calls.hashOf(direct) && calls.render(open).equals(qualified)
                && face.toString().equals("ceylon.language::" + name + "<" + qualified + ">")
                && open.equals(((OpenClassOrInterfaceType) direct).getTypeArguments().get(key)), "structural face and variable equality and rendering");
        if (face instanceof OpenClassType typed) {
            ClassDeclaration refined = typed.getDeclaration();
            check(refined == declaration && face.getDeclaration() == refined, "covariant class bridge");
        } else {
            InterfaceDeclaration refined = ((OpenInterfaceType) face).getDeclaration();
            check(refined == declaration && face.getDeclaration() == refined, "covariant interface bridge");
        }
        return key;
    }

    private static void refuse(Runnable operation, String reason) {
        try { operation.run(); }
        catch (IllegalArgumentException | ModelError refusal) {
            check(refusal.getMessage().contains(reason), refusal.getMessage());
            return;
        }
        throw new AssertionError("Expected a scoped hierarchy refusal");
    }

    private static java.lang.reflect.Method ordinary(java.lang.Class<?> program, java.lang.Class<?> result,
            java.lang.Class<?>... arguments) {
        var method = java.util.Arrays.stream(program.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == result
                && List.of(candidate.getParameterTypes()).equals(List.of(arguments))).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
