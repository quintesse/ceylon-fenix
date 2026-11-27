package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned capability created only after parsing pinned bytes and checking the full bootstrap. */
public final class VerifiedLanguageFunction {
    public static final String SOURCE = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon";
    public static final String SHA256 = "b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584";
    /** Bytes are pinned per resource; several independently selectable owners can share it. */
    public record Resource(String file, int bytes, String sha256) {
        public String source() { return "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + file + ".ceylon"; }
    }
    public static final List<Resource> RESOURCES = List.of(
            new Resource("not",716,SHA256),
            new Resource("and",784,"75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee"),
            new Resource("or",782,"42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6"),
            new Resource("identical",863,"b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519"),
            new Resource("byIncreasing",2478,"ef28d5c6c9b8cd553be10ef3114cb55fa41c1a276962d435ada56b4e786a675b"),
            new Resource("byDecreasing",2476,"08c194e38d1e6d902db393f02a36d658e1869b076f7b8c8fe56fdd588724dbd8"),
            new Resource("smallest",1249,"5a0472a43ae14a5e1b57bf20b9bbf1fb9a6746ef089a2a5dfd26afa73ea4d9cf"),
            new Resource("largest",1244,"9d9eddf090f87ffd58720ca1b828238b71f56e51f867e6a1a705ac0ab2d3fdde"),
            new Resource("functions",740,"539c100994574a4f54809584ee4ac6e3e0b99a6179c7467c9a2432d227e28c7c"),
            new Resource("comparing",1582,"5c6b305b836c5ba9940b75b6b759dd901f57e613508397a104c5d382c43b052b"),
            new Resource("plus",712,"482d6b935482e5b4214ba1752a3db3fe91af53514e4b99f8ae4bfbd907073dc8"),
            new Resource("times",720,"afdf9f97e1b69758be8b6cfbf6ed4987bda1777ff3cfa8d882fe1c34458a954f"),
            new Resource("any",887,"58a0624d9a6f9f2bc952d9c9f9c426298f81e175851d3d27983812b6efa0822f"),
            new Resource("every",893,"035e29a07dfdb4134e52c9d8792a1244658c0ba04a1eeebf2eade3df20324c69"),
            new Resource("count",812,"cc021bfa471fc26a134f228694de9cc2882336733120d38749c009366cbfda9f"),
            new Resource("pairs",8034,"731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3"),
            new Resource("zip",3201,"c663c4316301463392a4766d2d992e63ef4a09404efceea35fce4e20f69310fb"),
            new Resource("unzip",2394,"96313238dc930f22a0db34150f7ab9b80c97d74f551b5b56571db74d92e60a02"));
    public record Descriptor(String name, Resource resource) {
        public String source() { return resource.source(); }
    }
    public static final List<Descriptor> DESCRIPTORS = List.of(
            new Descriptor("not",RESOURCES.get(0)), new Descriptor("and",RESOURCES.get(1)),
            new Descriptor("or",RESOURCES.get(2)), new Descriptor("identical",RESOURCES.get(3)),
            new Descriptor("increasing",RESOURCES.get(4)), new Descriptor("decreasing",RESOURCES.get(5)),
            new Descriptor("smallest",RESOURCES.get(6)), new Descriptor("largest",RESOURCES.get(7)),
            new Descriptor("byIncreasing",RESOURCES.get(4)), new Descriptor("byDecreasing",RESOURCES.get(5)),
            new Descriptor("identity",RESOURCES.get(8)), new Descriptor("comparing",RESOURCES.get(9)),
            new Descriptor("plus",RESOURCES.get(10)),new Descriptor("times",RESOURCES.get(11)),
            new Descriptor("any",RESOURCES.get(12)),new Descriptor("every",RESOURCES.get(13)),new Descriptor("count",RESOURCES.get(14)),
            new Descriptor("anyPair",RESOURCES.get(15)),new Descriptor("everyPair",RESOURCES.get(15)),
            new Descriptor("eachPair",RESOURCES.get(15)),new Descriptor("foldPairs",RESOURCES.get(15)),
            new Descriptor("mapPairs",RESOURCES.get(15)),new Descriptor("zipPairs",RESOURCES.get(16)),
            new Descriptor("zipEntries",RESOURCES.get(16)), new Descriptor("unzipEntries",RESOURCES.get(17)),
            new Descriptor("findPair",RESOURCES.get(15)), new Descriptor("unzipPairs",RESOURCES.get(17)));
    private final CheckedUnit unit;
    private final Tree.AnyMethod method;
    private final VerifiedPairedMap pairedMap;
    private final VerifiedZip zip;
    private final VerifiedUnzip unzip;
    private VerifiedLanguageFunction(CheckedUnit unit, Tree.AnyMethod method) {
        this(unit, method, null, null, null);
    }
    private VerifiedLanguageFunction(CheckedUnit unit, Tree.AnyMethod method, VerifiedPairedMap pairedMap, VerifiedZip zip,
                                     VerifiedUnzip unzip) {
        this.unit = unit; this.method = method; this.pairedMap = pairedMap; this.zip = zip; this.unzip = unzip;
    }
    public VerifiedPairedMap pairedMap() { return pairedMap; }
    public VerifiedZip zip() { return zip; }
    public VerifiedUnzip unzip() { return unzip; }
    public static VerifiedLanguageFunction verifiedExport(Descriptor descriptor, VerifiedLanguageSourceSet.Result source) {
        var path = "language/src/ceylon/language/" + descriptor.resource().file() + ".ceylon";
        if (!descriptor.resource().sha256().equals(source.sourceDigests().get(path)))
            throw new IllegalArgumentException("Unverified language function export " + path);
        var unit = source.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit)
                .filter(candidate -> candidate.sourceName().equals(path)).findFirst().orElseThrow();
        return verified(descriptor, unit, unit.compilationUnit().getUnit().getPackage().getModule());
    }

