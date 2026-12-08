import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;

public final class TypeMetamodelObserver {
    public static void main(String[] args) throws Exception {
        var jar = RegisteredProgram.register(Path.of(args[0]));
        var directory = RegisteredProgram.register(Path.of(args[1]));
        var first = inspect(jar, Path.of(args[0]));
        var second = inspect(directory, Path.of(args[1]));
        for (int i = 0; i < first.length; i++) check(first[i] != second[i], "loader-local singleton, type and declaration");

        var leftClass = jar.definingLoader().loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor");
        var rightClass = directory.definingLoader().loadClass(leftClass.getName());
        var holder = jar.definingLoader().loadClass("ceylon.language.meta.typeLiteral_");
        var call = holder.getMethod("typeLiteral", leftClass);
        try {
            call.invoke(null, rightClass.getField("NothingType").get(null));
            throw new AssertionError("foreign descriptor accepted");
        } catch (IllegalArgumentException expected) {
            check(!leftClass.isAssignableFrom(rightClass), "descriptor type is defining-loader local");
        }
        var metamodel = jar.definingLoader().loadClass("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel");
        failure(metamodel.getMethod("getOrCreateMetamodel", Class.class),
                directory.definingLoader().loadClass("ceylon.language.Character"), "Unbound nominal owner");
        var foreignCharacter = directory.definingLoader().loadClass("ceylon.language.Character");
        var foreign = leftClass.getMethod("klass", Class.class, leftClass.arrayType())
                .invoke(null, foreignCharacter, java.lang.reflect.Array.newInstance(leftClass, 0));
        failure(call, foreign, "Unbound nominal owner");
        var foreignType = directory.definingLoader().loadClass("ceylon.language.meta.model.Type");
        var localAnything = jar.definingLoader().loadClass("ceylon.language.Anything");
        var klass = leftClass.getMethod("klass", Class.class, leftClass.arrayType());
        var arguments = java.lang.reflect.Array.newInstance(leftClass, 1);
        java.lang.reflect.Array.set(arguments, 0, klass.invoke(null, localAnything, java.lang.reflect.Array.newInstance(leftClass, 0)));
        var foreignArrayDescriptor = klass.invoke(null, foreignType, arguments);
        var array = jar.definingLoader().loadClass("ceylon.language.Array");
        try {
            array.getConstructor(leftClass, int.class, Object.class).newInstance(foreignArrayDescriptor, 0, null);
            throw new AssertionError("foreign same-name array descriptor accepted");
        } catch (InvocationTargetException failure) {
            check(failure.getCause() instanceof IllegalArgumentException
                    && failure.getCause().getMessage().contains("Array requires"), "array descriptor is defining-loader local");
        }
        System.out.println("registered original Nothing metamodel and checked virtual slots");
    }

