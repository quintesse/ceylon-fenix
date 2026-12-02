package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;

/** Checked identities for the complete Iterator and selected intact Iterable bodies. */
public final class VerifiedStreamUnit {
    public record Resource(String name, int bytes, String sha256) {
        public String source() { return LanguageBootstrap.ROOT+"ceylon/language/"+name+".ceylon"; }
    }
    public static final Resource CHAINED_ITERATOR = new Resource("ChainedIterator", 1249,
            "9ec3d30ef65d6a3579306e8a3fb83c453810556d96aee6bc4066dabcca356d59");
    public static final Resource ITERABLE = new Resource("Iterable",71556,
            "444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd");
    public static final List<Resource> RESOURCES=List.of(
        new Resource("Iterator",1874,"205d8145f4f3cabb171c0a746fbd8555f2a12eb1ecbf5b36c300a9e098890422"),
        ITERABLE,
        new Resource("Category",4401,"8d1795598b62bf331783648ae89a826656f51def8d6ea756707ed3bea6514878"), CHAINED_ITERATOR);
    public static final Set<String> ELEMENT_ACCESS=Set.of("first","last","getFromFirst","find","findLast");
    public static final Set<String> DEFAULTS=Set.of("empty","size","each","count","any","every","fold","filter","map",
        "longerThan","shorterThan","first","last","getFromFirst","find","findLast","coalesced","reduce","defaultNullElements","sequence","select","collect","take","skip");
    public record SequenceBody(Tree.MethodDefinition method, Tree.InvocationExpression array,
                               Tree.Assertion empty, Tree.InvocationExpression arraySequence) {}
    public record SelectBody(Tree.MethodDeclaration method, Tree.BaseMemberExpression filter,
                             Tree.QualifiedMemberExpression sequence) {}
    public record CollectBody(Tree.MethodDeclaration method, Tree.InvocationExpression map,
                              Tree.InvocationExpression sequence) {}
    private final CheckedUnit unit;
    private final Tree.InterfaceDefinition syntax;
    private final List<Tree.Declaration> owners;
    private final Set<Node> metadata;
    private final Tree.Assertion firstAssertion;
    private final Tree.Assertion reduceAssertion;
    private final SequenceBody sequence;
    private final SelectBody select;
    private final CollectBody collect;
    private final List<VerifiedStreamSlice> slices;
    private final VerifiedAdjacentPairs paired;
    private final VerifiedIndexed indexed;
    private final List<CheckedUnit> classSources;
    private VerifiedStreamUnit(CheckedUnit unit,Tree.InterfaceDefinition syntax,List<Tree.Declaration> owners,Set<Node> metadata,Tree.Assertion firstAssertion,Tree.Assertion reduceAssertion,SequenceBody sequence,SelectBody select,CollectBody collect,List<VerifiedStreamSlice> slices, VerifiedAdjacentPairs paired, VerifiedIndexed indexed, List<CheckedUnit> classSources) {
        this.unit=unit;this.syntax=syntax;this.owners=List.copyOf(owners);this.metadata=Set.copyOf(metadata);
        this.firstAssertion=firstAssertion;this.reduceAssertion=reduceAssertion;
        this.sequence=sequence;
        this.select=select;
        this.collect=collect;
        this.slices=List.copyOf(slices);
        this.paired=paired;
        this.indexed=indexed;
        this.classSources=List.copyOf(classSources);
    }
    public static VerifiedStreamUnit verifiedExport(Resource resource, VerifiedLanguageSourceSet.Result selection) {
        var units = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList();
        var unit = units.stream().filter(candidate -> VerifiedLanguageSourceSet.matchesSource(candidate, resource.source()))
                .findFirst().orElseThrow();
        if (!resource.sha256().equals(selection.sourceDigests().get(unit.sourceName())))
            throw new IllegalArgumentException("Unverified stream source export " + unit.sourceName());
        return verified(resource, units, unit.compilationUnit().getUnit().getPackage().getModule(), selection.sourceDigests());
    }

    static VerifiedStreamUnit verified(Resource resource,List<CheckedUnit> units,Module module) {
        return verified(resource, units, module, null);
    }

