import ceylon.language.Annotation;
import ceylon.language.ArraySequence;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.meta.declaration.Import;
import ceylon.language.meta.declaration.Module;
import ceylon.language.meta.declaration.Package;
import ceylon.language.meta.modules_;
import consumer.DeclarationCalls;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.AnnotationBearing;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.ModelError;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ImportImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ModuleImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.PackageImpl;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel;

public final class DeclarationContainerActuals {
    public static Object[] verify() {
        var caller = new DeclarationCalls();
        var singleton = modules_.get_();
        var language = caller.lookup("ceylon.language", "1.3.4-SNAPSHOT");
        var boot = caller.lookup("java.base", "7");
        check(language instanceof ModuleImpl && boot instanceof ModuleImpl && language != boot && singleton == modules_.get_(),
                "original holder and actual module wrappers");
        check(caller.lookup("java.base", "25") == null && caller.lookup(null, "7") == null
                && caller.lookup("java.base", null) == null && caller.defaultModule() == null, "exact explicit coordinates and no default");
        check("ceylon.language/1.3.4-SNAPSHOT".equals(caller.coordinate(language))
                && "java.base/7".equals(caller.coordinate(boot)), "separate typed caller");
        var modules = caller.installed();
        check(modules != caller.installed() && modules instanceof ArraySequence<?> && modules.getSize() == 2,
                "fresh ArraySequence for each snapshot");
        check(descriptor(modules).arguments().equals(List.of(Module.$TypeDescriptor$)), "Module sequence descriptor");
        check(component(modules) == Module.class, "native Module array component");
        check(modules.getFromFirst(0) == language && modules.getFromFirst(1) == boot, "canonical sequence entries");

        var members = caller.packages(language);
        var seen = new HashMap<String, Boolean>();
        for (long i = 0; i < members.getSize(); i++) {
            var pkg = members.getFromFirst(i);
            check(pkg instanceof PackageImpl && caller.packageModule(pkg) == language
                    && caller.direct(language, pkg.getQualifiedName()) == pkg && caller.indexed(members, i) == pkg,
                    "typed member navigation and stable wrapper identity");
            seen.put(caller.packageName(pkg), caller.visible(pkg));
        }
        check(seen.equals(Map.of("ceylon.language", true, "ceylon.language.impl", false,
                "ceylon.language.meta", true, "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
                "ceylon.language.serialization", true)), "exact language package names and descriptor visibility");
        check(caller.indexed(members, -1) == null && caller.indexed(members, 6) == null
                && caller.firstPackage(language).equals(members.getFromFirst(0).getName()), "checked indexed lookup and traversal");
        check(members instanceof Tuple<?, ?, ?> && members == caller.packages(language), "original cached members Tuple");
        var cursor = members.iterator();
        var tuple = descriptor(members);
        int arity = 0;
        while (tuple.getKlass() == Tuple.class) {
            check(tuple.arguments().get(1).equals(descriptor(cursor.next())), "actual reified type at each Tuple position");
            tuple = tuple.arguments().get(2);
            arity++;
        }
        check(arity == 6 && cursor.next() == finished_.get_(), "complete six-position descriptor and real cursor");

        var imported = caller.imported(language, "java.lang");
        check(caller.direct(language, "java.lang") == null && imported == caller.direct(boot, "java.lang") && imported.getShared()
                && caller.packageModule(imported) == boot, "semantic direct versus imported package and canonical container");
        check(!caller.direct(boot, "jdk.internal.misc").getShared(), "actual JDK unexported package");
        check(caller.imported(language, "no.such.package") == null, "missing package");
        var provider = java.lang.String.class.getModule().getDescriptor();
        var bootModel = RegisteredLanguageModel.installedModules().getLast();
        check(bootModel.getPackages().size() == provider.packages().size() && bootModel.getDirectPackage("java.lang").getUnit() == null
                && RegisteredLanguageModel.getDescriptorClass(bootModel.getDirectPackage("java.lang")) == null,
                "provider facts without synthetic holders or source units");

        var imports = caller.dependencies(language);
        check(imports instanceof ArraySequence<?> && imports.getSize() == 1 && imports == caller.dependencies(language)
                && component(imports) == Import.class && descriptor(imports).arguments().equals(List.of(Import.$TypeDescriptor$)),
                "native singleton dependency snapshot and public reification");
        var dependency = imports.getFromFirst(0);
        var languageModel = RegisteredLanguageModel.installedModules().getFirst();
        var modelImport = languageModel.getImports().getFirst();
        check(dependency instanceof ImportImpl && dependency.getName().equals("java.base") && dependency.getVersion().equals("7")
                && caller.importModule(dependency) == language && caller.optional(dependency) == modelImport.isOptional()
                && caller.exported(dependency) == modelImport.isExport() && modelImport.getModule() == bootModel,
                "real declaring module and import flags");
        check((Object) caller.dependencies(boot) == empty_.get_(), "canonical empty dependencies");

        var independent = new ModuleImpl(languageModel);
        var originalPackage = caller.direct(language, "ceylon.language");
        var otherPackage = new PackageImpl(languageModel.getDirectPackage("ceylon.language"));
        var otherImport = new ImportImpl(independent, modelImport);
        check(language != independent && language.equals(independent) && language.hashCode() == independent.hashCode()
                && originalPackage != otherPackage && originalPackage.equals(otherPackage)
                && originalPackage.hashCode() == otherPackage.hashCode() && dependency != otherImport
                && dependency.equals(otherImport) && dependency.hashCode() == otherImport.hashCode()
                && caller.same(language, language) && !caller.same(language, independent) && caller.equal(language, independent)
                && caller.dependencyHash(dependency) == dependency.hashCode() && !caller.unequal(dependency, otherImport)
                && "module ceylon.language/1.3.4-SNAPSHOT".equals(language.toString())
                && "package ceylon.language".equals(originalPackage.toString())
                && dependency.toString().contains("import of java.base/7 by module ceylon.language"), "native equality, hash and rendering");
        check(descriptor(language).getKlass() == ModuleImpl.class && descriptor(originalPackage).getKlass() == PackageImpl.class
                && descriptor(dependency).getKlass() == ImportImpl.class && descriptor(singleton).getKlass() == modules_.class,
                "actual wrapper descriptors");
        check(ceylon.language.Identifiable.$equals$default(language, language)
                && !ceylon.language.Identifiable.$equals$default(language, independent)
                && ceylon.language.Identifiable.$hash$default(language) == System.identityHashCode(language), "checked identity defaults");

        var general = TypeDescriptor.klass(Annotation.class);
        check(caller.annotated(language) && language.annotated(general) && originalPackage.annotated(general)
                && !dependency.annotated(general) && !boot.annotated(general) && !imported.annotated(general), "actual annotation evidence");
        var bottom = TypeDescriptor.NothingType;
        var annotated = TypeDescriptor.klass(ceylon.language.Annotated.class);
        var anything = TypeDescriptor.klass(ceylon.language.Anything.class);
        var optional = TypeDescriptor.klass(ceylon.language.OptionalAnnotation.class, bottom, annotated, anything);
        var sequenced = TypeDescriptor.klass(ceylon.language.SequencedAnnotation.class, bottom, annotated, anything);
        var constrained = TypeDescriptor.klass(ceylon.language.ConstrainedAnnotation.class, bottom, bottom, annotated, anything);
        check(!language.annotated(optional) && !dependency.annotated(sequenced), "constrained bottom on real holders");
        var evidence = new AnnotationBearing() {
            public <A extends java.lang.annotation.Annotation> boolean annotated(TypeDescriptor type) {
                return Metamodel.isAnnotated(type, this);
            }
            public java.lang.annotation.Annotation[] $getJavaAnnotations$() { return Evidence.class.getAnnotations(); }
            public boolean $isAnnotated$(Class<? extends java.lang.annotation.Annotation> symbol) {
                return Evidence.class.isAnnotationPresent(symbol);
            }
        };
        check(Metamodel.isAnnotated(optional, evidence) && !Metamodel.isAnnotated(sequenced, evidence)
                && Metamodel.isAnnotated(constrained, evidence)
                && Metamodel.isAnnotated(TypeDescriptor.klass(Marker.class), evidence), "original suffix, constrained bottom and mirror loader");
        try {
            language.annotated(TypeDescriptor.klass(MissingMirror.class));
            throw new AssertionError("A missing annotation mirror was accepted");
        } catch (ModelError expected) {
            check(expected.getCause() instanceof ClassNotFoundException && expected.getMessage().contains("MissingMirror$annotation$"),
                    "original missing-mirror error with underlying cause");
        }
        return new Object[]{singleton, language, boot, originalPackage, imported, dependency};
    }

    private static Class<?> component(Sequential<?> sequence) {
        try {
            var field = sequence.getClass().getDeclaredField("array");
            field.setAccessible(true);
            var carrier = (ceylon.language.Array<?>) field.get(sequence);
            return carrier.toArray().getClass().getComponentType();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static TypeDescriptor descriptor(Object value) {
        if (value instanceof ReifiedType reified) return reified.$getType$();
        return ((ArraySequence<?>) value).$getType$();
    }

    @Retention(RetentionPolicy.RUNTIME) @Ceylon(major = 8)
    public @interface Marker$annotation$ {}
    public @interface Marker {}
    public @interface MissingMirror {}
    @Marker$annotation$
    public static final class Evidence {}

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
