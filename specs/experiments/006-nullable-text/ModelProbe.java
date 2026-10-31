import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Real frontend probe; identity numbers are invocation-local, never source spellings. */
public class ModelProbe {
    public static void main(String[] args) throws Exception {
        var ids = new IdentityHashMap<Declaration,Integer>();
        java.util.function.Function<Declaration,Integer> id = d -> d == null ? -1 : ids.computeIfAbsent(d, k -> ids.size());
        var result = CeylonTypechecker.check(List.of(new SourceUnit("probe.ceylon", "", """
            import demo { Text }
            void accept(String? s) {}
            shared void run() {
                value raw = Text.read(); value copy = raw;
                if (exists raw) { print(raw); } else { accept(raw); }
                String? optional = copy;
                if (exists optional) { print(optional); } else { accept(optional); }
                if (exists copy) {} else { return; }
                print(copy);
            }
            """)), new JavaDependencyInputs(List.of(Path.of(args[0]))));
        if (!result.successful()) throw new AssertionError(result.diagnostics());
        result.units().getFirst().compilationUnit().visit(new Visitor() {
            void show(String node, TypedDeclaration d) {
                System.out.println(node + " #" + id.apply(d) + " " + d.getName() + " type=" + d.getType().asString()
                    + " unchecked=" + d.hasUncheckedNullType() + " original=#" + id.apply(d.getOriginalDeclaration()));
            }
            @Override public void visit(Tree.Variable n) { show(n.getClass().getSimpleName(), n.getDeclarationModel()); super.visit(n); }
            @Override public void visit(Tree.AttributeDeclaration n) { show("local", n.getDeclarationModel()); super.visit(n); }
            @Override public void visit(Tree.BaseMemberExpression n) {
                if (n.getDeclaration() instanceof TypedDeclaration d) show("read", d); super.visit(n);
            }
            @Override public void visit(Tree.QualifiedMemberExpression n) {
                var d = (TypedDeclaration)n.getDeclaration(); show("Java", d);
                if (d.getType().getDeclaration() != d.getUnit().getStringDeclaration()
                    || !d.hasUncheckedNullType() || !"java.lang.String".equals(d.getType().getUnderlyingType()))
                    throw new AssertionError("incorrect Java result model");
                super.visit(n);
            }
        }.setExceptionHandler((e,n) -> { throw new AssertionError(e); }));
    }
}
