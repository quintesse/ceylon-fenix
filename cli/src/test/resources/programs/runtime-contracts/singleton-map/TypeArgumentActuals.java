import ceylon.language.Anything;
import ceylon.language.Empty;
import ceylon.language.Sequence;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.meta.declaration.ClassWithInitializerDeclaration;
import ceylon.language.meta.declaration.TypeParameter;
import ceylon.language.meta.declaration.Variance;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.Type;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.modules_;
import consumer.TypeArgumentCalls;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.InternalMap;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.TypeParameterImpl;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel;

public final class TypeArgumentActuals {
    public static Object[] verify() {
        var consumer = new TypeArgumentCalls();
        var character = (ClassWithInitializerDeclarationImpl)consumer.character();
        var singleton = (ClassWithInitializerDeclarationImpl)consumer.singleton();
        check(character == consumer.character() && singleton == consumer.singleton()
                && character == Metamodel.getOrCreateMetamodel(ceylon.language.Character.class)
                && singleton == Metamodel.getOrCreateMetamodel(Singleton.class)
                && singleton == Metamodel.getOrCreateMetamodel(singleton.declaration), "both lookup entrances preserve the class wrapper");
        check(character.getClass() == singleton.getClass() && character.$getType$().getKlass()==ClassWithInitializerDeclarationImpl.class
                && singleton.getContainer()==modules_.get_().find("ceylon.language","1.3.4-SNAPSHOT").findPackage("ceylon.language")
                && singleton.getContainingPackage()==singleton.getContainer()
                && singleton.getContainingModule()==singleton.getContainingPackage().getContainer()
                && singleton.getName().equals("Singleton") && singleton.getQualifiedName().equals("ceylon.language::Singleton")
                && singleton.toString().equals("class ceylon.language::Singleton")
                && !singleton.getAnonymous() && !singleton.getIsAlias() && singleton.getToplevel(), "genuine initializer wrapper and registry containment");
        var classModel = (org.eclipse.ceylon.model.typechecker.model.Class)singleton.declaration;
        var characterModel = (org.eclipse.ceylon.model.typechecker.model.Class)character.declaration;
        check(!classModel.hasConstructors() && !classModel.hasEnumerated() && !classModel.isAnonymous()
                && singleton.equals(new ClassWithInitializerDeclarationImpl(classModel))
                && singleton.hashCode() == new ClassWithInitializerDeclarationImpl(classModel).hashCode()
                && !singleton.equals(character), "original class equality and initializer shape");
        verifyAnnotations(singleton,classModel,Singleton.class,TypeDescriptor.class,Object.class);
        verifyAnnotations(character,characterModel,ceylon.language.Character.class,int.class);

        check((Object)consumer.parameters(character)==empty_.get_() && consumer.parameter(character,"Element")==null
                && consumer.firstName(character).equals("empty"), "Character has canonical empty parameters");
        var parameter = (TypeParameterImpl)consumer.parameter(singleton,"Element");
        check(consumer.parameters(singleton).getFromFirst(0)==parameter && consumer.parameters(singleton).getSize()==1
                && consumer.firstName(singleton).equals("Element") && consumer.parameter(singleton,"missing")==null
                && consumer.container(parameter)==singleton && parameter.getContainer()==singleton
                && parameter.getQualifiedName().equals("ceylon.language::Singleton.Element")
                && parameter.toString().equals("given ceylon.language::Singleton.Element")
                && parameter.$getType$().getKlass()==TypeParameterImpl.class
                && !parameter.getDefaulted() && parameter.getDefaultTypeArgument()==null
                && parameter.getVariance()==covariant_.get_() && consumer.variance(parameter)==covariant_.get_()
                && consumer.defaultType(parameter)==null && consumer.caseTypes(parameter)==parameter.getCaseTypes()
                && consumer.satisfiedTypes(parameter)==parameter.getSatisfiedTypes()
                && (Object)parameter.getCaseTypes()==empty_.get_() && (Object)parameter.getSatisfiedTypes()==empty_.get_(),
                "original TypeParameter metadata and empty conversion paths");
        check(parameter.declaration.getExtendedType().isAnything() && parameter.declaration.getSatisfiedTypes().isEmpty()
                && parameter.declaration.getDeclaration()==classModel && parameter.declaration.getUnit()==classModel.getUnit(),
                "implicit Anything is distinct from explicit bounds and uses the loaded model");

        var resolvedCharacter=RegisteredLanguageModel.resolveAppliedType(TypeDescriptor.klass(ceylon.language.Character.class));
        check(Metamodel.getTypeArguments(character,resolvedCharacter).getEmpty()
                && Metamodel.getTypeArgumentWithVariances(character,resolvedCharacter).getEmpty(),"both native Character maps empty");
        var closed=TypeDescriptor.klass(Singleton.class,TypeDescriptor.NothingType);
        var reference=RegisteredLanguageModel.resolveAppliedType(closed);
        check(reference==RegisteredLanguageModel.resolveAppliedType(closed) && reference.getDeclaration()==classModel
                && reference.getTypeArguments().size()==1 && reference.getTypeArguments().get(parameter.declaration).isNothing()
                && reference.getTypeArguments().get(parameter.declaration).getDeclaration().getUnit()==classModel.getUnit().getPackage().getModule().getUnit()
                && reference.getVarianceOverrides().isEmpty(),"canonical registered Singleton<Nothing> semantic reference");
        var expectedNothing=nothingType_.get_();
        var first=Metamodel.getTypeArguments(singleton,reference);
        var second=Metamodel.getTypeArgumentWithVariances(singleton,reference);
        var equalKey = new TypeParameterImpl(parameter.declaration);
        check(equalKey!=parameter && equalKey.equals(parameter) && equalKey.hashCode()==parameter.hashCode()
                && first instanceof InternalMap<?,?> && first.getSize()==1 && second instanceof InternalMap<?,?> && second.getSize()==1
                && consumer.defines(first,equalKey) && consumer.find(first,equalKey)==expectedNothing
                && consumer.first(first)==expectedNothing && consumer.firstKey(first)==parameter
                && !consumer.defines(first, null) && consumer.find(first,null)==null, "native map lookup across independently compiled Ceylon and equal keys");
        var correspondence = consumer.correspondence(first);
        check(correspondence == first && consumer.correspondenceDefines(correspondence, equalKey)
                && consumer.correspondenceGet(correspondence, equalKey) == expectedNothing
                && consumer.correspondenceIndex(correspondence, parameter) == expectedNothing,
                "original native type map through checked Correspondence lookup");
        var other=Metamodel.getTypeArguments(character,resolvedCharacter);
        check(consumer.first(other)==null && consumer.firstKey(other)==null && !consumer.defines(other,parameter),
                "Ceylon absent and empty iteration");
        var emptyCorrespondence = consumer.correspondence(other);
        check(emptyCorrespondence == other && !consumer.correspondenceDefines(emptyCorrespondence, parameter)
                && consumer.correspondenceGet(emptyCorrespondence, parameter) == null
                && consumer.correspondenceIndex(emptyCorrespondence, parameter) == null,
                "empty native type map through checked Correspondence lookup");
        var cursor=second.iterator();
        var entry=(ceylon.language.Entry<?,?>)cursor.next();
        check(entry.getKey()==parameter && entry.getItem()==second.get(equalKey) && cursor.next()==finished_.get_(),
                "native variance map entry identity and real iterator");
        var pair=(Tuple<?,?,?>)entry.getItem();
        var typed=tupleValues(second);
        check(consumer.variant(typed,equalKey)==pair && consumer.firstVariant(typed)==pair && pair.getFromFirst(0)==expectedNothing
                && pair.getFromFirst(1)==invariant_.get_() && pair.getSize()==2,"actual Tuple order and independent Ceylon lookup and iteration");
        var varianceCorrespondence = consumer.varianceCorrespondence(typed);
        check(varianceCorrespondence == second && consumer.varianceCorrespondenceDefines(varianceCorrespondence, equalKey)
                && consumer.varianceCorrespondenceGet(varianceCorrespondence, equalKey) == pair
                && consumer.varianceCorrespondenceIndex(varianceCorrespondence, parameter) == pair,
                "original native variance map through checked Correspondence lookup");
        var emptyVariance = tupleValues(Metamodel.getTypeArgumentWithVariances(character, resolvedCharacter));
        var emptyVarianceCorrespondence = consumer.varianceCorrespondence(emptyVariance);
        check(emptyVarianceCorrespondence == emptyVariance && !consumer.varianceCorrespondenceDefines(emptyVarianceCorrespondence, parameter)
                && consumer.varianceCorrespondenceGet(emptyVarianceCorrespondence, parameter) == null
                && consumer.varianceCorrespondenceIndex(emptyVarianceCorrespondence, parameter) == null,
                "empty native variance map through checked Correspondence lookup");
        var type=TypeDescriptor.klass(Type.class,TypeDescriptor.klass(Anything.class));
        var variance=TypeDescriptor.klass(Variance.class);
        var tail=TypeDescriptor.klass(Tuple.class,variance,variance,TypeDescriptor.klass(Empty.class));
        var tuple=TypeDescriptor.klass(Tuple.class,TypeDescriptor.tupleUnion(type,variance),type,tail);
        check(descriptor(first).arguments().equals(List.of(TypeParameter.$TypeDescriptor$, type))
                && descriptor(second).arguments().equals(List.of(TypeParameter.$TypeDescriptor$, tuple))
                && pair.$getType$().arguments().get(1).equals(descriptor(expectedNothing))
                && !pair.$getType$().equals(tuple),"declared map item and value-derived positional descriptors");
        var old = new Singleton<>(TypeDescriptor.klass(ceylon.language.Character.class),ceylon.language.Character.instance('x'));
        var oldReference=RegisteredLanguageModel.resolveAppliedType(old.$getType$());
        check(oldReference.getDeclaration()==classModel && !oldReference.getTypeArguments().get(parameter.declaration).isNothing(),
                "previous real Singleton<Character> conversion");
        check(Metamodel.getTypeArguments(singleton,oldReference).get(parameter).exactly(Metamodel.getAppliedMetamodel(resolvedCharacter)),
                "registered Singleton<Character> argument model");
        refuse(() -> Metamodel.getTypeArguments(singleton,resolvedCharacter),"matching registered declaration");
        refuse(() -> Metamodel.getOrCreateMetamodel(java.lang.String.class),"Unbound nominal owner");
        check(Metamodel.getAppliedMetamodel(closed) instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl<?,?>,
                "registered Singleton<Nothing> argument model");
        MapItemsActuals.verify(first, second, other,
                Metamodel.getTypeArgumentWithVariances(character, resolvedCharacter), parameter);
        return new Object[]{character,singleton,parameter,reference,first,second};
    }

