package ceylon.language.serialization;

import ceylon.language.meta.declaration.Variance;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarFile;
import org.eclipse.ceylon.compiler.java.language.IntArray;
import org.eclipse.ceylon.compiler.java.metadata.AnnotationInstantiation;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
import org.eclipse.ceylon.compiler.java.metadata.ConstructorName;
import org.eclipse.ceylon.compiler.java.metadata.Defaulted;
import org.eclipse.ceylon.compiler.java.metadata.Final;
import org.eclipse.ceylon.compiler.java.metadata.Import;
import org.eclipse.ceylon.compiler.java.metadata.Module;
import org.eclipse.ceylon.compiler.java.metadata.NamedArgument;
import org.eclipse.ceylon.compiler.java.metadata.NeedsVoidBridge;
import org.eclipse.ceylon.compiler.java.metadata.TupleElementType;

@Module(name = "ceylon.fenix.observer", version = "3", dependencies = {
        @Import(name = "defaulted"),
        @Import(name = "explicit", version = "7", namespace = "maven", export = true, optional = true,
                nativeBackends = {"jvm"})
})
public final class NativeMetadataObserver {
    private static final String METADATA = "org/eclipse/ceylon/compiler/java/metadata/";

    @ConstructorName("observe")
    private static final class ConstructorMarker {}

    @Final
    @NamedArgument(name = "value", value = "named")
    @AnnotationInstantiation(primary = String.class, arguments = {4, -1})
    @NeedsVoidBridge
    public void example() {}

    public static void main(String[] args) throws Exception {
        verify(Path.of(args[0]).toRealPath(), Path.of(args[1]).toRealPath());
    }

    static void verify(Path runtime, Path observer) throws Exception {
        check(!runtime.equals(observer) && origin(NativeMetadataObserver.class).equals(observer)
                && origin(ConstructorMarker.class).equals(observer), "distinct relocated observer JAR");
        definitions(runtime);
        var module = NativeMetadataObserver.class.getAnnotation(Module.class);
        check(module.name().equals("ceylon.fenix.observer") && module.version().equals("3")
                && module.label().isEmpty() && module.by().length == 0, "runtime Module values and defaults");
        var imports = module.dependencies();
        check(imports.length == 2 && imports[0].annotationType() == Import.class && imports[1].annotationType() == Import.class
                && origin(module.annotationType()).equals(runtime) && origin(imports[0].annotationType()).equals(runtime),
                "nested annotations resolve in the runtime");
        check(imports[0].name().equals("defaulted") && imports[0].version().isEmpty() && imports[0].namespace().isEmpty()
                && !imports[0].export() && !imports[0].optional() && imports[0].nativeBackends().length == 0,
                "defaulted Import values");
        check(imports[1].name().equals("explicit") && imports[1].version().equals("7") && imports[1].namespace().equals("maven")
                && imports[1].export() && imports[1].optional() && Arrays.equals(imports[1].nativeBackends(), new String[] {"jvm"}),
                "explicit Import values");
        var annotations = NativeMetadataObserver.class.getMethod("example").getDeclaredAnnotations();
        check(annotations.length == 1 && annotations[0].annotationType() == Final.class, "only runtime-visible method use");
        var marker = ConstructorMarker.class.getAnnotation(ConstructorName.class);
        check(marker.value().equals("observe") && !marker.delegation()
                && Arrays.equals(ConstructorName.class.getAnnotation(Target.class).value(), new ElementType[] {ElementType.TYPE}),
                "constructor marker value, delegation default and target");
        check(IntArray.class.getAnnotation(Ceylon.class).major() == 8
                && IntArray.class.getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Class.class).constructors()
                && IntArray.class.getConstructor(int.class, int.class).getParameters()[1].isAnnotationPresent(Defaulted.class),
                "native primitive-array annotation consumers");
        check(Arrays.equals(Variance.class.getAnnotation(CaseTypes.class).value(), new String[] {
                "ceylon.language.meta.declaration::invariant", "ceylon.language.meta.declaration::covariant",
                "ceylon.language.meta.declaration::contravariant"}), "generated case metadata consumer");
        var metadataVariance = org.eclipse.ceylon.compiler.java.metadata.Variance.class;
        check(Arrays.stream(metadataVariance.getEnumConstants()).map(value -> value.getPretty()).toList()
                .equals(List.of("in", "out", "")), "original Variance enum behavior");
        check(Arrays.stream(TupleElementType.values()).map(Enum::name).toList()
                .equals(List.of("STRING", "INTEGER", "BOOLEAN", "CHARACTER", "FLOAT", "OBJECT", "DECLARATION")),
                "original tuple metadata enum");
    }

    private static void definitions(Path runtime) throws Exception {
        int visible = 0;
        int explicitBinary = 0;
        int implicitBinary = 0;
        int source = 0;
        int enumerations = 0;
        try (var archive = new JarFile(runtime.toFile())) {
            for (var entry : archive.stream().map(item -> item.getName())
                    .filter(name -> name.startsWith(METADATA) && name.endsWith(".class")).toList()) {
                var binary = entry.substring(0, entry.length() - 6).replace('/', '.');
                var owner = java.lang.Class.forName(binary, false, NativeMetadataObserver.class.getClassLoader());
                check(origin(owner).equals(runtime) && owner.getClassLoader() == NativeMetadataObserver.class.getClassLoader(),
                        "metadata definition origin " + owner);
                if (owner.isEnum()) {
                    check(owner == org.eclipse.ceylon.compiler.java.metadata.Variance.class || owner == TupleElementType.class,
                            "original metadata enum " + owner);
                    enumerations++;
                } else {
                    check(owner.isAnnotation(), "original annotation definition " + owner);
                    var retention = owner.getDeclaredAnnotation(Retention.class);
                    if (retention == null) {
                        check(owner == NamedArgument.class, "implicit CLASS definition");
                        implicitBinary++;
                    } else if (retention.value() == RetentionPolicy.RUNTIME) {
                        visible++;
                    } else if (retention.value() == RetentionPolicy.CLASS) {
                        explicitBinary++;
                    } else {
                        source++;
                    }
                }
            }
        }
        check(visible == 38 && explicitBinary == 21 && implicitBinary == 1 && source == 2 && enumerations == 2,
                "all metadata definitions and retention classes");
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
