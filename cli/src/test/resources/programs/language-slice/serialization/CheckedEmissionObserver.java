package ceylon.language.serialization;

import ceylon.language.impl.rethrow_;
import ceylon.language.meta.declaration.Variance;
import ceylon.language.meta.declaration.contravariant_;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.declaration.invariant_;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import org.eclipse.ceylon.compiler.java.Util;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class CheckedEmissionObserver {
    public static void main(String[] args) throws Exception {
        verify(Path.of(args[0]).toRealPath(), Path.of(args[1]).toRealPath());
    }

    static void verify(Path runtime, Path observer) throws Exception {
        check(!runtime.equals(observer) && origin(CheckedEmissionObserver.class).equals(observer), "separate observer origin");
        for (var owner : List.of(rethrow_.class, Util.class, Variance.class, invariant_.class, covariant_.class, contravariant_.class)) {
            check(origin(owner).equals(runtime), "relocated runtime owner " + owner);
        }
        check(rethrow_.class.getMethod("rethrow", Throwable.class).getExceptionTypes().length == 0
                && Util.class.getMethod("rethrow", Throwable.class).getExceptionTypes().length == 0, "unchecked Java call boundary");
        propagates(new IOException("checked direct"), rethrow_::rethrow);
        propagates(new AssertionError("error direct"), rethrow_::rethrow);
        propagates(new IOException("checked delegate"), Util::rethrow);
        propagates(new AssertionError("error delegate"), Util::rethrow);

        Variance in = invariant_.get_();
        Variance co = covariant_.get_();
        Variance contra = contravariant_.get_();
        check(in == invariant_.get_() && co == covariant_.get_() && contra == contravariant_.get_(), "canonical holders");
        check(in != co && in != contra && co != contra, "distinct cases");
        render(in, "Invariant");
        render(co, "Covariant");
        render(contra, "Contravariant");
        for (var value : List.of(in, co, contra)) {
            check(Arrays.equals(value.getClass().getInterfaces(), new Class<?>[] {Variance.class}), "actual satisfaction edge");
            check(value.getClass().getMethod("get_").getReturnType() == value.getClass(), "concrete get_ carrier");
        }
        var pkg = "ceylon.language.meta.declaration::";
        check(Arrays.equals(Variance.class.getAnnotation(CaseTypes.class).value(),
                new String[] {pkg + "invariant", pkg + "covariant", pkg + "contravariant"}), "checked case order");
        check(Variance.$TypeDescriptor$.equals(TypeDescriptor.klass(Variance.class))
                && Variance.$TypeDescriptor$.getKlass() == Variance.class && Variance.$TypeDescriptor$.arguments().isEmpty(),
                "nominal descriptor");
    }

    private static void propagates(Throwable original, Consumer<Throwable> invoke) {
        try {
            invoke.accept(original);
        } catch (Throwable thrown) {
            check(thrown == original, "original throwable identity");
            return;
        }
        throw new AssertionError("throw did not propagate");
    }

    private static void render(Variance value, String expected) {
        check(expected.equals(value.getString()) && expected.equals(value.toString()), "both virtual renders for " + expected);
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
