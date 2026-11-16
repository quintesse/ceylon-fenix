package org.eclipse.ceylon.compiler.typechecker.semantic;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;

/** Read-only inspection of the staged compiler's fresh checked bootstrap. */
public final class Inspect {
    public static void main(String[] args) {
        var bootstrap = LanguageBootstrap.load();
        for (String file : new String[] {"Finished", "functions", "Comparison"}) {
            var checked = bootstrap.units().stream()
                    .filter(u -> u.sourceName().endsWith("/" + file + ".ceylon"))
                    .findFirst().orElseThrow();
            var tree = checked.compilationUnit();
            var unit = tree.getUnit();
            System.out.println(file + " declarations=" + tree.getDeclarations().size());
            for (var declaration : tree.getDeclarations()) {
                var model = declaration.getDeclarationModel();
                System.out.println("  " + declaration.getNodeType() + " " + model.getQualifiedNameString()
                        + " packageIdentity=" + (model == unit.getLanguageModuleDeclaration(model.getName())));
                if (declaration instanceof Tree.ClassDefinition klass) {
                    System.out.println("  abstract=" + klass.getDeclarationModel().isAbstract()
                            + " cases=" + klass.getDeclarationModel().getCaseTypes()
                            + " extends=" + klass.getDeclarationModel().getExtendedType());
                }
                if (declaration instanceof Tree.ObjectDefinition object) {
                    var anonymous = object.getAnonymousClass();
                    System.out.println("  valueTypeIsAnonymous=" + (object.getDeclarationModel().getType().getDeclaration() == anonymous)
                            + " extends=" + anonymous.getExtendedType()
                            + " identifiable=" + anonymous.getType().isSubtypeOf(unit.getIdentifiableType()));
                }
            }
            tree.visit(new Visitor() {
                @Override public void visit(Tree.SpecifierStatement n) {
                    System.out.println("  specifier line=" + n.getToken().getLine()
                            + " refinement=" + n.getRefinement()
                            + " declaration=" + n.getDeclaration().getQualifiedNameString()
                            + " refined=" + n.getRefined().getQualifiedNameString()
                            + " expression=" + n.getSpecifierExpression().getExpression().getTerm().getNodeType());
                    super.visit(n);
                }
                @Override public void visit(Tree.MetaLiteral n) {
                    System.out.println("  metadata " + n.getNodeType() + " " + n.getDeclaration().getQualifiedNameString());
                    super.visit(n);
                }
            });
        }
        var caller = CeylonTypechecker.check(java.util.List.of(new SourceUnit("caller.ceylon", "", """
                Finished end() => finished;
                shared void run() {
                    value inferred = finished;
                    print(finished.string);
                    print(end().string);
                    print(inferred.string);
                }
                """)));
        if (!caller.successful()) throw new AssertionError(caller.diagnostics());
        caller.units().getFirst().compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression n) {
                System.out.println("caller line=" + n.getToken().getLine()
                        + " receiver=" + n.getPrimary().getTypeModel().asString()
                        + " target=" + n.getDeclaration().getQualifiedNameString());
                super.visit(n);
            }
        });
    }
}
