import ceylon.language.Boolean;
import ceylon.language.ParseException;
import ceylon.language.false_;
import ceylon.language.true_;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class ObserveNativeTruth {
    private static void must(boolean condition) {
        if (!condition) throw new AssertionError();
    }
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        for (var type:new Class<?>[]{Boolean.class, true_.class, false_.class, ParseException.class})
            must(runtime.equals(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()));
        var yes = Boolean.instance(true);
        var no = Boolean.instance(false);
        must(yes == true_.get_() && no == false_.get_() && yes.booleanValue() && !no.booleanValue());
        must(Boolean.parse("true") == yes && Boolean.parse("false") == no);
        var error = (ParseException) Boolean.parse("truth");
        must(error.getClass().getSuperclass() == ceylon.language.Exception.class
                && "illegal format for Boolean".equals(error.getMessage()));
        try { Boolean.parse(null); throw new AssertionError(); }
        catch (ceylon.language.AssertionError thrown) {
            must("null argument in native code".equals(thrown.getMessage()));
        }
        must(((TypeDescriptor.Class) yes.$getType$()).getKlass() == true_.class && ((TypeDescriptor.Class) no.$getType$()).getKlass() == false_.class);
        System.out.println("true and false retain native identity and original parse outcomes");
    }
}