    private static VerifiedStreamUnit verified(Resource resource,List<CheckedUnit> units,Module module, Map<String, String> sourceDigests) {
        var matches=units.stream().filter(u->VerifiedLanguageSourceSet.matchesSource(u,resource.source())).toList();require(matches.size()==1);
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
        Tree.Assertion firstAssertion=null, reduceAssertion=null;
        SequenceBody sequence=null;
        SelectBody select=null;
        CollectBody collect=null;
        VerifiedAdjacentPairs paired=null;
        VerifiedIndexed indexed=null;
        var slices=new ArrayList<VerifiedStreamSlice>();
        for(var statement:syntax.getInterfaceBody().getStatements()) if(statement instanceof Tree.Declaration d) {
            var member=d.getDeclarationModel();
            if(!iterable || member.getName().equals("iterator") || DEFAULTS.contains(member.getName())
                    || member.getName().equals("paired") || member.getName().equals("indexed")) {
                require(member==model.getDirectMember(member.getName(),null,false) && member.isShared() && member.getContainer()==model);
                require(member.isFormal()==(!iterable || member.getName().equals("iterator")));
                if(member instanceof Function f) {
                    int typeParameters=Set.of("fold","map","reduce","defaultNullElements","collect").contains(member.getName())?1:0;
                    require(f.getTypeParameters().size()==typeParameters && f.getParameterLists().size()==1);
                }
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
                } else if(iterable && member.getName().equals("reduce")) {
                    reduceAssertion=verifyReduce(d,model,(Function)member,pkg);
                } else if(iterable && member.getName().equals("sequence")) {
                    sequence=verifySequence(d,model,(Function)member,pkg);
                } else if(iterable && member.getName().equals("select")) {
                    select=verifySelect((Tree.MethodDeclaration)d,model);
                } else if(iterable && member.getName().equals("collect")) {
                    collect=verifyCollect((Tree.MethodDeclaration)d,model);
                } else if (iterable && member.getName().equals("paired")) {
                    paired=VerifiedAdjacentPairs.verify((Tree.AttributeDeclaration)d,model);
                } else if (iterable && member.getName().equals("indexed")) {
                    indexed=VerifiedIndexed.verify((Tree.AttributeDeclaration)d,model);
                } else if(iterable && Set.of("take","skip").contains(member.getName())) {
                    slices.add(VerifiedStreamSlice.verify((Tree.MethodDefinition)d,model));
                } else if(iterable && Set.of("filter","map").contains(member.getName())) {
                    verifyProjection(d,model,(Function)member,pkg);
                } else if(iterable && Set.of("longerThan","shorterThan").contains(member.getName())) {
                    var f=(Function)member;
                    require(f.isDefault() && !f.isActual() && !f.isDeclaredVoid()
                        && f.getType().getDeclaration()==pkg.getDirectMember("Boolean",null,false));
                    var inputs=f.getFirstParameterList().getParameters();require(inputs.size()==1);
                    var input=inputs.getFirst();require(!input.isDefaulted() && !input.isSequenced() && input.getModel() instanceof Value
                        && input.getType().getDeclaration()==pkg.getDirectMember("Integer",null,false));
                    require(d instanceof Tree.MethodDefinition block && block.getBlock().getStatements().stream()
                        .anyMatch(statementNode->statementNode instanceof Tree.ForStatement loop
                            && loop.getForClause().getForIterator() instanceof Tree.ValueIterator iterator
                            && iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This));
                } else if(iterable && ELEMENT_ACCESS.contains(member.getName())) {
                    var assertion=verifyElementAccess(d,model,(TypedDeclaration)member,pkg);
                    if(assertion!=null)firstAssertion=assertion;
                } else if(iterable && member.getName().equals("coalesced")) {
                    verifyCoalesced(d,model,(Value)member,pkg);
                } else if(iterable && member.getName().equals("defaultNullElements")) {
                    verifyDefaultNullElements(d,model,(Function)member);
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
                    if (member.getName().equals("size")) verifySizeDefault((Tree.AttributeDeclaration) d, model);
                    if (member.getName().equals("count")) verifyCountDefault((Tree.MethodDefinition) d, model);
                    if (Set.of("any", "every").contains(member.getName()))
                        verifyQuantifierDefault((Tree.MethodDefinition) d, model, member.getName().equals("every"));
                }
                owners.add(d);
            }
        }
        require(owners.size()==(iterable?28:2) && (paired!=null)==iterable && (indexed!=null)==iterable
            && slices.size()==(iterable?2:0) && (firstAssertion!=null)==iterable && (reduceAssertion!=null)==iterable
            && (sequence!=null)==iterable && (select!=null)==iterable && (collect!=null)==iterable);
        if (iterable) {
            verifyAssertionMessage(firstAssertion);
            verifyAssertionMessage(reduceAssertion);
        }
        var formal=(Function)model.getDirectMember(iterable?"iterator":"next",null,false);
        require(formal.getFirstParameterList().getParameters().isEmpty());
        if(iterable) require(formal.getType().getDeclaration()==pkg.getDirectMember("Iterator",null,false)
            && formal.getType().getTypeArgumentList().size()==1 && formal.getType().getTypeArgumentList().getFirst().getDeclaration()==ps.getFirst());
        else { var result=formal.getType();require(result.isUnion() && result.getCaseTypes().size()==2
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==ps.getFirst())
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==pkg.getDirectMember("Finished",null,false))); }
        Set<Node> metadata=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var d:owners) d.visit(new Visitor(){
            @Override public void visit(Tree.AnnotationList n){n.visitChildren(new Visitor(){@Override public void visitAny(Node child){metadata.add(child);super.visitAny(child);}});metadata.add(n);}
            @Override public void visit(Tree.IntersectionType n){
                if(Set.of("find","findLast","coalesced","defaultNullElements","sequence","collect").contains(d.getDeclarationModel().getName()))metadata.add(n);
                super.visit(n);
            }
        });
        if(firstAssertion!=null)metadata.add(firstAssertion);
        if(reduceAssertion!=null)metadata.add(reduceAssertion);
        if(sequence!=null)metadata.add(sequence.empty());
        for (var slice : slices) {
            metadata.add(slice.wrapper());
            metadata.add(slice.source());
            // Stringification remains outside the executable stream surface.
            metadata.add(slice.stringSource());
            if (slice.cursor() != null) {
                metadata.add(slice.emptyOrSelf().getExpression().getTerm());
                metadata.add(slice.cursor().object());
                metadata.add(slice.cursor().next().getBaseMemberExpression());
                metadata.add(slice.firstSource());
            }
        }
        var classSources = units.stream().filter(candidate -> RESOURCES.stream()
                .anyMatch(pin -> VerifiedLanguageSourceSet.matchesSource(candidate, pin.source())
                    && (sourceDigests == null || pin.sha256().equals(sourceDigests.get(candidate.sourceName())))))
                .filter(candidate -> candidate.compilationUnit().getDeclarations().stream()
                    .anyMatch(Tree.ClassDefinition.class::isInstance)).toList();
        return new VerifiedStreamUnit(unit,syntax,owners,metadata,firstAssertion,reduceAssertion,sequence,select,collect,slices,paired,indexed,classSources);
    }
    public List<CheckedUnit> classSources() { return classSources; }

    /** Verifies the selected default in a checked Iterable compilation unit. */
    public static CollectBody verifyCollect(Tree.InterfaceDefinition syntax) {
        var owner = syntax.getDeclarationModel();
        require(owner == owner.getUnit().getIterableDeclaration());
        var method = owner.getDirectMember("collect", null, false);
        var declaration = syntax.getInterfaceBody().getStatements().stream()
                .filter(Tree.MethodDeclaration.class::isInstance).map(Tree.MethodDeclaration.class::cast)
                .filter(candidate -> candidate.getDeclarationModel() == method).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing checked Iterable.collect default"));
        return verifyCollect(declaration, owner);
    }

    private static CollectBody verifyCollect(Tree.MethodDeclaration syntax, Interface owner) {
        var method = syntax.getDeclarationModel();
        require(method == owner.getDirectMember("collect", null, false) && method.getContainer() == owner
                && method.isShared() && method.getTypeParameters().size() == 1 && method.getParameterLists().size() == 1);
        var unit = method.getUnit();
        var result = method.getTypeParameters().getFirst();
        var element = owner.getTypeParameters().getFirst().getType();
        var absent = owner.getTypeParameters().getLast().getType();
        var projection = owner.appliedType(null, List.of(result.getType(), absent));
        var empty = ModelUtil.intersectionType(unit.getEmptyType(), projection, unit);
        var sequenceType = ModelUtil.union(List.of(unit.getSequenceType(result.getType()), empty), unit);
        require(method.isDefault() && !method.isActual() && !method.isDeclaredVoid()
                && result.getContainer() == method && !result.isCovariant() && !result.isContravariant()
                && !result.isDefaulted() && !result.isConstrained() && !result.isTypeConstructor()
                && method.getType().isExactly(sequenceType));
        var parameters = method.getFirstParameterList().getParameters();
        require(parameters.size() == 1 && requiredParameter(parameters.getFirst())
                && parameters.getFirst().getModel() instanceof Function);
        var callback = (Function) parameters.getFirst().getModel();
        require(!callback.isDeclaredVoid() && callback.getType().isExactly(result.getType())
                && callback.getTypeParameters().isEmpty() && callback.getParameterLists().size() == 1);
        var inputs = callback.getFirstParameterList().getParameters();
        require(inputs.size() == 1 && requiredParameter(inputs.getFirst())
                && inputs.getFirst().getModel() instanceof Value && inputs.getFirst().getType().isExactly(element));
        require(syntax.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var sequence = (Tree.InvocationExpression) syntax.getSpecifierExpression().getExpression().getTerm();
        var sequenceMember = (Tree.QualifiedMemberExpression) sequence.getPrimary();
        var map = (Tree.InvocationExpression) sequenceMember.getPrimary();
        var mapMember = (Tree.BaseMemberExpression) map.getPrimary();
        require(sequenceMember.getDeclaration() == owner.getDirectMember("sequence",null,false)
                && sequence.getNamedArgumentList() == null && sequence.getPositionalArgumentList().getPositionalArguments().isEmpty()
                && sequence.getTypeModel().isExactly(sequenceType)
                && mapMember.getDeclaration() == owner.getDirectMember("map",null,false)
                && mapMember.getTarget().getTypeArgumentList().size() == 1
                && mapMember.getTarget().getTypeArgumentList().getFirst().isExactly(result.getType())
                && map.getTypeModel().isExactly(projection)
                && map.getNamedArgumentList() == null && reads(onlyArgument(map),callback));
        return new CollectBody(syntax,map,sequence);
    }
    private static SelectBody verifySelect(Tree.MethodDeclaration syntax, Interface owner) {
        var method = syntax.getDeclarationModel();
        var unit = method.getUnit();
        var element = owner.getTypeParameters().getFirst().getType();
        require(method.isDefault() && !method.isActual()
                && method.getType().isExactly(unit.getSequentialType(element)));
        var predicate = verifyPredicate(method, element);
        var sequenceCall = (Tree.InvocationExpression) syntax.getSpecifierExpression().getExpression().getTerm();
        var sequence = (Tree.QualifiedMemberExpression) sequenceCall.getPrimary();
        var filterCall = (Tree.InvocationExpression) sequence.getPrimary();
        var filter = (Tree.BaseMemberExpression) filterCall.getPrimary();
        require(sequence.getDeclaration() == owner.getDirectMember("sequence",null,false)
                && sequenceCall.getPositionalArgumentList().getPositionalArguments().isEmpty()
                && sequenceCall.getTypeModel().isSubtypeOf(method.getType())
                && unit.getSequentialElementType(sequenceCall.getTypeModel()).isExactly(element)
                && filter.getDeclaration() == owner.getDirectMember("filter",null,false)
                && filterCall.getTypeModel().isExactly(owner.appliedType(null,List.of(element,unit.getNullType())))
                && reads(onlyArgument(filterCall),predicate));
        return new SelectBody(syntax,filter,sequence);
    }
    static Function verifyPredicate(Function method, Type element) {
        var parameters = method.getFirstParameterList().getParameters();
        require(!method.isDeclaredVoid() && parameters.size() == 1);
        var parameter = parameters.getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Function);
        var predicate = (Function) parameter.getModel();
        require(!predicate.isDeclaredVoid() && predicate.getType().isExactly(method.getUnit().getBooleanType())
                && predicate.getTypeParameters().isEmpty() && predicate.getParameterLists().size() == 1);
        var arguments = predicate.getFirstParameterList().getParameters();
        require(arguments.size() == 1 && !arguments.getFirst().isDefaulted() && !arguments.getFirst().isSequenced()
                && arguments.getFirst().getModel() instanceof Value && arguments.getFirst().getType().isExactly(element));
        return predicate;
    }
    /** Verifies the selected default in a checked Iterable compilation unit. */
    public static SequenceBody verifySequence(Tree.InterfaceDefinition syntax) {
        var owner = syntax.getDeclarationModel();
        var unit = owner.getUnit();
        require(owner == unit.getIterableDeclaration());
        var method = (Function) owner.getDirectMember("sequence", null, false);
        var definition = syntax.getInterfaceBody().getStatements().stream()
                .filter(Tree.MethodDefinition.class::isInstance).map(Tree.MethodDefinition.class::cast)
                .filter(candidate -> candidate.getDeclarationModel() == method).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing checked Iterable.sequence default"));
        return verifySequence(definition, owner, method, unit.getPackage());
    }

    private static SequenceBody verifySequence(Tree.Declaration syntax, Interface owner, Function method, Package pkg) {
        var unit = method.getUnit();
        var element = owner.getTypeParameters().getFirst().getType();
        var absent = owner.getTypeParameters().getLast().getType();
        var emptyType = ModelUtil.intersectionType(unit.getEmptyType(), owner.getType(), unit);
        var result = ModelUtil.union(List.of(unit.getSequenceType(element),emptyType),unit);
        require(method.isShared() && method.getContainer() == owner && method.isDefault() && !method.isActual()
            && !method.isFormal() && !method.isDeclaredVoid() && method.getTypeParameters().isEmpty()
            && method.getParameterLists().size() == 1 && method.getFirstParameterList().getParameters().isEmpty()
            && method.getType().isExactly(result));
        var definition = (Tree.MethodDefinition) syntax;
        var body = definition.getBlock().getStatements();
        require(body.size() == 2 && body.getFirst() instanceof Tree.AttributeDeclaration
            && body.getLast() instanceof Tree.IfStatement);
        var stored = (Tree.AttributeDeclaration) body.getFirst();
        var array = (Tree.InvocationExpression) stored.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var arrayDeclaration = (ClassOrInterface) pkg.getDirectMember("Array",null,false);
        require(array.getPrimary() instanceof Tree.BaseTypeExpression constructor
            && constructor.getDeclaration() == arrayDeclaration
            && array.getTypeModel().isExactly(arrayDeclaration.appliedType(null,List.of(element)))
            && onlyArgument(array) instanceof Tree.This self && self.getTypeModel().isExactly(owner.getType()));
        var branch = (Tree.IfStatement) body.getLast();
        var condition = branch.getIfClause().getConditionList().getConditions();
        require(condition.size() == 1 && condition.getFirst() instanceof Tree.BooleanCondition test
            && test.getExpression().getTerm() instanceof Tree.QualifiedMemberExpression read
            && read.getDeclaration() == arrayDeclaration.getDirectMember("empty",null,false)
            && reads(read.getPrimary(),stored.getDeclarationModel()));
        var whenEmpty = branch.getIfClause().getBlock().getStatements();
        require(whenEmpty.size() == 2 && whenEmpty.getFirst() instanceof Tree.Assertion && whenEmpty.getLast() instanceof Tree.Return);
        var assertion = (Tree.Assertion) whenEmpty.getFirst();
        verifyAssertionMessage(assertion);
        var tests = assertion.getConditionList().getConditions();
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.IsCondition check && !check.getNot()
            && check.getType().getTypeModel().isExactly(owner.appliedType(null,List.of(element,absent)))
            && check.getVariable() instanceof Tree.Variable binding
            && binding.getSpecifierExpression().getExpression().getTerm() instanceof Tree.Tuple empty
            && empty.getTypeModel().isExactly(unit.getEmptyType())
            && (empty.getSequencedArgument() == null || empty.getSequencedArgument().getPositionalArguments().isEmpty())
            && reads(((Tree.Return) whenEmpty.getLast()).getExpression().getTerm(),binding.getDeclarationModel()));
        var whenNonempty = branch.getElseClause().getBlock().getStatements();
        require(whenNonempty.size() == 1 && whenNonempty.getFirst() instanceof Tree.Return);
        var arraySequence = (Tree.InvocationExpression) ((Tree.Return) whenNonempty.getFirst()).getExpression().getTerm();
        var sequenceDeclaration = (ClassOrInterface) pkg.getDirectMember("ArraySequence",null,false);
        require(arraySequence.getPrimary() instanceof Tree.BaseTypeExpression constructor
            && constructor.getDeclaration() == sequenceDeclaration
            && arraySequence.getTypeModel().isExactly(sequenceDeclaration.appliedType(null,List.of(element)))
            && reads(onlyArgument(arraySequence),stored.getDeclarationModel()));
        return new SequenceBody(definition,array,assertion,arraySequence);
    }
    private static Tree.Term onlyArgument(Tree.InvocationExpression call) {
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument);
        return ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
    }
    private static void verifyAssertionMessage(Tree.Assertion assertion) {
        var annotations=assertion.getAnnotationList();
        require(annotations!=null && annotations.getAnnotations().isEmpty()
            && annotations.getAnonymousAnnotation()!=null
            && annotations.getAnonymousAnnotation().getStringLiteral()!=null);
    }
    private static void verifyDefaultNullElements(Tree.Declaration syntax, Interface owner, Function method) {
        var unit=method.getUnit();
        var element=owner.getTypeParameters().getFirst().getType();
        var absent=owner.getTypeParameters().getLast().getType();
        var fallback=method.getTypeParameters().getFirst();
        var result=ModelUtil.union(List.of(unit.getDefiniteType(element),fallback.getType()),unit);
        require(method.isDefault() && !method.isActual() && !method.isDeclaredVoid()
            && fallback.getContainer()==method && !fallback.isCovariant() && !fallback.isContravariant()
            && !fallback.isDefaulted() && !fallback.isTypeConstructor() && fallback.getSatisfiedTypes().size()==1
            && fallback.getSatisfiedTypes().getFirst().isExactly(unit.getObjectType()));
        var parameters=method.getFirstParameterList().getParameters();
        require(parameters.size()==1 && requiredParameter(parameters.getFirst())
            && parameters.getFirst().getModel() instanceof Value
            && parameters.getFirst().getType().isExactly(fallback.getType()));
        var stream=method.getType();
        require(stream.isExactly(owner.appliedType(null,List.of(result,absent))));
        require(syntax instanceof Tree.MethodDeclaration declaration
            && declaration.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var expression=((Tree.MethodDeclaration)syntax).getSpecifierExpression().getExpression();
        var map=owner.getDirectMember("map",null,false);
        require(expression.getTypeModel().isExactly(stream) && expression.getTerm() instanceof Tree.InvocationExpression);
        var call=(Tree.InvocationExpression)expression.getTerm();
        require(call.getPrimary() instanceof Tree.BaseMemberExpression read && read.getDeclaration()==map
            && read.getTarget().getTypeArgumentList().size()==1 && read.getTarget().getTypeArgumentList().getFirst().isExactly(result)
            && call.getNamedArgumentList()==null && call.getPositionalArgumentList()!=null);
        var args=call.getPositionalArgumentList().getPositionalArguments();
        require(args.size()==1 && args.getFirst() instanceof Tree.ListedArgument arg
            && arg.getExpression().getTerm() instanceof Tree.FunctionArgument);
        var lambda=(Tree.FunctionArgument)((Tree.ListedArgument)args.getFirst()).getExpression().getTerm();
        require(lambda.getTypeParameterList()==null && lambda.getParameterLists().size()==1 && lambda.getBlock()==null);
        var inputs=lambda.getParameterLists().getFirst().getModel().getParameters();
        require(inputs.size()==1 && requiredParameter(inputs.getFirst()) && inputs.getFirst().getModel() instanceof Value
            && inputs.getFirst().getType().isExactly(element) && lambda.getExpression()!=null
            && lambda.getExpression().getTerm() instanceof Tree.DefaultOp);
        var body=(Tree.DefaultOp)lambda.getExpression().getTerm();
        require(body.getTypeModel().isExactly(result) && reads(body.getLeftTerm(),inputs.getFirst().getModel())
            && reads(body.getRightTerm(),parameters.getFirst().getModel()));
    }
    private static Tree.Assertion verifyReduce(Tree.Declaration syntax, Interface owner, Function method, Package pkg) {
        var element=owner.getTypeParameters().getFirst();
        var absent=owner.getTypeParameters().getLast();
        var result=method.getTypeParameters().getFirst();
        var unit=method.getUnit();
        var partialType=ModelUtil.union(List.of(result.getType(),element.getType()),unit);
        require(method.isDefault() && !method.isActual() && !method.isDeclaredVoid()
            && result.getContainer()==method && !result.isCovariant() && !result.isContravariant()
            && !result.isDefaulted() && !result.isConstrained() && !result.isTypeConstructor()
            && method.getType().isExactly(ModelUtil.union(List.of(partialType,absent.getType()),unit)));
        var parameters=method.getFirstParameterList().getParameters();
        require(parameters.size()==1 && requiredParameter(parameters.getFirst())
            && parameters.getFirst().getModel() instanceof Function);
        var callback=(Function)parameters.getFirst().getModel();
        require(!callback.isDeclaredVoid() && callback.getTypeParameters().isEmpty() && callback.getParameterLists().size()==1
            && callback.getType().getDeclaration()==result);
        var args=callback.getFirstParameterList().getParameters();
        require(args.size()==2 && args.stream().allMatch(p->requiredParameter(p) && p.getModel() instanceof Value)
            && args.getFirst().getType().isExactly(partialType) && args.getLast().getType().getDeclaration()==element);

        require(syntax instanceof Tree.MethodDefinition);
        var body=((Tree.MethodDefinition)syntax).getBlock().getStatements();
        require(body.size()==2 && body.getFirst() instanceof Tree.AttributeDeclaration && body.getLast() instanceof Tree.IfStatement);
        var it=(Tree.AttributeDeclaration)body.getFirst();
        var iterator=owner.getDirectMember("iterator",null,false);
        var cursor=(Interface)pkg.getDirectMember("Iterator",null,false);
        var next=cursor.getDirectMember("next",null,false);
        var finished=pkg.getDirectMember("Finished",null,false);
        var acquisition=it.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(acquisition instanceof Tree.InvocationExpression call
            && call.getPrimary() instanceof Tree.BaseMemberExpression read && read.getDeclaration()==iterator
            && call.getPositionalArgumentList().getPositionalArguments().isEmpty()
            && it.getDeclarationModel().getType().getDeclaration()==cursor
            && it.getDeclarationModel().getType().getTypeArgumentList().getFirst().getDeclaration()==element);
        var branch=(Tree.IfStatement)body.getLast();
        var initial=verifyPayloadGuard(branch.getIfClause().getConditionList(),it.getDeclarationModel(),next,finished,element);
        var work=branch.getIfClause().getBlock().getStatements();
        require(work.size()==3 && work.getFirst() instanceof Tree.AttributeDeclaration
            && work.get(1) instanceof Tree.WhileStatement && work.getLast() instanceof Tree.Return);
        var partial=(Tree.AttributeDeclaration)work.getFirst();
        require(partial.getDeclarationModel().isVariable() && partial.getDeclarationModel().getType().isExactly(partialType)
            && reads(partial.getSpecifierOrInitializerExpression().getExpression().getTerm(),initial));
        var whileClause=((Tree.WhileStatement)work.get(1)).getWhileClause();
        var payload=verifyPayloadGuard(whileClause.getConditionList(),it.getDeclarationModel(),next,finished,element);
        var loop=whileClause.getBlock().getStatements();
        require(loop.size()==1 && loop.getFirst() instanceof Tree.SpecifierStatement);
        var assignment=(Tree.SpecifierStatement)loop.getFirst();
        require(!assignment.getRefinement() && reads(assignment.getBaseMemberExpression(),partial.getDeclarationModel()));
        verifyCallbackCall(assignment.getSpecifierExpression().getExpression().getTerm(),callback,partial.getDeclarationModel(),payload);
        require(reads(((Tree.Return)work.getLast()).getExpression().getTerm(),partial.getDeclarationModel()));

        var otherwise=branch.getElseClause().getBlock().getStatements();
        require(otherwise.size()==2 && otherwise.getFirst() instanceof Tree.Assertion && otherwise.getLast() instanceof Tree.Return);
        var assertion=(Tree.Assertion)otherwise.getFirst();
        var tests=assertion.getConditionList().getConditions();
        var nil=pkg.getDirectMember("null",null,false);
        require(tests.size()==1 && tests.getFirst() instanceof Tree.IsCondition test && !test.getNot()
            && test.getType().getTypeModel().getDeclaration()==absent && test.getVariable() instanceof Tree.Variable bound
            && reads(bound.getSpecifierExpression().getExpression().getTerm(),nil)
            && reads(((Tree.Return)otherwise.getLast()).getExpression().getTerm(),bound.getDeclarationModel()));
        return assertion;
    }
    private static boolean requiredParameter(Parameter parameter) {
        return !parameter.isDefaulted() && !parameter.isSequenced();
    }
    private static boolean reads(Tree.Term term, Declaration expected) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration()==expected;
    }
    private static Declaration verifyPayloadGuard(Tree.ConditionList conditions, Declaration iterator,
            Declaration next, Declaration finished, TypeParameter element) {
        var tests=conditions.getConditions();
        require(tests.size()==1 && tests.getFirst() instanceof Tree.IsCondition test && test.getNot()
            && test.getType().getTypeModel().getDeclaration()==finished && test.getVariable() instanceof Tree.Variable);
        var payload=(Tree.Variable)((Tree.IsCondition)tests.getFirst()).getVariable();
        require(payload.getDeclarationModel().getType().getDeclaration()==element
            && payload.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression call
            && call.getPrimary() instanceof Tree.QualifiedMemberExpression read && read.getDeclaration()==next
            && reads(read.getPrimary(),iterator) && call.getPositionalArgumentList().getPositionalArguments().isEmpty());
        return payload.getDeclarationModel();
    }
    private static void verifyCoalesced(Tree.Declaration syntax,Interface owner,Value member,Package pkg) {
        require(member.isDefault() && !member.isActual() && !member.isVariable()
            && syntax instanceof Tree.AttributeDeclaration);
        var result=member.getType();
        var element=owner.getTypeParameters().getFirst();
        var object=pkg.getDirectMember("Object",null,false);
        require(result.getDeclaration()==owner && result.getVarianceOverrides().isEmpty()
            && result.getTypeArgumentList().size()==2
            && result.getTypeArgumentList().getLast().getDeclaration()==pkg.getDirectMember("Null",null,false));
        var present=result.getTypeArgumentList().getFirst();
        require(present.isIntersection() && present.getSatisfiedTypes().size()==2
            && present.getSatisfiedTypes().stream().anyMatch(t->t.getDeclaration()==element)
            && present.getSatisfiedTypes().stream().anyMatch(t->t.getDeclaration()==object));
        var specifier=((Tree.AttributeDeclaration)syntax).getSpecifierOrInitializerExpression();
        require(specifier instanceof Tree.LazySpecifierExpression
            && specifier.getExpression().getTypeModel().isExactly(result)
            && specifier.getExpression().getTerm() instanceof Tree.SequenceEnumeration);
        var enumeration=(Tree.SequenceEnumeration)specifier.getExpression().getTerm();
        require(enumeration.getStatements().isEmpty() && enumeration.getSequencedArgument()!=null
            && enumeration.getSequencedArgument().getPositionalArguments().size()==1
            && enumeration.getSequencedArgument().getPositionalArguments().getFirst() instanceof Tree.Comprehension);
        var comprehension=(Tree.Comprehension)enumeration.getSequencedArgument().getPositionalArguments().getFirst();
        require(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause);
        var generator=(Tree.ForComprehensionClause)comprehension.getInitialComprehensionClause();
        require(generator.getForIterator() instanceof Tree.ValueIterator
            && generator.getComprehensionClause() instanceof Tree.IfComprehensionClause);
        var iterator=(Tree.ValueIterator)generator.getForIterator();
        var source=iterator.getSpecifierExpression().getExpression();
        require(source.getTerm() instanceof Tree.This && source.getTypeModel().isExactly(owner.getType())
            && iterator.getVariable().getDeclarationModel().getType().getDeclaration()==element);
        var guard=(Tree.IfComprehensionClause)generator.getComprehensionClause();
        var conditions=guard.getConditionList().getConditions();
        require(conditions.size()==1 && conditions.getFirst() instanceof Tree.ExistsCondition exists
            && !exists.getNot() && exists.getVariable() instanceof Tree.Variable
            && guard.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause);
        var binding=(Tree.Variable)((Tree.ExistsCondition)conditions.getFirst()).getVariable();
        require(binding.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
            && read.getDeclaration()==iterator.getVariable().getDeclarationModel()
            && binding.getDeclarationModel().getType().isExactly(present));
        var yielded=((Tree.ExpressionComprehensionClause)guard.getComprehensionClause()).getExpression();
        require(yielded.getTerm() instanceof Tree.BaseMemberExpression read
            && read.getDeclaration()==binding.getDeclarationModel() && yielded.getTypeModel().isExactly(present));
    }
    private static Tree.Assertion verifyElementAccess(Tree.Declaration syntax,Interface owner,TypedDeclaration member,Package pkg) {
        var element=owner.getTypeParameters().getFirst();
        var absent=owner.getTypeParameters().getLast();
        var nil=(TypeDeclaration)pkg.getDirectMember("Null",null,false);
        String name=member.getName();
        boolean getter=name.equals("first") || name.equals("last");
        var result=member.getType();
        require(member.isDefault() && !member.isActual() && result.isUnion() && result.getCaseTypes().size()==2
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==element)
            && result.getCaseTypes().stream().anyMatch(t->t.getDeclaration()==(getter?absent:nil)));
        if(getter) {
            require(member instanceof Value value && !value.isVariable() && syntax instanceof Tree.AttributeGetterDefinition);
            var block=((Tree.AttributeGetterDefinition)syntax).getBlock();
            if(name.equals("last")) {
                require(block.getStatements().getFirst() instanceof Tree.AttributeDeclaration local
                    && local.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression first
                    && first.getDeclaration()==owner.getDirectMember("first",null,false));
                return null;
            }
            require(block.getStatements().size()==1 && block.getStatements().getFirst() instanceof Tree.IfStatement);
            var branch=(Tree.IfStatement)block.getStatements().getFirst();
            var otherwise=branch.getElseClause().getBlock().getStatements();
            require(otherwise.size()==2 && otherwise.getFirst() instanceof Tree.Assertion);
            var assertion=(Tree.Assertion)otherwise.getFirst();
            var conditions=assertion.getConditionList().getConditions();
            var nullValue=pkg.getDirectMember("null",null,false);
            require(conditions.size()==1 && conditions.getFirst() instanceof Tree.IsCondition test && !test.getNot()
                && test.getType().getTypeModel().getDeclaration()==absent && test.getVariable() instanceof Tree.Variable bound
                && bound.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration()==nullValue);
            return assertion;
        }
        require(member instanceof Function method && !method.isDeclaredVoid() && syntax instanceof Tree.MethodDefinition);
        var method=(Function)member;
        var parameters=method.getFirstParameterList().getParameters();
        require(parameters.size()==1);
        var parameter=parameters.getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced());
        var block=((Tree.MethodDefinition)syntax).getBlock();
        var loops=block.getStatements().stream().filter(Tree.ForStatement.class::isInstance).map(Tree.ForStatement.class::cast).toList();
        require(loops.size()==1 && loops.getFirst().getForClause().getForIterator() instanceof Tree.ValueIterator);
        var loop=loops.getFirst();
        var iterator=(Tree.ValueIterator)loop.getForClause().getForIterator();
        require(iterator.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
        if(name.equals("getFromFirst")) {
            require(parameter.getModel() instanceof Value && parameter.getType().getDeclaration()==pkg.getDirectMember("Integer",null,false)
                && loop.getElseClause()!=null);
            return null;
        }
        require(parameter.getModel() instanceof Function && loop.getElseClause()==null);
        var callback=(Function)parameter.getModel();
        require(!callback.isDeclaredVoid() && callback.getType().getDeclaration()==pkg.getDirectMember("Boolean",null,false)
            && callback.getTypeParameters().isEmpty() && callback.getParameterLists().size()==1);
        var args=callback.getFirstParameterList().getParameters();
        require(args.size()==1 && !args.getFirst().isDefaulted() && !args.getFirst().isSequenced() && args.getFirst().getModel() instanceof Value);
        var input=args.getFirst().getType();
        var object=pkg.getDirectMember("Object",null,false);
        require(input.isIntersection() && input.getSatisfiedTypes().size()==2
            && input.getSatisfiedTypes().stream().anyMatch(t->t.getDeclaration()==element)
            && input.getSatisfiedTypes().stream().anyMatch(t->t.getDeclaration()==object));
        require(loop.getForClause().getBlock().getStatements().size()==1
            && loop.getForClause().getBlock().getStatements().getFirst() instanceof Tree.IfStatement);
        var branch=(Tree.IfStatement)loop.getForClause().getBlock().getStatements().getFirst();
        var conditions=branch.getIfClause().getConditionList().getConditions();
        require(branch.getElseClause()==null && conditions.size()==2 && conditions.getFirst() instanceof Tree.ExistsCondition exists
            && !exists.getNot() && exists.getVariable() instanceof Tree.Variable
            && conditions.getLast() instanceof Tree.BooleanCondition);
        var binding=(Tree.Variable)((Tree.ExistsCondition)conditions.getFirst()).getVariable();
        require(binding.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression source
            && source.getDeclaration()==iterator.getVariable().getDeclarationModel() && binding.getDeclarationModel().getType().isExactly(input));
        verifyCallbackCall(((Tree.BooleanCondition)conditions.getLast()).getExpression().getTerm(),callback,binding.getDeclarationModel());
        var statements = block.getStatements();
        var match = branch.getIfClause().getBlock().getStatements();
        require(match.size() == 1 && statements.getLast() instanceof Tree.Return);
        var returned = ((Tree.Return) statements.getLast()).getExpression().getTerm();
        if (name.equals("find")) {
            require(statements.size() == 2 && statements.getFirst() == loop
                    && match.getFirst() instanceof Tree.Return found && reads(found.getExpression().getTerm(), binding.getDeclarationModel())
                    && reads(returned, owner.getUnit().getNullValueDeclaration()));
        } else {
            require(statements.size() == 3 && statements.get(1) == loop);
            var local = (Tree.AttributeDeclaration) statements.getFirst();
            var saved = local.getDeclarationModel();
            require(saved.isVariable() && saved.getType().isExactly(result) && reads(returned, saved)
                    && reads(local.getSpecifierOrInitializerExpression().getExpression().getTerm(), owner.getUnit().getNullValueDeclaration()));
            var assignment = (Tree.SpecifierStatement) match.getFirst();
            require(!assignment.getRefinement() && reads(assignment.getBaseMemberExpression(), saved)
                    && reads(assignment.getSpecifierExpression().getExpression().getTerm(), binding.getDeclarationModel()));
        }
        return null;
    }
    private static void verifyProjection(Tree.Declaration d,Interface owner,Function method,Package pkg) {
        boolean map=method.getName().equals("map");
        var element=owner.getTypeParameters().getFirst();
        var absent=owner.getTypeParameters().getLast();
        TypeDeclaration resultElement=element;
        if(map) {
            var parameter=method.getTypeParameters().getFirst();
            require(parameter.getContainer()==method && !parameter.isCovariant() && !parameter.isContravariant()
                && !parameter.isDefaulted() && !parameter.isConstrained() && !parameter.isTypeConstructor());
            resultElement=parameter;
        }
        require(method.isDefault() && !method.isActual() && !method.isDeclaredVoid());
        var result=method.getType();require(result.getDeclaration()==owner && result.getVarianceOverrides().isEmpty()
            && result.getTypeArgumentList().size()==2 && result.getTypeArgumentList().getFirst().getDeclaration()==resultElement
            && result.getTypeArgumentList().getLast().getDeclaration()==(map?absent:pkg.getDirectMember("Null",null,false)));
        var inputs=method.getFirstParameterList().getParameters();require(inputs.size()==1);
        var parameter=inputs.getFirst();require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Function);
        var callback=(Function)parameter.getModel();require(!callback.isDeclaredVoid() && callback.getTypeParameters().isEmpty()
            && callback.getType().getDeclaration()==(map?resultElement:pkg.getDirectMember("Boolean",null,false)) && callback.getParameterLists().size()==1);
        var args=callback.getFirstParameterList().getParameters();require(args.size()==1 && !args.getFirst().isDefaulted()
            && !args.getFirst().isSequenced() && args.getFirst().getModel() instanceof Value && args.getFirst().getType().getDeclaration()==element);
        require(d instanceof Tree.MethodDeclaration);
        var expression=((Tree.MethodDeclaration)d).getSpecifierExpression().getExpression();
        require(expression.getTerm() instanceof Tree.SequenceEnumeration);
        var enumeration=(Tree.SequenceEnumeration)expression.getTerm();require(enumeration.getStatements().isEmpty()
            && enumeration.getSequencedArgument().getPositionalArguments().size()==1
            && enumeration.getSequencedArgument().getPositionalArguments().getFirst() instanceof Tree.Comprehension);
        var comprehension=(Tree.Comprehension)enumeration.getSequencedArgument().getPositionalArguments().getFirst();
        require(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause);
        var generator=(Tree.ForComprehensionClause)comprehension.getInitialComprehensionClause();
        require(generator.getForIterator() instanceof Tree.ValueIterator);
        var iterator=(Tree.ValueIterator)generator.getForIterator();
        var source=iterator.getSpecifierExpression().getExpression();
        require(source.getTerm() instanceof Tree.This);
        var binding=iterator.getVariable().getDeclarationModel();
        if(map) {
            require(source.getTypeModel().isExactly(owner.getType()) && enumeration.getTypeModel().isExactly(result)
                && generator.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause);
            var yield=((Tree.ExpressionComprehensionClause)generator.getComprehensionClause()).getExpression().getTerm();
            verifyCallbackCall(yield,callback,binding);
        } else {
            require(generator.getComprehensionClause() instanceof Tree.IfComprehensionClause);
            var guard=(Tree.IfComprehensionClause)generator.getComprehensionClause();
            require(guard.getConditionList().getConditions().size()==1 && guard.getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition
                && guard.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause);
            var predicate=((Tree.BooleanCondition)guard.getConditionList().getConditions().getFirst()).getExpression().getTerm();
            verifyCallbackCall(predicate,callback,binding);
            require(((Tree.ExpressionComprehensionClause)guard.getComprehensionClause()).getExpression().getTerm()
                instanceof Tree.BaseMemberExpression yielded && yielded.getDeclaration()==binding);
        }
    }
    private static void verifySizeDefault(Tree.AttributeDeclaration size, Interface owner) {
        var specifier = size.getSpecifierOrInitializerExpression();
        require(specifier instanceof Tree.LazySpecifierExpression);
        var call = (Tree.InvocationExpression) specifier.getExpression().getTerm();
        require(reads(call.getPrimary(), owner.getDirectMember("count", null, false))
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null);
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument);
        var lambda = (Tree.FunctionArgument) ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
        require(lambda.getTypeParameterList() == null && lambda.getParameterLists().size() == 1
                && lambda.getBlock() == null && lambda.getExpression() != null);
        var inputs = lambda.getParameterLists().getFirst().getModel().getParameters();
        require(inputs.size() == 1 && requiredParameter(inputs.getFirst()) && inputs.getFirst().getModel() instanceof Value
                && inputs.getFirst().getType().isExactly(owner.getTypeParameters().getFirst().getType())
                && reads(lambda.getExpression().getTerm(), owner.getUnit().getTrueValueDeclaration()));
    }

    private static void verifyCountDefault(Tree.MethodDefinition count, Interface owner) {
        var statements = count.getBlock().getStatements();
        require(statements.size() == 3);
        var counter = (Tree.AttributeDeclaration) statements.getFirst();
        var saved = counter.getDeclarationModel();
        var initializer = counter.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(saved.isVariable() && saved.getType().isExactly(owner.getUnit().getIntegerType())
                && initializer instanceof Tree.NaturalLiteral zero && zero.getText().equals("0"));
        var loop = (Tree.ForStatement) statements.get(1);
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var source = iterator.getSpecifierExpression().getExpression();
        var element = iterator.getVariable().getDeclarationModel();
        require(loop.getElseClause() == null && source.getTerm() instanceof Tree.This
                && source.getTypeModel().isExactly(owner.getType())
                && element.getType().isExactly(owner.getTypeParameters().getFirst().getType()));
        var loopStatements = loop.getForClause().getBlock().getStatements();
        require(loopStatements.size() == 1);
        var branch = (Tree.IfStatement) loopStatements.getFirst();
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(branch.getElseClause() == null && conditions.size() == 1);
        var callback = (Function) count.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        verifyCallbackCall(((Tree.BooleanCondition) conditions.getFirst()).getExpression().getTerm(), callback, element);
        var body = branch.getIfClause().getBlock().getStatements();
        require(body.size() == 1 && body.getFirst() instanceof Tree.ExpressionStatement step
                && step.getExpression().getTerm() instanceof Tree.PostfixIncrementOp increment && reads(increment.getTerm(), saved));
        require(statements.getLast() instanceof Tree.Return returned && reads(returned.getExpression().getTerm(), saved));
    }

    private static void verifyQuantifierDefault(Tree.MethodDefinition syntax, Interface owner, boolean every) {
        var statements = syntax.getBlock().getStatements();
        require(statements.size() == 2);
        var loop = (Tree.ForStatement) statements.getFirst();
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var source = iterator.getSpecifierExpression().getExpression();
        var element = iterator.getVariable().getDeclarationModel();
        var elementType = owner.getTypeParameters().getFirst().getType();
        require(loop.getElseClause() == null && source.getTerm() instanceof Tree.This
                && source.getTypeModel().isExactly(owner.getType()) && element.getType().isExactly(elementType));
        var loopStatements = loop.getForClause().getBlock().getStatements();
        require(loopStatements.size() == 1);
        var branch = (Tree.IfStatement) loopStatements.getFirst();
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(branch.getElseClause() == null && conditions.size() == 1);
        var test = ((Tree.BooleanCondition) conditions.getFirst()).getExpression().getTerm();
        verifyCallbackCall(every ? ((Tree.NotOp) test).getTerm() : test,
                verifyPredicate(syntax.getDeclarationModel(), elementType), element);
        var body = branch.getIfClause().getBlock().getStatements();
        var unit = owner.getUnit();
        require(body.size() == 1 && body.getFirst() instanceof Tree.Return early
                && reads(early.getExpression().getTerm(), every ? unit.getFalseValueDeclaration() : unit.getTrueValueDeclaration()));
        require(statements.getLast() instanceof Tree.Return exhausted
                && reads(exhausted.getExpression().getTerm(), every ? unit.getTrueValueDeclaration() : unit.getFalseValueDeclaration()));
    }

    private static void verifyCallbackCall(Tree.Term term,Function callback,Declaration... bindings) {
        require(term instanceof Tree.InvocationExpression);
        var call=(Tree.InvocationExpression)term;
        require(call.getPrimary() instanceof Tree.BaseMemberExpression selecting && selecting.getDeclaration()==callback
            && call.getPositionalArgumentList().getPositionalArguments().size()==bindings.length);
        for(int i=0;i<bindings.length;i++) {
            require(call.getPositionalArgumentList().getPositionalArguments().get(i) instanceof Tree.ListedArgument argument
                && reads(argument.getExpression().getTerm(),bindings[i]));
        }
    }
    private static void require(boolean condition){if(!condition)throw new IllegalStateException("Unexpected pinned stream protocol model");}
    public CheckedUnit unit(){return unit;}
    public Tree.InterfaceDefinition syntax(){return syntax;}
    public org.eclipse.ceylon.model.typechecker.model.Interface declaration(){return syntax.getDeclarationModel();}
    public List<Tree.Declaration> owners(){return owners;}
    public Set<Node> metadata(){return metadata;}
    public Tree.Assertion firstAssertion(){return firstAssertion;}
    public Tree.Assertion reduceAssertion(){return reduceAssertion;}
    public SequenceBody sequence(){return sequence;}
    public SelectBody select(){return select;}
    public CollectBody collect(){return collect;}
    public List<VerifiedStreamSlice> slices(){return slices;}
    public VerifiedAdjacentPairs paired(){return paired;}
    public VerifiedIndexed indexed(){return indexed;}
    public boolean owns(Declaration declaration){return owners.stream().anyMatch(o->o.getDeclarationModel()==declaration);}
}