    static VerifiedLanguageFunction verified(Descriptor descriptor, List<CheckedUnit> units, Module module) {
        var selected = units.stream().filter(u -> u.sourceName().equals(descriptor.source())).toList();
        if (selected.size() != 1) throw new IllegalStateException("Expected sole pinned " + descriptor.name() + " unit");
        return verified(descriptor, selected.getFirst(), module);
    }
    static VerifiedLanguageFunction verified(Descriptor descriptor, CheckedUnit unit, Module module) {
        var declarations = unit.compilationUnit().getDeclarations();
        var matches = declarations.stream().filter(d -> d.getDeclarationModel() == module.getPackage("ceylon.language").getDirectMember(descriptor.name(), null, false)).toList();
        if (descriptor.name().equals("zipPairs") || descriptor.name().equals("zipEntries")) {
            if (matches.size() != 1 || !(matches.getFirst() instanceof Tree.MethodDeclaration expression))
                throw new IllegalStateException("Unexpected pinned zip owner");
            return new VerifiedLanguageFunction(unit, expression, null, VerifiedZip.verify(expression, descriptor.name().equals("zipEntries")), null);
        }
        if (descriptor.name().equals("unzipEntries") || descriptor.name().equals("unzipPairs")) {
            if (matches.size() != 1 || !(matches.getFirst() instanceof Tree.MethodDeclaration expression))
                throw new IllegalStateException("Unexpected pinned " + descriptor.name() + " owner");
            return new VerifiedLanguageFunction(unit, expression, null, null,
                    VerifiedUnzip.verify(expression, descriptor.name().equals("unzipEntries")));
        }
        if (pairedStreamName(descriptor.name())) {
            if (matches.size() != 1 || !(matches.getFirst() instanceof Tree.MethodDefinition block))
                throw new IllegalStateException("Unexpected pinned paired stream owner");
            if (descriptor.name().equals("mapPairs"))
                return new VerifiedLanguageFunction(unit, block, VerifiedPairedMap.verify(block), null, null);
            verifyPairedStream(block, descriptor.name());
            return new VerifiedLanguageFunction(unit, block);
        }
        if (streamName(descriptor.name())) {
            if(declarations.size()!=1 || matches.size()!=1 || !(matches.getFirst() instanceof Tree.MethodDefinition block))
                throw new IllegalStateException("Unexpected pinned stream algorithm owner");
            var f=block.getDeclarationModel();var pkg=module.getPackage("ceylon.language");
            var ps=f.getFirstParameterList().getParameters();
            if(!f.isShared() || !f.getTypeParameters().isEmpty() || f.getParameterLists().size()!=1 || ps.size()!=1
                || ps.getFirst().isDefaulted() || ps.getFirst().isSequenced()
                || ps.getFirst().getType().getDeclaration()!=pkg.getDirectMember("Iterable",null,false)
                || ps.getFirst().getType().getTypeArgumentList().size()!=2
                || ps.getFirst().getType().getTypeArgumentList().getFirst().getDeclaration()!=pkg.getDirectMember("Boolean",null,false)
                || ps.getFirst().getType().getTypeArgumentList().getLast().getDeclaration()!=pkg.getDirectMember("Null",null,false)
                || f.getType().getDeclaration()!=pkg.getDirectMember(descriptor.name().equals("count")?"Integer":"Boolean",null,false)
                || block.getBlock().getStatements().stream().noneMatch(t->t instanceof Tree.ForStatement))
                throw new IllegalStateException("Unexpected pinned stream algorithm signature");
            return new VerifiedLanguageFunction(unit,block);
        }
        if (descriptor.name().equals("comparing")) {
            if (declarations.size()!=1 || matches.size()!=1 || !(matches.getFirst() instanceof Tree.MethodDefinition block))
                throw new IllegalStateException("Unexpected comparing block owner");
            verifyComparing(block,module);
            return new VerifiedLanguageFunction(unit,block);
        }
        boolean partial = descriptor.name().equals("increasing") || descriptor.name().equals("decreasing") || projectedName(descriptor.name());
        if (declarations.size() != (partial ? 4 : descriptor.name().equals("identity") ? 2 : 1) || matches.size() != 1
                || !(matches.getFirst() instanceof Tree.MethodDeclaration method) || !method.getDeclarationModel().isShared())
            throw new IllegalStateException("Unexpected pinned " + descriptor.name() + " declaration");
        if (arithmeticName(descriptor.name())) {
            var f=method.getDeclarationModel(); var pkg=module.getPackage("ceylon.language");
            if(f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1) throw new IllegalStateException("Unexpected arithmetic signature");
            var t=f.getTypeParameters().getFirst(); var ps=f.getFirstParameterList().getParameters();
            if(t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor()
                || t.getSatisfiedTypes().size()!=1 || f.getType().getDeclaration()!=t || ps.size()!=2
                || ps.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced() || p.getType().getDeclaration()!=t)) throw new IllegalStateException("Unexpected arithmetic parameters");
            var bound=t.getSatisfiedTypes().getFirst();
            if(bound.getDeclaration()!=pkg.getDirectMember(descriptor.name().equals("plus")?"Summable":"Numeric",null,false)
                || bound.getTypeArgumentList().size()!=1 || bound.getTypeArgumentList().getFirst().getDeclaration()!=t
                || !bound.getVarianceOverrides().isEmpty()) throw new IllegalStateException("Unexpected arithmetic bound");
            var expression=method.getSpecifierExpression().getExpression().getTerm();
            if(descriptor.name().equals("plus") ? !(expression instanceof Tree.SumOp) : !(expression instanceof Tree.ProductOp)) throw new IllegalStateException("Unexpected arithmetic body");
            var op=(Tree.BinaryOperatorExpression)expression;
            operand(op.getLeftTerm(),ps.get(0).getModel()); operand(op.getRightTerm(),ps.get(1).getModel());
        }
        if (naturalOrderName(descriptor.name())) verifyNaturalOrder(method, module);
        if (projectedName(descriptor.name())) verifyProjected(method, module);
        if (descriptor.name().equals("identity")) {
            var f=method.getDeclarationModel();
            if (f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1 || f.getFirstParameterList().getParameters().size()!=1)
                throw new IllegalStateException("Unexpected identity signature");
            var t=f.getTypeParameters().getFirst(); var p=f.getFirstParameterList().getParameters().getFirst();
            if (t.isCovariant() || t.isContravariant() || t.isConstrained() || t.isDefaulted() || t.isTypeConstructor()
                    || p.isDefaulted() || p.isSequenced() || p.getType().getDeclaration()!=t || f.getType().getDeclaration()!=t)
                throw new IllegalStateException("Unexpected identity binding");
            operand(method.getSpecifierExpression().getExpression().getTerm(), p.getModel());
        }
        if (descriptor.name().equals("identical")) {
            var model = unit.compilationUnit().getUnit();
            var parameters = method.getParameterLists().getFirst().getParameters();
            if (method.getParameterLists().size() != 1 || parameters.size() != 2
                    || !(method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.IdenticalOp op)
                    || !(op.getLeftTerm() instanceof Tree.BaseMemberExpression left)
                    || !(op.getRightTerm() instanceof Tree.BaseMemberExpression right)
                    || left.getDeclaration() != parameters.get(0).getParameterModel().getModel()
                    || right.getDeclaration() != parameters.get(1).getParameterModel().getModel()
                    || parameters.stream().anyMatch(p -> !p.getParameterModel().getType().isExactly(model.getIdentifiableType())))
                throw new IllegalStateException("Unexpected pinned identical parameter binding");
        }
        return new VerifiedLanguageFunction(unit, method);
    }
    public static boolean streamName(String name) { return List.of("any","every","count").contains(name); }
    public static boolean pairedStreamName(String name) {
        return name.equals("anyPair") || name.equals("everyPair") || name.equals("eachPair")
                || name.equals("foldPairs") || name.equals("mapPairs") || name.equals("zipPairs") || name.equals("zipEntries")
                || name.equals("findPair");
    }
    private static void verifyPairedStream(Tree.MethodDefinition method, String name) {
        boolean effect = name.equals("eachPair");
        boolean fold = name.equals("foldPairs");
        int callbackArity = fold ? 3 : 2;
        int firstStream = fold ? 1 : 0;
        var f = method.getDeclarationModel();
        var unit = f.getUnit();
        var types = f.getTypeParameters();
        var ps = f.getFirstParameterList().getParameters();
        if (!f.isShared() || f.isDeclaredVoid() != effect || f.getParameterLists().size() != 1
                || types.size() != callbackArity || types.stream().anyMatch(t -> t.isConstrained() || t.isDefaulted()
                        || t.isCovariant() || t.isContravariant() || t.isTypeConstructor())
                || ps.size() != callbackArity + 1 || ps.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced()))
            throw new IllegalStateException("Unexpected pinned paired stream signature");
        var result = effect ? unit.getAnythingType() : fold ? types.getFirst().getType() : unit.getBooleanType();
        var declaredResult = name.equals("findPair")
                ? unit.getOptionalType(unit.getTupleType(types.stream().map(t -> t.getType()).toList(), null, -1))
                : result;
        if (!f.getType().isExactly(declaredResult)
                || !ps.get(0).getType().isExactly(unit.getIterableType(types.get(firstStream).getType()))
                || !ps.get(1).getType().isExactly(unit.getIterableType(types.get(firstStream + 1).getType()))
                || fold && !ps.get(2).getType().isExactly(result)
                || !(ps.getLast().getModel() instanceof Function callback)
                || callback.isDeclaredVoid() != effect || !callback.getType().isExactly(result)
                || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size() != 1)
            throw new IllegalStateException("Unexpected pinned paired stream signature");
        var inputs = callback.getFirstParameterList().getParameters();
        if (inputs.size() != callbackArity || inputs.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced()))
            throw new IllegalStateException("Unexpected pinned paired callback inputs");
        for (int i = 0; i < inputs.size(); i++)
            if (!inputs.get(i).getType().isExactly(types.get(i).getType()))
                throw new IllegalStateException("Unexpected pinned paired callback parameter order");
    }
    public static boolean arithmeticName(String name) { return name.equals("plus") || name.equals("times"); }
    public static boolean naturalOrderName(String name) {
        return List.of("increasing", "decreasing", "smallest", "largest").contains(name);
    }
    public static boolean projectedName(String name) { return name.equals("byIncreasing") || name.equals("byDecreasing"); }
    private static void verifyProjected(Tree.MethodDeclaration method, Module module) {
        var f=method.getDeclarationModel(); var pkg=module.getPackage("ceylon.language");
        if (f.getTypeParameters().size()!=2 || f.getParameterLists().size()!=2
                || f.getType().getDeclaration()!=pkg.getDirectMember("Comparison",null,false)
                || f.getFirstParameterList().getParameters().size()!=1 || f.getParameterLists().getLast().getParameters().size()!=2)
            throw new IllegalStateException("Unexpected projected signature");
        var e=f.getTypeParameters().getFirst(); var k=f.getTypeParameters().getLast();
        var projection=f.getFirstParameterList().getParameters().getFirst();
        if (e.isConstrained() || k.getSatisfiedTypes().size()!=1
                || k.getSatisfiedTypes().getFirst().getDeclaration()!=pkg.getDirectMember("Comparable",null,false)
                || k.getSatisfiedTypes().getFirst().getTypeArgumentList().getFirst().getDeclaration()!=k
                || !(projection.getModel() instanceof Function callback) || callback.getType().getDeclaration()!=k
                || callback.getParameterLists().size()!=1 || callback.getFirstParameterList().getParameters().size()!=1
                || callback.getFirstParameterList().getParameters().getFirst().getType().getDeclaration()!=e
                || !(method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.CompareOp op))
            throw new IllegalStateException("Unexpected projected binding");
        var values=f.getParameterLists().getLast().getParameters();
        for (var p:values) if(p.getType().getDeclaration()!=e || p.isDefaulted() || p.isSequenced()) throw new IllegalStateException("Unexpected projected values");
        int first=f.getName().equals("byIncreasing")?0:1;
        projectedOperand(op.getLeftTerm(), projection.getModel(), values.get(first).getModel());
        projectedOperand(op.getRightTerm(), projection.getModel(), values.get(1-first).getModel());
    }
    private static void projectedOperand(Tree.Term term, org.eclipse.ceylon.model.typechecker.model.Declaration callback,
            org.eclipse.ceylon.model.typechecker.model.Declaration value) {
        if (!(term instanceof Tree.InvocationExpression call) || !(call.getPrimary() instanceof Tree.BaseMemberExpression target)
                || target.getDeclaration()!=callback || call.getPositionalArgumentList().getPositionalArguments().size()!=1
                || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg))
            throw new IllegalStateException("Unexpected projected invocation");
        operand(arg.getExpression().getTerm(), value);
    }
    private static void verifyNaturalOrder(Tree.MethodDeclaration method, Module module) {
        var f = method.getDeclarationModel();
        var pkg = module.getPackage("ceylon.language");
        if (f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1) throw new IllegalStateException("Unexpected ordering signature");
        var t=f.getTypeParameters().getFirst(); var ps=f.getFirstParameterList().getParameters();
        if (t.getSatisfiedTypes().size()!=1 || t.getSatisfiedTypes().getFirst().getDeclaration()!=pkg.getDirectMember("Comparable",null,false)
                || t.getSatisfiedTypes().getFirst().getTypeArgumentList().size()!=1
                || t.getSatisfiedTypes().getFirst().getTypeArgumentList().getFirst().getDeclaration()!=t
                || ps.size()!=2 || ps.stream().anyMatch(p -> p.getType().getDeclaration()!=t || p.isDefaulted() || p.isSequenced())
                || f.getType().getDeclaration() != (List.of("smallest","largest").contains(f.getName()) ? t : pkg.getDirectMember("Comparison",null,false)))
            throw new IllegalStateException("Unexpected ordering binding");
        var expression=method.getSpecifierExpression().getExpression().getTerm();
        if (f.getName().equals("increasing") || f.getName().equals("decreasing")) {
            if (!(expression instanceof Tree.CompareOp op)) throw new IllegalStateException("Unexpected comparator expression");
            int first=f.getName().equals("increasing")?0:1;
            operand(op.getLeftTerm(),ps.get(first).getModel());
            operand(op.getRightTerm(),ps.get(1-first).getModel());
        } else {
            if (!(expression instanceof Tree.IfExpression conditional)
                    || conditional.getIfClause().getConditionList().getConditions().size()!=1
                    || !(conditional.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition condition)
                    || !(condition.getExpression().getTerm() instanceof Tree.OrOp or)
                    || !(or.getLeftTerm() instanceof Tree.NotEqualOp self)
                    || !(or.getRightTerm() instanceof Tree.BinaryOperatorExpression order)
                    || (f.getName().equals("smallest") ? !(order instanceof Tree.SmallerOp) : !(order instanceof Tree.LargerOp)))
                throw new IllegalStateException("Unexpected extremum expression");
            operand(self.getLeftTerm(),ps.get(0).getModel()); operand(self.getRightTerm(),ps.get(0).getModel());
            operand(order.getLeftTerm(),ps.get(1).getModel()); operand(order.getRightTerm(),ps.get(0).getModel());
            operand(conditional.getIfClause().getExpression().getTerm(),ps.get(1).getModel());
            operand(conditional.getElseClause().getExpression().getTerm(),ps.get(0).getModel());
        }
    }
    private static void operand(Tree.Term term, org.eclipse.ceylon.model.typechecker.model.Declaration expected) {
        if (!(term instanceof Tree.BaseMemberExpression read) || read.getDeclaration()!=expected)
            throw new IllegalStateException("Unexpected ordering operand binding");
    }
    private static void verifyComparing(Tree.MethodDefinition method, Module module) {
        var f=method.getDeclarationModel(); var unit=f.getUnit(); var pkg=module.getPackage("ceylon.language");
        if (!f.isShared() || f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=2
                || f.getType().getDeclaration()!=pkg.getDirectMember("Comparison",null,false)) failComparing();
        var v=f.getTypeParameters().getFirst();
        var first=f.getFirstParameterList().getParameters(); var values=f.getParameterLists().getLast().getParameters();
        if (!v.isContravariant() || v.isConstrained() || first.size()!=1 || values.size()!=2
                || !first.getFirst().isSequenced() || first.getFirst().isAtLeastOne()
                || values.stream().anyMatch(p -> p.getType().getDeclaration()!=v || p.isDefaulted() || p.isSequenced())) failComparing();
        var element=unit.getSequentialElementType(first.getFirst().getType());
        if (element==null || element.getDeclaration()!=unit.getCallableDeclaration() || unit.isCallableVariadic(element)
                || unit.getCallableRequiredParamCount(element)!=2 || unit.getCallableArgumentTypes(element).size()!=2
                || unit.getCallableArgumentTypes(element).stream().anyMatch(t -> t.getDeclaration()!=v)
                || unit.getCallableReturnType(element).getDeclaration()!=f.getType().getDeclaration()) failComparing();
        if (method.getBlock().getStatements().size()!=1 || !(method.getBlock().getStatements().getFirst() instanceof Tree.ForStatement)) failComparing();
        var loop=(Tree.ForStatement)method.getBlock().getStatements().getFirst();
        if (!(loop.getForClause().getForIterator() instanceof Tree.ValueIterator) || loop.getElseClause()==null) failComparing();
        var iterator=(Tree.ValueIterator)loop.getForClause().getForIterator();
        operand(iterator.getSpecifierExpression().getExpression().getTerm(),first.getFirst().getModel());
        if (!iterator.getVariable().getDeclarationModel().getType().isExactly(element)) failComparing();
        var statements=loop.getForClause().getBlock().getStatements();
        if (statements.size()!=2 || !(statements.get(0) instanceof Tree.AttributeDeclaration)
                || !(statements.get(1) instanceof Tree.IfStatement)) failComparing();
        var result=(Tree.AttributeDeclaration)statements.get(0);
        var call=result.getSpecifierOrInitializerExpression().getExpression().getTerm();
        if (!(call instanceof Tree.InvocationExpression invocation) || !(invocation.getPrimary() instanceof Tree.BaseMemberExpression target)
                || target.getDeclaration()!=iterator.getVariable().getDeclarationModel()
                || invocation.getPositionalArgumentList().getPositionalArguments().size()!=2) failComparing();
        var invocation=(Tree.InvocationExpression)call;
        for (int i=0;i<2;i++) {
            var arg=invocation.getPositionalArgumentList().getPositionalArguments().get(i);
            if (!(arg instanceof Tree.ListedArgument)) failComparing();
            operand(((Tree.ListedArgument)arg).getExpression().getTerm(),values.get(i).getModel());
        }
        var branch=(Tree.IfStatement)statements.get(1);
        var conditions=branch.getIfClause().getConditionList().getConditions();
        if (branch.getElseClause()!=null || conditions.size()!=1 || !(conditions.getFirst() instanceof Tree.BooleanCondition)
                || !(((Tree.BooleanCondition)conditions.getFirst()).getExpression().getTerm() instanceof Tree.NotEqualOp)) failComparing();
        var test=(Tree.NotEqualOp)((Tree.BooleanCondition)conditions.getFirst()).getExpression().getTerm();
        operand(test.getLeftTerm(),result.getDeclarationModel()); operand(test.getRightTerm(),pkg.getDirectMember("equal",null,false));
        verifyReturn(branch.getIfClause().getBlock(),result.getDeclarationModel());
        verifyReturn(loop.getElseClause().getBlock(),pkg.getDirectMember("equal",null,false));
    }
    private static void verifyReturn(Tree.Block block, org.eclipse.ceylon.model.typechecker.model.Declaration d) {
        if (block.getStatements().size()!=1 || !(block.getStatements().getFirst() instanceof Tree.Return)) failComparing();
        operand(((Tree.Return)block.getStatements().getFirst()).getExpression().getTerm(),d);
    }
    private static void failComparing() { throw new IllegalStateException("Unexpected pinned comparing binding"); }
    public CheckedUnit unit() { return unit; }
    public Tree.AnyMethod method() { return method; }
    public Function declaration() { return method.getDeclarationModel(); }
}