    private static Object[] inspect(RegisteredProgram.Registration registration, Path input) throws Exception {
        var loader = registration.definingLoader();
        var descriptor = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor");
        var holder = loader.loadClass("ceylon.language.meta.typeLiteral_");
        var bridge = loader.loadClass("org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel");
        var owner = loader.loadClass("ceylon.language.meta.model.nothingType_");
        var nothing = descriptor.getField("NothingType").get(null);
        var nativeCall = holder.getMethod("typeLiteral", descriptor);
        for (var type : java.util.List.of(descriptor, holder, owner, bridge,
                loader.loadClass("org.eclipse.ceylon.model.typechecker.model.NothingType"),
                loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel"))) {
            var location = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
            check(registration.owns(type) && location.toRealPath().equals(input.toRealPath()), "one authenticated runtime");
        }

        failure(nativeCall, null, "Metamodel not yet supported for Java types");
        var nominal = loader.loadClass("ceylon.language.Character").getField("$TypeDescriptor$").get(null);
        var graphResolve = bridge.getDeclaredMethod("resolveType", descriptor);
        graphResolve.setAccessible(true);
        var nominalType = graphResolve.invoke(null, nominal);
        check(nativeCall.invoke(null, nominal).getClass().getName().endsWith(".ClassImpl"), "registered Character applied class");
        check(nominalType == graphResolve.invoke(null, nominal), "nominal semantic conversion retained");
        check(!((Boolean) descriptor.getMethod("containsNull").invoke(nothing)), "upstream Nothing contains no null");
        var nullClass = loader.loadClass("ceylon.language.Null");
        var nullDescriptor = descriptor.getMethod("klass", Class.class, descriptor.arrayType())
                .invoke(null, nullClass, java.lang.reflect.Array.newInstance(descriptor, 0));
        var firstMembers = java.lang.reflect.Array.newInstance(descriptor, 2);
        var secondMembers = java.lang.reflect.Array.newInstance(descriptor, 2);
        java.lang.reflect.Array.set(firstMembers, 0, nominal);
        java.lang.reflect.Array.set(firstMembers, 1, nullDescriptor);
        java.lang.reflect.Array.set(secondMembers, 0, nullDescriptor);
        java.lang.reflect.Array.set(secondMembers, 1, nominal);
        var unionMethod = descriptor.getMethod("union", descriptor.arrayType());
        var union = unionMethod.invoke(null, firstMembers);
        var reversed = unionMethod.invoke(null, secondMembers);
        check(union.equals(reversed) && reversed.equals(union) && union.hashCode() == reversed.hashCode()
                && !union.equals(nothing) && !nothing.equals(union)
                && ((Boolean) descriptor.getMethod("containsNull").invoke(union)), "distinct descriptor forms");
        failure(nativeCall, union, "Composite applied metamodel conversion is not supported");
        for (var accessor : java.util.List.of("getKlass", "arguments", "getMembers")) {
            try {
                descriptor.getMethod(accessor).invoke(nothing);
                throw new AssertionError("descriptor accessor accepted bottom: " + accessor);
            } catch (InvocationTargetException expected) {
                check(expected.getCause() instanceof IllegalStateException, "wrong descriptor form");
            }
        }

        var object = nativeCall.invoke(null, nothing);
        var actual = graphResolve.invoke(null, nothing);
        check(object == owner.getMethod("get_").invoke(null) && object == nativeCall.invoke(null, nothing)
                && actual == graphResolve.invoke(null, nothing), "canonical applied singleton and semantic cache");
        var declaration = actual.getClass().getMethod("getDeclaration").invoke(actual);
        var unit = declaration.getClass().getMethod("getUnit").invoke(declaration);
        var pkg = unit.getClass().getMethod("getPackage").invoke(unit);
        var mod = pkg.getClass().getMethod("getModule").invoke(pkg);
        check(declaration.getClass().getName().endsWith(".NothingType") && declaration.getClass().getClassLoader() == loader
                && unit == mod.getClass().getMethod("getUnit").invoke(mod), "actual installed NothingType and language Unit");
        try (var application = registration.applicationLoader()) {
            var typed = Class.forName("TypeMetamodelActuals", true, application);
            check(typed.getClassLoader() == application, "typed Java actual lives in the application");
            typed.getMethod("verify").invoke(null);
            Class.forName("EntryTupleActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("RegisteredMixedActuals", true, application).getMethod("verify", Path.class).invoke(null, input);
            Class.forName("InternalMapActuals", true, application).getMethod("verify", Path.class).invoke(null, input);
            Class.forName("SummaryActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("KeyViewsActuals", true, application).getMethod("verify").invoke(null);
            var containers = (Object[]) Class.forName("DeclarationContainerActuals", true, application).getMethod("verify").invoke(null);
            var arguments = (Object[]) Class.forName("TypeArgumentActuals", true, application).getMethod("verify").invoke(null);
            var interfaces = (Object[]) Class.forName("AppliedInterfaceActuals", true, application).getMethod("verify").invoke(null);
            var classes = (Object[]) Class.forName("AppliedClassActuals", true, application).getMethod("verify").invoke(null);
            var values = new java.util.ArrayList<Object>();
            java.util.Collections.addAll(values, object, actual, declaration, unit);
            java.util.Collections.addAll(values, containers);
            java.util.Collections.addAll(values, arguments);
            java.util.Collections.addAll(values, interfaces);
            java.util.Collections.addAll(values, classes);
            var loops = (Object[]) Class.forName("IterableLoopActuals", true, application).getMethod("verify").invoke(null);
            java.util.Collections.addAll(values, loops);
            var open = (Object[]) Class.forName("OpenNominalActuals", true, application).getMethod("verify").invoke(null);
            java.util.Collections.addAll(values, open);
            Class.forName("IterableCardinalityActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("NativeThrowableActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("IterablePredicateActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("IterableViewActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("NestedIterableActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("AccumulatorActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("IterableTableActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("MaterializationActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("IndexRangeActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("ArgumentSequenceActuals", true, application).getMethod("verify").invoke(null);
            Class.forName("VariadicSequenceActuals", true, application).getMethod("verify").invoke(null);
            return values.toArray();
        }
    }

    private static void failure(java.lang.reflect.Method call, Object input, String message) throws ReflectiveOperationException {
        try {
            call.invoke(null, input);
            throw new AssertionError("invalid applied descriptor accepted");
        } catch (InvocationTargetException expected) {
            check(expected.getCause() instanceof IllegalArgumentException
                    && expected.getCause().getMessage().contains(message), expected.getCause().toString());
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
