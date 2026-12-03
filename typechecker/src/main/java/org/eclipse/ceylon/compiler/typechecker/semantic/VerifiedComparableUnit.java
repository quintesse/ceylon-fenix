package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned origin and declaration identities for the complete byte-pinned Comparable unit. */
public final class VerifiedComparableUnit {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Comparable.ceylon";
    static final int BYTES = 3917;
    static final String SHA256 = "15d74d3dd293132164bee6de52cb6655f8bb4e8a4ea9d6c98148b988cb2d6a57";
    private final CheckedUnit unit;
    private final Tree.InterfaceDefinition declaration;
    private final List<Tree.Declaration> owners;
    private final Set<Node> metadata;
    private VerifiedComparableUnit(CheckedUnit unit, Tree.InterfaceDefinition declaration,
                                   List<Tree.Declaration> owners, Set<Node> metadata) {
        this.unit = unit; this.declaration = declaration; this.owners = List.copyOf(owners); this.metadata = Set.copyOf(metadata);
    }
    static VerifiedComparableUnit verified(List<CheckedUnit> units, Module module) {
        return verified(units.stream().filter(u -> u.sourceName().equals(SOURCE)).findFirst().orElseThrow(), module);
    }
    static VerifiedComparableUnit verified(CheckedUnit unit, Module module) {
        var ds = unit.compilationUnit().getDeclarations();
        require(ds.size() == 1 && ds.getFirst() instanceof Tree.InterfaceDefinition);
        var declaration = (Tree.InterfaceDefinition)ds.getFirst();
        var model = declaration.getDeclarationModel();
        var pkg = module.getPackage("ceylon.language");
        var u = unit.compilationUnit().getUnit();
        require(model == pkg.getDirectMember("Comparable", null, false) && model.isShared()
                && model.getTypeParameters().size() == 1 && model.getSatisfiedTypes().isEmpty());
        var parameter = model.getTypeParameters().getFirst();
        require(parameter.isContravariant() && !parameter.isDefaulted() && parameter.getContainer() == model
                && parameter.getSatisfiedTypes().size() == 1);
        var bound = parameter.getSatisfiedTypes().getFirst();
        require(bound.getDeclaration() == model && bound.getTypeArgumentList().size() == 1
                && bound.getTypeArgumentList().getFirst().getDeclaration() == parameter && bound.getVarianceOverrides().isEmpty());
        var body = declaration.getInterfaceBody().getStatements();
        require(body.size() == 5 && body.getFirst() instanceof Tree.MethodDeclaration);
        var formal = ((Tree.MethodDeclaration)body.getFirst()).getDeclarationModel();
        require(formal == model.getDirectMember("compare", null, false) && formal.isShared() && formal.isFormal()
                && formal.getType().getDeclaration() == pkg.getDirectMember("Comparison", null, false));
        var owners = new ArrayList<Tree.Declaration>(); owners.add(declaration);
        for (int i = 0; i < body.size(); i++) {
            require(body.get(i) instanceof Tree.MethodDeclaration);
            var syntax = (Tree.MethodDeclaration)body.get(i); var f = syntax.getDeclarationModel();
            require(f.getContainer() == model && f.isShared() && f.getTypeParameters().isEmpty()
                    && f.getParameterLists().size() == 1 && f.getFirstParameterList().getParameters().size() == 1);
            var p = f.getFirstParameterList().getParameters().getFirst();
            require(!p.isDefaulted() && !p.isSequenced() && p.getType().getDeclaration() == parameter);
            if (i == 0) require(syntax.getSpecifierExpression() == null);
            else {
                String name = List.of("largerThan", "smallerThan", "notSmallerThan", "notLargerThan").get(i - 1);
                require(f == model.getDirectMember(name, null, false) && f.isDefault() && f.getType().isExactly(u.getBooleanType()));
                Tree.Term term = syntax.getSpecifierExpression().getExpression().getTerm();
                if (i >= 3) { require(term instanceof Tree.NotOp); term = ((Tree.NotOp)term).getTerm(); }
                require(term instanceof Tree.IdenticalOp);
                var op = (Tree.IdenticalOp)term;
                require(op.getLeftTerm() instanceof Tree.InvocationExpression && op.getRightTerm() instanceof Tree.BaseMemberExpression);
                var call = (Tree.InvocationExpression)op.getLeftTerm();
                require(call.getPrimary() instanceof Tree.BaseMemberExpression m && m.getDeclaration() == formal);
                var args = call.getPositionalArgumentList().getPositionalArguments();
                require(args.size() == 1 && args.getFirst() instanceof Tree.ListedArgument a
                        && a.getExpression().getTerm() instanceof Tree.BaseMemberExpression m && m.getDeclaration() == p.getModel());
                require(((Tree.BaseMemberExpression)op.getRightTerm()).getDeclaration()
                        == pkg.getDirectMember(i == 1 || i == 4 ? "larger" : "smaller", null, false));
            }
            owners.add(syntax);
        }
        Set<Node> metadata = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var site : owners) {
            var list = site.getAnnotationList();
            require(list.getAnonymousAnnotation() != null && list.getAnonymousAnnotation().getStringLiteral() != null);
            var annotations = list.getAnnotations();
            if (site == declaration) {
                require(annotations.size() == 4);
                var see = arguments(annotations.getFirst(), "see");
                require(see.size() == 6);
                var targets = List.of("Comparison", "sort", "max", "min", "largest", "smallest");
                for (int i = 0; i < 6; i++) {
                    require(see.get(i) instanceof Tree.MetaLiteral m && m.getDeclaration() == pkg.getDirectMember(targets.get(i), null, false));
                }
                require(stringArgument(annotations.get(1), "by", "Gavin") && stringArgument(annotations.get(2), "tagged", "Comparisons"));
            } else if (site == owners.get(1)) {
                require(annotations.size() == 3);
                var see = arguments(annotations.getFirst(), "see");
                require(see.size() == 1 && see.getFirst() instanceof Tree.MemberLiteral m
                        && m.getDeclaration() == u.getObjectDeclaration().getDirectMember("equals", null, false));
            } else require(annotations.size() == 3 && stringArgument(annotations.getFirst(), "since", "1.1.0"));
            list.visit(new Visitor() { @Override public void visitAny(Node n) { metadata.add(n); super.visitAny(n); } });
        }
        return new VerifiedComparableUnit(unit, declaration, owners, metadata);
    }
    private static List<Tree.Term> arguments(Tree.Annotation annotation, String name) {
        require(annotation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == annotation.getUnit().getLanguageModuleDeclaration(name)
                && annotation.getNamedArgumentList() == null && annotation.getPositionalArgumentList() != null);
        return annotation.getPositionalArgumentList().getPositionalArguments().stream()
                .map(a -> ((Tree.ListedArgument)a).getExpression().getTerm()).toList();
    }
    private static boolean stringArgument(Tree.Annotation annotation, String name, String text) {
        var args = arguments(annotation, name);
        return args.size() == 1 && args.getFirst() instanceof Tree.StringLiteral literal && literal.getText().equals(text);
    }
    private static void require(boolean condition) { if (!condition) throw new IllegalStateException("Unexpected pinned Comparable model"); }
    public CheckedUnit unit() { return unit; }
    public Tree.InterfaceDefinition declaration() { return declaration; }
    public List<Tree.Declaration> metadataOwners() { return owners; }
    public Set<Node> metadata() { return metadata; }
    public boolean owns(org.eclipse.ceylon.model.typechecker.model.Declaration d) {
        return d == declaration.getDeclarationModel() || owners.stream().anyMatch(o -> o.getDeclarationModel() == d);
    }
}