    private static void verifyAnnotations(ClassWithInitializerDeclarationImpl wrapper, org.eclipse.ceylon.model.typechecker.model.Class model,
            Class<?> owner, Class<?>... parameters) {
        var constructor=Metamodel.getJavaConstructor(model,null);
        check(constructor!=null && constructor.getDeclaringClass()==owner && Metamodel.getJavaClass(model)==owner
                && Arrays.equals(constructor.getParameterTypes(),parameters) && Metamodel.getJavaConstructor(model,"unpublished")==null,
                "original physical initializer and reverse graph lookup");
        var original=java.util.stream.Stream.concat(Arrays.stream(owner.getAnnotations()),Arrays.stream(constructor.getAnnotations())).toArray();
        check(Arrays.equals(original,wrapper.$getJavaAnnotations$())
                && wrapper.annotated(TypeDescriptor.klass(ceylon.language.Annotation.class))==(original.length>0),"original class/initializer annotation merge");
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    private static ceylon.language.Map<? extends TypeParameter,? extends Tuple<?,?,?>> tupleValues(
            ceylon.language.Map<? extends TypeParameter,? extends Sequence<? extends Object>> map) {
        return (ceylon.language.Map)map;
    }

    private static TypeDescriptor descriptor(Object value) { return ((ReifiedType)value).$getType$(); }

    private static void refuse(Runnable action,String message) {
        try { action.run(); throw new AssertionError("Unsupported path succeeded: "+message); }
        catch (IllegalArgumentException expected) { check(expected.getMessage().contains(message),expected.toString()); }
    }

    private static void check(boolean condition,String message) {
        if (!condition) throw new AssertionError(message);
    }
}
