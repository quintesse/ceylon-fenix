import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.fenix.jvm.*;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Investigation of the real frontend and unchanged M7 backend, not an emitter. */
public class ModelProbe {
    record Case(String source, boolean check, boolean compile) {}
    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]); Files.createDirectories(out);
        var dependencies = new JavaDependencyInputs(List.of(Path.of(args[1])));
        var cases = new LinkedHashMap<String, Case>();
        cases.put("application", new Case(Files.readString(Path.of(args[2])), true, false));
        cases.put("predicates", new Case("shared void run() { print(\"\".empty); print(\"abc\".startsWith(\"a\")); print(\"abc\".endsWith(\"c\")); print(\"abc\".contains(\"b\")); }", true, false));
        cases.put("alias", new Case("import ceylon.language { Text=String } Boolean match(Text s) => s.contains(\"x\"); shared void run() { print(match(\"x\")); }", true, false));
        cases.put("snapshot_guard", new Case("void select(String? input) { variable String? source=input; while (true) { if (exists copy=source) { source=null; print(copy.startsWith(\"x\")); } else { break; } } } shared void run() { select(\"x\"); }", true, false));
        cases.put("post_guard", new Case("void select(String? input) { while (true) { if (exists input) {} else { break; } print(input.contains(\"x\")); break; } } shared void run() { select(\"x\"); }", true, false));
        cases.put("unchecked", new Case("import demo { Lines } shared void run() { print(Lines.next().startsWith(\"x\")); }", true, false));
        cases.put("optional_receiver", new Case("void select(String? s) { print(s.empty); } shared void run() {}", false, false));
        cases.put("broad_actual", new Case("shared void run() { print(\"abc\".contains(1)); print(\"abc\".startsWith([\"a\"])); }", true, false));
        cases.put("default", new Case("String fallback(String? s) => s else \"missing\"; shared void run() { print(fallback(null)); }", true, false));
        cases.put("unchecked_default", new Case("import demo { Lines } shared void run() { print(Lines.next() else \"missing\"); }", true, false));
        cases.put("dynamic", new Case("void scan(Integer first, Integer last) { for (i in first..last) { print(i); break; } } shared void run() { scan(3,1); }", true, false));
        cases.put("dynamic_return", new Case("Integer head(Integer first, Integer last) { for (i in first..last) { return i; } } shared void run() { print(head(1,2)); }", true, false));
        cases.put("dynamic_mutable", new Case("Integer endpoint(Integer n) => n; shared void run() { variable Integer last=3; for (i in endpoint(1)..endpoint(last)) { last=0; print(i); } }", true, false));
        cases.put("literal_control", new Case("shared void run() { for (i in 3..1) { print(i); } }", true, true));
        for (var entry : cases.entrySet()) {
            String name = entry.getKey(); Case c = entry.getValue();
            Files.writeString(out.resolve(name + ".ceylon"), c.source());
            var sources = List.of(new SourceUnit(name + ".ceylon", "", c.source()));
            var checked = CeylonTypechecker.check(sources, dependencies);
            System.out.println("CASE " + name + " CHECK=" + checked.successful() + " " + checked.diagnostics());
            if (checked.successful() != c.check()) throw new AssertionError(name + " checker");
            if (checked.successful()) checked.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    Declaration d = n.getDeclaration();
                    var string = n.getUnit().getStringDeclaration();
                    boolean exact = string.getMember(d.getName(), null, false) == d;
                    System.out.println(" MEMBER " + d.getQualifiedNameString() + " exactStringMember=" + exact
                        + " receiver=" + n.getPrimary().getTypeModel().asString()
                        + " static=" + n.getStaticMethodReference() + " operator=" + n.getMemberOperator().getNodeType());
                    if (d instanceof org.eclipse.ceylon.model.typechecker.model.Function f)
                        System.out.println(" FORMALS " + f.getFirstParameterList().getParameters().stream().map(p -> p.getType().asString()).toList());
                    if (n.getPrimary().getTypeModel().isExactly(n.getUnit().getStringType()) && !exact)
                        throw new AssertionError("String member identity mismatch");
                    super.visit(n);
                }
                @Override public void visit(Tree.RangeOp n) {
                    System.out.println(" RANGE " + n.getTypeModel().asString() + " genuine="
                        + (n.getTypeModel().getDeclaration() == n.getUnit().getRangeDeclaration())
                        + " operands=" + n.getLeftTerm().getNodeType() + "," + n.getRightTerm().getNodeType());
                    super.visit(n);
                }
                @Override public void visit(Tree.DefaultOp n) {
                    System.out.println(" DEFAULT left=" + n.getLeftTerm().getTypeModel().asString()
                        + " right=" + n.getRightTerm().getTypeModel().asString() + " result=" + n.getTypeModel().asString());
                    super.visit(n);
                }
                @Override public void visit(Tree.Block n) {
                    System.out.println(" FLOW returns=" + n.getDefinitelyReturns() + " transfers=" + n.getDefinitelyBreaksOrContinues());
                    super.visit(n);
                }
                @Override public void visit(Tree.Variable n) {
                    var d = n.getDeclarationModel();
                    System.out.println(" VARIABLE " + n.getNodeType() + " type=" + d.getType().asString()
                        + " unchecked=" + d.hasUncheckedNullType() + " original="
                        + (d.getOriginalDeclaration() == null ? "none" : d.getOriginalDeclaration().getName()));
                    super.visit(n);
                }
            }.setExceptionHandler((e,n) -> { throw new AssertionError(e); }));
            Path app = out.resolve(name + "-app");
            var compiled = CeylonJvmCompiler.compile(sources,
                new JvmCompileOptions(new EntryPoint("", "run"), app, dependencies));
            System.out.println(" COMPILE=" + compiled.successful() + " " + compiled.diagnostics());
            if (compiled.successful() != c.compile() || Files.exists(app) != c.compile())
                throw new AssertionError(name + " compiler/publication");
        }
        System.out.println("PASS 14 frontend/backend cases");
    }
}
