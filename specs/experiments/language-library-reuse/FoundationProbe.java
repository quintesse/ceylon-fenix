import org.eclipse.ceylon.compiler.java.language.VariableBox;
import org.eclipse.ceylon.compiler.java.language.VariableBoxLong;
import org.eclipse.ceylon.compiler.java.language.Getter;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;

/** Java-only control of unchanged, independently compilable legacy helpers. */
public class FoundationProbe {
    @TypeInfo("ceylon.language::String") public static String value() { return "ok"; }
    public static void main(String[] args) throws Exception {
        VariableBoxLong count = new VariableBoxLong(40);
        Getter<Long> next = () -> ++count.ref;
        if (next.get_()!=41 || next.get_()!=42 || count.ref!=42) throw new AssertionError();
        VariableBox<String> text = new VariableBox<>(null);
        Getter<String> read = () -> text.ref;
        if (read.get_()!=null) throw new AssertionError();
        text.ref="a\ud83d\ude00b";
        if (!read.get_().equals(text.ref)) throw new AssertionError();
        if (!FoundationProbe.class.getMethod("value").getAnnotation(TypeInfo.class).value()
                .equals("ceylon.language::String")) throw new AssertionError();
        System.out.println("foundation: capture=42, nullable-reference, metadata=ok");
    }
}
