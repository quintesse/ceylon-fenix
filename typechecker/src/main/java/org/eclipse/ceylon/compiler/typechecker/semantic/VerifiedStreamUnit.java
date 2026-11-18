package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Checked identities for the complete Iterator and selected intact Iterable bodies. */
public final class VerifiedStreamUnit {
    public record Resource(String name, int bytes, String sha256) {
        public String source() { return LanguageBootstrap.ROOT+"ceylon/language/"+name+".ceylon"; }
    }
    public static final List<Resource> RESOURCES=List.of(
        new Resource("Iterator",1874,"205d8145f4f3cabb171c0a746fbd8555f2a12eb1ecbf5b36c300a9e098890422"),
        new Resource("Iterable",71556,"444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd"),
        new Resource("Category",4401,"8d1795598b62bf331783648ae89a826656f51def8d6ea756707ed3bea6514878"));
    public static final Set<String> DEFAULTS=Set.of("empty","size","each","count","any","every","fold","filter");
    private final CheckedUnit unit;
    private final Tree.InterfaceDefinition syntax;
    private final List<Tree.Declaration> owners;
    private final Set<Node> metadata;
    private VerifiedStreamUnit(CheckedUnit unit,Tree.InterfaceDefinition syntax,List<Tree.Declaration> owners,Set<Node> metadata) {
        this.unit=unit;this.syntax=syntax;this.owners=List.copyOf(owners);this.metadata=Set.copyOf(metadata);
    }
    static VerifiedStreamUnit verified(Resource resource,List<CheckedUnit> units,Module module) {
        var matches=units.stream().filter(u->u.sourceName().equals(resource.source())).toList();require(matches.size()==1);
        var unit=matches.getFirst();var ds=unit.compilationUnit().getDeclarations();
        require(ds.size()==(resource.name().equals("Iterable")?5:1) && ds.getFirst() instanceof Tree.InterfaceDefinition);
        var syntax=(Tree.InterfaceDefinition)ds.getFirst();var model=syntax.getDeclarationModel();var pkg=module.getPackage("ceylon.language");
        require(model==pkg.getDirectMember(resource.name(),null,false) && model.isShared());
        var ps=model.getTypeParameters();boolean iterable=resource.name().equals("Iterable");
        require(ps.size()==(iterable?2:1));
        for(var p:ps) require(p.getContainer()==model && p.isCovariant() && !p.isContravariant() && p.isDefaulted()==iterable);
        if(iterable) {
            require(ps.getFirst().getDefaultTypeArgument().getDeclaration()==pkg.getDirectMember("Anything",null,false)
                && ps.getLast().getDefaultTypeArgument().getDeclaration()==pkg.getDirectMember("Null",null,false)
                && ps.getLast().getSatisfiedTypes().size()==1 && ps.getLast().getSatisfiedTypes().getFirst().getDeclaration()==pkg.getDirectMember("Null",null,false));
            require(model.getSatisfiedTypes().size()==1);var edge=model.getSatisfiedTypes().getFirst();
            require(edge.getDeclaration()==pkg.getDirectMember("Category",null,false) && edge.getVarianceOverrides().isEmpty()
                && edge.getTypeArgumentList().size()==1 && edge.getTypeArgumentList().getFirst().getDeclaration()==pkg.getDirectMember("Object",null,false));
        } else require(model.getSatisfiedTypes().isEmpty());
        var owners=new ArrayList<Tree.Declaration>();owners.add(syntax);
        for(var statement:syntax.getInterfaceBody().getStatements()) if(statement instanceof Tree.Declaration d) {
            var member=d.getDeclarationModel();
            if(!iterable || member.getName().equals("iterator") || DEFAULTS.contains(member.getName())) {
                require(member==model.getDirectMember(member.getName(),null,false) && member.isShared() && member.getContainer()==model);
                require(member.isFormal()==(!iterable || member.getName().equals("iterator")));
                if(member instanceof Function f) require((member.getName().equals("fold") ? f.getTypeParameters().size()==1 : f.getTypeParameters().isEmpty()) && f.getParameterLists().size()==1);
                if(iterable && member.getName().equals("fold")) {
                    var f=(Function)member;var r=f.getTypeParameters().getFirst();
                    require(r.getContainer()==f && !r.isCovariant() && !r.isContravariant() && !r.isDefaulted() && !r.isConstrained());
                    require(f.isDefault() && f.getType().getDeclaration()==r);
                    var inputs=f.getFirstParameterList().getParameters();require(inputs.size()==2);
                    for(var input:inputs)require(!input.isDefaulted() && !input.isSequenced());
                    require(inputs.getFirst().getType().getDeclaration()==r && inputs.getLast().getModel() instanceof Function);
                    var callback=(Function)inputs.getLast().getModel();
                    require(callback.getType().getDeclaration()==r && callback.getTypeParameters().isEmpty() && callback.getParameterLists().size()==1);
                    var args=callback.getFirstParameterList().getParameters();require(args.size()==2);
                    require(args.getFirst().getType().getDeclaration()==r && args.getLast().getType().getDeclaration()==ps.getFirst());
                    for(var arg:args) require(!arg.isDefaulted() && !arg.isSequenced() && arg.getModel() instanceof Value);
                    require(d instanceof Tree.MethodDefinition block && block.getBlock().getStatements().stream().anyMatch(statementNode->statementNode instanceof Tree.ForStatement));
                } else if(iterable && member.getName().equals("filter")) {
                    var f=(Function)member;require(f.isDefault() && !f.isActual() && !f.isDeclaredVoid());
                    var result=f.getType();require(result.getDeclaration()==model && result.getTypeArgumentList().size()==2
                        && result.getTypeArgumentList().getFirst().getDeclaration()==ps.getFirst()
                        && result.getTypeArgumentList().getLast().getDeclaration()==pkg.getDirectMember("Null",null,false));
                    var inputs=f.getFirstParameterList().getParameters();require(inputs.size()==1);
                    var parameter=inputs.getFirst();require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Function);
                    var callback=(Function)parameter.getModel();require(!callback.isDeclaredVoid() && callback.getTypeParameters().isEmpty()
                        && callback.getType().getDeclaration()==pkg.getDirectMember("Boolean",null,false) && callback.getParameterLists().size()==1);
                    var args=callback.getFirstParameterList().getParameters();require(args.size()==1 && !args.getFirst().isDefaulted()
                        && !args.getFirst().isSequenced() && args.getFirst().getModel() instanceof Value && args.getFirst().getType().getDeclaration()==ps.getFirst());
                    require(d instanceof Tree.MethodDeclaration);
                    var expression=((Tree.MethodDeclaration)d).getSpecifierExpression().getExpression();
                    require(expression.getTerm() instanceof Tree.SequenceEnumeration);
                    var enumeration=(Tree.SequenceEnumeration)expression.getTerm();require(enumeration.getStatements().isEmpty()
                        && enumeration.getSequencedArgument().getPositionalArguments().size()==1
                        && enumeration.getSequencedArgument().getPositionalArguments().getFirst() instanceof Tree.Comprehension);
                    var comprehension=(Tree.Comprehension)enumeration.getSequencedArgument().getPositionalArguments().getFirst();
                    require(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause);
                    var generator=(Tree.ForComprehensionClause)comprehension.getInitialComprehensionClause();
                    require(generator.getForIterator() instanceof Tree.ValueIterator
                        && generator.getForIterator().getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                        && generator.getComprehensionClause() instanceof Tree.IfComprehensionClause);
                    var guard=(Tree.IfComprehensionClause)generator.getComprehensionClause();
                    require(guard.getConditionList().getConditions().size()==1 && guard.getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition
                        && guard.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause);
                    var binding=((Tree.ValueIterator)generator.getForIterator()).getVariable().getDeclarationModel();
                    var predicate=((Tree.BooleanCondition)guard.getConditionList().getConditions().getFirst()).getExpression().getTerm();
                    require(predicate instanceof Tree.InvocationExpression);
                    var call=(Tree.InvocationExpression)predicate;
                    require(call.getPrimary() instanceof Tree.BaseMemberExpression selecting && selecting.getDeclaration()==callback
                        && call.getPositionalArgumentList().getPositionalArguments().size()==1
                        && call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument
                        && argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression read && read.getDeclaration()==binding);
                    require(((Tree.ExpressionComprehensionClause)guard.getComprehensionClause()).getExpression().getTerm()
                        instanceof Tree.BaseMemberExpression yielded && yielded.getDeclaration()==binding);
                } else if(iterable && DEFAULTS.contains(member.getName())) {
                    require(member.isDefault() && !member.isActual());
                    var result=((TypedDeclaration)member).getType();
                    require(result.getDeclaration()==pkg.getDirectMember(Set.of("size","count").contains(member.getName())?"Integer":member.getName().equals("each")?"Anything":"Boolean",null,false));
                    if(member instanceof Function f) {
                        var inputs=f.getFirstParameterList().getParameters();require(inputs.size()==1);
                        var parameter=inputs.getFirst();require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Function);
                        var callback=(Function)parameter.getModel();require(callback.isDeclaredVoid()==f.isDeclaredVoid() && f.isDeclaredVoid()==member.getName().equals("each")
                            && callback.getTypeParameters().isEmpty() && callback.getParameterLists().size()==1 && callback.getFirstParameterList().getParameters().size()==1);
                        var input=callback.getFirstParameterList().getParameters().getFirst();require(!input.isDefaulted() && !input.isSequenced() && input.getType().getDeclaration()==ps.getFirst());
                        if(!callback.isDeclaredVoid())require(callback.getType().getDeclaration()==pkg.getDirectMember("Boolean",null,false));
                        require(d instanceof Tree.MethodDefinition block && block.getBlock().getStatements().stream().anyMatch(statementNode->statementNode instanceof Tree.ForStatement));
                    } else require(d instanceof Tree.AttributeDeclaration attribute && attribute.getSpecifierOrInitializerExpression()!=null);
                }
                owners.add(d);
            }
        }
        require(owners.size()==(iterable?10:2));
        var formal=(Function)model.getDirectMember(iterable?"iterator":"next",null,false);
        require(formal.getFirstParameterList().getParameters().isEmpty());
        if(iterable) require(formal.getType().getDeclaration()==pkg.getDirectMember("Iterator",null,false)
            && formal.getType().getTypeArgumentList().size()==1 && formal.getType().getTypeArgumentList().getFirst().getDeclaration()==ps.getFirst());
        else { var result=formal.getType();require(result.isUnion() && result.getCaseTypes().size()==2
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==ps.getFirst())
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==pkg.getDirectMember("Finished",null,false))); }
        Set<Node> metadata=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var d:owners) d.visit(new Visitor(){@Override public void visit(Tree.AnnotationList n){n.visitChildren(new Visitor(){@Override public void visitAny(Node child){metadata.add(child);super.visitAny(child);}});metadata.add(n);}});
        return new VerifiedStreamUnit(unit,syntax,owners,metadata);
    }
    private static void require(boolean condition){if(!condition)throw new IllegalStateException("Unexpected pinned stream protocol model");}
    public CheckedUnit unit(){return unit;}
    public Tree.InterfaceDefinition syntax(){return syntax;}
    public org.eclipse.ceylon.model.typechecker.model.Interface declaration(){return syntax.getDeclarationModel();}
    public List<Tree.Declaration> owners(){return owners;}
    public Set<Node> metadata(){return metadata;}
    public boolean owns(Declaration declaration){return owners.stream().anyMatch(o->o.getDeclarationModel()==declaration);}
}

