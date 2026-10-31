import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.fenix.jvm.*;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Runs real APIs. The runner selects baseline or deliberately incomplete experimental overlays. */
public class Probe {
    static Path output;
    static JavaDependencyInputs dependencies;
    static List<SourceUnit> source(String name, String text) {
        return List.of(new SourceUnit(name + ".ceylon", "app", text));
    }
    static void require(boolean ok, Object detail) {
        if (!ok) throw new AssertionError(detail);
    }
    static TypecheckResult check(String name, String text, boolean expected) throws Exception {
        var result = CeylonTypechecker.check(source(name, text), dependencies);
        System.out.println("CHECK " + name + "=" + result.successful() + " " + result.diagnostics());
        require(result.successful() == expected, name);
        return result;
    }
    static void compile(String name, String text, boolean expected) throws Exception {
        var destination = output.resolve(name);
        var result = CeylonJvmCompiler.compile(source(name, text),
            new JvmCompileOptions(new EntryPoint("app", "run"), destination, dependencies));
        System.out.println("COMPILE " + name + "=" + result.successful() + " " + result.diagnostics());
        require(result.successful() == expected, name);
        require(expected || !Files.exists(destination), "failed compilation published " + name);
    }
    public static void main(String[] args) throws Exception {
        output = Path.of(args[1]);
        dependencies = new JavaDependencyInputs(List.of(Path.of(args[2])));
        String candidate = Files.readString(Path.of(args[3]));
        if (args[0].equals("baseline")) {
            check("candidate", candidate, false);
            compile("candidate", candidate, false);
            dependencies = JavaDependencyInputs.empty();
            String range = "shared void run(){ for (i in 3..1) { print(i); } }";
            var checked = check("range", range, true);
            checked.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.RangeOp n) {
                    System.out.println("RANGE type=" + n.getTypeModel().asString()); super.visit(n);
                }
            });
            compile("range", range, false);
            check("optional", "shared void run(){ String? s=null; if(exists s){print(s);} }", true);
            compile("optional", "shared void run(){ String? s=null; if(exists s){print(s);} }", false);
            return;
        }
        if (args[0].equals("returns")) {
            String text = "import demo { Returns } shared void run(){ String text=Returns.absent(); print(text); }";
            var result = check("unchecked-result", text, true);
            result.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    var f = (Function)n.getDeclaration();
                    System.out.println("RESULT type=" + f.getType().asString() + " unchecked=" + f.hasUncheckedNullType()
                        + " underlying=" + f.getType().getUnderlyingType());
                    require(f.hasUncheckedNullType(), "missing unchecked-null flag"); super.visit(n);
                }
            }.setExceptionHandler((e,n) -> {throw new AssertionError(e);}));
            compile("unsafe-null", text, true); // Deliberate counterexample: no null fence is implemented.
            check("forward-null", "import demo { Returns, TextOps } shared void run(){ TextOps.write(Returns.absent()); }", true);
            check("narrow-result", "import demo { Returns } shared void run(){ if(exists s=Returns.absent()){print(s);} }", true);
            return;
        }
        var first = check("candidate", candidate, true);
        var owners = new ArrayList<Declaration>();
        for (var r : List.of(first, check("candidate-again", candidate, true)))
            r.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    var f = (Function)n.getDeclaration(); var u = f.getUnit();
                    require(r.javaBindings().isOwner((Declaration)f.getContainer()), "owner identity");
                    require(r.javaBindings().staticTarget(f).isPresent(), "target identity");
                    if (f.getName().equals("write")) {
                        owners.add((Declaration)f.getContainer());
                        require(f.isDeclaredVoid() && f.getType().getDeclaration() == u.getAnythingDeclaration(), "void model");
                        var p = f.getFirstParameterList().getParameters().getFirst().getType();
                        require(u.isOptionalType(p) && p.getUnderlyingType().equals("java.lang.String"), "String parameter");
                        require(u.getDefiniteType(p).getDeclaration() == u.getStringDeclaration(), "real String identity");
                        System.out.println("MODEL write result=Anything declaredVoid=true parameter=" + p.asString()
                            + " underlying=" + p.getUnderlyingType());
                    }
                    super.visit(n);
                }
            }.setExceptionHandler((e,n) -> {throw new AssertionError(e);}));
        require(owners.getFirst() != owners.getLast(), "models reused");
        compile("candidate", candidate, true);
        String prefix="import demo { TextOps } shared void run(){";
        check("null-arg", prefix + "TextOps.write(null);}", true);
        compile("null-arg", prefix + "TextOps.write(null);}", false);
        check("wrong-arg", prefix + "TextOps.write(1);}", false);
        compile("void-value", prefix + "value x=TextOps.write(\"bad\");}", false);
        compile("void-argument", prefix + "TextOps.write(TextOps.write(\"bad\"));}", false);
        compile("throwing", prefix + "TextOps.explode(\"boom\"); TextOps.write(\"unreachable\");}", true);
        check("string-result-excluded", "import demo { Returns } shared void run(){}", false);
        check("lookalike-string", "import demo { Lookalike } shared void run(){}", false);
        check("jdk-hidden", "import java.lang { String } shared void run(){}", false);
        check("constructor", prefix + "value x=TextOps();}", false);
        check("callable", prefix + "value x=TextOps.write;}", false);
        System.out.println("PROBE PASS");
    }
}
