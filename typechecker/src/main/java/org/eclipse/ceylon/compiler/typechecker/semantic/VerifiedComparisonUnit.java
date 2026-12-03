package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Invocation-owned declaration identities for the complete byte-pinned Comparison unit. */
public final class VerifiedComparisonUnit {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Comparison.ceylon";
    static final int BYTES = 1287;
    static final String SHA256 = "45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12";
    private final CheckedUnit unit;
    private final Tree.ClassDefinition base;
    private final List<Tree.ObjectDefinition> cases;
    private final List<Tree.Declaration> metadataOwners;
    private final Set<Node> metadata;
    private VerifiedComparisonUnit(CheckedUnit unit, Tree.ClassDefinition base, List<Tree.ObjectDefinition> cases,
                                   List<Tree.Declaration> owners, Set<Node> metadata) {
        this.unit = unit; this.base = base; this.cases = List.copyOf(cases);
        this.metadataOwners = List.copyOf(owners); this.metadata = Set.copyOf(metadata);
    }
    static VerifiedComparisonUnit verified(List<CheckedUnit> units, Module module) {
        return verified(units.stream().filter(u -> u.sourceName().equals(SOURCE)).findFirst().orElseThrow(), module);
    }
    static VerifiedComparisonUnit verified(CheckedUnit unit, Module module) {
        var ds = unit.compilationUnit().getDeclarations();
        require(ds.size() == 4 && ds.getFirst() instanceof Tree.ClassDefinition);
        var base = (Tree.ClassDefinition)ds.getFirst();
        var model = base.getDeclarationModel();
        var pkg = module.getPackage("ceylon.language");
        var u = unit.compilationUnit().getUnit();
        require(model == pkg.getDirectMember("Comparison", null, false) && model.isAbstract() && model.isShared()
                && model.getTypeParameters().isEmpty() && model.getExtendedType().getDeclaration() == u.getBasicDeclaration()
                && model.getCaseTypes().size() == 3 && base.getParameterList().getParameters().size() == 1);
        var p = base.getParameterList().getParameters().getFirst().getParameterModel();
        var string = (Value)p.getModel();
        require(!p.isDefaulted() && !p.isSequenced() && string.isShared() && string.isActual() && !string.isVariable()
                && string.getContainer() == model && string.getType().isExactly(u.getStringType())
                && string.getRefinedDeclaration() == u.getObjectDeclaration().getDirectMember("string", null, false));
        require(base.getClassBody().getStatements().size() == 1);
        var formalSyntax = (Tree.AttributeDeclaration)base.getClassBody().getStatements().getFirst();
        var formal = formalSyntax.getDeclarationModel();
        require(formal == model.getDirectMember("reversed", null, false) && formal.isFormal() && formal.isShared()
                && !formal.isVariable() && formal.getType().isExactly(model.getType())
                && formalSyntax.getSpecifierOrInitializerExpression() == null);
        var cases = new ArrayList<Tree.ObjectDefinition>();
        var seen = Collections.newSetFromMap(new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Declaration, Boolean>());
        for (var d : ds.subList(1, 4)) {
            require(d instanceof Tree.ObjectDefinition);
            var c = (Tree.ObjectDefinition)d; var value = c.getDeclarationModel(); var anonymous = c.getAnonymousClass();
            require(List.of("equal", "smaller", "larger").contains(value.getName()) && seen.add(value)
                    && value == pkg.getDirectMember(value.getName(), null, false) && value.isShared()
                    && anonymous.isAnonymous() && value.getType().getDeclaration() == anonymous
                    && anonymous.getExtendedType().getDeclaration() == model
                    && model.getCaseTypes().stream().anyMatch(t -> t.getDeclaration() == anonymous)
                    && base.getCaseTypes().getBaseMemberExpressions().stream().anyMatch(e -> e.getDeclaration() == value));
            var body = c.getClassBody().getStatements(); require(body.size() == 1 && body.getFirst() instanceof Tree.SpecifierStatement);
            var getter = (Tree.SpecifierStatement)body.getFirst();
            require(getter.getRefinement() && getter.getRefined() == formal && getter.getDeclaration() instanceof Value);
            var actual = (Value)getter.getDeclaration();
            require(actual.getContainer() == anonymous && actual.isActual() && actual.isShared() && !actual.isVariable()
                    && actual.getRefinedDeclaration() == formal && actual.getType().isExactly(model.getType())
                    && getter.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                    && getter.getBaseMemberExpression() instanceof Tree.BaseMemberExpression member && member.getDeclaration() == actual);
            var returned = getter.getSpecifierExpression().getExpression().getTerm();
            String targetName = value.getName().equals("smaller") ? "larger" : "smaller";
            require(value.getName().equals("equal") ? returned instanceof Tree.This
                    : returned instanceof Tree.BaseMemberExpression member
                        && member.getDeclaration() == pkg.getDirectMember(targetName, null, false));
            var args = c.getExtendedType().getInvocationExpression().getPositionalArgumentList().getPositionalArguments();
            require(args.size() == 1 && args.getFirst() instanceof Tree.ListedArgument argument
                    && argument.getExpression().getTerm() instanceof Tree.StringLiteral literal
                    && literal.getText().equals(value.getName()));
            cases.add(c);
        }
        var owners = new ArrayList<Tree.Declaration>(ds); owners.add(formalSyntax);
        Set<Node> metadata = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var site : owners) {
            var annotations = site.getAnnotationList();
            require(annotations.getAnonymousAnnotation() != null && annotations.getAnonymousAnnotation().getStringLiteral() != null
                    && annotations.getAnonymousAnnotation().getStringTemplate() == null);
            var as = annotations.getAnnotations();
            if (site == base) {
                require(as.size() == 5 && argument(as.get(0), "see") instanceof Tree.InterfaceLiteral target
                        && target.getDeclaration() == pkg.getDirectMember("Comparable", null, false)
                        && stringArgument(as.get(1), "by", "Gavin") && stringArgument(as.get(2), "tagged", "Comparisons"));
            } else if (site == formalSyntax) require(as.size() == 3 && stringArgument(as.getFirst(), "since", "1.2.0"));
            else require(as.size() == 2 && stringArgument(as.getFirst(), "tagged", "Comparisons"));
            annotations.visit(new Visitor() { @Override public void visitAny(Node n) { metadata.add(n); super.visitAny(n); } });
        }
        return new VerifiedComparisonUnit(unit, base, cases, owners, metadata);
    }
    private static Tree.Term argument(Tree.Annotation annotation, String name) {
        if (annotation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == annotation.getUnit().getLanguageModuleDeclaration(name)
                && annotation.getNamedArgumentList() == null && annotation.getPositionalArgumentList() != null
                && annotation.getPositionalArgumentList().getPositionalArguments().size() == 1
                && annotation.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument)
            return argument.getExpression().getTerm();
        return null;
    }
    private static boolean stringArgument(Tree.Annotation annotation, String name, String text) {
        return argument(annotation, name) instanceof Tree.StringLiteral literal && literal.getText().equals(text);
    }
    private static void require(boolean condition) { if (!condition) throw new IllegalStateException("Unexpected pinned Comparison model"); }
    public CheckedUnit unit() { return unit; }
    public Tree.ClassDefinition base() { return base; }
    public List<Tree.ObjectDefinition> cases() { return cases; }
    public List<Tree.Declaration> metadataOwners() { return metadataOwners; }
    public Set<Node> metadata() { return metadata; }
    public boolean owns(org.eclipse.ceylon.model.typechecker.model.Declaration d) {
        return d == base.getDeclarationModel() || cases.stream().anyMatch(c -> d == c.getDeclarationModel() || d == c.getAnonymousClass());
    }
}
