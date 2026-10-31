import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.jvm.*;

/** Real frontend and unchanged production backend; no lowering sketch. */
public class FrontendProbe {
    public static void main(String[] args) throws Exception {
        Path out=Path.of(args[0]); Files.createDirectories(out);
        var cases=new LinkedHashMap<String,String>();
        cases.put("string", "shared void run() { print(\"a😀b\".size); print(\"a😀b\".contains('😀')); print(\"abc\".startsWith(['a','b'])); }");
        cases.put("iteration", "shared void run() { value xs=Singleton(42); for (x in xs) { print(x); } for (x in empty) {} }");
        cases.put("ceylon_function", "shared void run() { print(emptyOrSingleton(42).size); }");
        cases.put("objects", "shared interface Named { shared formal String name; } shared class Label(shared actual String name) satisfies Named {} String read(Named item) => item.name; shared void run() { print(read(Label(\"ready\"))); }");
        cases.put("callable", "shared void run() { value xs={1,2,3}.map((Integer n) => n+1); for (n in xs) { print(n); } }");
        cases.put("exception", "shared void run() { try { throw Exception(\"probe\"); } catch (Exception e) { print(e.message); } }");
        cases.put("metamodel", "import ceylon.language.meta { type } shared void run() { print(type(\"x\").string); }");
        cases.put("generic_class", "shared class Box<T>(shared T item) {} shared void run() { value box=Box(42); print(box.item); }");
        int count=0;
        for (var entry:cases.entrySet()) {
            var source=new SourceUnit(entry.getKey()+".ceylon","",entry.getValue());
            Files.writeString(out.resolve(source.sourceName()),source.source());
            var result=CeylonTypechecker.check(List.of(source));
            System.out.println("CASE "+entry.getKey()+" checked="+result.successful()+" "+result.diagnostics());
            if(!result.successful()) throw new AssertionError(entry.getKey());
            result.units().getFirst().compilationUnit().visit(new Visitor(){
                @Override public void visit(Tree.MemberOrTypeExpression n) {
                    if(n.getDeclaration()!=null) System.out.println(" TARGET "+n.getDeclaration().getQualifiedNameString()+
                        " type="+(n.getTypeModel()==null?"none":n.getTypeModel().asString()));
                    super.visit(n);
                }
            }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
            Path target=out.resolve(entry.getKey()+"-app");
            var compiled=CeylonJvmCompiler.compile(List.of(source),new JvmCompileOptions(new EntryPoint("","run"),target));
            System.out.println(" COMPILE="+compiled.successful()+" "+compiled.diagnostics());
            if(compiled.successful()||Files.exists(target)) throw new AssertionError("Unexpected executable support");
            count++;
        }
        System.out.println("PASS "+count+" semantic cases with expected whole-program executable rejection");
    }
}
