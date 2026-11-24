import ceylon.language.identityHash_;
import ceylon.language.infinity_;
import java.util.Arrays;

public class JvmLeafObserver {
    public static void main(String[] args) throws Exception {
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var members = Arrays.stream(program.getDeclaredMethods()).toList();
        var makeTag = members.stream().filter(method -> method.getParameterCount() == 0
                && method.getReturnType().getEnclosingClass() == program).findFirst().orElseThrow();
        var hashTag = members.stream().filter(method -> method.getReturnType() == long.class
                && Arrays.equals(method.getParameterTypes(), new Class<?>[] {Object.class})).findFirst().orElseThrow();
        makeTag.setAccessible(true);
        hashTag.setAccessible(true);
        var sameObject = makeTag.invoke(null);
        long expected = (long) System.identityHashCode(sameObject);
        if (identityHash_.identityHash(sameObject) != expected || (long) hashTag.invoke(null, sameObject) != expected)
            throw new AssertionError("Identity hash on the same Ceylon source instance");
        if (Double.doubleToRawLongBits(infinity_.get_()) != Double.doubleToRawLongBits(Double.POSITIVE_INFINITY))
            throw new AssertionError("Infinity getter");
        for (var owner : new Class<?>[] {identityHash_.class, infinity_.class}) {
            if (!owner.getProtectionDomain().getCodeSource().getLocation().toString().endsWith("/relocated/leaves.jar"))
                throw new AssertionError("Expected relocated language runtime owner: " + owner);
        }
        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
    }
}
