package ceylon.language.serialization;

import ceylon.language.Annotated;
import ceylon.language.Annotation;
import ceylon.language.ConstrainedAnnotation;
import ceylon.language.OptionalAnnotation;
import ceylon.language.Sequential;
import ceylon.language.SequencedAnnotation;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.metadata.Ignore;
import org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.AnnotationBearing;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class AnnotationProtocolsObserver {
    private static final String LANGUAGE = "ceylon.language::";

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Marker { String value(); }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Absent {}

    @Marker("kept")
    private static final class Marked {}
    private static final class Plain {}
    private static final class OptionalValue implements OptionalAnnotation<OptionalValue, Annotated, Object> {}
    private static final class SequencedValue implements SequencedAnnotation<SequencedValue, Annotated, Object> {}

    private static final class Element implements AnnotationBearing {
        private final AnnotatedElement element;
        private TypeDescriptor last;

        Element(AnnotatedElement element) { this.element = element; }

        @Override public <AnnotationType extends java.lang.annotation.Annotation> boolean annotated(TypeDescriptor reified) {
            last = reified;
            return $isAnnotated$(reified.getKlass().asSubclass(java.lang.annotation.Annotation.class));
        }

        @Override public java.lang.annotation.Annotation[] $getJavaAnnotations$() {
            var annotations = element.getDeclaredAnnotations();
            return annotations.length == 0 ? NONE : annotations;
        }

        @Override public boolean $isAnnotated$(Class<? extends java.lang.annotation.Annotation> type) {
            return element.isAnnotationPresent(type);
        }
    }

    public static void verify(Path runtime, Path observer) throws Exception {
        for (var owner : List.of(Annotation.class, Annotated.class, ConstrainedAnnotation.class,
                OptionalAnnotation.class, SequencedAnnotation.class, AnnotationBearing.class, Sequential.class,
                TypeDescriptor.class)) {
            check(origin(owner).equals(runtime) && owner.isInterface() == (owner != TypeDescriptor.class),
                    "actual runtime owner " + owner);
        }
        for (var fixture : List.of(AnnotationProtocolsObserver.class, Element.class, Marker.class, Marked.class,
                Absent.class, Plain.class, OptionalValue.class, SequencedValue.class))
            check(origin(fixture).equals(observer), "isolated fixture owner " + fixture);
        var marked = new Element(Marked.class);
        var plain = new Element(Plain.class);
        var marker = TypeDescriptor.klass(Marker.class);
        var absent = TypeDescriptor.klass(Absent.class);
        check(query(marked, marker) && marked.last == marker && !query(marked, absent) && marked.last == absent
                && !query(plain, marker) && plain.last == marker, "formal forwards the exact reified descriptor");
        check(has(marked, Marker.class) && !has(marked, Absent.class) && !has(plain, Marker.class),
                "native interface dispatch for positive and negative queries");
        var expected = Marked.class.getDeclaredAnnotation(Marker.class);
        var found = annotations(marked);
        check(found.length == 1 && found[0] == expected && found[0].annotationType() == Marker.class
                && ((Marker) found[0]).value().equals("kept"), "original reflection result identity and value");
        check(annotations(plain) == AnnotationBearing.NONE && annotations(plain) == annotations(plain)
                && AnnotationBearing.NONE.length == 0, "original native initializer's canonical empty array");

        formal();
        roots();
        recursive(OptionalAnnotation.class, OptionalValue.class, false);
        recursive(SequencedAnnotation.class, SequencedValue.class, true);
    }

    private static boolean query(Annotated receiver, TypeDescriptor descriptor) {
        return receiver.annotated(descriptor);
    }

    private static java.lang.annotation.Annotation[] annotations(AnnotationBearing receiver) {
        return receiver.$getJavaAnnotations$();
    }

    private static boolean has(AnnotationBearing receiver, Class<? extends java.lang.annotation.Annotation> type) {
        return receiver.$isAnnotated$(type);
    }

    private static void formal() throws Exception {
        var method = Annotated.class.getDeclaredMethod("annotated", TypeDescriptor.class);
        var variable = method.getTypeParameters()[0];
        check(method.getDeclaringClass() == Annotated.class && Modifier.isAbstract(method.getModifiers())
                && method.getReturnType() == boolean.class && method.getParameterCount() == 1
                && method.getParameters()[0].isAnnotationPresent(Ignore.class)
                && method.getAnnotation(TypeInfo.class).value().equals(LANGUAGE + "Boolean")
                && variable.getName().equals("Annotation") && variable.getGenericDeclaration().equals(method)
                && List.of(variable.getBounds()).equals(List.of(java.lang.annotation.Annotation.class)), "formal Java shape");
        metadata(method.getAnnotation(TypeParameters.class), List.of("Annotation"), List.of(Variance.NONE),
                List.of(""), List.of(List.of(LANGUAGE + "Annotation")));
        check(AnnotationBearing.class.getInterfaces()[0] == Annotated.class
                && AnnotationBearing.class.getDeclaredMethod("$getJavaAnnotations$").isAnnotationPresent(Ignore.class)
                && AnnotationBearing.class.getDeclaredMethod("$isAnnotated$", Class.class).isAnnotationPresent(Ignore.class)
                && AnnotationBearing.class.getDeclaredMethod("$isAnnotated$", Class.class)
                        .getGenericParameterTypes()[0].getTypeName().equals("java.lang.Class<? extends java.lang.annotation.Annotation>"),
                "native ignored slots and generic Java annotation bound");
    }

    private static void roots() {
        var cases = Annotation.class.getAnnotation(CaseTypes.class);
        check(cases.of().isEmpty() && List.of(cases.value()).equals(List.of(LANGUAGE + "ConstrainedAnnotation<"
                + LANGUAGE + "Annotation," + LANGUAGE + "Anything," + LANGUAGE + "Nothing," + LANGUAGE + "Anything>"))
                && Annotation.class.getInterfaces().length == 0 && !Annotation.class.isSealed(), "ordinary applied case and exact defaults");
        var owner = ConstrainedAnnotation.class;
        check(owner.getInterfaces()[0] == Annotation.class
                && List.of(owner.getAnnotation(SatisfiedTypes.class).value()).equals(List.of(LANGUAGE + "Annotation"))
                && owner.getAnnotation(CaseTypes.class) == null, "nominal parent and absence of uncommented cases");
        var variables = owner.getTypeParameters();
        check(List.of(variables[0].getBounds()).equals(List.of(Annotation.class))
                && List.of(variables[2].getBounds()).equals(List.of(Annotated.class))
                && variables[0].getGenericDeclaration() == owner, "Java bounds for constrained variables");
        metadata(owner.getAnnotation(TypeParameters.class), List.of("Value", "Values", "ProgramElement", "Type"),
                List.of(Variance.OUT, Variance.OUT, Variance.IN, Variance.OUT),
                List.of(LANGUAGE + "Annotation", LANGUAGE + "Anything", LANGUAGE + "Nothing", LANGUAGE + "Anything"),
                List.of(List.of(LANGUAGE + "Annotation"), List.of(), List.of(LANGUAGE + "Annotated"), List.of()));
    }

    private static void recursive(Class<?> owner, Class<?> concrete, boolean sequenced) {
        var variables = owner.getTypeParameters();
        var recursive = (ParameterizedType) variables[0].getBounds()[0];
        var parent = (ParameterizedType) owner.getGenericInterfaces()[0];
        var arguments = parent.getActualTypeArguments();
        check(recursive.getRawType() == owner && Arrays.equals(recursive.getActualTypeArguments(), variables)
                && variables[0].getGenericDeclaration() == owner && variables[1].getBounds()[0] == Annotated.class
                && variables[2].getBounds()[0] == Object.class && parent.getRawType() == ConstrainedAnnotation.class
                && arguments[0].equals(variables[0]) && arguments[2].equals(variables[1]) && arguments[3].equals(variables[2])
                && Annotation.class.isAssignableFrom(concrete), "recursive self bound and checked parent variables " + owner);
        if (sequenced) {
            var sequences = (ParameterizedType) arguments[1];
            check(sequences.getRawType() == Sequential.class && sequences.getActualTypeArguments()[0].equals(variables[0]),
                    "sequential parent carrier");
        } else check(arguments[1].equals(variables[0]), "nullable parent variable carrier");
        var cases = owner.getAnnotation(CaseTypes.class);
        check(cases.of().equals("Value") && cases.value().length == 0 && !owner.isSealed(), "separate self case metadata");
        var second = sequenced ? LANGUAGE + "Sequential<Value>" : LANGUAGE + "Null|Value";
        check(List.of(owner.getAnnotation(SatisfiedTypes.class).value()).equals(List.of(
                LANGUAGE + "ConstrainedAnnotation<Value," + second + ",ProgramElement,Type>")), "source logical parent arguments");
        metadata(owner.getAnnotation(TypeParameters.class), List.of("Value", "ProgramElement", "Type"),
                List.of(Variance.OUT, Variance.IN, Variance.OUT), List.of("", LANGUAGE + "Annotated", LANGUAGE + "Anything"),
                List.of(List.of(LANGUAGE + owner.getSimpleName() + "<Value,ProgramElement,Type>"),
                        List.of(LANGUAGE + "Annotated"), List.of()));
    }

    private static void metadata(TypeParameters annotation, List<String> names, List<Variance> variances,
                                 List<String> defaults, List<List<String>> bounds) {
        var parameters = annotation.value();
        check(parameters.length == names.size(), "type parameter count");
        for (int i = 0; i < parameters.length; i++) {
            var parameter = parameters[i];
            check(parameter.value().equals(names.get(i)) && parameter.variance() == variances.get(i)
                    && parameter.defaultValue().equals(defaults.get(i)) && List.of(parameter.satisfies()).equals(bounds.get(i)),
                    "checked type metadata " + names.get(i));
        }
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
