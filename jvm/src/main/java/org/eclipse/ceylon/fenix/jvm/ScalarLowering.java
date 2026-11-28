package org.eclipse.ceylon.fenix.jvm;

import java.math.BigInteger;
import java.util.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.ConditionScope;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import static org.eclipse.ceylon.fenix.jvm.IntegerMeasureLowering.RANGE_OR_EMPTY;

/** Positive syntax gate followed by declaration-identity-based typed admission/lowering. */
final class ScalarLowering {
    private VerifiedEntry originalEntry;
    private final Map<Reference, Type> entryApplications = new LinkedHashMap<>();
    private final Set<Reference> entryPairUses = new HashSet<>();
    private final Set<Declaration> entryConstructorParameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> entryMemberParameters = Collections.newSetFromMap(new IdentityHashMap<>());

    // Concrete syntax classes only: unknown future grammar nodes fail closed.
    private static final Set<String> SYNTAX = Set.of(
        "SequenceEnumeration", "SequencedArgument", "Comprehension", "ForComprehensionClause", "IfComprehensionClause", "ExpressionComprehensionClause",
        "UnionType", "IterableType", "SequenceType", "TupleType", "Tuple", "EntryType", "EntryOp", "Nonempty", "NonemptyCondition",
        "IsCondition", "IsOp", "InitializerParameter", "ObjectDefinition", "CaseTypes", "ExtendedType", "ExtendedTypeExpression",
        "FunctionType", "FunctionArgument", "FunctionModifier", "ClassDefinition", "ClassDeclaration", "ClassSpecifier", "InterfaceDefinition", "ClassBody", "InterfaceBody", "SatisfiedTypes", "This",
        "CompilationUnit", "ImportList", "Import", "ImportPath", "ImportMemberOrTypeList",
        "ImportMember", "ImportType", "ImportWildcard", "Alias", "Identifier", "MethodDefinition", "MethodDeclaration",
        "AnnotationList", "Annotation", "BaseMemberExpression", "InferredTypeArguments", "TypeArgumentList",
        "TypeParameterList", "TypeParameterDeclaration", "TypeVariance", "TypeConstraintList", "TypeConstraint",
        "PositionalArgumentList", "ListedArgument", "NamedArgumentList", "SpecifiedArgument",
        "ParameterList", "ValueParameterDeclaration", "FunctionalParameterDeclaration",
        "AttributeDeclaration", "AttributeGetterDefinition", "BaseType", "GroupedType", "OptionalType", "VoidModifier", "ValueModifier", "Block",
        "ExistsCondition", "Variable", "SyntheticVariable", "Break", "Continue", "Assertion",
        "ForStatement", "ForClause", "ValueIterator", "PatternIterator", "RangeOp", "SegmentOp", "SequencedType",
        "SpecifierExpression", "LazySpecifierExpression", "InitializerExpression", "Expression",
        "LetExpression", "LetClause", "LetStatement", "Destructure", "TuplePattern", "VariablePattern",
        "OfOp", "IfExpression", "ThenOp", "DefaultOp", "ParExpression", "Return", "ExpressionStatement", "SpecifierStatement", "IfStatement", "IfClause", "ElseClause",
        "SwitchStatement", "SwitchExpression", "SwitchClause", "Switched", "SwitchCaseList", "CaseClause", "IsCase", "MatchCase", "MatchList",
        "WhileStatement", "WhileClause", "ConditionList", "BooleanCondition", "NaturalLiteral", "CharLiteral",
        "TryCatchStatement", "TryClause", "CatchClause", "CatchVariable", "FinallyClause", "Throw", "ResourceList", "Resource",
        "ScaleOp", "FlipOp", "UnionOp", "IntersectionOp", "UnionAssignOp", "IntersectAssignOp", "FloatLiteral", "PowerOp", "AddAssignOp", "SubtractAssignOp", "MultiplyAssignOp", "DivideAssignOp", "RemainderAssignOp",
        "IncrementOp", "DecrementOp", "PostfixIncrementOp", "PostfixDecrementOp",
        "StringLiteral", "StringTemplate", "InvocationExpression", "AssignOp",
        "PositiveOp", "NegativeOp", "NotOp", "SumOp", "DifferenceOp", "ProductOp", "QuotientOp",
        "RemainderOp", "CompareOp", "SmallerOp", "LargerOp", "SmallAsOp", "LargeAsOp", "EqualOp", "NotEqualOp", "IdenticalOp",
        "AndOp", "OrOp", "InOp", "WithinOp", "OpenBound", "ClosedBound", "BaseTypeExpression", "QualifiedMemberExpression", "MemberOp",
        "IndexExpression", "Element", "ElementRange", "ClassLiteral"
    );
    /** Parser diagnostics and syntax-admission errors only; no semantic models escape this pass. */
    static List<Diagnostic> originalSyntax(List<SourceUnit> sources, boolean appliedInterface) {
        var diagnostics = new ArrayList<Diagnostic>();
        for (var source : sources) {
            var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
            diagnostics.addAll(parsed.diagnostics());
            // Collect diagnostics for every source, but never traverse broken trees.
            if (!parsed.successful()) continue;
            var tree = parsed.compilationUnit();
            syntax(tree, tree, source.sourceName(), Set.of(), diagnostics, appliedInterface);
        }
        return diagnostics;
    }
    private static void syntax(Tree.CompilationUnit tree, String sourceName, Set<Node> metadata, List<Diagnostic> diagnostics) {
        syntax(tree, tree, sourceName, metadata, diagnostics);
    }
    private static void syntax(Node selected, Tree.CompilationUnit tree, String sourceName, Set<Node> metadata, List<Diagnostic> diagnostics) {
        syntax(selected, tree, sourceName, metadata, diagnostics, false);
    }
    private static void syntax(Node selected, Tree.CompilationUnit tree, String sourceName, Set<Node> metadata,
            List<Diagnostic> diagnostics, boolean appliedInterface) {
            selected.visit(new Visitor() {
                private final Set<Node> finalSpreads = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.KeyValuePattern> keyedLoops = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.Destructure> tupleLets = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ConditionList> orderedCursorLists = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.Package> switchQualifiers = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ConditionList> assertionLists = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.AnonymousAnnotation> assertionDescriptions = Collections.newSetFromMap(new IdentityHashMap<>());
                @Override public void visit(Tree.Assertion n) {
                    if (!metadata.contains(n)) {
                        var list = n.getConditionList();
                        if (list == null || list.getConditions().isEmpty()) {
                            diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED, "Assertion requires Boolean conditions"));
                            return;
                        }
                        for (var condition : list.getConditions()) {
                            if (condition instanceof Tree.ExistsCondition exists
                                    && !exists.getNot() && exists.getVariable() instanceof Tree.Variable) continue;
                            if (condition instanceof Tree.IsCondition is
                                    && !is.getNot() && is.getVariable() instanceof Tree.Variable) continue;
                            if (!(condition instanceof Tree.BooleanCondition booleanCondition)
                                    || assertionTerm(booleanCondition) instanceof Tree.IsOp) {
                                diagnostics.add(diagnostic(sourceName, condition, Diagnostic.Origin.UNSUPPORTED,
                                        "Assertion requires scalar Boolean conditions or positive exists or is bindings"));
                                return;
                            }
                        }
                        var annotations = n.getAnnotationList();
                        var description = annotations.getAnonymousAnnotation();
                        if (!annotations.getAnnotations().isEmpty()
                                || description != null && description.getStringLiteral() == null) {
                            diagnostics.add(diagnostic(sourceName, annotations, Diagnostic.Origin.UNSUPPORTED,
                                    "Assertion supports one optional literal anonymous description"));
                            return;
                        }
                        assertionLists.add(list);
                        if (description != null) assertionDescriptions.add(description);
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.TryCatchStatement n) {
                    var catches = n.getCatchClauses();
                    var resources = n.getTryClause().getResourceList();
                    if (resources != null && (resources.getResources().isEmpty()
                            || resources.getResources().stream().anyMatch(resource -> resourceInitializer(resource) == null))) {
                        diagnostics.add(diagnostic(sourceName, resources, Diagnostic.Origin.UNSUPPORTED,
                                "Try requires a resource expression for every resource"));
                        return;
                    }
                    if (resources == null && catches.isEmpty() && n.getFinallyClause() == null
                            || catches.stream().anyMatch(handler -> handler.getCatchVariable().getVariable() == null)) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Try requires explicit catch bindings, finally or an admitted resource"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.IfStatement n) {
                    admitOrderedCursors(n.getIfClause().getConditionList());
                    super.visit(n);
                }
                @Override public void visit(Tree.SwitchStatement n) {
                    if (admitSwitch(n.getSwitchClause(), n.getSwitchCaseList())) super.visit(n);
                }
                @Override public void visit(Tree.SwitchExpression n) {
                    if (admitSwitch(n.getSwitchClause(), n.getSwitchCaseList())) super.visit(n);
                }
                private boolean admitSwitch(Tree.SwitchClause clause, Tree.SwitchCaseList cases) {
                    var switched = clause.getSwitched();
                    if (switched != null && switched.getVariable() != null) {
                        diagnostics.add(diagnostic(sourceName, switched.getVariable(), Diagnostic.Origin.UNSUPPORTED,
                                "Switch requires a selector expression without a new binding"));
                        return false;
                    }
                    if (cases.getElseClause() != null) {
                        diagnostics.add(diagnostic(sourceName, cases.getElseClause(), Diagnostic.Origin.UNSUPPORTED,
                                "Switch requires exhaustive cases without else"));
                        return false;
                    }
                    for (var arm : cases.getCaseClauses()) {
                        var member = switchCaseMember(arm);
                        if (member == null) {
                            if (switchCaseType(arm) != null) continue;
                            diagnostics.add(diagnostic(sourceName, arm, Diagnostic.Origin.UNSUPPORTED,
                                    "Switch arm requires one named singleton or one type case"));
                            return false;
                        }
                        if (member instanceof Tree.QualifiedMemberExpression qualified)
                            switchQualifiers.add((Tree.Package) qualified.getPrimary());
                    }
                    return true;
                }
                @Override public void visit(Tree.WhileStatement n) {
                    admitOrderedCursors(n.getWhileClause().getConditionList());
                    super.visit(n);
                }
                private void admitOrderedCursors(Tree.ConditionList list) {
                    if (orderedCursors(list)) orderedCursorLists.add(list);
                }
                @Override public void visit(Tree.ClassDeclaration n) {
                    if (!tree.getDeclarations().contains(n) || LinkedFloatCallables.aliasInvocation(n) == null) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED, "Unsupported JVM scalar syntax: ClassDeclaration"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.LetStatement n) {
                    var destructure = tupleLetDestructure(n);
                    if (destructure == null) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Unsupported JVM scalar syntax: " + n.getNodeType()));
                        return;
                    }
                    tupleLets.add(destructure);
                    super.visit(n);
                }
                @Override public void visit(Tree.Destructure n) {
                    if (!tupleLets.contains(n)) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Unsupported JVM scalar syntax: " + n.getNodeType()));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.ListedArgument n) {
                    var term = ungroup(n.getExpression());
                    if (term instanceof Tree.AssignOp assignment && !(ungroup(assignment.getLeftTerm()) instanceof Tree.IndexExpression)) {
                        diagnostics.add(diagnostic(sourceName,term,Diagnostic.Origin.UNSUPPORTED,"Positional arguments cannot be assignments"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.SpecifiedArgument n) {
                    if (!metadata.contains(n) && (n.getIdentifier() == null || n.getSpecifierExpression() == null)) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Named arguments require an explicit name and expression"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.Tuple n) {
                    if (n.getSequencedArgument() != null) {
                        var arguments = n.getSequencedArgument().getPositionalArguments();
                        if (finalTupleSpread(arguments)) finalSpreads.add(arguments.getLast());
                        else if (!arguments.stream().allMatch(Tree.ListedArgument.class::isInstance)) {
                            diagnostics.add(diagnostic(sourceName,n,Diagnostic.Origin.UNSUPPORTED,
                                    "Tuple literals require listed expressions and allow one final spread"));
                            return;
                        }
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.InvocationExpression n) {
                    // The parser can admit the shape. The resolved target and operand are checked in lowering.
                    var spread = finalCallSpread(n);
                    if (spread != null) finalSpreads.add(spread);
                    super.visit(n);
                }
                @Override public void visit(Tree.SequenceType n) {
                    if (n.getLength() != null && !pairLength(n.getLength())) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Fixed-length Tuple syntax requires a pair of matching Integer sequences or Empty"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.SequenceEnumeration n) {
                    if (metadata.contains(n)) { super.visit(n); return; }
                    var arguments=n.getSequencedArgument();
                    var items=arguments==null?List.<Tree.PositionalArgument>of():arguments.getPositionalArguments();
                    if(!n.getStatements().isEmpty() || items.isEmpty()
                        || !(items.size()==1 && items.getFirst() instanceof Tree.Comprehension)
                            && !items.stream().allMatch(Tree.ListedArgument.class::isInstance)) {
                        diagnostics.add(diagnostic(sourceName,n,Diagnostic.Origin.UNSUPPORTED,"Enumeration requires listed expressions or one lazy comprehension"));return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.Comprehension n) {
                    if(!(n.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause f)
                        || !(f.getForIterator() instanceof Tree.ValueIterator)) {
                        diagnostics.add(diagnostic(sourceName,n,Diagnostic.Origin.UNSUPPORTED,"Comprehension requires one value generator"));return;
                    }
                    Tree.ComprehensionClause rest=f.getComprehensionClause();
                    if(rest instanceof Tree.IfComprehensionClause guard) {
                        var conditions=guard.getConditionList().getConditions();
                        if(conditions.size()!=1 || !(conditions.getFirst() instanceof Tree.BooleanCondition
                                || conditions.getFirst() instanceof Tree.ExistsCondition exists
                                    && !exists.getNot() && exists.getVariable() instanceof Tree.Variable)) {
                            diagnostics.add(diagnostic(sourceName,guard,Diagnostic.Origin.UNSUPPORTED,"Comprehension requires a single Boolean or positive exists guard"));return;
                        }
                        rest=guard.getComprehensionClause();
                    }
                    if(!(rest instanceof Tree.ExpressionComprehensionClause)) {
                        diagnostics.add(diagnostic(sourceName,rest,Diagnostic.Origin.UNSUPPORTED,"Comprehension requires one generator, optional guard and final expression"));return;
                    }
                    super.visit(n);
                }
                @Override public void visit(Tree.ForStatement n) {
                    var clause = n.getForClause();
                    var iterator = clause == null ? null : clause.getForIterator();
                    var specifier = iterator == null ? null : iterator.getSpecifierExpression();
                    var input = specifier == null ? null : ungroup(specifier.getExpression());
                    if (iterator instanceof Tree.PatternIterator pattern) {
                        // Let the checker diagnose an incompatible annotation or pattern arity.
                        if (pattern.getPattern() instanceof Tree.KeyValuePattern keyed) {
                            if (entryPatternBindings(keyed, false).isEmpty()) {
                                diagnostics.add(diagnostic(sourceName, pattern, Diagnostic.Origin.UNSUPPORTED,
                                        "Entry traversal requires two simple immutable names"));
                                return;
                            }
                            keyedLoops.add(keyed);
                        } else if (!(pattern.getPattern() instanceof Tree.TuplePattern tuple)
                                || tuple.getPatterns().stream().anyMatch(child -> plainPatternBinding(child) == null)) {
                            diagnostics.add(diagnostic(sourceName, pattern, Diagnostic.Origin.UNSUPPORTED,
                                    "Tuple traversal requires two plain immutable names"));
                            return;
                        }
                        super.visit(n);
                        return;
                    }
                    if (!(iterator instanceof Tree.ValueIterator)
                            || input instanceof Tree.RangeOp && n.getElseClause() != null) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Loops require a direct integer-literal range without loop-else or a checked listed callback parameter"));
                        return;
                    }
                    super.visit(n);
                }
                @Override public void visitAny(Node n) {
                    if (!SYNTAX.contains(n.getClass().getSimpleName()) && !(appliedInterface && n instanceof Tree.InterfaceLiteral)
                                && !metadata.contains(n)
                                && !finalSpreads.contains(n) && !keyedLoops.contains(n) && !switchQualifiers.contains(n)
                                && !assertionDescriptions.contains(n)
                            || n instanceof Tree.ObjectDefinition object
                                && !tree.getDeclarations().contains(object)
                            || n instanceof Tree.ExistsCondition e && e.getNot()
                            || n instanceof Tree.ConditionList c && c.getConditions().size() != 1
                                && !orderedExists(c) && !orderedCursorLists.contains(c) && !assertionLists.contains(c)) {
                        diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED,
                                "Unsupported JVM scalar syntax: " + n.getNodeType()));
                        return;
                    }
                    super.visitAny(n);
                }
            }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Syntax admission failed", e); }));
    }

    private static Tree.Term assertionTerm(Tree.BooleanCondition condition) {
        var term = ungroup(condition.getExpression());
        return term instanceof Tree.NotOp not ? ungroup(not.getTerm()) : term;
    }

    private static Tree.StaticMemberOrTypeExpression switchCaseMember(Tree.CaseClause arm) {
        if (arm.getOverlapping() || !(arm.getCaseItem() instanceof Tree.MatchCase match)) return null;
        var list = match.getExpressionList();
        if (!list.getTypes().isEmpty() || list.getExpressions().size() != 1) return null;
        var term = list.getExpressions().getFirst().getTerm();
        if (term instanceof Tree.BaseMemberExpression member) return member;
        if (term instanceof Tree.QualifiedMemberExpression member && member.getPrimary() instanceof Tree.Package
                && member.getMemberOperator() instanceof Tree.MemberOp) return member;
        return null;
    }

    private static Tree.Type switchCaseType(Tree.CaseClause arm) {
        if (arm.getOverlapping()) return null;
        if (arm.getCaseItem() instanceof Tree.IsCase test) return test.getType();
        if (arm.getCaseItem() instanceof Tree.MatchCase match) {
            var list = match.getExpressionList();
            if (list.getExpressions().isEmpty() && list.getTypes().size() == 1) return list.getTypes().getFirst();
        }
        return null;
    }

    private static Tree.Expression resourceInitializer(Tree.Resource resource) {
        var variable = resource.getVariable();
        return variable == null ? resource.getExpression()
                : variable.getSpecifierExpression() == null ? null : variable.getSpecifierExpression().getExpression();
    }

    private static Tree.InvocationExpression resourceConstruction(Tree.Expression initializer) {
        if (ungroup(initializer) instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.BaseTypeExpression && call.getPositionalArgumentList() != null
                && call.getNamedArgumentList() == null) return call;
        return null;
    }

    static boolean finalTupleSpread(List<Tree.PositionalArgument> arguments) {
        return arguments.size() > 1 && arguments.getLast() instanceof Tree.SpreadArgument
                && arguments.subList(0, arguments.size() - 1).stream().allMatch(Tree.ListedArgument.class::isInstance);
    }
    private static Tree.SpreadArgument finalCallSpread(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.BaseMemberExpression member)
                || member.getTypeArguments() instanceof Tree.TypeArgumentList || call.getPositionalArgumentList() == null)
            return null;
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        if (!arguments.isEmpty() && arguments.getLast() instanceof Tree.SpreadArgument spread
                && arguments.subList(0, arguments.size() - 1).stream().allMatch(Tree.ListedArgument.class::isInstance))
            return spread;
        return null;
    }
    private static boolean orderedExists(Tree.ConditionList list) {
        var conditions=list.getConditions();
        return conditions.size()==2 && conditions.getFirst() instanceof Tree.ExistsCondition exists
            && !exists.getNot() && conditions.getLast() instanceof Tree.BooleanCondition;
    }
    private static boolean orderedCursors(Tree.ConditionList list) {
        var conditions = list.getConditions();
        return conditions.size() == 2 && conditions.stream().allMatch(condition ->
                condition instanceof Tree.IsCondition is && is.getNot()
                && is.getVariable() instanceof Tree.Variable variable
                && variable.getType() instanceof Tree.ValueModifier);
    }

    private ClassOrInterface originalIterator, originalIterable;
    private VerifiedSpan integerSpan;
    private boolean rangeCollections;
    private boolean integerRangeOrEmpty;
    private boolean fixedTuples;
    private static final String SEQUENCE_WITH_LEADING = "$withLeading";
    private static final String SEQUENCE_TUPLE = "$tuple";
    private static final List<Parameter> LEADING_PARAMETERS = List.of(
            new Parameter(Kind.ERASED, "$head"), new Parameter(Kind.BOOLEAN, "$headAdmitsNull"));
    private Set<Declaration> leadingMembers = Set.of();
    private boolean sequenceLeading;
    private static final List<String> TUPLE_READS = List.of("size", "empty", "first", "last", "getFromFirst", "iterator");
    private VerifiedArray array;
    private static final Reference ARRAY = new Reference("$array");
    private static final Reference SEQUENTIAL = new Reference("$sequential");
    private static final Reference SPANNING_SEQUENCE = new Reference("$spanningSequence");
    private static final Reference SPLIT_SEQUENCE = new Reference("$splitSequence");
    private static final Reference VIEW_LIST_INPUT = new Reference("$viewListInput");
    private static final Reference NONEMPTY_SEQUENCE = new Reference("$nonemptySequence");
    private static final Reference REVERSE = new Reference("$reverse");
    private static final String SEQUENCE_ADMITS_NULL = "$sequenceAdmitsNull";
    private static final Reference ARRAY_SEQUENCE = new Reference("$arraySequence");
    private static final Reference SUBSEQUENCE = new Reference("$subsequence");
    private static final Reference EMPTY_SEQUENCE = new Reference("$emptySequence");
    private static final Reference EMPTY_ITERATOR = new Reference("$emptyIterator");
    private static final Reference PROJECTED_LIST = new Reference("$projectedList");
    private static final Reference SEQUENCE_PROJECTED_LIST = new Reference("$sequenceProjectedList");
    private static final Reference MATERIALIZED_LIST_INPUT = new Reference("$materializedListInput");
    private static final Reference PROJECTED_CURSOR = new Reference("$projectedCursor");
    private static final Reference INDEXED_LIST = new Reference("$indexedList");
    private static final String REDUCE_NULLABILITY = "$resultAdmitsNull";
    private static final String SEQUENCE_NULLABILITY = "$elementAdmitsNull";
    private Callable collectCallback;
    private Declaration collectRoot;
    private final Set<Callable> emptyCollectValues = new HashSet<>();
    private VerifiedSequences sequences;
    private boolean subsequenceViews;
    private boolean sequenceReversal;
    private boolean tupleReversal;
    private boolean openTupleSpans;
    private boolean openTupleMeasures;
    private boolean openTupleInputs;
    private boolean tupleSplit;
    private final Parameter subsequenceOuter = new Parameter(SEQUENTIAL, "$outerSequence");
    private final Parameter reverseOuter = new Parameter(SEQUENTIAL, "$reverseOuter");
    private final Parameter subsequenceNullability = new Parameter(Kind.BOOLEAN, SEQUENCE_NULLABILITY);
    private VerifiedStreamUnit.SequenceBody inheritedSequence;
    private VerifiedStreamUnit.SelectBody inheritedSelect;
    private VerifiedStreamUnit.CollectBody inheritedCollect;
    private List<VerifiedStreamSlice> iterableSlices = List.of();
    private VerifiedStreamChain inheritedChain;
    private Declaration emptyChain;
    private final Set<Tree.Term> chainedComprehensionSources = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.QualifiedMemberExpression> chainQuerySites = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Reference CHAIN_STREAM = new Reference("$chainStream");
    private static final Reference CHAIN_CURSOR = new Reference("$chainCursor");
    private final List<ObjectType> streamObjects = new ArrayList<>();
    private final Map<Declaration, Parameter> verifiedCaptures = new IdentityHashMap<>();
    private final Map<Tree.Outer, Parameter> streamSliceOuter = new IdentityHashMap<>();
    private final Map<Declaration, Declaration> sequenceSlots = new IdentityHashMap<>();
    private Set<Declaration> tupleConversionMembers = Set.of();
    private boolean sequenceTuple;
    private final Set<TupleSlice> tupleSlices = EnumSet.noneOf(TupleSlice.class);
    private final Set<Tree.InvocationExpression> viewArrayCopies = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<VerifiedSequenceJoins.Slot> sequenceJoins = new LinkedHashSet<>();
    private static final Reference APPENDABLE_SEQUENCE = new Reference("$appendableSequence");
    private static final Reference PREPENDABLE_SEQUENCE = new Reference("$prependableSequence");
    private static final Reference JOINABLE_NONEMPTY = new Reference("$joinableNonemptySequence");
    private final Set<Declaration> joinedSliceSlots = new LinkedHashSet<>();

    private boolean hasJoinedSlices() {
        return !joinedSliceSlots.isEmpty();
    }
    private static final Reference JOINED_SPAN_DEFAULT = new Reference("$joinedSpanDefault");
    private static final Reference JOINED_SEQUENCE = new Reference("$joinedSequence");
    private final Map<Declaration, ArrayOperation> arrayOperations = new IdentityHashMap<>();
    private final List<ArrayMethod> sequenceArrayMethods = new ArrayList<>();
    private final List<VerifiedSequences.Owner> sequenceOwners = new ArrayList<>();
    private final Set<Tree.Statement> selectedSequenceBodies = Collections.newSetFromMap(new IdentityHashMap<>());
    private org.eclipse.ceylon.model.typechecker.model.Function sequenceSlot;
    private boolean sequenceOwner(Declaration declaration) {
        return sequences != null && sequenceOwners.stream().anyMatch(owner -> owner.declaration() == declaration);
    }
    private boolean selectedSequenceBody() {
        return current != null && owner != null && sequenceOwner(owner) && sequenceOwners.stream()
                .anyMatch(candidate -> candidate.declaration() == owner && candidate.unit() == current);
    }
    private boolean sequenceElement(Declaration declaration) {
        return sequences != null && declaration instanceof TypeParameter parameter
                && (sequenceOwner((Declaration) parameter.getContainer()) || parameter.getContainer() == array.declaration());
    }
    private record SequenceShape(Type element, StreamAbsence absence) {}
    private SequenceShape sequenceShape(Type type) {
        return sequenceShape(type, sequences);
    }
    private boolean listType(Type type, VerifiedSequences candidate) {
        return candidate != null && type != null && type.resolveAliases().getDeclaration() == candidate.list().declaration();
    }
    private boolean provenListCarrier(Type type, Kind carrier) {
        return listType(type, sequences) && carrier.equals(SEQUENTIAL)
                || carrier instanceof Callable callable && callable.result().carrier().equals(SEQUENTIAL)
                   && listType(unit.getCallableReturnType(type), sequences);
    }
    private SequenceShape sequenceShape(Type type, Expr value) {
        // The checked List view carries no general JVM representation. Only an expression
        // already lowered to the private sequence carrier can prove a materialized List.
        if (listType(type, sequences) && value.type().equals(SEQUENTIAL))
            return new SequenceShape(type.resolveAliases().getTypeArgumentList().getFirst(), StreamAbsence.MAY_BE_EMPTY);
        return sequenceShape(type);
    }
    private SequenceShape sequenceShape(Type type, VerifiedSequences candidate) {
        if (candidate == null || type == null) return null;
        var t = type.resolveAliases();
        var declaration = t.getDeclaration();
        if (declaration == candidate.empty().declaration() || declaration == candidate.emptyObject().declaration())
            return new SequenceShape(t.getDeclaration().getUnit().getNothingType(), StreamAbsence.MAY_BE_EMPTY);
        if (nonemptySequenceOwner(candidate, declaration) || declaration == candidate.sequential().declaration()) {
            var absence = declaration == candidate.sequential().declaration() ? StreamAbsence.MAY_BE_EMPTY : StreamAbsence.NONEMPTY;
            return new SequenceShape(sequenceShapeElement(t, candidate), absence);
        }
        if (t.isUnion() && t.getCaseTypes().size() == 2) {
            SequenceShape nonempty = null;
            boolean empty = false;
            for (var part : t.getCaseTypes()) {
                var resolved = part.resolveAliases();
                if (nonemptySequenceOwner(candidate, resolved.getDeclaration()))
                    nonempty = new SequenceShape(sequenceShapeElement(resolved, candidate), StreamAbsence.MAY_BE_EMPTY);
                if (resolved.getDeclaration() == candidate.empty().declaration()) empty = true;
            }
            if (empty) return nonempty;
            if (nonempty != null && inheritedSequence != null && t.isExactly(inheritedSequence.method().getDeclarationModel().getType()))
                return nonempty;
        }
        return null;
    }
    private Type sequenceShapeElement(Type type, VerifiedSequences candidate) {
        if (type.getDeclaration() == candidate.tails().subsequence().declaration()
                || type.getDeclaration() == candidate.reversal().reverse().declaration())
            type = type.getSupertype(candidate.sequence().declaration());
        return type.getTypeArgumentList().getFirst();
    }
    private boolean nonemptySequenceOwner(VerifiedSequences candidate, Declaration declaration) {
        return declaration == candidate.sequence().declaration()
                || declaration == candidate.tails().subsequence().declaration() && insideSequenceViewBody()
                || declaration == candidate.reversal().reverse().declaration() && insideReverseBody()
                || declaration == candidate.arraySequence().declaration() && selectedSequenceBody();
    }
    private boolean sequenceSliceSlot(Declaration slot) {
        return sequences != null && (slot == sequences.spanFrom().root() || slot == sequences.spanTo().root()
                || slot == sequences.span().root() || slot == sequences.measure().root());
    }
    private Expr sequenceSlotReceiver(Declaration slot, Expr receiver, Node site) {
        if (isolatedSequenceSpan() && slot == sequences.span().root())
            return new CastExpr(SPANNING_SEQUENCE, receiver, loc(site));
        if (hasCommonNonemptySequence() && slot == sequences.reversal().getElement().getDeclarationModel())
            return new CastExpr(NONEMPTY_SEQUENCE, receiver, loc(site));
        return receiver;
    }
    private boolean hasSequenceViews() { return subsequenceViews || sequenceReversal; }
    private boolean hasCommonNonemptySequence() { return fixedTuples || hasSequenceViews() || !sequenceJoins.isEmpty(); }
    private boolean isolatedSequenceSpan() { return (fixedTuples || !sequenceJoins.isEmpty()) && sequences != null && members.contains(sequences.span().root()); }
    private List<Reference> spanning(List<Reference> interfaces) {
        if (!isolatedSequenceSpan()) return interfaces;
        var extended = new ArrayList<>(interfaces);
        extended.add(SPANNING_SEQUENCE);
        return extended;
    }
    private Reference nonemptySequenceCarrier() {
        return hasCommonNonemptySequence() ? NONEMPTY_SEQUENCE : ARRAY_SEQUENCE;
    }
    private boolean sequenceWindowSlot(Declaration slot) {
        return sequences != null && (slot == sequences.initial().root() || slot == sequences.terminal().root());
    }
    private boolean sequenceListResultSlot(Declaration slot) {
        return sequenceSliceSlot(slot) || sequenceWindowSlot(slot) || sequenceTrimSlot(slot)
                || sequences != null && sequences.viewNavigation().isSublistSlot(slot);
    }
    private boolean sequenceQuerySlot(Declaration slot) {
        return sequences != null && (slot == sequences.defines().root() || slot == sequences.getFromLast().root());
    }
    private boolean sequenceIndexSearchSlot(Declaration slot) {
        return sequences != null && (slot == sequences.firstIndexWhere().root() || slot == sequences.lastIndexWhere().root());
    }
    private boolean sequenceIndexesWhereSlot(Declaration slot) {
        return sequences != null && slot == sequences.indexesWhere().root();
    }
    private boolean sequenceTrimSlot(Declaration slot) {
        return sequences != null && (slot == sequences.trimLeading().root() || slot == sequences.trimTrailing().root()
                || slot == sequences.trim().root());
    }
    private boolean sequencePredicateSlot(Declaration slot) {
        return sequenceIndexSearchSlot(slot) || sequenceIndexesWhereSlot(slot) || sequenceTrimSlot(slot);
    }
    private boolean sequenceSortSlot(Declaration slot) {
        return sequences != null && slot == sequences.sort().root();
    }
    private boolean sequenceCallbackSlot(Declaration slot) {
        return sequencePredicateSlot(slot) || sequenceSortSlot(slot);
    }
    private boolean emptySequenceCallback(Declaration method) {
        return sequenceCallbackSlot(sequenceSlots.get(method)) && method.getContainer() == sequences.empty().declaration();
    }
    private Tree.Assertion originalFirstAssertion, originalReduceAssertion;
    private org.eclipse.ceylon.model.typechecker.model.Function originalReduce;
    private org.eclipse.ceylon.model.typechecker.model.Function originalReplacement;
    private Declaration originalMap;
    private Declaration originalCoalesced;
    private final Set<Declaration> elementAccessRoots=Collections.newSetFromMap(new IdentityHashMap<>());
    private static final OptionalValue OPEN_STREAM_OPTIONAL=new OptionalValue(Kind.ERASED);
    private final Map<ClassOrInterface, List<Tree.Declaration>> streamBodies=new IdentityHashMap<>();
    private final Set<Tree.Declaration> streamMetadata=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Kind,NextResult> nextResults=new HashMap<>();
    private final Map<Reference,OptionalReference> optionalReferences=new HashMap<>();
    private TypeParameter projectionVariable;
    private boolean replacingNullElements;
    private boolean streamProtocol(Declaration declaration) { return declaration==originalIterator || declaration==originalIterable; }
    private boolean streamMember(Declaration declaration) { return declaration.getContainer() instanceof ClassOrInterface c && streamProtocol(c); }
    private boolean streamDispatch(Declaration declaration) { return members.contains(declaration) && streamMember(root(declaration)); }
    private boolean elementAccess(Declaration declaration) {
        return members.contains(declaration) && elementAccessRoots.contains(root(declaration));
    }
    private boolean coalesced(Declaration declaration) {
        return originalCoalesced!=null && members.contains(declaration) && root(declaration)==originalCoalesced;
    }
    private boolean reduction(Declaration declaration) {
        return originalReduce!=null && members.contains(declaration) && root(declaration)==originalReduce;
    }
    private boolean sequenceMethod(Declaration declaration) {
        return sequenceSlot != null && members.contains(declaration) && root(declaration) == sequenceSlot;
    }
    private boolean selectionMethod(Declaration declaration) {
        return inheritedSelect != null && members.contains(declaration)
                && root(declaration) == inheritedSelect.method().getDeclarationModel();
    }
    private boolean replacement(Declaration declaration) {
        return originalReplacement!=null && members.contains(declaration) && root(declaration)==originalReplacement;
    }
    private Kind resultCarrier(Declaration declaration,Kind semantic,Node site) {
        if(reduction(declaration) && declaration!=originalReduce)
            return scalar(originalReduce.getType(),site);
        var slot = sequenceSlots.get(declaration);
        if (sequenceLastIndexSlot(slot) || sequenceIndexSearchSlot(slot)) return optionalPrimitive(Kind.INTEGER);
        if (sequenceIndexesWhereSlot(slot)) return references.get(originalIterable);
        if (iterableSliceSlot(slot)) return references.get(originalIterable);
        return elementAccess(declaration) ? OPEN_STREAM_OPTIONAL : semantic;
    }
    private boolean iterableSliceSlot(Declaration slot) {
        return slot != null && iterableSlices.stream().anyMatch(slice -> slice.root() == slot);
    }
    /** The bounded opaque method capability, independent of its source name. */
    private boolean genericMember(org.eclipse.ceylon.model.typechecker.model.Function f) {
        return f.getContainer() instanceof ClassOrInterface c && f.isShared()
            && f.getTypeParameters().size()==1 && f.getParameterLists().size()==1
            && (c.getTypeParameters().isEmpty() || c==originalIterable || sequenceOwner(c) || ordinaryGenericOwnerMember(f));
    }
    private boolean ordinaryGenericOwnerMember(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!(method.getContainer() instanceof ClassOrInterface owner) || !sourceOwners.contains(owner)
                || !members.contains(method)) return false;
        var slot = root(method);
        return ordinarySourceSlot(slot) && (!owner.getTypeParameters().isEmpty()
                || !((ClassOrInterface)slot.getContainer()).getTypeParameters().isEmpty());
    }
    private void memberPosition(Type type,org.eclipse.ceylon.model.typechecker.model.TypeParameter variable,Node site) {
        if(type.resolveAliases().getDeclaration()==variable)return;
        element(type,site);
    }
    private boolean projectionResult(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if(originalIterable==null || !genericMember(f) || ordinaryGenericOwnerMember(f))return false;
        var result=f.getType().resolveAliases();
        if(result.getDeclaration()!=originalIterable || !result.getVarianceOverrides().isEmpty())return false;
        var arguments=result.getTypeArgumentList();
        if(arguments.size()!=2 || arguments.getFirst().getDeclaration()!=f.getTypeParameters().getFirst())return false;
        if(f.getContainer()==originalIterable)
            return arguments.getLast().getDeclaration()==originalIterable.getTypeParameters().getLast();
        return arguments.getLast().isExactly(unit.getNullType())
            || nonemptyStream(result) && members.contains(f) && root(f)==originalMap;
    }
    private void memberContract(org.eclipse.ceylon.model.typechecker.model.Function f,Node site) {
        if(!genericMember(f))reject(site,"Generic members require one opaque parameter on an admitted owner");
        var t=f.getTypeParameters().getFirst();
        var projection=projectionResult(f);
        if(t.isDefaulted() || t.isCovariant() || t.isContravariant() || t.isTypeConstructor())
            reject(site,"Generic members require one invariant implicit-bound parameter");
        if (sequences != null && f.getContainer() == sequences.empty().declaration() && sequenceSlots.containsKey(f)) return;
        if(replacement(f)) {
            if(t.getSatisfiedTypes().size()!=1 || !t.getSatisfiedTypes().getFirst().isExactly(unit.getObjectType()))
                reject(site,"Stream replacement requires the exact Object bound");
            return;
        }
        if(t.isConstrained())reject(site,"Generic members require one invariant implicit-bound parameter");
        // The pinned root is verified before selection. Source actuals must
        // pass the ordinary exact refinement check after owner substitution.
        if(reduction(f))return;
        if(f.getType().getDeclaration()!=t && !projection)
            reject(site,"Generic members require the exact method-parameter result or Iterable projection");
        boolean genericOwner = ordinaryGenericOwnerMember(f);
        var parameters=f.getFirstParameterList().getParameters();
        if(projection && parameters.size()!=1)reject(site,"Generic stream projections require one unary callback");
        for(var p:parameters) {
            if(p.isDefaulted() || p.isSequenced())reject(site,"Generic member inputs must be required");
            var type=parameterType(p).resolveAliases();
            if (genericOwner) {
                var input = type.getDeclaration();
                if (input != t && !(input instanceof TypeParameter parameter && parameter.getContainer() == f.getContainer())
                        && !sourceReferenceCarrier(scalar(type, site)))
                    reject(site, "Generic source owners require reference or declared type-parameter inputs");
            } else if(type.getDeclaration()==unit.getCallableDeclaration()) {
                if(p.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback
                    && (callback.isDeclaredVoid() || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size()!=1))
                    reject(site,"Generic member callbacks must be non-generic and non-void");
                var inputs=unit.getCallableArgumentTypes(type);
                if(unit.isCallableVariadic(type) || unit.getCallableRequiredParamCount(type)!=inputs.size()
                    || inputs.isEmpty() || inputs.size()>2 || unit.getTupleMaximumLength(unit.getCallableTuple(type))!=inputs.size())
                    reject(site,"Generic member callbacks require one or two required values");
                if(projection) {
                    if(inputs.size()!=1 || unit.getCallableReturnType(type).resolveAliases().getDeclaration()!=t)
                        reject(site,"Generic stream projections require a unary callback returning the method parameter");
                    element(inputs.getFirst(),site);
                } else {
                    memberPosition(unit.getCallableReturnType(type),t,site);
                    for(var input:inputs)memberPosition(input,t,site);
                }
            } else {
                if(projection)reject(site,"Generic stream projections require one unary callback");
                memberPosition(type,t,site);
            }
        }
    }
    private void memberActuals(org.eclipse.ceylon.model.typechecker.model.Function f,List<Type> actuals,Node site) {
        memberContract(f,site);
        if(actuals.size()!=1)reject(site,"Generic member application requires one closed argument");
        var actual=actuals.getFirst();
        // The unchanged replacement body instantiates its own Iterable.map
        // with the verified symbolic output of the replacement callback.
        if(owner==originalIterable && libraryUnits.contains(current)
                && f==originalMap
                && actual.isUnion() && replacementElement(actual,site)!=null) return;
        if (ordinaryGenericOwnerMember(f)) {
            if (!sourceReferenceCarrier(scalar(actual, site)))
                reject(site, "Generic source owners require closed source reference method arguments");
        } else element(actual,site);
        if(open(closed(actual,site)) || actual.getDeclaration() instanceof TypeParameter)
            reject(site,"Generic member applications must be fully closed");
    }
    private boolean voidParameter(Tree.Parameter parameter, org.eclipse.ceylon.model.typechecker.model.Function owner) {
        return parameter.getParameterModel().getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid()
            && owner.getTypeParameters().isEmpty() && owner.getParameterLists().size()==1;
    }
    private boolean tupleWidening(Kind source, Kind target) {
        return source == FIXED_TUPLE && (target.equals(SEQUENTIAL)
                || originalIterable != null && target.equals(references.get(originalIterable)));
    }
    private Expr convertResult(Expr value,Kind target,Node site) {
        return target == OBJECT || floatStreams != null && publicFloatStreamKind(target)
                || value.type() instanceof Callable from && target instanceof Callable to && rangedPrefix(from, to)
                || emptyRepresentationChange(value.type(), target) || tupleWidening(value.type(), target)
                || linkedFloatIndexed && floatListTransport(value.type(), target)
                || widensFloatAbsence(value.type(), target)
                || target instanceof NextResult || target instanceof OptionalValue || target instanceof OptionalReference || target instanceof UnionValue
                || target instanceof ReductionValue || target instanceof DefaultedElement || target.equals(RANGE_OR_EMPTY)
                || value.type() == Kind.CHARACTER && target instanceof Reference
            ? boundary(value,target,site):value;
    }
    private Expr convertMemberResult(Expr value,Kind target,Declaration member,Node site) {
        var converted=convertResult(value,target,site);
        var physical=resultCarrier(member,target,site);
        return physical.equals(target) ? converted : boundary(converted,physical,site);
    }
    private NextResult nextResult(Kind element) { return nextResults.computeIfAbsent(element,NextResult::new); }
    private Kind element(Type type,Node n) {
        var t=type.resolveAliases();
        if (sequenceElement(t.getDeclaration())) return Kind.ERASED;
        if(t.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p
            && streamProtocol((Declaration)p.getContainer())) return Kind.ERASED;
        var kind=scalar(t,n);
        if (kind.equals(OPTIONAL_FIXED_TUPLE))
            reject(n, "Optional fixed Tuple values require direct typed helpers or immutable locals");
        if(kind instanceof OptionalValue optional && optional.present()!=Kind.ERASED
                || kind instanceof UnionValue || kind instanceof DefaultedElement || kind==Kind.NULL) return kind;
        if((owner==originalIterable && libraryUnits.contains(current) || selectedSequenceBody()) && openStreamPresent(t)) return kind;
        if(kind==Kind.STRING || kind==Kind.NULLABLE_STRING || kind==Kind.BOOLEAN && t.isExactly(unit.getBooleanType())
                || numeric(kind) || kind==Kind.CHARACTER || kind instanceof OptionalReference) return kind;
        if(kind instanceof Reference r && referenceModels.get(r) instanceof org.eclipse.ceylon.model.typechecker.model.Class c
            && !c.isAbstract() && !c.isAnonymous() && c.getTypeParameters().isEmpty() && !t.isSubtypeOf(((ClassOrInterface)unit.getLanguageModuleDeclaration("Finished")).getType())) return kind;
        reject(n,"Stream elements require an exact admitted scalar or concrete source reference");throw new AssertionError();
    }
    private Kind streamElement(Type type, Node site) {
        if (hasEntryOwner(type)) return entryKind(type.resolveAliases(), site);
        return streamPairPositions(type, unit) == null ? element(type, site) : FIXED_TUPLE;
    }
    private void exactStreams(Tree.Term expression,Type expected,Node n) {
        exactStreams(expression,expected,n,false);
    }
    private void exactStreams(Tree.Term expression,Type expected,Node n,boolean nonemptyOnly) {
        var sourceType = expression.getTypeModel();
        if (sourceType == null || expected == null) return;
        if (linkedEntryTuple && (EntryTupleMetamodelProduct.entry(expected, unit)
                || EntryTupleMetamodelProduct.pair(expected, unit)) && sourceType.isSubtypeOf(expected)) return;
        if (hasEntryOwner(sourceType) || hasEntryOwner(expected)) {
            if (!sameEntryType(sourceType, expected))
                reject(n, "Entry transport requires exactly matching checked types");
            return;
        }
        var actual=specializedType(expression.getTypeModel()).resolveAliases();
        expected=specializedType(expected).resolveAliases();
        if ((linkedFloatIndexed && LinkedFloatIndex.receiver(actual, unit) || linkedFloatArray && LinkedFloatArray.exact(actual, unit))
                && LinkedIterable.FLOAT.equals(linkedIterable.carrier(expected))
                && actual.isSubtypeOf(expected)) return;
        if (linkedIterable != null && linkedIterable.carrier(expected) != null
                && (linkedIterable.carrier(actual) != null || linkedIterable.sourceProducer(actual) != null)
                && actual.isSubtypeOf(expected) && (sourceLibrary || applicationIterableView(expression)
                        || floatStreams != null && floatStreams.iterable(expression, linkedIterable) != null)) return;
        if (floatStreams != null && LinkedIterable.floatTransport(linkedIterable.carrier(expected))
                && actual.isSubtypeOf(expected) && (actual.isExactly(unit.getEmptyType())
                        || LinkedSingleton.Numeric.FLOAT.singleton.equals(linkedTupleType(actual)))) return;
        if (applicationIterable != null && linkedIterable.carrier(expected) != null
                && LinkedSingleton.singleton(linkedTupleReceiver(expression)) && actual.isSubtypeOf(expected)) return;
        var linkedSource = usesLinkedEmptySlots() ? linkedTupleReceiver(expression) : null;
        var transport = LinkedSingleton.numericSingleton(linkedSource);
        if (transport == null) transport = LinkedSingleton.numericCursor(linkedSource);
        if (transport != null) {
            if (!linkedSource.equals(linkedTupleType(expected)))
                reject(n, "Public " + transport.logical + " transport requires the exact checked Singleton<"
                        + transport.logical + "> or Iterator<" + transport.logical + "> view");
            return;
        }
        if (publicIntegerSequence(linkedSource) || linkedOptionalSingleton && publicIntegerCursor(linkedSource)) {
            var linkedTarget = linkedTupleType(expected);
            if (!(publicIntegerSequence(linkedTarget) || linkedOptionalSingleton && publicIntegerCursor(linkedTarget))
                    || !actual.isSubtypeOf(expected))
                reject(n, "Public sequence transport requires a supported checked view");
            return;
        }
        // A checked public Empty can keep its reference in the selected Integer view.
        if (usesLinkedEmptySlots() && (linkedEmptyOrSingleton && LinkedEmptyOrSingleton.view(expected)
                    || linkedOptionalSingleton && LinkedSingleton.OPTIONAL_SEQUENTIAL.equals(linkedTupleType(expected)))
                && widensPublicSequence(LinkedEmptySequence.carrier(actual), linkedTupleType(expected))
                && linkedEmptyReceiver(expression) && actual.isSubtypeOf(expected)) return;
        var optionalSource = optionalTuplePresent(actual, unit);
        var optionalTarget = optionalTuplePresent(expected, unit);
        if (linkedTypeParameterMaps && optionalTarget != null
                && EntryTupleMetamodelProduct.PAIR_TYPE.equals(LinkedTypeParameterMaps.mapItem(optionalTarget,unit))) {
            if (!actual.isSubtypeOf(expected)) reject(n,"Registered type argument tuple requires its checked positions");
            return;
        }
        if (optionalSource != null || optionalTarget != null) {
            if (!optionalFixedPair(optionalTarget, unit))
                reject(n, "Optional fixed Tuple transport requires [String,Integer]? or [Integer,Integer?]?");
            // The nullable reference carrier is shared by both pairs. Its Java
            // type cannot prove the checked positions across the boundary.
            if (!actual.isExactly(expected) && !actual.isExactly(optionalTarget)
                    && (actual.isNothing() || !actual.isSubtypeOf(unit.getNullType())))
                reject(n, "Optional fixed Tuple transport requires exactly matching checked positional types");
            return;
        }
        if (originalIterator == null) return;
        if (hasTupleOwner(actual, expression.getUnit())) {
            var projected = projectedStreamPair(actual, unit);
            var target = projectedStreamPair(expected, unit);
            if (projected != null || target != null) {
                if (projected == null || target == null
                        || !sameProjectedStream(projected.getFirst(), target.getFirst())
                        || !sameProjectedStream(projected.getLast(), target.getLast()))
                    reject(n, "Projected-stream Tuple transport requires exact positional elements and absence");
                return;
            }
            if (tupleTransport(expected, expression.getUnit()) && actual.isSubtypeOf(expected)) {
                if (hasTupleOwner(expected, expression.getUnit())) checkTupleTransport(actual, expected, n);
                return;
            }
            reject(n, "Fixed Tuple transport requires a checked fixed shape or a supported collection type");
        }
        if(actual.isExactly(expected)) return;
        if (canonicalEmptyChain(expression) && expected.getDeclaration() == originalIterable
                && boundedChainApplication(expected) && expected.getTypeArgumentList().getLast().isExactly(unit.getNullType()))
            return;
        if (integerRangeOrEmpty && provenExpandedRange(expression)) {
            if (integerRangeCarrier(expected)) return;
            reject(n, "An integer Range requires exact Range<Integer> or Range<Integer>|[] transport");
        }
        if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(expected)
                && (integerSpan.integerRange(actual) || actual.isSubtypeOf(unit.getEmptyType()))) return;
        if (integerSpan != null && integerRangeCarrier(actual))
            reject(n, "An integer Range requires exact Range<Integer> or Range<Integer>|[] transport");
        var sequenceFrom = sequenceShape(actual);
        var sequenceTo = sequenceShape(expected);
        if (sequenceFrom != null && sequenceTo != null) {
            if (sameSequenceElement(sequenceFrom.element(), sequenceTo.element())
                    || sequenceFrom.element().isNothing() && sequenceTo.absence() == StreamAbsence.MAY_BE_EMPTY)
                return;
            reject(n, "Sequence transport requires exactly matching element types");
        }
        var term=ungroup(expression);
        for(var protocol:List.of(originalIterator,originalIterable)) {
            var to=expected.getSupertype(protocol);
            if(to!=null) {
                var from=actual.getSupertype(protocol);
                if(nonemptyOnly && (protocol!=originalIterable || !nonemptyStream(from) && !nonemptyStream(to))) continue;
                if(from!=null && from.isExactly(to)) continue;
                // Inference may replace the singleton null type with Null in an Iterable result.
                if (protocol == originalIterable && from != null && from.getVarianceOverrides().isEmpty()
                        && to.getVarianceOverrides().isEmpty()
                        && from.getTypeArgumentList().getLast().isExactly(to.getTypeArgumentList().getLast())
                        && sameSequenceElement(from.getTypeArgumentList().getFirst(), to.getTypeArgumentList().getFirst())) continue;
                if (sequences != null && from != null && from.getTypeArgumentList().getFirst().isNothing()) {
                    if (protocol == originalIterator || sequenceFrom != null
                            && to.getTypeArgumentList().getLast().isExactly(unit.getNullType())) continue;
                }
                if (protocol == originalIterable && sequenceFrom != null && from != null
                        && expected.getDeclaration() == originalIterable && from.getVarianceOverrides().isEmpty()
                        && to.getVarianceOverrides().isEmpty()
                        && (to.getTypeArgumentList().getLast().isExactly(unit.getNullType())
                            || nonemptyStream(to) && sequenceFrom.absence() == StreamAbsence.NONEMPTY)
                        && sameSequenceElement(sequenceFrom.element(), to.getTypeArgumentList().getFirst())) continue;
                if(protocol==originalIterable && from!=null && from.getVarianceOverrides().isEmpty()
                        && to.getVarianceOverrides().isEmpty() && nonemptyStream(from)) {
                    var sourceElement=from.getTypeArgumentList().getFirst();
                    var targetElement=to.getTypeArgumentList().getFirst();
                    boolean wider=to.getTypeArgumentList().getLast().isExactly(unit.getNullType());
                    if (wider && (sourceElement.isExactly(targetElement)
                            || hasEntryOwner(sourceElement) && sameEntryType(sourceElement, targetElement))) continue;
                    if((wider || nonemptyStream(to)) && term instanceof Tree.SequenceEnumeration literal
                            && isListed(literal) && expected.getDeclaration()==originalIterable
                            && normalizedStreamElement(sourceElement).isExactly(normalizedStreamElement(targetElement))) continue;
                }
                reject(n,"Stream transport requires exactly matching element and producer applications");
            }
        }
        exactNestedStreamArguments(actual,expected,n);
    }
    private void exactNestedStreamArguments(Type left,Type right,Node n) {
        var declaration=right.getDeclaration();
        if(!references.containsKey(declaration) || streamProtocol(declaration) || declaration.getTypeParameters().isEmpty()) return;
        var applied=left.getSupertype(declaration);
        if(applied==null) return;
        for(var parameter:declaration.getTypeParameters()) {
            var from=applied.getTypeArguments().get(parameter);
            var to=right.getTypeArguments().get(parameter);
            if(from!=null && to!=null) exactNestedStreams(from.resolveAliases(),to.resolveAliases(),n);
        }
    }
    private void exactNestedStreams(Type left,Type right,Node n) {
        if(left.isExactly(right)) return;
        var from=left.getSupertype(originalIterable);
        var to=right.getSupertype(originalIterable);
        if(from!=null && to!=null && (nonemptyStream(from) || nonemptyStream(to)) && !from.isExactly(to))
            reject(n,"Nested stream transport requires exactly matching producer applications");
        exactNestedStreamArguments(left,right,n);
        // Contravariant positions can view the expected argument as a supertype of the actual argument.
        if(left.getDeclaration()!=right.getDeclaration()) exactNestedStreamArguments(right,left,n);
    }
    private boolean nonemptyStream(Type application) {
        return application!=null && application.getTypeArgumentList().getLast().isNothing();
    }
    private void streamApplication(Type type,Node n) {
        var t=type.resolveAliases();var args=t.getTypeArgumentList();
        if(!t.getVarianceOverrides().isEmpty() || args.size()!=(t.getDeclaration()==originalIterable?2:1)) reject(n,"Stream applications require exact unprojected arguments");
        if (!(sequences != null && t.getDeclaration() == originalIterator && args.getFirst().isNothing())
                && (t.getDeclaration()!=originalIterable || projectionVariable==null || args.getFirst().resolveAliases().getDeclaration()!=projectionVariable))
            streamElement(args.getFirst(),n);
        if(t.getDeclaration()==originalIterable && !nonemptyStream(t) && !args.getLast().isExactly(unit.getNullType())
                && !((owner==originalIterable || n instanceof Tree.QualifiedMemberExpression member
                        && member.getPrimary() instanceof Tree.Outer outer && streamSliceOuter.containsKey(outer))
                    && args.getLast().getDeclaration()==originalIterable.getTypeParameters().getLast()))
            reject(n,"Executable Iterable requires Absent=Null or Nothing");
    }
    private void selectStreams(TypecheckResult checked,List<CheckedUnit> units) {
        var candidates=checked.executableStreamUnits();if(candidates.isEmpty())return;
        originalIterator=candidates.getFirst().declaration();originalIterable=candidates.getLast().declaration();
        boolean[] demand={false,false};
        var pairStreams = new ArrayList<Tree.Term>();
        var entryStreams = new ArrayList<Tree.Term>();
        var entryPairReads = new ArrayList<Tree.Term>();
        var projectedPairs = new ArrayList<Tree.Term>();
        var projectedFixedPairs = new ArrayList<Tree.Term>();
        var singletons = new ArrayList<Tree.Term>();
        var rangeCandidate = checked.executableSpan();
        var savedRanges = new ArrayList<Tree.Term>();
        var blockedTupleTerminals = new SequenceViewUses.BlockedTupleTerminals();
        var arrayCandidate = checked.executableArray();
        var sequenceCandidate = checked.executableSequences();
        if (linkedCompleteFloat && !sourceLibrary && linkedIterable != null) {
            floatAbsence = new LinkedFloatAbsence(checked.units());
            floatStreams = new LinkedFloatStreams(checked.units(), linkedIterable, floatAbsence);
        }
        if (linkedFloatArray) selectLinkedFloatInputs(checked.units());
        if (!sourceLibrary && sequenceCandidate != null) {
            registerIntegerVariadicFunctions(checked.units());
            if (!integerVariadicFunctions.isEmpty()) sequences = sequenceCandidate;
        }
        var listGet = sequenceCandidate == null ? null : sequenceCandidate.listGet().getDeclarationModel();
        inheritedSequence = candidates.getLast().sequence();
        inheritedSelect = candidates.getLast().select();
        inheritedCollect = candidates.getLast().collect();
        iterableSlices = candidates.getLast().slices();
        inheritedChain = candidates.getLast().chain();
        inheritedPaired = candidates.getLast().paired();
        inheritedIndexed = candidates.getLast().indexed();
        indexedOwners = sequenceCandidate == null ? null : sequenceCandidate.indexed();
        if (linkedSingleton && !sourceLibrary) selectPrivateSingletons(checked.units());
        if (linkedIterable != null && !sourceLibrary)
            applicationIterable = new LinkedIterableApplication(checked, linkedIterable,
                    operand -> LinkedSingleton.singleton(LinkedSingleton.carrier(operand.getTypeModel(), true))
                            && !privateSingletonSite(ungroup(operand)));
        emptyPaired = sequenceCandidate == null ? null : sequenceCandidate.emptyPaired();
        if (sequenceCandidate != null)
            emptyChain = sequenceCandidate.empty().declaration().getDirectMember("chain", null, false);
        if (sequenceCandidate != null) {
            collectRoot = inheritedCollect.method().getDeclarationModel();
            if (collectRoot != sequenceCandidate.collect().root())
                throw new IllegalStateException("Verified collect bodies use different checked roots");
        }
        var select = inheritedSelect.method().getDeclarationModel();
        if (sequenceCandidate != null) {
            indexSequenceSlots(sequenceCandidate);
            leadingMembers = sequenceCandidate.leading().declarations();
            tupleConversionMembers = sequenceCandidate.tupleConversion().declarations();
        }
        Set<Declaration> optional=Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Declaration> selected=Collections.newSetFromMap(new IdentityHashMap<>());
        var size=originalIterable.getDirectMember("size",null,false);
        var count=originalIterable.getDirectMember("count",null,false);
        optional.add(size);
        optional.add(count);
        optional.add(sequenceSlot);
        optional.add(listGet);
        optional.add(select);
        optional.add(inheritedChain.root());
        optional.add(inheritedPaired.root());
        optional.add(inheritedIndexed.root());
        iterableSlices.forEach(slice -> optional.add(slice.root()));
        if (sequenceCandidate != null) {
            optional.add(collectRoot);
            optional.add(sequenceCandidate.reversal().slot());
            optional.add(sequenceCandidate.split().root());
            optional.add(sequenceCandidate.tails().rest());
            optional.add(sequenceCandidate.tails().exceptLast());
            sequenceCandidate.viewNavigation().sublists().forEach(sublist -> optional.add(sublist.root()));
            sequenceCandidate.slices().forEach(slice -> optional.add(slice.root()));
            sequenceCandidate.windows().forEach(window -> optional.add(window.root()));
            sequenceCandidate.indexSearches().forEach(search -> optional.add(search.root()));
            optional.add(sequenceCandidate.indexesWhere().root());
            sequenceCandidate.trims().forEach(trim -> optional.add(trim.root()));
            optional.add(sequenceCandidate.sort().root());
            optional.add(sequenceCandidate.lastIndex().root());
            optional.add(sequenceCandidate.defines().root());
            elementAccessRoots.add(sequenceCandidate.getFromLast().root());
        }
        originalMap=originalIterable.getDirectMember("map",null,false);
        optional.add(originalMap);
        for(var name:List.of("fold","filter","longerThan","shorterThan"))
            optional.add(originalIterable.getDirectMember(name,null,false));
        originalReduce=(org.eclipse.ceylon.model.typechecker.model.Function)originalIterable.getDirectMember("reduce",null,false);
        optional.add(originalReduce);
        originalReplacement=(org.eclipse.ceylon.model.typechecker.model.Function)originalIterable.getDirectMember("defaultNullElements",null,false);
        optional.add(originalReplacement);
        originalCoalesced=originalIterable.getDirectMember("coalesced",null,false);
        optional.add(originalCoalesced);
        for(var name:VerifiedStreamUnit.ELEMENT_ACCESS)
            elementAccessRoots.add(originalIterable.getDirectMember(name,null,false));
        optional.addAll(elementAccessRoots);
        originalFirstAssertion=candidates.getLast().firstAssertion();
        originalReduceAssertion=candidates.getLast().reduceAssertion();
        for(var u:List.copyOf(units)) visitDemand(u, new Visitor(){
            private final Set<Tree.Term> directRanges = Collections.newSetFromMap(new IdentityHashMap<>());
            private final Set<Tree.SequenceType> pairStreamLengths = Collections.newSetFromMap(new IdentityHashMap<>());
            @Override public void visit(Tree.AnnotationList n) {}
            @Override public void visit(Tree.InvocationExpression call) {
                if (summaryCalls != null && !sourceLibrary && LinkedSummary.summarize(call)
                        && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                        && member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                        && receiver.getDeclaration().isParameter()) {
                    var source = receiver.getTypeModel().resolveAliases();
                    if (source.getDeclaration() == receiver.getUnit().getIterableDeclaration())
                        summaryParameters.add(receiver.getDeclaration());
                    if (LinkedSummary.integerArray(source, receiver.getUnit()))
                        summaryArrayParameters.add(receiver.getDeclaration());
                }
                if (keyViews != null && !sourceLibrary && LinkedKeyViews.factory(call)) {
                    var model = (org.eclipse.ceylon.model.typechecker.model.Function)
                            ((Tree.BaseMemberExpression) call.getPrimary()).getDeclaration();
                    var arguments = CheckedArguments.written(call, model);
                    var first = arguments == null ? null : arguments.get(model.getFirstParameterList().getParameters().getFirst());
                    if (first != null && ungroup(first) instanceof Tree.BaseMemberExpression input && input.getDeclaration().isParameter()) {
                        var type = input.getTypeModel().resolveAliases();
                        if (type.getDeclaration() == input.getUnit().getIterableDeclaration()) summaryParameters.add(input.getDeclaration());
                        if (LinkedSummary.integerArray(type, input.getUnit())) summaryArrayParameters.add(input.getDeclaration());
                    }
                }
                if (keyViews != null && !libraryUnits.contains(u) && (LinkedKeyViews.factory(call) || LinkedKeyViews.publicIdentity(call))
                        || summaryCalls != null && !libraryUnits.contains(u) && LinkedSummary.integerArraySize(call) != null
                        || linkedFloatArray && !libraryUnits.contains(u) && LinkedFloatArray.constructor(call) != null) {
                    if (call.getPositionalArgumentList() != null) call.getPositionalArgumentList().visit(this);
                    if (call.getNamedArgumentList() != null) call.getNamedArgumentList().visit(this);
                } else super.visit(call);
            }
            @Override public void visitAny(Node n) {
                if (summaryCalls != null && sourceLibrary && n instanceof Tree.Term term && term.getTypeModel() != null
                        && LinkedSummary.integerArray(term.getTypeModel(), n.getUnit())) {
                    super.visitAny(n);
                    return;
                }
                if (linkedModulesGetter != null && !libraryUnits.contains(u)) {
                    var type = n instanceof Tree.Term term ? term.getTypeModel()
                            : n instanceof Tree.Type syntax ? syntax.getTypeModel() : null;
                    if (n instanceof Tree.QualifiedMemberExpression access && LinkedDeclarationContainers.member(access) != null
                            || type != null && LinkedDeclarationContainers.sequenceElement(type, n.getUnit()) != null
                            || linkedTypeParameterMaps && (n instanceof Tree.QualifiedMemberExpression access
                                  && registeredTypeMember(access) != null || LinkedTypeParameterMaps.sequenceElement(type, n.getUnit()) != null)
                            || linkedMapItems && LinkedMapItems.sequenceElement(type, n.getUnit()) != null) {
                        super.visitAny(n);
                        return;
                    }
                }
                if (keyViews != null && n instanceof Tree.QualifiedMemberExpression access && LinkedKeyViews.member(access) != null) {
                    super.visitAny(n);
                    return;
                }
                if (linkedInternalMap && n instanceof Tree.QualifiedMemberExpression member
                        && LinkedMapRuntime.slot(member, linkedTypeParameterMaps) != null) {
                    super.visitAny(n);
                    return;
                }
                if (!libraryUnits.contains(u)
                        && (floatStreams != null && n instanceof Tree.Declaration declaration
                                && floatStreams.result(declaration.getDeclarationModel()) != null
                            || linkedFloatArray && (n instanceof Tree.Term term && (LinkedFloatArray.exact(term.getTypeModel(), term.getUnit())
                                    || linkedFloatInputs.contains(ungroup(term)))
                                || n instanceof Tree.QualifiedMemberExpression access && LinkedFloatArray.slot(access) != null
                                || n instanceof Tree.QualifiedMemberExpression access
                                    && access.getDeclaration() != null
                                    && access.getDeclaration() == access.getUnit().getArrayDeclaration().getDirectMember("ofSize", null, false))
                            || n instanceof Tree.QualifiedMemberExpression member && (LinkedFloatIndex.slot(member) != null
                                    || floatStreamIterator(member) || sourceFloatNext(member))
                            || linkedFloatIndexed && n instanceof Tree.Declaration declaration
                                && LinkedFloatIndex.refinementOwner(declaration.getDeclarationModel()) != null)) {
                    super.visitAny(n);
                    return;
                }
                if (linkedEmptySequence && !libraryUnits.contains(u)) {
                    boolean privateMember = !sourceLibrary && n instanceof Tree.QualifiedMemberExpression member
                            && demandsPrivateEmptyMember(member);
                    if (privateMember) sequences = sequenceCandidate;
                    else if (n instanceof Tree.Term term && linkedSequenceCarrier(term.getTypeModel()) != null
                            || n instanceof Tree.StaticMemberOrTypeExpression reference && linkedIterable != null
                                    && (linkedIterable.slot(reference, linkedIterable.map)
                                            || linkedIterable.slot(reference, linkedIterable.iterator)
                                            || sourceLibrary && linkedIterable.collectDefault
                                                    && reference.getDeclaration() == linkedIterable.collect)
                                    && (sourceLibrary || reference instanceof Tree.QualifiedMemberExpression member
                                            && applicationIterableView(member.getPrimary()))
                            || n instanceof Tree.QualifiedMemberExpression member && (LinkedEmptySequence.slot(member) != null
                                    || sourceLibrary && (linkedSequenceSlot(member) != null
                                            || LinkedArraySequenceSlices.slot(member) || LinkedArraySequenceSlices.spanSlot(member)
                                            || linkedArraySequenceSlices.reversal(member))
                                    || linkedSingletonMap && LinkedSingleton.map(member)
                                        && LinkedSingleton.singleton(linkedTupleType(member.getPrimary().getTypeModel())))) {
                        super.visitAny(n);
                        return;
                    }
                }
                if (n instanceof Tree.Term term && !libraryUnits.contains(u)) {
                    if (pairStreamType(term.getTypeModel(), n.getUnit())) pairStreams.add(term);
                    if (entryStreamType(term.getTypeModel())) entryStreams.add(term);
                    var projected = projectedStreamPair(term.getTypeModel(), n.getUnit());
                    if (projected != null) {
                        var roots = fixedPairProjection(projected, n.getUnit()) ? projectedFixedPairs : projectedPairs;
                        roots.add(term);
                    }
                    if (term instanceof Tree.InvocationExpression call
                            && call.getPrimary() instanceof Tree.BaseTypeExpression constructor
                            && singletonOwner(constructor.getDeclaration()) && !publicSingletonConstructor(call)) {
                        var payload = singletonPayload(term.getTypeModel(), n.getUnit());
                        if (payload != null) {
                            singletons.add(term);
                            singletonPayloads.add(payload);
                            demand[1] = true;
                        }
                    }
                    if (term instanceof Tree.InvocationExpression call && hasPackedVariadicTail(call))
                        fixedTuples = true;
                }
                if (n instanceof Tree.QualifiedMemberExpression member) {
                    var join = sequenceJoinSlot(sequenceCandidate, member.getDeclaration());
                    if (join != null) {
                        sequenceJoins.add(join);
                        sequences = sequenceCandidate;
                        demand[1] = true;
                    }
                }
                if (n instanceof Tree.QualifiedMemberExpression member && chainMethod(member.getDeclaration())) {
                    selected.add(inheritedChain.root());
                    demand[1] = true;
                }
                if (n instanceof Tree.QualifiedMemberExpression member && indexedMember(member.getDeclaration())) {
                    var application = indexedApplication(member);
                    if (application != null) {
                        indexedApplications.add(application);
                        selected.add(inheritedIndexed.root());
                        demand[1] = true;
                    } else if (directEmptyIndexed(member)) {
                        sequences = sequenceCandidate;
                        emptyIndexed = true;
                        demand[1] = true;
                    }
                }
                if (n instanceof Tree.QualifiedMemberExpression member && adjacentMember(member.getDeclaration())) {
                    var kind = adjacentPayload(member, n.getUnit());
                    if (kind != null) {
                        adjacentPayloads.add(kind);
                        selected.add(inheritedPaired.root());
                        fixedTuples = true;
                        demand[1] = true;
                        if (emptyPaired != null && member.getDeclaration() == emptyPaired.getDeclarationModel()) pairStreams.add(member);
                    }
                }
                if (n instanceof Tree.QualifiedMemberExpression member && leadingMembers.contains(member.getDeclaration()))
                    sequenceLeading = true;
                if (n instanceof Tree.QualifiedMemberExpression member && tupleConversionMembers.contains(member.getDeclaration())) {
                    sequenceTuple = true;
                    fixedTuples = true;
                }
                var tupleType = n instanceof Tree.Term term ? term.getTypeModel()
                        : n instanceof Tree.Type type ? type.getTypeModel() : null;
                if (linkedTuple && !libraryUnits.contains(u)
                        && (sourceLibrary && publicIntegerSequence(linkedTupleType(tupleType))
                            || n instanceof Tree.InvocationExpression call && (LinkedTuple.constructor(call)
                                || linkedEmptyOrSingleton && LinkedEmptyOrSingleton.call(call)))) {
                    super.visitAny(n);
                    return;
                }
                if (linkedEntryTuple && tupleType != null && !libraryUnits.contains(u)
                        && EntryTupleMetamodelProduct.pair(tupleType, n.getUnit())) {
                    super.visitAny(n);
                    return;
                }
                if (hasTupleOwner(tupleType, n.getUnit())) {
                    if (originalEntry != null && n instanceof Tree.QualifiedMemberExpression member
                            && member.getDeclaration() == originalEntry.pair().getDeclarationModel())
                        entryPairReads.add(member);
                    fixedTuples = true;
                    if (n.getUnit().isTupleLengthUnbounded(tupleType)) openTupleInputs = true;
                } else if (optionalFixedPair(optionalTuplePresent(tupleType, n.getUnit()), n.getUnit())) {
                    fixedTuples = true;
                }
                if (n instanceof Tree.QualifiedMemberExpression member && hasTupleOwner(member.getPrimary().getTypeModel(), n.getUnit())) {
                    var span = nativeTupleSlice(sequenceCandidate, member.getDeclaration());
                    if (span != null) demandTupleSlice(span, member.getPrimary());
                    if (sequenceCandidate != null && member.getDeclaration() == sequenceCandidate.reversal().sequenceReverse()) {
                        tupleReversal = true;
                        selected.add(sequenceCandidate.reversal().slot());
                    }
                    if (sequenceCandidate != null && sequenceSlots.get(member.getDeclaration()) == sequenceCandidate.split().root())
                        selected.add(sequenceCandidate.split().root());
                    super.visitAny(n);
                    return;
                }
                if (rangeCandidate != null) {
                    if (n instanceof Tree.Term term && rangeCandidate.integerRangeOrEmpty(term.getTypeModel())
                            || n instanceof Tree.Type type && rangeCandidate.integerRangeOrEmpty(type.getTypeModel()))
                        integerRangeOrEmpty = true;
                    if (n instanceof Tree.QualifiedMemberExpression member
                            && (rangeCandidate.integerRange(member.getPrimary().getTypeModel())
                            || rangeCandidate.integerRangeOrEmpty(member.getPrimary().getTypeModel()))) {
                        super.visitAny(n);
                        return;
                    }
                }
                Declaration d=n instanceof Tree.StaticMemberOrTypeExpression m?m.getDeclaration()
                    :n instanceof Tree.AnyMethod || n instanceof Tree.AnyAttribute ? ((Tree.Declaration)n).getDeclarationModel()
                    :n instanceof Tree.SpecifierStatement spec && spec.getRefinement() ? spec.getDeclaration():null;
                if(d!=null) {
                    if (arrayCandidate != null && sequenceCandidate != null && d == arrayCandidate.collect()
                            && n instanceof Tree.QualifiedMemberExpression member
                            && exactArrayReceiver(member, arrayCandidate)) {
                        sequences = sequenceCandidate;
                        array = arrayCandidate;
                        super.visitAny(n);
                        return;
                    }
                    if (sequenceCandidate != null && (d == sequenceCandidate.arraySequenceMethod()
                            || d == sequenceCandidate.emptyObject().syntax().getDeclarationModel()
                            || d == sequenceCandidate.emptyIterator().syntax().getDeclarationModel()
                            || sequenceSlots.containsKey(d))) sequences = sequenceCandidate;
                    if (arrayCandidate != null && (d == arrayCandidate.declaration() || arrayCandidate.ownsMember(d))) {
                        array = arrayCandidate;
                        super.visitAny(n);
                        return;
                    }
                    boolean exactSequenceSlot = sequenceSlot != null && d != sequenceSlot && sequenceSlots.get(d) == sequenceSlot;
                    d = sequenceSlots.getOrDefault(d, d);
                    while(d.isActual() && d.getRefinedDeclaration()!=d && !sequenceSlots.containsValue(d))d=d.getRefinedDeclaration();
                    if (d == sequenceSlot) sequences = sequenceCandidate;
                    if(optional.contains(d) && !exactSequenceSlot) { selected.add(d);demand[1]=true; } }
                super.visitAny(n);
            }
            @Override public void visit(Tree.BaseType n) {
                if (linkedModulesGetter != null && n.getTypeModel() != null
                        && LinkedDeclarationContainers.sequenceElement(n.getTypeModel(), n.getUnit()) != null
                        || linkedTypeParameterMaps && LinkedTypeParameterMaps.sequenceElement(n.getTypeModel(), n.getUnit()) != null
                        || linkedMapItems && LinkedMapItems.sequenceElement(n.getTypeModel(), n.getUnit()) != null) {
                    super.visit(n);
                    return;
                }
                if (linkedArraySequenceSlices != null && linkedArraySequenceSlices.guardType(n)) {
                    super.visit(n);
                    return;
                }
                if (summaryCalls != null && sourceLibrary && n.getTypeModel() != null
                            && LinkedSummary.integerArray(n.getTypeModel(), n.getUnit())
                        || linkedFloatIndexed && LinkedFloatIndex.list(n.getTypeModel(), n.getUnit())
                        || linkedFloatArray && LinkedFloatArray.exact(n.getTypeModel(), n.getUnit())) {
                    super.visit(n);
                    return;
                }
                if (linkedEmptySequence && linkedSequenceCarrier(n.getTypeModel()) != null) {
                    super.visit(n);
                    return;
                }
                if (n.getDeclarationModel() == originalIterator && !publicFloatProtocolType(n)) demand[0] = true;
                if (n.getDeclarationModel() == originalIterable && !publicFloatProtocolType(n)) demand[1] = true;
                var arguments = n.getTypeArgumentList();
                if (arguments != null && !arguments.getTypes().isEmpty() && pairStreamType(n.getTypeModel(), n.getUnit()))
                    admitPairStreamLength(arguments.getTypes().getFirst());
                if(arrayCandidate != null && n.getDeclarationModel() == arrayCandidate.declaration()) array = arrayCandidate;
                if (sequenceCandidate != null && sequenceTypeOwner(sequenceCandidate, n.getDeclarationModel())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.SequenceEnumeration n) {
                if (!linkedFloatInputs.contains(n))
                    demand[1] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.IterableType n) {
                if (!publicFloatProtocolType(n)) demand[1] = true;
                if (n.getElementType() instanceof Tree.SequencedType element && pairStreamType(n.getTypeModel(), n.getUnit()))
                    admitPairStreamLength(element.getType());
                super.visit(n);
            }
            private void admitPairStreamLength(Tree.Type element) {
                while (element instanceof Tree.GroupedType group) element = group.getType();
                if (element instanceof Tree.SequenceType sequence && sequence.getLength() != null
                        && streamPairPositions(sequence.getTypeModel(), sequence.getUnit()) != null)
                    pairStreamLengths.add(sequence);
            }
            @Override public void visit(Tree.SequenceType n) {
                if (linkedModulesGetter != null && LinkedDeclarationContainers.sequenceElement(n.getTypeModel(), n.getUnit()) != null
                        || linkedTypeParameterMaps && LinkedTypeParameterMaps.sequenceElement(n.getTypeModel(), n.getUnit()) != null
                        || linkedMapItems && LinkedMapItems.sequenceElement(n.getTypeModel(), n.getUnit()) != null
                        || linkedEmptySequence && linkedSequenceCarrier(n.getTypeModel()) != null) {
                    super.visit(n);
                    return;
                }
                sequences = sequenceCandidate;
                if (n.getLength() != null && sequencePair(n.getTypeModel(), n.getUnit()) == null
                        && !pairStreamLengths.contains(n))
                    diagnostics.add(diagnostic(u.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                            "Fixed-length Tuple syntax requires an admitted pair stream element or a matching sequence-valued pair"));
                super.visit(n);
            }
            @Override public void visit(Tree.TupleType n) {
                if ((!linkedEmptySequence || linkedSequenceCarrier(n.getTypeModel()) == null)
                        && !hasTupleOwner(n.getTypeModel(), n.getUnit())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.Tuple n) {
                if (!linkedFloatInputs.contains(n) && (!linkedEmptySequence || linkedSequenceCarrier(n.getTypeModel()) == null)
                        && !hasTupleOwner(n.getTypeModel(), n.getUnit())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.IndexExpression n) {
                if (linkedModulesGetter != null && LinkedDeclarationContainers.index(n)
                        || linkedTypeParameterMaps && (LinkedTypeParameterMaps.sequenceIndex(n)
                            || LinkedTypeParameterMaps.map(n.getPrimary().getTypeModel(), n.getUnit()) != null)
                        || linkedMapItems && LinkedMapItems.sequenceIndex(n)
                        || linkedFloatArray && LinkedFloatArray.index(n)) {
                    super.visit(n);
                    return;
                }
                if (linkedEmptySequence && (LinkedEmptySequence.indexed(n) || sourceLibrary && linkedSequenceIndexed(n)) && (sourceLibrary
                        || !LinkedEmptySequence.EMPTY.equals(linkedSequenceCarrier(n.getPrimary().getTypeModel()))
                        || LinkedEmptySequence.literal(n.getPrimary()))) {
                    super.visit(n);
                    return;
                }
                var type = n.getPrimary().getTypeModel();
                var tupleSlice = tupleBracketSlice(n);
                if (tupleSlice != null && hasTupleOwner(type, n.getUnit())) demandTupleSlice(tupleSlice, n.getPrimary());
                if (sequenceShape(type, sequenceCandidate) != null || listType(type, sequenceCandidate)) {
                    var index = n.getElementOrRange();
                    var slice = index instanceof Tree.ElementRange range ? rangeSlice(range, sequenceCandidate) : null;
                    if (index instanceof Tree.Element || slice != null) {
                        sequences = sequenceCandidate;
                        selected.add(slice == null ? listGet : slice.root());
                        demand[1] = true;
                    }
                }
                super.visit(n);
            }
            @Override public void visit(Tree.ImportMemberOrType n) {
                if(n.getDeclarationModel()==originalIterator)demand[0]=true;
                if(n.getDeclarationModel()==originalIterable)demand[1]=true;
                if(!linkedFloatArray && arrayCandidate != null && n.getDeclarationModel() == arrayCandidate.declaration()) array = arrayCandidate;
                if (sequenceCandidate != null && (sequenceTypeOwner(sequenceCandidate, n.getDeclarationModel())
                        || n.getDeclarationModel() == sequenceCandidate.emptyObject().syntax().getDeclarationModel())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.ForStatement n) {
                var iterator = n.getForClause().getForIterator();
                if (iterator instanceof Tree.PatternIterator pattern && pattern.getPattern() instanceof Tree.TuplePattern)
                    fixedTuples = true;
                var expression = iterator.getSpecifierExpression().getExpression();
                var input = ungroup(expression);
                if (input instanceof Tree.RangeOp) {
                    directRanges.add(input);
                    try { super.visit(n); } finally { directRanges.remove(input); }
                    return;
                }
                var t = expression.getTypeModel();
                if (t != null && (t.getDeclaration() == originalIterable
                        || t.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class
                        && checked.units().stream().anyMatch(user -> user.compilationUnit().getUnit() == t.getDeclaration().getUnit()))
                        && t.getSupertype(originalIterable) != null) demand[1] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.RangeOp range) {
                if (rangeCandidate != null && rangeCandidate.integerRange(range.getTypeModel()) && !directRanges.contains(range))
                    savedRanges.add(range);
                super.visit(range);
            }
            @Override public void visit(Tree.SegmentOp measure) {
                if (rangeCandidate != null && rangeCandidate.integerRangeOrEmpty(measure.getTypeModel()))
                    savedRanges.add(measure);
                super.visit(measure);
            }
        });
        if (!pairStreams.isEmpty() || originalUnzipPairs != null) {
            var checking = originalIterable.getUnit();
            var iteratorSlots = new HashSet<Declaration>();
            iteratorSlots.add(originalIterable.getDirectMember("iterator", null, false));
            if (!adjacentPayloads.isEmpty() && emptyPaired != null)
                iteratorSlots.add(sequenceCandidate.empty().declaration().getDirectMember("iterator", null, false));
            var uses = new SequenceViewUses.BoundedStreamUses(type -> pairStreamType(type, checking)
                    || !adjacentPayloads.isEmpty() && type != null && type.isExactly(checking.getEmptyType()), iteratorSlots,
                    originalIterator.getDirectMember("next", null, false), member -> false, Set.of(originalMap),
                    originalUnzipPairs == null ? Set.of() : Set.of(originalUnzipPairs.declaration()),
                    "A fixed-pair stream requires ordinary traversal, direct iteration or projection, an immutable local or a direct typed helper");
            var proof = new SequenceViewUses(uses, diagnostics);
            if (selected.contains(originalMap) || originalUnzipPairs != null)
                proof.trackDefaultOwners(new SequenceViewUses.DefaultOwners(this::defaultPairMapProducer, this::pairProjectionReceiver));
            proof.check(checked.units(), pairStreams, Set.of(), Set.of());
        }
        if (!entryStreams.isEmpty()) {
            var uses = new SequenceViewUses.BoundedStreamUses(this::entryStreamType,
                    Set.of(originalIterable.getDirectMember("iterator", null, false)),
                    originalIterator.getDirectMember("next", null, false), member -> false, Set.of(originalMap),
                    originalUnzipEntries == null ? Set.of() : Set.of(originalUnzipEntries.declaration()),
                    "An Entry stream requires ordinary traversal, direct iteration or map, an immutable local or a direct typed helper");
            new SequenceViewUses(uses, diagnostics).check(checked.units(), entryStreams, Set.of(), Set.of());
        }
        if (!projectedPairs.isEmpty()) checkProjectedPairs(checked.units(), projectedPairs, false);
        if (!projectedFixedPairs.isEmpty()) checkProjectedPairs(checked.units(), projectedFixedPairs, true);
        if (!singletons.isEmpty()) {
            new SequenceViewUses(privateSingletonUses(), diagnostics).check(checked.units(), singletons, Set.of(), Set.of());
            libraryUnits.add(indexedOwners.singleton().unit());
        }
        if (selected.contains(inheritedChain.root())) {
            libraryUnits.add(inheritedChain.cursor().unit());
            sequences = sequenceCandidate;
            var queries = new HashSet<Declaration>();
            inheritedChain.predicates().forEach(syntax -> queries.add(syntax.getDeclaration().getRefinedDeclaration()));
            inheritedChain.searches().forEach(search -> queries.add(search.syntax().getDeclaration().getRefinedDeclaration()));
            var chainUses = new SequenceViewUses.ChainUses(this::chainMethod,
                    originalIterable.getDirectMember("iterator", null, false),
                    Set.of(originalIterable.getDirectMember("empty", null, false), size),
                    queries,
                    this::chainTransport, chainedComprehensionSources, chainQuerySites);
            new SequenceViewUses(chainUses, diagnostics).check(checked.units(), List.of(), Set.of(), Set.of());
        }
        if (!sequenceJoins.isEmpty()) libraryUnits.add(inheritedChain.cursor().unit());
        if (openTupleInputs && sequenceCandidate != null && selected.contains(sequenceCandidate.split().root()))
            openTupleSpans = true;
        if (integerRangeOrEmpty || fixedTuples) sequences = sequenceCandidate;
        if (!savedRanges.isEmpty() || integerRangeOrEmpty) {
            integerSpan = rangeCandidate;
            referenceModels.put(IntegerSpanLowering.RANGE, integerSpan.range());
            demand[0] = true;
            if (sequenceCandidate != null) {
                var viewReads = new HashSet<Declaration>(List.of(listGet, sequenceCandidate.sort().root()));
                for (var name : List.of("size", "empty", "first", "last", "iterator", "getFromFirst"))
                    viewReads.add(originalIterable.getDirectMember(name, null, false));
                var proof = new SequenceViewUses(slot -> integerSpan.endpointSlot(slot) != null, integerSpan::iteratorSlot,
                        this::integerRangeCarrier, integerSpan::integerRangeOrEmpty, integerSpan::expandedIntegerRange,
                        integerSpan::collectionSlot, slot -> sequenceCandidate.slices().stream().anyMatch(slice -> slice.root() == slot),
                        sequenceCandidate.reversal().slot(), viewReads,
                        sequenceSlot, sequenceSlots, type -> {
                            var shape = sequenceShape(type, sequenceCandidate);
                            return shape != null && shape.element().isExactly(rangeCandidate.range().getUnit().getIntegerType());
                        }, diagnostics);
                if (tupleAppendEnabled() || tupleReversal || openTupleSpans || openTupleMeasures)
                    proof.trackBlockedTupleTerminals(blockedTupleTerminals);
                proof.check(checked.units(), savedRanges, leadingMembers, tupleConversionMembers);
                rangeCollections = proof.usesRangeCollections();
                if (rangeCollections) {
                    sequences = sequenceCandidate;
                    selected.add(sequenceCandidate.reversal().slot());
                    selected.addAll(List.of(listGet, sequenceCandidate.lastIndex().root()));
                    sequenceCandidate.slices().forEach(slice -> selected.add(slice.root()));
                }
            }
        }
        if (sequenceCandidate != null && selected.contains(select)) {
            sequences = sequenceCandidate;
            selected.add(inheritedSelect.filter().getDeclaration());
            selected.add(inheritedSelect.sequence().getDeclaration());
        }
        if (sequenceCandidate != null && selected.contains(collectRoot)) {
            sequences = sequenceCandidate;
            selected.add(originalMap);
            selected.add(sequenceSlot);
        }
        for (var slice : iterableSlices) {
            if (!selected.contains(slice.root())) continue;
            sequences = sequenceCandidate;
            if (slice.first() != null) selected.add(slice.first().getDeclaration().getRefinedDeclaration());
        }
        if (sequences != null) {
            array = arrayCandidate;
            if (tupleSlices.contains(TupleSlice.MEASURE)) selected.add(sequences.measure().root());
            if (selected.contains(sequences.split().root())) {
                fixedTuples = true;
                tupleSplit = true;
                tupleSlices.addAll(Set.of(TupleSlice.PREFIX, TupleSlice.SUFFIX));
                selected.addAll(List.of(sequences.spanTo().root(), sequences.spanFrom().root()));
            }
            var tails = sequences.tails();
            var navigation = sequences.viewNavigation();
            var reversal = sequences.reversal();
            if (openTupleSpans) selected.addAll(List.of(sequences.span().root(), reversal.slot()));
            var joinViews = sequences.joins().views();
            var copies = new SequenceViewUses.ViewCopies(array.declaration(), this::boundedViewInput,
                    joinViews.sublist().root(), viewArrayCopies);
            var tupleUses = tupleUses(listGet);
            if (!sequenceJoins.isEmpty()) {
                var reads = new HashSet<Declaration>(List.of(listGet));
                for (var name : List.of("size", "empty", "first", "last", "getFromFirst", "iterator"))
                    reads.add(originalIterable.getDirectMember(name, null, false));
                var sliceSlots = new HashSet<Declaration>();
                sequences.slices().forEach(slice -> sliceSlots.add(slice.root()));
                var joinedUses = new SequenceViewUses.JoinedUses(d -> sequenceJoinSlot(sequenceCandidate, d) != null,
                        reads, this::joinedTransport, tupleUses, joinViews.reversed(), sliceSlots, sequences.split().root(),
                        range -> {
                            var slice = rangeSlice(range, sequenceCandidate);
                            return slice == null ? null : slice.root();
                        }, copies);
                var proof = new SequenceViewUses(joinedUses, sequenceSlots, diagnostics);
                proof.check(checked.units(), List.of(), leadingMembers, tupleConversionMembers);
                joinedSliceSlots.addAll(proof.joinedSlices());
                // Native Tuple.append can create a joined terminal through an ArraySequence operand.
                if (tupleAppendEnabled()) {
                    if (openTupleSpans) joinedSliceSlots.add(sequences.span().root());
                    if (openTupleMeasures) joinedSliceSlots.add(sequences.measure().root());
                }
                if (hasJoinedSlices()) {
                    if (joinedSliceSlots.contains(sequences.split().root()))
                        joinedSliceSlots.addAll(List.of(sequences.spanTo().root(), sequences.spanFrom().root()));
                    joinedSliceSlots.add(sequences.span().root());
                    selected.addAll(joinedSliceSlots);
                    selected.add(navigation.sublist());
                    selected.add(reversal.slot());
                    sequences.spanBody().copies().forEach(copy -> viewArrayCopies.add(copy.array()));
                }
            }
            boolean sublists = navigation.sublists().stream().anyMatch(sublist -> selected.contains(sublist.root()));
            subsequenceViews = sublists || selected.contains(tails.rest()) || selected.contains(tails.exceptLast());
            if (sublists) selected.add(navigation.sublist());
            sequenceReversal = selected.contains(reversal.slot());
            if (hasSequenceViews()) {
                var reads = new HashSet<Declaration>();
                for (var name : List.of("size", "empty", "first", "last", "iterator", "getFromFirst"))
                    reads.add(originalIterable.getDirectMember(name, null, false));
                reads.add(listGet);
                reads.addAll(List.of(sequences.lastIndex().root(),
                        originalIterable.getDirectMember("findLast", null, false),
                        sequences.defines().root(), sequences.getFromLast().root(), sequences.indexesWhere().root()));
                sequences.slices().forEach(slice -> reads.add(slice.root()));
                sequences.windows().forEach(window -> reads.add(window.root()));
                sequences.indexSearches().forEach(search -> reads.add(search.root()));
                sequences.trims().forEach(trim -> reads.add(trim.root()));
                var sort = sequences.sort().root();
                if (selected.contains(sort)) reads.add(sort);
                if (selected.contains(collectRoot)) {
                    reads.add(collectRoot);
                    selected.add(reversal.getElement().getDeclarationModel());
                    selected.add(sequences.lastIndex().root());
                }
                var proof = new SequenceViewUses(tails::isSlot, navigation::isSublistSlot, reversal.slot(), reads,
                        sequenceSlot, sequenceSlots, type -> sequenceShape(type) != null,
                        type -> (selected.contains(collectRoot) || selected.contains(sort))
                                && type.resolveAliases().getDeclaration() == originalIterable,
                        diagnostics);
                if (tupleAppendEnabled() || tupleReversal || openTupleSpans || openTupleMeasures)
                    proof.trackBlockedTupleTerminals(blockedTupleTerminals);
                // The checked Empty.rest returns the existing singleton; it does not produce a private view.
                if (linkedEmptySequence) proof.recognizeSingletonTails(LinkedEmptySequence::exactEmptyRest);
                proof.trackViewCopies(copies);
                proof.check(checked.units(), List.of(), leadingMembers, tupleConversionMembers);
                selected.addAll(List.of(listGet, size));
                for (var name : List.of("first", "last", "getFromFirst"))
                    selected.add(originalIterable.getDirectMember(name, null, false));
            }
            if (fixedTuples) {
                selected.addAll(tupleUses.reads().stream().filter(d -> d != null && d.getContainer() == originalIterable).toList());
                var proof = new SequenceViewUses(tupleUses, sequenceSlots, diagnostics);
                proof.allowMaterializedFloatTuples(linkedFloatInputs);
                proof.check(checked.units(), entryPairReads, leadingMembers, tupleConversionMembers);
                if (!blockedTupleTerminals.isEmpty()) {
                    var blocked = new SequenceViewUses.TupleUses(tupleUses.exact(), tupleUses.pair(), tupleUses.transport(), tupleUses.rest(),
                            tupleUses.sequenceRest(), tupleUses.reads(), Map.of(), null, null, null,
                            d -> false, null, t -> false, call -> false, true);
                    new SequenceViewUses(blocked, sequenceSlots, diagnostics).checkBlocked(checked.units(),
                            blockedTupleTerminals, leadingMembers, tupleConversionMembers);
                }
                selected.add(listGet);
                if (selected.contains(collectRoot)) {
                    selected.add(reversal.getElement().getDeclarationModel());
                    selected.add(sequences.lastIndex().root());
                }
            }
            if (subsequenceViews) {
                selected.addAll(List.of(tails.rest(), tails.exceptLast(), sequences.lastIndex().root()));
                for (var name : List.of("take", "skip"))
                    selected.add(originalIterable.getDirectMember(name, null, false));
            }
            if (sequenceReversal) {
                selected.add(reversal.getElement().getDeclarationModel());
                selected.add(reversal.outerIndex().getDeclarationModel());
            }
            for (var window : sequences.windows())
                if (selected.contains(window.root())) selected.add(window.delegate().root());
            boolean trim = sequences.trims().stream().anyMatch(body -> selected.contains(body.root()));
            if (trim || hasCommonNonemptySequence() && sequences.slices().stream().anyMatch(slice -> selected.contains(slice.root())))
                selected.add(sequences.span().root());
            if (selected.contains(sequences.spanTo().root()) || selected.contains(sequences.span().root())
                    || selected.contains(sequences.measure().root())) selected.add(sequences.lastIndex().root());
            boolean reverseLookup = selected.contains(sequences.getFromLast().root());
            boolean indexSearch = selected.contains(sequences.indexesWhere().root())
                    || sequences.indexSearches().stream().anyMatch(search -> selected.contains(search.root()));
            if (reverseLookup || indexSearch || selected.contains(sequences.defines().root())
                    || selected.contains(sequences.lastIndex().root())
                    || sequences.slices().stream().anyMatch(slice -> selected.contains(slice.root()))) selected.add(size);
            boolean reverseSearch = selected.contains(originalIterable.getDirectMember("findLast", null, false));
            if (reverseLookup || reverseSearch || indexSearch || trim || selected.contains(listGet))
                selected.add(originalIterable.getDirectMember("getFromFirst", null, false));
            if (reverseSearch || List.of("shorterThan","longerThan").stream()
                    .map(name -> originalIterable.getDirectMember(name,null,false)).anyMatch(selected::contains))
                selected.add(size);
        } else {
            sequenceSlots.clear();
            sequenceSlot = null;
        }
        if (array != null) {
            demand[1] = true;
            references.put(array.declaration(), ARRAY);
            referenceModels.put(ARRAY, array.declaration());
        }
        if(selected.contains(originalIterable.getDirectMember("last",null,false)))
            selected.add(originalIterable.getDirectMember("first",null,false));
        if (!sequenceJoins.isEmpty() && selected.contains(originalIterable.getDirectMember("getFromFirst", null, false)))
            selected.add(size);
        if(selected.contains(size))
            selected.add(count);
        if(selected.contains(originalReplacement))
            selected.add(originalMap);
        if(demand[1])demand[0]=true;
        for(int i=0;i<2;i++) if(demand[i]) {
            var candidate=candidates.get(i);
            streamBodies.put(candidate.declaration(),candidate.owners().subList(1,candidate.owners().size()).stream()
                .filter(d->!optional.contains(d.getDeclarationModel()) || selected.contains(d.getDeclarationModel())).toList());
            streamMetadata.addAll(candidate.owners());
            for(var member:candidate.owners()) member.visit(new Visitor(){@Override public void visit(Tree.Declaration d){streamMetadata.add(d);super.visit(d);}});
            libraryUnits.add(candidate.unit());units.add(candidate.unit());
            for(var member:streamBodies.get(candidate.declaration()))
                if (member == inheritedPaired.getter()) {
                    syntax(inheritedPaired.next(), candidate.unit().compilationUnit(), candidate.unit().sourceName(), candidate.metadata(), diagnostics);
                } else if (member == inheritedIndexed.getter()) {
                    for (var node : List.of(inheritedIndexed.counter(), inheritedIndexed.pull(), inheritedIndexed.yielded()))
                        syntax(node, candidate.unit().compilationUnit(), candidate.unit().sourceName(), candidate.metadata(), diagnostics);
                } else if (member != inheritedChain.method())
                    syntax(member,candidate.unit().compilationUnit(),candidate.unit().sourceName(),candidate.metadata(),diagnostics);
        }
        if (sequences != null) registerSequenceOwners(selected);
    }
    private SequenceViewUses.TupleUses tupleUses(Declaration listGet) {
        var reads = new HashSet<Declaration>(List.of(listGet));
        var checking = sequences.sequence().syntax().getUnit();
        var tuple = checking.getTupleDeclaration();
        for (var name : TUPLE_READS) {
            reads.add(originalIterable.getDirectMember(name, null, false));
            var member = tuple.getMember(name, null, false);
            if (member != null) reads.add(sequenceSlots.getOrDefault(member, member));
        }
        return new SequenceViewUses.TupleUses(type -> fixedTupleTransportType(type, checking),
                type -> sequencePair(type, checking) != null,
                type -> tupleTransport(type, checking), tuple.getDirectMember("rest", null, false),
                sequences.tails().rest(), reads,
                Map.of(sequences.tupleSpan(), TupleSlice.INCLUSIVE, sequences.tupleSpanTo(), TupleSlice.PREFIX,
                        sequences.tupleSpanFrom(), TupleSlice.SUFFIX, sequences.tupleMeasure(), TupleSlice.MEASURE),
                sequences.span().root(), sequences.measure().root(), tupleSplit ? sequences.split().root() : null,
                declaration -> tupleAppendEnabled() && sequenceJoinSlot(sequences, declaration) == sequences.joins().append(),
                tupleReversal ? sequences.reversal().slot() : null,
                type -> boundedIntegerElement(checking.getSequentialElementType(type), checking),
                this::hasNonemptyVariadicSpread, false);
    }

    private boolean boundedViewInput(Type type) {
        return boundedJoinShape(sequenceShape(type), originalIterable.getUnit());
    }

    private boolean joinedTransport(Type type) {
        var shape = sequenceShape(type);
        var checking = originalIterable.getUnit();
        if (boundedJoinShape(shape, checking)) return true;
        if (!tupleAppendEnabled() || shape == null) return false;
        var element = shape.element();
        return element.isUnion() && element.getCaseTypes().stream().allMatch(part -> part.isExactly(checking.getIntegerType())
                || part.isExactly(checking.getStringType()) || part.isSubtypeOf(checking.getNullType()));
    }

    private boolean sequenceTypeOwner(VerifiedSequences candidate, Declaration declaration) {
        return declaration == candidate.sequential().declaration() || declaration == candidate.sequence().declaration()
                || declaration == candidate.empty().declaration();
    }
    private List<VerifiedSequences.Owner> sequenceOwners(VerifiedSequences candidate) {
        return List.of(candidate.sequential(), candidate.sequence(), candidate.empty(), candidate.list(),
                candidate.arraySequence(), candidate.emptyObject(), candidate.emptyIterator());
    }
    private void indexSequenceSlots(VerifiedSequences candidate) {
        sequenceSlot = inheritedSequence.method().getDeclarationModel();
        var listGet = candidate.listGet().getDeclarationModel();
        sequenceSlots.put(listGet, listGet);
        var collect = candidate.collectRefinements();
        for (var member : List.of(candidate.collect().method().getDeclarationModel(), collect.sequence().method().getDeclarationModel(),
                collect.arraySequence().getDeclarationModel(), collect.empty().getDeclarationModel()))
            sequenceSlots.put(member, collectRoot);
        for (var query : List.of(candidate.defines(), candidate.getFromLast())) {
            sequenceSlots.put(query.root(), query.root());
            sequenceSlots.put(query.list(), query.root());
            sequenceSlots.put(query.empty(), query.root());
        }
        for (var search : candidate.indexSearches()) {
            sequenceSlots.put(search.root(), search.root());
            sequenceSlots.put(search.empty().getDeclarationModel(), search.root());
        }
        var indexesWhere = candidate.indexesWhere();
        sequenceSlots.put(indexesWhere.root(), indexesWhere.root());
        sequenceSlots.put(indexesWhere.empty().getDeclarationModel(), indexesWhere.root());
        for (var trim : candidate.trims())
            for (var member : List.of(trim.root(), trim.sequential().getDeclarationModel(), trim.empty().getDeclarationModel()))
                sequenceSlots.put(member, trim.root());
        var sort = candidate.sort();
        for (var member : List.of(sort.root(), sort.sequence().method().getDeclarationModel(), sort.arraySequence().getDeclarationModel(),
                sort.empty().getDeclarationModel())) sequenceSlots.put(member, sort.root());
        for (var slice : candidate.slices()) {
            sequenceSlots.put(slice.root(), slice.root());
            sequenceSlots.put(slice.list(), slice.root());
            sequenceSlots.put(slice.sequence(), slice.root());
            sequenceSlots.put(slice.arraySequence(), slice.root());
            sequenceSlots.put(slice.empty(), slice.root());
        }
        for (var member : candidate.split().declarations()) sequenceSlots.put(member, candidate.split().root());
        sequenceSlots.put(candidate.joins().split().method().getDeclaration(), candidate.split().root());
        var lastIndex = candidate.lastIndex();
        for (var member : List.of(lastIndex.root(), lastIndex.sequence().getDeclarationModel(),
                lastIndex.empty().getDeclarationModel())) sequenceSlots.put(member, lastIndex.root());
        for (var window : candidate.windows())
            for (var member : List.of(window.root(), window.sequential().getDeclarationModel(),
                    window.empty().getDeclarationModel())) sequenceSlots.put(member, window.root());
        var names = new ArrayList<>(VerifiedStreamUnit.DEFAULTS);
        names.add("iterator");
        names.add("chain");
        sequenceSlots.put(sequenceSlot, sequenceSlot);
        for (var sequenceOwner : sequenceOwners(candidate)) for (var name : names) {
            var member = sequenceOwner.declaration().getDirectMember(name, null, false);
            if (member != null)
                sequenceSlots.put(member, name.equals("sequence") ? sequenceSlot : originalIterable.getDirectMember(name, null, false));
        }
        var tails = candidate.tails();
        var viewSpan = tails.subsequence().declaration().getDirectMember("span", null, false);
        sequenceSlots.put(viewSpan, candidate.span().root());
        for (var sublist : candidate.viewNavigation().sublists())
            for (var member : sublist.declarations()) sequenceSlots.put(member, sublist.root());
        for (var slot : List.of(tails.rest(), tails.exceptLast())) {
            sequenceSlots.put(slot, slot);
            for (var on : List.of(candidate.sequence(), candidate.empty(), tails.subsequence()))
                sequenceSlots.put(on.declaration().getDirectMember(slot.getName(), null, false), slot);
        }
        for (var name : List.of("size", "first", "last", "getFromFirst", "iterator"))
            sequenceSlots.put(tails.subsequence().declaration().getDirectMember(name, null, false),
                    originalIterable.getDirectMember(name, null, false));
        sequenceSlots.put(candidate.joins().span().method().getDeclarationModel(), candidate.span().root());
        candidate.joins().span().directional().forEach(slice ->
                sequenceSlots.put(VerifiedSequences.declaration(slice.body()), slice.slot().root()));
        sequenceSlots.put(candidate.joins().size().getDeclaration(), originalIterable.getDirectMember("size", null, false));
        var reversal = candidate.reversal();
        var reversed = reversal.slot();
        sequenceSlots.put(reversal.span(), candidate.span().root());
        sequenceSlots.put(reversed, reversed);
        for (var owner : List.of(candidate.sequence(), candidate.empty(), reversal.reverse()))
            sequenceSlots.put(owner.declaration().getDirectMember("reversed", null, false), reversed);
        for (var name : List.of("size", "first", "last", "getFromFirst", "iterator"))
            sequenceSlots.put(reversal.reverse().declaration().getDirectMember(name, null, false),
                    originalIterable.getDirectMember(name, null, false));
        for (var method : List.of(reversal.getElement(), reversal.outerIndex()))
            sequenceSlots.put(method.getDeclarationModel(), method.getDeclarationModel());
        // Some Sequential member views name an intermediate refinement (for example Collection.empty).
        for (var name : names) {
            var member = candidate.sequential().declaration().getMember(name, null, false);
            var slot = originalIterable.getDirectMember(name, null, false);
            if (member != null && member != slot && member.getRefinedDeclaration() == slot) sequenceSlots.put(member, slot);
        }
        sequenceSlots.put(candidate.arraySequenceMethod(), sequenceSlot);
        var next = candidate.emptyIterator().declaration().getDirectMember("next", null, false);
        sequenceSlots.put(next, originalIterator.getDirectMember("next", null, false));
    }
    private void registerSequenceOwners(Set<Declaration> selected) {
        sequenceOwners.addAll(sequenceOwners(sequences));
        if (subsequenceViews) {
            var view = sequences.tails().subsequence();
            sequenceOwners.add(view);
            references.put(view.declaration(), SUBSEQUENCE);
            referenceModels.put(SUBSEQUENCE, view.declaration());
        }
        if (sequenceReversal) {
            var reverse = sequences.reversal().reverse();
            sequenceOwners.add(reverse);
            references.put(reverse.declaration(), REVERSE);
            referenceModels.put(REVERSE, reverse.declaration());
        }
        if (hasJoinedSlices()) {
            var joined = sequences.joins().sliceOwner();
            sequenceOwners.add(joined);
            references.put(joined.declaration(), JOINED_SEQUENCE);
            referenceModels.put(JOINED_SEQUENCE, joined.declaration());
        }
        sequenceOwners.forEach(candidate -> libraryUnits.add(candidate.unit()));
        for (var sequenceOwner : List.of(sequences.sequential(),sequences.sequence(),sequences.empty(),sequences.list()))
            references.put(sequenceOwner.declaration(), SEQUENTIAL);
        referenceModels.put(SEQUENTIAL, sequences.sequential().declaration());
        references.put(sequences.arraySequence().declaration(), ARRAY_SEQUENCE);
        references.put(sequences.emptyObject().declaration(), EMPTY_SEQUENCE);
        references.put(sequences.emptyIterator().declaration(), EMPTY_ITERATOR);
        referenceModels.put(ARRAY_SEQUENCE, sequences.arraySequence().declaration());
        referenceModels.put(EMPTY_SEQUENCE, sequences.emptyObject().declaration());
        referenceModels.put(EMPTY_ITERATOR, sequences.emptyIterator().declaration());
        for (var candidate : sequenceOwners) for (var body : candidate.bodies()) {
            var declaration = VerifiedSequences.declaration(body);
            if (declaration == sequences.span().sequence() && !hasJoinedSlices()) continue;
            var root = sequenceSlots.get(declaration);
            if (selected.contains(root) || root == sequenceSlot || streamBodies.values().stream().flatMap(Collection::stream)
                    .anyMatch(node -> node.getDeclarationModel() == root)) {
                selectedSequenceBodies.add(body);
                body.visit(new Visitor() {
                    @Override public void visit(Tree.Declaration n) {
                        streamMetadata.add(n);
                        super.visit(n);
                    }
                });
            }
        }
    }
    private void registerSequenceMembers() {
        if (sequences == null) return;
        var demandedSlots = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var body : selectedSequenceBodies) demandedSlots.add(sequenceSlots.get(VerifiedSequences.declaration(body)));
        if (demandedSlots.contains(collectRoot)) memberRoots.put(collectRoot, collectRoot);
        for (var entry : sequenceSlots.entrySet()) {
            var slot = entry.getValue();
            if (!members.contains(slot) && !demandedSlots.contains(slot)) continue;
            members.add(entry.getKey());
            memberRoots.put(entry.getKey(), slot);
        }
        for (var operation : ArrayOperation.values()) {
            var memberName = switch (operation) {
                case FIRST -> "first";
                case LAST -> "last";
                case GET_FROM_FIRST -> "getFromFirst";
                case SPAN_FROM, SPAN_TO, SPAN, MEASURE, SORT -> null;
                case EACH -> "each";
                case COUNT -> "count";
                case ANY -> "any";
                case EVERY -> "every";
                case FIND -> "find";
                case FIND_LAST -> "findLast";
                case REDUCE -> "reduce";
            };
            if (memberName == null) continue;
            var delegate = sequences.arraySequence().declaration().getDirectMember(memberName, null, false);
            if (members.contains(delegate)) arrayOperations.put(array.declaration().getDirectMember(memberName, null, false), operation);
        }
        if (members.contains(sequences.sort().root())) arrayOperations.put(array.sort(), ArrayOperation.SORT);
    }
    private VerifiedNativeNumbers nativeNumbers;
    private VerifiedNumericUnit binaryUnit;
    private ClassOrInterface originalBinary;
    private Expr binaryDefault(Node site) {
        var declaration=(Tree.MethodDeclaration)binaryUnit.metadataOwners().stream().filter(d->d.getDeclarationModel()==originalBinary.getDirectMember("set",null,false)).findFirst().orElseThrow();
        var bit=(Tree.AttributeDeclaration)((Tree.ValueParameterDeclaration)declaration.getParameterLists().getFirst().getParameters().getLast()).getTypedDeclaration();
        var expression=bit.getSpecifierOrInitializerExpression().getExpression();
        var saved=current;var savedUnit=unit;current=binaryUnit.unit();unit=current.compilationUnit().getUnit();libraryUnits.add(current);
        try {
            var value=expr(expression);var name="$s"+nextSnapshot++;
            return region(List.of(stmt("local",name,Kind.BOOLEAN,value,List.of(),List.of(),expression)),new LocalRead(Kind.BOOLEAN,name,loc(expression)),expression);
        } finally {current=saved;unit=savedUnit;}
    }
    private Expr primitiveReceiver;
    private final Map<Kind,Set<ClassOrInterface>> nativeViews=new LinkedHashMap<>();
    private final Set<String> nativePredicates=new LinkedHashSet<>();
    private static boolean numeric(Kind k) { return k==Kind.INTEGER || k==Kind.FLOAT || k==Kind.BYTE; }
    private boolean nativeType(Type t) { return nativeNumbers!=null && (t.resolveAliases().getDeclaration()==nativeNumbers.integer() || t.resolveAliases().getDeclaration()==nativeNumbers.floating() || t.resolveAliases().getDeclaration()==nativeNumbers.bytes()); }
    private Kind nativeKind(Type t) { return t.resolveAliases().getDeclaration()==nativeNumbers.integer()?Kind.INTEGER:t.resolveAliases().getDeclaration()==nativeNumbers.bytes()?Kind.BYTE:Kind.FLOAT; }
    private boolean nativeProtocol(Declaration d) { return arithmeticOwners.get(d.getName())==d || d==originalComparable; }
    private void nativeView(Kind kind, ClassOrInterface protocol) {
        nativeViews.computeIfAbsent(kind,k->Collections.newSetFromMap(new IdentityHashMap<>())).add(protocol);
    }
    private final List<Diagnostic> diagnostics;
    private final Set<CheckedUnit> libraryUnits = Collections.newSetFromMap(new IdentityHashMap<>());
    private final IdentityHashMap<Tree.Declaration, VerifiedLanguageFunction> metadataOwners = new IdentityHashMap<>();
    private final Set<Tree.Declaration> metadataSites = Collections.newSetFromMap(new IdentityHashMap<>());
    private IdentityHashMap<Declaration, String> bindings = new IdentityHashMap<>();
    // Runtime null state is independent of the frontend's nominal String type.
    private IdentityHashMap<Declaration, Kind> bindingKinds = new IdentityHashMap<>();
    private IdentityHashMap<Tree.ConditionList, Capture> captures = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Reference> references = new IdentityHashMap<>();
    private final IdentityHashMap<Reference, Declaration> referenceModels = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Tree.ObjectDefinition> singletons = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Tree.ClassDefinition> enumerations = new IdentityHashMap<>();
    private final Set<Declaration> stringReceivers = Collections.newSetFromMap(new IdentityHashMap<>());
    private Declaration objectString;
    private final Set<Declaration> enumerationFormals = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> comparisonOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> finishedOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final IdentityHashMap<Declaration, List<Declaration>> parents = new IdentityHashMap<>();
    private ClassOrInterface originalComparable;
    private ClassOrInterface linkedComparable;
    private final Map<Declaration, String> linkedExtrema = new IdentityHashMap<>();
    private final Set<Declaration> localExtremaUses = Collections.newSetFromMap(new IdentityHashMap<>());
    private org.eclipse.ceylon.model.typechecker.model.TypeParameter orderingVariable;
    private final IdentityHashMap<CheckedUnit, Set<Tree.AnyMethod>> selectedOwners = new IdentityHashMap<>();
    private final Map<Declaration, VerifiedLanguageFunction> pairedStreams = new IdentityHashMap<>();
    private final Set<CheckedUnit> pairedUnits = Collections.newSetFromMap(new IdentityHashMap<>());
    private enum PairedResult { INTEGER, TUPLE, ENTRY }
    private record PairedApplication(VerifiedLanguageFunction owner, Kind left, Kind right,
                                     StreamAbsence leftAbsence, StreamAbsence rightAbsence, PairedResult result) {
        StreamAbsence mappedAbsence() {
            return leftAbsence == StreamAbsence.NONEMPTY && rightAbsence == StreamAbsence.NONEMPTY
                    ? StreamAbsence.NONEMPTY : StreamAbsence.MAY_BE_EMPTY;
        }
    }
    private final Map<PairedApplication, String> pairedApplications = new LinkedHashMap<>();
    private final Deque<PairedApplication> pendingPairedApplications = new ArrayDeque<>();
    private Map<TypeParameter, Type> typeActuals = Map.of();
    private VerifiedZip activeZip;
    private VerifiedLanguageFunction originalUnzipEntries;
    private VerifiedLanguageFunction originalUnzipPairs;
    private record UnzipApplication(VerifiedLanguageFunction owner, StreamAbsence absence) {}
    private final Map<UnzipApplication, String> unzipApplications = new LinkedHashMap<>();
    private Tree.Tuple activeUnzipResult;
    private Tree.Return pairedCursorResult;
    private record IndexedApplication(Kind element, StreamAbsence absence) {}
    private VerifiedIndexed inheritedIndexed;
    private final Set<IndexedApplication> indexedApplications = new LinkedHashSet<>();
    private VerifiedIndexedOwners indexedOwners;
    private boolean emptyIndexed;
    private final Set<Kind> singletonPayloads = new LinkedHashSet<>();
    private VerifiedAdjacentPairs inheritedPaired;
    private Tree.AttributeDeclaration emptyPaired;
    private final Set<Kind> adjacentPayloads = new LinkedHashSet<>();
    private Tree.IsCondition adjacentHead;
    private Type specializedType(Type type) {
        return typeActuals.isEmpty() ? type : type.substitute(typeActuals, null);
    }
    private void visitDemand(CheckedUnit unit, Visitor visitor) {
        if (!staticForwarders.isEmpty() && unit.compilationUnit().getDeclarations().stream().anyMatch(staticForwarders::contains)) {
            var imports = unit.compilationUnit().getImportList();
            if (imports != null) imports.visit(visitor);
            for (var declaration : declarations(unit)) declaration.visit(visitor);
        } else if (pairedUnits.contains(unit) || originalUnzipEntries != null && originalUnzipEntries.unit() == unit
                || originalUnzipPairs != null && originalUnzipPairs.unit() == unit) {
            for (var declaration : declarations(unit)) declaration.visit(visitor);
        } else unit.compilationUnit().visit(visitor);
    }
    private Set<Tree.Declaration> staticForwarders = Set.of();

    private List<Tree.Declaration> declarations(CheckedUnit u) {
        var declarations = streamBodies.keySet().stream().anyMatch(d->d.getUnit()==u.compilationUnit().getUnit()) ? u.compilationUnit().getDeclarations().stream().filter(d->streamProtocol(d.getDeclarationModel())).toList() : selectedOwners.containsKey(u) ? u.compilationUnit().getDeclarations().stream().filter(selectedOwners.get(u)::contains).toList() : u.compilationUnit().getDeclarations();
        return staticForwarders.isEmpty() ? declarations
                : declarations.stream().filter(declaration -> !staticForwarders.contains(declaration)).toList();
    }
    private boolean ordering(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if (!f.isToplevel() || f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1) return false;
        var t=f.getTypeParameters().getFirst(); var ps=f.getFirstParameterList().getParameters();
        if (t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor() || t.getSatisfiedTypes().size()!=1
                || t.getCaseTypes()!=null && !t.getCaseTypes().isEmpty()) return false;
        var b=t.getSatisfiedTypes().getFirst();
        return originalComparable!=null && b.getDeclaration()==originalComparable && b.getTypeArgumentList().size()==1
                && b.getTypeArgumentList().getFirst().getDeclaration()==t && b.getVarianceOverrides().isEmpty()
                && ps.size()==2 && ps.stream().allMatch(p -> p.getType().getDeclaration()==t && !p.isDefaulted() && !p.isSequenced())
                && (f.getType().getDeclaration()==t || f.getType().getDeclaration()==f.getUnit().getLanguageModuleDeclaration("Comparison"));
    }
    private org.eclipse.ceylon.model.typechecker.model.TypeParameter arithmeticVariable;
    private Frame packBody;
    private boolean readingPack;
    private boolean comparing(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if (!f.isToplevel() || f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=2
                || f.getType().getDeclaration()!=f.getUnit().getLanguageModuleDeclaration("Comparison")) return false;
        var v=f.getTypeParameters().getFirst();
        if (v.isCovariant() || v.isConstrained() || v.isDefaulted() || v.isTypeConstructor()) return false;
        var first=f.getFirstParameterList().getParameters(); var last=f.getParameterLists().getLast().getParameters();
        if (first.size()!=1 || !first.getFirst().isSequenced() || first.getFirst().isAtLeastOne()
                || first.getFirst().isDefaulted() || first.getFirst().getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                || last.size()!=2 || last.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced()
                    || p.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function || p.getType().getDeclaration()!=v)) return false;
        var element=f.getUnit().getSequentialElementType(first.getFirst().getType());
        if (element==null || element.getDeclaration()!=f.getUnit().getCallableDeclaration()
                || f.getUnit().isCallableVariadic(element) || f.getUnit().getCallableRequiredParamCount(element)!=2
                || f.getUnit().getCallableReturnType(element).getDeclaration()!=f.getType().getDeclaration()) return false;
        var inputs=f.getUnit().getCallableArgumentTypes(element);
        return inputs.size()==2 && inputs.stream().allMatch(t -> t.getDeclaration()==v);
    }
    private CallbackPack callbackPack(org.eclipse.ceylon.model.typechecker.model.Function f, Node n) {
        return new CallbackPack(callable(unit.getSequentialElementType(f.getFirstParameterList().getParameters().getFirst().getType()), n));
    }
    private Frame projectedBody;
    private boolean projectedOrdering;
    private boolean selfBound(org.eclipse.ceylon.model.typechecker.model.TypeParameter t) {
        if(t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor()
                || t.getCaseTypes()!=null && !t.getCaseTypes().isEmpty() || t.getSatisfiedTypes().size()!=1) return false;
        var b=t.getSatisfiedTypes().getFirst();
        return originalComparable!=null && b.getDeclaration()==originalComparable && b.getVarianceOverrides().isEmpty()
                && b.getTypeArgumentList().size()==1 && b.getTypeArgumentList().getFirst().getDeclaration()==t;
    }
    private Type parameterType(org.eclipse.ceylon.model.typechecker.model.Parameter p) {
        return p.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                ? ((org.eclipse.ceylon.model.typechecker.model.Function)p.getDeclaration()).getTypedReference().getTypedParameter(p).getFullType() : p.getType();
    }
    private boolean projected(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if(!f.isToplevel() || f.getTypeParameters().size()!=2 || f.getParameterLists().size()!=2
                || f.getType().getDeclaration()!=f.getUnit().getLanguageModuleDeclaration("Comparison")) return false;
        var e=f.getTypeParameters().getFirst(); var k=f.getTypeParameters().getLast();
        if(e.isCovariant() || e.isContravariant() || e.isConstrained() || e.isDefaulted() || e.isTypeConstructor() || !selfBound(k)) return false;
        var first=f.getFirstParameterList().getParameters(); var last=f.getParameterLists().getLast().getParameters();
        if(first.size()!=1 || first.getFirst().isDefaulted() || first.getFirst().isSequenced() || last.size()!=2
                || last.stream().anyMatch(p -> p.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function || p.isDefaulted() || p.isSequenced() || p.getType().getDeclaration()!=e)) return false;
        var type=parameterType(first.getFirst());
        var inputs=f.getUnit().getCallableArgumentTypes(type);
        return type.getDeclaration()==f.getUnit().getCallableDeclaration() && !f.getUnit().isCallableVariadic(type)
                && f.getUnit().getCallableRequiredParamCount(type)==1 && inputs.size()==1
                && inputs.getFirst().getDeclaration()==e && f.getUnit().getCallableReturnType(type).getDeclaration()==k;
    }
    private void closedArgument(Type t, Node n) {
        validateGenericArgument(t,n);
        if(open(closed(t,n))) reject(n,"Generic function values and constrained calls require fully closed type arguments");
    }
    private void orderingActual(org.eclipse.ceylon.model.typechecker.model.Function f, List<Type> actuals, Node n) {
        if(numericFunction(f)) {
            for(var actual:actuals) if(!nativeType(actual)) closedArgument(actual,n);
            var protocol=(ClassOrInterface)f.getTypeParameters().getFirst().getSatisfiedTypes().getFirst().getDeclaration();
            if(nativeType(actuals.getFirst()) && nativeProtocol(protocol)) nativeView(nativeKind(actuals.getFirst()),protocol);
            else if(!exactWitness(actuals.getFirst(),protocol)) reject(n,"Arithmetic calls require an exact concrete source self-application");
            return;
        }
        if(!ordering(f) && !projected(f)) return;
        for(var actual:actuals) closedArgument(actual,n);
        var k=actuals.getLast().resolveAliases();
        if(!exactWitness(k,originalComparable))
            reject(n,"Ordering calls require an exact concrete original Comparable self-application");
    }
    private boolean comparisonValue(Type t) {
        var original=unit.getLanguageModuleDeclaration("Comparison");
        return original!=null && enumerations.containsKey(original) && t.isSubtypeOf(((org.eclipse.ceylon.model.typechecker.model.Class)original).getType());
    }
    private boolean openOrdering(Type a, Type b) {
        return orderingVariable!=null && !projectedOrdering && frames.isEmpty() && a.getDeclaration()==orderingVariable && b.getDeclaration()==orderingVariable;
    }
    private boolean equalityRefinement(Declaration d) {
        if (!(d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) || !f.isActual() || !f.isShared()
                || !(f.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Class c)
                || originalComparable==null || !exactWitness(c.getType(),originalComparable)
                || !f.getTypeParameters().isEmpty() || f.getParameterLists().size()!=1 || !f.getType().isExactly(f.getUnit().getBooleanType())) return false;
        var ps=f.getFirstParameterList().getParameters();
        var root=f.getRefinedDeclaration();
        var objectEquals=f.getUnit().getObjectDeclaration().getDirectMember("equals",null,false);
        while (root!=root.getRefinedDeclaration()) root=root.getRefinedDeclaration();
        return root==objectEquals && ps.size()==1 && !ps.getFirst().isDefaulted() && !ps.getFirst().isSequenced()
                && ps.getFirst().getType().isExactly(f.getUnit().getObjectType());
    }
    private final Set<ClassOrInterface> numericProtocols = Collections.newSetFromMap(new IdentityHashMap<>());
    private final IdentityHashMap<ClassOrInterface, Integer> numericRoles = new IdentityHashMap<>();
    private final Set<ClassOrInterface> selfProtocols = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> comparableOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> members = Collections.newSetFromMap(new IdentityHashMap<>());
    private final IdentityHashMap<Declaration, Declaration> memberRoots = new IdentityHashMap<>();
    private final Set<Declaration> sourceOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private Set<Declaration> incomingSuperParameters;
    private final IdentityHashMap<Declaration, String> storage = new IdentityHashMap<>();
    private final List<Callable> signatures = new ArrayList<>();
    private final List<Closure> closures = new ArrayList<>();
    private final List<Producer> producers = new ArrayList<>();
    private final List<ListedProducer> listedProducers=new ArrayList<>();
    private int nextProducer;
    private final IdentityHashMap<Declaration, Variable> variables = new IdentityHashMap<>();
    private final Set<Declaration> eagerMutableIntegers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<String> integerCells = new HashSet<>();
    private int nextClosure;
    private static final class Frame {
        final boolean callable;
        Reference listedEntryPayload;
        final Set<Declaration> outer = Collections.newSetFromMap(new IdentityHashMap<>());
        final IdentityHashMap<Declaration, Parameter> captured = new IdentityHashMap<>();
        final List<Declaration> captureOrder = new ArrayList<>();
        boolean owner;
        Frame(boolean callable) { this.callable = callable; }
    }
    private final Deque<Frame> frames = new ArrayDeque<>();
    private Declaration owner;
    private boolean formalOwner;
    private boolean initializerContext;
    private Kind functionResult;
    private final Deque<Loop> loops = new ArrayDeque<>();
    private record Cleanup(Frame frame, Loop enclosingLoop, Set<CaughtFailure> caughtFailures) {}
    private Cleanup cleanup;
    private int nextLoop;
    private int nextBinding;
    private int nextSnapshot;
    private final Set<Declaration> functions = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> ordinaryApplicationFunctions = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> nonReturningFunctions = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, Integer> integerVariadicFunctions = new IdentityHashMap<>();
    private final List<Function> defaultExpressions = new ArrayList<>();
    private final Set<Declaration> topLevelValues = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> nonReturningGetters = Collections.newSetFromMap(new IdentityHashMap<>());
    private VerifiedNothingGetter originalNothing;
    private VerifiedResourceProtocols originalResources;
    private boolean loweringTopLevelValue;
    private boolean sourceLibrary;
    private boolean linkedCallable;
    private LinkedIterator linkedIterator;
    private boolean linkedEmptySequence;
    private boolean linkedTuple;
    private boolean linkedEmptyOrSingleton;
    private boolean linkedSingleton;
    private boolean linkedOptionalSingleton;
    private Set<LinkedSingleton.Numeric> linkedNumericSingletons = Set.of();
    private boolean linkedSingletonMap;
    private LinkedArraySequenceSlices linkedArraySequenceSlices;
    private boolean linkedString;
    private boolean linkedListPrefix;
    private boolean linkedInternalMap;
    private boolean linkedMapSignature;
    private boolean linkedIdentitySignature;
    private LinkedSummary.Calls summaryCalls;
    private LinkedKeyViews.Calls keyViews;
    private CheckedOrderingRuntimeProduct.Slot linkedModulesGetter;
    private boolean linkedTypeParameterMaps;
    private boolean linkedMapItems;
    private boolean summaryCallbackContext;
    private final Set<Declaration> summaryParameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> summaryArrayParameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean linkedCategory;
    private boolean linkedEveryPair;
    private boolean linkedFloatAggregates;
    private boolean linkedNativeFloatAggregates;
    private boolean linkedFloatPair;
    private boolean linkedFloatDirect;
    private boolean linkedCompleteFloat;
    private boolean linkedFloatExtrema;
    private boolean linkedNativeFloatExtrema;
    private boolean linkedFloatParseResult;
    private boolean linkedFloatParser;
    private boolean linkedFloatParse;
    private boolean linkedBuilder;
    private boolean linkedFormatHelpers;
    private boolean linkedFloatFormat;
    private boolean linkedTypeMetamodel;
    private boolean linkedAppliedInterface;
    private boolean linkedEntryTuple;
    private boolean linkedIntegerParser;
    private boolean linkedCompleteInteger;
    private boolean integerFormatter;
    private IntegerParserRuntimeProduct.Checked integerParser;
    private final Set<Declaration> deferredCheckedLocals = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Reference CLOSED_TYPE = EntryTupleMetamodelProduct.CLOSED_TYPE;
    private boolean linkedFloatIndexed;
    private boolean linkedFloatArray;
    private final Set<Tree.Term> linkedFloatInputs = Collections.newSetFromMap(new IdentityHashMap<>());
    private LinkedIterable linkedIterable;
    private LinkedIterableApplication applicationIterable;
    private LinkedFloatStreams floatStreams;
    private LinkedFloatAbsence floatAbsence;
    private LinkedFloatAbsence.Generic activeFloatAbsence;
    private static final String FLOAT_ABSENT_DESCRIPTOR = "$floatAbsent";
    private static final OptionalValue REIFIED_FLOAT_BOX = new OptionalValue(Kind.FLOAT, true);
    private final Set<Declaration> floatConstructorAliases = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Term> privateSingletonRoots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> privateSingletonBindings = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean publicSingletonConstructor(Tree.InvocationExpression call) {
        return linkedSingleton && LinkedSingleton.constructor(call) && !privateSingletonRoots.contains(call)
                && (sourceLibrary || LinkedSingleton.singleton(LinkedSingleton.carrier(call.getTypeModel(), linkedOptionalSingleton))
                    || LinkedSingleton.numericSingleton(linkedTupleType(call.getTypeModel())) != null
                    || linkedString && LinkedString.SINGLETON.equals(LinkedString.carrier(call.getTypeModel(), call.getUnit())));
    }

    private Reference linkedSequenceCarrier(Type type) {
        var tuple = sourceLibrary ? linkedTupleType(type) : null;
        return tuple == null ? LinkedEmptySequence.carrier(type) : tuple;
    }

    private Reference linkedTupleType(Type type) {
        if (!linkedTuple) return null;
        var singleton = linkedSingleton ? LinkedSingleton.carrier(type, linkedOptionalSingleton, linkedNumericSingletons) : null;
        if (singleton != null) return singleton;
        if (linkedEmptyOrSingleton && LinkedEmptyOrSingleton.view(type)) return LinkedEmptyOrSingleton.RESULT;
        return LinkedTuple.integerIterator(type) ? LinkedEmptySequence.CURSOR : LinkedTuple.carrier(type);
    }

    private Reference linkedTupleReceiver(Tree.Term receiver) {
        var carrier = linkedTupleType(receiver.getTypeModel());
        if (carrier == null || sourceLibrary) return carrier;
        return switch (ungroup(receiver)) {
            case Tree.BaseMemberExpression read -> carrier.equals(bindingKinds.get(read.getDeclaration())) ? carrier : null;
            case Tree.InvocationExpression call when LinkedTuple.constructor(call) -> carrier;
            case Tree.InvocationExpression call when publicSingletonConstructor(call) -> carrier;
            case Tree.InvocationExpression call when linkedSingletonMap && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                    && LinkedSingleton.map(member) && LinkedSingleton.integerMap(call, member) -> carrier;
            case Tree.InvocationExpression call when (LinkedSingleton.singleton(carrier) || LinkedSingleton.numericSingleton(carrier) != null)
                    && call.getPrimary() instanceof Tree.BaseMemberExpression method
                    && functions.contains(method.getDeclaration()) && !privateSingletonBindings.contains(method.getDeclaration()) -> carrier;
            case Tree.InvocationExpression call when linkedEmptyOrSingleton && LinkedEmptyOrSingleton.call(call) -> carrier;
            case Tree.QualifiedMemberExpression member when linkedEmptyOrSingleton && LinkedEmptyOrSingleton.slot(member) == LinkedEmptySequence.Slot.REST
                    && LinkedEmptyOrSingleton.RESULT.equals(linkedTupleReceiver(member.getPrimary())) -> carrier;
            case Tree.QualifiedMemberExpression member when linkedOptionalSingleton
                    && LinkedSingleton.OPTIONAL_SEQUENTIAL.equals(carrier)
                    && linkedSequenceSlot(member) == LinkedEmptySequence.Slot.REST
                    && LinkedSingleton.optionalSequence(linkedTupleReceiver(member.getPrimary())) -> carrier;
            case Tree.InvocationExpression call when call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                    && linkedSequenceSlot(member) == LinkedEmptySequence.Slot.ITERATOR
                    && (publicIntegerSequence(linkedTupleReceiver(member.getPrimary()))
                        || LinkedSingleton.numericSingleton(linkedTupleReceiver(member.getPrimary())) != null) -> carrier;
            case Tree.InvocationExpression call when call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                    && floatStreamIterator(member) -> carrier;
            case Tree.InvocationExpression call when applicationIterable != null
                    && call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                    && applicationIterableIterator(member) -> carrier;
            default -> null;
        };
    }

    private LinkedEmptySequence.Slot linkedSequenceSlot(Tree.QualifiedMemberExpression member) {
        if (linkedTuple && publicIntegerCursor(linkedTupleType(member.getPrimary().getTypeModel()))
                && member.getDeclaration() == member.getUnit().getIteratorDeclaration().getDirectMember("next", null, false)
                && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp)
            return LinkedEmptySequence.Slot.NEXT;
        var tuple = linkedTuple ? LinkedTuple.slot(member) : null;
        if (tuple == null && linkedEmptyOrSingleton) tuple = LinkedEmptyOrSingleton.slot(member);
        if (tuple == null && linkedSingleton) tuple = LinkedSingleton.slot(member, linkedOptionalSingleton, linkedNumericSingletons);
        return tuple == null ? LinkedEmptySequence.slot(member) : tuple;
    }

    private boolean linkedSequenceIndexed(Tree.IndexExpression index) {
        return linkedTuple && LinkedTuple.indexed(index) || LinkedEmptySequence.indexed(index)
                || linkedSingleton && LinkedSingleton.indexed(index, linkedOptionalSingleton)
                || linkedEmptyOrSingleton && LinkedEmptyOrSingleton.indexed(index);
    }

    private boolean publicIntegerSequence(Kind kind) {
        return linkedTuple && LinkedTuple.sequence(kind) || linkedEmptyOrSingleton && LinkedEmptyOrSingleton.RESULT.equals(kind)
                || linkedSingleton && LinkedSingleton.OWNER.equals(kind)
                || linkedOptionalSingleton && LinkedSingleton.optionalSequence(kind);
    }

    private static boolean publicIntegerCursor(Kind kind) {
        return LinkedEmptySequence.CURSOR.equals(kind) || LinkedSingleton.OPTIONAL_CURSOR.equals(kind);
    }

    private boolean publicSequence(Kind kind) {
        return LinkedEmptySequence.sequence(kind) || publicIntegerSequence(kind);
    }

    private boolean widensPublicSequence(Kind source, Kind target) {
        return LinkedEmptySequence.widens(source, target) || linkedTuple && LinkedTuple.widens(source, target)
                || linkedOptionalSingleton && LinkedSingleton.widens(source, target)
                || linkedSingleton && LinkedSingleton.OWNER.equals(source) && LinkedTuple.SEQUENCE.equals(target)
                || linkedEmptyOrSingleton && LinkedEmptyOrSingleton.RESULT.equals(target)
                    && (LinkedTuple.sequence(source) || LinkedSingleton.OWNER.equals(source)
                        || LinkedEmptySequence.EMPTY.equals(source) || LinkedEmptySequence.SEQUENTIAL.equals(source));
    }

    private boolean usesLinkedEmptySlots() { return linkedEmptySequence && !libraryUnits.contains(current); }

    private boolean linkedEmptyLiteralMember(Tree.QualifiedMemberExpression member) {
        var slot = linkedSequenceSlot(member);
        return LinkedEmptySequence.slot(member) == LinkedEmptySequence.Slot.ITERATOR
                || slot != null && LinkedEmptySequence.literal(member.getPrimary());
    }

    private boolean demandsPrivateEmptyMember(Tree.QualifiedMemberExpression member) {
        var carrier = linkedSequenceCarrier(member.getPrimary().getTypeModel());
        return LinkedEmptySequence.EMPTY.equals(carrier) && !linkedEmptyLiteralMember(member)
                || LinkedEmptySequence.SEQUENTIAL.equals(carrier) && linkedSequenceSlot(member) == null;
    }

    private boolean linkedEmptyReceiver(Tree.Term receiver) {
        if (linkedTupleReceiver(receiver) != null) return true;
        var carrier = linkedSequenceCarrier(receiver.getTypeModel());
        if (carrier == null) return false;
        if (sourceLibrary || sequences == null) return true;
        if (!carrier.equals(LinkedEmptySequence.EMPTY)) return true;
        return switch (ungroup(receiver)) {
            case Tree.BaseMemberExpression read -> LinkedEmptySequence.EMPTY.equals(bindingKinds.get(read.getDeclaration()));
            case Tree.QualifiedMemberExpression member when LinkedEmptySequence.exactEmptyRest(member)
                    || linkedTuple && LinkedTuple.slot(member) == LinkedEmptySequence.Slot.REST
                    || linkedSingleton && LinkedSingleton.slot(member, linkedOptionalSingleton, linkedNumericSingletons) == LinkedEmptySequence.Slot.REST ->
                    linkedEmptyLiteralMember(member) || linkedEmptyReceiver(member.getPrimary());
            default -> false;
        };
    }
    private JavaBindings javaBindings = JavaBindings.empty();
    private CheckedUnit current;
    private Unit unit;
    private final Map<String, String> sourceTexts;
    ScalarLowering(List<Diagnostic> diagnostics) { this(diagnostics, List.of()); }
    ScalarLowering(List<Diagnostic> diagnostics, List<SourceUnit> sources) {
        this.diagnostics = diagnostics;
        var texts = new HashMap<String, String>();
        for (var source : sources) texts.put(source.sourceName(), source.source());
        sourceTexts = Map.copyOf(texts);
    }
    private void registerIntegerVariadicFunctions(List<CheckedUnit> units) {
        for (var u : units) for (var declaration : u.compilationUnit().getDeclarations()) {
            if (!(declaration instanceof Tree.AnyMethod method)) continue;
            var model = method.getDeclarationModel();
            if (!model.isToplevel() || !model.getTypeParameters().isEmpty() || model.getParameterLists().size() != 1)
                continue;
            var parameters = method.getParameterLists().getFirst().getParameters();
            if (parameters.isEmpty() || !(parameters.getLast() instanceof Tree.ValueParameterDeclaration last)
                    || !(last.getTypedDeclaration().getType() instanceof Tree.SequencedType tail)
                    || !tail.getType().getTypeModel().isExactly(method.getUnit().getIntegerType()))
                continue;
            int prefixSize = parameters.size() - 1;
            if (parameters.subList(0, prefixSize).stream().noneMatch(p -> p.getParameterModel().isDefaulted()))
                integerVariadicFunctions.put(model, prefixSize);
        }
    }
    private boolean hasPackedVariadicTail(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.BaseMemberExpression member) || call.getPositionalArgumentList() == null)
            return false;
        var prefixSize = integerVariadicFunctions.get(member.getDeclaration());
        var supplied = call.getPositionalArgumentList().getPositionalArguments();
        if (prefixSize == null || supplied.size() <= prefixSize) return false;
        var spread = finalCallSpread(call);
        return spread == null ? supplied.stream().allMatch(Tree.ListedArgument.class::isInstance)
                : supplied.size() - 1 > prefixSize && (integerSequenceSpread(spread, false)
                        || hasNonemptyVariadicSpread(call));
    }
    private boolean hasNonemptyVariadicSpread(Tree.InvocationExpression call) {
        var spread = finalCallSpread(call);
        if (spread == null) return false;
        var member = (Tree.BaseMemberExpression)call.getPrimary();
        var target = member.getDeclaration();
        var prefixSize = integerVariadicFunctions.get(target);
        return prefixSize != null && call.getPositionalArgumentList().getPositionalArguments().size() > prefixSize
                && ((org.eclipse.ceylon.model.typechecker.model.Function)target)
                        .getFirstParameterList().getParameters().getLast().isAtLeastOne()
                && integerSequenceSpread(spread, true);
    }
    private static boolean integerSequenceSpread(Tree.SpreadArgument spread, boolean nonempty) {
        var checking = spread.getUnit();
        var integer = checking.getIntegerType();
        var expected = nonempty ? checking.getSequenceType(integer) : checking.getSequentialType(integer);
        return spread.getExpression().getTypeModel().isExactly(expected);
    }
    private VerifiedFinishedUnit linkedFinished;
    private boolean linkedInteger;
    private boolean linkedByte;
    private static final Reference BYTE_BOX = new Reference(LanguageRuntime.BYTE);
    private LinkedCharacter linkedCharacter;
    private VerifiedComparisonUnit linkedComparison;
    private Declaration linkedComparisonReversed;
    private Declaration classNameHeader;
    private Declaration identityHashHeader;
    private boolean linkedJvmLeaves;
    private static final class Rejected extends RuntimeException {}
    private void reject(Node n, String text) {
        diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.UNSUPPORTED, text));
        throw new Rejected();
    }
    private <T> T required(T value) {
        if (value == null) throw new IllegalStateException("Missing semantic model after successful checking");
        return value;
    }
    // '$' is a Java identifier character, but cannot start an admitted dependency package segment.
    private String bind(Declaration d) { return bindings.computeIfAbsent(required(d), key -> "$b" + nextBinding++); }
    private Location loc(Node n) {
        if(n==null) return null;
        var t = n.getToken();
        String source = current.sourceName();
        boolean pinned = source.equals(VerifiedEntry.SOURCE) || source.equals(VerifiedComparableUnit.SOURCE) || source.equals(VerifiedComparisonUnit.SOURCE) || source.equals(VerifiedFinishedUnit.SOURCE)
                || VerifiedLanguageFunction.DESCRIPTORS.stream().anyMatch(d -> d.source().equals(source))
                || VerifiedNumericUnit.RESOURCES.stream().anyMatch(d -> d.source().equals(source))
                || VerifiedStreamUnit.RESOURCES.stream().anyMatch(d -> d.source().equals(source))
                || VerifiedArray.SOURCE.equals(source)
                || VerifiedSpan.SOURCE.equals(source) || VerifiedMeasure.SOURCE.equals(source)
                || VerifiedInitializationError.SOURCE.equals(source) || VerifiedNothingGetter.SOURCE.equals(source)
                || VerifiedResourceProtocols.protocolSource(source)
                || VerifiedSequences.PINS.stream().anyMatch(p -> p.source().equals(source))
                || VerifiedNativeNumbers.PINS.stream().anyMatch(d -> d.source().equals(source));
        return new Location(pinned && !libraryUnits.contains(current) ? "user:" + source : source, t == null ? 0 : t.getLine(),
                t == null ? 0 : t.getCharPositionInLine() + 1);
    }
    static Diagnostic diagnostic(String source, Node n, Diagnostic.Origin origin, String text) {
        var t = n == null ? null : n.getToken();
        return new Diagnostic(source, Diagnostic.Severity.ERROR, origin,
                t == null ? 0 : Math.max(0, t.getLine()),
                t == null || t.getLine() <= 0 ? 0 : t.getCharPositionInLine() + 1, text, 0);
    }
    private Reference finishedSingleton(Node n) {
        var object=singletons.get(unit.getLanguageModuleDeclaration("finished"));
        if(object==null)reject(n,"Finished singleton is unavailable");
        return references.get(object.getAnonymousClass());
    }
    private Expr finishedTest(Expr value,Type tested,boolean negative,Node n) {
        if(tested.getDeclaration()!=unit.getLanguageModuleDeclaration("Finished") || !(value.type() instanceof NextResult)) reject(n,"Only admitted next-result Finished tests are executable");
        return new FinishedTest(value,finishedSingleton(n),negative,loc(n));
    }
    private Kind caseKind(Type type, Node site) {
        return type.isSubtypeOf(unit.getNullType())?Kind.NULL:scalar(type,site);
    }
    private Kind guardViewKind(Type narrowed, Expr test, Node site) {
        if (test instanceof CaseTest check && check.tested().equals(LinkedArraySequenceSlices.SPAN_VIEWS))
            return LinkedSingleton.OPTIONAL_SEQUENCE.equals(LinkedSingleton.carrier(narrowed, true))
                    ? LinkedSingleton.OPTIONAL_SEQUENCE : check.operand().type();
        if (test instanceof CaseTest check && check.tested().equals(LinkedArraySequenceSlices.ARRAY_SEQUENCE))
            return linkedArraySequenceSlices.nominalView(narrowed) ? check.tested() : check.operand().type();
        if (test instanceof CaseTest check && check.tested().equals(LinkedEmptySequence.EMPTY)) {
            // The test narrows one saved public reference. Its Empty and complementary views
            // must both remain on public JVM types, even when private sequences are in use.
            if (LinkedEmptyOrSingleton.RESULT.equals(check.operand().type())) {
                var nonempty = LinkedTuple.carrier(narrowed);
                if (nonempty != null) return nonempty;
            }
            return LinkedEmptySequence.EMPTY.equals(linkedSequenceCarrier(narrowed))
                    ? LinkedEmptySequence.EMPTY : check.operand().type();
        }
        return caseKind(narrowed, site);
    }
    private Expr exactCaseTest(Expr value, Type input, Type tested, boolean negative, Node site) {
        if (linkedAppliedInterface && LinkedAppliedInterface.interfaceTest(tested, unit)) {
            var call = new RuntimeCall(Kind.BOOLEAN, LinkedTypeParameterMaps.METAMODEL, "isRegisteredAppliedInterface",
                    List.of(value, iteratorApplicationDescriptor(site)), loc(site));
            return negative ? new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, call, loc(site)) : call;
        }
        if (linkedArraySequenceSlices != null && site instanceof Tree.IsCondition condition && linkedArraySequenceSlices.guard(condition))
            return new CaseTest(value, LinkedArraySequenceSlices.ARRAY_SEQUENCE, false, loc(site));
        if (usesLinkedEmptySlots() && LinkedEmptySequence.sequence(value.type()) && LinkedEmptySequence.emptyTest(input, tested))
            return new CaseTest(value, LinkedEmptySequence.EMPTY, negative, loc(site));
        if (LinkedEmptyOrSingleton.RESULT.equals(value.type())) {
            if (LinkedEmptyOrSingleton.emptyTest(input, tested))
                return new CaseTest(value, LinkedEmptySequence.EMPTY, negative, loc(site));
            reject(site, "The public optional sequence supports the exact Empty case test");
        }
        if(value.type() instanceof NextResult || tested.getDeclaration()==unit.getLanguageModuleDeclaration("Finished"))
            return finishedTest(value,tested,negative,site);
        if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(input)) {
            if (integerSpan.integerRange(tested))
                return new CaseTest(value, IntegerSpanLowering.RANGE, negative, loc(site));
            if (tested.isExactly(unit.getEmptyType()))
                return new CaseTest(value, EMPTY_SEQUENCE, negative, loc(site));
            reject(site, "Integer Range type tests require the exact Range<Integer> or Empty case");
        }
        var sourceSequence = sequenceShape(input);
        var testedSequence = sequenceShape(tested);
        if (sourceSequence != null && testedSequence != null) {
            if (testedSequence.element().isNothing()) return new CaseTest(value,EMPTY_SEQUENCE,negative,loc(site));
            if (testedSequence.absence() == StreamAbsence.NONEMPTY && sourceSequence.element().isExactly(testedSequence.element()))
                return new CaseTest(value,nonemptySequenceCarrier(),negative,loc(site));
            reject(site,"Sequence type tests require the same-element nonempty case or Empty");
        }
        var shape=input.resolveAliases();
        boolean closedUnion=value.type() instanceof UnionValue || value.type() instanceof OptionalValue optional && optional.present()!=Kind.ERASED
                || value.type() instanceof OptionalReference || value.type()==Kind.NULLABLE_STRING;
        if(!closedUnion || !shape.isUnion() || unionCases(shape).stream().noneMatch(part->part.isExactly(tested)))
            reject(site,"Type tests require an exact admitted union case");
        var kind=caseKind(tested,site);
        if(numeric(kind) && runtimeUnionBox(value.type()) != kind)
            nativeViews.computeIfAbsent(kind,k->Collections.newSetFromMap(new IdentityHashMap<>()));
        return new CaseTest(value,kind,negative,loc(site));
    }
    private boolean openStreamPresent(Type type) {
        if(originalIterable==null || !type.isIntersection())return false;
        var element=originalIterable.getTypeParameters().getFirst();
        var parts=type.getSatisfiedTypes();
        return parts.size()==2 && parts.stream().anyMatch(part->part.getDeclaration()==element
                || sequenceElement(part.getDeclaration()))
            && parts.stream().anyMatch(part->part.getDeclaration()==unit.getObjectDeclaration());
    }
    private OptionalValue optionalPrimitive(Kind primitive) {
        boolean publicBox = sourceLibrary && linkedFloatExtrema && primitive == Kind.FLOAT
                || (integerParser != null || linkedMapSignature || linkedIdentitySignature) && primitive == Kind.INTEGER;
        if(numeric(primitive) && !publicBox)nativeViews.computeIfAbsent(primitive,k->Collections.newSetFromMap(new IdentityHashMap<>()));
        return new OptionalValue(primitive, publicBox);
    }
    private ReductionValue reductionValue(Type union, Node site) {
        for(var part:union.getCaseTypes()) {
            if(!(part.getDeclaration() instanceof TypeParameter p)
                    || !(p.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    || !reduction(method) || !variables.containsKey(p)) continue;
            var stream=((ClassOrInterface)method.getContainer()).getType().getSupertype(originalIterable);
            var element=stream.getTypeArgumentList().getFirst();
            var absent=stream.getTypeArgumentList().getLast();
            var partial=ModelUtil.union(List.of(p.getType(),element),unit);
            if(union.isExactly(partial))
                return new ReductionValue(variables.get(p),element(element,site),false);
            if(union.isExactly(ModelUtil.union(List.of(partial,absent),unit))
                    || selectedSequenceBody() && union.isExactly(ModelUtil.union(List.of(partial,unit.getNullType()),unit)))
                return new ReductionValue(variables.get(p),element(element,site),true);
        }
        return null;
    }
    private DefaultedElement replacementElement(Type union,Node site) {
        for(var part:union.getCaseTypes()) {
            if(!(part.getDeclaration() instanceof TypeParameter fallback)
                    || !(fallback.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    || !replacement(method) || !variables.containsKey(fallback)) continue;
            var stream=((ClassOrInterface)method.getContainer()).getType().getSupertype(originalIterable);
            var present=unit.getDefiniteType(stream.getTypeArgumentList().getFirst());
            if(union.isExactly(ModelUtil.union(List.of(fallback.getType(),present),unit)))
                return new DefaultedElement(variables.get(fallback),element(present,site));
        }
        return null;
    }
    private List<Type> unionCases(Type union) {
        var cases=union.getCaseTypes();
        var yes=unit.getTrueValueDeclaration().getType().getDeclaration();
        var no=unit.getFalseValueDeclaration().getType().getDeclaration();
        var nil=unit.getNullValueDeclaration().getType().getDeclaration();
        boolean hasTrue=false, hasFalse=false, hasNullValue=false;
        for(var part:cases) {
            hasTrue|=part.getDeclaration()==yes;
            hasFalse|=part.getDeclaration()==no;
            hasNullValue|=part.getDeclaration()==nil;
        }
        boolean fullBoolean=hasTrue && hasFalse;
        if(!fullBoolean && !hasNullValue)return cases;
        // The checker can expand cases into their enumerated singleton types.
        // The complete Boolean pair and genuine null each retain one JVM case.
        var normalized=new ArrayList<Type>();
        if(fullBoolean)normalized.add(unit.getBooleanType());
        for(var part:cases) {
            var declaration=part.getDeclaration();
            if(fullBoolean && (declaration==yes || declaration==no))continue;
            normalized.add(declaration==nil?unit.getNullType():part);
        }
        return normalized;
    }
    private UnionValue heterogeneous(List<Type> union, Node site) {
        var cases=union.stream().filter(t->!t.isSubtypeOf(unit.getNullType())).toList();
        if(cases.size()!=2)return null;
        var first=element(cases.getFirst(),site);
        var second=element(cases.getLast(),site);
        if(first==Kind.ERASED || second==Kind.ERASED || first.equals(second))
            reject(site,"Union cases require distinct closed runtime types");
        var carriers = Set.of(first, second);
        if (linkedIntegerParser && carriers.contains(Kind.INTEGER) && carriers.contains(references.get(linkedParseFailure)))
            return new UnionValue(carriers, cases.size() != union.size(), Kind.INTEGER);
        boolean runtimeFloat = linkedFloatParseResult && carriers.contains(Kind.FLOAT)
                && carriers.contains(required(references.get(linkedParseFailure)));
        return new UnionValue(carriers, cases.size() != union.size(), runtimeFloat);
    }
    private Kind scalar(Type type, Node n) {
        var t = specializedType(required(type)).resolveAliases();
        var d = required(t.getDeclaration());
        if (linkedAppliedInterface) {
            var face = LinkedAppliedInterface.carrier(t, unit);
            if (face != null) return face;
        }
        if (activeFloatAbsence != null) {
            var absent = activeFloatAbsence.absent();
            if (LinkedFloatAbsence.openResult(t, absent, unit)) return REIFIED_FLOAT_BOX;
            if (LinkedFloatAbsence.openStream(t, absent, unit)) return LinkedIterable.FLOAT;
        }
        if (linkedMapItems) {
            var face = LinkedMapItems.carrier(t, unit);
            if (face != null) return face;
        }
        if (linkedTypeParameterMaps) {
            var carrier = LinkedTypeParameterMaps.carrier(t, unit);
            if (carrier != null) return carrier;
        }
        if (linkedModulesGetter != null) {
            var face = LinkedDeclarationContainers.carrier(t, unit);
            if (face != null) return face;
        }
        if (keyViews != null) {
            var face = LinkedKeyViews.face(t, unit);
            if (face != null) return face;
        }
        if (linkedInternalMap) {
            var face = LinkedMapRuntime.face(t, unit, linkedTypeParameterMaps);
            if (face != null) return face;
            var stream = LinkedMapRuntime.stream(t, unit);
            if (stream != null && !t.getTypeArgumentList().getFirst().isExactly(unit.getCharacterType())) return stream;
        }
        if (integerFormatter && t.getDeclaration() == unit.getIterableDeclaration() && formatterStream(t)) return IntegerFormatRuntimeProduct.STREAM;
        if (linkedEntryTuple) {
            if (EntryTupleMetamodelProduct.entry(t, unit)) return EntryTupleMetamodelProduct.ENTRY_TYPE;
            if (EntryTupleMetamodelProduct.optionalEntry(t, unit)) return new OptionalReference(EntryTupleMetamodelProduct.ENTRY_TYPE);
            if (EntryTupleMetamodelProduct.pair(t, unit)) return EntryTupleMetamodelProduct.PAIR_TYPE;
            var component = EntryTupleMetamodelProduct.component(t, unit);
            if (component instanceof Reference || component instanceof OptionalReference) return component;
        }
        if (linkedTypeMetamodel && !sourceLibrary && closedMetamodelType(t)) return CLOSED_TYPE;
        if (linkedCompleteFloat && d == unit.getObjectDeclaration()) return OBJECT;
        if (summaryCalls != null && LinkedSummary.integerArray(t, unit)
                && (sourceLibrary || initializedSummaryArray(n)))
            return LinkedSummary.INTEGER_ARRAY;
        if (linkedFloatArray && LinkedFloatArray.exact(t, unit)) return LinkedFloatArray.CARRIER;
        if (linkedFloatIndexed && LinkedFloatIndex.list(t, unit)) return LinkedFloatIndex.LIST;
        if (linkedFormatHelpers && LinkedCharacterSpan.exact(t, unit)) return LinkedCharacterSpan.CARRIER;
        if (linkedBuilder && LinkedStringBuilder.exact(t, unit)) return LinkedStringBuilder.CARRIER;
        if (linkedString) {
            var carrier = LinkedString.carrier(t, unit);
            if (carrier != null) return carrier;
        }
        if (linkedEveryPair && sourceLibrary) {
            var carrier = LinkedPairs.iterable(t, unit);
            if (carrier != null) return carrier;
        }
        if (linkedIterable != null) {
            var shared = linkedIterable.carrier(t);
            if (shared != null && (sourceLibrary
                    || floatStreams != null && floatStreams.publicBinding(n) && !libraryUnits.contains(current) && LinkedIterable.floatTransport(shared))) return shared;
        }
        if (usesLinkedEmptySlots()) {
            var singleton = linkedSingleton ? LinkedSingleton.carrier(t, linkedOptionalSingleton, linkedNumericSingletons) : null;
            if ((LinkedSingleton.singleton(singleton) || LinkedSingleton.numericSingleton(singleton) != null)
                    && !privateSingletonSite(n)) return singleton;
            if (sourceLibrary && LinkedSingleton.numericCursor(singleton) != null) return singleton;
            var shared = linkedSequenceCarrier(t);
            if (shared != null && (!shared.equals(LinkedEmptySequence.EMPTY) || sourceLibrary || sequences == null)) return shared;
        }
        if (originalResources != null && d == originalResources.throwable()) return ThrowableValue.PRESENT;
        if (hasEntryOwner(t)) return entryKind(t, n);
        if (singletonOwner(d)) {
            if (!singletonPayloads.contains(singletonPayload(t, n.getUnit())))
                reject(n, "Singleton requires a constructed exact Integer, String or String? item");
            return references.get(originalIterable);
        }
        if (hasTupleOwner(t, unit)) {
            tupleShape(t, n);
            return FIXED_TUPLE;
        }
        if (integerSpan != null && integerSpan.integerRange(t)) return IntegerSpanLowering.RANGE;
        if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(t)) return RANGE_OR_EMPTY;
        var sequence = sequenceShape(t);
        if (sequence != null) {
            if (!t.getVarianceOverrides().isEmpty()) reject(n, "Sequence applications require an exact element type");
            if (!sequence.element().isNothing()) element(sequence.element(),n);
            return SEQUENTIAL;
        }
        if (selectedSequenceBody() && t.isNothing()) return Kind.BOTTOM;
        if ((insideSubsequenceBody() || insideOriginalSequenceBody()) && t.isIntersection() && t.isSubtypeOf(unit.getNullType())) return Kind.NULL;
        if (sequenceElement(d)) return Kind.ERASED;
        if (sequences != null && (d == sequences.arraySequence().declaration() || d == sequences.list().declaration())
                && !selectedSequenceBody())
            reject(n, "Executable sequence types require Sequential, Sequence or Empty");
        if(openStreamPresent(t))return Kind.ERASED;
        if(t.isUnion()) {
            var cases=unionCases(t);var finished=unit.getLanguageModuleDeclaration("Finished");
            if(cases.stream().anyMatch(c->c.getDeclaration()==finished)) {
                var payload=org.eclipse.ceylon.model.typechecker.model.ModelUtil.union(cases.stream().filter(c->c.getDeclaration()!=finished).toList(),unit);
                var element = streamElement(payload, n);
                var transport = LinkedSingleton.Numeric.forPrimitive(element);
                return sourceLibrary && transport != null && linkedNumericSingletons.contains(transport)
                        ? transport.next : nextResult(element);
            }
            if(originalIterable!=null && cases.size()==2
                    && cases.stream().anyMatch(c->c.getDeclaration()==originalIterable.getTypeParameters().getFirst())
                    && cases.stream().anyMatch(c->c.getDeclaration()==originalIterable.getTypeParameters().getLast() || c.isExactly(unit.getNullType())))
                return OPEN_STREAM_OPTIONAL;
            if (sequences != null && cases.size() == 2 && cases.stream().anyMatch(c -> sequenceElement(c.getDeclaration()))
                    && cases.stream().anyMatch(c -> c.isExactly(unit.getNullType()))) return OPEN_STREAM_OPTIONAL;
            var reduction=reductionValue(t,n);
            if(reduction!=null)return reduction;
            var replacement=replacementElement(t,n);
            if(replacement!=null)return replacement;
            if(t.isExactly(unit.getOptionalType(unit.getBooleanType())))return optionalPrimitive(Kind.BOOLEAN);
            if(cases.size()==2 && cases.stream().anyMatch(c->c.isSubtypeOf(unit.getNullType()))) {
                var present=cases.stream().filter(c->!c.isSubtypeOf(unit.getNullType())).findFirst().orElseThrow();
                if (originalResources != null && present.getDeclaration() == originalResources.throwable())
                    return ThrowableValue.OPTIONAL;
                if (hasTupleOwner(present, unit)) {
                    if (!optionalFixedPair(present, unit))
                        reject(n, "Optional fixed Tuple transport requires [String,Integer]? or [Integer,Integer?]?");
                    return OPTIONAL_FIXED_TUPLE;
                }
                if(present.isExactly(unit.getBooleanType()))return optionalPrimitive(Kind.BOOLEAN);
                if(present.isExactly(unit.getIntegerType()))return optionalPrimitive(Kind.INTEGER);
                if(linkedCharacter != null && present.getDeclaration() == linkedCharacter.character)
                    return optionalPrimitive(Kind.CHARACTER);
                if(language(present.getDeclaration(),"Byte"))return optionalPrimitive(Kind.BYTE);
                if(nativeNumbers!=null && present.getDeclaration()==nativeNumbers.floating())return optionalPrimitive(Kind.FLOAT);
                if(references.containsKey(present.getDeclaration()) && present.getTypeArgumentList().isEmpty()
                    && present.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class c && !c.isAbstract() && !c.isAnonymous())
                    return optionalReferences.computeIfAbsent(references.get(c),OptionalReference::new);
            }
        }
        if (d == unit.getCallableDeclaration()) return callable(t, n);
        if (d instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter)
            return variables.containsKey(d) ? variables.get(d) : Kind.ERASED;
        if (linkedCharacter != null && d == linkedCharacter.character) return Kind.CHARACTER;
        if (linkedCharacter != null && linkedCharacter.application(t)) return linkedCharacter.protocols.get(d);
        if (references.containsKey(d)) {
            validateApplication(t, n);
            return references.get(d);
        }
        if (d == unit.getIntegerDeclaration()) return Kind.INTEGER;
        if (d == unit.getNullDeclaration() || d == unit.getNullValueDeclaration().getType().getDeclaration()) return Kind.NULL;
        if (language(d,"Byte")) return Kind.BYTE;
        if (nativeNumbers!=null && d==nativeNumbers.floating()) return Kind.FLOAT;
        if (d == unit.getStringDeclaration()) return Kind.STRING;
        if (nullableString(t, unit)) return Kind.NULLABLE_STRING;
        if (booleanType(t)) return Kind.BOOLEAN;
        if(t.isUnion()) {
            var union=heterogeneous(unionCases(t),n);
            if(union!=null)return union;
        }
        reject(n, "Unsupported JVM scalar type: " + t.asString());
        throw new AssertionError();
    }
    private static boolean nullableString(Type type, Unit unit) {
        return type.isExactly(unit.getOptionalType(unit.getStringType()))
                || type.isUnion() && type.getCaseTypes().stream().anyMatch(c -> c.resolveAliases().getDeclaration() == unit.getStringDeclaration())
                    && type.getCaseTypes().stream().allMatch(c -> {
                        var declaration = c.resolveAliases().getDeclaration();
                        return declaration == unit.getStringDeclaration() || declaration == unit.getNullDeclaration()
                                || declaration == unit.getNullValueDeclaration().getType().getDeclaration();
                    });
    }

    private boolean entryCallbackHelper(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return originalEntry != null && !parameter.isDefaulted() && !parameter.isSequenced()
                && parameter.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function owner
                && owner.isToplevel() && functions.contains(owner) && owner.getTypeParameters().isEmpty()
                && owner.getParameterLists().size() == 1;
    }
    private boolean entryConstructorParameter(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return entryCallbackHelper(parameter) && entryConstructorType(parameterType(parameter));
    }
    private boolean entryConstructorType(Type type) {
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty()) return false;
        var result = unit.getCallableReturnType(callable);
        return hasEntryOwner(result) && result.isExactly(unit.getEntryType(unit.getStringType(), unit.getIntegerType()))
                && unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(unit.getStringType(), unit.getIntegerType()), null, -1));
    }
    private Callable entryConstructorSignature(Type type, Node site) {
        var result = unit.getCallableReturnType(type);
        return signature(new Logical(entryKind(result, site), List.of()),
                unit.getCallableArgumentTypes(type).stream().map(input -> closed(input, site)).toList(), site);
    }

    private boolean entryMemberParameter(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return entryCallbackHelper(parameter) && entryMemberInput(parameterType(parameter)) != null;
    }
    private Type entryMemberInput(Type type) {
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return null;
        var parameters = unit.getCallableArgumentTypes(callable);
        if (parameters.size() != 1) return null;
        var input = parameters.getFirst().resolveAliases();
        if (!admittedEntry(input)
                || !unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(input), null, -1)))
            return null;
        var result = unit.getCallableReturnType(callable);
        return input.getTypeArgumentList().stream().anyMatch(component -> sameEntryComponent(result, component))
                ? input : null;
    }
    private Callable entryMemberSignature(Type type, Type input, Node site) {
        return signature(closed(unit.getCallableReturnType(type), site),
                List.of(new Logical(entryKind(input, site), List.of())), site);
    }

    // Identity has a distinct logical kind and is admitted only at this bounded parameter site.
    private Kind parameterKind(org.eclipse.ceylon.model.typechecker.model.Parameter p, Node n) {
        if (summaryParameters.contains(p.getModel())) return LinkedMapRuntime.ITERABLE;
        if (summaryArrayParameters.contains(p.getModel())) return LinkedSummary.INTEGER_ARRAY;
        var floatView = namedFloatView(p.getModel(), parameterType(p));
        if (floatView != null) return floatView;
        var linked = applicationIterable == null ? null : applicationIterable.parameter(p.getModel());
        if (linked != null) return linked;
        if (privateSingletonBindings.contains(p.getModel())) return references.get(originalIterable);
        if (!sourceLibrary && p.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                && !p.isDefaulted() && !p.isSequenced()) {
            var failure = caughtFailure(p.getType());
            if (failure != null) return failure;
        }
        if (entryConstructorParameter(p)) return entryConstructorSignature(parameterType(p), n);
        if (entryMemberParameter(p)) {
            var type = parameterType(p);
            return entryMemberSignature(type, entryMemberInput(type), n);
        }
        if (sequenceSliceSlot(p.getDeclaration()) || sequenceQuerySlot(p.getDeclaration())) return Kind.INTEGER;
        if (p.isSequenced() && p.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f && comparing(f)) return callbackPack(f,n);
        if (p.getType().resolveAliases().isExactly(unit.getIdentifiableType())) {
            if (!(p.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f)
                    || !f.isToplevel() || !f.getTypeParameters().isEmpty() || f.getParameterLists().size() != 1
                    || p.isDefaulted() || p.isSequenced())
                reject(n, "Identifiable requires a direct non-generic single-list top-level parameter");
            return Identity.IDENTIFIABLE;
        }
        if (p.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f && equalityRefinement(f)) return Kind.ERASED;
        if(p.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid())
            return signature(new Logical(Kind.VOID,List.of()),unit.getCallableArgumentTypes(parameterType(p)).stream().map(t->closed(t,n)).toList(),n);
        return scalar(parameterType(p), n);
    }
    private Kind appliedParameter(org.eclipse.ceylon.model.typechecker.model.Parameter parameter,Type type,Node site) {
        var floatView = namedFloatView(parameter.getModel(), type);
        if (floatView != null) return floatView;
        var linked = applicationIterable == null ? null : applicationIterable.parameter(parameter.getModel());
        if (linked != null) return linked;
        if (privateSingletonBindings.contains(parameter.getModel())) return references.get(originalIterable);
        if(parameter.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid())
            return signature(new Logical(Kind.VOID,List.of()),unit.getCallableArgumentTypes(type).stream().map(t->closed(t,site)).toList(),site);
        return scalar(type,site);
    }
    private boolean identityValue(Expr value) {
        return value.type() == Identity.IDENTIFIABLE
                || value.type() instanceof Reference r
                    && referenceModels.get(r) instanceof org.eclipse.ceylon.model.typechecker.model.Class c
                    && c.getType().isSubtypeOf(unit.getIdentifiableType());
    }
    private CaughtFailure caughtFailure(Type type) {
        return type == null ? null : caughtFailure(type.resolveAliases().getDeclaration());
    }
    private CaughtFailure caughtFailure(Declaration declaration) {
        if (declaration == null) return null;
        if (language(declaration, "OverflowException")) return CaughtFailure.OVERFLOW;
        if (language(declaration, "AssertionError")) return CaughtFailure.ASSERTION;
        return null;
    }
    private Logical closed(Type type, Node n) {
        var t = specializedType(required(type)).resolveAliases();
        var k = scalar(t, n);
        if (entryApplications.containsKey(k)) reject(n, "Entry callable signatures require direct typed top-level helpers");
        if (k == FIXED_TUPLE || k.equals(OPTIONAL_FIXED_TUPLE))
            reject(n, "Fixed Tuple callable signatures require direct typed helpers");
        var sequence = sequenceShape(t);
        if (sequence != null && !LinkedEmptySequence.sequence(k)) {
            return closedSequence(sequence, n);
        }
        if ((k == Kind.ERASED && !openStreamPresent(t)
                && !sequenceElement(t.getDeclaration())
                && !(t.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p && streamProtocol((Declaration)p.getContainer()))))
            reject(n, "Callable signatures/captures require admitted types");
        var arguments = new ArrayList<Logical>();
        var projections = new ArrayList<Projection>();
        if (k instanceof Reference) {
            var typeArguments=t.getTypeArgumentList();
            int count=t.getDeclaration()==originalIterable ? 1 : typeArguments.size();
            for (int i=0;i<count;i++) {
                var argument = typeArguments.get(i);
                var positions = streamProtocol(t.getDeclaration()) ? streamPairPositions(argument, unit) : null;
                if (positions != null)
                    arguments.add(new Logical(FIXED_TUPLE, positions.stream().map(position -> closed(position, n)).toList()));
                else if (k.equals(CLOSED_TYPE)) arguments.add(new Logical(argument.isNothing() ? Kind.BOTTOM : Kind.ERASED, List.of()));
                else arguments.add((sequences != null && t.getDeclaration()==originalIterator || usesLinkedEmptySlots()
                        && linkedSequenceCarrier(t) != null) && argument.isNothing()
                        ? new Logical(Kind.BOTTOM, List.of()) : closed(argument,n));
            }
            // Keep use-site projections in the logical identity, independently of
            // the erased reference carrier. This also applies recursively inside
            // callable inputs/results and generic-to-generic substitutions.
            for (var parameter : t.getDeclaration().getTypeParameters()) {
                var variance = t.getVarianceOverrides().get(parameter);
                projections.add(variance == null ? Projection.INVARIANT
                        : variance == org.eclipse.ceylon.model.typechecker.model.SiteVariance.IN ? Projection.IN : Projection.OUT);
            }
        }
        var booleanDomain = k != Kind.BOOLEAN ? BooleanDomain.GENERAL
                : t.isExactly(unit.getTrueValueDeclaration().getType()) ? BooleanDomain.TRUE
                : t.isExactly(unit.getFalseValueDeclaration().getType()) ? BooleanDomain.FALSE : BooleanDomain.GENERAL;
        // Open Element and Element&Object share an Object carrier but remain distinct.
        var absence=StreamAbsence.NONE;
        if(t.getDeclaration()==originalIterable) {
            var absent=t.getTypeArgumentList().getLast();
            absence=nonemptyStream(t) ? StreamAbsence.NONEMPTY
                : absent.isExactly(unit.getNullType()) ? StreamAbsence.MAY_BE_EMPTY : StreamAbsence.OPEN;
        }
        return new Logical(k, arguments, projections, booleanDomain,openStreamPresent(t),absence);
    }
    private Logical closedSequence(SequenceShape sequence, Node n) {
        var payload = sequence.element().isNothing() ? new Logical(Kind.BOTTOM, List.of()) : closed(sequence.element(), n);
        return new Logical(SEQUENTIAL, List.of(payload), List.of(Projection.INVARIANT), BooleanDomain.GENERAL, false, sequence.absence());
    }
    private boolean binaryCallableSite(Node n) {
        if(n instanceof Tree.AttributeDeclaration attribute && attribute.getSpecifierOrInitializerExpression()!=null)
            return binaryCallableSite(ungroup(attribute.getSpecifierOrInitializerExpression().getExpression()));
        if(n instanceof Tree.StaticMemberOrTypeExpression member) {
            var declaration=member.getDeclaration();
            return binarySet(declaration) || bindingKinds.get(declaration) instanceof Callable c && c.defaultBit();
        }
        return false;
    }
    private boolean voidInvocation(Tree.Term term) {
        if(!(ungroup(term) instanceof Tree.InvocationExpression call) || !(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member))return false;
        return member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function function && function.isDeclaredVoid()
            || bindingKinds.get(member.getDeclaration()) instanceof Callable signature && signature.result().carrier()==Kind.VOID;
    }
    private boolean voidCallableSite(Node n) {
        if(n instanceof Tree.AttributeDeclaration a && a.getSpecifierOrInitializerExpression()!=null) return voidCallableSite(ungroup(a.getSpecifierOrInitializerExpression().getExpression()));
        return n instanceof Tree.FunctionArgument lambda && (lambda.getDeclarationModel().isDeclaredVoid() || lambda.getExpression()!=null && voidInvocation(lambda.getExpression()))
            || n instanceof Tree.Parameter parameter && parameter.getParameterModel().getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid()
            || n instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid();
    }
    private Callable callable(Type t, Node n) {
        if (summaryCallbackContext) {
            var signature = LinkedSummary.callback(t, unit, sourceLibrary && linkedMapSignature);
            if (signature != null) return signature;
        }
        if (linkedEveryPair) {
            var signature = LinkedCallable.binarySignature(t, unit);
            if (signature != null) return signature;
        }
        if (sourceLibrary) {
            var signature = sourceLibraryCallable(t);
            if (!linkedCallable || signature == null)
                reject(n, "Source libraries require an admitted fixed-unary Integer runtime callable");
            return signature;
        }
        var tuple = required(unit.getCallableTuple(t));
        var types = unit.getCallableArgumentTypes(t);
        // Nothing-input callbacks have declared inputs but no inhabitable argument tuple.
        if (emptyPredicateType(t) || emptyComparatorType(t)) return nothingInputSignature(t, n);
        boolean defaultBit=unit.getCallableRequiredParamCount(t)==1 && types.size()==2 && binaryCallableSite(n);
        if (unit.isCallableVariadic(t) || !defaultBit && unit.getCallableRequiredParamCount(t) != types.size()
                || unit.getTupleMaximumLength(tuple) != types.size())
            reject(n, "Callables require one finite required positional signature");
        var parameters = types.stream().map(a -> closed(a, n)).toList();
        var resultType=unit.getCallableReturnType(t);
        var result = resultType.isExactly(unit.getAnythingType()) && voidCallableSite(n)
            ? new Logical(Kind.VOID,List.of()) : closed(resultType, n);
        if(defaultBit) {
            for(var signature:signatures) if(signature.defaultBit() && signature.result().equals(result) && signature.parameters().equals(parameters)) return signature;
            var signature=new Callable("$sig"+signatures.size(),result,parameters,true);signatures.add(signature);return signature;
        }
        return signature(result, parameters, n);
    }
    private boolean emptyPredicateType(Type type) {
        return emptyInputCallback(type, 1) && unit.getCallableReturnType(type).isExactly(unit.getBooleanType());
    }
    private boolean emptyComparatorType(Type type) {
        return emptyInputCallback(type, 2)
                && unit.getCallableReturnType(type).getDeclaration() == unit.getLanguageModuleDeclaration("Comparison");
    }
    private boolean compatibleSortCallback(Tree.Expression argument, Type expected) {
        return expected.getDeclaration() == unit.getCallableDeclaration()
                && unit.getCallableReturnType(expected).getDeclaration() == unit.getLanguageModuleDeclaration("Comparison")
                && unit.getCallableArgumentTypes(expected).size() == 2
                && argument.getTypeModel().isSubtypeOf(expected);
    }
    private boolean emptyInputCallback(Type type, int arity) {
        if (sequences == null || type.getDeclaration() != unit.getCallableDeclaration()
                || unit.isCallableVariadic(type) || unit.getCallableRequiredParamCount(type) != arity) return false;
        var inputs = unit.getCallableArgumentTypes(type);
        return inputs.size() == arity && inputs.stream().allMatch(Type::isNothing);
    }
    private static boolean rangedPrefix(Callable from, Callable to) {
        int arity = to.parameters().size();
        if (!from.ranged() || to.ranged() || to.defaultBit() || !from.acceptsArity(arity)
                || !from.result().equals(to.result())) return false;
        for (int i = 0; i < arity; i++) {
            var offered = to.parameters().get(i);
            var accepted = from.parameters().get(i);
            if (!offered.equals(accepted) && !(LinkedString.OPTIONAL_CHARACTER.equals(accepted.carrier())
                    && (offered.carrier() == Kind.CHARACTER || offered.carrier() == Kind.NULL))) return false;
        }
        return true;
    }

    private Callable signature(Logical result, List<Logical> parameters, Node n) {
        return signature(result, parameters, parameters.size(), n);
    }

    private Callable signature(Logical result, List<Logical> parameters, int requiredArity, Node n) {
        // A private interface instance method has at most 254 JVM argument slots.
        if (parameters.stream().mapToInt(a -> numeric(a.carrier()) && a.carrier()!=Kind.BYTE ? 2 : 1).sum() > 254)
            reject(n, "Callable signature exceeds JVM parameter-slot limit");
        for (var signature : signatures)
            if (!signature.defaultBit() && signature.requiredArity() == requiredArity && !emptyCollectValues.contains(signature)
                    && signature.result().equals(result) && signature.parameters().equals(parameters)) return signature;
        var signature = new Callable("$sig" + signatures.size(), result, parameters, false, requiredArity);
        signatures.add(signature); return signature;
    }
    private Expr localRead(Declaration d, Node n) {
        if (bindingKinds.get(d) instanceof CallbackPack && (!readingPack || frames.peek()!=packBody))
            reject(n,"Listed callback pack is only available to direct traversal in its retained stage");
        // Older source equality refinements have an erased ABI-only input.
        if (d instanceof TypedDeclaration typed && typed.getType().isExactly(unit.getObjectType())
                && bindingKinds.get(d) != OBJECT) reject(n, "Object refinement inputs cannot be inspected or transported");
        for (var frame : frames) if (frame.outer.contains(d)) {
            boolean mutable = d instanceof Value v && v.isVariable();
            if (mutable && (!frame.callable || !eagerMutableIntegers.contains(d)))
                reject(n, "Mutable lexical capture is unsupported");
            var capturedType = d instanceof org.eclipse.ceylon.model.typechecker.model.Function f && f.isParameter()
                    ? parameterType(f.getInitializerParameter())
                    : ((org.eclipse.ceylon.model.typechecker.model.TypedDeclaration)d).getType();
            var k = required(bindingKinds.get(d));
            if (!(k instanceof CallbackPack) && !(k instanceof Callable callable && callable.ranged())
                    && !k.equals(frame.listedEntryPayload)
                    && !provenListCarrier(capturedType, k) && !emptyCollectValues.contains(k))
                closed(capturedType, n);
            if (d instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed && typed.hasUncheckedNullType())
                reject(n, "Unchecked nullable capture is unsupported");
            if (!frame.captured.containsKey(d)) {
                String name = bind(d);
                if (mutable) integerCells.add(name);
                frame.captured.put(d, new Parameter(mutable ? IntegerCell.INSTANCE : k, name));
                frame.captureOrder.add(d);
            }
        }
        return new LocalRead(required(bindingKinds.get(d)), bind(d), loc(n));
    }
    private static boolean isListed(Tree.SequenceEnumeration n) {
        return n.getSequencedArgument()!=null && !n.getSequencedArgument().getPositionalArguments().isEmpty()
            && n.getSequencedArgument().getPositionalArguments().getFirst() instanceof Tree.ListedArgument;
    }
    private Type normalizedStreamElement(Type type) {
        var resolved=type.resolveAliases();
        if(resolved.isUnion())return ModelUtil.union(unionCases(resolved),unit);
        return resolved.getDeclaration()==unit.getNullValueDeclaration().getType().getDeclaration()
            ? unit.getNullType() : resolved;
    }
    private boolean sameSequenceElement(Type source, Type destination) {
        if (hasEntryOwner(source) && hasEntryOwner(destination)) return sameEntryType(source, destination);
        return normalizedStreamElement(source).isExactly(normalizedStreamElement(destination));
    }
    private Expr enumeration(Tree.SequenceEnumeration n) {
        if(isListed(n)) return producerFrame(frame -> listed(n,frame));
        return producerFrame(frame -> comprehension(n,frame));
    }
    private Expr producerFrame(java.util.function.Function<Frame,Expr> operation) {
        var frame=new Frame(false);frame.outer.addAll(bindingKinds.keySet());frames.push(frame);
        var savedLoops=new ArrayDeque<>(loops);loops.clear();
        boolean savedInitializer=initializerContext;initializerContext=false;
        var savedBindings=new IdentityHashMap<>(bindingKinds);
        viewScopes.push(new ArrayList<>());
        try {
            return operation.apply(frame);
        } finally {
            viewScopes.pop().forEach(Runnable::run);
            frames.pop();bindingKinds.clear();bindingKinds.putAll(savedBindings);loops.clear();loops.addAll(savedLoops);initializerContext=savedInitializer;
        }
    }
    private record ProducerCaptures(List<Parameter> fields,List<Expr> values) {}
    private ProducerCaptures producerCaptures(Frame frame,Node n) {
        var fields=new ArrayList<>(frame.captureOrder.stream().map(frame.captured::get).toList());
        var values=new ArrayList<Expr>();
        for(var d:frame.captureOrder)values.add(new LocalRead(bindingKinds.get(d),bind(d),loc(n)));
        if(frame.owner) {
            fields.add(new Parameter(references.get(owner),"$owner"));values.add(new ThisExpr(references.get(owner),loc(n)));
        }
        if(fields.stream().mapToInt(p->numeric(p.type()) && p.type()!=Kind.BYTE?2:1).sum()>254)
            reject(n,"Producer capture exceeds JVM constructor parameter-slot limit");
        return new ProducerCaptures(fields,values);
    }
    private Kind yieldedElement(Type type,Node site) {
        return projectionVariable!=null && type.resolveAliases().getDeclaration()==projectionVariable
            ? required(variables.get(projectionVariable)) : element(type,site);
    }
    private Expr listed(Tree.SequenceEnumeration n,Frame frame) {
        var result=specializedType(n.getTypeModel()).getSupertype(originalIterable);
        if(result==null || !result.getTypeArgumentList().getLast().isNothing())
            reject(n,"Listed literals require the checked nonempty Iterable type");
        var element = normalizedStreamElement(result.getTypeArgumentList().getFirst());
        var positions = streamPairPositions(element, unit);
        boolean entry = hasEntryOwner(element);
        var payload = positions != null ? FIXED_TUPLE : entry ? entryKind(element, n) : yieldedElement(element, n);
        if (entry) frame.listedEntryPayload = (Reference) payload;
        var yielded=new ArrayList<Expr>();
        for(var item:n.getSequencedArgument().getPositionalArguments()) {
            var expression=((Tree.ListedArgument)item).getExpression();
            if ((positions != null || entry) && !specializedType(ungroup(expression).getTypeModel()).isExactly(element))
                reject(expression, entry ? "Listed Entry elements require the exact checked key and item types"
                        : "Listed pair elements require the exact checked positional types");
            var value=expr(expression);
            consume(value,payload,expression);
            yielded.add(boundary(value,nextResult(payload),expression));
        }
        var captures=producerCaptures(frame,n);
        var name="$producer"+nextProducer++;
        listedProducers.add(new ListedProducer(name,references.get(originalIterable),references.get(originalIterator),
            memberBinding(originalIterable.getDirectMember("iterator",null,false)),
            memberBinding(originalIterator.getDirectMember("next",null,false)),finishedSingleton(n),
            captures.fields(),frame.owner,yielded,loc(n)));
        return new ConstructExpr(references.get(originalIterable),name,captures.values(),loc(n));
    }
    private Expr comprehension(Tree.SequenceEnumeration n,Frame frame) {
        var comprehension=(Tree.Comprehension)n.getSequencedArgument().getPositionalArguments().getFirst();
        var generator=(Tree.ForComprehensionClause)comprehension.getInitialComprehensionClause();
        var iterator=(Tree.ValueIterator)generator.getForIterator();
        var input=iterator.getSpecifierExpression().getExpression();
        boolean ownedIndexes = selectedSequenceBody() && owner == sequences.list().declaration()
                && n == sequences.indexesWhere().comprehension();
        var sourceType=input.getTypeModel().resolveAliases();
        var applied=sourceType.getSupertype(originalIterable);
        if (applied == null)
            reject(input,"Comprehension requires an exact admitted Iterable source");
        Expr initialization;
        if (ownedIndexes) {
            initialization = expr(sequences.indexesWhere().size());
        } else {
            if (array != null && sourceType.getDeclaration() == array.declaration())
                reject(input, "Array supports direct traversal");
            var source = expr(input);
            if (!admittedTraversalSource(sourceType, source))
                reject(input,"Comprehension requires an exact admitted Iterable source");
            initialization = new MemberCall(references.get(originalIterator), source,
                    memberBinding(originalIterable.getDirectMember("iterator",null,false)), List.of(), loc(input));
        }
        streamApplication(applied,input);
        var inputType=applied.getTypeArgumentList().getFirst();
        var payload=element(inputType,input);
        var resultType=n.getTypeModel().getSupertype(originalIterable);
        if(resultType==null)reject(n,"Comprehension requires an Iterable result");
        streamApplication(resultType,n);
        if ((nonemptyStream(applied) || nonemptyStream(resultType)) && !chainedComprehensionSources.contains(input))
            reject(n,"Nonempty stream comprehensions are unsupported");
        var resultElement=resultType.getTypeArgumentList().getFirst();
        var outputPayload=yieldedElement(resultElement,n);
        if(!(owner==originalIterable && libraryUnits.contains(current)) && inputType.getDeclaration() instanceof TypeParameter)
            reject(n,"User comprehensions require closed source elements");
        var name="$producer"+nextProducer++;
        var variable=iterator.getVariable();annotations(variable,false);
        var declaration=variable.getDeclarationModel();
        if(declaration.isVariable() || !declaration.getType().isExactly(inputType))reject(variable,"Comprehension binding requires its exact immutable element");
        bindingKinds.put(declaration,payload);
        var element=new Parameter(payload,bind(declaration));
        var recovery=boundary(new LocalRead(ownedIndexes ? Kind.INTEGER : nextResult(payload),"$pulled",loc(variable)),payload,variable);
        Tree.ComprehensionClause rest=generator.getComprehensionClause();
        Expr guard=null;
        Capture presence=null;
        if(rest instanceof Tree.IfComprehensionClause conditional) {
            var conditions=conditional.getConditionList();
            if(conditions.getConditions().getFirst() instanceof Tree.ExistsCondition exists)
                presence=existsCapture(exists);
            else guard=condition(conditions);
            if (ownedIndexes) guard = expr(((Tree.BooleanCondition) conditions.getConditions().getLast()).getExpression());
            rest=conditional.getComprehensionClause();
        }
        var expression=((Tree.ExpressionComprehensionClause)rest).getExpression();
        if(!expression.getTypeModel().isExactly(resultElement))reject(expression,"Comprehension result requires its exact logical yield type");
        // Admit the final logical element, independently of internal producer expressions.
        var yielded=boundary(expr(expression),nextResult(outputPayload),expression);
        var captures=producerCaptures(frame,n);
        producers.add(new Producer(name,references.get(originalIterable),references.get(originalIterator),
            memberBinding(originalIterable.getDirectMember("iterator",null,false)),memberBinding(originalIterator.getDirectMember("next",null,false)),
            finishedSingleton(n),captures.fields(),frame.owner,ownedIndexes ? ProducerSource.OWNED_INDEXES : ProducerSource.ITERATOR,
            initialization,element,recovery,guard,presence,yielded,loc(n),closed(applied,input),closed(resultType,n)));
        return new ConstructExpr(references.get(originalIterable),name,captures.values(),loc(n));
    }
    private Expr lambda(Tree.FunctionArgument n) { return lambda(n,null,false); }
    private Expr lambda(Tree.FunctionArgument n,Callable context,boolean nullableStreamContext) {
        return lambda(n, context, nullableStreamContext, null);
    }
    private Expr lambda(Tree.FunctionArgument n, Callable context, boolean nullableStreamContext, Type entryInput) {
        if (n.getParameterLists().size() != 1 || n.getTypeParameterList() != null) reject(n, "Lambda requires one required non-generic list");
        var checked=n.getTypeModel();
        if(context==null && unit.getCallableReturnType(checked).isSubtypeOf(unit.getNullType()))
            reject(n,"An all-null lambda requires a stream callback context");
        // Inline nullable stream callbacks can return only null. They still
        // need the exact checked inputs and the contextual result carrier.
        boolean impossibleInput = context != null && !context.parameters().isEmpty()
                && context.parameters().stream().allMatch(input -> input.carrier() == Kind.BOTTOM)
                && emptyInputCallback(checked, context.parameters().size());
        Callable inferredSignature = null;
        if (entryInput != null) inferredSignature = entryMemberSignature(checked, entryInput, n);
        else if (activeZip != null && n == activeZip.callback()) inferredSignature = zipCallbackSignature(checked, n);
        else if (impossibleInput) inferredSignature = nothingInputSignature(checked, n);
        else if (!nullableStreamContext || !nullableStreamResult(context.result().carrier())
                || !unit.getCallableReturnType(checked).isExactly(unit.getNullType()))
            inferredSignature = (Callable) scalar(checked, n);
        if(context!=null) {
            var inputs=inferredSignature!=null ? inferredSignature.parameters()
                : unit.getCallableArgumentTypes(checked).stream().map(t->closed(t,n)).toList();
            if(!inputs.equals(context.parameters()))reject(n,"Generic callback inputs require exact logical signatures");
        }
        var signature=context==null ? inferredSignature : context;
        String name = "$closure" + nextClosure++;
        var frame = new Frame(true); frame.outer.addAll(bindingKinds.keySet()); frames.push(frame);
        var savedResult = functionResult; var savedLoops = new ArrayDeque<>(loops);
        boolean savedInitializer = initializerContext;
        functionResult = signature.result().carrier(); loops.clear(); initializerContext = false;
        try {
            var parameters = new ArrayList<Parameter>();
            for (var p : n.getParameterLists().getFirst().getParameters()) {
                boolean inferred=p instanceof Tree.InitializerParameter && owner==originalIterable && libraryUnits.contains(current);
                if (!(p instanceof Tree.ValueParameterDeclaration) && !inferred) reject(p, "Lambda parameters must be inline typed values");
                var pm = required(p.getParameterModel());
                if(!inferred) {
                    var td = ((Tree.ValueParameterDeclaration)p).getTypedDeclaration(); annotations(td,false);
                    if (td.getType() instanceof Tree.ValueModifier || td.getType() instanceof Tree.FunctionModifier
                        || td.getAnnotationList() != null && !td.getAnnotationList().getAnnotations().isEmpty())
                        reject(p, "Lambda parameters require explicit inline types without modifiers");
                }
                if (pm.isDefaulted() || pm.isSequenced()) reject(p, "Lambda parameters must be required");
                var input = signature.parameters().get(parameters.size()).carrier();
                // The verified Empty predicate signature already represents its uninhabited input.
                Kind k;
                if (entryInput != null) k = entryKind(specializedType(pm.getType()).resolveAliases(), p);
                else if (LinkedCallable.binary(signature) && input == Kind.ERASED && pm.getType().isExactly(unit.getAnythingType()))
                    k = input;
                else k = input == Kind.BOTTOM && pm.getType().isNothing() ? input : closed(pm.getType(), p).carrier();
                bindingKinds.put(pm.getModel(), k); parameters.add(new Parameter(k, bind(pm.getModel())));
            }
            List<Statement> body;
            if (n.getExpression() != null) {
                var term=n.getExpression().getTerm();
                var value = functionResult==Kind.VOID && term instanceof Tree.InvocationExpression call?call(call,true):expr(n.getExpression());
                if(functionResult!=Kind.VOID)consume(value,functionResult,n);
                body = List.of(stmt(functionResult==Kind.VOID?"eval":"return", null, null, convertResult(value,functionResult,n), List.of(), List.of(), n));
            } else body = block(n.getBlock());
            var fields = new ArrayList<>(frame.captureOrder.stream().map(frame.captured::get).toList());
            var values = new ArrayList<>(captureArguments(fields, loc(n)));
            if (frame.owner) {
                fields.add(new Parameter(references.get(owner), "$owner"));
                values.add(new ThisExpr(references.get(owner), loc(n)));
            }
            if (fields.stream().mapToInt(p -> numeric(p.type()) && p.type()!=Kind.BYTE ? 2 : 1).sum() > 254)
                reject(n, "Closure capture exceeds JVM constructor parameter-slot limit");
            if (sourceLibrary && (!(owner instanceof org.eclipse.ceylon.model.typechecker.model.Class)
                    || !LinkedCallable.nativeSignature(signature)))
                reject(n, linkedEveryPair ? "Runtime closures require an admitted native callable in a source library class or object"
                        : "Runtime closures require an admitted fixed-unary Integer function in a source library class or object");
            closures.add(new Closure(name, signature, fields,
                    new Function("$invoke", functionResult, parameters, body, loc(n)), frame.owner, loc(n),
                    sourceLibrary ? required(references.get(owner)) : null));
            return new ConstructExpr(signature, name, values, loc(n));
        } finally {
            frames.pop(); functionResult = savedResult; loops.clear(); loops.addAll(savedLoops); initializerContext = savedInitializer;
        }
    }
    private List<Expr> captureArguments(List<Parameter> captures, Location at) {
        return captures.stream().<Expr>map(c -> new LocalRead(c.type(), c.binding(), at)).toList();
    }
    private Expr reference(org.eclipse.ceylon.model.typechecker.model.Function f, Expr receiver, Tree.Term n) {
        return reference(f, receiver, n.getTypeModel(), receiver == null ? null : memberReceiverType(n), n);
    }
    private Expr reference(org.eclipse.ceylon.model.typechecker.model.Function f, Expr receiver,
            Type callableType, Type receiverType, Tree.Term n) {
        if (nonReturningFunctions.contains(f))
            reject(n, "Nothing-result function values are unsupported");
        if (pairedStreams.containsKey(f))
            reject(n, pairedOperation(f) + " requires a direct call");
        if (unzipOwner(f) != null) reject(n, f.getName() + " requires a direct call");
        if (receiver == null && ordinaryApplicationFunctions.contains(f)
                && f.getFirstParameterList().getParameters().stream().anyMatch(org.eclipse.ceylon.model.typechecker.model.Parameter::isDefaulted)
                && n instanceof Tree.StaticMemberOrTypeExpression member)
            return defaultedReference(member, f, false);
        if (f.isDeclaredVoid() && !f.getTypeParameters().isEmpty() || !f.getTypeParameters().isEmpty() && !genericMember(f) && (receiver!=null || !f.isToplevel())
                || receiver != null && f.getParameterLists().size() != 1)
            reject(n, "Function references require non-generic non-void required signatures");
        for (var p : f.getFirstParameterList().getParameters())
            if (p.isDefaulted() && !binarySet(f) || p.isSequenced()) reject(n, "Function references require required parameters");
        if (receiver != null && !f.isShared()) reject(n, "Bound references require shared methods");
        if (receiver != null) {
            checkStreamSlotReceiver(f, receiver, n);
            var shape = sequenceShape(receiverType, receiver);
            var logical = shape != null && listType(receiverType, sequences) ? closedSequence(shape, n) : closed(receiverType, n);
            if (open(logical)) reject(n, "Open bound receivers are unsupported");
        }
        if(!f.getTypeParameters().isEmpty()) {
            if(!(n instanceof Tree.StaticMemberOrTypeExpression member) || !(member.getTypeArguments() instanceof Tree.TypeArgumentList)
                    || member.getTypeArguments().getTypeModels().size()!=f.getTypeParameters().size()
                    || member.getTarget().getDeclaration()!=f) reject(n,"Generic function values require explicit complete type arguments");
            var member=(Tree.StaticMemberOrTypeExpression)n;
            if(genericMember(f))memberActuals(f,member.getTarget().getTypeArgumentList(),n);
            else for(var t:member.getTarget().getTypeArgumentList()) if(!numericFunction(f) || !nativeType(t)) closedArgument(t,n);
            orderingActual(f,member.getTarget().getTypeArgumentList(),n);
            if(!member.getTarget().getFullType().isExactly(n.getTypeModel())) reject(n,"Function value requires its exact substituted signature");
        }
        var resultType = unit.getCallableReturnType(callableType);
        var signature = receiver != null && sequenceListResultSlot(root(f)) && listType(resultType, sequences)
                ? signature(closedSequence(new SequenceShape(resultType.getTypeArgumentList().getFirst(), StreamAbsence.MAY_BE_EMPTY), n),
                        unit.getCallableArgumentTypes(callableType).stream().map(type -> closed(type, n)).toList(), n)
                : (Callable) scalar(callableType, n);
        if(elementAccess(f) && (!(n instanceof Tree.StaticMemberOrTypeExpression m)
                || !m.getTarget().getFullType().isExactly(n.getTypeModel())))
            reject(n,"Stream method values require their exact substituted signatures");
        if(open(new Logical(signature,List.of()))) reject(n,"Function values require closed signatures");
        var parameters = new ArrayList<Parameter>(); var args = new ArrayList<Expr>();
        if (receiver != null) args.add(new LocalRead(receiver.type(), "$receiver", loc(n)));
        for (int i = 0; i < signature.parameters().size(); i++) {
            var k = signature.parameters().get(i).carrier();
            parameters.add(new Parameter(k, "$arg" + i));
            var input=new LocalRead(k, "$arg" + i, loc(n));
            var physical = receiver == null ? parameterKind(f.getFirstParameterList().getParameters().get(i), n)
                    : memberParameterKind(f, i, n);
            args.add(boundary(input, physical, n));
        }
        if (sequences != null && reduction(f)) args.add(reductionNullability((Tree.StaticMemberOrTypeExpression)n));
        if (sequenceMethod(f) || selectionMethod(f)) args.add(sequenceNullability((Tree.StaticMemberOrTypeExpression)n));
        Kind rawKind = receiver == null ? functionResult(f, 1, n) : memberResult(f,n);
        Expr value = receiver == null ? topLevelCall(f, rawKind, args, n, n)
                : new MemberCall(rawKind, sequenceSlotReceiver(root(f), args.getFirst(), n), memberBinding(f),
                        args.subList(1, args.size()), loc(n));
        value = receiver != null && sequenceIndexSearchSlot(root(f))
                ? sequenceIndexResult(value, signature.result().carrier(), n)
                : boundary(value, signature.result().carrier(), n);
        consume(value, signature.result().carrier(), n);
        return fixedClosure(signature, receiver, parameters, value, n);
    }

    private Expr fixedClosure(Callable signature, Expr receiver, List<Parameter> parameters, Expr value, Tree.Term site) {
        String name = "$closure" + nextClosure++;
        var result = signature.result().carrier();
        var captures = receiver == null ? List.<Parameter>of() : List.of(new Parameter(receiver.type(), "$receiver"));
        var body = stmt(result == Kind.VOID ? "eval" : "return", null, null, value, List.of(), List.of(), site);
        closures.add(new Closure(name, signature, captures,
                new Function("$invoke", result, parameters, List.of(body), loc(site)), false, loc(site)));
        return new ConstructExpr(signature, name, receiver == null ? List.of() : List.of(receiver), loc(site));
    }

    private Expr fixedClosure(Callable signature, Expr receiver,
            java.util.function.Function<List<Expr>, Expr> invoke, Tree.Term site) {
        var parameters = new ArrayList<Parameter>();
        var inputs = new ArrayList<Expr>();
        for (var parameter : signature.parameters()) {
            var kind = parameter.carrier();
            var name = "$arg" + parameters.size();
            parameters.add(new Parameter(kind, name));
            inputs.add(new LocalRead(kind, name, loc(site)));
        }
        return fixedClosure(signature, receiver, parameters, invoke.apply(inputs), site);
    }
    private boolean protocolMember(Declaration declaration) {
        return declaration.getContainer() instanceof ClassOrInterface c && selfProtocols.contains(c);
    }
    /** A finite identity check of P<in T> given T satisfies P<T>; never expands its bound. */
    private boolean selfProtocol(ClassOrInterface model) {
        if (!(model instanceof org.eclipse.ceylon.model.typechecker.model.Interface)
                || !model.isToplevel() || !model.getSatisfiedTypes().isEmpty()
                || model.getTypeParameters().size() != 1 || model.getCaseTypes() != null) return false;
        var t = model.getTypeParameters().getFirst();
        if (!t.isContravariant() || t.isDefaulted() || t.isTypeConstructor()
                || t.getCaseTypes() != null || t.getSatisfiedTypes().size() != 1) return false;
        var bound = t.getSatisfiedTypes().getFirst();
        if (bound.getDeclaration() != model || !bound.getVarianceOverrides().isEmpty()
                || bound.getTypeArgumentList().size() != 1 || bound.getTypeArgumentList().getFirst().getDeclaration() != t) return false;
        int formals = 0;
        for (var member : model.getMembers()) {
            if (member == t) continue;
            if (!(member instanceof org.eclipse.ceylon.model.typechecker.model.Function f)
                    || !f.isShared() || f.isActual() || !f.getTypeParameters().isEmpty()
                    || f.getParameterLists().size() != 1 || f.getFirstParameterList().getParameters().size() != 1) return false;
            var p = f.getFirstParameterList().getParameters().getFirst();
            if (p.isDefaulted() || p.isSequenced() || p.getType().getDeclaration() != t) return false;
            if (f.isFormal()) {
                var result = f.getType();
                if (!references.containsKey(result.getDeclaration()) || !result.getTypeArgumentList().isEmpty()) return false;
                formals++;
            } else if (!f.isDefault() || !f.getType().isExactly(model.getUnit().getBooleanType())) return false;
        }
        return formals == 1;
    }
    /** Bounded invariant self hierarchy: root, inverse-root, disjoint two-parent numeric. */
    private int numericRole(ClassOrInterface model, Set<ClassOrInterface> visiting) {
        if (arithmeticOwners.containsValue(model)) return 5;
        if (numericRoles.containsKey(model)) return numericRoles.get(model);
        if (!visiting.add(model)) return 0;
        try {
            if (!(model instanceof org.eclipse.ceylon.model.typechecker.model.Interface) || !model.isToplevel()
                    || model.getTypeParameters().size()!=1 || !references.containsKey(model)) return 0;
            var t=model.getTypeParameters().getFirst();
            if(t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor()
                    || t.getCaseTypes()!=null && !t.getCaseTypes().isEmpty()
                    || t.getSatisfiedTypes().size()!=1 || t.getSelfTypedDeclaration()!=model
                    || model.getSelfType()==null || model.getSelfType().getDeclaration()!=t
                    || model.getCaseTypes()==null || model.getCaseTypes().size()!=1
                    || model.getCaseTypes().getFirst().getDeclaration()!=t) return 0;
            var bound=t.getSatisfiedTypes().getFirst();
            if(bound.getDeclaration()!=model || bound.getTypeArgumentList().size()!=1
                    || bound.getTypeArgumentList().getFirst().getDeclaration()!=t || !bound.getVarianceOverrides().isEmpty()) return 0;
            if(numberRole(model,t,visiting)) { numericRoles.put(model,4); return 4; }
            int methods=0, defaults=0, getters=0;
            for(var m:model.getMembers()) {
                if(m==t) continue;
                if(!m.isShared() || m.isActual()) return 0;
                if(m instanceof org.eclipse.ceylon.model.typechecker.model.Function f) {
                    if(!f.getTypeParameters().isEmpty() || f.getParameterLists().size()!=1 || f.getType().getDeclaration()!=t) return 0;
                    var ps=f.getFirstParameterList().getParameters();
                    if(ps.size()!=1 || ps.getFirst().isDefaulted() || ps.getFirst().isSequenced() || ps.getFirst().getType().getDeclaration()!=t) return 0;
                    if(f.isFormal()) methods++; else if(f.isDefault()) defaults++; else return 0;
                } else if(m instanceof Value v && v.isFormal() && !v.isVariable() && v.getType().getDeclaration()==t) getters++;
                else return 0;
            }
            var roles=new ArrayList<Integer>();
            for(var parent:model.getSatisfiedTypes()) {
                if(!(parent.getDeclaration() instanceof ClassOrInterface c) || parent.getTypeArgumentList().size()!=1
                        || parent.getTypeArgumentList().getFirst().getDeclaration()!=t || !parent.getVarianceOverrides().isEmpty()) return 0;
                roles.add(numericRole(c,visiting));
            }
            int role=roles.isEmpty() && methods==1 && defaults==0 && getters==0 ? 1
                    : roles.equals(List.of(1)) && methods==0 && defaults==1 && getters==1 ? 2
                    : roles.size()==2 && roles.contains(1) && roles.contains(2) && methods==1 && defaults==0 && getters==0 ? 3 : 0;
            if(role!=0) numericRoles.put(model,role);
            return role;
        } finally { visiting.remove(model); }
    }
    private boolean numberRole(ClassOrInterface model, org.eclipse.ceylon.model.typechecker.model.TypeParameter t, Set<ClassOrInterface> visiting) {
        var edges=model.getSatisfiedTypes();
        if(edges.size()!=2 || originalComparable==null) return false;
        boolean numeric=false, comparable=false;
        for(var edge:edges) {
            if(edge.getTypeArgumentList().size()!=1 || edge.getTypeArgumentList().getFirst().getDeclaration()!=t || !edge.getVarianceOverrides().isEmpty()) return false;
            if(edge.getDeclaration()==originalComparable) comparable=true;
            else if(edge.getDeclaration()==arithmeticOwners.get("Numeric")) numeric=true;
            else return false;
        }
        if(!numeric || !comparable) return false;
        int bools=0,selfs=0,ints=0,selfDefault=0,intDefault=0,compare=0;
        for(var member:model.getMembers()) {
            if(member==t) continue;
            if(!member.isShared()) return false;
            if(member instanceof Value v && !v.isVariable() && !v.isActual()) {
                var result=v.getType().getDeclaration();
                if(v.isFormal() && result==model.getUnit().getBooleanDeclaration()) bools++;
                else if(v.isFormal() && result==t) selfs++;
                else if(v.isDefault() && result==t) selfDefault++;
                else if(v.isDefault() && result==model.getUnit().getIntegerDeclaration()) intDefault++;
                else return false;
            } else if(member instanceof org.eclipse.ceylon.model.typechecker.model.Function f) {
                if(!f.getTypeParameters().isEmpty() || f.getParameterLists().size()!=1 || f.getFirstParameterList().getParameters().size()!=1) return false;
                var p=f.getFirstParameterList().getParameters().getFirst();
                if(p.isDefaulted() || p.isSequenced()) return false;
                if(f.isFormal() && !f.isActual() && f.getType().getDeclaration()==t && p.getType().getDeclaration()==model.getUnit().getIntegerDeclaration()) ints++;
                else if(f.isDefault() && f.isActual() && f.getRefinedDeclaration()==originalComparable.getDirectMember("compare",null,false)
                    && f.getType().getDeclaration()==model.getUnit().getLanguageModuleDeclaration("Comparison") && p.getType().getDeclaration()==t) compare++;
                else return false;
            } else return false;
        }
        return bools==2 && selfs==2 && ints==3 && selfDefault==1 && intDefault==1 && compare==1;
    }
    private int selfPosition(ClassOrInterface protocol) {
        return protocol.getSelfType()==null?0:protocol.getTypeParameters().indexOf(protocol.getSelfType().getDeclaration());
    }
    private Type selfArgument(Type application) {
        return application.getTypeArgumentList().get(selfPosition((ClassOrInterface)application.getDeclaration()));
    }
    private boolean exactWitness(Type actual, ClassOrInterface protocol) {
        if(!nativeType(actual) && !directSelf(actual)) return false;
        var applied=actual.getSupertype(protocol);
        return applied!=null && applied.getVarianceOverrides().isEmpty() && selfArgument(applied).isExactly(actual);
    }
    private boolean numericFunction(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if(!f.isToplevel() || f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1) return false;
        var t=f.getTypeParameters().getFirst();
        if(t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor()
                || t.getCaseTypes()!=null && !t.getCaseTypes().isEmpty() || t.getSatisfiedTypes().size()!=1) return false;
        var b=t.getSatisfiedTypes().getFirst(); var ps=f.getFirstParameterList().getParameters();
        return numericProtocols.contains(b.getDeclaration()) && b.getVarianceOverrides().isEmpty()
                && b.getTypeArgumentList().size()==1 && b.getTypeArgumentList().getFirst().getDeclaration()==t
                && f.getType().getDeclaration()==t && ps.size()==2
                && ps.stream().allMatch(p -> !p.isDefaulted() && !p.isSequenced() && p.getType().getDeclaration()==t);
    }
    private boolean directSelf(Type type) {
        var t = type.resolveAliases();
        if (!(t.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class c)
                || !references.containsKey(c) || c.isAbstract() || c.isAnonymous() || !c.getTypeParameters().isEmpty()) return false;
        return c.getSatisfiedTypes().stream().anyMatch(s -> selfProtocols.contains(s.getDeclaration())
                && selfArgument(s).isExactly(t));
    }
    private void validateApplication(Type type, Node n) {
        var t = required(type).resolveAliases();
        var declaration = required(t.getDeclaration());
        if (!references.containsKey(declaration)) reject(n, "Generic arguments require non-null admitted source references");
        if(streamProtocol(declaration)) { streamApplication(t,n);return; }
        if (array != null && declaration == array.declaration()) {
            if (t.getTypeArgumentList().size() != 1 || !t.getVarianceOverrides().isEmpty())
                reject(n, "Array requires an exact invariant element type");
            element(t.getTypeArgumentList().getFirst(), n);
            return;
        }
        var parameters = ((org.eclipse.ceylon.model.typechecker.model.ClassOrInterface)declaration).getTypeParameters();
        var arguments = t.getTypeArgumentList();
        if (parameters.size() != arguments.size()) reject(n, "Generic source application requires all type arguments");
        if (selfProtocols.contains(declaration)) {
            if (!t.getVarianceOverrides().isEmpty()) reject(n, "Protocol projections are unsupported");
            var protocol=(ClassOrInterface)declaration;
            var argument = selfArgument(t).resolveAliases();
            if (argument.getDeclaration() == parameters.get(selfPosition(protocol))
                    || argument.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p
                        && p.getContainer() instanceof ClassOrInterface c && numericProtocols.contains(c)
                        && c.getType().getSupertype(protocol)!=null && c.getType().getSupertype(protocol).isExactly(t)) return;
            if (!exactWitness(argument,protocol) || !argument.getSupertype(protocol).isExactly(t))
                reject(n, "Protocol applications require an exact concrete direct self-application");
            if (nativeType(argument) && !linkedNumericProtocols.floatApplication(t)
                    && !linkedNumericProtocols.integerApplication(t)) nativeView(nativeKind(argument), protocol);
        }
        for (var argument : arguments) if(!selfProtocols.contains(declaration) || !nativeType(argument)) validateGenericArgument(argument, n);
    }
    private void validateGenericArgument(Type type, Node n) {
        var t = required(type).resolveAliases();
        var declaration = required(t.getDeclaration());
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter
                || declaration == unit.getStringDeclaration()) return;
        if (!references.containsKey(declaration)) reject(n, "Generic arguments require non-null admitted source references");
        validateApplication(t, n);
    }
    private void validateTypeParameters(org.eclipse.ceylon.model.typechecker.model.Generic declaration, Node n) {
        if (declaration instanceof ClassOrInterface c && (selfProtocols.contains(c) || streamProtocol(c))) return;
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function f && (ordering(f) || projected(f) || numericFunction(f))) return;
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function f && replacement(f)) return;
        var libraryOwner = declaration instanceof ClassOrInterface c && !sourceOwners.contains(c) ? c : null;
        for (var parameter : declaration.getTypeParameters()) {
            if (parameter.isDefaulted() || parameter.isConstrained() || parameter.isTypeConstructor())
                reject(n, "Generic defaults, constraints and higher-kinded parameters are unsupported");
            if (libraryOwner != null && (parameter.isContravariant()
                    || parameter.isCovariant() && libraryOwner instanceof org.eclipse.ceylon.model.typechecker.model.Class))
                reject(n, "Variance is unsupported on this library owner");
        }
    }
    private boolean booleanType(Type t) { return booleanType(t, unit); }
    private boolean booleanType(Type t, Unit unit) {
        var d = t.resolveAliases().getDeclaration();
        return d == unit.getBooleanDeclaration()
                || d == unit.getTrueValueDeclaration().getType().getDeclaration()
                || d == unit.getFalseValueDeclaration().getType().getDeclaration()
                || t.isUnion() && !t.getCaseTypes().isEmpty() && t.getCaseTypes().stream().allMatch(c -> booleanType(c, unit));
    }
    private boolean language(Declaration d, String name) { return d == unit.getLanguageModuleDeclaration(name); }
    private Declaration metamodelDeclaration(String packageName, String name) {
        var languageModule = unit.getPackage().getModule().getLanguageModule();
        return languageModule.getDirectPackage(packageName).getDirectMember(name, null, false);
    }

    private boolean closedMetamodelType(Type type) {
        if (linkedAppliedInterface && LinkedAppliedInterface.closedType(type, unit)) return true;
        var closed = type.resolveAliases();
        if (closed.getDeclaration() != metamodelDeclaration("ceylon.language.meta.model", "Type")
                || !closed.getVarianceOverrides().isEmpty()) return false;
        var argument = closed.getTypeArgumentList().getFirst();
        return argument.isNothing() || argument.isAnything();
    }

    private boolean allowedImport(Declaration d) {
        if (linkedAppliedInterface && LinkedAppliedInterface.importable(d, unit)) return true;
        if (linkedMapItems && LinkedMapItems.importable(d, unit)) return true;
        if (linkedTypeParameterMaps && LinkedTypeParameterMaps.importable(d, unit)) return true;
        if (linkedModulesGetter != null && LinkedDeclarationContainers.importable(d, unit)) return true;
        if (linkedEntryTuple && (d == metamodelDeclaration("ceylon.language.meta.model", "Type")
                || d == metamodelDeclaration("ceylon.language.meta.model", "TypeArgument")
                || d == metamodelDeclaration("ceylon.language.meta.declaration", "Variance"))) return true;
        if (linkedIntegerParser && IntegerParserRuntimeProduct.admittedDeclaration(d, unit)) return true;
        if (linkedCompleteInteger && (IntegerFormatRuntimeProduct.admittedDeclaration(d, unit)
                || IntegerCompleteRuntimeProduct.aggregate(d, unit))) return true;
        if (linkedTypeMetamodel && !sourceLibrary && (d == metamodelDeclaration("ceylon.language.meta", "typeLiteral")
                || d == metamodelDeclaration("ceylon.language.meta.model", "Type"))) return true;
        if (linkedCompleteFloat && (d == unit.getObjectDeclaration()
                || FloatDirectRuntimeProduct.staticDeclaration(d, unit))) return true;
        if (floatStreams != null && (d == originalIterable || d == originalIterator
                || d == unit.getNullDeclaration() || d == unit.getNothingDeclaration())) return true;
        if (linkedBuilder && LinkedStringBuilder.importable(d, unit)) return true;
        if (linkedFloatArray && d == unit.getArrayDeclaration()) return true;
        if (linkedFloatIndexed && d == unit.getListDeclaration()) return true;
        if (linkedEmptySequence && LinkedEmptySequence.languageOwner(d, unit)) return true;
        if (sequences != null && (d == sequences.arraySequence().declaration() || d == sequences.list().declaration()))
            return false;
        return (linkedFinished != null && d == classNameHeader) || nativeDeclaration(d, identityHashHeader)
                || linkedCharacter != null && (d == linkedCharacter.character || linkedCharacter.protocols.containsKey(d))
                || linkedOptionalBooleanParser != null && d == linkedOptionalBooleanParser
                || linkedFloatParse && LinkedFloatParseResult.nullableParser(d, unit)
                || linkedFloatFormat && d == unit.getLanguageModuleDeclaration("formatFloat")
                || !sourceLibrary && caughtFailure(d) != null
                || originalResources != null && d == originalResources.throwable()
                || originalEntry != null && d == originalEntry.declaration()
                || singletonOwner(d)
                || sequences != null && d == sequences.emptyObject().syntax().getDeclarationModel()
                || javaBindings.isOwner(d) || functions.contains(d) || topLevelValues.contains(d)
                || references.containsKey(d) || singletons.containsKey(d) || linkedRuntimeObjects.containsKey(d) || List.of("Byte", "Integer", "Float", "infinity", "Boolean", "String", "true", "false",
                "Identifiable", "print", "shared", "variable", "null", "actual", "formal", "default").stream().anyMatch(name -> language(d, name));
    }
    private void annotations(Tree.Declaration n, boolean function) {
        annotations(n, function ? Set.of("shared") : Set.of("variable"));
    }
    private void annotations(Tree.Declaration n, Set<String> allowed) {
        var list = n.getAnnotationList();
        if (integerParser != null || list == null || comparableOwners.contains(n) || comparisonOwners.contains(n) || streamMetadata.contains(n)
                || originalResources != null && originalResources.ownsMetadata(n)) return;
        if (metadataSites.contains(n) && libraryMetadata(metadataOwners.get(n).declaration().getName())) return;
        boolean verified = metadataSites.contains(n) && (n == metadataOwners.get(n).method() || list.getAnonymousAnnotation()!=null);
        boolean finished = finishedOwners.contains(n);
        if (list.getAnonymousAnnotation() != null && !verified && !finished) reject(list, "Documentation annotations are outside JVM scalar scope");
        if (verified && (list.getAnonymousAnnotation() == null
                || list.getAnonymousAnnotation().getStringLiteral() == null
                || list.getAnonymousAnnotation().getStringTemplate() != null
                || list.getAnnotations().size() != (n == metadataOwners.get(n).method() ? 3 : 0)))
            reject(list, "Unexpected metadata shape in verified library declaration");
        boolean identityOwner = verified && metadataOwners.get(n).declaration().getName().equals("identical");
        for (var a : list.getAnnotations()) {
            if (finished && (a == list.getAnnotations().get(0) || a == list.getAnnotations().get(1))) continue;
            if (identityOwner && n == metadataOwners.get(n).method() && verifiedIdentitySee(a)) continue;
            if (verified && n == metadataOwners.get(n).method() && a.getPrimary() instanceof Tree.BaseMemberExpression metadata
                    && (language(metadata.getDeclaration(), "tagged") || !identityOwner && language(metadata.getDeclaration(), "since"))
                    && a.getNamedArgumentList() == null && a.getPositionalArgumentList() != null
                    && a.getPositionalArgumentList().getPositionalArguments().size() == 1
                    && a.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg
                    && arg.getExpression().getTerm() instanceof Tree.StringLiteral literal
                    && literal.getToken().getText().equals(language(metadata.getDeclaration(), "tagged")
                            ? identityOwner ? "\"Comparisons\"" : "\"Functions\"" : "\"1.1.0\"")) continue;
            if (!(a.getPrimary() instanceof Tree.BaseMemberExpression m)
                    || !allowed.stream().anyMatch(name -> language(m.getDeclaration(), name))
                    || a.getPositionalArgumentList() == null
                    || !a.getPositionalArgumentList().getPositionalArguments().isEmpty()
                    || a.getNamedArgumentList() != null)
                reject(a, "Unsupported annotation for JVM scalar declaration");
        }
    }
    private static Tree.FunctionLiteral identitySeeTarget(Tree.Annotation a) {
        if (a.getPrimary() instanceof Tree.BaseMemberExpression m
                && m.getDeclaration() == a.getUnit().getLanguageModuleDeclaration("see")
                && a.getNamedArgumentList() == null && a.getPositionalArgumentList() != null
                && a.getPositionalArgumentList().getPositionalArguments().size() == 1
                && a.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument arg
                && arg.getExpression().getTerm() instanceof Tree.FunctionLiteral literal
                && literal.getDeclaration() == a.getUnit().getLanguageModuleDeclaration("identityHash")) return literal;
        return null;
    }
    private static boolean verifiedIdentitySee(Tree.Annotation a) { return identitySeeTarget(a) != null; }
    private static void addDocumentation(Tree.Declaration site, Set<Node> nodes) {
        var doc = site.getAnnotationList().getAnonymousAnnotation();
        nodes.add(doc);
        doc.visit(new Visitor() {
            @Override public void visit(Tree.DocLink link) { nodes.add(link); }
        });
    }
    private void selectFinished(TypecheckResult checked, List<CheckedUnit> units) {
        var candidate = checked.executableFinishedUnit();
        if (candidate == null) return;
        boolean[] selected = {!streamBodies.isEmpty()};
        var base = candidate.baseDeclaration();
        var value = candidate.valueDeclaration();
        for (var u : checked.units()) u.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.StaticMemberOrTypeExpression n) {
                if (n.getDeclaration() == value || n.getDeclaration() == base) selected[0] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.QualifiedMemberExpression n) {
                if (linkedEmptySequence && linkedSequenceSlot(n) == LinkedEmptySequence.Slot.NEXT) selected[0] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.BaseType n) {
                if (n.getDeclarationModel() == base || n.getDeclarationModel() == candidate.singleton().getAnonymousClass())
                    selected[0] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.ImportMemberOrType n) {
                if (n.getDeclarationModel() == value || n.getDeclarationModel() == base) selected[0] = true;
                super.visit(n);
            }
        }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Finished selection failed", e); }));
        if (!selected[0]) return;
        libraryUnits.add(candidate.unit());
        finishedOwners.add(candidate.base());
        finishedOwners.add(candidate.singleton());
        Set<Node> metadata = Collections.newSetFromMap(new IdentityHashMap<>());
        addDocumentation(candidate.base(), metadata);
        addDocumentation(candidate.singleton(), metadata);
        metadata.addAll(candidate.iteratorTargets());
        syntax(candidate.unit().compilationUnit(), candidate.unit().sourceName(), metadata, diagnostics);
        units.add(candidate.unit());
    }
    private final Map<String, ClassOrInterface> arithmeticOwners = new HashMap<>();
    private LinkedNumericProtocols linkedNumericProtocols = LinkedNumericProtocols.NONE;
    private Reference linkedNumericSlot(Declaration slot) {
        return linkedNumericProtocols.memberOwner(slot) == null ? null : references.get(slot.getContainer());
    }
    private static boolean libraryMetadata(String name) {
        return VerifiedLanguageFunction.naturalOrderName(name) || VerifiedLanguageFunction.projectedName(name)
                || VerifiedLanguageFunction.arithmeticName(name) || name.equals("comparing")
                || VerifiedLanguageFunction.streamName(name) || VerifiedLanguageFunction.pairedStreamName(name)
                || name.equals("unzipEntries") || name.equals("unzipPairs");
    }
    private void selectNumeric(TypecheckResult checked, List<CheckedUnit> units) {
        Set<Declaration> demand=Collections.newSetFromMap(new IdentityHashMap<>());
        var candidates=checked.executableNumericUnits();
        for(var u:List.copyOf(units)) visitDemand(u, new Visitor(){
            @Override public void visit(Tree.AnnotationList n) {}
            @Override public void visit(Tree.BaseType n){
                if (linkedCharacter == null || !linkedCharacter.application(n.getTypeModel()))
                    demand.add(n.getDeclarationModel());
                super.visit(n);
            }
            @Override public void visit(Tree.ImportMemberOrType n){
                if (linkedCharacter == null || !linkedCharacter.protocols.containsKey(n.getDeclarationModel()))
                    demand.add(n.getDeclarationModel());
                super.visit(n);
            }
            @Override public void visit(Tree.StaticMemberOrTypeExpression n){
                if (linkedCharacter == null || !(n instanceof Tree.QualifiedMemberExpression member)
                        || !linkedCharacter.application(member.getPrimary().getTypeModel()))
                    demand.add(n.getDeclaration());
                super.visit(n);
            }
        });
        boolean changed;
        do {
            changed=false;
            for(var candidate:candidates) if(candidate.metadataOwners().stream().anyMatch(d->demand.contains(d.getDeclarationModel()))) {
                if(demand.add(candidate.declaration())) changed=true;
                for(var parent:candidate.declaration().getSatisfiedTypes()) if(demand.add(parent.getDeclaration())) changed=true;
                for(var parameter:candidate.declaration().getTypeParameters()) for(var bound:parameter.getSatisfiedTypes())
                    if(demand.add(bound.getDeclaration())) changed=true;
            }
        } while(changed);
        for(var candidate:candidates) if(demand.contains(candidate.declaration())) {
            libraryUnits.add(candidate.unit()); comparableOwners.addAll(candidate.metadataOwners());
            arithmeticOwners.put(candidate.declaration().getName(),candidate.declaration());
            syntax(candidate.unit().compilationUnit(),candidate.unit().sourceName(),candidate.metadata(),diagnostics);
            units.add(candidate.unit());
        }
    }
    Application lower(TypecheckResult checked, EntryPoint entry) {
        return lower(checked, entry, null);
    }
    Application lowerLibrary(TypecheckResult checked, LanguageRuntime runtime, LinkedIterator iterator,
                             LinkedArraySequenceSlices slices, Set<Tree.Declaration> staticForwarders) {
        sourceLibrary = true;
        this.staticForwarders = staticForwarders;
        linkedIterator = iterator;
        linkedArraySequenceSlices = slices;
        return lower(checked, null, runtime);
    }
    private void selectNothing(TypecheckResult checked, List<CheckedUnit> units) {
        var candidate = checked.executableNothingGetter();
        if (sourceLibrary || candidate == null) return;
        for (var user : checked.units()) {
            boolean[] used = {false};
            user.compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.BaseMemberExpression read) {
                    if (read.getDeclaration() == candidate.declaration()) used[0] = true;
                    super.visit(read);
                }
                @Override public void visit(Tree.ImportMemberOrType imported) {
                    if (imported.getDeclarationModel() == candidate.declaration()) used[0] = true;
                    super.visit(imported);
                }
            }.setExceptionHandler((e, n) -> { throw new IllegalStateException("nothing selection failed", e); }));
            if (used[0]) {
                originalNothing = candidate;
                libraryUnits.add(candidate.unit());
                syntax(candidate.assertion(), candidate.unit().compilationUnit(), candidate.unit().sourceName(), Set.of(), diagnostics);
                units.add(candidate.unit());
                return;
            }
        }
    }
    private void selectResourceProtocols(TypecheckResult checked, List<CheckedUnit> units) {
        if (sourceLibrary) return;
        var candidate = checked.executableResourceProtocols();
        if (candidate == null) return;
        originalResources = candidate;
        boolean[] selected = {false};
        for (var user : checked.units()) user.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.BaseType type) {
                if (candidate.owns(type.getDeclarationModel())) selected[0] = true;
                super.visit(type);
            }
            @Override public void visit(Tree.ImportMemberOrType imported) {
                if (candidate.owns(imported.getDeclarationModel())) selected[0] = true;
                super.visit(imported);
            }
        }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Resource protocol selection failed", e); }));
        if (!selected[0]) return;
        for (var protocol : candidate.protocols()) {
            var source = protocol.unit();
            libraryUnits.add(source);
            syntax(source.compilationUnit(), source.sourceName(), candidate.metadata(), diagnostics);
            units.add(source);
        }
    }
    SourceLibrarySymbols.Linkage libraryLinkage(SourceLibrarySymbols symbols) {
        return symbols.link(references, bindings);
    }
    private final Map<Declaration, Reference> linkedRuntimeObjects = new IdentityHashMap<>();
    private final Map<Declaration, String> linkedRuntimeProperties = new IdentityHashMap<>();
    private Declaration linkedBooleanParser, linkedOptionalBooleanParser, linkedParseFailure;

    private void linkBooleanRuntime(Unit checking) {
        linkedBooleanParser = required(checking.getBooleanDeclaration().getDirectMember("parse", null, false));
        linkedOptionalBooleanParser = required(checking.getLanguageModuleDeclaration("parseBoolean"));
        linkedParseFailure = required(checking.getLanguageModuleDeclaration("ParseException"));
        var reference = new Reference(NominalRuntimeProduct.FAILURE);
        references.put(linkedParseFailure, reference);
        referenceModels.put(reference, linkedParseFailure);
    }

    private boolean runtimeObject(Declaration declaration) {
        return switch (declaration.getName()) {
            case "runtime", "system" -> language(declaration, declaration.getName());
            case null, default -> false;
        };
    }

    private void linkRuntimeObjects(LanguageRuntime runtime, Unit checking) {
        for (var source : VerifiedRuntimeObjects.Source.values()) {
            if (!runtime.owns(source.owner())) continue;
            var value = (Value) checking.getLanguageModuleDeclaration(source.declaration());
            var model = (ClassOrInterface) value.getType().getDeclaration();
            var ref = new Reference(source.owner());
            linkedRuntimeObjects.put(value, ref);
            references.put(model, ref);
            referenceModels.put(ref, model);
            stringReceivers.add(model);
            for (var name : source.properties()) {
                var property = required(model.getDirectMember(name, null, false));
                linkedRuntimeProperties.put(property, SourceLibrarySymbols.getter(name));
                members.add(property);
                memberRoots.put(property, property);
            }
            objectString = checking.getObjectDeclaration().getDirectMember("string", null, false);
        }
    }

    Application lower(TypecheckResult checked, EntryPoint entry, LanguageRuntime runtime) {
        originalEntry = checked.executableEntry();
        classNameHeader = checked.classNameHeader();
        identityHashHeader = VerifiedJvmLeaves.Leaf.IDENTITY_HASH.declaration(checked.units().getFirst().compilationUnit().getUnit());
        if (runtime != null) {
            linkedEmptySequence = runtime.owns(LanguageRuntime.EMPTY);
            linkedTuple = runtime.owns(LanguageRuntime.TUPLE);
            linkedEmptyOrSingleton = runtime.owns(LanguageRuntime.EMPTY_OR_SINGLETON);
            linkedSingleton = runtime.owns(LanguageRuntime.SINGLETON_CLASS);
            linkedOptionalSingleton = runtime.owns(LanguageRuntime.NULL_CLASS);
            linkedNumericSingletons = LinkedSingleton.Numeric.admitted(runtime);
            if (sourceLibrary) linkedNumericProtocols = LinkedNumericProtocols.from(runtime);
            linkedSingletonMap = runtime.hasSingletonMap();
            linkedString = runtime.owns(LanguageRuntime.STRING);
            linkedListPrefix = runtime.hasListPrefix();
            linkedInternalMap = runtime.hasInternalMap();
            summaryCalls = LinkedSummary.calls(runtime);
            keyViews = LinkedKeyViews.calls(runtime);
            linkedModulesGetter = LinkedDeclarationContainers.link(runtime);
            linkedTypeParameterMaps = runtime.hasTypeParameterMaps();
            linkedMapItems = runtime.hasMapItems();
            linkedCategory = runtime.owns(CategoryRuntimeProduct.COMPANION);
            linkedEveryPair = runtime.owns(LanguageRuntime.EVERY_PAIR);
            linkedFloatAggregates = runtime.hasFloatAggregates();
            linkedNativeFloatAggregates = runtime.hasNativeFloatAggregates();
            linkedFloatPair = runtime.hasFloatPair();
            linkedFloatDirect = runtime.hasFloatDirect();
            linkedCompleteFloat = runtime.hasCompleteFloatOwner();
            linkedFloatExtrema = runtime.hasFloatExtrema();
            linkedNativeFloatExtrema = runtime.hasNativeFloatExtrema();
            linkedFloatParseResult = runtime.hasFloatParseResult();
            linkedFloatParser = runtime.hasFloatParser();
            linkedIntegerParser = runtime.hasIntegerParser();
            linkedCompleteInteger = runtime.hasCompleteInteger();
            linkedFloatParse = runtime.hasFloatParse();
            linkedBuilder = runtime.hasStringBuilder();
            linkedFormatHelpers = runtime.hasFloatFormatHelpers();
            linkedFloatFormat = runtime.hasFloatFormat();
            linkedTypeMetamodel = runtime.hasTypeMetamodel();
            linkedAppliedInterface = runtime.hasAppliedInterface();
            linkedEntryTuple = runtime.hasEntryTupleMetamodel();
            linkedFloatIndexed = runtime.hasFloatIndexed();
            linkedFloatArray = runtime.hasFloatArrayOperations();
            if (linkedBuilder) {
                var builder = LinkedStringBuilder.owner(checked.units().getFirst().compilationUnit().getUnit());
                references.put(builder, LinkedStringBuilder.CARRIER);
                referenceModels.put(LinkedStringBuilder.CARRIER, builder);
            }
            if (runtime.hasIterableMap()) {
                linkedIterable = new LinkedIterable(checked.executableStreamUnits().getLast().declaration(),
                        linkedFloatArray || linkedNumericProtocols.floating(), linkedFloatExtrema, runtime.hasIterableCollect(), linkedCompleteInteger);
            }
            linkedCallable = runtime.owns(LanguageRuntime.ABSTRACT_CALLABLE);
            if (runtime.owns(LanguageRuntime.CHARACTER)) {
                linkedCharacter = new LinkedCharacter(checked.units().getFirst().compilationUnit().getUnit());
                linkedCharacter.protocols.forEach((protocol, reference) -> referenceModels.put(reference, protocol));
            }
            if (!sourceLibrary) linkRuntimeObjects(runtime, checked.units().getFirst().compilationUnit().getUnit());
            if (runtime.owns(NominalRuntimeProduct.BOOLEAN))
                linkBooleanRuntime(checked.units().getFirst().compilationUnit().getUnit());
            linkedJvmLeaves = runtime.owns(VerifiedJvmLeaves.Leaf.IDENTITY_HASH.owner());
            linkedFinished = Objects.requireNonNull(checked.executableFinishedUnit());
            linkedInteger = runtime.owns(LanguageRuntime.INTEGER);
            linkedByte = runtime.owns(LanguageRuntime.BYTE);
            if (runtime.owns(LanguageRuntime.COMPARISON)) {
                linkedComparison = Objects.requireNonNull(checked.executableComparisonUnit());
                linkedComparisonReversed = required(linkedComparison.base().getDeclarationModel()
                        .getDirectMember("reversed", null, false));
            }
            if (runtime.owns(LanguageRuntime.COMPARABLE))
                linkedComparable = Objects.requireNonNull(checked.executableComparableUnit()).declaration().getDeclarationModel();
        }
        javaBindings = checked.javaBindings();
        nativeNumbers=checked.executableNativeNumbers();
        binaryUnit=checked.executableNumericUnits().stream().filter(u->u.declaration().getName().equals("Binary")).findFirst().orElseThrow();
        originalBinary=binaryUnit.declaration();
        var units = new ArrayList<>(checked.units());
        selectNothing(checked, units);
        selectResourceProtocols(checked, units);
        Set<Declaration> demandedFunctions = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var candidate : checked.executableLanguageFunctions()) {
            boolean[] selected = {false};
            for (var u : checked.units()) visitDemand(u, new Visitor() {
                @Override public void visit(Tree.InvocationExpression n) {
                    if (keyViews != null && candidate.declaration() == n.getUnit().getLanguageModuleDeclaration("identity")
                            && LinkedKeyViews.publicIdentity(n)) {
                        if (n.getPositionalArgumentList() != null) n.getPositionalArgumentList().visit(this);
                        if (n.getNamedArgumentList() != null) n.getNamedArgumentList().visit(this);
                    } else super.visit(n);
                }
                @Override public void visit(Tree.BaseMemberExpression n) {
                    if (n.getDeclaration() == candidate.declaration()) selected[0] = true;
                    super.visit(n);
                }
                @Override public void visit(Tree.ImportMemberOrType n) {
                    if (n.getDeclarationModel() == candidate.declaration()) selected[0] = true;
                    super.visit(n);
                }
            }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Library selection failed", e); }));
            if (selected[0]) {
                demandedFunctions.add(candidate.declaration());
                if (candidate.zip() != null)
                    demandedFunctions.add(((Tree.BaseMemberExpression) candidate.zip().map().getPrimary()).getDeclaration());
            }
        }
        for (var candidate : checked.executableLanguageFunctions()) {
            if (demandedFunctions.contains(candidate.declaration())) {
                if (linkedComparable != null) {
                    var binaryOwner = switch (candidate.declaration().getName()) {
                        case "smallest" -> LanguageRuntime.SMALLEST;
                        case "largest" -> LanguageRuntime.LARGEST;
                        default -> null;
                    };
                    if (binaryOwner != null) linkedExtrema.put(candidate.declaration(), binaryOwner);
                }
                libraryUnits.add(candidate.unit());
                if (VerifiedLanguageFunction.pairedStreamName(candidate.declaration().getName())) {
                    pairedStreams.put(candidate.declaration(), candidate);
                    pairedUnits.add(candidate.unit());
                }
                if (candidate.unzip() != null) {
                    if (candidate.unzip().entries()) originalUnzipEntries = candidate;
                    else originalUnzipPairs = candidate;
                }
                var sites = new ArrayList<Tree.Declaration>();
                sites.add(candidate.method());
                for (var list : candidate.method().getParameterLists()) for(var parameter:list.getParameters())
                    parameter.visit(new Visitor() { @Override public void visit(Tree.Declaration n) { sites.add(n); super.visit(n); } });
                metadataSites.addAll(sites);
                for (var site : sites) metadataOwners.put(site, candidate);
                Set<Node> docs = Collections.newSetFromMap(new IdentityHashMap<>());
                for (var site : sites) if (site.getAnnotationList()!=null && site.getAnnotationList().getAnonymousAnnotation()!=null) addDocumentation(site, docs);
                if (candidate.declaration().getName().equals("identical"))
                    for (var annotation : candidate.method().getAnnotationList().getAnnotations()) {
                        var target = identitySeeTarget(annotation);
                        if (target != null) docs.add(target);
                    }
                selectedOwners.computeIfAbsent(candidate.unit(), key -> Collections.newSetFromMap(new IdentityHashMap<>())).add(candidate.method());
                if (libraryMetadata(candidate.declaration().getName())) {
                    candidate.method().getAnnotationList().visit(new Visitor() { @Override public void visitAny(Node n) { docs.add(n); super.visitAny(n); } });
                }
                var map = candidate.pairedMap();
                if (map == null)
                    syntax(candidate.method(), candidate.unit().compilationUnit(), candidate.unit().sourceName(), docs, diagnostics);
                else {
                    syntax(map.next(), candidate.unit().compilationUnit(), candidate.unit().sourceName(), docs, diagnostics);
                    for (var opening : map.openings())
                        syntax(opening, candidate.unit().compilationUnit(), candidate.unit().sourceName(), docs, diagnostics);
                }
                if(!units.contains(candidate.unit())) units.add(candidate.unit());
            }
        }
        selectStreams(checked,units);
        selectNumeric(checked, units);
        selectFinished(checked, units);
        var comparable = checked.executableComparableUnit();
        boolean[] selectedComparable = {linkedNumericProtocols.number()
                && arithmeticOwners.containsKey("Number") || selectedOwners.values().stream().flatMap(Set::stream).anyMatch(m -> VerifiedLanguageFunction.naturalOrderName(m.getDeclarationModel().getName()) || VerifiedLanguageFunction.projectedName(m.getDeclarationModel().getName()))};
        if (comparable != null) {
            for (var u : List.copyOf(units)) visitDemand(u, new Visitor() {
                @Override public void visit(Tree.AnnotationList n) {}
                @Override public void visit(Tree.StaticMemberOrTypeExpression n) {
                    if (comparable.owns(n.getDeclaration())) selectedComparable[0] = true;
                    super.visit(n);
                }
                @Override public void visit(Tree.BaseType n) {
                    if (comparable.owns(n.getDeclarationModel())) selectedComparable[0] = true;
                    super.visit(n);
                }
                @Override public void visit(Tree.ImportMemberOrType n) {
                    if (comparable.owns(n.getDeclarationModel())) selectedComparable[0] = true;
                    super.visit(n);
                }
            }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Comparable selection failed", e); }));
            if (selectedComparable[0]) {
                originalComparable = comparable.declaration().getDeclarationModel();
                if (originalComparable == linkedComparable) bindComparableSlots(comparable);
                libraryUnits.add(comparable.unit()); comparableOwners.addAll(comparable.metadataOwners());
                syntax(comparable.unit().compilationUnit(), comparable.unit().sourceName(), comparable.metadata(), diagnostics);
                units.add(comparable.unit());
            }
        }
        var comparison = checked.executableComparisonUnit();
        if (comparison != null) {
            boolean[] selected = {selectedComparable[0] || sequences != null && selectedSequenceBodies.contains(sequences.sort().arraySequence())
                    || selectedOwners.values().stream().flatMap(Set::stream).anyMatch(m -> m.getDeclarationModel().getName().equals("comparing"))};
            for (var u : checked.units()) u.compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.CompareOp n) {
                    if(nativeType(n.getLeftTerm().getTypeModel()) || characterType(n.getLeftTerm().getTypeModel())) selected[0]=true;
                    super.visit(n);
                }
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    if((nativeType(n.getPrimary().getTypeModel()) || characterType(n.getPrimary().getTypeModel()))
                            && n.getDeclaration().getName().equals("compare")) selected[0]=true;
                    super.visit(n);
                }
                @Override public void visit(Tree.StaticMemberOrTypeExpression n) {
                    if (comparison.owns(n.getDeclaration())) selected[0] = true;
                    super.visit(n);
                }
                @Override public void visit(Tree.BaseType n) {
                    if (comparison.owns(n.getDeclarationModel())) selected[0] = true;
                    super.visit(n);
                }
                @Override public void visit(Tree.ImportMemberOrType n) {
                    if (comparison.owns(n.getDeclarationModel())) selected[0] = true;
                    super.visit(n);
                }
            }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Comparison selection failed", e); }));
            if (selected[0]) {
                libraryUnits.add(comparison.unit()); comparisonOwners.addAll(comparison.metadataOwners());
                syntax(comparison.unit().compilationUnit(), comparison.unit().sourceName(), comparison.metadata(), diagnostics);
                units.add(comparison.unit());
            }
        }
        for (var u : units) for (var d : declarations(u))
            if (d instanceof Tree.AnyMethod m) {
                var model = required(m.getDeclarationModel()); functions.add(model); bind(model);
                if (!sourceLibrary && !libraryUnits.contains(u) && model.isToplevel()
                        && model.getTypeParameters().isEmpty() && model.getParameterLists().size() == 1) {
                    var formals = model.getFirstParameterList().getParameters();
                    if (formals.stream().noneMatch(p -> p.isSequenced()))
                        ordinaryApplicationFunctions.add(model);
                    if (model.getType().isNothing()
                            && formals.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced())
                            && m instanceof Tree.MethodDefinition definition
                            && definition.getBlock().getDefinitelyReturns()
                            && !definition.getBlock().getStatements().isEmpty()
                            && definition.getBlock().getStatements().getLast() instanceof Tree.Throw)
                        nonReturningFunctions.add(model);
                }
                for (int i = 0; i < model.getTypeParameters().size(); i++)
                    variables.put(model.getTypeParameters().get(i), new Variable(bind(model), i));
            } else if (!libraryUnits.contains(u) && d instanceof Tree.AttributeDeclaration attribute) {
                var model = required(attribute.getDeclarationModel());
                topLevelValues.add(model);
                bind(model);
            } else if (!sourceLibrary && d instanceof Tree.AttributeGetterDefinition getter
                    && getter.getDeclarationModel().getType().isNothing()
                    && (!libraryUnits.contains(u) || originalNothing != null && getter == originalNothing.getter())) {
                var model = getter.getDeclarationModel();
                topLevelValues.add(model);
                nonReturningGetters.add(model);
                bind(model);
            }
        registerReferenceDeclarations(units);
        for (var declaration : references.keySet()) {
            var model = (ClassOrInterface)declaration;
            if (selfProtocol(model)) selfProtocols.add(model);
            if (numericRole(model, Collections.newSetFromMap(new IdentityHashMap<>()))!=0) numericProtocols.add(model);
        }
        selfProtocols.addAll(numericProtocols);
        registerReferenceParents();
        // Dispatch families follow frontend refinement identity; implementation bodies
        // retain their own declaration identity, including class overrides of defaults.
        registerSequenceMembers();
        registerReferenceRefinements();
        registerGenericMemberVariables();
        for (var member:members) if (equalityRefinement(member)) bindings.put(member,"equals");
        String entryBinding = null;
        var objects = new ArrayList<ObjectType>();
        var lowered = new ArrayList<Function>();
        var values = new ArrayList<TopLevelValue>();
        for (var u : units) {
            if (linkedFinished != null && u == linkedFinished.unit()
                    || linkedIterator != null && u.compilationUnit().getUnit() == linkedIterator.owner().getUnit()
                    || sourceLibrary && linkedIterable != null && u.compilationUnit().getUnit() == linkedIterable.owner.getUnit()
                    || linkedComparison != null && u == linkedComparison.unit()
                    || linkedComparable != null && u == comparable.unit()
                    || linkedNumericProtocols.ownsSource(u.sourceName())) continue;
            current = u; unit = u.compilationUnit().getUnit();
            if (u.compilationUnit().getImportList() != null)
                u.compilationUnit().getImportList().visit(new Visitor() {
                    @Override public void visit(Tree.ImportMemberOrType n) {
                        if (!allowedImport(required(n.getDeclarationModel())))
                            diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                                    "Imported declaration is outside JVM scalar scope"));
                        super.visit(n);
                    }
                    @Override public void visit(Tree.ImportMemberOrTypeList n) {
                        if (n.getImportWildcard() != null)
                            for (var imported : required(n.getImportList()).getImports())
                                if (!allowedImport(required(imported.getDeclaration())))
                                    diagnostics.add(diagnostic(current.sourceName(), n.getImportWildcard(), Diagnostic.Origin.UNSUPPORTED,
                                            "Wildcard imports a declaration outside JVM scalar scope"));
                        super.visit(n);
                    }
                }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Import admission failed",e); }));
            for (var d : declarations(u)) {
                if (entry != null && !libraryUnits.contains(u) && u.packageName().equals(entry.packageName())
                        && entry.functionName().equals(required(d.getDeclarationModel()).getName())) {
                    var model = d instanceof Tree.AnyMethod m ? m.getDeclarationModel() : null;
                    if (model != null && model.isShared() && model.isDeclaredVoid() && model.getParameterLists().size() == 1
                            && model.getFirstParameterList().getParameters().isEmpty()) entryBinding = bind(model);
                    else diagnostics.add(diagnostic(u.sourceName(), d, Diagnostic.Origin.UNSUPPORTED,
                            "Entry must be shared, declared void, and have one empty parameter list"));
                }
                try {
                    if (d instanceof Tree.ObjectDefinition || d instanceof Tree.ClassDefinition || d instanceof Tree.InterfaceDefinition)
                        objects.add(objectType(d));
                    else if (d instanceof Tree.ClassDeclaration alias && floatConstructorAliases.contains(alias.getDeclarationModel())) {
                        annotations(alias, false);
                    } else if (d instanceof Tree.ClassDeclaration)
                        reject(d, "Unsupported JVM scalar syntax: ClassDeclaration");
                    else if (d instanceof Tree.AnyMethod m) {
                        if (!pairedStreams.containsKey(m.getDeclarationModel()) && unzipOwner(m.getDeclarationModel()) == null)
                            lowered.add(function(m));
                    } else if (d instanceof Tree.AttributeDeclaration attribute && topLevelValues.contains(attribute.getDeclarationModel()))
                        values.add(topLevelValue(attribute));
                    else if (d instanceof Tree.AttributeGetterDefinition getter && nonReturningGetters.contains(getter.getDeclarationModel()))
                        values.add(topLevelBlockGetter(getter));
                    else reject(d, "Only top-level functions and admitted reference declarations are executable");
                } catch (Rejected ignored) { /* Keep checking every supplied top-level declaration. */ }
                finally { loops.clear(); }
            }
        }
        if (entry != null && entryBinding == null && diagnostics.stream().noneMatch(d -> d.message().startsWith("Entry must")))
            diagnostics.add(diagnostic(entry.packageName() + "::" + entry.functionName(), null,
                    Diagnostic.Origin.UNSUPPORTED, "Entry function not found"));
        lowerPairedApplications(lowered);
        lowerUnzipApplications(lowered);
        lowerPredicates(lowered);
        if (integerSpan != null) addSpanOwners(lowered, objects);
        if (!singletonPayloads.isEmpty()) addIndexedSingletons();
        objects.addAll(streamObjects);
        for (var application : entryApplications.entrySet())
            objects.add(entryOwner(application.getKey(), application.getValue()));
        boolean hasChain = inheritedChain != null && members.contains(inheritedChain.root());
        if (hasChain) addChainOwner(objects);
        if (hasChain || !sequenceJoins.isEmpty()) addChainedCursor(objects);
        if (sequences != null) {
            try {
                addSequenceObjects(objects);
                if (subsequenceViews && (members.contains(sequences.span().root())
                        || members.contains(sequences.viewNavigation().sublist()))) lowerIntegerClamps(lowered);
                if (collectCallback != null) addCollectOwners(lowered, objects);
            }
            catch (Rejected ignored) { /* Keep existing source diagnostics. */ }
        }
        lowered.addAll(defaultExpressions);
        var unusedLocalExtrema = new HashSet<String>();
        for (var declaration : linkedExtrema.keySet())
            if (!localExtremaUses.contains(declaration)) unusedLocalExtrema.add(bind(declaration));
        if (!unusedLocalExtrema.isEmpty()) lowered.removeIf(function -> unusedLocalExtrema.contains(function.binding()));
        var application = new Application(lowered, entryBinding, objects, values, signatures, closures,
                nativeBoxes(), producers, listedProducers, arrayOwner(), fixedTupleOwner());
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return application;
        try {
            return new ExpressionRegions(integerCells).lower(application);
        } catch (ExpressionRegions.UnsupportedAbruptExpression failure) {
            var at = failure.location;
            diagnostics.add(new Diagnostic(at.source(), Diagnostic.Severity.ERROR, Diagnostic.Origin.UNSUPPORTED,
                    at.line(), at.column(), failure.getMessage(), 0));
            return application;
        }
    }
    private FixedTupleOwner fixedTupleOwner() {
        if (!fixedTuples || sequences == null) return null;
        var append = tupleAppendEnabled() ? new TupleAppend(APPENDABLE_SEQUENCE, bind(sequences.joins().append().root()),
                finishedSingleton(sequences.joins().joined())) : null;
        var terminalSpan = openTupleSpans ? new TupleSpan(SPANNING_SEQUENCE, memberBinding(sequences.span().root()),
                memberBinding(sequences.reversal().slot())) : null;
        var split = tupleSplit ? new TupleSplit(SPLIT_SEQUENCE, memberBinding(sequences.spanTo().root()),
                memberBinding(sequences.spanFrom().root())) : null;
        return new FixedTupleOwner(NONEMPTY_SEQUENCE, SEQUENTIAL, EMPTY_SEQUENCE, references.get(originalIterator),
                sequenceReadBinding("size"), sequenceReadBinding("empty"),
                sequenceReadBinding("first"), sequenceReadBinding("last"), sequenceReadBinding("getFromFirst"),
                sequenceReadBinding("iterator"), memberBinding(originalIterator.getDirectMember("next", null, false)),
                SEQUENCE_ADMITS_NULL, sequenceLeading ? SEQUENCE_WITH_LEADING : null, tupleRestBinding(),
                sequenceTuple ? SEQUENCE_TUPLE : null, append, tupleSlices,
                tupleSlices.contains(TupleSlice.MEASURE) ? memberBinding(sequences.measure().root()) : null, terminalSpan, split);
    }
    private String tupleRestBinding() {
        var rest = sequences.tails().rest();
        return sequenceTuple && members.contains(rest) ? memberBinding(rest) : "rest";
    }
    private String sequenceReadBinding(String name) {
        return memberBinding(originalIterable.getDirectMember(name, null, false));
    }
    private void addSpanOwners(List<Function> functions, List<ObjectType> objects) {
        var previous = current;
        var previousUnit = unit;
        current = integerSpan.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        try {
            var first = bind(integerSpan.first());
            var last = bind(integerSpan.last());
            var collections = rangeCollections ? new IntegerRangeCollections.Slots(SEQUENTIAL, NONEMPTY_SEQUENCE,
                    EMPTY_SEQUENCE, REVERSE, memberBinding(originalIterable.getDirectMember("first", null, false)),
                    memberBinding(originalIterable.getDirectMember("last", null, false)),
                    memberBinding(originalIterable.getDirectMember("size", null, false)),
                    memberBinding(originalIterable.getDirectMember("getFromFirst", null, false)),
                    memberBinding(sequences.reversal().slot()), memberBinding(sequences.span().root()),
                    memberBinding(sequences.spanFrom().root()), memberBinding(sequences.spanTo().root()),
                    memberBinding(sequences.measure().root()), memberBinding(sequences.lastIndex().root()),
                    subsequenceViews ? memberBinding(sequences.tails().rest()) : null,
                    SEQUENCE_ADMITS_NULL, bind(integerSpan.factory().getDeclarationModel())) : null;
            var adapter = new IntegerSpanLowering(integerSpan, this::loc, references.get(originalIterator),
                    finishedSingleton(integerSpan.pull()), rangeCollections ? IntegerRangeCollections.FIRST : first,
                    rangeCollections ? IntegerRangeCollections.LAST : last,
                    bind(integerSpan.iterator()), memberBinding(originalIterator.getDirectMember("next", null, false)),
                    bind(integerSpan.factory().getDeclarationModel()), bind(integerSpan.step().getDeclarationModel()));
            nativeViews.computeIfAbsent(Kind.INTEGER, ignored -> Collections.newSetFromMap(new IdentityHashMap<>()));
            functions.add(adapter.factory());
            objects.addAll(adapter.owners(integerRangeOrEmpty, collections, rangeCollections && isolatedSequenceSpan() ? SPANNING_SEQUENCE : null));
            if (integerRangeOrEmpty) {
                var measure = integerSpan.measure();
                current = measure.unit();
                unit = current.compilationUnit().getUnit();
                libraryUnits.add(current);
                var measured = new IntegerMeasureLowering(measure, this::loc, references.get(originalIterator),
                        finishedSingleton(measure.pull()), EMPTY_SEQUENCE,
                        rangeCollections ? IntegerRangeCollections.FIRST : first,
                        rangeCollections ? IntegerRangeCollections.LAST : last,
                        bind(integerSpan.iterator()), memberBinding(originalIterator.getDirectMember("next", null, false)),
                        bind(measure.factory().getDeclarationModel()));
                functions.add(measured.factory());
                objects.addAll(measured.owners(collections));
            }
        } finally {
            current = previous;
            unit = previousUnit;
        }
    }
    private void registerReferenceDeclarations(List<CheckedUnit> units) {
        for (var u : units) for (var d : declarations(u)) {
            if (linkedCompleteFloat && !sourceLibrary && d instanceof Tree.ClassDeclaration alias
                    && LinkedFloatCallables.transparentAlias(alias)) floatConstructorAliases.add(alias.getDeclarationModel());
            ClassOrInterface model;
            Tree.Body body;
            if (d instanceof Tree.ObjectDefinition object) {
                model = required(object.getAnonymousClass());
                body = object.getClassBody();
                singletons.put(required(object.getDeclarationModel()), object);
            } else if (d instanceof Tree.ClassDefinition klass) {
                model = required(klass.getDeclarationModel());
                body = klass.getClassBody();
                if (klass.getCaseTypes() != null) enumerations.put(model, klass);
            } else if (d instanceof Tree.InterfaceDefinition iface) {
                model = required(iface.getDeclarationModel());
                body = iface.getInterfaceBody();
            } else continue;
            if (objectString == null)
                objectString = required(d.getUnit().getObjectDeclaration().getDirectMember("string", null, false));
            var linkedName = linkedReferenceName(model);
            var ref = new Reference(linkedName == null ? "$t" + references.size() : linkedName);
            references.put(model, ref); referenceModels.put(ref, model);
            if (!libraryUnits.contains(u)) sourceOwners.add(model);
            for (var member : model.getMembers()) {
                if(streamProtocol(model) && streamBodies.get(model).stream().noneMatch(streamOwner->streamOwner.getDeclarationModel()==member)) continue;
                members.add(member);
                memberRoots.put(member, member);
            }
            for (var item : body.getStatements()) {
                if (item instanceof Tree.SpecifierStatement spec && spec.getRefinement()
                        && spec.getDeclaration() != null) {
                    members.add(spec.getDeclaration()); memberRoots.put(spec.getDeclaration(), spec.getDeclaration());
                }
                if (item instanceof Tree.SpecifierStatement spec && stringShortcut(spec))
                    registerString(model, spec.getDeclaration());
                if (item instanceof Tree.AttributeDeclaration attribute
                        && attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression
                        && stringRefinement(attribute.getDeclarationModel(), d.getUnit()) && !(d instanceof Tree.InterfaceDefinition))
                    registerString(model, attribute.getDeclarationModel());
            }
            if (d instanceof Tree.ClassDefinition klass && klass.getParameterList() != null)
                for (var parameter : klass.getParameterList().getParameters())
                    if (parameter instanceof Tree.ValueParameterDeclaration value
                            && stringRefinement(value.getTypedDeclaration().getDeclarationModel(), d.getUnit()))
                        registerString(model, value.getTypedDeclaration().getDeclarationModel());
        }
    }
    private String linkedReferenceName(ClassOrInterface model) {
        var numeric = linkedNumericProtocols.binaryName(model);
        if (numeric != null) return numeric;
        if (linkedIterator != null && model == linkedIterator.owner()) return LanguageRuntime.ITERATOR;
        if (sourceLibrary && linkedIterable != null && model == linkedIterable.owner) return LanguageRuntime.ITERABLE;
        if (model == linkedComparable) return LanguageRuntime.COMPARABLE;
        if (linkedFinished != null) {
            if (model == linkedFinished.baseDeclaration()) return LanguageRuntime.FINISHED;
            if (model == linkedFinished.singleton().getAnonymousClass()) return LanguageRuntime.SINGLETON;
        }
        if (linkedComparison != null) {
            if (model == linkedComparison.base().getDeclarationModel()) return LanguageRuntime.COMPARISON;
            for (var singleton : linkedComparison.cases())
                if (model == singleton.getAnonymousClass())
                    return "ceylon.language." + singleton.getDeclarationModel().getName() + "_";
        }
        return null;
    }
    private void registerReferenceParents() {
        for (var enumeration : enumerations.values())
            for (var item : enumeration.getClassBody().getStatements())
                if (item instanceof Tree.AttributeDeclaration attribute) enumerationFormals.add(attribute.getDeclarationModel());
        // Register source edges before any body/use is lowered. Unsupported graphs
        // still receive declaration diagnostics below and cannot reach emission.
        for (var declaration : references.keySet()) {
            var model = (org.eclipse.ceylon.model.typechecker.model.ClassOrInterface) declaration;
            var directParents = new ArrayList<Declaration>();
            if (sequenceOwner(model)) {
                if (model == sequences.sequential().declaration()) directParents.add(originalIterable);
                if (model == sequences.arraySequence().declaration() || model == sequences.emptyObject().declaration()
                        || model == sequences.tails().subsequence().declaration() || model == sequences.reversal().reverse().declaration())
                    directParents.add(sequences.sequential().declaration());
                if (model == sequences.emptyIterator().declaration()) directParents.add(originalIterator);
            } else if(!streamProtocol(model) && (array == null || model != array.declaration()))
                model.getSatisfiedTypes().stream().map(t -> t.resolveAliases().getDeclaration())
                        .filter(parent -> applicationIterable == null || parent != linkedIterable.owner
                                || !applicationIterable.producer(model))
                        .filter(parent -> floatStreams == null || floatStreams.parent(model) == null)
                        .forEach(directParents::add);
            if (model instanceof org.eclipse.ceylon.model.typechecker.model.Class klass) {
                var base = klass.getExtendedType().getDeclaration();
                if (klass.isAnonymous() && enumerations.containsKey(base)
                        || concreteNongenericSourceClass(klass) && ordinarySourceClass(base)) directParents.add(base);
            }
            parents.put(declaration, List.copyOf(directParents));
        }
        for (var enumeration : enumerations.keySet()) {
            var cases = ((ClassOrInterface)enumeration).getCaseTypes();
            if (cases != null && !cases.isEmpty() && cases.stream().allMatch(c -> stringReceivers.contains(c.getDeclaration())))
                stringReceivers.add(enumeration);
        }
        if (!stringReceivers.isEmpty()) for (var declaration : references.keySet())
            if (ancestry(declaration).stream().anyMatch(stringReceivers::contains)) stringReceivers.add(declaration);
    }
    private void registerGenericMemberVariables() {
        // Only the first member of a refinement family allocates its root binding.
        // Order those allocations without relying on the identity map's traversal.
        var ordered = members.stream()
                .filter(org.eclipse.ceylon.model.typechecker.model.Function.class::isInstance)
                .map(org.eclipse.ceylon.model.typechecker.model.Function.class::cast)
                .filter(this::genericMember)
                .sorted(Comparator.comparing((Declaration method) -> root(method).getQualifiedNameString())
                        .thenComparingInt(method -> memberPositionInOwner(root(method))))
                .toList();
        for (var method : ordered) {
            var rootFunction = (org.eclipse.ceylon.model.typechecker.model.Function) root(method);
            var parameter = method.getTypeParameters().getFirst();
            var rootParameter = rootFunction.getTypeParameters().getFirst();
            variables.put(parameter, variables.computeIfAbsent(rootParameter,
                    ignored -> new Variable(bind(rootFunction), 0)));
        }
    }

    private static int memberPositionInOwner(Declaration member) {
        var declarations = member.getContainer().getMembers();
        for (int i = 0; i < declarations.size(); i++)
            if (declarations.get(i) == member) return i;
        throw new IllegalStateException("Unlisted generic root " + member.getQualifiedNameString());
    }

    private void registerReferenceRefinements() {
        for (var member : members) {
            if (sequenceSlots.containsKey(member)) continue;
            if (floatStreams != null && floatStreams.result(member) != null) {
                bindings.put(member, member.getName());
                continue;
            }
            if (applicationIterable != null && applicationIterable.iterator(member)) {
                bindings.put(member, linkedIterable.iterator.getName());
                continue;
            }
            if (!member.isActual()) continue;
            if (!members.contains(required(member.getRefinedDeclaration()))) continue;
            memberRoots.put(root(member), root(member.getRefinedDeclaration()));
        }
    }
    private ArrayOwner arrayOwner() {
        if (array == null) return null;
        var listCopies = new ArrayList<ArrayListCopy>();
        if (collectCallback != null) listCopies.add(new ArrayListCopy(MATERIALIZED_LIST_INPUT, ArrayOwner.SIZE, false));
        if (sequenceTuple || hasCommonNonemptySequence() && selectedSequenceBodies.contains(sequences.sort().sequence().method()))
            listCopies.add(new ArrayListCopy(NONEMPTY_SEQUENCE,
                    memberBinding(originalIterable.getDirectMember("size", null, false)), sequenceTuple || rangeCollections));
        if (!viewArrayCopies.isEmpty()) listCopies.add(new ArrayListCopy(VIEW_LIST_INPUT,
                memberBinding(originalIterable.getDirectMember("size", null, false)), true));
        return new ArrayOwner(ARRAY, references.get(originalIterable), references.get(originalIterator),
                memberBinding(originalIterable.getDirectMember("iterator", null, false)),
                memberBinding(originalIterator.getDirectMember("next", null, false)),
                finishedSingleton(array.constructor()), arrayLocation(array.constructor()), arrayLocation(array.empty()),
                arrayLocation(array.size()), arrayLocation(array.iterator()), sequences == null ? null
                        : new ArraySequenceBridge(SEQUENTIAL, ARRAY_SEQUENCE, EMPTY_SEQUENCE, memberBinding(sequenceSlot),
                                sequenceArrayMethods, sortOrdering(), arrayLocation(arrayMemberSyntax(sequences.arraySequenceMethod()))),
                collectCallback == null ? null : INDEXED_LIST, listCopies, sequenceTuple,
                viewArrayCopies.isEmpty() ? null : VIEW_LIST_INPUT);
    }
    private ComparisonOrdering sortOrdering() {
        if (sequenceArrayMethods.stream().noneMatch(method -> method.operation() == ArrayOperation.SORT)) return null;
        var smaller = (Value) unit.getLanguageModuleDeclaration("smaller");
        var larger = (Value) unit.getLanguageModuleDeclaration("larger");
        return new ComparisonOrdering(required(references.get(smaller.getType().getDeclaration())),
                required(references.get(larger.getType().getDeclaration())), arrayLocation(arrayMemberSyntax(array.sortInPlace())));
    }
    private Location arrayLocation(Node node) {
        var token = node.getToken();
        return new Location(array.unit().sourceName(), token.getLine(), token.getCharPositionInLine() + 1);
    }
    private Node arrayMemberSyntax(Declaration member) {
        var syntax = (Tree.ClassDefinition) array.unit().compilationUnit().getDeclarations().getFirst();
        return syntax.getClassBody().getStatements().stream()
                .filter(node -> VerifiedSequences.declaration(node) == member).findFirst().orElseThrow();
    }
    private void addCollectOwners(List<Function> functions, List<ObjectType> objects) {
        var saved = current;
        var savedUnit = unit;
        try {
            current = sequences.list().unit();
            unit = current.compilationUnit().getUnit();
            var collect = sequences.collect();
            var getElement = bind(collect.read().method().getDeclarationModel());
            var indexedRead = arrayMethod(array.indexedRead(), ArrayOperation.GET_FROM_FIRST, collect.read().lookup()).binding();
            objects.add(collectIndexedList(collect.read(), getElement, indexedRead));
            var cursor = collect.cursor();
            objects.add(sequenceInterface(MATERIALIZED_LIST_INPUT, List.of(INDEXED_LIST), List.of(
                    abstractCollectMember(ArrayOwner.SIZE, Kind.INTEGER, List.of(), collect.projection().size()),
                    abstractCollectMember(memberBinding(originalIterable.getDirectMember("iterator", null, false)),
                            references.get(originalIterator), List.of(), cursor.method())), loc(collect.projection().object())));
            var collecting = new Parameter(collectCallback, bind(collect.method().getDeclarationModel()
                    .getFirstParameterList().getParameters().getFirst().getModel()));
            var outer = new Parameter(ARRAY, "$outer");
            var resultNull = sequenceParameter();
            var list = new Parameter(PROJECTED_LIST, bind(collect.projection().object().getDeclarationModel()));
            objects.add(projectedList(collect.projection(), cursor, PROJECTED_LIST, indexedRead, outer, collecting, resultNull));
            objects.add(projectedCursor(cursor, getElement, new Parameter(MATERIALIZED_LIST_INPUT, list.binding())));
            functions.add(listCollect(collect, outer, collecting, resultNull, list));
            var sequence = sequences.collectRefinements().sequence();
            if (hasCommonNonemptySequence() && selectedSequenceBodies.contains(sequence.method())) {
                current = sequences.sequence().unit();
                unit = current.compilationUnit().getUnit();
                var callback = new Parameter(collectCallback, bind(sequence.method().getDeclarationModel()
                        .getFirstParameterList().getParameters().getFirst().getModel()));
                objects.add(projectedList(sequence.projection(), cursor, SEQUENCE_PROJECTED_LIST, indexedRead,
                        new Parameter(NONEMPTY_SEQUENCE, "$outer"), callback, resultNull));
            }
        } finally {
            current = saved;
            unit = savedUnit;
        }
    }
    private ObjectType collectIndexedList(VerifiedListCollect.ElementRead element, String getElement, String indexedRead) {
        var nullable = ArrayOwner.ADMITS_NULL;
        // Both receivers inherit the same verified List.getElement body.
        var index = new Parameter(Kind.INTEGER, bind(element.method().getDeclarationModel()
                .getFirstParameterList().getParameters().getFirst().getModel()));
        var elementBinding = bind(element.element().getDeclarationModel());
        var found = new LocalRead(Kind.ERASED, elementBinding, loc(element.element()));
        var self = new ThisExpr(INDEXED_LIST, loc(element.lookup()));
        var lookup = new MemberCall(Kind.ERASED, self, indexedRead,
                List.of(new LocalRead(Kind.INTEGER, index.binding(), loc(element.lookup()))), loc(element.lookup()));
        var permitsNull = new MemberCall(Kind.BOOLEAN, self, nullable, List.of(), loc(element.assertion()));
        var failed = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, permitsNull, loc(element.assertion()));
        var returnPresent = element.branch().getIfClause().getBlock().getStatements().getLast();
        var returnNull = element.branch().getElseClause().getBlock().getStatements().getLast();
        var checkedRead = new Function(getElement, Kind.ERASED, List.of(index), List.of(
                stmt("local", elementBinding, Kind.ERASED, lookup, List.of(), List.of(), element.element()),
                stmt("if", null, null, new PresentExpr(found, loc(element.branch())),
                        List.of(collectReturn(found, returnPresent)),
                        List.of(sequenceAssertion(failed, "is Element null", element.assertion()),
                                collectReturn(new NullLiteral(loc(returnNull)), returnNull)), element.branch())),
                loc(element.method()));
        return new ObjectType(INDEXED_LIST, true, false, null, List.of(), null, List.of(), List.of(), List.of(),
                List.of(abstractCollectMember(indexedRead, Kind.ERASED, List.of(index), element.lookup()),
                        abstractCollectMember(nullable, Kind.BOOLEAN, List.of(), element.assertion()), checkedRead),
                StreamAbsence.NONE, loc(sequences.list().syntax()));
    }
    private ObjectType projectedList(VerifiedListCollect.Projection projection, VerifiedListCollect.Cursor cursor,
                                     Reference adapter, String indexedRead, Parameter outer, Parameter collecting, Parameter resultNull) {
        var listSize = bind(projection.size().getDeclaration());
        var size = ArrayOwner.SIZE;
        boolean sequence = outer.type().equals(NONEMPTY_SEQUENCE);
        var getElement = sequence ? memberBinding(sequences.reversal().getElement().getDeclarationModel())
                : bind(sequences.collect().read().method().getDeclarationModel());
        var nullable = ArrayOwner.ADMITS_NULL;
        var indexModel = ((org.eclipse.ceylon.model.typechecker.model.Function) projection.get().getDeclaration())
                .getFirstParameterList().getParameters().getFirst().getModel();
        var projectionIndex = new Parameter(Kind.INTEGER, bind(indexModel));
        var at = loc(projection.object());
        var bound = within(projection.bounds(), operand -> {
            if (operand instanceof Tree.NaturalLiteral zero) return integer(zero, false);
            var member = (Tree.BaseMemberExpression) operand;
            return member.getDeclaration() == indexModel ? new LocalRead(Kind.INTEGER, projectionIndex.binding(), loc(operand))
                    : new FieldRead(Kind.INTEGER, bind(member.getDeclaration()), loc(operand));
        });
        var input = new MemberCall(Kind.ERASED, new FieldRead(outer.type(), outer.binding(), loc(projection.outerRead())),
                getElement, List.of(new LocalRead(Kind.INTEGER, projectionIndex.binding(), loc(projection.outerRead()))),
                loc(projection.outerRead()));
        var projected = new IndirectCall(collectCallback.result().carrier(),
                new FieldRead(collectCallback, collecting.binding(), loc(projection.callback())), List.of(input), loc(projection.callback()));
        var choice = new SelectExpr(Kind.ERASED, bound, projected,
                new NullLiteral(loc(projection.choice().getElseClause())), loc(projection.choice()));
        var projectionRead = new Function(indexedRead, Kind.ERASED, List.of(projectionIndex),
                List.of(collectReturn(choice, projection.choice())), loc(projection.get()), BodyKind.IMPLEMENTED, bind(projection.get().getDeclaration()));
        var snapshotSize = new MemberCall(Kind.INTEGER, new LocalRead(outer.type(), outer.binding(), loc(projection.size())),
                sequence ? memberBinding(originalIterable.getDirectMember("size", null, false)) : size, List.of(), loc(projection.size()));
        var fields = List.of(collectField(outer, at), collectField(collecting, at), collectField(resultNull, at),
                new State(listSize, Kind.INTEGER, false, loc(projection.size()), null));
        var savedSize = collectStore(listSize, snapshotSize, projection.size());
        var listLength = new FieldRead(Kind.INTEGER, listSize, loc(projection.size()));
        var methods = new ArrayList<>(List.of(
                new Function(size, Kind.INTEGER, List.of(), List.of(collectReturn(listLength, projection.size())), loc(projection.size())),
                new Function(nullable, Kind.BOOLEAN, List.of(), List.of(collectReturn(
                        new FieldRead(Kind.BOOLEAN, resultNull.binding(), at), projection.object())), at),
                projectionRead, projectedIterator(cursor, adapter)));
        if (sequence) {
            var lastIndex = projection.lastIndex();
            var slot = memberBinding(sequences.lastIndex().root());
            var result = optionalPrimitive(Kind.INTEGER);
            var read = new MemberCall(result, new FieldRead(outer.type(), outer.binding(), loc(lastIndex)), slot, List.of(), loc(lastIndex));
            methods.add(new Function(slot, result, List.of(), List.of(collectReturn(read, lastIndex)),
                    loc(lastIndex), BodyKind.IMPLEMENTED, bind(lastIndex.getDeclaration())));
        }
        return new ObjectType(adapter, false, false, null, List.of(MATERIALIZED_LIST_INPUT), null, fields,
                List.of(outer, collecting, resultNull), List.of(collectCapture(outer, projection.object()),
                        collectCapture(collecting, projection.object()), collectCapture(resultNull, projection.object()), savedSize),
                methods, StreamAbsence.NONE, at);
    }
    private Function projectedIterator(VerifiedListCollect.Cursor cursor, Reference adapter) {
        var saved = current;
        current = sequences.list().unit();
        try {
            var iterator = references.get(originalIterator);
            var iter = memberBinding(originalIterable.getDirectMember("iterator", null, false));
            var self = new ThisExpr(adapter, loc(cursor.object()));
            var available = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.GREATER,
                    new MemberCall(Kind.INTEGER, self, ArrayOwner.SIZE, List.of(), loc(cursor.nonempty())),
                    integer((Tree.NaturalLiteral) cursor.nonempty().getRightTerm(), false), loc(cursor.nonempty()));
            var open = new ConstructExpr(iterator, PROJECTED_CURSOR.binding(), List.of(self), loc(cursor.object()));
            return new Function(iter, iterator, List.of(),
                    List.of(stmt("if", null, null, available, List.of(collectReturn(open, cursor.object())),
                            List.of(collectReturn(new SingletonRead(EMPTY_ITERATOR, loc(cursor.empty())), cursor.empty())), cursor.branch())),
                    loc(cursor.method()), BodyKind.IMPLEMENTED, bind(cursor.method().getDeclarationModel()));
        } finally {
            current = saved;
        }
    }
    private Function listCollect(VerifiedListCollect collect, Parameter outer, Parameter collecting,
                                 Parameter resultNull, Parameter list) {
        var method = collect.method().getDeclarationModel();
        var receiver = new LocalRead(ARRAY, outer.binding(), loc(collect.branch()));
        var empty = new MemberCall(Kind.BOOLEAN, receiver, ArrayOwner.EMPTY, List.of(), loc(collect.branch()));
        return new Function(bind(method), SEQUENTIAL, List.of(outer, collecting, resultNull),
                List.of(stmt("if", null, null, empty, List.of(collectReturn(emptySequence(collect.empty()), collect.empty())),
                        materializeProjection(collect.projection(), receiver, collecting, resultNull, list, collect.array(), collect.result()),
                        collect.branch())), loc(collect.method()));
    }
    private List<Statement> materializeProjection(VerifiedListCollect.Projection projection, Expr receiver,
                                                  Parameter collecting, Parameter resultNull, Parameter list,
                                                  Tree.InvocationExpression snapshot, Tree.Return result) {
        var at = loc(projection.object());
        var nullBit = new LocalRead(Kind.BOOLEAN, resultNull.binding(), loc(snapshot));
        var created = new ConstructExpr(list.type(), ((Reference) list.type()).binding(),
                List.of(receiver, new LocalRead(collectCallback, collecting.binding(), at), nullBit), at);
        var array = new ConstructExpr(ARRAY, ARRAY.binding(), List.of(new LocalRead(list.type(), list.binding(),
                loc(snapshot)), nullBit), loc(snapshot));
        var sequence = new ConstructExpr(SEQUENTIAL, ARRAY_SEQUENCE.binding(), List.of(array), loc(result.getExpression().getTerm()));
        return List.of(stmt("local", list.binding(), list.type(), created, List.of(), List.of(), projection.object()),
                collectReturn(sequence, result));
    }
    private ObjectType projectedCursor(VerifiedListCollect.Cursor cursor, String getElement, Parameter list) {
        var iterator = references.get(originalIterator);
        var next = memberBinding(originalIterator.getDirectMember("next", null, false));
        var index = bind(cursor.index().getDeclarationModel());
        var size = bind(cursor.size().getDeclarationModel());
        var at = loc(cursor.object());
        var oldIndex = new FieldRead(Kind.INTEGER, index, loc(cursor.increment()));
        var length = new FieldRead(Kind.INTEGER, size, loc(cursor.exhausted()));
        var exhausted = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.GREATER_EQUAL, oldIndex, length, loc(cursor.exhausted()));
        var savedIndex = "$index";
        var read = new LocalRead(Kind.INTEGER, savedIndex, loc(cursor.increment()));
        var incremented = new BinaryExpr(Kind.INTEGER, BinaryOperator.ADD, read, new IntegerLiteral(1, loc(cursor.increment())), loc(cursor.increment()));
        var element = new MemberCall(Kind.ERASED, new FieldRead(list.type(), list.binding(), loc(cursor.read())),
                getElement, List.of(read), loc(cursor.read()));
        var finished = new SingletonRead(finishedSingleton(cursor.finished()), loc(cursor.finished()));
        var pull = new Function(next, Kind.ERASED, List.of(), List.of(
                stmt("if", null, null, exhausted, List.of(collectReturn(finished, cursor.finished())), List.of(
                        stmt("local", savedIndex, Kind.INTEGER, oldIndex, List.of(), List.of(), cursor.increment()),
                        collectStore(index, incremented, cursor.increment()),
                        collectReturn(element, cursor.read())), cursor.exhausted())),
                loc(cursor.next()), BodyKind.IMPLEMENTED, bind(cursor.next().getDeclaration()));
        var start = integer((Tree.NaturalLiteral) cursor.index().getSpecifierOrInitializerExpression().getExpression().getTerm(), false);
        var snapshot = new MemberCall(Kind.INTEGER, new LocalRead(list.type(), list.binding(), loc(cursor.size())), ArrayOwner.SIZE, List.of(), loc(cursor.size()));
        return new ObjectType(PROJECTED_CURSOR, false, false, null, List.of(iterator), null, List.of(
                collectField(list, at), new State(index, Kind.INTEGER, true, loc(cursor.index()), null),
                new State(size, Kind.INTEGER, false, loc(cursor.size()), null)), List.of(list),
                List.of(collectCapture(list, cursor.object()), collectStore(index, start, cursor.index()),
                        collectStore(size, snapshot, cursor.size())),
                List.of(pull), StreamAbsence.NONE, at);
    }
    private State collectField(Parameter capture, Location at) {
        return new State(capture.binding(), capture.type(), false, at, null);
    }
    private Statement collectCapture(Parameter capture, Node site) {
        return collectStore(capture.binding(), new LocalRead(capture.type(), capture.binding(), loc(site)), site);
    }
    private Function abstractCollectMember(String name, Kind result, List<Parameter> params, Node site) {
        return new Function(name, result, params, List.of(), loc(site), BodyKind.ABSTRACT, name);
    }
    private Statement collectReturn(Expr value, Node site) {
        return stmt("return", null, null, value, List.of(), List.of(), site);
    }
    private Function iterableCollect(VerifiedStreamUnit.CollectBody body) {
        var method = body.method().getDeclarationModel();
        var callback = new Parameter(collectCallback(body.method()),
                bind(method.getFirstParameterList().getParameters().getFirst().getModel()));
        var map = (org.eclipse.ceylon.model.typechecker.model.Function) originalMap;
        var mapArgument = parameterKind(map.getFirstParameterList().getParameters().getFirst(), body.map());
        var mapLocation = loc(body.map());
        var forwarded = boundary(new LocalRead(callback.type(), callback.binding(), mapLocation), mapArgument, body.map());
        var projected = new MemberCall(references.get(originalIterable), self(body.map()), memberBinding(map), List.of(forwarded), mapLocation);
        var sequenceLocation = loc(body.sequence());
        var materialized = new MemberCall(SEQUENTIAL, projected, memberBinding(sequenceSlot),
                List.of(new LocalRead(Kind.BOOLEAN, SEQUENCE_NULLABILITY, sequenceLocation)), sequenceLocation);
        return new Function(bind(method), SEQUENTIAL, List.of(callback, sequenceParameter()),
                List.of(collectReturn(materialized, body.sequence())), loc(body.method()), BodyKind.OVERRIDABLE, bind(method));
    }
    private boolean chainMethod(Declaration declaration) {
        return declaration != null && inheritedChain != null
                && (declaration == inheritedChain.root() || declaration == emptyChain);
    }

    private Function iterableChain() {
        var method = inheritedChain.root();
        var iterable = references.get(originalIterable);
        var other = new Parameter(iterable, bind(method.getFirstParameterList().getParameters().getFirst().getModel()));
        var wrapper = inheritedChain.wrapper();
        var result = new ConstructExpr(iterable, CHAIN_STREAM.binding(), List.of(self(wrapper),
                new LocalRead(iterable, other.binding(), loc(wrapper))), loc(wrapper));
        return new Function(memberBinding(method), iterable, List.of(other), List.of(collectReturn(result, wrapper)),
                loc(inheritedChain.method()), BodyKind.OVERRIDABLE, bind(method));
    }

    private Function emptyChain(Tree.MethodDeclaration method) {
        var syntax = method.getSpecifierExpression().getExpression().getTerm();
        var parameter = ((Tree.BaseMemberExpression) syntax).getDeclaration();
        var iterable = references.get(originalIterable);
        var other = new Parameter(iterable, bind(parameter));
        return new Function(memberBinding(method.getDeclarationModel()), iterable, List.of(other),
                List.of(collectReturn(new LocalRead(iterable, other.binding(), loc(syntax)), syntax)),
                loc(method), BodyKind.IMPLEMENTED, bind(method.getDeclarationModel()));
    }

    private void addChainOwner(List<ObjectType> objects) {
        var saved = current;
        var savedUnit = unit;
        try {
            current = inheritedChain.unit();
            unit = current.compilationUnit().getUnit();
            var iterable = references.get(originalIterable);
            var iterator = references.get(originalIterator);
            var openSlot = memberBinding(originalIterable.getDirectMember("iterator", null, false));
            var first = new Parameter(iterable, "$first");
            var second = new Parameter(iterable, "$second");
            var captures = List.of(first, second);
            var wrapper = inheritedChain.wrapper();
            var construction = inheritedChain.construction();
            var open = inheritedChain.iterator();
            var result = new ConstructExpr(iterator, CHAIN_CURSOR.binding(),
                    List.of(sliceField(first, construction), sliceField(second, construction)), loc(construction));
            var openBody = new Function(openSlot, iterator, List.of(), List.of(collectReturn(result, construction)),
                    loc(open), BodyKind.IMPLEMENTED, bind(open.getDeclaration()));
            var methods = new ArrayList<>(List.of(openBody,
                    chainQuery(inheritedChain.empty(), Kind.BOOLEAN, first, second, List.of())));
            if (selectedIterableRead("size"))
                methods.add(chainQuery(inheritedChain.size(), Kind.INTEGER, first, second, List.of()));
            for (var syntax : inheritedChain.predicates()) {
                var method = (org.eclipse.ceylon.model.typechecker.model.Function) syntax.getDeclaration();
                if (members.contains(method.getRefinedDeclaration()))
                    methods.add(chainQuery(syntax, scalar(method.getType(), syntax), first, second, chainCallback(syntax)));
            }
            for (var search : inheritedChain.searches())
                if (members.contains(search.syntax().getDeclaration().getRefinedDeclaration()))
                    methods.add(chainSearch(search, first, second));
            objects.add(new ObjectType(CHAIN_STREAM, false, false, null, List.of(iterable), null,
                    captures.stream().map(capture -> collectField(capture, loc(wrapper))).toList(), captures,
                    captures.stream().map(capture -> collectCapture(capture, wrapper)).toList(), methods,
                    StreamAbsence.MAY_BE_EMPTY, loc(wrapper)));
        } finally {
            current = saved;
            unit = savedUnit;
        }
    }

    private List<Parameter> chainCallback(Tree.SpecifierStatement syntax) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) syntax.getDeclaration();
        var slot = (org.eclipse.ceylon.model.typechecker.model.Function) method.getRefinedDeclaration();
        return List.of(new Parameter(parameterKind(slot.getFirstParameterList().getParameters().getFirst(), syntax),
                bind(method.getFirstParameterList().getParameters().getFirst().getModel())));
    }

    private Function chainSearch(VerifiedStreamChain.Search search, Parameter left, Parameter right) {
        var syntax = search.syntax();
        var body = (Tree.DefaultOp) syntax.getSpecifierExpression().getExpression().getTerm();
        var slot = memberBinding(syntax.getDeclaration().getRefinedDeclaration());
        var parameters = chainCallback(syntax);
        var first = search.rightFirst() ? right : left;
        var second = search.rightFirst() ? left : right;
        var primary = chainQueryOperand(OPEN_STREAM_OPTIONAL, first, slot, parameters, body.getLeftTerm());
        var fallback = chainQueryOperand(OPEN_STREAM_OPTIONAL, second, slot, parameters, body.getRightTerm());
        var binding = "$match";
        var save = stmt("local", binding, OPEN_STREAM_OPTIONAL, primary, List.of(), List.of(), body.getLeftTerm());
        var read = new LocalRead(OPEN_STREAM_OPTIONAL, binding, loc(body.getLeftTerm()));
        var result = new SelectExpr(OPEN_STREAM_OPTIONAL, new PresentExpr(read, loc(body)), read, fallback, loc(body));
        return new Function(slot, OPEN_STREAM_OPTIONAL, parameters, List.of(save, collectReturn(result, body)),
                loc(syntax), BodyKind.IMPLEMENTED, bind(syntax.getDeclaration()));
    }

    private Function chainQuery(Tree.SpecifierStatement syntax, Kind kind, Parameter first, Parameter second,
                                List<Parameter> parameters) {
        var body = (Tree.BinaryOperatorExpression) syntax.getSpecifierExpression().getExpression().getTerm();
        var slot = memberBinding(syntax.getDeclaration().getRefinedDeclaration());
        var operator = switch (body) {
            case Tree.AndOp ignored -> BinaryOperator.AND;
            case Tree.OrOp ignored -> BinaryOperator.OR;
            case Tree.SumOp ignored -> BinaryOperator.ADD;
            default -> throw new IllegalStateException("Unexpected verified chain query");
        };
        var left = chainQueryOperand(kind, first, slot, parameters, body.getLeftTerm());
        var right = chainQueryOperand(kind, second, slot, parameters, body.getRightTerm());
        var result = new BinaryExpr(kind, operator, left, right, loc(body));
        return new Function(slot, kind, parameters, List.of(collectReturn(result, syntax)),
                loc(syntax), BodyKind.IMPLEMENTED, bind(syntax.getDeclaration()));
    }

    private Expr chainQueryOperand(Kind result, Parameter operand, String slot, List<Parameter> parameters, Node term) {
        var at = loc(term);
        var arguments = parameters.stream().<Expr>map(p -> new LocalRead(p.type(), p.binding(), at)).toList();
        return new MemberCall(result, sliceField(operand, term), slot, arguments, at);
    }

    private void addChainedCursor(List<ObjectType> objects) {
        var saved = current;
        var savedUnit = unit;
        try {
            var iterable = references.get(originalIterable);
            objects.add(chainedCursor(inheritedChain.cursor(), new Parameter(iterable, "$first"),
                    new Parameter(iterable, "$second")));
        } finally {
            current = saved;
            unit = savedUnit;
        }
    }

    private ObjectType chainedCursor(VerifiedStreamChain.Cursor body, Parameter first, Parameter second) {
        current = body.unit();
        unit = current.compilationUnit().getUnit();
        var iterator = references.get(originalIterator);
        var openSlot = memberBinding(originalIterable.getDirectMember("iterator", null, false));
        var nextSlot = memberBinding(originalIterator.getDirectMember("next", null, false));
        var iter = stored(body.iterator().getDeclarationModel(), iterator, true, body.iterator());
        var more = stored(body.more().getDeclarationModel(), Kind.BOOLEAN, true, body.more());
        var initial = new MemberCall(iterator,
                new LocalRead(first.type(), first.binding(), loc(body.iterator())), openSlot, List.of(), loc(body.iterator()));
        var initialize = List.of(collectCapture(second, body.owner()), collectStore(iter.field(), initial, body.iterator()),
                collectStore(more.field(), new BooleanLiteral(true, loc(body.more())), body.more()));
        var payload = nextResult(Kind.ERASED);
        var pull = chainPull(iter, nextSlot, payload, body.element());
        var element = bind(body.element().getDeclarationModel());
        var save = stmt("local", element, payload, pull, List.of(), List.of(), body.element());
        var previous = new LocalRead(payload, element, loc(body.transition()));
        var finished = new FinishedTest(previous, finishedSingleton(body.transition()), false, loc(body.transition()));
        var transition = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND,
                new FieldRead(Kind.BOOLEAN, more.field(), loc(body.transition())), finished, loc(body.transition()));
        var openSecond = new MemberCall(iterator, sliceField(second, body.openSecond()), openSlot, List.of(), loc(body.openSecond()));
        var switched = List.of(collectStore(iter.field(), openSecond, body.openSecond()),
                collectStore(more.field(), new BooleanLiteral(false, loc(body.clearMore())), body.clearMore()),
                collectReturn(chainPull(iter, nextSlot, payload, body.pullSecond()), body.pullSecond()));
        var unswitched = List.of(collectReturn(previous, body.currentElement()));
        var advance = new Function(nextSlot, payload, List.of(), List.of(save,
                stmt("if", null, null, transition, switched, unswitched, body.transition())),
                loc(body.next()), BodyKind.IMPLEMENTED, bind(body.next().getDeclarationModel()));
        return new ObjectType(CHAIN_CURSOR, false, false, null, List.of(iterator), null,
                List.of(collectField(second, loc(body.owner())), iter, more), List.of(first, second),
                initialize, List.of(advance), StreamAbsence.NONE, loc(body.owner()));
    }

    private Expr chainPull(State iter, String slot, Kind result, Node source) {
        return new MemberCall(result, new FieldRead(iter.type(), iter.field(), loc(source)), slot, List.of(), loc(source));
    }

    private Function iterableSlice(VerifiedStreamSlice slice) {
        var iterable = references.get(originalIterable);
        var count = new Parameter(Kind.INTEGER, bind(slice.count()));
        bindingKinds.put(slice.count(), Kind.INTEGER);
        var test = expr(slice.nonpositive());
        var immediate = slice.cursor() == null ? self(slice.emptyOrSelf()) : emptySequence(slice.emptyOrSelf());
        var source = new Parameter(iterable, "$source");
        var wrapper = streamSliceWrapper(slice, source, count);
        var construct = new ConstructExpr(iterable, wrapper.binding(), List.of(self(slice.wrapper()),
                new LocalRead(Kind.INTEGER, count.binding(), loc(slice.wrapper()))), loc(slice.wrapper()));
        var branch = stmt("if", null, null, test, List.of(collectReturn(immediate, slice.emptyOrSelf())),
                List.of(collectReturn(construct, slice.wrapper())), slice.branch());
        return new Function(memberBinding(slice.root()), iterable, List.of(count), List.of(branch), loc(slice.method()),
                BodyKind.OVERRIDABLE, bind(slice.root()));
    }
    private Reference streamSliceWrapper(VerifiedStreamSlice slice, Parameter source, Parameter count) {
        var iterator = references.get(originalIterator);
        var savedOwner = owner;
        var savedResult = functionResult;
        var savedFormal = formalOwner;
        owner = slice.wrapper().getAnonymousClass();
        formalOwner = false;
        var wrapper = new Reference("$streamSlice" + bind(slice.root()));
        references.put(owner, wrapper);
        verifiedCaptures.put(slice.count(), count);
        streamSliceOuter.put(slice.source(), source);
        try {
            var open = slice.iterator();
            registerVerifiedRefinement(open.getDeclarationModel());
            var methods = new ArrayList<Function>();
            if (slice.cursor() == null) {
                methods.add(function(open));
            } else {
                var first = slice.first();
                registerVerifiedRefinement(first.getDeclaration());
                streamSliceOuter.put(slice.firstSource(), source);
                methods.add(sequenceShortcut(first));
                var upstream = slice.upstream().getDeclarationModel();
                var initialization = statement(slice.upstream());
                var saved = new Parameter(iterator, bind(upstream));
                var cursor = streamSliceCursor(slice.cursor(), upstream, saved, count);
                var construct = new ConstructExpr(iterator, cursor.binding(), List.of(localRead(upstream, open),
                        sliceField(count, open)), loc(slice.cursor().object()));
                methods.add(new Function(memberBinding(open.getDeclarationModel()), iterator, List.of(),
                        List.of(initialization, collectReturn(construct, slice.iteratorResult())), loc(open),
                        BodyKind.IMPLEMENTED, bind(open.getDeclarationModel())));
            }
            var captures = List.of(source, count);
            streamObjects.add(new ObjectType(wrapper, false, false, null, List.of(references.get(originalIterable)),
                    null, captures.stream().map(capture -> collectField(capture, loc(slice.wrapper()))).toList(), captures,
                    captures.stream().map(capture -> collectCapture(capture, slice.wrapper())).toList(),
                    methods, StreamAbsence.MAY_BE_EMPTY, loc(slice.wrapper())));
            return wrapper;
        } finally {
            verifiedCaptures.clear();
            streamSliceOuter.clear();
            owner = savedOwner;
            functionResult = savedResult;
            formalOwner = savedFormal;
        }
    }
    private Reference streamSliceCursor(VerifiedStreamSlice.Cursor cursor, Declaration upstream, Parameter saved, Parameter count) {
        var previous = owner;
        owner = cursor.object().getAnonymousClass();
        var type = new Reference("$takeCursor");
        references.put(owner, type);
        verifiedCaptures.put(upstream, saved);
        try {
            var index = cursor.index();
            var counter = stored(index.getDeclarationModel(), Kind.INTEGER, true, index);
            var initial = expr(index.getSpecifierOrInitializerExpression().getExpression());
            var model = cursor.next().getDeclaration();
            registerVerifiedRefinement(model);
            var cutoff = cursor.cutoff();
            var pull = expr(cursor.pull());
            var choice = new SelectExpr(pull.type(), expr(cutoff.getLeftTerm()),
                    boundary(expr(cutoff.getRightTerm()), pull.type(), cutoff), pull, loc(cutoff));
            var next = new Function(memberBinding(model), pull.type(), List.of(), List.of(collectReturn(choice, cursor.next())),
                    loc(cursor.next()), BodyKind.IMPLEMENTED, bind(model));
            var at = loc(cursor.object());
            streamObjects.add(new ObjectType(type, false, false, null, List.of(references.get(originalIterator)), null,
                    List.of(collectField(saved, at), collectField(count, at), counter), List.of(saved, count),
                    List.of(collectCapture(saved, cursor.object()), collectCapture(count, cursor.object()),
                            collectStore(counter.field(), initial, index)), List.of(next), StreamAbsence.NONE, at));
            return type;
        } finally {
            verifiedCaptures.remove(upstream);
            owner = previous;
        }
    }
    private void registerVerifiedRefinement(Declaration declaration) {
        members.add(declaration);
        memberRoots.put(declaration, declaration.getRefinedDeclaration());
    }

    private boolean indexedMember(Declaration member) {
        return inheritedIndexed != null && member instanceof Value
                && member.getRefinedDeclaration() == inheritedIndexed.root();
    }

    private boolean singletonOwner(Declaration declaration) {
        return indexedOwners != null && declaration == indexedOwners.singleton().declaration();
    }

    private Kind indexedPayload(Type type, Unit checking) {
        if (type.isExactly(checking.getStringType())) return Kind.STRING;
        if (nullableString(type, checking)) return Kind.NULLABLE_STRING;
        if (type.isExactly(checking.getIntegerType())) return Kind.INTEGER;
        return null;
    }

    private Kind singletonPayload(Type type, Unit checking) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        return singletonOwner(exact.getDeclaration()) && exact.getVarianceOverrides().isEmpty()
                ? indexedPayload(exact.getTypeArgumentList().getFirst(), checking) : null;
    }

    private boolean singletonTransport(Type type) {
        if (type == null) return false;
        var exact = type.resolveAliases();
        var checking = originalIterable.getUnit();
        if (singletonPayload(exact, checking) != null) return true;
        if (exact.getDeclaration() != originalIterable || !exact.getVarianceOverrides().isEmpty()) return false;
        var arguments = exact.getTypeArgumentList();
        return indexedPayload(arguments.getFirst(), checking) != null
                && (arguments.getLast().isNothing() || arguments.getLast().isExactly(checking.getNullType()));
    }

    private SequenceViewUses.BoundedStreamUses privateSingletonUses() {
        return new SequenceViewUses.BoundedStreamUses(this::singletonTransport, Set.of(),
                originalIterator.getDirectMember("next", null, false),
                member -> indexedMember(member.getDeclaration()) && indexedApplication(member) != null,
                Set.of(), Set.of(),
                "A Singleton indexed receiver requires direct indexed access, an immutable local or a direct typed helper");
    }

    private void selectPrivateSingletons(List<CheckedUnit> units) {
        var roots = new ArrayList<Tree.InvocationExpression>();
        for (var source : units) source.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression call) {
                if (LinkedSingleton.constructor(call) && LinkedSingleton.application(call.getTypeModel())) roots.add(call);
                super.visit(call);
            }
        });
        new SequenceViewUses(privateSingletonUses(), new ArrayList<>()).selectPrivateStreamRoots(units, roots, (root, bindings) -> {
            privateSingletonRoots.add(root);
            for (var model : bindings) {
                if (model instanceof TypedDeclaration typed && LinkedSingleton.application(typed.getType()))
                    privateSingletonBindings.add(model);
            }
        });
    }

    private static Declaration singletonSiteDeclaration(Node site) {
        return switch (site) {
            case Tree.Declaration declaration -> declaration.getDeclarationModel();
            case Tree.Parameter parameter -> parameter.getParameterModel().getModel();
            case Tree.StaticMemberOrTypeExpression member -> member.getDeclaration();
            case Tree.InvocationExpression call when call.getPrimary() instanceof Tree.BaseMemberExpression method ->
                method.getDeclaration();
            default -> null;
        };
    }

    private boolean privateSingletonSite(Node site) {
        return !sourceLibrary && (privateSingletonRoots.contains(site)
                || privateSingletonBindings.contains(singletonSiteDeclaration(site)));
    }

    private void rejectPrivateSingletonSlot(Tree.Term receiver, Node site) {
        if (linkedSingleton && LinkedSingleton.application(receiver.getTypeModel()) && privateSingletonSite(ungroup(receiver)))
            reject(site, "A Singleton<Integer> helper cannot mix public and private indexed uses");
    }

    private boolean directEmptyIndexed(Tree.QualifiedMemberExpression member) {
        var checked = member.getPrimary().getTypeModel();
        return indexedOwners != null && member.getDeclaration() == indexedOwners.empty().getDeclarationModel()
                && checked != null && checked.isExactly(member.getUnit().getEmptyType());
    }

    private IndexedApplication indexedApplication(Tree.QualifiedMemberExpression member) {
        var checked = member.getPrimary().getTypeModel();
        if (checked == null) return null;
        var source = checked.resolveAliases();
        if (indexedOwners != null && member.getDeclaration() == indexedOwners.indexed().getDeclaration()) {
            var payload = singletonPayload(source, member.getUnit());
            return payload == null ? null : new IndexedApplication(payload, StreamAbsence.NONEMPTY);
        }
        if (member.getDeclaration() != inheritedIndexed.root() || source.getDeclaration() != originalIterable
                || !source.getVarianceOverrides().isEmpty()) return null;
        var types = source.getTypeArgumentList();
        var checking = member.getUnit();
        var element = types.getFirst();
        var absence = types.getLast();
        if (!absence.isNothing() && !absence.isExactly(checking.getNullType())) return null;
        var kind = indexedPayload(element, checking);
        if (kind == null) return null;
        return new IndexedApplication(kind, absence.isNothing() ? StreamAbsence.NONEMPTY : StreamAbsence.MAY_BE_EMPTY);
    }

    private Type indexedElement(IndexedApplication application) {
        return application.element() == Kind.NULLABLE_STRING ? unit.getOptionalType(unit.getStringType())
                : pairedInputType(application.element());
    }

    private String indexedSlot(IndexedApplication application) {
        return memberBinding(inheritedIndexed.root()) + "$" + application.element() + "$" + application.absence();
    }

    private Expr indexedRead(Tree.QualifiedMemberExpression member) {
        if (directEmptyIndexed(member)) {
            if (!member.getTypeModel().isExactly(unit.getEmptyType()))
                reject(member, "Empty.indexed requires the checked Empty result");
            var target = new CastExpr(EMPTY_SEQUENCE, receiver(member), loc(member));
            return new MemberCall(SEQUENTIAL, target, emptyIndexedSlot(), List.of(), loc(member));
        }
        var application = indexedApplication(member);
        if (application == null)
            reject(member, "Iterable.indexed requires a direct exact Iterable or Singleton of Integer, String or String?");
        var source = member.getPrimary().getTypeModel().getSupertype(originalIterable);
        var element = unit.getEntryType(unit.getIntegerType(), source.getTypeArgumentList().getFirst());
        var expected = application.absence() == StreamAbsence.NONEMPTY
                ? unit.getNonemptyIterableType(element) : unit.getIterableType(element);
        if (!member.getTypeModel().isExactly(expected))
            reject(member, "Iterable.indexed requires its exact checked Entry and absence arguments");
        return new MemberCall(scalar(expected, member), receiver(member), indexedSlot(application), List.of(), loc(member));
    }

    private Function indexedGetter(IndexedApplication application) {
        var body = inheritedIndexed;
        var iterable = references.get(originalIterable);
        var wrapper = new Reference(indexedSlot(application) + "$view");
        var source = new Parameter(iterable, "$source");
        var result = new ConstructExpr(iterable, wrapper.binding(), List.of(self(body.getter())), loc(body.wrapper()));
        addIndexedWrapper(body, application, wrapper, source);
        return new Function(indexedSlot(application), iterable, List.of(), List.of(collectReturn(result, body.wrapper())),
                loc(body.getter()), BodyKind.OVERRIDABLE, bind(body.root()));
    }

    private String emptyIndexedSlot() {
        return memberBinding(inheritedIndexed.root()) + "$empty";
    }

    private Function emptyIndexedGetter(String slot, Kind result) {
        var getter = indexedOwners.empty();
        var term = getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
        return new Function(slot, result, List.of(), List.of(collectReturn(new ThisExpr(EMPTY_SEQUENCE, loc(term)), term)),
                loc(getter), BodyKind.IMPLEMENTED, bind(getter.getDeclarationModel()));
    }

    private Reference indexedSingleton(Kind payload) {
        return new Reference("$indexedSingleton$" + payload);
    }

    private Expr constructIndexedSingleton(Tree.InvocationExpression call) {
        var payload = singletonPayload(call.getTypeModel(), call.getUnit());
        var positional = call.getPositionalArgumentList();
        if (payload == null || call.getNamedArgumentList() != null || positional == null
                || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Singleton indexed receivers require one listed Integer, String or String? item");
        var argument = ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
        var item = expr(argument);
        consume(item, payload, argument);
        return new ConstructExpr(references.get(originalIterable), indexedSingleton(payload).binding(),
                List.of(boundary(item, payload, argument)), loc(call));
    }

    private void addIndexedSingletons() {
        var body = indexedOwners;
        var savedSource = current;
        var savedUnit = unit;
        var savedActuals = typeActuals;
        current = body.singleton().unit();
        unit = current.compilationUnit().getUnit();
        var iterable = references.get(originalIterable);
        var source = body.singleton().syntax();
        try {
            for (var payload : singletonPayloads) {
                var type = indexedSingleton(payload);
                var captured = new Parameter(payload, bind(body.captured()));
                var methods = new ArrayList<Function>();
                methods.add(singletonIterator(type, captured, body.cursor()));
                for (var application : indexedApplications) {
                    if (application.element() != payload) continue;
                    typeActuals = Map.of(body.element(), indexedElement(application));
                    methods.add(singletonIndexed(application, captured));
                }
                var parameter = body.parameter();
                streamObjects.add(new ObjectType(type, false, false, null, List.of(iterable), null,
                        List.of(collectField(captured, loc(parameter))), List.of(captured),
                        List.of(collectCapture(captured, parameter)), methods, StreamAbsence.NONEMPTY, loc(source)));
            }
        } finally {
            typeActuals = savedActuals;
            unit = savedUnit;
            current = savedSource;
        }
    }

    private Function singletonIndexed(IndexedApplication application, Parameter captured) {
        var body = indexedOwners;
        var model = body.indexed().getDeclaration();
        var site = body.result();
        var copy = stmt("local", captured.binding(), captured.type(), sliceField(captured, body.parameter()),
                List.of(), List.of(), body.parameter());
        bindingKinds.put(body.captured(), captured.type());
        try {
            var result = enumeration(site);
            return new Function(indexedSlot(application), result.type(), List.of(),
                    List.of(copy, collectReturn(result, site)), loc(body.indexed()), BodyKind.IMPLEMENTED, bind(model));
        } finally {
            bindingKinds.remove(body.captured());
        }
    }

    private Function singletonIterator(Reference type, Parameter captured, VerifiedIndexedOwners.Cursor body) {
        var cursor = new Reference(type.binding() + "$cursor");
        var iterator = references.get(originalIterator);
        var done = new State(bind(body.done().getDeclarationModel()), Kind.BOOLEAN, true, loc(body.done()), null);
        var result = nextResult(captured.type());
        var test = new FieldRead(Kind.BOOLEAN, done.field(), loc(body.condition()));
        var finish = boundary(expr(body.exhausted().getExpression()), result, body.exhausted());
        var advance = collectStore(done.field(), expr(body.advance().getSpecifierExpression().getExpression()), body.advance());
        var item = boundary(sliceField(captured, body.item()), result, body.item());
        var branch = stmt("if", null, null, test, List.of(collectReturn(finish, body.exhausted())),
                List.of(advance, collectReturn(item, body.item())), body.test());
        var nextModel = body.next().getDeclarationModel();
        registerVerifiedRefinement(nextModel);
        var next = new Function(memberBinding(nextModel), result, List.of(), List.of(branch), loc(body.next()),
                BodyKind.IMPLEMENTED, bind(nextModel));
        var initial = expr(body.done().getSpecifierOrInitializerExpression().getExpression());
        streamObjects.add(new ObjectType(cursor, false, false, null, List.of(iterator), null,
                List.of(collectField(captured, loc(body.object())), done), List.of(captured),
                List.of(collectCapture(captured, body.object()), collectStore(done.field(), initial, body.done())),
                List.of(next), StreamAbsence.NONE, loc(body.object())));
        var opened = new ConstructExpr(iterator, cursor.binding(), List.of(sliceField(captured, body.iterator())), loc(body.object()));
        var iteratorModel = body.iterator().getDeclarationModel();
        registerVerifiedRefinement(iteratorModel);
        return new Function(memberBinding(iteratorModel), iterator, List.of(), List.of(collectReturn(opened, body.object())),
                loc(body.iterator()), BodyKind.IMPLEMENTED, bind(iteratorModel));
    }

    private void addIndexedWrapper(VerifiedIndexed body, IndexedApplication application, Reference wrapper, Parameter source) {
        var iterator = references.get(originalIterator);
        var savedOwner = owner;
        var savedActuals = typeActuals;
        owner = body.wrapper().getAnonymousClass();
        references.put(owner, wrapper);
        streamSliceOuter.put(body.source(), source);
        var variables = originalIterable.getTypeParameters();
        typeActuals = Map.of(variables.getFirst(), indexedElement(application),
                variables.getLast(), application.absence() == StreamAbsence.NONEMPTY ? unit.getNothingType() : unit.getNullType());
        try {
            var upstream = body.upstream().getDeclarationModel();
            var saved = new Parameter(iterator, bind(upstream));
            var opening = expr(body.upstream().getSpecifierExpression().getExpression());
            var initialize = stmt("local", saved.binding(), iterator, opening, List.of(), List.of(), body.upstream());
            var cursor = addIndexedCursor(body, application.element(), wrapper, upstream, saved);
            var result = new ConstructExpr(iterator, cursor.binding(), List.of(new LocalRead(iterator, saved.binding(), loc(body.upstream()))),
                    loc(body.cursor()));
            var open = body.iterator().getDeclaration();
            registerVerifiedRefinement(open);
            var method = new Function(memberBinding(open), iterator, List.of(),
                    List.of(initialize, collectReturn(result, body.cursor())), loc(body.iterator()), BodyKind.IMPLEMENTED, bind(open));
            var at = loc(body.wrapper());
            streamObjects.add(new ObjectType(wrapper, false, false, null, List.of(references.get(originalIterable)), null,
                    List.of(collectField(source, at)), List.of(source), List.of(collectCapture(source, body.wrapper())),
                    List.of(method), application.absence(), at));
        } finally {
            typeActuals = savedActuals;
            streamSliceOuter.remove(body.source());
            owner = savedOwner;
        }
    }

    private Reference addIndexedCursor(VerifiedIndexed body, Kind payload, Reference wrapper, Declaration upstream, Parameter capture) {
        var savedOwner = owner;
        var cursor = new Reference(wrapper.binding() + "$cursor");
        owner = body.cursor().getAnonymousClass();
        references.put(owner, cursor);
        verifiedCaptures.put(upstream, capture);
        try {
            var counter = body.counter();
            var state = stored(counter.getDeclarationModel(), Kind.INTEGER, true, counter);
            var initialize = collectStore(state.field(), expr(counter.getSpecifierOrInitializerExpression().getExpression()), counter);
            var method = indexedNext(body, payload);
            var at = loc(body.cursor());
            streamObjects.add(new ObjectType(cursor, false, false, null, List.of(references.get(originalIterator)), null,
                    List.of(collectField(capture, at), state), List.of(capture),
                    List.of(collectCapture(capture, body.cursor()), initialize), List.of(method), StreamAbsence.NONE, at));
            return cursor;
        } finally {
            verifiedCaptures.remove(upstream);
            owner = savedOwner;
        }
    }

    private Function indexedNext(VerifiedIndexed body, Kind payload) {
        var declaration = body.next().getDeclaration();
        registerVerifiedRefinement(declaration);
        var result = scalar(((org.eclipse.ceylon.model.typechecker.model.Function) declaration).getType(), body.next());
        var pull = expr(body.pull());
        var snapshot = "$s" + nextSnapshot++;
        var save = stmt("local", snapshot, pull.type(), pull, List.of(), List.of(), body.pulled());
        var read = new LocalRead(pull.type(), snapshot, loc(body.pulled()));
        var done = new FinishedTest(read, finishedSingleton(body.finished()), false, loc(body.finished()));
        var finished = boundary(expr(body.finished().getExpression()), result, body.finished());
        var item = (Tree.BaseMemberExpression) body.yielded().getRightTerm();
        var binding = item.getDeclaration();
        bindingKinds.put(binding, payload);
        var present = stmt("local", bind(binding), payload, boundary(read, payload, item), List.of(), List.of(), item);
        var yielded = boundary(expr(body.yielded()), result, body.yielded());
        var branch = stmt("if", null, null, done, List.of(collectReturn(finished, body.finished())),
                List.of(present, collectReturn(yielded, body.yielded())), body.choice());
        return new Function(memberBinding(declaration), result, List.of(), List.of(save, branch),
                loc(body.next()), BodyKind.IMPLEMENTED, bind(declaration));
    }

    private boolean adjacentMember(Declaration member) {
        return inheritedPaired != null && (member == inheritedPaired.root()
                || emptyPaired != null && member == emptyPaired.getDeclarationModel());
    }

    private Kind adjacentPayload(Tree.QualifiedMemberExpression member, Unit checking) {
        var sourceType = member.getPrimary().getTypeModel();
        if (sourceType == null) return null;
        var source = sourceType.resolveAliases();
        if (emptyPaired != null && member.getDeclaration() == emptyPaired.getDeclarationModel()) {
            var empty = (Value) checking.getLanguageModuleDeclaration("empty");
            return source.isExactly(checking.getEmptyType()) || source.isExactly(empty.getType()) ? Kind.INTEGER : null;
        }
        if (source.getDeclaration() != originalIterable || !source.getVarianceOverrides().isEmpty()) return null;
        var arguments = source.getTypeArgumentList();
        if (!arguments.getLast().isExactly(checking.getNullType())
                && !arguments.getLast().isExactly(checking.getNothingType())) return null;
        var element = arguments.getFirst();
        if (element.isExactly(checking.getIntegerType())) return Kind.INTEGER;
        return element.isExactly(checking.getOptionalType(checking.getIntegerType())) ? optionalPrimitive(Kind.INTEGER) : null;
    }

    private String adjacentSlot(Kind payload) {
        return memberBinding(inheritedPaired.root()) + (payload == Kind.INTEGER ? "$integer" : "$nullableInteger");
    }

    private Expr adjacentRead(Tree.QualifiedMemberExpression member) {
        var payload = adjacentPayload(member, unit);
        if (payload == null) reject(member, "Iterable.paired requires a direct exact Integer or Integer? stream or canonical Empty");
        var source = receiver(member);
        var iterable = references.get(originalIterable);
        var result = new MemberCall(iterable, source, adjacentSlot(payload), List.of(), loc(member));
        return boundary(result, scalar(member.getTypeModel(), member), member);
    }

    private Function adjacentGetter(Kind payload) {
        var body = inheritedPaired;
        var iterable = references.get(originalIterable);
        var wrapper = new Reference(adjacentSlot(payload) + "$stream");
        var source = new Parameter(iterable, "$source");
        var result = new ConstructExpr(iterable, wrapper.binding(), List.of(self(body.getter())), loc(body.wrapper()));
        addAdjacentWrapper(body, payload, wrapper, source);
        return new Function(adjacentSlot(payload), iterable, List.of(), List.of(collectReturn(result, body.wrapper())),
                loc(body.getter()), BodyKind.OVERRIDABLE, bind(body.root()));
    }

    private void addAdjacentWrapper(VerifiedAdjacentPairs body, Kind payload, Reference wrapper, Parameter source) {
        var iterator = references.get(originalIterator);
        var savedOwner = owner;
        var savedResult = functionResult;
        var savedFormal = formalOwner;
        var savedActuals = typeActuals;
        owner = body.wrapper().getAnonymousClass();
        formalOwner = false;
        typeActuals = Map.of(originalIterable.getTypeParameters().getFirst(), pairedInputType(payload));
        references.put(owner, wrapper);
        streamSliceOuter.put(body.source(), source);
        try {
            var upstream = body.upstream().getDeclarationModel();
            var saved = new Parameter(iterator, bind(upstream));
            bindingKinds.put(upstream, iterator);
            var opening = expr(body.upstream().getSpecifierExpression().getExpression());
            var initialize = stmt("local", saved.binding(), iterator, opening, List.of(), List.of(), body.upstream());
            var cursor = addAdjacentCursor(body, wrapper, upstream, saved);
            var result = new ConstructExpr(iterator, cursor.binding(), List.of(localRead(upstream, body.upstream())), loc(body.cursor()));
            var open = body.iterator().getDeclaration();
            registerVerifiedRefinement(open);
            var method = new Function(memberBinding(open), iterator, List.of(),
                    List.of(initialize, collectReturn(result, body.cursor())), loc(body.iterator()), BodyKind.IMPLEMENTED, bind(open));
            streamObjects.add(new ObjectType(wrapper, false, false, null, List.of(references.get(originalIterable)), null,
                    List.of(collectField(source, loc(body.wrapper()))), List.of(source), List.of(collectCapture(source, body.wrapper())),
                    List.of(method), StreamAbsence.MAY_BE_EMPTY, loc(body.wrapper())));
        } finally {
            streamSliceOuter.remove(body.source());
            owner = savedOwner;
            formalOwner = savedFormal;
            functionResult = savedResult;
            typeActuals = savedActuals;
        }
    }

    private Reference addAdjacentCursor(VerifiedAdjacentPairs body, Reference wrapper, Declaration upstream, Parameter capture) {
        var savedOwner = owner;
        var savedHead = adjacentHead;
        var savedPairResult = pairedCursorResult;
        var cursor = new Reference(wrapper.binding() + "$cursor");
        owner = body.cursor().getAnonymousClass();
        references.put(owner, cursor);
        verifiedCaptures.put(upstream, capture);
        adjacentHead = body.head();
        pairedCursorResult = body.pair();
        try {
            var previous = body.previous();
            var model = previous.getDeclarationModel();
            var state = stored(model, scalar(model.getType(), previous), true, previous);
            var value = expr(previous.getSpecifierOrInitializerExpression().getExpression());
            consume(value, state.type(), previous);
            var seed = collectStore(state.field(), boundary(value, state.type(), previous), previous);
            registerVerifiedRefinement(body.next().getDeclarationModel());
            var next = function(body.next());
            var at = loc(body.cursor());
            streamObjects.add(new ObjectType(cursor, false, false, null, List.of(references.get(originalIterator)), null,
                    List.of(collectField(capture, at), state), List.of(capture),
                    List.of(collectCapture(capture, body.cursor()), seed), List.of(next), StreamAbsence.NONE, at));
            return cursor;
        } finally {
            verifiedCaptures.remove(upstream);
            pairedCursorResult = savedPairResult;
            adjacentHead = savedHead;
            owner = savedOwner;
        }
    }

    private Function emptyAdjacentGetter(Kind payload) {
        var term = emptyPaired.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var result = new ThisExpr(EMPTY_SEQUENCE, loc(term));
        return new Function(adjacentSlot(payload), references.get(originalIterable), List.of(),
                List.of(collectReturn(result, term)), loc(emptyPaired), BodyKind.IMPLEMENTED, bind(emptyPaired.getDeclarationModel()));
    }

    private Expr sliceField(Parameter capture, Node site) {
        return new FieldRead(capture.type(), capture.binding(), loc(site));
    }
    private Statement collectStore(String binding, Expr value, Node site) {
        return stmt("store", binding, null, value, List.of(), List.of(), site);
    }
    private void addSequenceObjects(List<ObjectType> objects) {
        var saved = current;
        var savedUnit = unit;
        try {
            var declaration = sequences.sequential();
            var listDefaults = sequenceMembers(sequences.list());
            listDefaults.addAll(sequenceMembers(declaration));
            current = declaration.unit();
            unit = current.compilationUnit().getUnit();
            var at = loc(declaration.syntax());
            listDefaults.add(new Function(memberBinding(sequenceSlot), SEQUENTIAL, List.of(sequenceParameter()), List.of(), at, BodyKind.ABSTRACT, bind(sequenceSlot)));
            if (sequenceLeading)
                listDefaults.add(new Function(SEQUENCE_WITH_LEADING, FIXED_TUPLE, LEADING_PARAMETERS, List.of(),
                        at, BodyKind.ABSTRACT, SEQUENCE_WITH_LEADING));
            var navigation = sequences.viewNavigation();
            if (sequenceReversal) {
                var reversed = sequences.reversal().slot();
                listDefaults.add(new Function(memberBinding(reversed), SEQUENTIAL, List.of(), List.of(),
                        at, BodyKind.ABSTRACT, bind(reversed)));
            }
            if (subsequenceViews)
                for (var tail : List.of(sequences.tails().rest(), sequences.tails().exceptLast()))
                    listDefaults.add(new Function(memberBinding(tail), SEQUENTIAL, List.of(), List.of(),
                            at, BodyKind.ABSTRACT, bind(tail)));
            var lastIndex = sequences.lastIndex().root();
            if (members.contains(lastIndex))
                listDefaults.add(new Function(memberBinding(lastIndex), optionalPrimitive(Kind.INTEGER), List.of(), List.of(),
                        at, BodyKind.ABSTRACT, bind(lastIndex)));
            for (var slice : sequences.slices()) {
                if (!members.contains(slice.root())) continue;
                if (!isolatedSequenceSpan() || slice != sequences.span()) listDefaults.add(abstractSequenceBounds(slice.root(), at));
            }
            for (var sublist : navigation.sublists())
                if (members.contains(sublist.root())) listDefaults.add(abstractSequenceBounds(sublist.root(), at));
            var sort = sequences.sort().root();
            if (members.contains(sort))
                listDefaults.add(new Function(memberBinding(sort), SEQUENTIAL, List.of(new Parameter(sortCallback(declaration.syntax()), "$comparing")),
                        List.of(), at, BodyKind.ABSTRACT, bind(sort)));
            objects.add(sequenceInterface(SEQUENTIAL, List.of(references.get(originalIterable)), listDefaults, at));
            if (!viewArrayCopies.isEmpty())
                objects.add(sequenceInterface(VIEW_LIST_INPUT, List.of(SEQUENTIAL), List.of(), at));
            if (isolatedSequenceSpan())
                objects.add(sequenceInterface(SPANNING_SEQUENCE, List.of(SEQUENTIAL),
                        List.of(abstractSequenceBounds(sequences.span().root(), at)), at));
            var split = sequences.split().root();
            boolean splitting = members.contains(split);
            if (splitting)
                objects.add(sequenceInterface(SPLIT_SEQUENCE, List.of(SEQUENTIAL),
                        sequenceMembers(sequences.sequence(), slot -> slot == split), loc(sequences.split().sequence())));
            if (hasCommonNonemptySequence()) {
                // The registered Sequence defaults exclude its generic span.
                // View spans dispatch to older owners until reaching ArraySequence.
                var defaults = sequenceMembers(sequences.sequence(), slot -> slot != sequences.span().root() && slot != split);
                defaults.add(new Function(SEQUENCE_ADMITS_NULL, Kind.BOOLEAN, List.of(), List.of(), at, BodyKind.ABSTRACT, SEQUENCE_ADMITS_NULL));
                if (sequenceLeading) defaults.add(sequenceLeading(sequences.sequence(), sequences.leading().sequence(), true));
                if (sequenceTuple) defaults.add(sequenceTuple(sequences.sequence(), sequences.tupleConversion().sequence(), null));
                objects.add(sequenceInterface(NONEMPTY_SEQUENCE, List.of(SEQUENTIAL), defaults, at));
            }

            var iter = sequenceMembers(sequences.emptyIterator());
            objects.add(new ObjectType(EMPTY_ITERATOR,false,false,null,List.of(references.get(originalIterator)),null,List.of(),List.of(),
                    List.of(),iter,StreamAbsence.NONE,loc(sequences.emptyIterator().syntax()),SingletonHolder.INSTANCE));

            if (!sequenceJoins.isEmpty()) addJoinedSequence(objects);

            var empty = sequenceMembers(sequences.empty());
            var savedEmptyUnit = unit;
            var savedEmptySource = current;
            current = sequences.empty().unit();
            unit = current.compilationUnit().getUnit();
            for (var payload : adjacentPayloads) empty.add(emptyAdjacentGetter(payload));
            if (emptyIndexed) empty.add(emptyIndexedGetter(emptyIndexedSlot(), SEQUENTIAL));
            for (var application : indexedApplications)
                if (application.absence() == StreamAbsence.MAY_BE_EMPTY)
                    empty.add(emptyIndexedGetter(indexedSlot(application), references.get(originalIterable)));
            current = savedEmptySource;
            unit = savedEmptyUnit;
            if (sequenceLeading) empty.add(sequenceLeading(sequences.empty(), sequences.leading().empty(), false));
            for (var join : sequenceJoins) empty.add(emptySequenceJoin(join));
            var emptyInterfaces = new ArrayList<>(spanning(integerRangeOrEmpty ? List.of(SEQUENTIAL, RANGE_OR_EMPTY) : List.of(SEQUENTIAL)));
            if (splitting) emptyInterfaces.add(SPLIT_SEQUENCE);
            for (var join : sequenceJoins) emptyInterfaces.add(joinCapability(join));
            if (!viewArrayCopies.isEmpty()) emptyInterfaces.add(VIEW_LIST_INPUT);
            objects.add(new ObjectType(EMPTY_SEQUENCE,false,false,null,emptyInterfaces,
                    null,List.of(),List.of(),
                    List.of(),empty,StreamAbsence.NONE,loc(sequences.emptyObject().syntax()),SingletonHolder.INSTANCE));

            var nativeSequence = sequences.arraySequence();
            current = nativeSequence.unit();
            unit = current.compilationUnit().getUnit();
            var backing = sequences.backing();
            var field = stored(backing.getDeclarationModel(), ARRAY, false, backing);
            var arrayMembers = sequenceMembers(nativeSequence);
            if (!hasCommonNonemptySequence())
                arrayMembers.addAll(sequenceMembers(sequences.sequence(), slot -> !sequenceSliceSlot(slot)));
            current = nativeSequence.unit();
            unit = current.compilationUnit().getUnit();
            owner = nativeSequence.declaration();
            var initialize = stmt("store",field.field(),null,new LocalRead(ARRAY,"$array",loc(backing)),List.of(),List.of(),backing);
            if (hasCommonNonemptySequence())
                arrayMembers.add(sequenceNullabilityGetter(new MemberCall(Kind.BOOLEAN, new FieldRead(ARRAY, field.field(), loc(backing)),
                        ArrayOwner.ADMITS_NULL, List.of(), loc(backing)), backing));
            if (sequenceTuple)
                arrayMembers.add(sequenceTuple(nativeSequence, sequences.tupleConversion().arraySequence(), field.field()));
            var arrayInterfaces = new ArrayList<>(spanning(List.of(!sequenceJoins.isEmpty() ? JOINABLE_NONEMPTY
                    : hasCommonNonemptySequence() ? NONEMPTY_SEQUENCE : SEQUENTIAL)));
            if (splitting) arrayInterfaces.add(SPLIT_SEQUENCE);
            objects.add(new ObjectType(ARRAY_SEQUENCE,false,false,null,arrayInterfaces,null,List.of(field),
                    List.of(new Parameter(ARRAY,"$array")),List.of(initialize, statement(sequences.nonemptyAssertion())),arrayMembers,
                    StreamAbsence.NONEMPTY,loc(nativeSequence.syntax())));
            if (subsequenceViews) objects.add(subsequenceObject());
            if (sequenceReversal) addReverseObjects(objects);
        } finally {
            current = saved;
            unit = savedUnit;
            owner = null;
            formalOwner = false;
        }
    }
    private void addJoinedSequence(List<ObjectType> objects) {
        current = sequences.sequence().unit();
        unit = current.compilationUnit().getUnit();
        var joins = sequences.joins();
        var at = loc(joins.joined());
        var capabilities = new ArrayList<>(List.of(NONEMPTY_SEQUENCE));
        var defaults = new ArrayList<Function>();
        for (var join : sequenceJoins) {
            var capability = joinCapability(join);
            var name = bind(join.root());
            var slot = new Function(name, SEQUENTIAL, joinParameters(join, join.root()), List.of(), at, BodyKind.ABSTRACT, name);
            objects.add(sequenceInterface(capability, List.of(SEQUENTIAL), List.of(slot), at));
            capabilities.add(capability);
            defaults.add(sequenceJoin(join));
        }
        objects.add(sequenceInterface(JOINABLE_NONEMPTY, capabilities, defaults, at));

        var left = new Parameter(NONEMPTY_SEQUENCE, bind(joins.firstCapture()));
        var right = new Parameter(NONEMPTY_SEQUENCE, bind(joins.secondCapture()));
        var methods = new ArrayList<Function>();
        if (selectedIterableRead("size")) {
            var syntax = joins.size();
            var sum = (Tree.SumOp) syntax.getSpecifierExpression().getExpression().getTerm();
            var leftSize = joinedRead(Kind.INTEGER, left, "size", sum.getLeftTerm());
            var rightSize = joinedRead(Kind.INTEGER, right, "size", sum.getRightTerm());
            methods.add(joinedReadBody("size", syntax, new BinaryExpr(Kind.INTEGER, BinaryOperator.ADD, leftSize, rightSize, loc(sum))));
        }
        if (selectedIterableRead("first"))
            methods.add(joinedReadBody("first", joins.first(), joinedRead(OPEN_STREAM_OPTIONAL, left, "first", joins.first())));
        if (selectedIterableRead("last"))
            methods.add(joinedReadBody("last", joins.last(), joinedRead(OPEN_STREAM_OPTIONAL, right, "last", joins.last())));
        if (selectedIterableRead("getFromFirst")) methods.add(joinedIndex(joins.index(), left, right));

        var iterator = joins.iterator();
        var construction = iterator.getSpecifierExpression().getExpression().getTerm();
        var cursor = new ConstructExpr(references.get(originalIterator), CHAIN_CURSOR.binding(),
                List.of(sliceField(left, construction), sliceField(right, construction)), loc(construction));
        methods.add(joinedReadBody("iterator", iterator, cursor));
        var leftNull = new MemberCall(Kind.BOOLEAN, sliceField(left, joins.joined()), SEQUENCE_ADMITS_NULL, List.of(), at);
        var rightNull = new MemberCall(Kind.BOOLEAN, sliceField(right, joins.joined()), SEQUENCE_ADMITS_NULL, List.of(), at);
        methods.add(sequenceNullabilityGetter(new BinaryExpr(Kind.BOOLEAN, BinaryOperator.OR, leftNull, rightNull, at), joins.joined()));
        var joinedInterfaces = new ArrayList<>(List.of(JOINABLE_NONEMPTY));
        if (hasJoinedSlices()) {
            var split = sequences.split().root();
            var inherited = sequenceMembers(sequences.sequence(), slot -> slot != split && joinedSliceSlots.contains(slot));
            objects.add(sequenceInterface(JOINED_SPAN_DEFAULT, List.of(SPANNING_SEQUENCE, NONEMPTY_SEQUENCE), inherited,
                    loc(sequences.spanBody().method())));
            joinedInterfaces.add(JOINED_SPAN_DEFAULT);
            if (joinedSliceSlots.contains(split)) joinedInterfaces.add(SPLIT_SEQUENCE);
            verifiedCaptures.put(joins.firstCapture(), new Parameter(SEQUENTIAL, left.binding()));
            verifiedCaptures.put(joins.secondCapture(), new Parameter(SEQUENTIAL, right.binding()));
            try {
                methods.addAll(sequenceMembers(joins.sliceOwner(), joinedSliceSlots::contains));
            } finally {
                verifiedCaptures.remove(joins.firstCapture());
                verifiedCaptures.remove(joins.secondCapture());
            }
        }
        objects.add(new ObjectType(JOINED_SEQUENCE, false, false, null, joinedInterfaces, null,
                List.of(collectField(left, at), collectField(right, at)), List.of(left, right),
                List.of(collectCapture(left, joins.joined()), collectCapture(right, joins.joined())),
                methods, StreamAbsence.NONEMPTY, at));
    }

    private Parameter joinParameter(org.eclipse.ceylon.model.typechecker.model.Function method) {
        return new Parameter(SEQUENTIAL, bind(method.getFirstParameterList().getParameters().getFirst().getModel()));
    }

    private boolean isAppend(VerifiedSequenceJoins.Slot join) {
        return join == sequences.joins().append();
    }

    private boolean tupleAppendEnabled() {
        return fixedTuples && sequences != null && sequenceJoins.contains(sequences.joins().append());
    }

    private Reference joinCapability(VerifiedSequenceJoins.Slot join) {
        return isAppend(join) ? APPENDABLE_SEQUENCE : PREPENDABLE_SEQUENCE;
    }

    private List<Parameter> joinParameters(VerifiedSequenceJoins.Slot join, org.eclipse.ceylon.model.typechecker.model.Function method) {
        var input = joinParameter(method);
        return isAppend(join) ? List.of(input, new Parameter(Kind.BOOLEAN, SEQUENCE_NULLABILITY)) : List.of(input);
    }

    private Function sequenceJoin(VerifiedSequenceJoins.Slot join) {
        var method = join.sequence().getDeclarationModel();
        var parameters = joinParameters(join, method);
        var input = parameters.getFirst();
        var condition = loc(join.condition());
        var argument = new LocalRead(SEQUENTIAL, input.binding(), condition);
        var nonempty = new CaseTest(argument, NONEMPTY_SEQUENCE, false, condition);
        var at = loc(join.construct());
        var receiver = new ThisExpr(NONEMPTY_SEQUENCE, at);
        var narrowed = new CastExpr(NONEMPTY_SEQUENCE, argument, at);
        List<Expr> arguments = isAppend(join) ? List.of(receiver, narrowed) : List.of(narrowed, receiver);
        var construct = new ConstructExpr(SEQUENTIAL, JOINED_SEQUENCE.binding(), arguments, at);
        var branch = stmt("if", null, null, nonempty, List.of(collectReturn(construct, join.construct())),
                List.of(collectReturn(new ThisExpr(SEQUENTIAL, loc(join.unchanged())), join.unchanged())), join.condition());
        return new Function(bind(join.root()), SEQUENTIAL, parameters, List.of(branch), loc(join.sequence()),
                BodyKind.OVERRIDABLE, bind(method));
    }

    private Function emptySequenceJoin(VerifiedSequenceJoins.Slot join) {
        var method = join.empty();
        var parameters = joinParameters(join, method.getDeclarationModel());
        var parameter = parameters.getFirst();
        var returned = method.getSpecifierExpression().getExpression().getTerm();
        return new Function(bind(join.root()), SEQUENTIAL, parameters,
                List.of(collectReturn(new LocalRead(SEQUENTIAL, parameter.binding(), loc(returned)), returned)),
                loc(method), BodyKind.IMPLEMENTED, bind(method.getDeclarationModel()));
    }

    private boolean selectedIterableRead(String name) {
        return members.contains(originalIterable.getDirectMember(name, null, false));
    }

    private Expr joinedRead(Kind kind, Parameter capture, String slot, Node node) {
        return new MemberCall(kind, sliceField(capture, node), sequenceReadBinding(slot), List.of(), loc(node));
    }

    private Function joinedReadBody(String slot, Tree.SpecifierStatement syntax, Expr result) {
        return new Function(sequenceReadBinding(slot), result.type(), List.of(), List.of(collectReturn(result, syntax)),
                loc(syntax), BodyKind.IMPLEMENTED, bind(syntax.getDeclaration()));
    }

    private Function joinedIndex(VerifiedSequenceJoins.Indexed indexed, Parameter left, Parameter right) {
        var parameter = new Parameter(Kind.INTEGER, bind(indexed.parameter()));
        var cutover = bind(indexed.cutover().getDeclarationModel());
        var sized = joinedRead(Kind.INTEGER, left, "size", indexed.cutover());
        var save = stmt("local", cutover, Kind.INTEGER, sized, List.of(), List.of(), indexed.cutover());
        var index = new LocalRead(Kind.INTEGER, parameter.binding(), loc(indexed.compare()));
        var cut = new LocalRead(Kind.INTEGER, cutover, loc(indexed.compare()));
        var compare = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.LESS, index, cut, loc(indexed.compare()));
        var offset = new BinaryExpr(Kind.INTEGER, BinaryOperator.SUBTRACT, index, cut, loc(indexed.offset()));
        var slot = sequenceReadBinding("getFromFirst");
        var before = new MemberCall(OPEN_STREAM_OPTIONAL, sliceField(left, indexed.left()), slot, List.of(index), loc(indexed.left()));
        var after = new MemberCall(OPEN_STREAM_OPTIONAL, sliceField(right, indexed.right()), slot, List.of(offset), loc(indexed.right()));
        var result = new SelectExpr(OPEN_STREAM_OPTIONAL, compare, before, after, loc(indexed.body()));
        return new Function(slot, result.type(), List.of(parameter), List.of(save, collectReturn(result, indexed.body())),
                loc(indexed.body()), BodyKind.IMPLEMENTED, bind(indexed.body().getDeclaration()));
    }

    private Function sequenceTuple(VerifiedSequences.Owner owner, Tree.Term conversion, String backing) {
        var previous = current;
        current = owner.unit();
        try {
            var at = loc(conversion);
            Expr array;
            if (backing == null) {
                var self = new ThisExpr(NONEMPTY_SEQUENCE, at);
                var admitsNull = new MemberCall(Kind.BOOLEAN, self, SEQUENCE_ADMITS_NULL, List.of(), at);
                array = new ConstructExpr(ARRAY, ARRAY.binding(), List.of(self, admitsNull), at);
            } else {
                array = new FieldRead(ARRAY, backing, at);
            }
            var tuple = new MemberCall(FIXED_TUPLE, array, ArrayOwner.TO_TUPLE, List.of(), at);
            return new Function(SEQUENCE_TUPLE, SEQUENTIAL, List.of(),
                    List.of(stmt("return", null, null, tuple, List.of(), List.of(), conversion)),
                    at, BodyKind.IMPLEMENTED, SEQUENCE_TUPLE);
        } finally {
            current = previous;
        }
    }
    private Function sequenceLeading(VerifiedSequences.Owner owner, Tree.MethodDeclaration method, boolean spread) {
        var previous = current;
        current = owner.unit();
        try {
            var literal = method.getSpecifierExpression().getExpression().getTerm();
            var at = loc(literal);
            var head = LEADING_PARAMETERS.getFirst();
            var nullability = LEADING_PARAMETERS.getLast();
            var packed = new TupleExpr(List.of(new LocalRead(head.type(), head.binding(), at)),
                    List.of(new LocalRead(nullability.type(), nullability.binding(), at)),
                    spread ? new ThisExpr(NONEMPTY_SEQUENCE, at) : null, at);
            return new Function(SEQUENCE_WITH_LEADING, FIXED_TUPLE, LEADING_PARAMETERS,
                    List.of(stmt("return", null, null, packed, List.of(), List.of(), literal)),
                    loc(method), BodyKind.IMPLEMENTED, SEQUENCE_WITH_LEADING);
        } finally {
            current = previous;
        }
    }
    private ObjectType sequenceInterface(Reference type, List<Reference> parents, List<Function> methods, Location at) {
        return new ObjectType(type, true, false, null, parents, null, List.of(), List.of(), List.of(), methods, StreamAbsence.NONE, at);
    }
    private Function abstractSequenceBounds(org.eclipse.ceylon.model.typechecker.model.Function slot, Location at) {
        var parameters = slot.getFirstParameterList().getParameters().stream()
                .map(parameter -> new Parameter(Kind.INTEGER, "$" + parameter.getName())).toList();
        return new Function(memberBinding(slot), SEQUENTIAL, parameters, List.of(), at, BodyKind.ABSTRACT, bind(slot));
    }
    private void lowerIntegerClamps(List<Function> functions) {
        var integer = sequences.viewNavigation().integerClamps();
        current = integer.unit();
        unit = current.compilationUnit().getUnit();
        for (var body : integer.bodies()) {
            var method = (Tree.MethodDeclaration) body;
            streamMetadata.add(method);
            functions.add(function(method));
        }
    }
    private ObjectType subsequenceObject() {
        var tails = sequences.tails();
        var view = tails.subsequence();
        current = view.unit();
        unit = current.compilationUnit().getUnit();
        owner = view.declaration();
        var site = (Tree.ClassDefinition) view.syntax();
        var at = loc(site);
        var fields = new ArrayList<State>();
        var parameters = new ArrayList<Parameter>();
        var initializer = new ArrayList<Statement>();
        for (var capture : List.of(subsequenceOuter, subsequenceNullability)) {
            fields.add(collectField(capture, at));
            parameters.add(capture);
            initializer.add(collectCapture(capture, site));
        }
        for (var parameter : site.getParameterList().getParameters()) {
            var model = parameter.getParameterModel().getModel();
            var field = stored(model, Kind.INTEGER, false, parameter);
            fields.add(field);
            var input = new Parameter(Kind.INTEGER, bind(model));
            parameters.add(input);
            initializer.add(collectStore(field.field(), new LocalRead(input.type(), input.binding(), loc(parameter)), parameter));
        }
        var bounds = tails.bounds().getConditionList().getConditions();
        var texts = List.of("from>=0", "to>=0", "from<=to");
        for (int i = 0; i < bounds.size(); i++) {
            var condition = (Tree.BooleanCondition) bounds.get(i);
            var checked = condition.getExpression();
            var failed = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, expr(checked), loc(condition));
            initializer.add(sequenceAssertion(failed, texts.get(i), condition));
        }
        var implementations = sequenceMembers(view);
        implementations.add(sequenceNullabilityGetter(sliceField(subsequenceNullability, site), site));
        return new ObjectType(SUBSEQUENCE, false, false, null, sequenceViewInterfaces(), null,
                fields, parameters, initializer, implementations, StreamAbsence.NONEMPTY, at);
    }
    private List<Reference> sequenceViewInterfaces() {
        return spanning(viewArrayCopies.isEmpty() ? List.of(NONEMPTY_SEQUENCE) : List.of(NONEMPTY_SEQUENCE, VIEW_LIST_INPUT));
    }

    private Expr constructSubsequence(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        Expr outer;
        if (insideSubsequenceBody() && member instanceof Tree.QualifiedTypeExpression qualified) {
            outer = expr(qualified.getPrimary());
        } else if (owner == sequences.sequence().declaration() && member instanceof Tree.BaseTypeExpression) {
            outer = self(call);
        } else {
            reject(call, "Unrecognized original Subsequence construction");
            throw new AssertionError();
        }
        var nullability = new MemberCall(Kind.BOOLEAN, new CastExpr(NONEMPTY_SEQUENCE, outer, loc(call)),
                SEQUENCE_ADMITS_NULL, List.of(), loc(call));
        var bounds = sequences.viewNavigation().namedBounds().containsKey(call) ? sequenceNamedBounds(call) : arguments(call);
        return new ConstructExpr(SEQUENTIAL, SUBSEQUENCE.binding(), prepend(outer, prepend(nullability, bounds)), loc(call));
    }
    private Function sequenceNullabilityGetter(Expr value, Node site) {
        return new Function(SEQUENCE_ADMITS_NULL, Kind.BOOLEAN, List.of(), List.of(collectReturn(value, site)),
                loc(site), BodyKind.IMPLEMENTED, SEQUENCE_ADMITS_NULL);
    }

    private void addReverseObjects(List<ObjectType> objects) {
        var reversal = sequences.reversal();
        var view = reversal.reverse();
        var site = view.syntax();
        var implementations = sequenceMembers(view, slot -> slot != originalIterable.getDirectMember("iterator", null, false));
        implementations.add(sequenceNullabilityGetter(new MemberCall(Kind.BOOLEAN, new CastExpr(NONEMPTY_SEQUENCE, sliceField(reverseOuter, site), loc(site)),
                SEQUENCE_ADMITS_NULL, List.of(), loc(site)), site));
        var iterator = reversal.iterator();
        var cursor = reversal.cursor();
        var cursorType = new Reference("$reverseCursor");
        var capturedOwner = reversal.cursorOwner();
        var capture = new Parameter(SEQUENTIAL, bind(capturedOwner.getDeclarationModel()));
        var initialIndex = reversal.cursorIndex();
        var start = expr(initialIndex.getSpecifierOrInitializerExpression().getExpression());
        var initial = new Parameter(Kind.INTEGER, "$start");
        var iteratorType = references.get(originalIterator);
        var construct = new ConstructExpr(iteratorType, cursorType.binding(),
                List.of(expr(capturedOwner.getSpecifierExpression().getExpression()), start), loc(cursor));
        implementations.add(new Function(memberBinding(iterator.getDeclaration()), iteratorType, List.of(),
                List.of(collectReturn(construct, cursor)), loc(iterator), BodyKind.IMPLEMENTED, bind(iterator.getDeclaration())));
        var at = loc(site);
        objects.add(new ObjectType(REVERSE, false, false, null, sequenceViewInterfaces(), null,
                List.of(collectField(reverseOuter, at)), List.of(reverseOuter), List.of(collectCapture(reverseOuter, site)),
                implementations, StreamAbsence.NONEMPTY, at));

        owner = cursor.getAnonymousClass();
        references.put(owner, cursorType);
        verifiedCaptures.put(capturedOwner.getDeclarationModel(), capture);
        try {
            var counter = stored(initialIndex.getDeclarationModel(), Kind.INTEGER, true, initialIndex);
            var next = reversal.next();
            registerVerifiedRefinement(next.getDeclaration());
            var choice = reversal.nextChoice();
            var cutoff = (Tree.ThenOp) choice.getLeftTerm();
            var test = expr(cutoff.getLeftTerm());
            var result = scalar(((org.eclipse.ceylon.model.typechecker.model.Function) next.getDeclaration()).getType(), next);
            var pull = boundary(expr(choice.getRightTerm()), result, choice);
            var stop = boundary(expr(cutoff.getRightTerm()), result, cutoff.getRightTerm());
            var value = new SelectExpr(result, test, stop, pull, loc(choice));
            var advance = new Function(memberBinding(next.getDeclaration()), result, List.of(),
                    List.of(collectReturn(value, next)), loc(next), BodyKind.IMPLEMENTED, bind(next.getDeclaration()));
            objects.add(new ObjectType(cursorType, false, false, null, List.of(iteratorType), null,
                    List.of(collectField(capture, loc(cursor)), counter), List.of(capture, initial),
                    List.of(collectCapture(capture, cursor), collectStore(counter.field(),
                            new LocalRead(initial.type(), initial.binding(), loc(initialIndex)), initialIndex)),
                    List.of(advance), StreamAbsence.NONE, loc(cursor)));
        } finally {
            verifiedCaptures.remove(capturedOwner.getDeclarationModel());
            owner = view.declaration();
        }
    }

    private List<Function> sequenceMembers(VerifiedSequences.Owner candidate) {
        return sequenceMembers(candidate, slot -> true);
    }
    private List<Function> sequenceMembers(VerifiedSequences.Owner candidate, java.util.function.Predicate<Declaration> select) {
        current = candidate.unit();
        unit = current.compilationUnit().getUnit();
        owner = candidate.declaration();
        formalOwner = candidate == sequences.list() || candidate == sequences.sequential();
        var functions = new ArrayList<Function>();
        for (var body : candidate.bodies()) {
            if (!selectedSequenceBodies.contains(body)) continue;
            if (!select.test(sequenceSlots.get(VerifiedSequences.declaration(body)))) continue;
            try {
                var collect = sequences.collectRefinements();
                if (body == collect.sequence().method() || body == collect.arraySequence() || body == collect.empty()) {
                    if (body != collect.sequence().method() || hasCommonNonemptySequence()) functions.add(sequenceCollect(body));
                    continue;
                }
                var sort = sequences.sort().sequence();
                if (body == sort.method()) {
                    if (hasCommonNonemptySequence()) functions.add(sequenceSort(sort));
                    continue;
                }
                if (VerifiedSequences.declaration(body) == emptyChain) {
                    functions.add(emptyChain((Tree.MethodDeclaration) body));
                    continue;
                }
                switch (body) {
                    case Tree.AnyMethod method -> functions.add(function(method));
                    case Tree.AttributeGetterDefinition getter -> functions.add(blockGetter(getter));
                    case Tree.AttributeDeclaration attribute -> functions.add(computedGetter(attribute.getDeclarationModel(),
                            attribute.getSpecifierOrInitializerExpression(), attribute, scalar(attribute.getDeclarationModel().getType(),attribute)));
                    case Tree.SpecifierStatement specifier -> functions.add(sequenceShortcut(specifier));
                    default -> reject(body, "Unknown verified sequence member");
                }
            } catch (Rejected ignored) { /* Keep checking the remaining verified bodies. */ }
            finally { loops.clear(); }
        }
        return functions;
    }
    private Function sequenceSort(VerifiedSequences.SequenceSort sort) {
        var method = sort.method().getDeclarationModel();
        var callback = new Parameter(sortCallback(sort.method()), bind(method.getFirstParameterList().getParameters().getFirst().getModel()));
        var snapshot = sort.constructor();
        var instance = new ThisExpr(NONEMPTY_SEQUENCE, loc(snapshot));
        var admitsNull = new MemberCall(Kind.BOOLEAN, instance, SEQUENCE_ADMITS_NULL, List.of(), loc(snapshot));
        var array = new ConstructExpr(ARRAY, ARRAY.binding(), List.of(instance, admitsNull), loc(snapshot));
        var copy = bind(sort.copy().getDeclarationModel());
        var sortInPlace = sort.sortInPlace();
        var sortCall = new MemberCall(Kind.VOID, new LocalRead(ARRAY, copy, loc(sortInPlace)), ArrayOwner.SORT_IN_PLACE,
                List.of(new LocalRead(callback.type(), callback.binding(), loc(sortInPlace))), loc(sortInPlace));
        var result = sort.result();
        var wrap = new ConstructExpr(SEQUENTIAL, ARRAY_SEQUENCE.binding(),
                List.of(new LocalRead(ARRAY, copy, loc(result))), loc(result.getExpression().getTerm()));
        return new Function(memberBinding(method), SEQUENTIAL, List.of(callback),
                List.of(stmt("local", copy, ARRAY, array, List.of(), List.of(), sort.copy()),
                        stmt("eval", null, null, sortCall, List.of(), List.of(), sortInPlace),
                        collectReturn(wrap, result)), loc(sort.method()), BodyKind.IMPLEMENTED, bind(method));
    }
    private Function sequenceCollect(Tree.Statement body) {
        var collect = sequences.collectRefinements();
        var method = (Tree.AnyMethod) body;
        var declaration = method.getDeclarationModel();
        var callbackModel = declaration.getFirstParameterList().getParameters().getFirst().getModel();
        var parameters = List.of(new Parameter(collectCallback(body), bind(callbackModel)), sequenceParameter());
        List<Statement> statements;
        if (body == collect.empty()) {
            var self = collect.empty().getSpecifierExpression().getExpression().getTerm();
            statements = List.of(collectReturn(expr(self), self));
        } else if (body == collect.sequence().method()) {
            var original = collect.sequence();
            var list = new Parameter(SEQUENCE_PROJECTED_LIST, bind(original.projection().object().getDeclarationModel()));
            statements = materializeProjection(original.projection(), new ThisExpr(NONEMPTY_SEQUENCE, loc(original.projection().object())),
                    parameters.getFirst(), parameters.getLast(), list, original.array(), original.result());
        } else {
            var delegate = collect.delegate();
            var callback = new LocalRead(collectCallback, bind(callbackModel), loc(delegate));
            var backing = new FieldRead(ARRAY, storage.get(sequences.backing().getDeclarationModel()), loc(delegate));
            var resultNull = new LocalRead(Kind.BOOLEAN, SEQUENCE_NULLABILITY, loc(delegate));
            var value = lowerArrayCollect(backing, callback, resultNull, delegate);
            var assertion = collect.nonempty();
            var result = new LocalRead(SEQUENTIAL, bind(collect.result().getDeclarationModel()), loc(collect.result()));
            var saved = stmt("local", result.binding(), SEQUENTIAL, value, List.of(), List.of(), collect.result());
            var check = sequenceAssertion(new CaseTest(result, ARRAY_SEQUENCE, true, loc(assertion)),
                    "nonempty sequence = array.collect(collecting)", assertion);
            statements = List.of(saved, check, collectReturn(result, collect.arraySequence().getBlock().getStatements().getLast()));
        }
        return new Function(bind(collectRoot), SEQUENTIAL, parameters, statements, loc(body), BodyKind.IMPLEMENTED, bind(declaration));
    }
    private Function sequenceShortcut(Tree.SpecifierStatement spec) {
        var declaration = spec.getDeclaration();
        var expression = spec.getSpecifierExpression();
        if (declaration instanceof Value value)
            return computedGetter(value, expression, spec, scalar(value.getType(), spec));
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) declaration;
        var parameters = new ArrayList<Parameter>();
        var rootMethod = (org.eclipse.ceylon.model.typechecker.model.Function) root(method);
        var declared = method.getFirstParameterList().getParameters();
        var physical = rootMethod.getFirstParameterList().getParameters();
        for (int i = 0; i < declared.size(); i++) {
            var argument = declared.get(i).getModel();
            var kind = parameterKind(physical.get(i), spec);
            bindingKinds.put(argument, kind);
            parameters.add(new Parameter(kind,bind(argument)));
        }
        var result = method.isDeclaredVoid() ? Kind.VOID : scalar(method.getType(), spec);
        var term = expression.getExpression().getTerm();
        var value = result == Kind.VOID ? call((Tree.InvocationExpression) term,true) : expr(term);
        if (result != Kind.VOID) consume(value,result,spec);
        return new Function(memberBinding(method),resultCarrier(method,result,spec),parameters,
                List.of(stmt(result == Kind.VOID ? "eval" : "return",null,result,
                        convertMemberResult(value,result,method,spec),List.of(),List.of(),term)),
                loc(spec),BodyKind.IMPLEMENTED,bind(method));
    }
    private boolean privateTupleSignature(Type type) {
        return !(linkedEntryTuple && EntryTupleMetamodelProduct.pair(type, unit))
                && fixedTupleTransportType(type, unit) && (!usesLinkedEmptySlots() || !sourceLibrary || linkedTupleType(type) == null);
    }

    private Function function(Tree.AnyMethod m) {
        annotations(m, owner == null ? Set.of("shared") : formalOwner ? Set.of("shared", "formal", "default", "actual")
                : abstractSourceClass(owner) && m.getDeclarationModel().isFormal() ? Set.of("shared", "formal")
                : concreteNongenericSourceClass(owner) ? Set.of("shared", "default", "actual") : Set.of("shared", "actual"));
        boolean inferredReverseIndex = insideReverseBody() && m == sequences.reversal().outerIndex();
        var paired = pairedStreams.get(m.getDeclarationModel());
        boolean verifiedZip = paired != null && paired.zip() != null;
        var reified = floatAbsence == null ? null : floatAbsence.function(m.getDeclarationModel());
        if (m.getTypeConstraintList() != null && reified == null && !ordering(m.getDeclarationModel()) && !projected(m.getDeclarationModel())
                && !numericFunction(m.getDeclarationModel()) && !replacement(m.getDeclarationModel()) && !verifiedZip || m.getParameterLists().isEmpty()
                || owner != null && m.getParameterLists().size() != 1
                || m.getType() instanceof Tree.FunctionModifier && !inferredReverseIndex
                || owner != null && m.getTypeParameterList() != null && !genericMember(m.getDeclarationModel()))
            reject(m, "Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members");
        var model = required(m.getDeclarationModel());
        boolean entrySignature = hasEntryOwner(model.getType()) || model.getParameterLists().stream()
                .flatMap(list -> list.getParameters().stream()).anyMatch(p -> hasEntryOwner(p.getType()));
        if (entrySignature && (!model.isToplevel() || m.getParameterLists().size() != 1 || m.getTypeParameterList() != null))
            reject(m, "Entry signatures require direct typed top-level helpers");
        boolean tupleSignature = privateTupleSignature(model.getType()) || model.getParameterLists().stream()
                .flatMap(list -> list.getParameters().stream()).anyMatch(p -> privateTupleSignature(p.getType()));
        if (tupleSignature && !verifiedSequenceSplitPair(m)
                && (!model.isToplevel() || m.getParameterLists().size() != 1 || m.getTypeParameterList() != null))
            reject(m, "Fixed Tuple signatures require direct typed top-level helpers");
        if(owner!=null && !model.getTypeParameters().isEmpty())memberContract(model,m);
        if (!verifiedZip && reified == null) validateTypeParameters(model, m);
        if (model.isDeclaredVoid() && m.getParameterLists().size() > 1) reject(m, "Curried functions require non-void results");
        var saved=orderingVariable; boolean savedProjected=projectedOrdering;
        var savedAbsence = activeFloatAbsence;
        activeFloatAbsence = reified;
        var savedArithmetic=arithmeticVariable;
        var savedProjection=projectionVariable;
        boolean savedReplacement=replacingNullElements;
        replacingNullElements=replacement(model);
        projectionVariable=projectionResult(model)?model.getTypeParameters().getFirst():null;
        arithmeticVariable=numericFunction(model) ? model.getTypeParameters().getFirst() : null;
        projectedOrdering=projected(model);
        orderingVariable=projectedOrdering ? model.getTypeParameters().getLast() : ordering(model) ? model.getTypeParameters().getFirst() : null;
        boolean savedMapSignature = linkedMapSignature;
        boolean savedIdentitySignature = linkedIdentitySignature;
        linkedMapSignature = sourceLibrary && linkedInternalMap && LinkedMapRuntime.inSignature(model);
        linkedIdentitySignature = sourceLibrary && keyViews != null && LinkedKeyViews.optionalIdentityMethod(m);
        try { return functionStage(m, 0); } finally {
            orderingVariable=saved; projectedOrdering=savedProjected; arithmeticVariable=savedArithmetic; projectionVariable=savedProjection;
            replacingNullElements=savedReplacement;
            activeFloatAbsence=savedAbsence;
            linkedMapSignature = savedMapSignature;
            linkedIdentitySignature = savedIdentitySignature;
        }
    }
    private Kind memberResult(org.eclipse.ceylon.model.typechecker.model.Function method,Node site) {
        var floatView = namedFloatView(method, method.getType());
        if (floatView != null) return floatView;
        var slot=(org.eclipse.ceylon.model.typechecker.model.Function)root(method);
        if(method.isDeclaredVoid())return Kind.VOID;
        if (slot == sequenceSlot || sequenceListResultSlot(slot) || sequenceSortSlot(slot)) return SEQUENTIAL;
        // The checked projection result has one private carrier for all exact applications.
        // The raw slot still uses the declaration's Result and, on Iterable, owner Absent.
        if (projectionResult(slot) || replacement(slot)) return required(references.get(originalIterable));
        var declaration = ordinarySourceSlot(slot) ? method : slot;
        return scalar(declaration.getType(), site);
    }
    private Kind functionResult(org.eclipse.ceylon.model.typechecker.model.Function model, int list, Node n) {
        var floatView = namedFloatView(model, model.getType());
        if (floatView != null) return floatView;
        if (floatStreams != null && floatStreams.result(model) != null) return floatStreams.result(model);
        if (applicationIterable != null && applicationIterable.result(model)) return LinkedIterable.INTEGER;
        if (applicationIterable != null && applicationIterable.iterator(model))
            return linkedTupleType(model.getType());
        if (nonReturningFunctions.contains(model)) return NonReturning.INSTANCE;
        Kind result = model.isDeclaredVoid() ? Kind.VOID : scalar(model.getType(), n);
        if (list >= model.getParameterLists().size()) return result;
        Logical logical = closed(model.getType(), n);
        for (int i = model.getParameterLists().size() - 1; i >= list; i--) {
            var parameters = model.getParameterLists().get(i).getParameters();
            for (var p : parameters) if (p.isDefaulted() || p.isSequenced()) reject(n, "Curried lists require required parameters");
            result = signature(logical, parameters.stream().map(p -> closed(parameterType(p), n)).toList(), n);
            logical = new Logical(result, List.of());
        }
        return result;
    }
    private boolean open(Logical type) {
        return type.carrier() instanceof Variable || type.carrier() instanceof DefaultedElement || type.arguments().stream().anyMatch(this::open)
                || type.carrier() instanceof Callable c && (open(c.result()) || c.parameters().stream().anyMatch(this::open));
    }
    private Function functionStage(Tree.AnyMethod m, int list) {
        var model = required(m.getDeclarationModel());
        var slot = owner == null ? null : root(model);
        boolean paired = pairedStreams.containsKey(model);
        Kind result = functionResult(model, list + 1, m);
        functionResult = result;
        var parameters = new ArrayList<Parameter>();
        var recovery = new ArrayList<Statement>();
        for (var p : m.getParameterLists().get(list).getParameters()) {
            var pm = required(p.getParameterModel());
            boolean entryConstructor = entryConstructorParameter(pm);
            boolean entryMember = entryMemberParameter(pm);
            var nativeCallable = sourceLibrary && linkedCallable
                    ? sourceLibraryCallable(parameterType(pm)) : null;
            boolean runtimeCallable = nativeCallable != null
                    || applicationIterable != null && LinkedCallable.nativeSignature(applicationIterable.parameter(pm.getModel()));
            if (!(p instanceof Tree.ValueParameterDeclaration) && !(p instanceof Tree.FunctionalParameterDeclaration
                    && (runtimeCallable || entryConstructor || entryMember || paired || projected(model) && list==0 || streamDispatch(model) || genericMember(model) || voidParameter(p,model)
                        || sequenceCallbackSlot(sequenceSlots.get(model)))))
                reject(p, "Only required value parameters and admitted projection parameters are supported");
            if (pm.isDefaulted() && integerParser == null && !binarySet(model) && !ordinaryApplicationFunctions.contains(model)
                    || pm.isSequenced() && !(list == 0 && (comparing(model) || integerVariadicFunctions.containsKey(model))))
                reject(p, "Defaulted and sequenced parameters are unsupported");
            var td = p instanceof Tree.ValueParameterDeclaration v ? v.getTypedDeclaration() : ((Tree.FunctionalParameterDeclaration)p).getTypedDeclaration();
            annotations(td, false);
            if(p instanceof Tree.FunctionalParameterDeclaration functional) {
                var callback=(org.eclipse.ceylon.model.typechecker.model.Function)pm.getModel();
                int arity = callback.getFirstParameterList().getParameters().size();
                if(callback.isDeclaredVoid() && !paired && !streamDispatch(model) && !voidParameter(p,model) || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size()!=1
                        || (paired ? arity != model.getTypeParameters().size()
                            : entryConstructor || sequenceSortSlot(sequenceSlots.get(model)) || LinkedCallable.binary(nativeCallable) ? arity != 2
                            : genericMember(model) ? arity < 1 || arity > 2 : arity != 1)
                        || td.getType() instanceof Tree.FunctionModifier) reject(p,"Callback requires an explicit required signature");
                for (var nested : callback.getFirstParameterList().getParameters())
                    if(nested.isDefaulted() || nested.isSequenced() || nested.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function) reject(p,"Projection input requires an inline required value");
                functional.visit(new Visitor(){ @Override public void visit(Tree.Declaration d) {
                    if(d.getAnnotationList()!=null && !d.getAnnotationList().getAnnotations().isEmpty()) reject(d,"Projection parameter modifiers are unsupported");
                    super.visit(d);
                }});
            }
            if (td.getAnnotationList() != null && !td.getAnnotationList().getAnnotations().isEmpty())
                reject(p, "Parameter modifiers are unsupported");
            var physicalSequenceParameter = selectedSequenceBody()
                    && (streamDispatch(model) || sequenceCallbackSlot(sequenceSlots.get(model))) && root(model) != model
                    ? ((org.eclipse.ceylon.model.typechecker.model.Function)root(model)).getFirstParameterList().getParameters().get(parameters.size()) : null;
            var kind = parameterKind(physicalSequenceParameter == null ? pm : physicalSequenceParameter, p);
            if (pm.isDefaulted() && ordinaryApplicationFunctions.contains(model))
                defaultExpressions.add(lowerDefault(p, td, kind, parameters));
            bindingKinds.put(pm.getModel(), kind);
            if (entryConstructor) entryConstructorParameters.add(pm.getModel());
            if (entryMember) entryMemberParameters.add(pm.getModel());
            if (!sourceLibrary && slot != null && slot != model && ordinarySourceSlot(slot)
                    && sourceReferenceCarrier(kind) && memberParameterKind(model, parameters.size(), p) == Kind.ERASED) {
                // The checked refinement fixes an owner parameter to this source reference.
                // Keep one erased dispatch entry and recover its input before the actual body.
                var input = bind(pm.getModel()) + "$input";
                parameters.add(new Parameter(Kind.ERASED, input));
                var value = boundary(new LocalRead(Kind.ERASED, input, loc(p)), kind, p);
                recovery.add(stmt("local", bind(pm.getModel()), kind, value, List.of(), List.of(), p));
            } else if(owner!=null && streamDispatch(model) && slot!=model) {
                var physical = memberParameterKind(model, parameters.size(), p);
                if(!physical.equals(kind)) {
                    var input=bind(pm.getModel())+"$input";parameters.add(new Parameter(physical,input));
                    recovery.add(stmt("local",bind(pm.getModel()),kind,boundary(new LocalRead(physical,input,loc(p)),kind,p,true),List.of(),List.of(),p));
                } else parameters.add(new Parameter(kind,bind(pm.getModel())));
            } else if (owner != null && protocolMember(root(model)) && linkedNumericSlot(root(model)) == null
                    && kind != Kind.ERASED) {
                String erased = bind(pm.getModel()) + "$input";
                if(numeric(kind) && ((org.eclipse.ceylon.model.typechecker.model.Function)root(model)).getFirstParameterList().getParameters().get(parameters.size()).getType().getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter)
                    nativeViews.computeIfAbsent(kind,k->Collections.newSetFromMap(new IdentityHashMap<>()));
                parameters.add(new Parameter(Kind.ERASED, erased));
                recovery.add(stmt("local", bind(pm.getModel()), kind,
                        (numeric(kind) && ((org.eclipse.ceylon.model.typechecker.model.Function)root(model)).getFirstParameterList().getParameters().get(parameters.size()-1).getType().getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter
                            ? new NumericCastExpr(kind,new LocalRead(Kind.ERASED,erased,loc(p)),loc(p))
                            : new CastExpr(kind,new LocalRead(Kind.ERASED,erased,loc(p)),loc(p))), List.of(), List.of(), p));
            } else parameters.add(new Parameter(kind, bind(pm.getModel())));
        }
        if (activeFloatAbsence != null && activeFloatAbsence.function() == model)
            parameters.addFirst(new Parameter(NominalDescriptor.TYPE, FLOAT_ABSENT_DESCRIPTOR));
        if (sequences != null && reduction(model)) parameters.add(new Parameter(Kind.BOOLEAN, REDUCE_NULLABILITY));
        if (sequenceMethod(model) || selectionMethod(model)) parameters.add(sequenceParameter());
        if (parameters.stream().mapToInt(p -> numeric(p.type()) && p.type()!=Kind.BYTE ? 2 : 1).sum() > (list == 0 && owner == null ? 255 : 254))
            reject(m, "Function/stage exceeds JVM parameter-slot limit");
        List<Statement> body;
        var savedBody=projectedBody; var savedPack=packBody;
        if (comparing(model) && list==1) packBody=frames.peek();
        if(projectedOrdering && list==model.getParameterLists().size()-1) projectedBody=frames.peek();
        try {
            if (list + 1 < m.getParameterLists().size()) {
                String name = "$closure" + nextClosure++;
                var frame = new Frame(true); frame.outer.addAll(bindingKinds.keySet()); frames.push(frame);
                var savedResult = functionResult; var savedLoops = new ArrayDeque<>(loops); loops.clear();
                try {
                    var stage = functionStage(m, list + 1);
                    var fields = frame.captureOrder.stream().map(frame.captured::get).toList();
                    if (fields.stream().mapToInt(p -> numeric(p.type()) && p.type()!=Kind.BYTE ? 2 : 1).sum() > 254)
                        reject(m, "Stage capture exceeds JVM constructor parameter-slot limit");
                    closures.add(new Closure(name, (Callable)result, fields,
                            new Function("$invoke", stage.result(), stage.parameters(), stage.body(), loc(m)), false, loc(m)));
                    var values = captureArguments(fields, loc(m));
                    body = List.of(stmt("return", null, result, new ConstructExpr(result, name, values, loc(m)), List.of(), List.of(), m));
                } finally { frames.pop(); functionResult = savedResult; loops.clear(); loops.addAll(savedLoops); }
            } else if (m instanceof Tree.MethodDefinition definition) {
                var block = definition.getBlock();
                var terminal = result == NonReturning.INSTANCE ? (Tree.Throw)block.getStatements().getLast() : null;
                body = block(block, terminal);
            } else {
                var spec = ((Tree.MethodDeclaration)m).getSpecifierExpression();
                if (spec == null) {
                    if (model.isFormal() && (formalOwner || abstractSourceClass(owner)))
                        return new Function(memberBinding(model), result, parameters, List.of(), loc(m), BodyKind.ABSTRACT, bind(model));
                    reject(m, "Function must have a body"); throw new AssertionError();
                }
                if (!nonReturningValue(spec.getExpression()))
                    exactStreams(spec.getExpression(),model.getType(),spec);
                var term = spec.getExpression().getTerm();
                var e = result == Kind.VOID && term instanceof Tree.InvocationExpression c
                        ? call(c, true) : valueExpr(spec.getExpression(), result);
                requireApplicationCursor(model, e, spec);
                if (result != Kind.VOID && e.type() != NonReturning.INSTANCE) consume(e, result, spec);
                body = List.of(stmt(result == Kind.VOID ? "eval" : "return", null, result,
                    convertMemberResult(e,result,model,term), List.of(), List.of(), term));
            }
        } finally { projectedBody=savedBody; packBody=savedPack; }
        if (!recovery.isEmpty()) { recovery.addAll(body); body = recovery; }
        var binding = owner == null ? bind(model) : memberBinding(model);
        if (sequenceTrimSlot(model) && selectedSequenceBody()) binding = listTrimBinding(model);
        return new Function(binding, resultCarrier(model,result,m), parameters, body, loc(m),
                model.isDefault() ? BodyKind.OVERRIDABLE : BodyKind.IMPLEMENTED, bind(model));
    }
    private Function lowerDefault(Tree.Parameter parameter, Tree.TypedDeclaration declaration, Kind kind,
            List<Parameter> earlier) {
        var specifier = declaration instanceof Tree.AttributeDeclaration attribute
                ? attribute.getSpecifierOrInitializerExpression() : null;
        if (!(specifier instanceof Tree.SpecifierExpression)
                || kind != Kind.INTEGER && kind != Kind.FLOAT && kind != Kind.BYTE
                    && kind != Kind.BOOLEAN && kind != Kind.STRING)
            reject(parameter, "Positional defaults require ordinary non-null scalar value parameters");
        var value = expr(specifier.getExpression());
        consume(value, kind, specifier);
        return new Function(defaultBinding(parameter.getParameterModel()), kind, List.copyOf(earlier),
                List.of(stmt("return", null, kind, boundary(value, kind, specifier), List.of(), List.of(), specifier)),
                loc(specifier));
    }
    private String defaultBinding(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return bind(parameter.getModel()) + "$default";
    }
    private String listTrimBinding(Declaration method) {
        // Sequential and List share a carrier. The List body has a separate
        // binding so the original super call enters it without virtual recursion.
        return bind(method) + "$list";
    }
    private Statement stmt(String op, String name, Kind type, Expr e, List<Statement> body, List<Statement> alt, Node n) {
        if(e!=null && type instanceof Reference && (numeric(e.type()) || e.type() == Kind.CHARACTER)) e=boundary(e,type,n);
        return new Statement(op, name, type, e, body, alt, loc(n));
    }
    private Statement assignment(Tree.Term target, Tree.Term rhs, Node n) {
        Declaration d = null;
        if (target instanceof Tree.BaseMemberExpression m) d = m.getDeclaration();
        else if (target instanceof Tree.QualifiedMemberExpression m && m.getPrimary() instanceof Tree.This)
            d = m.getDeclaration();
        if (!(d instanceof Value v) || !v.isVariable() && !deferredCheckedLocals.contains(d))
            reject(n, "Assignment requires a mutable local or private owning-instance field");
        boolean field = storage.containsKey(d);
        if (field ? d.isShared() || d.getContainer() != owner
                : !bindings.containsKey(d) || !bindingKinds.containsKey(d) || members.contains(d))
            reject(n, "Assignment requires a mutable local or private owning-instance field");
        if (field) self(n);
        else if (!deferredCheckedLocals.contains(d)) localRead(d, n);
        exactStreams(rhs,((org.eclipse.ceylon.model.typechecker.model.TypedDeclaration)d).getType(),n);
        var value = expr(rhs);
        consume(value, required(bindingKinds.get(d)), n);
        value=boundary(value,bindingKinds.get(d),n);
        return stmt(field ? "store" : "assign", field ? storage.get(d) : bind(d), null, value, List.of(), List.of(), n);
    }
    private State stored(Declaration d, Kind kind, boolean mutable, Node n) {
        String field = storage.computeIfAbsent(d, key -> "$field" + bind(key));
        bindingKinds.put(d, kind);
        var result=resultCarrier(d,kind,n);
        Function getter = d.isShared() ? new Function(memberBinding(d), result, List.of(),
                List.of(stmt("return", null, result, boundary(new FieldRead(kind, field, loc(n)),result,n), List.of(), List.of(), n)),
                loc(n), BodyKind.IMPLEMENTED, bind(d)) : null;
        return new State(field, kind, mutable, loc(n), getter);
    }
    private List<Statement> block(Tree.Block block) {
        return block(block, null);
    }
    private List<Statement> block(Tree.Block block, Tree.Statement terminal) {
        if (block.getImportList() != null) reject(block, "Block imports are unsupported");
        var result = new ArrayList<Statement>();
        for (var s : block.getStatements()) {
            if (s == terminal && s instanceof Tree.Throw thr) result.add(throwStatement(thr, true));
            else if (s instanceof Tree.LetStatement let) result.addAll(tupleLet(let));
            // An assertion's checked bindings extend through the remaining source block.
            else if (s instanceof Tree.Assertion assertion && !sourceLibrary && (!libraryUnits.contains(current)
                    || integerParser != null || originalNothing != null && assertion == originalNothing.assertion()))
                result.addAll(sourceAssertion(assertion, s == terminal || integerFormatter && knownFalseAssertion(assertion)));
            else if (s instanceof Tree.AttributeDeclaration attribute && floatAbsence != null
                    && floatAbsence.extrema(attribute.getDeclarationModel()) != null) annotations(attribute, false);
            else result.add(statement(s));
        }
        return result;
    }
    private Cleanup activeCleanup() {
        return cleanup != null && cleanup.frame() == frames.peek() ? cleanup : null;
    }
    private record ExactCatch(Tree.CatchClause clause, Value binding, CaughtFailure kind) {}

    private Statement tryStatement(Tree.TryCatchStatement attempt) {
        if (sourceLibrary || libraryUnits.contains(current))
            reject(attempt, "Try requires an application");
        var handlers = new ArrayList<ExactCatch>();
        var caught = EnumSet.noneOf(CaughtFailure.class);
        for (var handler : attempt.getCatchClauses()) {
            var variable = handler.getCatchVariable().getVariable();
            var model = required(variable.getDeclarationModel());
            var failure = caughtFailure(model.getType());
            var writtenType = variable.getType();
            while (writtenType instanceof Tree.GroupedType group) writtenType = group.getType();
            boolean inferredException = linkedFloatParser && writtenType instanceof Tree.ValueModifier
                    && model.getType().resolveAliases().getDeclaration() == unit.getExceptionDeclaration()
                    && attempt.getCatchClauses().size() == 1;
            if (inferredException) failure = CaughtFailure.JVM_EXCEPTION;
            if ((!inferredException && !(writtenType instanceof Tree.BaseType))
                    || !variable.getParameterLists().isEmpty() || failure == null)
                reject(variable, "Catch requires an explicit ceylon.language OverflowException or AssertionError type in an application");
            if (!caught.add(failure)) reject(variable, "Catch requires a distinct exact failure type");
            handlers.add(new ExactCatch(handler, model, failure));
        }

        var savedCleanup = cleanup;
        if (activeCleanup() != null && !caught.isEmpty()) {
            caught.addAll(cleanup.caughtFailures());
            cleanup = new Cleanup(cleanup.frame(), cleanup.enclosingLoop(), caught);
        }
        var tryClause = attempt.getTryClause();
        var resources = tryClause.getResourceList();
        List<Statement> protectedBlock;
        try {
            protectedBlock = resources == null ? block(tryClause.getBlock())
                    : resourceLifetime(resources.getResources(), 0, tryClause.getBlock());
        } finally {
            // Sibling handlers only cover the protected block.
            cleanup = savedCleanup;
        }

        var clauses = new ArrayList<Statement>(handlers.size() + 1);
        for (var handler : handlers) {
            bindingKinds.put(handler.binding(), handler.kind());
            try {
                clauses.add(stmt("catch", bind(handler.binding()), handler.kind(), null,
                        block(handler.clause().getBlock()), List.of(), handler.clause()));
            } finally {
                bindingKinds.remove(handler.binding());
                cleanup = savedCleanup;
            }
        }
        var finalizer = attempt.getFinallyClause();
        if (finalizer != null) {
            cleanup = new Cleanup(frames.peek(), loops.peek(), Set.of());
            try {
                clauses.add(stmt("finally", null, null, null, block(finalizer.getBlock()), List.of(), finalizer));
            } finally {
                cleanup = savedCleanup;
            }
        }
        return stmt(clauses.isEmpty() ? "scope" : "try", null, null, null, protectedBlock, clauses, attempt);
    }

    private List<Statement> resourceLifetime(List<Tree.Resource> resources, int index, Tree.Block protectedBlock) {
        if (index == resources.size()) return block(protectedBlock);
        var resource = resources.get(index);
        var initializer = required(resourceInitializer(resource));
        var type = required(initializer.getTypeModel()).resolveAliases();
        var declaration = type.getDeclaration();
        var destroy = originalResources.destroy();
        var release = originalResources.release();
        var destroyable = (ClassOrInterface) destroy.getContainer();
        var obtainable = (ClassOrInterface) release.getContainer();
        var constructor = resourceConstruction(initializer);
        if (type.isUnion() || type.isIntersection() || type.isNothing())
            reject(initializer, "Try resource requires an exact admitted resource type");
        boolean constructedSource = constructor != null && concreteNongenericSourceClass(declaration)
                && ((Tree.BaseTypeExpression) constructor.getPrimary()).getDeclaration() == declaration;
        var cleanup = destroy;
        org.eclipse.ceylon.model.typechecker.model.Function acquire = null;
        var protocol = destroyable;
        if (!constructedSource || type.getSupertype(destroyable) == null) {
            if ((declaration != obtainable && !concreteNongenericSourceClass(declaration))
                    || type.getSupertype(obtainable) == null)
                reject(initializer, "Try requires a directly constructed source Destroyable or an admitted source Obtainable");
            if (index != resources.size() - 1)
                reject(initializer, "An Obtainable resource must be the last resource in the list");
            cleanup = release;
            acquire = originalResources.obtain();
            protocol = obtainable;
        }
        var variable = resource.getVariable();
        var model = variable == null ? null : required(variable.getDeclarationModel());
        if (!members.contains(cleanup) || acquire != null && !members.contains(acquire)
                || model != null && (model.isVariable() || !variable.getParameterLists().isEmpty()
                    || model.getType().getSupertype(protocol) == null))
            reject(initializer, "Try resource requires the original protocol slots and an immutable binding");

        var value = expr(initializer);
        var carrier = model == null ? value.type() : scalar(model.getType(), variable);
        consume(value, carrier, initializer);
        var name = model == null ? "$s" + nextSnapshot++ : bind(model);
        if (model != null) bindingKinds.put(model, carrier);
        List<Statement> body;
        try {
            body = resourceLifetime(resources, index + 1, protectedBlock);
        } finally {
            if (model != null) bindingKinds.remove(model);
        }
        var scoped = new ArrayList<Statement>();
        scoped.add(stmt("local", name, carrier, boundary(value, carrier, initializer), List.of(), List.of(), initializer));
        var receiver = new LocalRead(carrier, name, loc(resource));
        if (acquire != null) {
            var obtain = new MemberCall(Kind.VOID, receiver, memberBinding(acquire), List.of(), loc(resource));
            scoped.add(stmt("eval", null, null, obtain, List.of(), List.of(), resource));
        }
        scoped.addAll(protectResource(receiver, memberBinding(cleanup), body, resource));
        return scoped;
    }

    private List<Statement> protectResource(Expr resource, String cleanupSlot, List<Statement> body, Node site) {
        var at = loc(site);
        String primary = "$s" + nextSnapshot++;
        String failure = "$s" + nextSnapshot++;
        String suppressed = "$s" + nextSnapshot++;
        var pending = new LocalRead(ThrowableValue.OPTIONAL, primary, at);
        var thrown = new LocalRead(ThrowableValue.PRESENT, failure, at);
        var secondary = new LocalRead(ThrowableValue.PRESENT, suppressed, at);
        var init = stmt("local", primary, pending.type(), new NullLiteral(at), List.of(), List.of(), site);
        var save = stmt("assign", primary, null, thrown, List.of(), List.of(), site);
        // Rethrow the effectively final catch variable so javac retains precise rethrow.
        var rethrow = stmt("throw", null, null, thrown, List.of(), List.of(), site);
        var remember = stmt("catch", failure, thrown.type(), null, List.of(save, rethrow), List.of(), site);

        var cleanup = stmt("eval", null, null, new MemberCall(Kind.VOID, resource, cleanupSlot, List.of(pending), at),
                List.of(), List.of(), site);
        var different = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, new IdentityExpr(pending, secondary, at), at);
        var add = stmt("eval", null, null, new MemberCall(Kind.VOID, pending, "addSuppressed", List.of(secondary), at),
                List.of(), List.of(), site);
        var attach = stmt("if", null, null, different, List.of(add), List.of(), site);
        var suppress = stmt("catch", suppressed, secondary.type(), null, List.of(attach), List.of(), site);
        var guardedCleanup = stmt("try", null, null, null, List.of(cleanup), List.of(suppress), site);
        var cleanupChoice = stmt("if", null, null, new PresentExpr(pending, at),
                List.of(guardedCleanup), List.of(cleanup), site);
        var finalizer = stmt("finally", null, null, null, List.of(cleanupChoice), List.of(), site);
        return List.of(init, stmt("try", null, null, null, body, List.of(remember, finalizer), site));
    }
    private boolean integralAssertion(Tree.Throw statement) {
        if (verifiedIntegral == null)
            return current.sourceName().equals(VerifiedNumericUnit.RESOURCES.stream()
                    .filter(resource -> resource.name().equals("Integral")).findFirst().orElseThrow().source());
        var modulo = verifiedIntegral.declaration().getDirectMember("modulo", null, false);
        return current == verifiedIntegral.unit() && verifiedIntegral.metadataOwners().stream()
                .anyMatch(site -> site.getDeclarationModel() == modulo && site instanceof Tree.MethodDefinition method
                        && method.getBlock().getStatements().getFirst() instanceof Tree.IfStatement branch
                        && branch.getIfClause().getBlock().getStatements().getFirst() == statement);
    }
    private Statement throwStatement(Tree.Throw thr, boolean terminal) {
        var expression = thr.getExpression();
        var integral = arithmeticOwners.get("Integral");
        if (integral != null && owner == integral && libraryUnits.contains(current)
                && integralAssertion(thr)
                && expression != null && expression.getTerm() instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && language(constructor.getDeclaration(), "AssertionError")) {
            var args = arguments(call);
            if (args.size() != 1 || args.getFirst().type() != Kind.STRING)
                reject(thr, "Integral assertion requires its String message");
            return stmt("throw", null, null, new ConstructExpr(Kind.ERASED, LanguageRuntime.ASSERTION_ERROR, args, loc(thr)),
                    List.of(), List.of(), thr);
        }
        var failure = expression == null ? null : caughtFailure(expression.getTypeModel());
        if (sourceLibrary || libraryUnits.contains(current) || failure == null)
            reject(thr, "Explicit throw requires a ceylon.language OverflowException or AssertionError operand in an application");
        var finalizer = activeCleanup();
        if (finalizer != null && !finalizer.caughtFailures().contains(failure))
            reject(thr, "Explicit throw cannot leave a finally block");
        var value = expr(expression);
        consume(value, failure, thr);
        return stmt(terminal ? "throw" : "throwExplicit", null, null, value, List.of(), List.of(), thr);
    }

    private Statement switchStatement(Tree.SwitchStatement statement) {
        var choice = switchChoice(statement.getSwitchClause(), statement.getSwitchCaseList());
        var other = statement.getSwitchCaseList().getElseClause();
        var fallback = other == null ? List.<Statement>of() : block(other.getBlock());
        var branches = switchBranches(choice, fallback, arm -> block(arm.getBlock()));
        return stmt("scope", null, null, null, List.of(choice.snapshot(), branches), List.of(), statement);
    }

    private Expr switchExpression(Tree.SwitchExpression expression) {
        var choice = switchChoice(expression.getSwitchClause(), expression.getSwitchCaseList());
        var type = required(expression.getTypeModel()).resolveAliases();
        Kind carrier;
        if (type.isExactly(unit.getIntegerType())) carrier = Kind.INTEGER;
        else if (type.isExactly(unit.getStringType())) carrier = Kind.STRING;
        else if (booleanType(type)) carrier = Kind.BOOLEAN;
        else {
            reject(expression, "Switch expression requires a non-null Integer, Boolean or String result");
            throw new AssertionError();
        }

        var result = "$s" + nextSnapshot++;
        var declaration = stmt("declare", result, carrier, null, List.of(), List.of(), expression);
        // Every checked instance matches a case. Keep the invariant explicit for
        // Java's definite assignment analysis of the result local.
        var unreachable = stmt("unreachable", null, null, null, List.of(), List.of(), expression);
        var branches = switchBranches(choice, List.of(unreachable), arm -> {
            var branch = required(arm.getExpression());
            var value = expr(branch);
            if (value.type() != carrier)
                reject(branch, "Switch arm requires the same non-null result carrier as the switch expression");
            return List.of(stmt("assign", result, null, value, List.of(), List.of(), branch));
        });
        return region(List.of(choice.snapshot(), declaration, branches), new LocalRead(carrier, result, loc(expression)), expression);
    }

    private record SwitchChoice(Statement snapshot, LocalRead saved, List<SwitchArm> arms) {}
    private record SwitchArm(Tree.CaseClause clause, Kind carrier, Type checkedType, Expr test, Tree.Variable variable) {}

    private SwitchChoice switchChoice(Tree.SwitchClause clause, Tree.SwitchCaseList cases) {
        var selector = clause.getSwitched().getExpression();
        var type = required(selector.getTypeModel()).resolveAliases();
        var declaration = type.getDeclaration();
        var enumeration = enumerations.get(declaration);
        Kind carrier;
        if (enumeration != null && type.isExactly(enumeration.getDeclarationModel().getType())
                && (sourceOwners.contains(declaration) || comparisonOwners.contains(enumeration))) {
            carrier = required(references.get(declaration));
        } else if (integerParser != null && type.isExactly(unit.getCharacterType()) && cases.getElseClause() != null) {
            var value = expr(selector);
            var saved = new LocalRead(Kind.CHARACTER, "$s" + nextSnapshot++, loc(selector));
            var arms = new ArrayList<SwitchArm>();
            var codePoints = new HashSet<Integer>();
            for (var arm : cases.getCaseClauses()) {
                if (!(arm.getCaseItem() instanceof Tree.MatchCase match) || match.getExpressionList() == null
                        || match.getExpressionList().getExpressions().size() != 1
                        || !(match.getExpressionList().getExpressions().getFirst().getTerm() instanceof Tree.CharLiteral))
                    reject(arm, "Checked Character switch requires one distinct literal per arm");
                var match = (Tree.MatchCase) arm.getCaseItem();
                var literal = (CharacterLiteral) expr(match.getExpressionList().getExpressions().getFirst());
                if (!codePoints.add(literal.codePoint())) reject(arm, "Checked Character switch has a duplicate literal");
                arms.add(new SwitchArm(arm, Kind.CHARACTER, type,
                        new BinaryExpr(Kind.BOOLEAN, BinaryOperator.EQUAL, saved, literal, loc(arm)), null));
            }
            return new SwitchChoice(stmt("local", saved.binding(), Kind.CHARACTER, value, List.of(), List.of(), selector), saved, arms);
        } else if (cases.getCaseClauses().stream().anyMatch(arm -> switchCaseType(arm) != null)) {
            carrier = typeSwitchCarrier(type, selector);
            enumeration = null;
        } else {
            reject(selector, "Switch selector requires an exact admitted source enumerated base or Comparison");
            throw new AssertionError();
        }

        var value = expr(selector);
        consume(value, carrier, selector);
        var snapshot = "$s" + nextSnapshot++;
        var saved = new LocalRead(carrier, snapshot, loc(selector));
        var arms = enumeration == null
                ? typeSwitchArms(clause, cases, type, saved)
                : singletonSwitchArms(clause, cases, enumeration, saved);
        var local = stmt("local", snapshot, carrier, boundary(value, carrier, selector), List.of(), List.of(), selector);
        return new SwitchChoice(local, saved, arms);
    }

    private List<SwitchArm> singletonSwitchArms(Tree.SwitchClause clause, Tree.SwitchCaseList cases,
            Tree.ClassDefinition enumeration, LocalRead saved) {
        var declaration = enumeration.getDeclarationModel();
        var remaining = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var checkedCase : required(declaration.getCaseTypes()))
            remaining.add(checkedCase.getDeclaration());

        var arms = new ArrayList<SwitchArm>();
        for (var arm : cases.getCaseClauses()) {
            var member = switchCaseMember(arm);
            if (member == null) reject(arm, "Switch arm requires one named singleton case");
            var singleton = singletons.get(member.getDeclaration());
            if (singleton == null || singleton.getAnonymousClass().getExtendedType().getDeclaration() != declaration
                    || !remaining.remove(singleton.getAnonymousClass()))
                reject(member, "Switch arm requires a distinct checked singleton of the selector base");

            var caseCarrier = required(references.get(singleton.getAnonymousClass()));
            var test = new IdentityExpr(saved, new SingletonRead(caseCarrier, loc(member)), loc(member));
            var variable = ((Tree.MatchCase) arm.getCaseItem()).getVariable();
            arms.add(new SwitchArm(arm, caseCarrier, singleton.getAnonymousClass().getType(), test, variable));
        }
        if (!remaining.isEmpty()) reject(clause, "Switch requires every checked singleton case of the selector base");
        return arms;
    }

    private Kind typeSwitchCarrier(Type type, Node selector) {
        if (type.isUnion()) {
            var alternatives = unionCases(type);
            if (alternatives.size() == 2 && alternatives.stream().allMatch(t -> t.isExactly(unit.getIntegerType())
                    || concreteNongenericSourceClass(t.resolveAliases().getDeclaration()))
                    && ModelUtil.intersectionType(alternatives.getFirst(), alternatives.getLast(), unit).isNothing()) {
                var carrier = scalar(type, selector);
                if (carrier instanceof UnionValue union && !union.nullable()) return union;
            }
        }
        reject(selector, "Type switch selector requires two disjoint alternatives from Integer and concrete nongeneric source classes");
        throw new AssertionError();
    }

    private List<SwitchArm> typeSwitchArms(Tree.SwitchClause clause, Tree.SwitchCaseList cases, Type type, LocalRead saved) {
        var remaining = new ArrayList<>(unionCases(type));
        var arms = new ArrayList<SwitchArm>();
        for (var arm : cases.getCaseClauses()) {
            var tested = switchCaseType(arm);
            if (tested == null) reject(arm, "Type switch arm requires one exact type case");
            var checked = required(tested.getTypeModel()).resolveAliases();
            if (!remaining.removeIf(alternative -> alternative.isExactly(checked)))
                reject(tested, "Type switch arm requires a distinct exact alternative of the selector");
            var variable = arm.getCaseItem() instanceof Tree.IsCase test
                    ? test.getVariable() : ((Tree.MatchCase) arm.getCaseItem()).getVariable();
            arms.add(new SwitchArm(arm, caseKind(checked, tested), checked,
                    exactCaseTest(saved, type, checked, false, tested), variable));
        }
        if (!remaining.isEmpty()) reject(clause, "Type switch requires every exact alternative of the selector");
        return arms;
    }

    private Statement switchBranches(SwitchChoice choice, List<Statement> fallback,
            java.util.function.Function<Tree.CaseClause, List<Statement>> lowerBody) {
        var bodies = new ArrayList<List<Statement>>();
        for (var arm : choice.arms()) {
            bodies.add(switchArm(arm, choice.saved(), lowerBody));
        }
        var next = fallback;
        for (int index = choice.arms().size() - 1; index >= 0; index--) {
            var arm = choice.arms().get(index);
            next = List.of(stmt("if", null, null, arm.test(), bodies.get(index), next, arm.clause()));
        }
        return next.getFirst();
    }

    private List<Statement> switchArm(SwitchArm selected, LocalRead saved,
            java.util.function.Function<Tree.CaseClause, List<Statement>> lowerBody) {
        var arm = selected.clause();
        var caseCarrier = selected.carrier();
        var variable = selected.variable();
        // A bare selector name may receive an implicit, checked view within the arm.
        if (variable == null || variable.getDeclarationModel().isDropped()) return lowerBody.apply(arm);
        var binding = variable.getDeclarationModel();
        if (!(variable.getType() instanceof Tree.SyntheticVariable)
                || !binding.getType().isExactly(selected.checkedType()))
            reject(arm, "Switch arm narrowing requires the exact checked case type");

        var local = stmt("local", bind(binding), caseCarrier, boundary(saved, caseCarrier, arm),
                List.of(), List.of(), arm);
        var body = new ArrayList<Statement>();
        body.add(local);
        var previous = bindingKinds.put(binding, caseCarrier);
        try {
            body.addAll(lowerBody.apply(arm));
        } finally {
            if (previous == null) bindingKinds.remove(binding);
            else bindingKinds.put(binding, previous);
        }
        return body;
    }

    private Statement statement(Tree.Statement s) {
        boolean getElementAssertion = insideOriginalSequenceBody() && s == sequences.reversal().nullAssertion();
        if (getElementAssertion || insideSubsequenceBody() && sequences.tails().nullAssertions().contains(s)) {
            var permits = getElementAssertion ? new MemberCall(Kind.BOOLEAN, self(s), SEQUENCE_ADMITS_NULL, List.of(), loc(s))
                    : sliceField(subsequenceNullability, s);
            var check = sequenceAssertion(new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, permits, loc(s)), "is Element null", s);
            var condition = (Tree.IsCondition) ((Tree.Assertion) s).getConditionList().getConditions().getFirst();
            var binding = ((Tree.Variable) condition.getVariable()).getDeclarationModel();
            bindingKinds.put(binding, Kind.NULL);
            return stmt("local", bind(binding), Kind.NULL, region(List.of(check), new NullLiteral(loc(s)), s), List.of(), List.of(), s);
        }
        if (sequences != null && owner == sequences.arraySequence().declaration() && selectedSequenceBody()) {
            if (s == sequences.nonemptyAssertion()) {
                var assertion = (Tree.Assertion)s;
                var failed = new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,condition(assertion.getConditionList()),loc(s));
                return sequenceAssertion(failed, "!array.empty", s);
            }
            if (s == sequences.sort().nonempty()) {
                var assertion = sequences.sort().nonempty();
                var condition = (Tree.NonemptyCondition) assertion.getConditionList().getConditions().getFirst();
                var variable = (Tree.Variable) condition.getVariable();
                var invocation = variable.getSpecifierExpression().getExpression();
                var snapshot = "$s" + nextSnapshot++;
                var saved = stmt("local", snapshot, SEQUENTIAL, expr(invocation), List.of(), List.of(), invocation);
                var read = new LocalRead(SEQUENTIAL, snapshot, loc(condition));
                var check = sequenceAssertion(new CaseTest(read, ARRAY_SEQUENCE, true, loc(condition)),
                        "nonempty sequence = array.sort(comparing)", assertion);
                var binding = variable.getDeclarationModel();
                bindingKinds.put(binding, SEQUENTIAL);
                return stmt("local", bind(binding), SEQUENTIAL, region(List.of(saved, check), read, assertion),
                        List.of(), List.of(), variable);
            }
            if (sequences.nullAssertions().contains(s)) {
                var assertion = (Tree.Assertion)s;
                var test = (Tree.IsCondition) assertion.getConditionList().getConditions().getFirst();
                var checked = test.getType().getTypeModel();
                var field = new FieldRead(ARRAY,storage.get(sequences.backing().getDeclarationModel()),loc(s));
                Expr permits = new MemberCall(Kind.BOOLEAN,field,ArrayOwner.ADMITS_NULL,List.of(),loc(s));
                boolean result = checked.isUnion();
                if (result) permits = new BinaryExpr(Kind.BOOLEAN,BinaryOperator.OR,permits,
                        new LocalRead(Kind.BOOLEAN,REDUCE_NULLABILITY,loc(s)),loc(s));
                var check = sequenceAssertion(new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,permits,loc(s)),
                        result ? "is Result|Element result" : "is Element null",s);
                if (test.getVariable() instanceof Tree.Variable variable) {
                    var binding = variable.getDeclarationModel();
                    bindingKinds.put(binding,Kind.NULL);
                    return stmt("local",bind(binding),Kind.NULL,region(List.of(check),new NullLiteral(loc(s)),s),List.of(),List.of(),s);
                }
                return check;
            }
        }
        boolean emptySequenceAssertion = inheritedSequence != null && s == inheritedSequence.empty();
        if((s==originalFirstAssertion || s==originalReduceAssertion || emptySequenceAssertion) && owner==originalIterable) {
            // The verified test uses the producer's Absent, which can differ from the call site's widened type.
            var assertion=(Tree.Assertion)s;
            var test=(Tree.IsCondition)assertion.getConditionList().getConditions().getFirst();
            var variable=(Tree.Variable)test.getVariable();
            var binding=variable.getDeclarationModel();
            var permitsEmpty=new MemberCall(Kind.BOOLEAN,self(s),STREAM_PERMITS_EMPTY,List.of(),loc(s));
            var failure=new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,permitsEmpty,loc(s));
            var message=string(assertion.getAnnotationList().getAnonymousAnnotation().getStringLiteral());
            var error=new ConstructExpr(Kind.ERASED,"ceylon.language.AssertionError",List.of(message),loc(s));
            var raise=stmt("throw",null,null,error,List.of(),List.of(),s);
            var check=stmt("if",null,null,failure,List.of(raise),List.of(),s);
            if (emptySequenceAssertion) {
                var value = expr(variable.getSpecifierExpression().getExpression());
                var snapshot = "$s" + nextSnapshot++;
                var saved = stmt("local",snapshot,SEQUENTIAL,value,List.of(),List.of(),s);
                var read = new LocalRead(SEQUENTIAL,snapshot,loc(s));
                bindingKinds.put(binding,SEQUENTIAL);
                return stmt("local",bind(binding),SEQUENTIAL,region(List.of(saved,check),read,s),List.of(),List.of(),s);
            }
            bindingKinds.put(binding,Kind.NULL);
            return stmt("local",bind(binding),Kind.NULL,region(List.of(check),new NullLiteral(loc(s)),s),List.of(),List.of(),s);
        }
        if (s instanceof Tree.Assertion assertion && !sourceLibrary && !libraryUnits.contains(current))
            return stmt("scope", null, null, null, sourceAssertion(assertion), List.of(), assertion);
        if (s instanceof Tree.Throw thr) return throwStatement(thr, false);
        if (s instanceof Tree.TryCatchStatement attempt) return tryStatement(attempt);
        if (s instanceof Tree.SwitchStatement choice) return switchStatement(choice);
        if (s instanceof Tree.Break || s instanceof Tree.Continue) {
            // Invalid contexts must already have been diagnosed by ControlFlowVisitor.
            if (loops.isEmpty()) throw new IllegalStateException("Transfer without checked source loop");
            var finalizer = activeCleanup();
            if (finalizer != null && loops.peek() == finalizer.enclosingLoop())
                reject(s, "Loop transfer cannot leave a finally block");
            return new Statement(s instanceof Tree.Break ? "break" : "continue", null, null, null,
                    List.of(), List.of(), loc(s), null, loops.peek());
        }
        if (s instanceof CustomTree.GuardedVariable g) {
            var capture = captures.get(g.getConditionList());
            if (capture == null) reject(g, "Guarded binding requires an admitted condition");
            view(g, capture, g.isReversed() ? capture.other() : capture.view());
            if(capture.test()!=null) {
                var kind=bindingKinds.get(g.getDeclarationModel());
                var snapshot=new LocalRead(capture.value().type(),capture.binding(),loc(g));
                return stmt("local",bind(g.getDeclarationModel()),kind,captureValue(snapshot,kind,g),List.of(),List.of(),g);
            }
            return stmt("view", null, null, null, List.of(), List.of(), s);
        }
        if (s instanceof Tree.SpecifierStatement spec) {
            if (spec.getSpecifierExpression() instanceof Tree.LazySpecifierExpression)
                reject(s, "Only eager variable assignment is supported");
            return assignment(spec.getBaseMemberExpression(), spec.getSpecifierExpression().getExpression().getTerm(), s);
        }

        if (s instanceof Tree.AttributeDeclaration a) {
            annotations(a, false);
            var d = required(a.getDeclarationModel());
            if (integerParser != null && a.getSpecifierOrInitializerExpression() == null && !d.isVariable() && !d.isLate()) {
                var kind = scalar(d.getType(), a);
                if (kind != Kind.INTEGER && kind != Kind.BOOLEAN && !(integerFormatter && kind == Kind.CHARACTER))
                    reject(a, "Unsupported checked deferred local carrier");
                deferredCheckedLocals.add(d);
                bindingKinds.put(d, kind);
                return stmt("declare", bind(d), kind, null, List.of(), List.of(), a);
            }
            if (a.getSpecifierOrInitializerExpression() == null
                    || a.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression)
                reject(a, "Locals must have eager scalar initializers");
            var initializer = a.getSpecifierOrInitializerExpression().getExpression();
            if (hasEntryOwner(d.getType()) && d.isVariable())
                reject(a, "Entry storage requires an immutable local");
            if (fixedTupleTransportType(d.getType(), unit) && d.isVariable())
                reject(a, "Fixed Tuple storage requires an immutable local");
            var init = applicationIterable != null && applicationIterable.callback(d)
                    ? lambda((Tree.FunctionArgument) initializer.getTerm(), LinkedCallable.OPTIONAL_SIGNATURE, false)
                    : expr(initializer);
            Kind k = localKind(d, a.getType(), initializer, init, a);
            if (a.getType() instanceof Tree.ValueModifier && d.hasUncheckedNullType() && k == Kind.STRING)
                k = Kind.NULLABLE_STRING;
            exactStreams(initializer,d.getType(),a);
            if (a.getType() instanceof Tree.ValueModifier && k == Kind.STRING && possiblyNull(init))
                k = Kind.NULLABLE_STRING;
            consume(init, k, a);
            bindingKinds.put(d, k);
            if (d.isVariable() && !d.isLate() && k == Kind.INTEGER
                    && d.getType().resolveAliases().isExactly(unit.getIntegerType()))
                eagerMutableIntegers.add(d);
            return stmt("local", bind(d), k, convertResult(init,k,a), List.of(), List.of(), a);
        }
        if (s instanceof Tree.Return r) {
            if (activeCleanup() != null) reject(r, "Return cannot leave a finally block");
            if (initializerContext) reject(r, "Return from an initializer is unsupported");
            boolean originalSequenceReturn = owner == originalIterable && sequenceSlot != null && r.getDeclaration() == sequenceSlot;
            if (!originalSequenceReturn && r != pairedCursorResult && r.getExpression() != null
                    && !nonReturningValue(r.getExpression())
                    && r.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed)
                exactStreams(r.getExpression(),typed.getType(),r);
            var value = r.getExpression() == null ? null : valueExpr(r.getExpression(), functionResult);
            if (value != null && value.type() != NonReturning.INSTANCE) {
                requireApplicationCursor(r.getDeclaration(), value, r);
                consume(value, functionResult, r);
                value=boundary(boundary(value,functionResult,r),resultCarrier(r.getDeclaration(),functionResult,r),r);
            }
            return stmt("return", null, null, value, List.of(), List.of(), s);
        }
        if (s instanceof Tree.ExpressionStatement es) {
            var t = es.getExpression().getTerm();
            if (t instanceof Tree.AssignOp a) {
                if (linkedFloatArray && ungroup(a.getLeftTerm()) instanceof Tree.IndexExpression index && LinkedFloatArray.index(index))
                    return stmt("discard", null, null, linkedFloatArrayAssignment(index, a.getRightTerm(), a), List.of(), List.of(), s);
                return assignment(a.getLeftTerm(), a.getRightTerm(), s);
            }
            if(update(t)) return stmt("discard",null,null,expr(t),List.of(),List.of(),s);
            if (!(t instanceof Tree.InvocationExpression)) reject(s, "Only direct calls are expression statements");
            var action = call((Tree.InvocationExpression)t, true);
            boolean discard = floatAbsence != null && action instanceof RegionExpr && optionalFloat(action.type());
            return stmt(discard ? "discard" : "eval", null, null, action, List.of(), List.of(), s);
        }
        if (s instanceof Tree.IfStatement i) {
            var c = i.getIfClause();
            if (orderedCursors(c.getConditionList())) {
                var snapshots = cursorCaptures(c.getConditionList());
                var body = block(c.getBlock());
                var alternative = i.getElseClause() == null ? List.<Statement>of() : block(i.getElseClause().getBlock());
                return new Statement("ifOrdered", null, null, null, body, alternative, loc(s), snapshots, null, null);
            }
            if(orderedExists(c.getConditionList())) {
                if(i.getElseClause()!=null)reject(i,"Ordered exists and Boolean guards require a statement without else");
                var list=c.getConditionList();
                var captured=existsCapture((Tree.ExistsCondition)list.getConditions().getFirst(),list);
                var guard=(Tree.BooleanCondition)list.getConditions().getLast();
                var guarded=stmt("if",null,null,expr(guard.getExpression()),block(c.getBlock()),List.of(),guard);
                return new Statement("ifExists",null,null,null,List.of(guarded),List.of(),loc(i),captured);
            }
            var capture = capture(c.getConditionList());
            if (capture != null) {
                var body = block(c.getBlock());
                var alternative = i.getElseClause();
                if (alternative != null && alternative.getVariable() != null)
                    view(alternative.getVariable(), capture, capture.other());
                var other=alternative==null?List.<Statement>of():block(alternative.getBlock());
                if(capture.test()!=null && !other.isEmpty() && numeric(capture.other()))
                    nativeViews.computeIfAbsent(capture.other(),k->Collections.newSetFromMap(new IdentityHashMap<>()));
                return new Statement("ifExists", null, null, null, body,other,loc(s),capture);
            }
            return stmt("if", null, null, condition(c.getConditionList()), block(c.getBlock()),
                    i.getElseClause() == null ? List.of() : block(i.getElseClause().getBlock()), s);
        }
        if (s instanceof Tree.WhileStatement w) {
            var target = new Loop(nextLoop++);
            loops.push(target);
            try {
                var c = w.getWhileClause();
                if (orderedCursors(c.getConditionList())) {
                    var snapshots = cursorCaptures(c.getConditionList());
                    return new Statement("whileExists", null, null, null,
                            block(c.getBlock()), List.of(), loc(s), snapshots, target, null);
                }
                var capture = capture(c.getConditionList());
                return new Statement(capture == null ? "while" : "whileExists", null, null,
                        capture == null ? condition(c.getConditionList()) : null,
                        block(c.getBlock()), List.of(), loc(s), capture, target);
            } finally { loops.pop(); }
        }
        if (s instanceof Tree.ForStatement f) {
            var clause = required(f.getForClause());
            var iterator = required(clause.getForIterator());
            var single = iterator instanceof Tree.ValueIterator value ? value.getVariable() : null;
            var input = ungroup(required(iterator.getSpecifierExpression()).getExpression());
            if (input instanceof Tree.BaseMemberExpression read && bindingKinds.get(read.getDeclaration()) instanceof CallbackPack) {
                if (single == null) reject(iterator, "Callback traversal requires one immutable binding");
                var d=read.getDeclaration();
                if (!(bindingKinds.get(d) instanceof CallbackPack) || frames.peek()!=packBody)
                    reject(input,"Loop requires the retained factory's own listed callback parameter");
                var pack=(CallbackPack)bindingKinds.get(d);
                var variable=required(single); annotations(variable,false);
                var declaration=required(variable.getDeclarationModel());
                if (declaration.isVariable() || !closed(declaration.getType(),variable).equals(new Logical(pack.element(),List.of())))
                    reject(variable,"Callback iterator requires its exact immutable element signature");
                Expr source;
                readingPack=true;
                try { source=localRead(d,input); } finally { readingPack=false; }
                bindingKinds.put(declaration,pack.element()); bind(declaration);
                var target=new Loop(nextLoop++); target.tracksExhaustion=true; loops.push(target);
                List<Statement> body;
                try { body=block(clause.getBlock()); } finally { loops.pop(); }
                var alternative=f.getElseClause()==null ? List.<Statement>of() : block(f.getElseClause().getBlock());
                return new Statement("pack",bind(declaration),pack.element(),source,body,alternative,loc(s),null,target);
            }
            boolean characters = linkedFormatHelpers && LinkedCharacterSpan.exact(input.getTypeModel(), unit);
            if (!(input instanceof Tree.RangeOp) || characters) {
                var sourceType=input.getTypeModel().resolveAliases();var applied=originalIterable==null?null:sourceType.getSupertype(originalIterable);
                var source = expr(input);
                if (linkedMapItems && (source.type().equals(LinkedTypeParameterMaps.SEQUENTIAL)
                        || source.type().equals(LinkedMapRuntime.COLLECTION))) {
                    var element = LinkedMapItems.traversalElement(sourceType, unit);
                    if (element != null) return linkedMapTraversal(f, single, input, source, element);
                }
                if (linkedTypeParameterMaps && source.type().equals(LinkedTypeParameterMaps.SEQUENTIAL)) {
                    var parameter = LinkedTypeParameterMaps.sequenceElement(sourceType, unit);
                    if (parameter != null) return linkedMapTraversal(f, single, input, source, parameter);
                }
                if (linkedModulesGetter != null && source.type().equals(LinkedDeclarationContainers.SEQUENTIAL))
                    return linkedMapTraversal(f, single, input, source, LinkedDeclarationContainers.sequenceElement(sourceType, unit));
                if (linkedInternalMap && (source.type().equals(LinkedMapRuntime.MAP)
                        || source.type().equals(LinkedMapRuntime.COLLECTION) || source.type().equals(LinkedKeyViews.SET)))
                    return linkedMapTraversal(f, single, input, source, applied.getTypeArgumentList().getFirst());
                boolean sourceFloat = floatStreams != null && floatStreams.iterable(input, linkedIterable) != null;
                boolean publicFloats = linkedFloatArray && (source.type().equals(LinkedFloatArray.CARRIER)
                        || LinkedIterable.floatTransport(source.type()) || sourceFloat);
                if (publicFloats) return linkedFloatTraversal(f, single, input, source);
                boolean builder = linkedBuilder && LinkedStringBuilder.exact(sourceType, unit);
                if (builder || characters || linkedFloatParser && LinkedString.exact(sourceType, unit)) {
                    if (single == null) reject(iterator, "Character traversal requires one immutable Character binding");
                    var declaration = single.getDeclarationModel();
                    annotations(single, false);
                    if (declaration.isVariable() || !declaration.getType().isExactly(unit.getCharacterType()))
                        reject(single, "Character traversal requires one immutable Character binding");
                    bindingKinds.put(declaration, Kind.CHARACTER);
                    var binding = bind(declaration);
                    consume(source, characters ? LinkedCharacterSpan.CARRIER : builder ? LinkedStringBuilder.CARRIER : Kind.STRING, input);
                    Expr cursor = builder || characters
                            ? new RuntimeMemberCall(LinkedString.CURSOR, source, "iterator", List.of(), loc(input))
                            : new RuntimeCall(LinkedString.CURSOR, LanguageRuntime.STRING, "iterator", List.of(source), loc(input));
                    var target = new Loop(nextLoop++);
                    target.tracksExhaustion = true;
                    target.next = "next";
                    target.finished = new Reference(LanguageRuntime.SINGLETON);
                    loops.push(target);
                    List<Statement> body;
                    try { body = block(clause.getBlock()); } finally { loops.pop(); }
                    var alternative = f.getElseClause() == null ? List.<Statement>of() : block(f.getElseClause().getBlock());
                    return new Statement("stream", binding, Kind.CHARACTER, cursor, body, alternative, loc(f), null, target);
                }
                if (publicIntegerSequence(source.type())) reject(input, "Public Tuple traversal requires an explicit iterator pull");
                var sequence = sequenceShape(sourceType, source);
                boolean range = integerSpan != null && (integerRangeCarrier(sourceType) || provenExpandedRange(input))
                        && (source.type().equals(IntegerSpanLowering.RANGE) || source.type().equals(RANGE_OR_EMPTY));
                if(applied==null || !range && !admittedTraversalSource(sourceType, source))
                    reject(input,"Traversal requires an exact admitted Iterable source");
                boolean bottom = sequence != null && sequence.element().isNothing();
                if (!bottom && !range) streamApplication(applied,input);
                var element = applied.getTypeArgumentList().getFirst();
                var payload = bottom ? Kind.BOTTOM : streamElement(element,input);
                if(numeric(payload))nativeViews.computeIfAbsent(payload,k->Collections.newSetFromMap(new IdentityHashMap<>()));
                var iteratorSlot = source.type().equals(ARRAY) ? ArrayOwner.ITERATOR
                        : range ? bind(integerSpan.iterator())
                        : memberBinding(originalIterable.getDirectMember("iterator", null, false));
                var iteratorValue=new MemberCall(references.get(originalIterator),source,iteratorSlot,List.of(),loc(input));
                String binding;
                var body = new ArrayList<Statement>();
                if (single != null) {
                    annotations(single, false);
                    var declaration = single.getDeclarationModel();
                    var checked = declaration.getType();
                    if (declaration.isVariable() || !(hasEntryOwner(element) ? sameEntryType(checked, element) : checked.isExactly(element)))
                        reject(single, "Stream loop requires its exact immutable element");
                    bindingKinds.put(declaration, payload);
                    binding = bind(declaration);
                } else {
                    var pattern = ((Tree.PatternIterator) iterator).getPattern();
                    binding = "$s" + nextSnapshot++;
                    var saved = new LocalRead(payload, binding, loc(pattern));
                    if (pattern instanceof Tree.KeyValuePattern keyed) {
                        addEntryBindings(body, keyed, element, saved);
                    } else {
                        var bindings = plainPairBindings(pattern);
                        var positions = streamPairPositions(element, unit);
                        if (bindings.isEmpty() || positions == null || payload != FIXED_TUPLE)
                            reject(pattern, "Tuple traversal requires two plain immutable names and an exact fixed-pair stream");
                        addTupleBindings(body, bindings, positions, saved, null, "Tuple traversal");
                    }
                }
                var target=new Loop(nextLoop++);target.tracksExhaustion=true;target.next=memberBinding(originalIterator.getDirectMember("next",null,false));target.finished=finishedSingleton(f);
                loops.push(target);
                try {body.addAll(block(clause.getBlock()));}finally{loops.pop();}
                var alternative=f.getElseClause()==null?List.<Statement>of():block(f.getElseClause().getBlock());
                return new Statement("stream",binding,payload,iteratorValue,body,alternative,loc(f),null,target);
            }
            if (!(input instanceof Tree.RangeOp)) reject(f,"Only direct integer ranges or listed callback traversal are executable");
            if (single == null) reject(iterator, "Tuple traversal requires an exact fixed-pair stream");
            var range = (Tree.RangeOp)input;
            var type = required(range.getTypeModel()).resolveAliases();
            if (required(type.getDeclaration()) != unit.getRangeDeclaration()
                    || type.getTypeArgumentList().size() != 1
                    || !required(type.getTypeArgumentList().getFirst()).isExactly(unit.getIntegerType()))
                reject(range, "Executable span requires genuine Range<Integer>");
            var variable = required(single);
            annotations(variable, false);
            var declaration = required(variable.getDeclarationModel());
            if (declaration.isVariable()) reject(variable, "Range iterator must be immutable");
            if (!required(declaration.getType()).resolveAliases().isExactly(unit.getIntegerType()))
                reject(variable, "Range iterator must be Integer, not a broader carrier");
            bindingKinds.put(declaration, Kind.INTEGER);
            var trim = selectedSequenceBody() && owner == sequences.list().declaration()
                    ? sequences.trims().stream().flatMap(body -> body.ranges().stream())
                        .filter(verified -> verified.syntax() == range).findFirst().orElse(null)
                    : null;
            IntegerSpan span;
            if (trim == null) {
                if (f.getElseClause() != null) reject(f,"Literal Integer spans do not support loop else");
                long first = endpoint(range.getLeftTerm());
                long last = endpoint(range.getRightTerm());
                if (BigInteger.valueOf(last).subtract(BigInteger.valueOf(first)).abs()
                        .compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0)
                    reject(range, "Integer span endpoint distance exceeds Long.MAX_VALUE");
                span = new IntegerSpan(new IntegerLiteral(first, loc(range.getLeftTerm())),
                        new IntegerLiteral(last, loc(range.getRightTerm())), first <= last, bind(declaration));
            } else {
                span = new IntegerSpan(expr(range.getLeftTerm()), expr(range.getRightTerm()), !trim.reverse(), bind(declaration));
            }
            var target = new Loop(nextLoop++);
            target.tracksExhaustion = f.getElseClause() != null;
            loops.push(target);
            List<Statement> body;
            try {
                body = block(clause.getBlock());
            } finally { loops.pop(); }
            var alternative = f.getElseClause() == null ? List.<Statement>of() : block(f.getElseClause().getBlock());
            return new Statement("span", null, null, null, body, alternative, loc(s), List.of(), target, span);
        }
        reject(s, "Unsupported JVM scalar statement: " + s.getNodeType());
        throw new AssertionError();
    }
    private Map<Tree.Term, LocalRead> assertionReads;

    private record AssertionSource(String prefix, List<String> texts) {}

    private boolean knownFalseAssertion(Tree.Assertion assertion) {
        var conditions = assertion.getConditionList().getConditions();
        return conditions.size() == 1 && conditions.getFirst() instanceof Tree.BooleanCondition condition
                && ungroup(condition.getExpression().getTerm()) instanceof Tree.BaseMemberExpression value
                && value.getDeclaration() == unit.getLanguageModuleDeclaration("false");
    }

    private List<Statement> sourceAssertion(Tree.Assertion assertion) {
        return sourceAssertion(assertion, false);
    }
    private List<Statement> sourceAssertion(Tree.Assertion assertion, boolean terminal) {
        var list = assertion.getConditionList();
        var conditions = list.getConditions();
        var source = originalNothing != null && current == originalNothing.unit()
                ? originalNothing.sourceText() : required(sourceTexts.get(current.sourceName()));
        var texts = conditions.stream()
                .map(condition -> source.substring(condition.getStartIndex(), condition.getEndIndex())
                        .replace("\r\n", "\n").replace('\r', '\n'))
                .toList();
        var description = assertion.getAnnotationList().getAnonymousAnnotation();
        var prefix = description == null ? "Assertion failed" : "Assertion failed: " + string(description.getStringLiteral()).value();
        var message = new AssertionSource(prefix, texts);
        var checks = new ArrayList<Statement>();
        for (int failed = 0; failed < conditions.size(); failed++) {
            var condition = conditions.get(failed);
            if (condition instanceof Tree.BooleanCondition bool)
                booleanAssertion(list, message, failed, bool, checks, terminal);
            else
                bindingAssertion(assertion, message, failed, condition, checks);
        }
        return checks;
    }

    private void booleanAssertion(Tree.ConditionList list, AssertionSource message, int failed,
            Tree.BooleanCondition condition, List<Statement> checks, boolean terminal) {
        var operands = assertionOperands(condition);
        var snapshots = new IdentityHashMap<Tree.Term, LocalRead>();
        for (var operand : operands) {
            var value = expr(operand);
            scalarValue(value, operand);
            var name = "$s" + nextSnapshot++;
            snapshots.put(operand, new LocalRead(value.type(), name, loc(operand)));
            checks.add(stmt("local", name, value.type(), value, List.of(), List.of(), operand));
        }
        var previous = assertionReads;
        assertionReads = snapshots;
        Expr test;
        try {
            test = expr(condition.getExpression());
        } finally {
            assertionReads = previous;
        }
        consume(test, Kind.BOOLEAN, condition);
        checks.add(assertionGuard(list, message, failed, test, operands.stream().map(snapshots::get).toList(), terminal));
    }

    private void bindingAssertion(Tree.Assertion assertion, AssertionSource message, int failed,
            Tree.Condition condition, List<Statement> checks) {
        var scope = assertion.getScope();
        while (scope instanceof ConditionScope) scope = scope.getScope();
        if (scope instanceof ClassOrInterface)
            reject(condition, "Assertion binding requires a local binding in an executable block");
        var list = assertion.getConditionList();
        if (condition instanceof Tree.ExistsCondition exists) {
            var variable = (Tree.Variable) exists.getVariable();
            var input = variable.getSpecifierExpression().getExpression();
            if (integerParser == null && (!nullableString(input.getTypeModel().resolveAliases(), unit)
                    || !variable.getDeclarationModel().getType().isExactly(unit.getStringType())))
                reject(condition, "Exists assertion requires an exact String? input and a checked String binding");
            var capture = existsCapture(exists);
            var raw = new LocalRead(capture.value().type(), capture.binding(), loc(input));
            checks.add(stmt("local", capture.binding(), raw.type(), capture.value(), List.of(), List.of(), input));
            checks.add(assertionGuard(list, message, failed, new PresentExpr(raw, loc(condition)), List.of(), false));
            if (integerParser != null) {
                var binding = variable.getDeclarationModel();
                bindingKinds.put(binding, capture.view());
                checks.add(stmt("local", bind(binding), capture.view(), captureValue(raw, capture.view(), variable),
                        List.of(), List.of(), variable));
            }
        } else {
            var is = (Tree.IsCondition) condition;
            var variable = (Tree.Variable) is.getVariable();
            var input = variable.getSpecifierExpression().getExpression();
            var domain = ModelUtil.union(List.of(unit.getIntegerType(), unit.getStringType()), unit);
            if (!input.getTypeModel().isExactly(domain)
                    || !is.getType().getTypeModel().isExactly(unit.getIntegerType())
                    || !variable.getDeclarationModel().getType().isExactly(unit.getIntegerType()))
                reject(condition, "Is assertion requires an exact Integer|String input and a checked Integer binding");
            var capture = isCapture(is);
            var raw = new LocalRead(capture.value().type(), capture.binding(), loc(input));
            checks.add(stmt("local", capture.binding(), raw.type(), capture.value(), List.of(), List.of(), input));
            checks.add(assertionGuard(list, message, failed, capture.test(), List.of(), false));
            checks.add(stmt("local", bind(variable.getDeclarationModel()), Kind.INTEGER,
                    captureValue(raw, Kind.INTEGER, variable), List.of(), List.of(), variable));
        }
    }

    private Statement assertionGuard(Tree.ConditionList list, AssertionSource source, int failed, Expr test,
            List<LocalRead> operands, boolean terminal) {
        var condition = list.getConditions().get(failed);
        var parts = new ArrayList<Expr>();
        parts.add(string(source.prefix(), list));
        for (int i = 0; i < source.texts().size(); i++) {
            var state = i < failed ? "unviolated" : i == failed ? "violated" : "untested";
            parts.add(new LineSeparator(loc(condition)));
            parts.add(string("\t" + state + " " + source.texts().get(i), list.getConditions().get(i)));
        }
        if (condition instanceof Tree.IsCondition) {
            // String is the only failing case of the admitted Integer|String test.
            parts.add(new LineSeparator(loc(condition)));
            parts.add(string("\t\texpression has type ceylon.language::String which is not a subtype of ceylon.language::Integer", condition));
        }
        appendAssertionOperands(parts, operands, condition);
        var message = new StringTemplate(parts, loc(condition));
        var error = new ConstructExpr(Kind.ERASED, LanguageRuntime.ASSERTION_ERROR, List.of(message), loc(condition));
        var raise = stmt("throw", null, null, error, List.of(), List.of(), condition);
        if (terminal) {
            if (!(test instanceof BooleanLiteral literal) || literal.value())
                throw new IllegalStateException("Terminal assertion requires checked literal false");
            return raise;
        }
        var guard = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, test, loc(condition));
        return stmt("if", null, null, guard, List.of(raise), List.of(), condition);
    }

    private static List<Tree.Term> assertionOperands(Tree.BooleanCondition condition) {
        var term = assertionTerm(condition);
        if (term instanceof Tree.WithinOp within)
            return List.of(within.getLowerBound().getTerm(), within.getTerm(), within.getUpperBound().getTerm());
        if (term instanceof Tree.EqualityOp || term instanceof Tree.ComparisonOp) {
            var binary = (Tree.BinaryOperatorExpression) term;
            return List.of(binary.getLeftTerm(), binary.getRightTerm());
        }
        return List.of();
    }

    private void appendAssertionOperands(List<Expr> parts, List<LocalRead> values, Node condition) {
        if (values.isEmpty()) return;
        var labels = values.size() == 2 ? List.of("left-hand", "right-hand") : List.of("left-hand", "middle", "right-hand");
        for (int i = 0; i < values.size(); i++) {
            var value = values.get(i);
            parts.add(new LineSeparator(loc(condition)));
            parts.add(string("\t\t" + labels.get(i) + " expression is ", condition));
            parts.add(value.type() == Kind.BYTE ? nativeOperation("toString", value, List.of(), Kind.STRING, condition) : value);
        }
        if (values.size() != 2) return;
        var left = values.getFirst();
        var right = values.getLast();
        if (left.type() == right.type() && left.type() != Kind.BOOLEAN) return;
        var detail = new StringTemplate(List.of(string("", condition), new LineSeparator(loc(condition)),
                string("\t\tleft-hand expression has type ceylon.language::", condition), assertionTypeName(left, condition),
                new LineSeparator(loc(condition)), string("\t\tright-hand expression has type ceylon.language::", condition),
                assertionTypeName(right, condition)), loc(condition));
        if (left.type() == Kind.BOOLEAN && right.type() == Kind.BOOLEAN) {
            var same = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.EQUAL, left, right, loc(condition));
            parts.add(new SelectExpr(Kind.STRING, same, string("", condition), detail, loc(condition)));
        } else parts.add(detail);
    }

    private Expr assertionTypeName(LocalRead value, Node condition) {
        if (value.type() == Kind.BOOLEAN)
            return new SelectExpr(Kind.STRING, value, string("true", condition), string("false", condition), loc(condition));
        return string(switch ((Scalar) value.type()) {
            case BYTE -> "Byte";
            case FLOAT -> "Float";
            case INTEGER -> "Integer";
            case STRING -> "String";
            default -> throw new IllegalStateException("Unexpected assertion operand carrier: " + value.type());
        }, condition);
    }

    private Statement sequenceAssertion(Expr failed, String text, Node source) {
        var message = new StringLiteral("Assertion failed\n\tviolated " + text,loc(source));
        var error = new ConstructExpr(Kind.ERASED,"ceylon.language.AssertionError",List.of(message),loc(source));
        return stmt("if",null,null,failed,List.of(stmt("throw",null,null,error,List.of(),List.of(),source)),List.of(),source);
    }
    private final Deque<List<Runnable>> viewScopes = new ArrayDeque<>();
    private void view(Tree.Variable variable, Capture capture, Kind kind) {
        var d = required(variable.getDeclarationModel());
        if (capture.test() instanceof CaseTest test) {
            var type = d.getType();
            boolean checked = capture.value().type().equals(RANGE_OR_EMPTY)
                    ? kind.equals(IntegerSpanLowering.RANGE)
                        ? integerSpan.integerRange(type) || integerSpan.expandedIntegerRange(type)
                            || test.tested().equals(EMPTY_SEQUENCE) && integerSpan.integerRangeOrEmpty(type)
                        : kind.equals(SEQUENTIAL) && type.isSubtypeOf(unit.getEmptyType())
                    : guardViewKind(type, test, variable).equals(kind);
            if (!checked) reject(variable, "Type guard binding requires the checked exact case or complement");
        }
        if (kind == Kind.STRING && (scalar(d.getType(), variable) != Kind.STRING || d.hasUncheckedNullType()))
            reject(variable, "Present exists binding must be non-null scalar String");
        // Synthetic null views can be Nothing+unchecked. Only the originating
        // admitted condition authorizes this representation, never the type alone.
        if (!viewScopes.isEmpty()) {
            var previousBinding = bindings.get(d);
            var previousKind = bindingKinds.get(d);
            viewScopes.peek().add(() -> {
                if (previousBinding == null) bindings.remove(d); else bindings.put(d, previousBinding);
                if (previousKind == null) bindingKinds.remove(d); else bindingKinds.put(d, previousKind);
            });
        }
        bindings.put(d, capture.test()!=null?capture.binding()+"$view":capture.binding());
        bindingKinds.put(d, kind);
    }
    private Capture capture(Tree.ConditionList list) {
        if (list.getConditions().size() != 1)
            reject(list, "Requires exactly one Boolean or positive exists condition");
        if (list.getConditions().getFirst() instanceof Tree.NonemptyCondition nonempty) {
            if (!(nonempty.getVariable() instanceof Tree.Variable variable)) {
                reject(nonempty,"Nonempty requires a sequence binding");
                throw new AssertionError();
            }
            var expression = required(variable.getSpecifierExpression()).getExpression();
            if (linkedArraySequenceSlices != null && linkedArraySequenceSlices.viewGuard(nonempty)) {
                var value = expr(expression);
                var name = "$s" + nextSnapshot++;
                var read = new LocalRead(value.type(), name, loc(nonempty));
                var test = new CaseTest(read, LinkedArraySequenceSlices.SPAN_VIEWS, false, loc(nonempty));
                var result = new Capture(name, value, LinkedSingleton.OPTIONAL_SEQUENCE, value.type(), test);
                view(variable, result, result.view());
                captures.put(list, result);
                return result;
            }
            if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(expression.getTypeModel())) {
                var value = expr(expression);
                var name = "$s" + nextSnapshot++;
                var range = IntegerSpanLowering.RANGE;
                var test = new CaseTest(new LocalRead(RANGE_OR_EMPTY, name, loc(nonempty)), range, nonempty.getNot(), loc(nonempty));
                var result = new Capture(name, value, nonempty.getNot() ? SEQUENTIAL : range,
                        nonempty.getNot() ? range : SEQUENTIAL, test);
                view(variable, result, result.view());
                captures.put(list, result);
                return result;
            }
            if (sequenceShape(expression.getTypeModel()) == null) reject(nonempty,"Nonempty requires an exact sequence");
            var value = expr(expression);
            if (LinkedEmptyOrSingleton.RESULT.equals(value.type()))
                reject(nonempty, "The public optional sequence supports the exact Empty case test");
            var name = "$s" + nextSnapshot++;
            var test = new CaseTest(new LocalRead(SEQUENTIAL,name,loc(nonempty)), nonemptySequenceCarrier(),nonempty.getNot(),loc(nonempty));
            var result = new Capture(name,value,SEQUENTIAL,SEQUENTIAL,test);
            view(variable,result,SEQUENTIAL);
            captures.put(list,result);
            return result;
        }
        if(list.getConditions().getFirst() instanceof Tree.IsCondition is) {
            var captured = isCapture(is);
            captures.put(list, captured);
            return captured;
        }
        return list.getConditions().getFirst() instanceof Tree.ExistsCondition e ? existsCapture(e,list) : null;
    }
    private List<Capture> cursorCaptures(Tree.ConditionList list) {
        var next = originalIterator == null ? null : originalIterator.getDirectMember("next", null, false);
        var snapshots = new ArrayList<Capture>(2);
        for (var condition : list.getConditions()) {
            var is = (Tree.IsCondition) condition;
            if (is == adjacentHead) {
                snapshots.add(isCapture(is));
                continue;
            }
            var variable = (Tree.Variable) is.getVariable();
            var pull = ungroup(variable.getSpecifierExpression().getExpression());
            if (is.getType().getTypeModel().getDeclaration() != unit.getLanguageModuleDeclaration("Finished")
                    || !(pull instanceof Tree.InvocationExpression call)
                    || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                    || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                    || call.getPositionalArgumentList() == null || call.getNamedArgumentList() != null
                    || !call.getPositionalArgumentList().getPositionalArguments().isEmpty()
                    || next == null || !memberRoots.containsKey(member.getDeclaration())
                    || root(member.getDeclaration()) != next)
                reject(is, "Ordered cursor bindings require direct Iterator.next() pulls and !is Finished");
            snapshots.add(isCapture(is));
        }
        return snapshots;
    }
    private Capture isCapture(Tree.IsCondition is) {
        if(!(is.getVariable() instanceof Tree.Variable))
            reject(is,"Type guard requires a simple value binding");
        var variable=(Tree.Variable)is.getVariable();
        var expression=required(variable.getSpecifierExpression()).getExpression();
        var value=expr(expression);
        if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(expression.getTypeModel()))
            value = boundary(value, RANGE_OR_EMPTY, is);
        var tested=is.getType().getTypeModel();
        var name="$s"+nextSnapshot++;
        var snapshot=new LocalRead(value.type(),name,loc(is));
        var test=exactCaseTest(snapshot,expression.getTypeModel(),tested,is.getNot(),is);
        Kind matching, complement;
        if (value.type().equals(RANGE_OR_EMPTY)) {
            boolean range = integerSpan.integerRange(tested);
            matching = range ? IntegerSpanLowering.RANGE : SEQUENTIAL;
            complement = range ? SEQUENTIAL : IntegerSpanLowering.RANGE;
        } else {
            matching = guardViewKind(tested, test, is);
            complement = value.type() instanceof NextResult next ? next.element()
                    : guardViewKind(expression.getTypeModel().minus(tested), test, is);
        }
        Kind present=is.getNot()?complement:matching;
        Kind other=is.getNot()?matching:complement;
        if (numeric(present) && !runtimeNumericResult(value.type()) && runtimeUnionBox(value.type()) != present)
            nativeViews.computeIfAbsent(present,k->Collections.newSetFromMap(new IdentityHashMap<>()));
        var captured=new Capture(name,value,present,other,test);
        view(variable,captured,present);
        return captured;
    }
    private Capture existsCapture(Tree.ExistsCondition e,Tree.ConditionList list) {
        var captured=existsCapture(e);
        captures.put(list,captured);
        return captured;
    }
    private Capture existsCapture(Tree.ExistsCondition e) {
        if (e.getNot() || !(e.getVariable() instanceof Tree.Variable))
            reject(e, "Requires one positive exists binding");
        var variable = (Tree.Variable)e.getVariable();
        var input = required(variable.getSpecifierExpression()).getExpression();
        var value = expr(input);
        Kind present;
        if (value.type().equals(OPTIONAL_FIXED_TUPLE)) {
            var checked = optionalTuplePresent(specializedType(input.getTypeModel()), unit);
            if (checked == null || !specializedType(variable.getDeclarationModel().getType()).isExactly(checked))
                reject(variable, "Exists binding must narrow to its exact checked fixed Tuple");
            present = FIXED_TUPLE;
        }
        else if(value.type() instanceof OptionalReference optional)present=optional.element();
        else if (value.type() == ThrowableValue.OPTIONAL) present = ThrowableValue.PRESENT;
        else if(value.type() instanceof UnionValue union && union.nullable())present=new UnionValue(union.cases(),false,union.runtimeBox());
        else if(value.type() instanceof OptionalValue optional)present=optional.present();
        else if(value.type()==Kind.STRING || value.type()==Kind.NULLABLE_STRING)present=Kind.STRING;
        else if(value.type()==Kind.ERASED && (owner==originalIterable || selectedSequenceBody()) && openStreamPresent(variable.getDeclarationModel().getType()))
            present=Kind.ERASED;
        else if (value.type() instanceof ReductionValue reduction && selectedSequenceBody())
            present = new ReductionValue(reduction.result(), reduction.element(), false);
        else { reject(e,"exists requires an admitted nullable value");throw new AssertionError(); }
        var name="$s"+nextSnapshot++;
        Capture captured;
        if (!(present instanceof ReductionValue) && !scalar(variable.getDeclarationModel().getType(),variable).equals(present))
            reject(variable,"Exists binding must narrow to its exact present type");
        if(value.type() instanceof OptionalValue || value.type() instanceof UnionValue || value.type() instanceof ReductionValue
                || value.type().equals(OPTIONAL_FIXED_TUPLE)) {
            captured=new Capture(name,value,present,Kind.NULL,new PresentExpr(new LocalRead(value.type(),name,loc(e)),loc(e)));
        } else captured=new Capture(name,value,present);
        view(variable, captured, present);
        return captured;
    }
    private boolean possiblyNull(Expr value) {
        return value.type() == Kind.NULLABLE_STRING || value.type() == Kind.NULL
            || value.type() instanceof OptionalReference || value.type() instanceof OptionalValue
            || value.type() == ThrowableValue.OPTIONAL
            || value.type() instanceof UnionValue union && union.nullable();
    }
    private void nonNull(Expr value, Node n) {
        if(value.type() instanceof OptionalValue)reject(n,"Optional scalar requires nullable storage or exists narrowing");
        if (value.type() == ThrowableValue.OPTIONAL) reject(n, "Optional Throwable requires nullable storage or exists narrowing");
        if (possiblyNull(value)) reject(n, "Possibly-null text requires nullable storage or exists narrowing; implicit null fences are unsupported");
    }
    /** Invocation-local source reachability only; never follows implicit runtime supertypes. */
    private Set<Declaration> ancestry(Declaration declaration) {
        var seen = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var pending = new ArrayDeque<Declaration>();
        pending.add(declaration);
        while (!pending.isEmpty()) {
            var next = pending.removeLast();
            if (seen.add(next))
                for (var parent : parents.getOrDefault(next, List.of()))
                    if (references.containsKey(parent)) pending.add(parent);
        }
        return seen;
    }
    private boolean unionContains(UnionValue union, Kind input) {
        if(input instanceof UnionValue other)
            return union.cases().containsAll(other.cases()) && (!other.nullable() || union.nullable());
        if(input==Kind.NULLABLE_STRING)return union.nullable() && union.cases().contains(Kind.STRING);
        if(input instanceof OptionalReference optional)return union.nullable() && union.cases().contains(optional.element());
        if(input instanceof OptionalValue optional)return union.nullable() && union.cases().contains(optional.present());
        return input==Kind.NULL?union.nullable():union.cases().contains(input);
    }
    private void consume(Expr value, Kind expected, Node n) {
        if (LinkedCallable.binary(expected) && expected.equals(value.type())) return;
        if (linkedFloatIndexed && floatListTransport(value.type(), expected)) return;
        if (linkedIterable != null && linkedIterableTransport(value.type(), expected)) return;
        if (emptyRepresentationChange(value.type(), expected) || linkedEmptySequence && (widensPublicSequence(value.type(), expected)
                || value.type().equals(expected) && (publicSequence(expected) || publicIntegerCursor(expected))))
            return;
        if (entryApplications.containsKey(value.type()) || entryApplications.containsKey(expected)) {
            var payload = expected instanceof NextResult next ? next.element() : expected;
            if (!value.type().equals(payload)) reject(n, "Entry requires an exact checked carrier");
            return;
        }
        if(value.type()==Kind.NULL && expected==Kind.NULL)return;
        if (selectedSequenceBody() && value.type() == Kind.NULL && expected == Kind.ERASED) return;
        if(expected instanceof UnionValue union && unionContains(union,value.type()))return;
        if(expected instanceof DefaultedElement replacement) {
            if(value.type().equals(expected) || value.type().equals(replacement.fallback())
                    || value.type().equals(replacement.present())) return;
            consume(value,replacement.present(),n);
            return;
        }
        if(expected instanceof ReductionValue reduction) {
            if(value.type().equals(reduction.result()) || value.type().equals(reduction.element())
                    || value.type()==Kind.NULL && (reduction.absent() || nullableStreamResult(reduction.element()))
                    || value.type() instanceof ReductionValue other && other.result().equals(reduction.result())
                        && other.element().equals(reduction.element()) && (!other.absent() || reduction.absent()))return;
            consume(value,reduction.element(),n);
            return;
        }
        if(expected instanceof NextResult result) {
            if (value.type() instanceof NextResult actual && actual.element().equals(result.element())
                    || value.type() instanceof Reference r && referenceModels.containsKey(r)
                    && ancestry(referenceModels.get(r)).contains(unit.getLanguageModuleDeclaration("Finished"))) return;
            consume(value,result.element(),n);return;
        }
        if(expected instanceof OptionalReference optional && (value.type()==Kind.NULL || value.type().equals(optional.element()) || value.type().equals(expected))) return;
        if (expected instanceof OptionalValue optional && (value.type()==Kind.NULL || value.type().equals(optional.present()) || value.type().equals(expected)
                || floatAbsence != null && REIFIED_FLOAT_BOX.equals(expected) && optionalFloat(value.type()))) return;
        if (expected instanceof ThrowableValue && (value.type() instanceof CaughtFailure
                || value.type() == expected || expected == ThrowableValue.OPTIONAL
                    && (value.type() == Kind.NULL || value.type() == ThrowableValue.PRESENT))) return;
        if (expected != Kind.NULLABLE_STRING) nonNull(value, n);
        if (expected == OBJECT && objectTransport(value.type())) return;
        if (expected == Identity.IDENTIFIABLE) {
            if (!identityValue(value)) reject(n, "Identifiable requires an admitted non-null source instance or proven parameter");
            return;
        }
        if (value.type() == FIXED_TUPLE) {
            if (expected == FIXED_TUPLE || tupleWidening(value.type(), expected)) return;
            reject(n, "Fixed Tuple requires a checked fixed shape or supported collection carrier");
        }
        if (expected == FIXED_TUPLE) reject(n, "Fixed Tuple requires a checked fixed shape");
        if (expected.equals(RANGE_OR_EMPTY) && (value.type().equals(RANGE_OR_EMPTY)
                || value.type().equals(IntegerSpanLowering.RANGE) || value.type().equals(SEQUENTIAL)))
            return; // The checked transport boundary admits only an exact Range or exact Empty.
        if (value.type().equals(RANGE_OR_EMPTY)) reject(n, "An integer Range requires exact Range<Integer>|[] transport");
        if (expected == Kind.ERASED && (value.type() == Kind.ERASED || value.type() instanceof Variable || value.type() instanceof Reference
                || value.type() == Kind.STRING)) return;
        if(value.type() instanceof Callable from && expected instanceof Callable to && from.defaultBit() && !to.defaultBit()
                && from.result().equals(to.result()) && from.parameters().equals(to.parameters())) return;
        if (value.type() instanceof Callable from && expected instanceof Callable to && rangedPrefix(from, to)) return;
        if (LinkedCallable.widens(value.type(), expected) || keyViews != null && LinkedKeyViews.widens(value.type(), expected)
                || linkedAppliedInterface && LinkedAppliedInterface.widens(value.type(), expected)
                || linkedTypeParameterMaps && LinkedTypeParameterMaps.widens(value.type(), expected)) return;
        boolean text = expected == Kind.NULLABLE_STRING && text(value);
        boolean upcast = numeric(value.type()) && expected instanceof Reference ref && nativeProtocol(referenceModels.get(ref));
        if (value.type() == Kind.CHARACTER && expected instanceof Reference ref && linkedCharacter != null)
            upcast = linkedCharacter.ownsReference(ref);
        if (value.type() instanceof Reference actual && expected instanceof Reference target) {
            var model = referenceModels.get(actual);
            upcast = model != null && ancestry(model).contains(referenceModels.get(target));
            if (!upcast && linkedCharacter != null && linkedCharacter.ownsReference(actual)
                    && linkedCharacter.ownsReference(target))
                upcast = ((ClassOrInterface) referenceModels.get(actual)).getType()
                        .getSupertype((ClassOrInterface) referenceModels.get(target)) != null;
        }
        if (!text && !upcast && value.type() != expected) reject(n, "Unsupported value carrier for scalar consumption: "+value.type()+" -> "+expected);
    }
    private Expr condition(Tree.ConditionList list) {
        if (list.getConditions().size() != 1 || !(list.getConditions().getFirst() instanceof Tree.BooleanCondition))
            reject(list, "Requires exactly one Boolean condition");
        return expr(((Tree.BooleanCondition)list.getConditions().getFirst()).getExpression());
    }
    private static int integerRadix(String text) {
        return text.startsWith("#") ? 16 : text.startsWith("$") ? 2 : 10;
    }
    private static BigInteger naturalValue(String text, int radix) {
        return new BigInteger(radix == 10 ? text : text.substring(1), radix);
    }
    private Expr integer(Tree.NaturalLiteral n, boolean immediateNegative) {
        String text = n.getText();
        int radix = integerRadix(text);
        BigInteger value = naturalValue(text, radix);
        BigInteger limit = radix == 10
                ? (immediateNegative ? BigInteger.ONE.shiftLeft(63) : BigInteger.valueOf(Long.MAX_VALUE))
                : BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE);
        if (value.compareTo(limit) > 0) {
            diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.CODEGEN, "Integer literal exceeds JVM 64-bit range"));
            throw new Rejected();
        }
        if (immediateNegative) value = value.negate();
        return new IntegerLiteral(value.longValue(), loc(n));
    }
    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression e) term = e.getTerm();
        return term;
    }
    private long endpoint(Tree.Term term) {
        var shape = ungroup(required(term));
        if (shape instanceof Tree.PositiveOp || shape instanceof Tree.NegativeOp)
            shape = ungroup(((Tree.UnaryOperatorExpression)shape).getTerm());
        if (!(shape instanceof Tree.NaturalLiteral))
            reject(term, "Range endpoints require integer literals with at most one unary sign");
        if (!required(term.getTypeModel()).resolveAliases().isExactly(unit.getIntegerType()))
            reject(term, "Range endpoints must be Integer");
        // Lower the ORIGINAL shape, retaining immediate-negative-minimum rules:
        // -(9223372036854775808) must still fail, unlike (-9223372036854775808).
        return literalValue(expr(term));
    }
    private long literalValue(Expr e) {
        return switch (e) {
            case IntegerLiteral literal -> literal.value();
            case UnaryExpr unary -> {
                long value = literalValue(unary.operand());
                yield unary.operator() == UnaryOperator.NEGATIVE ? -value : value;
            }
            default -> throw new IllegalStateException("Validated endpoint did not lower to integer literal");
        };
    }
    private StringLiteral string(Tree.StringLiteral s) {
        return string(s.getText(), s);
    }
    private StringLiteral string(String value, Node s) {
        long bytes = value.chars().map(c -> c == 0 ? 2 : c <= 127 ? 1 : c <= 2047 ? 2 : 3).asLongStream().sum();
        if (bytes > 60000) reject(s, "String literal exceeds backend size limit (60000 modified UTF-8 bytes)");
        return new StringLiteral(value, loc(s));
    }

    Expr lowerFinishedGetter(VerifiedFinishedUnit finished) {
        current = finished.unit();
        libraryUnits.add(current);
        return string(finished.getterLiteral());
    }

    Map<String, JavaEmitter.Output> lowerRuntimeObjects(VerifiedLanguageSlice checked) {
        nativeNumbers = checked.nativeNumbers();
        var objects = new ArrayList<ObjectType>();
        var owners = new LinkedHashMap<Reference, SourceLibrarySymbols.DeclarationShape>();
        var implementations = new HashMap<String, SourceLibrarySymbols.Member>();
        var slots = new HashMap<String, String>();
        for (var selected : checked.runtimeObjects()) {
            current = selected.unit();
            unit = current.compilationUnit().getUnit();
            var implementation = selected.implementation();
            var model = implementation.getAnonymousClass();
            var ref = new Reference("$t" + references.size());
            references.put(model, ref);
            references.put(selected.header().getAnonymousClass(), ref);
            referenceModels.put(ref, model);
            parents.put(model, List.of());
            sourceOwners.add(model);
            objectString = unit.getObjectDeclaration().getDirectMember("string", null, false);
            for (var property : selected.properties()) {
                var value = property.getDeclarationModel();
                members.add(value);
                memberRoots.put(value, value);
                if (value.isNativeImplementation()) {
                    var header = ModelUtil.getNativeHeader(value);
                    members.add(header);
                    memberRoots.put(header, value);
                } else if (stringRefinement(value, unit)) registerString(model, value);
                syntax(property.getSpecifierOrInitializerExpression().getExpression(),
                        current.compilationUnit(), current.sourceName(), Set.of(), diagnostics);
            }
            trustedPlatform = selected.platform();
            trustedProperties = selected.properties();
            try {
                var object = objectType(implementation);
                objects.add(object);
                var name = implementation.getDeclarationModel().getName() + "_";
                var pkg = current.packageName();
                var binary = pkg + "." + name;
                owners.put(ref, new SourceLibrarySymbols.DeclarationShape(pkg, name, SourceLibrarySymbols.Shape.OBJECT,
                        true, current.sourceName(), List.of(), List.of(), List.of(), null));
                for (var property : selected.properties()) {
                    var value = property.getDeclarationModel();
                    var getter = SourceLibrarySymbols.getter(value.getName());
                    slots.put(memberBinding(value), getter);
                    implementations.put(bind(value), new SourceLibrarySymbols.Member(binary, getter, value.isShared(),
                            value.getName(), SourceLibrarySymbols.scalarGetter(propertyScalar(value, property)), List.of(),
                            binary, value.getName(), true));
                }
            } catch (Rejected ignored) {
                // The located diagnostic prevents emission of the incomplete object.
            } finally {
                trustedPlatform = Map.of();
                trustedProperties = null;
            }
        }
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return Map.of();
        var app = new ExpressionRegions().lower(new Application(List.of(), null, objects));
        return JavaEmitter.emitLibrary(app, new SourceLibrarySymbols.Linkage(owners, Map.of(), implementations, slots, false));
    }

    private Map<Declaration, org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member> trustedPlatform = Map.of();
    private List<Tree.AttributeDeclaration> trustedProperties;

    private Expr platformAccess(Tree.StaticMemberOrTypeExpression member, Tree.InvocationExpression call) {
        var target = trustedPlatform.get(member.getDeclaration());
        if (target == null || target.property() != (call == null)) return null;
        Expr receiver = null;
        if (!target.isStatic()) {
            if (member instanceof Tree.QualifiedMemberExpression qualified) receiver = expr(qualified.getPrimary());
            else reject(member, "Expected an instance receiver for " + target.key());
        }
        var actual = call == null ? List.<Expr>of() : arguments(call);
        if (actual.size() != target.parameterTypes().size()) reject(member, "JVM argument count mismatch for " + target.key());
        var result = switch (target.resultType()) {
            case "I", "J" -> Kind.INTEGER;
            case "D", "F" -> Kind.FLOAT;
            case "Ljava/lang/String;" -> Kind.STRING;
            default -> new Reference(target.resultType().substring(1, target.resultType().length() - 1).replace('/', '.'));
        };
        return new PlatformAccess(result, target, receiver, actual, loc(member.getIdentifier()));
    }

    List<ComparisonOwner> lowerComparison(VerifiedComparisonUnit comparison) {
        current = comparison.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        comparisonOwners.addAll(comparison.metadataOwners());
        syntax(current.compilationUnit(), current.sourceName(), comparison.metadata(), diagnostics);
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return List.of();
        registerReferenceDeclarations(List.of(current));
        registerReferenceParents();
        registerReferenceRefinements();
        var owners = new ArrayList<ComparisonOwner>();
        try {
            var base = comparison.base();
            owners.add(new ComparisonOwner(base.getDeclarationModel().getName(), objectType(base)));
            for (var singleton : comparison.cases())
                owners.add(new ComparisonOwner(singleton.getDeclarationModel().getName() + "_", objectType(singleton)));
        } catch (Rejected ignored) { /* Keep the located lowering diagnostic. */ }
        return owners;
    }

    ObjectType lowerComparable(VerifiedComparableUnit comparable, VerifiedComparisonUnit comparison) {
        current = comparable.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        libraryUnits.add(comparison.unit());
        comparableOwners.addAll(comparable.metadataOwners());
        originalComparable = comparable.declaration().getDeclarationModel();
        linkedComparable = originalComparable;
        selfProtocols.add(originalComparable);
        linkedComparison = comparison;
        syntax(current.compilationUnit(), current.sourceName(), comparable.metadata(), diagnostics);
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return null;
        registerReferenceDeclarations(List.of(current, comparison.unit()));
        registerReferenceParents();
        registerReferenceRefinements();
        bindComparableSlots(comparable);
        try {
            return objectType(comparable.declaration());
        } catch (Rejected ignored) {
            return null;
        }
    }

    ObjectType lowerNumber(List<VerifiedNumericUnit> protocols, VerifiedComparableUnit comparable,
            VerifiedComparisonUnit comparison) {
        registerCheckedNumeric(protocols, comparable, comparison, false);
        return lowerNumericInterface(protocols.stream().filter(protocol -> protocol.declaration().getName().equals("Number"))
                .findFirst().orElseThrow());
    }

    private VerifiedNumericUnit verifiedIntegral;
    private CheckedRuntimeAllocation checkedAllocation;

    void checkedAllocation(CheckedRuntimeAllocation allocation) {
        checkedAllocation = allocation;
    }

    void registerCheckedNumeric(List<VerifiedNumericUnit> protocols, VerifiedComparableUnit comparable,
            VerifiedComparisonUnit comparison, boolean export) {
        current = comparable.unit();
        unit = current.compilationUnit().getUnit();
        originalComparable = comparable.declaration().getDeclarationModel();
        linkedComparable = originalComparable;
        linkedComparison = comparison;
        linkedNumericProtocols = new LinkedNumericProtocols(true, export, true, false, export);
        selfProtocols.add(originalComparable);
        var units = new ArrayList<>(List.of(comparable.unit(), comparison.unit()));
        for (var protocol : protocols) {
            var model = protocol.declaration();
            if (linkedNumericProtocols.binaryName(model) == null) continue;
            arithmeticOwners.put(model.getName(), model);
            numericProtocols.add(model);
            selfProtocols.add(model);
            units.add(protocol.unit());
            comparableOwners.addAll(protocol.metadataOwners());
            if (export && model == model.getUnit().getLanguageModuleDeclaration("Binary")) {
                binaryUnit = protocol;
                originalBinary = model;
            }
            if (export && model == model.getUnit().getLanguageModuleDeclaration("Integral"))
                verifiedIntegral = protocol;
        }
        libraryUnits.addAll(units);
        registerReferenceDeclarations(units);
        registerReferenceParents();
        registerReferenceRefinements();
        for (var member : members) {
            if (member instanceof TypedDeclaration typed && linkedNumericProtocols.memberOwner(member) != null) {
                var allocated = checkedAllocation == null ? null : checkedAllocation.member(member);
                bindings.put(member, allocated == null ? LinkedNumericProtocols.javaName(typed) : allocated.member());
            }
        }
        if (export) bindings.put(objectString, "getString");
    }

    ObjectType lowerNumericInterface(VerifiedNumericUnit protocol) {
        current = protocol.unit();
        unit = current.compilationUnit().getUnit();
        syntax(current.compilationUnit(), current.sourceName(), protocol.metadata(), diagnostics);
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return null;
        try {
            return objectType((Tree.InterfaceDefinition) protocol.metadataOwners().getFirst());
        } catch (Rejected ignored) {
            return null;
        }
    }

    Expr lowerNumericDefault(Tree.ValueParameterDeclaration syntax) {
        var value = (Tree.AttributeDeclaration) syntax.getTypedDeclaration();
        return expr(value.getSpecifierOrInitializerExpression().getExpression());
    }

    private void bindComparableSlots(VerifiedComparableUnit comparable) {
        for (var member : comparable.declaration().getInterfaceBody().getStatements()) {
            var declaration = ((Tree.MethodDeclaration)member).getDeclarationModel();
            var allocated = checkedAllocation == null ? null : checkedAllocation.member(declaration);
            bindings.put(declaration, allocated == null ? declaration.getName() : allocated.member());
        }
    }

    record LoweredIntegerParser(Map<Declaration, Function> methods, Map<Declaration, List<Function>> defaults,
                                List<JavaEmitter.CheckedStaticField> fields) {}

    LoweredIntegerParser lowerIntegerParser(IntegerParserRuntimeProduct.Checked parser, VerifiedNativeNumbers numbers,
                                             boolean formatter) {
        integerFormatter = formatter;
        integerParser = parser;
        current = parser.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        nativeNumbers = numbers;
        linkedIntegerParser = true;
        linkedCharacter = new LinkedCharacter(unit);
        linkBooleanRuntime(unit);
        var methods = new LinkedHashMap<Declaration, Function>();
        var defaults = new LinkedHashMap<Declaration, List<Function>>();
        var fields = new ArrayList<JavaEmitter.CheckedStaticField>();
        for (var syntax : parser.declarations()) {
            var declaration = syntax.getDeclarationModel();
            bindings.put(declaration, declaration.getName());
            if (syntax instanceof Tree.AnyMethod) functions.add(declaration);
        }
        try {
            for (var syntax : parser.declarations()) {
                var model = syntax.getDeclarationModel();
                if (syntax instanceof Tree.AnyMethod method) {
                    var lowered = new ExpressionRegions().function(function(method));
                    methods.put(model, lowered);
                    var parameters = method.getParameterLists().getFirst().getParameters();
                    var providers = new ArrayList<Function>();
                    for (int position = 0; position < parameters.size(); position++) {
                        var parameter = parameters.get(position);
                        if (!parameter.getParameterModel().isDefaulted()) continue;
                        var attribute = (Tree.AttributeDeclaration) ((Tree.ValueParameterDeclaration) parameter).getTypedDeclaration();
                        var checkedDefault = attribute.getSpecifierOrInitializerExpression().getExpression();
                        var result = lowered.parameters().get(position).type();
                        var value = expr(checkedDefault);
                        consume(value, result, checkedDefault);
                        var provider = new Function(model.getName() + "$" + parameter.getParameterModel().getName(), result,
                                lowered.parameters().subList(0, position),
                                List.of(stmt("return", null, result, boundary(value, result, checkedDefault), List.of(), List.of(), checkedDefault)),
                                loc(checkedDefault), BodyKind.IMPLEMENTED, null);
                        providers.add(new ExpressionRegions().function(provider));
                    }
                    if (!providers.isEmpty()) defaults.put(model, List.copyOf(providers));
                } else if (syntax instanceof Tree.AttributeDeclaration attribute) {
                    var initializer = attribute.getSpecifierOrInitializerExpression().getExpression();
                    var value = expr(initializer);
                    consume(value, Kind.INTEGER, initializer);
                    fields.add(new JavaEmitter.CheckedStaticField(model.getName(), Kind.INTEGER, value));
                }
            }
            return new LoweredIntegerParser(methods, defaults, fields);
        } catch (Rejected ignored) {
            return null;
        }
    }

    private boolean formatterStream(Type type) {
        var applied = type.getSupertype(unit.getIterableDeclaration());
        return applied != null && (applied.getTypeArgumentList().getFirst().isExactly(unit.getCharacterType())
                || applied.getTypeArgumentList().getFirst().isNothing());
    }

    private Expr integerParserExpression(Tree.Term term) {
        if (integerFormatter && term instanceof Tree.Exists exists) {
            return new PresentExpr(expr(exists.getTerm()), loc(term));
        }
        if (integerFormatter && term instanceof Tree.SequenceEnumeration sequence
                && sequence.getSequencedArgument() == null && formatterStream(sequence.getTypeModel())) {
            return new RuntimeCall(IntegerFormatRuntimeProduct.STREAM, "ceylon.language.empty_", "get_", List.of(), loc(sequence));
        }
        if (integerFormatter && term instanceof Tree.QualifiedMemberExpression character
                && character.getDeclaration() == unit.getIntegerDeclaration().getDirectMember("character", null, false)) {
            return nativeOperation("getCharacter", expr(character.getPrimary()), List.of(), Kind.CHARACTER, character);
        }
        if (term instanceof Tree.BaseMemberExpression member && integerParser.constants().contains(member.getDeclaration()))
            return new RuntimeField(Kind.INTEGER, IntegerParserRuntimeProduct.INTERNAL, member.getDeclaration().getName(), loc(member));
        if (!(term instanceof Tree.QualifiedMemberExpression member) || !(member.getMemberOperator() instanceof Tree.MemberOp))
            return null;
        var declaration = member.getDeclaration();
        var string = unit.getStringDeclaration();
        if (declaration == string.getDirectMember("first", null, false))
            return integerParserStringRead(member, "getFirst", LinkedString.OPTIONAL_CHARACTER, List.of());
        if (declaration == string.getDirectMember("size", null, false))
            return integerParserStringRead(member, "getSize", Kind.INTEGER, List.of());
        if (member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                && receiver.getDeclaration() == unit.getLanguageModuleDeclaration("runtime")
                && (declaration.getName().equals("minIntegerValue") || declaration.getName().equals("maxIntegerValue"))
                && declaration == ((Value) receiver.getDeclaration()).getType().getDeclaration().getDirectMember(declaration.getName(), null, false)) {
            var runtime = new Reference("ceylon.language.runtime_");
            return new RuntimeMemberCall(Kind.INTEGER, new RuntimeCall(runtime, runtime.binding(), "get_", List.of(), loc(receiver)),
                    SourceLibrarySymbols.getter(declaration.getName()), List.of(), loc(member));
        }
        return null;
    }

    private Expr integerParserStringRead(Tree.QualifiedMemberExpression member, String slot, Kind result, List<Expr> args) {
        var receiver = expr(member.getPrimary());
        consume(receiver, Kind.STRING, member);
        var parameters = new ArrayList<Expr>();
        parameters.add(receiver);
        parameters.addAll(args);
        return new RuntimeCall(result, LanguageRuntime.STRING, slot, parameters, loc(member));
    }

    private Expr integerParserCall(Tree.InvocationExpression call) {
        var primary = ungroup(call.getPrimary());
        if (!(primary instanceof Tree.StaticMemberOrTypeExpression member)) return null;
        var declaration = member.getDeclaration();
        if (integerParser != null) {
            if (integerFormatter && member instanceof Tree.QualifiedMemberExpression qualified
                    && declaration == unit.getIterableDeclaration().getDirectMember("follow", null, false)) {
                var receiver = expr(qualified.getPrimary());
                var head = expr(linkedUnaryArgument(call, "Checked Integer formatter stream head"));
                consume(receiver, IntegerFormatRuntimeProduct.STREAM, call);
                consume(head, Kind.CHARACTER, call);
                var descriptor = new NominalDescriptor(LanguageRuntime.CHARACTER, loc(call));
                return new RuntimeMemberCall(IntegerFormatRuntimeProduct.STREAM, receiver, "follow",
                        List.of(descriptor, descriptor, new CharacterCast(LinkedString.OPTIONAL_CHARACTER, head, loc(call))), loc(call));
            }
            if (integerFormatter && declaration == unit.getStringDeclaration()) {
                var characters = expr(linkedUnaryArgument(call, "Checked String character stream"));
                consume(characters, IntegerFormatRuntimeProduct.STREAM, call);
                var string = new ConstructExpr(LinkedString.BOX, LanguageRuntime.STRING, List.of(characters), loc(call));
                return new RuntimeMemberCall(Kind.STRING, string, "toString", List.of(), loc(call));
            }
            if (integerParser.methods().contains(declaration))
                return new RuntimeCall(scalar(call.getTypeModel(), call), IntegerParserRuntimeProduct.INTERNAL,
                        declaration.getName(), arguments(call), loc(call));
            if (member instanceof Tree.QualifiedMemberExpression qualified
                    && declaration == unit.getStringDeclaration().getDirectMember("getFromFirst", null, false)) {
                var index = expr(linkedUnaryArgument(call, "Checked Integer parser String index"));
                consume(index, Kind.INTEGER, call);
                return integerParserStringRead(qualified, "getFromFirst", LinkedString.OPTIONAL_CHARACTER, List.of(index));
            }
            if (LinkedFloatParseResult.constructor(call)) {
                var message = expr(linkedUnaryArgument(call, "Checked ParseException constructor"));
                consume(message, Kind.STRING, call);
                return new ConstructExpr(required(references.get(linkedParseFailure)), NominalRuntimeProduct.FAILURE,
                        List.of(message), loc(call));
            }
            return null;
        }
        var surface = IntegerParserRuntimeProduct.target(member, unit);
        if (surface == null) return null;
        var parameters = arguments(call);
        if (parameters.size() < 1 || parameters.size() > 2)
            reject(call, "Integer parsing requires one or two positional arguments");
        boolean nullable = surface == IntegerParserRuntimeProduct.Surface.WRAPPER;
        consume(parameters.getFirst(), nullable ? Kind.NULLABLE_STRING : Kind.STRING, call);
        if (parameters.size() == 2) consume(parameters.getLast(), Kind.INTEGER, call);
        var result = nullable ? new OptionalValue(Kind.INTEGER, true) : scalar(call.getTypeModel(), call);
        var raw = new RuntimeCall(result, surface.owner, surface.member, parameters, loc(call));
        return nullable ? linkedOptionalNumeric(raw, Kind.INTEGER, call) : raw;
    }

    Function lowerExtremum(VerifiedLanguageFunction extremum) {
        current = extremum.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        var method = extremum.method();
        var declaration = extremum.declaration();
        metadataSites.add(method);
        metadataOwners.put(method, extremum);
        var metadata = Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
        method.getAnnotationList().visit(new Visitor() {
            @Override public void visitAny(Node node) { metadata.add(node); super.visitAny(node); }
        });
        syntax(current.compilationUnit(), current.sourceName(), metadata, diagnostics);
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return null;
        functions.add(declaration);
        variables.put(declaration.getTypeParameters().getFirst(), new Variable(bind(declaration), 0));
        try {
            return new ExpressionRegions().function(function(method));
        } catch (Rejected ignored) {
            return null;
        }
    }

    private Expr floating(Tree.FloatLiteral n) {
        double value=Double.parseDouble(n.getText());
        if(Double.isInfinite(value)) reject(n,"Float literal exceeds JVM binary64 range");
        if(value==0.0 && n.getText().split("[eE]",2)[0].chars().anyMatch(c -> c>='1' && c<='9')) {
            var at=loc(n);
            diagnostics.add(new Diagnostic(at.source(),Diagnostic.Severity.WARNING,Diagnostic.Origin.CODEGEN,at.line(),at.column(),"Float literal underflows to zero",0));
        }
        return new FloatLiteral(value,loc(n));
    }
    private boolean binarySet(Declaration d) {
        var binary=originalBinary;
        if(binary==null) return false;
        var formal=binary.getDirectMember("set",null,false);
        if(d==null) return false;
        var refined=d;while(refined!=refined.getRefinedDeclaration()) refined=refined.getRefinedDeclaration();
        return refined==formal || d==formal || members.contains(d) && members.contains(formal) && root(d)==root(formal);
    }
    private boolean update(Tree.Term t) {
        return t instanceof Tree.UnionAssignOp || t instanceof Tree.IntersectAssignOp || t instanceof Tree.ArithmeticAssignmentOp || t instanceof Tree.IncrementOp || t instanceof Tree.DecrementOp
            || t instanceof Tree.PostfixIncrementOp || t instanceof Tree.PostfixDecrementOp;
    }
    private Expr updateExpr(Tree.Term t) {
        var binary=t instanceof Tree.BinaryOperatorExpression b?b:null;
        var operand=ungroup(binary!=null?binary.getLeftTerm():((Tree.UnaryOperatorExpression)t).getTerm());
        Declaration d=operand instanceof Tree.BaseMemberExpression m?m.getDeclaration():operand instanceof Tree.QualifiedMemberExpression m && m.getPrimary() instanceof Tree.This?m.getDeclaration():null;
        if(!(d instanceof Value v) || !v.isVariable()) reject(t,"Updates require a mutable local or private owning-instance field");
        boolean field=storage.containsKey(d);
        if(field ? d.isShared() || d.getContainer()!=owner : members.contains(d) || !bindings.containsKey(d) || !bindingKinds.containsKey(d))
            reject(t,"Updates require a mutable local or private owning-instance field");
        if(field) self(t);
        var logical=((Value)d).getType(); var kind=bindingKinds.get(d);
        var old=field?new FieldRead(kind,storage.get(d),loc(t)):localRead(d,t);
        var oldName="$s"+nextSnapshot++; var oldRead=new LocalRead(kind,oldName,loc(t));
        String operation=binary==null?(t instanceof Tree.IncrementOp || t instanceof Tree.PostfixIncrementOp?"successor":"predecessor")
            :t instanceof Tree.AddAssignOp?"plus":t instanceof Tree.SubtractAssignOp?"minus":t instanceof Tree.MultiplyAssignOp?"times"
            :t instanceof Tree.DivideAssignOp?"divided":t instanceof Tree.RemainderAssignOp?"remainder":t instanceof Tree.UnionAssignOp?"or":"and";
        var args=binary==null?new ArrayList<Expr>():new ArrayList<>(List.of(expr(binary.getRightTerm())));
        Expr result;
        if(nativeType(logical)) result=nativeOperation(binary==null?"get"+Character.toUpperCase(operation.charAt(0))+operation.substring(1):operation,oldRead,args,kind,t);
        else {
            var protocol=arithmeticOwners.get(binary==null?"Ordinal":operation.equals("plus")?"Summable":operation.equals("minus")?"Invertible":operation.equals("times")?"Multiplicable":operation.equals("divided")?"Numeric":operation.equals("remainder")?"Integral":"Binary");
            var applied=arithmeticApplication(logical,protocol,t); var member=(org.eclipse.ceylon.model.typechecker.model.TypedDeclaration)protocol.getDirectMember(operation,null,false);
            for(int i=0;i<args.size();i++) args.set(i,boundary(args.get(i),Kind.ERASED,t));
            result=adapt(new MemberCall(scalar(member.getType(),t),new CastExpr(references.get(protocol),oldRead,loc(t)),memberBinding(member),args,loc(t)),selfArgument(applied),t);
        }
        consume(result,kind,t); result=boundary(result,kind,t);
        var next="$s"+nextSnapshot++; var newRead=new LocalRead(kind,next,loc(t));
        var value=t instanceof Tree.PostfixIncrementOp || t instanceof Tree.PostfixDecrementOp?oldRead:newRead;
        return region(updateStatements(old, oldRead, result, newRead, field?"store":"assign", field?storage.get(d):bind(d)),
                boundary(value,scalar(t.getTypeModel(),t),t),t);
    }
    private Expr nativeOperator(Tree.BinaryOperatorExpression n) {
        var left=expr(n.getLeftTerm()); var right=expr(n.getRightTerm());
        String method=switch(n) {
            case Tree.SumOp x -> "plus"; case Tree.DifferenceOp x -> "minus"; case Tree.ProductOp x -> "times";
            case Tree.QuotientOp x -> "divided"; case Tree.RemainderOp x -> "remainder"; case Tree.PowerOp x -> "power";
            case Tree.UnionOp x -> "or"; case Tree.IntersectionOp x -> "and"; case Tree.CompareOp x -> "compare"; case Tree.SmallerOp x -> "smallerThan"; case Tree.LargerOp x -> "largerThan";
            case Tree.SmallAsOp x -> "notLargerThan"; case Tree.LargeAsOp x -> "notSmallerThan";
            case Tree.EqualOp x -> "equals"; case Tree.NotEqualOp x -> "equals";
            default -> null;
        };
        if(method==null) reject(n,"Unsupported native numeric operator");
        var result=nativeOperation(method,left,List.of(right),scalar(n.getTypeModel(),n),n);
        return n instanceof Tree.NotEqualOp?new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,result,loc(n)):result;
    }
    private Expr nativeOperation(String method, Expr receiver, List<Expr> args, Kind result, Node site) {
        var values=new ArrayList<Expr>(); values.add(receiver); values.addAll(args);
        if(method.equals("equals")) {
            if(args.size()!=1 || !numeric(args.getFirst().type())) reject(site,"Numeric equals requires a statically numeric argument");
            var argument = args.getFirst();
            values.set(1, linkedByte && argument.type() == Kind.BYTE
                    ? runtimeByteBox(argument, site) : boundary(argument, Kind.ERASED, site));
        }
        if(method.equals("compare")) {
            if (linkedFloatDirect && receiver.type() == Kind.FLOAT)
                return new RuntimeCall(result, LanguageRuntime.FLOAT, method, values, loc(site));
            for(var name:List.of("smaller","equal","larger")) {
                var syntax=singletons.get(unit.getLanguageModuleDeclaration(name));
                values.add(new SingletonRead(references.get(syntax.getAnonymousClass()),loc(site)));
            }
        }
        return new NativeCall(result,receiver.type(),method,values,loc(site));
    }
    private Expr nativeMethod(Tree.QualifiedMemberExpression m, Expr receiver, List<Expr> arguments, Node site) {
        var d=m.getDeclaration();
        var owner=(ClassOrInterface)m.getPrimary().getTypeModel().getDeclaration();
        if(d!=owner.getMember(d.getName(),null,false) || !Set.of("plus","minus","times","divided","power","compare",
            "largerThan","smallerThan","notLargerThan","notSmallerThan","plusInteger","timesInteger","powerOfInteger","equals",
            "remainder","modulo","divides","neighbour","offset","offsetSign","leftLogicalShift","rightLogicalShift","rightArithmeticShift","and","or","xor","get","set","clear","flip").contains(d.getName())) reject(site,"Unselected native numeric member");
        boolean set = d.getName().equals("set");
        boolean linkedOmittedBit = set && arguments.size() == 1 && linkedByte && receiver.type() == Kind.BYTE;
        if (set && arguments.size() == 1 && !linkedOmittedBit) arguments.add(binaryDefault(site));
        if (arguments.size() != (set && !linkedOmittedBit ? 2 : 1)) reject(site,"Native numeric method requires its selected arity");
        return nativeOperation(d.getName(),receiver,arguments,site==m ? callable(m.getTypeModel(),m).result().carrier() : scalar(((Tree.Term)site).getTypeModel(),site),site);
    }
    private Expr nativeProperty(Tree.QualifiedMemberExpression m) {
        var d=m.getDeclaration(); var model=(ClassOrInterface)m.getPrimary().getTypeModel().getDeclaration();
        if(d!=model.getMember(d.getName(),null,false)) reject(m,"Unverified native numeric member");
        var receiver=expr(m.getPrimary());
        if(d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) {
            var signature=callable(m.getTypeModel(),m); var params=new ArrayList<Parameter>(); var args=new ArrayList<Expr>();
            for(int i=0;i<signature.parameters().size();i++) {
                var k=signature.parameters().get(i).carrier(); params.add(new Parameter(k,"$arg"+i)); args.add(new LocalRead(k,"$arg"+i,loc(m)));
            }
            var call=nativeMethod(m,new LocalRead(receiver.type(),"$receiver",loc(m)),args,m);
            var name="$closure"+nextClosure++;
            closures.add(new Closure(name,signature,List.of(new Parameter(receiver.type(),"$receiver")),
                new Function("$invoke",signature.result().carrier(),params,List.of(stmt("return",null,null,call,List.of(),List.of(),m)),loc(m)),false,loc(m)));
            return new ConstructExpr(signature,name,List.of(receiver),loc(m));
        }
        String name=d.getName();
        if(receiver.type()==Kind.FLOAT && Set.of("undefined","infinite","finite").contains(name)) {
            nativePredicates.add(name);
            return new DirectCall(Kind.BOOLEAN,"$float$"+name,List.of(receiver),loc(m));
        }
        if(!Set.of("negated","magnitude","sign","positive","negative","wholePart","fractionalPart","hash","string",
            "byte","not","signed","unsigned","zero","unit","even","float","nearestFloat","predecessor","successor","integer","strictlyPositive","strictlyNegative").contains(name))
            reject(m,"Unselected native numeric property");
        var method=name.equals("hash")?"hashCode":name.equals("string")?"toString":"get"+Character.toUpperCase(name.charAt(0))+name.substring(1);
        return nativeOperation(method,receiver,List.of(),scalar(m.getTypeModel(),m),m);
    }
    private void lowerPredicates(List<Function> functions) {
        if(nativePredicates.isEmpty()) return;
        var saved=current; var savedUnit=unit;
        current=nativeNumbers.unit(); unit=current.compilationUnit().getUnit(); libraryUnits.add(current);
        primitiveReceiver=new LocalRead(Kind.FLOAT,"$receiver",null);
        try {
            // All three exact original getters form one tiny source closure.
            for(var predicate:nativeNumbers.predicates()) {
                var value=expr(predicate.getSpecifierOrInitializerExpression().getExpression());
                functions.add(new Function("$float$"+predicate.getDeclarationModel().getName(),Kind.BOOLEAN,List.of(new Parameter(Kind.FLOAT,"$receiver")),
                    List.of(stmt("return",null,null,value,List.of(),List.of(),predicate)),loc(predicate)));
            }
        } finally { primitiveReceiver=null; current=saved; unit=savedUnit; }
    }

    private RuntimeCall runtimeByteBox(Expr value, Node site) {
        return new RuntimeCall(BYTE_BOX, LanguageRuntime.BYTE, "instance", List.of(value), loc(site));
    }

    private ClassOrInterface unboundCallableOwner(Tree.Term site) {
        if (!(site instanceof Tree.QualifiedMemberExpression member) || !member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || !(qualifier.getDeclaration() instanceof ClassOrInterface owner)
                || !(member.getDeclaration() instanceof TypedDeclaration declaration)
                || !declaration.isShared() || declaration.isStatic() || member.getTarget() == null) return null;
        if (linkedFloatUnboundMember(member, owner) != null) return owner;
        return concreteNongenericSourceClass(owner) && members.contains(declaration) ? owner : null;
    }

    private TypedDeclaration linkedFloatUnboundMember(Tree.QualifiedMemberExpression member, ClassOrInterface qualifier) {
        if (!linkedCompleteFloat || qualifier != unit.getFloatDeclaration() && !floatConstructorAliases.contains(qualifier))
            return null;
        return FloatDirectRuntimeProduct.instanceTarget(member, qualifier.getType());
    }

    private Expr checkedCallableReference(Tree.Term site) {
        if (site instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class constructor
                && type.getTarget() != null && type.getTarget().getFullType().isExactly(type.getTypeModel())) {
            boolean floating = linkedCompleteFloat && (constructor == unit.getFloatDeclaration()
                    || floatConstructorAliases.contains(constructor));
            if (floating || concreteNongenericSourceClass(constructor) && constructor.getParameterList() != null) {
                var parameters = constructor == unit.getFloatDeclaration() ? FloatDirectRuntimeProduct.constructorParameters(unit)
                        : constructor.getParameterList().getParameters();
                if (parameters.stream().anyMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced()))
                    reject(site, "Constructor values require fixed required parameters");
                var signature = callable(type.getTypeModel(), type);
                if (floating) return fixedClosure(signature, null, inputs -> linkedFloatConstruction(type, inputs), type);
                var carrier = required(references.get(constructor));
                return fixedClosure(signature, null, inputs -> {
                    var arguments = new ArrayList<Expr>();
                    for (int index = 0; index < inputs.size(); index++)
                        arguments.add(boundary(inputs.get(index), parameterKind(parameters.get(index), type), type));
                    return new ConstructExpr(carrier, carrier.binding(), arguments, loc(type));
                }, type);
            }
        }
        if (site instanceof Tree.QualifiedMemberExpression member) {
            var qualifier = unboundCallableOwner(member);
            if (qualifier != null) {
                var semantic = unit.getCallableArgumentTypes(member.getTypeModel());
                if (semantic.size() != 1 || !semantic.getFirst().isExactly(qualifier.getType()))
                    reject(member, "Unbound member values require the exact checked receiver");
                var signature = callable(member.getTypeModel(), member);
                var applied = member.getTarget().getFullType();
                var result = unit.getCallableReturnType(member.getTypeModel());
                if (!applied.isExactly(result)) reject(member, "Unbound member values require the exact checked result");
                var declaration = (TypedDeclaration) member.getDeclaration();
                var floatMember = linkedFloatUnboundMember(member, qualifier);
                return fixedClosure(signature, null, arguments -> {
                    var receiver = arguments.getFirst();
                    if (floatMember != null) {
                        receiver = runtimeFloatBox(receiver, member);
                        if (floatMember instanceof Value)
                            return linkedFloatMember(receiver, floatMember, List.of(), signature.result().carrier(), member);
                        return linkedFloatBound(member, floatMember, receiver, applied);
                    }
                    if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                        return reference(method, receiver, applied, qualifier.getType(), member);
                    return property(declaration, receiver, member, applied);
                }, member);
            }
            if (linkedCompleteFloat && FloatDirectRuntimeProduct.target(member) instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                return linkedFloatBound(member, method, runtimeFloatBox(expr(member.getPrimary()), member), member.getTypeModel());
        }
        if (!linkedCompleteFloat) return null;
        if (linkedFloatFormat && site instanceof Tree.StaticMemberOrTypeExpression member) {
            var formatter = LinkedFloatFormat.target(member, true);
            if (formatter != null) return defaultedReference(member, formatter, true);
        }
        var target = LinkedFloatCallables.staticTarget(site);
        if (target == null) return null;
        var primary = (Tree.StaticMemberOrTypeExpression) site;
        var type = primary.getTypeModel();
        if (primary.getTarget() == null || !primary.getTarget().getFullType().isExactly(type))
            reject(site, "Float callable values require their exact checked signature");
        var method = target.getName();
        if (method.equals("smallest") || method.equals("largest"))
            return fixedClosure(callable(type, site), null, inputs -> linkedFloatPair(site, method, inputs), site);
        if (method.equals("parse")) {
            var signature = callable(type, site);
            return fixedClosure(signature, null, inputs -> new RuntimeCall(signature.result().carrier(),
                    LanguageRuntime.FLOAT, method, inputs, loc(site)), site);
        }
        var input = LinkedFloatCallables.streamInput(site);
        if (input == null) reject(site, "Float extrema values require explicit closed Absent=Null or Nothing");
        var carrier = linkedIterable.carrier(input);
        if (!LinkedIterable.floatTransport(carrier)) reject(site, "Float callable values require a closed public Float Iterable");
        var absence = input.getTypeArgumentList().getLast();
        var logical = new Logical(carrier, List.of(new Logical(Kind.FLOAT, List.of())),
                List.of(Projection.INVARIANT, Projection.INVARIANT), BooleanDomain.GENERAL, false,
                absence.isNothing() ? StreamAbsence.NONEMPTY : StreamAbsence.MAY_BE_EMPTY);
        var result = closed(unit.getCallableReturnType(type), site);
        var signature = signature(result, List.of(logical), site);
        return fixedClosure(signature, null, inputs -> method.equals("min") || method.equals("max")
                ? linkedFloatExtremum(method, absence, inputs.getFirst(), site)
                : new RuntimeCall(Kind.FLOAT, LanguageRuntime.FLOAT, method, inputs, loc(site)), site);
    }

    private Expr linkedFloatBound(Tree.QualifiedMemberExpression member, TypedDeclaration declaration,
            Expr receiver, Type type) {
        var signature = callable(type, member);
        var captured = new LocalRead(receiver.type(), "$receiver", loc(member));
        return fixedClosure(signature, receiver, args -> linkedFloatMember(captured, declaration, args,
                signature.result().carrier(), member), member);
    }

    private Expr linkedFloatMember(Tree.QualifiedMemberExpression member, TypedDeclaration declaration,
            List<Expr> operands, Tree.Term site) {
        return linkedFloatMember(runtimeFloatBox(expr(member.getPrimary()), member), declaration, operands,
                scalar(site.getTypeModel(), site), site);
    }

    private Expr linkedFloatMember(Expr receiver, TypedDeclaration declaration, List<Expr> operands, Kind result, Tree.Term site) {
        var args = operands;
        if (declaration.getName().equals("equals")) {
            var argument = operands.getFirst();
            Expr boxed;
            if (linkedCompleteFloat) boxed = boundary(argument, OBJECT, site);
            else if (argument.type() == Kind.FLOAT) boxed = runtimeFloatBox(argument, site);
            else if (argument.type() == Kind.INTEGER)
                boxed = new RuntimeCall(new Reference(LanguageRuntime.INTEGER), LanguageRuntime.INTEGER,
                        "instance", List.of(argument), loc(site));
            else if (argument.type() == Kind.BYTE) boxed = runtimeByteBox(argument, site);
            else {
                reject(site, "Numeric equals requires a statically numeric argument");
                throw new AssertionError();
            }
            args = List.of(boxed);
        } else if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function function) {
            var expected = scalar(function.getFirstParameterList().getParameters().getFirst().getType(), site);
            var argument = operands.getFirst();
            consume(argument, expected, site);
            if (expected == Kind.FLOAT) args = List.of(runtimeFloatBox(argument, site));
        }
        var method = FloatDirectRuntimeProduct.javaName(declaration);
        var box = LinkedSingleton.Numeric.FLOAT;
        var call = new RuntimeMemberCall(result == Kind.FLOAT ? box.box : result, receiver, method, args, loc(site));
        if (result == Kind.FLOAT) return new RuntimeMemberCall(result, call, box.read, List.of(), loc(site));
        // The JVM hashCode returns an int, including when consumed by a Ceylon Integer expression.
        return method.equals("hashCode") ? new CastExpr(Kind.INTEGER, call, loc(site)) : call;
    }

    private static boolean objectTransport(Kind type) {
        return type instanceof Reference || type instanceof Callable || runtimeFloatUnion(type)
                || type == Identity.IDENTIFIABLE || type instanceof CaughtFailure || type == ThrowableValue.PRESENT
                || numeric(type) || type == Kind.BOOLEAN || type == Kind.STRING || type == Kind.CHARACTER;
    }

    private Expr runtimeObject(Expr value, Node site) {
        if (value.type() == Kind.FLOAT) return runtimeFloatBox(value, site);
        if (value.type() == Kind.BYTE) return runtimeByteBox(value, site);
        var owner = switch (value.type()) {
            case Scalar.INTEGER -> LanguageRuntime.INTEGER;
            case Scalar.BOOLEAN -> NominalRuntimeProduct.BOOLEAN;
            case Scalar.STRING -> LanguageRuntime.STRING;
            case Scalar.CHARACTER -> LanguageRuntime.CHARACTER;
            default -> null;
        };
        return owner == null ? new CastExpr(OBJECT, value, loc(site))
                : new RuntimeCall(new Reference(owner), owner, "instance", List.of(value), loc(site));
    }

    private Expr runtimeFloatBox(Expr value, Node site) {
        var transport = LinkedSingleton.Numeric.FLOAT;
        // A direct scalar view of a known runtime box can cross back without allocating a fresh one.
        if (value instanceof RuntimeMemberCall read && read.type() == Kind.FLOAT
                && read.receiver().type().equals(transport.box)
                && read.method().equals(transport.read) && read.arguments().isEmpty())
            return read.receiver();
        return new RuntimeCall(transport.box, transport.box.binding(), "instance", List.of(value), loc(site));
    }

    private Expr unboxFloatProtocolResult(Expr value, Node site) {
        var transport = LinkedSingleton.Numeric.FLOAT;
        return new RuntimeMemberCall(Kind.FLOAT, new CastExpr(transport.box, value, loc(site)),
                transport.read, List.of(), loc(site));
    }

    private Expr runtimeByteProtocol(ClassOrInterface protocol, String method, Expr payload, List<Expr> arguments, Kind result) {
        var owner = switch (protocol.getName()) {
            case "Summable" -> LanguageRuntime.SUMMABLE;
            case "Invertible" -> LanguageRuntime.INVERTIBLE;
            case "Binary" -> LanguageRuntime.BINARY;
            case "Ordinal" -> LanguageRuntime.ORDINAL;
            case "Enumerable" -> LanguageRuntime.ENUMERABLE;
            default -> throw new IllegalStateException("Unexpected Byte protocol " + protocol.getName());
        };
        var receiver = new CastExpr(new Reference(owner), runtimeByteBox(payload, null), null);
        var inputs = arguments.stream().map(argument -> argument.type() == Kind.BYTE ? runtimeByteBox(argument, null) : argument).toList();
        var call = new RuntimeMemberCall(result == Kind.BYTE ? Kind.ERASED : result, receiver, method, inputs, null);
        return result == Kind.BYTE
                ? new RuntimeMemberCall(Kind.BYTE, new CastExpr(BYTE_BOX, call, null), "byteValue", List.of(), null)
                : call;
    }

    private List<NativeBox> nativeBoxes() {
        var boxes=new ArrayList<NativeBox>();
        for(var item:nativeViews.entrySet()) {
            var kind=item.getKey(); var interfaces=new LinkedHashSet<Reference>(); var implementations=new LinkedHashMap<Declaration,Function>();
            if (linkedIterator != null && kind == Kind.INTEGER && item.getValue().isEmpty()) continue;
            var nativeOwner=kind==Kind.INTEGER?nativeNumbers.integer():kind==Kind.FLOAT?nativeNumbers.floating():(ClassOrInterface)unit.getLanguageModuleDeclaration("Byte");
            boolean runtimeByte = linkedByte && kind == Kind.BYTE;
            var selected = runtimeByte ? item.getValue().stream().sorted(Comparator.comparing(Declaration::getName)).toList() : item.getValue();
            var pending = new ArrayDeque<>(selected);
            while(!pending.isEmpty()) {
                var protocol=pending.removeFirst(); var ref=required(references.get(protocol));
                if(!interfaces.add(ref)) continue;
                for(var parent:protocol.getSatisfiedTypes()) pending.add((ClassOrInterface)parent.getDeclaration());
                var applied=nativeOwner.getType().getSupertype(protocol);
                for(var member:protocol.getMembers()) {
                    if(!(member instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed)) continue;
                    var root=root(member); var params=new ArrayList<Parameter>(); var args=new ArrayList<Expr>();
                    var signature=applied.getTypedReference(typed,List.of());
                    if(member instanceof org.eclipse.ceylon.model.typechecker.model.Function f) {
                        for(int i=0;i<f.getFirstParameterList().getParameters().size();i++) {
                            var p=f.getFirstParameterList().getParameters().get(i);
                            params.add(new Parameter(Kind.ERASED,"$arg"+i));
                            var target=scalar(signature.getTypedParameter(p).getType(),null);
                            var read=new LocalRead(Kind.ERASED,"$arg"+i,null);
                            args.add(p.getType().getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter
                                ? new NumericCastExpr(target,read,null):new CastExpr(target,read,null));
                        }
                    }
                    String method=member instanceof Value?"get"+Character.toUpperCase(member.getName().charAt(0))+member.getName().substring(1):member.getName();
                    var actualResult=scalar(signature.getType(),null); var slotResult=scalar(typed.getType(),null);
                    var payload = new FieldRead(kind, "$value", null);
                    // Enumerable refines the Ordinal properties. The checked root
                    // fixes their public dispatch owner independent of visitation order.
                    var result = runtimeByte
                            ? runtimeByteProtocol((ClassOrInterface) root.getContainer(), method, payload, args, actualResult)
                            : nativeOperation(method, payload, args, actualResult, null);
                    implementations.put(root,new Function(memberBinding(member),slotResult,params,
                        List.of(new Statement("return",null,null,boundary(result,slotResult,null),List.of(),List.of(),null)),null));
                }
            }
            if(arithmeticOwners.get("Integral")!=null && item.getValue().stream().anyMatch(p->p.getType().getSupertype(arithmeticOwners.get("Integral"))!=null)) {
                var text=nativeOperation("toString",new FieldRead(kind,"$value",null),List.of(),Kind.STRING,null);
                implementations.put(objectString,new Function(bind(objectString),Kind.STRING,List.of(),List.of(new Statement("return",null,null,text,List.of(),List.of(),null)),null));
            }
            boxes.add(new NativeBox(kind,new ArrayList<>(interfaces),new ArrayList<>(implementations.values())));
        }
        return boxes;
    }
    private List<Expr> prepend(Expr first,List<Expr> rest) { var all=new ArrayList<Expr>(); all.add(first); all.addAll(rest); return all; }

    private Tree.InvocationExpression nonReturningInvocation(Tree.Term term) {
        return ungroup(term) instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.BaseMemberExpression member
                && nonReturningFunctions.contains(member.getDeclaration()) ? call : null;
    }
    private boolean nonReturningValue(Tree.Term term) {
        return nonReturningInvocation(term) != null
                || ungroup(term) instanceof Tree.BaseMemberExpression read
                && nonReturningGetters.contains(read.getDeclaration());
    }
    private boolean nonReturningContext(Kind expected) {
        return expected == Kind.STRING || expected == Kind.INTEGER || expected == Kind.BOOLEAN
                || expected instanceof Reference reference && concreteNongenericSourceClass(referenceModels.get(reference));
    }
    private Expr valueExpr(Tree.Term term, Kind expected) {
        if (!nonReturningValue(term)) return expr(term);
        if (!nonReturningContext(expected))
            reject(term, "Nothing expression requires a String, Integer, Boolean or concrete source-class value position");
        var shape = ungroup(term);
        if (shape instanceof Tree.InvocationExpression call) return call(call, false, true);
        var read = (Tree.BaseMemberExpression) shape;
        return new DirectCall(NonReturning.INSTANCE, bind(read.getDeclaration()), List.of(), loc(read));
    }
    private Expr linkedMapRead(Expr receiver, LinkedMapRuntime.Slot slot, List<Expr> inputs, Type result, Node site) {
        var at = loc(site);
        var method = slot.method;
        return switch (slot) {
            case GET, DEFAULT -> linkedBoxedRead(new RuntimeMemberCall(Kind.ERASED, receiver, method, inputs, at),
                    scalar(result, site), site);
            case CLONE -> new RuntimeMemberCall(scalar(result, site), receiver, method, inputs, at);
            case ALL -> new CastExpr(scalar(result, site),
                    new RuntimeMemberCall(Kind.ERASED, receiver, method, inputs, at), at);
            case ITERATOR -> new RuntimeMemberCall(LinkedMapRuntime.CURSOR, receiver, method, inputs, at);
            case SIZE -> new RuntimeMemberCall(Kind.INTEGER, receiver, method, inputs, at);
            default -> new RuntimeMemberCall(Kind.BOOLEAN, receiver, method, inputs, at);
        };
    }

    private Expr linkedBoxedRead(Expr raw, Kind result, Node site) {
        var at = loc(site);
        if (result instanceof UnionValue union) {
            var bridged = List.of(Kind.STRING, Kind.INTEGER).stream()
                    .filter(kind -> union.cases().contains(kind) && union.runtimeBox() != kind)
                    .filter(kind -> kind != Kind.INTEGER || linkedIterator == null)
                    .toList();
            if (bridged.isEmpty()) return new CastExpr(union, raw, at);
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(raw, prelude);
            Expr converted = new CastExpr(union, saved, at);
            // A linked default returns Item|Default in public Ceylon boxes.
            // Translate only the cases whose local union representation differs.
            for (var kind : bridged) {
                var owner = kind == Kind.STRING ? LinkedString.BOX : publicNumericBox(kind);
                var test = new CaseTest(saved, owner, false, at);
                var value = boundary(linkedBoxedRead(saved, kind, site), union, site);
                converted = new SelectExpr(union, test, value, converted, at);
            }
            return region(prelude, converted, site);
        }
        if (result == Kind.STRING)
            return new RuntimeMemberCall(result, new CastExpr(LinkedString.BOX, raw, at), "toString", List.of(), at);
        if (result == Kind.NULLABLE_STRING) {
            var prelude = new ArrayList<Statement>();
            var value = snapshotArgument(raw, prelude);
            var string = new RuntimeMemberCall(Kind.STRING, new CastExpr(LinkedString.BOX, value, at), "toString", List.of(), at);
            return region(prelude, new SelectExpr(result, new PresentExpr(value, at), string, new NullLiteral(at), at), site);
        }
        if (result == Kind.INTEGER)
            return new RuntimeMemberCall(Kind.INTEGER, new CastExpr(new Reference(LanguageRuntime.INTEGER), raw, at),
                    "longValue", List.of(), at);
        if (result == Kind.CHARACTER) return new CharacterCast(result, raw, at);
        if (result instanceof OptionalValue optional && optional.present() == Kind.INTEGER)
            return linkedOptionalNumeric(new CastExpr(new OptionalValue(Kind.INTEGER, true), raw, at), Kind.INTEGER, site);
        return new CastExpr(result, raw, at);
    }

    private Expr linkedMapCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member, LinkedMapRuntime.Slot slot) {
        var positional = call.getPositionalArgumentList();
        if (positional == null || positional.getPositionalArguments().size() != slot.arity
                || positional.getPositionalArguments().stream().anyMatch(arg -> !(arg instanceof Tree.ListedArgument)))
            reject(call, "Checked Map calls require " + slot.arity + " listed arguments");
        var inputs = new ArrayList<Expr>();
        if (slot == LinkedMapRuntime.Slot.DEFAULT || slot == LinkedMapRuntime.Slot.ALL) {
            var target = required(member.getTarget());
            var actual = target.getTypeArguments().get(member.getDeclaration().getTypeParameters().getFirst());
            if (actual == null) reject(call, "Checked Map call requires its reified type argument");
            inputs.add(actual.isNothing()
                    ? new RuntimeCall(new Reference(LanguageRuntime.TYPE_DESCRIPTOR), LanguageRuntime.TYPE_DESCRIPTOR, "nothing", List.of(), loc(call))
                    : actual.isObject() || actual.isAnything()
                            ? new NominalDescriptor(actual.isAnything() ? LanguageRuntime.ANYTHING : "java.lang.Object", loc(call))
                            : entryTupleDescriptor(actual, call));
        }
        for (var argument : positional.getPositionalArguments()) {
            var site = ((Tree.ListedArgument) argument).getExpression();
            var value = expr(site);
            if (slot == LinkedMapRuntime.Slot.GET || slot == LinkedMapRuntime.Slot.DEFAULT
                    || slot == LinkedMapRuntime.Slot.DEFINES || slot == LinkedMapRuntime.Slot.CONTAINS)
                value = entryTupleBox(value, site);
            inputs.add(value);
        }
        return linkedMapRead(expr(member.getPrimary()), slot, inputs, call.getTypeModel(), call);
    }

    private Statement linkedMapTraversal(Tree.ForStatement loop, Tree.Variable variable, Tree.Term input, Expr source, Type element) {
        if (variable == null) reject(loop, "Checked collection traversal requires one immutable element");
        var model = variable.getDeclarationModel();
        if (model.isVariable() || !model.getType().isExactly(element))
            reject(variable, "Checked collection traversal requires the exact element");
        annotations(variable, false);
        var payload = scalar(element, variable);
        bindingKinds.put(model, payload);
        var binding = bind(model);
        var cursor = new RuntimeMemberCall(LinkedMapRuntime.CURSOR, source, "iterator", List.of(), loc(input));
        var target = new Loop(nextLoop++);
        target.tracksExhaustion = true;
        target.next = "next";
        target.finished = new Reference(LanguageRuntime.SINGLETON);
        var raw = "$s" + nextSnapshot++;
        var body = new ArrayList<Statement>();
        body.add(stmt("local", binding, payload,
                linkedBoxedRead(new LocalRead(Kind.ERASED, raw, loc(variable)), payload, variable),
                List.of(), List.of(), variable));
        loops.push(target);
        try { body.addAll(block(loop.getForClause().getBlock())); } finally { loops.pop(); }
        var alternative = loop.getElseClause() == null ? List.<Statement>of() : block(loop.getElseClause().getBlock());
        return new Statement("stream", raw, Kind.ERASED, cursor, body, alternative, loc(loop), null, target);
    }

    private Expr expr(Tree.Term t) {
        if (linkedAppliedInterface) {
            if (t instanceof Tree.InterfaceLiteral literal && LinkedAppliedInterface.interfaceLiteral(literal))
                return new RuntimeCall(LinkedAppliedInterface.DECLARATION, LinkedTypeParameterMaps.METAMODEL, "getInterfaceDeclaration",
                        List.of(new RuntimeField(Kind.ERASED, LanguageRuntime.ITERATOR, "class", loc(t))), loc(t));
            if (!libraryUnits.contains(current) && t instanceof Tree.BaseMemberExpression member
                    && LinkedAppliedInterface.emptyIterator(member))
                return new RuntimeCall(LinkedAppliedInterface.CURSOR, LanguageRuntime.EMPTY_ITERATOR, "get_", List.of(), loc(t));
        }
        if (assertionReads != null) {
            var saved = assertionReads.get(t);
            if (saved != null) return saved;
        }
        if (t instanceof Tree.QualifiedMemberExpression member && tupleConversionMembers.contains(member.getDeclaration()))
            reject(t, "Tuple conversion requires a direct zero-argument call on an admitted nonempty sequence");
        required(t);
        if (t instanceof Tree.Expression e) return expr(e.getTerm());
        if (linkedTypeParameterMaps) {
            if (t instanceof Tree.ClassLiteral literal) {
                var target = LinkedTypeParameterMaps.literal(literal);
                if (target != null) return new CastExpr(LinkedTypeParameterMaps.INITIALIZER,
                        new RuntimeCall(LinkedTypeParameterMaps.NESTABLE, LinkedTypeParameterMaps.METAMODEL, "getOrCreateMetamodel",
                                List.of(new RuntimeField(Kind.ERASED, "ceylon.language." + target.getName(), "class", loc(t))),loc(t)),loc(t));
            }
            if (t instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() instanceof Value) {
                var slot = registeredTypeMember(member);
                if (slot != null) return typeParameterMember(member,slot,List.of(),t,expr(member.getPrimary()));
            }
            if (t instanceof Tree.IndexExpression index && (LinkedTypeParameterMaps.sequenceIndex(index)
                    || linkedMapItems && LinkedMapItems.sequenceIndex(index))) {
                var key = ((Tree.Element)index.getElementOrRange()).getExpression();
                return new CastExpr(scalar(t.getTypeModel(),t),new RuntimeMemberCall(Kind.ERASED,
                        expr(index.getPrimary()),"getFromFirst",List.of(expr(key)),loc(t)),loc(t));
            }
        }
        if (linkedModulesGetter != null) {
            if (t instanceof Tree.BaseMemberExpression member && LinkedDeclarationContainers.singleton(member))
                return new RuntimeCall(LinkedDeclarationContainers.MODULES, linkedModulesGetter.owner(),
                        linkedModulesGetter.member(), List.of(), loc(member));
            if (t instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() instanceof Value) {
                var slot = LinkedDeclarationContainers.member(member);
                if (slot != null) return declarationContainerMember(member, slot, List.of(), t);
            }
            if (t instanceof Tree.IndexExpression index && LinkedDeclarationContainers.index(index)) {
                var key = ((Tree.Element) index.getElementOrRange()).getExpression();
                return new CastExpr(scalar(t.getTypeModel(), t), new RuntimeMemberCall(Kind.ERASED,
                        expr(index.getPrimary()), "getFromFirst", List.of(expr(key)), loc(t)), loc(t));
            }
        }
        if (t instanceof Tree.StaticMemberOrTypeExpression member && applicationIterableMember(member))
            reject(member, "Projected standalone Iterable members require a direct call");
        if (linkedFloatArray) {
            if (t instanceof Tree.AssignOp assignment && ungroup(assignment.getLeftTerm()) instanceof Tree.IndexExpression index
                    && LinkedFloatArray.index(index)) return linkedFloatArrayAssignment(index, assignment.getRightTerm(), assignment);
            if (t instanceof Tree.IndexExpression index && !index.getAssigned() && LinkedFloatArray.index(index)) {
                var key = ((Tree.Element) index.getElementOrRange()).getExpression();
                return linkedFloatArrayRead(expr(index.getPrimary()), expr(key), index);
            }
            if (t instanceof Tree.QualifiedMemberExpression member) {
                var slot = LinkedFloatArray.slot(member);
                if (slot == LinkedFloatArray.Slot.REST)
                    return new RuntimeCall(LinkedFloatIndex.LIST, ListPrefixRuntimeProduct.OWNER, "$floatRest",
                            List.of(expr(member.getPrimary())), loc(member));
                if (slot == LinkedFloatArray.Slot.SIZE || slot == LinkedFloatArray.Slot.EMPTY)
                    return new RuntimeMemberCall(slot == LinkedFloatArray.Slot.SIZE ? Kind.INTEGER : Kind.BOOLEAN,
                            expr(member.getPrimary()), slot == LinkedFloatArray.Slot.SIZE ? "getSize" : "getEmpty",
                            List.of(), loc(member));
            }
        }
        if (linkedFloatIndexed && t instanceof Tree.QualifiedMemberExpression member) {
            var slot = LinkedFloatIndex.slot(member);
            if (slot == LinkedFloatIndex.Slot.SIZE || slot == LinkedFloatIndex.Slot.REST) {
                var source = boundary(expr(member.getPrimary()), LinkedFloatIndex.LIST, member);
                if (slot == LinkedFloatIndex.Slot.SIZE)
                    return new RuntimeMemberCall(Kind.INTEGER, source, "getSize", List.of(), loc(member));
                return new RuntimeCall(LinkedFloatIndex.LIST, ListPrefixRuntimeProduct.OWNER, "$floatRest", List.of(source), loc(member));
            }
        }
        if (linkedFormatHelpers && t instanceof Tree.QualifiedMemberExpression member && LinkedFormatText.reversed(member))
            return new RuntimeCall(Kind.STRING, LanguageRuntime.STRING, "getReversed",
                    List.of(expr(member.getPrimary())), loc(member));
        if (linkedFormatHelpers && t instanceof Tree.RangeOp range && LinkedCharacterSpan.exact(range.getTypeModel(), unit)) {
            var start = expr(range.getLeftTerm());
            var end = expr(range.getRightTerm());
            consume(start, Kind.CHARACTER, range.getLeftTerm());
            consume(end, Kind.CHARACTER, range.getRightTerm());
            return new ConstructExpr(LinkedCharacterSpan.CARRIER, CharacterSpanRuntimeProduct.OWNER, List.of(start, end), loc(range));
        }
        if (linkedBuilder && t instanceof Tree.QualifiedMemberExpression member
                && LinkedStringBuilder.slot(member) == LinkedStringBuilder.Slot.STRING)
            return new RuntimeMemberCall(Kind.STRING, expr(member.getPrimary()), "getString", List.of(), loc(member));
        if (integerParser != null) {
            var parserExpression = integerParserExpression(t);
            if (parserExpression != null) return parserExpression;
        }
        if (linkedInternalMap) {
            if (t instanceof Tree.IndexExpression index && LinkedMapRuntime.index(index, linkedTypeParameterMaps)) {
                var key = ((Tree.Element) index.getElementOrRange()).getExpression();
                return linkedMapRead(expr(index.getPrimary()), LinkedMapRuntime.Slot.GET,
                        List.of(entryTupleBox(expr(key), key)), t.getTypeModel(), t);
            }
            if (t instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() instanceof Value) {
                var slot = LinkedMapRuntime.slot(member, linkedTypeParameterMaps);
                if (slot == LinkedMapRuntime.Slot.KEYS) {
                    if (keyViews == null)
                        reject(member, "Checked Map and Correspondence keys require the unlinked Set-valued refinement");
                    var face = LinkedMapRuntime.face(member.getPrimary().getTypeModel(), unit);
                    var binding = face == LinkedMapRuntime.MAP ? keyViews.map() : keyViews.correspondence();
                    return new RuntimeMemberCall(face == LinkedMapRuntime.MAP ? LinkedKeyViews.SET : LinkedKeyViews.CATEGORY,
                            expr(member.getPrimary()), binding.member(), List.of(), loc(member));
                }
                if (slot == LinkedMapRuntime.Slot.SIZE || slot == LinkedMapRuntime.Slot.EMPTY)
                    return linkedMapRead(expr(member.getPrimary()), slot, List.of(), t.getTypeModel(), t);
            }
            if (t instanceof Tree.InOp membership) {
                var receiver = membership.getRightTerm();
                var face = LinkedMapRuntime.face(receiver.getTypeModel(), unit);
                if (face == LinkedMapRuntime.MAP || face == LinkedMapRuntime.COLLECTION) {
                    var prelude = new ArrayList<Statement>();
                    var value = snapshotArgument(entryTupleBox(expr(membership.getLeftTerm()), membership), prelude);
                    return region(prelude, linkedMapRead(expr(receiver), LinkedMapRuntime.Slot.CONTAINS,
                            List.of(value), t.getTypeModel(), t), t);
                }
            }
        }
        if (keyViews != null) {
            if (t instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() instanceof Value) {
                var supported = LinkedKeyViews.member(member);
                if (supported != null) return keyViewMember(member, supported, List.of(), t);
            }
            if (t instanceof Tree.InOp membership
                    && LinkedKeyViews.face(membership.getRightTerm().getTypeModel(), unit) != null) {
                var prelude = new ArrayList<Statement>();
                var value = snapshotArgument(entryTupleBox(expr(membership.getLeftTerm()), membership), prelude);
                var result = new RuntimeMemberCall(Kind.BOOLEAN, expr(membership.getRightTerm()), "contains", List.of(value), loc(t));
                return region(prelude, result, t);
            }
            if ((t instanceof Tree.EqualOp || t instanceof Tree.NotEqualOp) && t instanceof Tree.BinaryOperatorExpression equality
                    && LinkedKeyViews.face(equality.getLeftTerm().getTypeModel(), unit) == LinkedKeyViews.SET) {
                var same = new RuntimeMemberCall(Kind.BOOLEAN, expr(equality.getLeftTerm()), "equals",
                        List.of(entryTupleBox(expr(equality.getRightTerm()), t)), loc(t));
                return t instanceof Tree.NotEqualOp ? new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, same, loc(t)) : same;
            }
        }
        if (linkedString && t instanceof Tree.QualifiedMemberExpression member) {
            var slot = LinkedString.slot(member, linkedListPrefix);
            if (slot != null) {
                if (!(member.getDeclaration() instanceof Value))
                    reject(member, "Linked String and Character collection members require a direct call");
                return linkedStringMember(slot, member.getPrimary(), List.of(), member, false);
            }
        }
        if (linkedFloatParser && t instanceof Tree.IndexExpression index && !index.getAssigned()
                && LinkedString.exact(index.getPrimary().getTypeModel(), unit)
                && index.getElementOrRange() instanceof Tree.ElementRange range
                && range.getLowerBound() != null && range.getUpperBound() == null && range.getLength() != null) {
            var string = expr(index.getPrimary());
            var start = expr(range.getLowerBound());
            var length = expr(range.getLength());
            consume(string, Kind.STRING, index);
            consume(start, Kind.INTEGER, range);
            consume(length, Kind.INTEGER, range);
            return new RuntimeCall(Kind.STRING, LanguageRuntime.STRING, "measure", List.of(string, start, length), loc(index));
        }
        if (t instanceof Tree.InOp membership && (linkedFloatParser || integerParser != null)
                && LinkedString.exact(membership.getRightTerm().getTypeModel(), unit)
                && membership.getLeftTerm().getTypeModel().resolveAliases().isExactly(unit.getCharacterType())) {
            var element = expr(membership.getLeftTerm());
            var string = expr(membership.getRightTerm());
            consume(element, Kind.CHARACTER, membership);
            consume(string, Kind.STRING, membership);
            var binding = "$s" + nextSnapshot++;
            var boxed = linkedStringObject(new LocalRead(Kind.CHARACTER, binding, loc(membership)), membership);
            return region(List.of(stmt("local", binding, Kind.CHARACTER, element, List.of(), List.of(), membership)),
                    new RuntimeCall(Kind.BOOLEAN, LanguageRuntime.STRING, "contains", List.of(string, boxed), loc(membership)),
                    membership);
        }
        if (linkedString && t instanceof Tree.IndexExpression index && !index.getAssigned()
                && index.getElementOrRange() instanceof Tree.Element element
                && (LinkedString.exact(index.getPrimary().getTypeModel(), unit)
                    || LinkedString.SINGLETON.equals(LinkedString.carrier(index.getPrimary().getTypeModel(), unit)))) {
            return linkedStringMember(LinkedString.Slot.GET, index.getPrimary(), List.of(expr(element.getExpression())), index, false);
        }
        if (linkedArraySequenceSlices != null && t instanceof Tree.QualifiedMemberExpression member
                && linkedArraySequenceSlices.reversal(member))
            return new RuntimeMemberCall(LinkedSingleton.OPTIONAL_SEQUENCE, linkedSpanReceiver(member),
                    "getReversed", List.of(), loc(member));
        if (usesLinkedEmptySlots()) {
            if (t instanceof Tree.BaseMemberExpression member) {
                var singleton = LinkedEmptySequence.singleton(member.getDeclaration(), unit);
                if (singleton != null && (sequences == null || sourceLibrary || singleton.equals(LanguageRuntime.EMPTY_ITERATOR)))
                    return linkedEmptySingleton(singleton, t);
            }
            if (sourceLibrary && t instanceof Tree.Tuple tuple && LinkedTuple.TUPLE.equals(linkedTupleType(t.getTypeModel()))) {
                var args = tuple.getSequencedArgument().getPositionalArguments();
                if (args.size() != 1 || !(args.getFirst() instanceof Tree.ListedArgument))
                    reject(tuple, "Linked Tuple literals require one listed Integer and the canonical empty tail");
                return linkedTuple((Tree.ListedArgument) args.getFirst(), null, tuple);
            }
            if (t instanceof Tree.Tuple && linkedEmptyReceiver(t)
                    && LinkedEmptySequence.EMPTY.equals(linkedSequenceCarrier(t.getTypeModel())))
                return linkedEmptySingleton(LanguageRuntime.EMPTY_SINGLETON, t);
            if (t instanceof Tree.QualifiedMemberExpression member) {
                var slot = linkedSequenceSlot(member);
                if (member.getDeclaration() instanceof Value && slot != null
                        && (linkedEmptyReceiver(member.getPrimary()) || linkedEmptyLiteralMember(member)))
                    return linkedEmptyMember(slot, linkedEmptyOperand(member.getPrimary()), List.of(), member, false);
                if (slot != null) rejectPrivateSingletonSlot(member.getPrimary(), member);
                if (indexedMember(member.getDeclaration()) && LinkedSingleton.singleton(linkedTupleReceiver(member.getPrimary())))
                    reject(member, "Singleton.indexed requires a private receiver. This value uses the public Singleton view");
                if (linkedTupleReceiver(member.getPrimary()) != null)
                    reject(member, "Member is outside the projected public Tuple, Sequence and Iterator slots");
            }
            if (t instanceof Tree.IndexExpression index) {
                if (linkedSequenceIndexed(index)
                        && (linkedEmptyReceiver(index.getPrimary()) || LinkedEmptySequence.literal(index.getPrimary())))
                    return linkedEmptyMember(LinkedEmptySequence.Slot.GET, linkedEmptyOperand(index.getPrimary()),
                            List.of(expr(((Tree.Element) index.getElementOrRange()).getExpression())), index, false);
                if (LinkedSingleton.indexed(index, linkedOptionalSingleton)) rejectPrivateSingletonSlot(index.getPrimary(), index);
                if (linkedTupleReceiver(index.getPrimary()) != null)
                    reject(index, "Public Tuple indexing requires a single Integer index");
            }
        }
        if (!trustedPlatform.isEmpty()) {
            var call = t instanceof Tree.InvocationExpression invocation ? invocation : null;
            var primary = call == null ? t : call.getPrimary();
            if (primary instanceof Tree.StaticMemberOrTypeExpression member) {
                var access = platformAccess(member, call);
                if (access != null) return access;
            }
        }
        if (t instanceof Tree.Outer outer && streamSliceOuter.containsKey(outer))
            return sliceField(streamSliceOuter.get(outer), outer);
        if (t instanceof Tree.Outer outer && insideReverseBody())
            return sliceField(reverseOuter, outer);
        if (t instanceof Tree.Outer outer && insideSubsequenceBody())
            return sliceField(subsequenceOuter, outer);
        if (linkedEntryTuple && t instanceof Tree.Tuple tuple && EntryTupleMetamodelProduct.pair(tuple.getTypeModel(), unit)) {
            var listed = tuple.getSequencedArgument().getPositionalArguments();
            if (listed.size() != 2 || !listed.stream().allMatch(Tree.ListedArgument.class::isInstance))
                reject(tuple, "Registered Tuple requires two listed arguments");
            var first = ((Tree.ListedArgument) listed.getFirst()).getExpression();
            var last = ((Tree.ListedArgument) listed.getLast()).getExpression();
            return new RuntimeCall(EntryTupleMetamodelProduct.PAIR_TYPE, LanguageRuntime.TUPLE, "pair",
                    List.of(entryTupleDescriptor(first.getTypeModel(), first), entryTupleDescriptor(last.getTypeModel(), last),
                            entryTupleBox(expr(first), first), entryTupleBox(expr(last), last)), loc(tuple));
        }
        if (t instanceof Tree.EntryOp entry)
            return constructEntry(entry, List.of(entry.getLeftTerm(), entry.getRightTerm()));
        if (t instanceof Tree.QualifiedMemberExpression member && (hasEntryOwner(member.getPrimary().getTypeModel())
                || linkedEntryTuple && EntryTupleMetamodelProduct.entry(member.getPrimary().getTypeModel(), unit)))
            return entryRead(member);
        if (t instanceof Tree.LetExpression let) return let(let);
        if (t instanceof Tree.QualifiedMemberExpression member && indexedMember(member.getDeclaration()))
            return indexedRead(member);
        if (t instanceof Tree.QualifiedMemberExpression member && adjacentMember(member.getDeclaration()))
            return adjacentRead(member);
        if (t instanceof Tree.OfOp of) {
            if(!(owner instanceof ClassOrInterface c) || !numericProtocols.contains(c)
                    || !(ungroup(of.getTerm()) instanceof Tree.This)
                    || of.getTypeModel().getDeclaration()!=c.getSelfType().getDeclaration())
                reject(of,"Self narrowing requires owning this and its exact single self case");
            return boundary(self(of),scalar(of.getTypeModel(),of),of);
        }
        if(t instanceof Tree.BitwiseOp bitwise && !bitwise.getBinary() || t instanceof Tree.BitwiseAssignmentOp assignment && !assignment.getBinary())
            reject(t,"Set operators are outside the admitted Binary surface");
        if(update(t)) return updateExpr(t);
        if (t instanceof Tree.IsOp test)
            return exactCaseTest(expr(test.getTerm()),test.getTerm().getTypeModel(),test.getType().getTypeModel(),false,test);
        if (t instanceof Tree.Nonempty test) {
            if (integerRangeOrEmpty && integerSpan.integerRangeOrEmpty(test.getTerm().getTypeModel()))
                return new CaseTest(expr(test.getTerm()), IntegerSpanLowering.RANGE, false, loc(test));
            if (sequenceShape(test.getTerm().getTypeModel()) == null) reject(test,"Nonempty requires an exact sequence");
            var value = expr(test.getTerm());
            if (LinkedEmptyOrSingleton.RESULT.equals(value.type()))
                reject(test, "The public optional sequence supports the exact Empty case test");
            return new CaseTest(value,nonemptySequenceCarrier(),false,loc(test));
        }
        if (t instanceof Tree.Tuple tuple) {
            if (hasTupleOwner(tuple.getTypeModel(), unit)) return tupleValue(tuple);
            if (sequences == null || tuple.getTypeModel().getDeclaration() != sequences.empty().declaration())
                reject(tuple,"Fixed Tuple values require exact local storage or a direct positional read");
            return emptySequence(tuple);
        }
        if (t instanceof Tree.IndexExpression index) {
            if (hasTupleOwner(index.getPrimary().getTypeModel(), unit)) return tupleIndex(index);
            return index.getElementOrRange() instanceof Tree.ElementRange range ? sequenceRange(index, range) : sequenceIndex(index);
        }
        if (t instanceof Tree.QualifiedMemberExpression member && sequenceSplitSlot(member.getDeclaration()))
            reject(member, "Sequence split requires a direct call on an admitted sequence");
        if (t instanceof Tree.QualifiedMemberExpression member && hasTupleOwner(member.getPrimary().getTypeModel(), unit))
            return tupleProperty(member);
        if (t instanceof Tree.WithinOp within) return within(within);
        if (t instanceof Tree.SequenceEnumeration sequence) {
            var floats = linkedFloatInputs.contains(sequence) ? LinkedFloatArray.listed(sequence.getSequencedArgument(), unit) : null;
            return floats == null ? enumeration(sequence) : linkedListedFloats(floats, sequence, false);
        }
        if (t instanceof Tree.FunctionArgument f) return lambda(f);
        if (t instanceof Tree.IfExpression i) return conditional(i);
        if (t instanceof Tree.SwitchExpression choice) return switchExpression(choice);
        if (t instanceof Tree.DefaultOp d) return defaulting(d);
        if (t instanceof Tree.ThenOp then) {
            var test = expr(then.getLeftTerm());
            var yes = expr(then.getRightTerm());
            if (integerParser != null && yes.type() == Kind.INTEGER
                    && then.getTypeModel().isExactly(unit.getOptionalType(unit.getIntegerType()))) {
                var result = optionalPrimitive(Kind.INTEGER);
                return new SelectExpr(result, test, boundary(yes, result, then),
                        boundary(new NullLiteral(loc(then)), result, then), loc(then));
            }
            if (yes.type() != Kind.STRING) reject(then, "Standalone then requires physically non-null String RHS");
            return select(test, yes, new NullLiteral(loc(then)), then, then.getTypeModel());
        }
        if (t instanceof Tree.InvocationExpression call) return call(call, false);
        if (t instanceof Tree.RangeOp range) {
            if (integerSpan == null || !integerSpan.integerRange(range.getTypeModel())
                    || !range.getLeftTerm().getTypeModel().isExactly(unit.getIntegerType())
                    || !range.getRightTerm().getTypeModel().isExactly(unit.getIntegerType()))
                reject(range, "Executable saved span requires genuine Range<Integer> and Integer endpoints");
            var first = expr(range.getLeftTerm());
            var last = expr(range.getRightTerm());
            consume(first, Kind.INTEGER, range.getLeftTerm());
            consume(last, Kind.INTEGER, range.getRightTerm());
            return new DirectCall(IntegerSpanLowering.RANGE, bind(integerSpan.factory().getDeclarationModel()), List.of(first, last), loc(range));
        }
        if (t instanceof Tree.SegmentOp measure) {
            if (!integerRangeOrEmpty || !integerSpan.integerRangeOrEmpty(measure.getTypeModel())
                    || !measure.getLeftTerm().getTypeModel().isExactly(unit.getIntegerType())
                    || !measure.getRightTerm().getTypeModel().isExactly(unit.getIntegerType()))
                reject(measure, "Executable measure requires genuine Range<Integer>|[] and Integer operands");
            var first = expr(measure.getLeftTerm());
            var size = expr(measure.getRightTerm());
            consume(first, Kind.INTEGER, measure.getLeftTerm());
            consume(size, Kind.INTEGER, measure.getRightTerm());
            return new DirectCall(RANGE_OR_EMPTY, bind(integerSpan.measure().factory().getDeclarationModel()),
                    List.of(first, size), loc(measure));
        }
        if (t instanceof Tree.QualifiedMemberExpression member && rangeReceiver(member)) {
            var slot = integerSpan.endpointSlot(member.getDeclaration());
            if (!rangeCase(member.getPrimary()))
                reject(member, "An integer Range requires a checked nonempty case");
            if (slot != null) {
                var endpoint = !rangeCollections ? bind(slot) : slot == integerSpan.first()
                        ? IntegerRangeCollections.FIRST : IntegerRangeCollections.LAST;
                return new MemberCall(Kind.INTEGER, receiver(member), endpoint, List.of(), loc(member));
            }
            if (rangeCollections && integerSpan.collectionSlot(member.getDeclaration()))
                return switch (member.getDeclaration().getName()) {
                    case "size" -> new MemberCall(Kind.INTEGER, receiver(member),
                            memberBinding(originalIterable.getDirectMember("size", null, false)), List.of(), loc(member));
                    case "reversed" -> new MemberCall(SEQUENTIAL, receiver(member), memberBinding(sequences.reversal().slot()),
                            List.of(), loc(member));
                    default -> throw unsupportedRangeMember(member);
                };
            throw unsupportedRangeMember(member);
        }
        if (t instanceof Tree.StaticMemberOrTypeExpression member && collectMember(member))
            return collectReference(member);
        if (selectedSequenceBody() && t instanceof Tree.QualifiedMemberExpression member
                && arrayOperations.containsKey(member.getDeclaration())) {
            var method = arrayMethod(member.getDeclaration(), member);
            return new MemberCall(OPEN_STREAM_OPTIONAL,expr(member.getPrimary()),method.binding(),List.of(),loc(member));
        }
        if (array != null && t instanceof Tree.QualifiedMemberExpression member
                && member.getPrimary().getTypeModel() != null
                && member.getPrimary().getTypeModel().resolveAliases().getDeclaration() == array.declaration()) {
            boolean empty = member.getDeclaration() == array.empty().getDeclarationModel();
            if (empty || member.getDeclaration() == array.size().getDeclarationModel())
                return new MemberCall(empty ? Kind.BOOLEAN : Kind.INTEGER, receiver(member),
                        empty ? ArrayOwner.EMPTY : ArrayOwner.SIZE, List.of(), loc(member));
            if (sequences != null && member.getDeclaration() == sequences.arraySequenceMethod())
                return property(member.getDeclaration(),receiver(member),member,member.getTypeModel());
            reject(member, "Array supports empty, size and iterator()" + (sequences == null ? "" : " and sequence()"));
        }
        if(t instanceof Tree.This && primitiveReceiver!=null) return primitiveReceiver;
        if (linkedCharacter != null && t instanceof Tree.QualifiedMemberExpression member) {
            if (LinkedCharacter.property(member)) {
                var method = LinkedCharacter.propertyName(member.getDeclaration());
                var call = new RuntimeCall(scalar(member.getTypeModel(), member), LanguageRuntime.CHARACTER,
                        method, List.of(characterReceiver(member)), loc(member));
                // The native hash returns int. Widen before any Ceylon Integer operation consumes it.
                return method.equals("hashCode") ? new CastExpr(Kind.INTEGER, call, loc(member)) : call;
            }
            if (linkedCharacter.application(member.getPrimary().getTypeModel()) && member.getDeclaration() instanceof Value
                    && linkedCharacter.protocols.containsKey(member.getDeclaration().getContainer()))
                return characterProtocolCall(member, List.of(), member);
        }
        if (!sourceLibrary) {
            var callable = checkedCallableReference(t);
            if (callable != null) return callable;
        }
        if (linkedTypeMetamodel && !sourceLibrary && t instanceof Tree.QualifiedMemberExpression member
                && member.getMemberOperator() instanceof Tree.MemberOp && !member.getStaticMethodReference()
                && (closedMetamodelType(member.getPrimary().getTypeModel()) || linkedAppliedInterface
                    && LinkedAppliedInterface.APPLIED.equals(LinkedAppliedInterface.face(member.getPrimary().getTypeModel(), unit)))
                && member.getDeclaration() == unit.getObjectDeclaration().getDirectMember("string", null, false))
            return new RuntimeMemberCall(Kind.STRING, expr(member.getPrimary()), "toString", List.of(), loc(member));
        if (linkedFloatDirect && t instanceof Tree.QualifiedMemberExpression member
                && FloatDirectRuntimeProduct.target(member) instanceof Value property)
            return linkedFloatMember(member, property, List.of(), member);
        if(t instanceof Tree.QualifiedMemberExpression m && nativeType(m.getPrimary().getTypeModel())) return nativeProperty(m);
        if (linkedFloatParser && t instanceof Tree.QualifiedMemberExpression member
                && member.getMemberOperator() instanceof Tree.MemberOp && !member.getStaticMethodReference()
                && ungroup(member.getPrimary()) instanceof Tree.BaseMemberExpression read
                && bindingKinds.get(read.getDeclaration()) == CaughtFailure.JVM_EXCEPTION
                && member.getDeclaration() == ((ClassOrInterface) unit.getLanguageModuleDeclaration("Throwable"))
                        .getDirectMember("message", null, false))
            return new RuntimeCall(Kind.STRING, FloatParserRuntimeProduct.UTIL, "throwableMessage",
                    List.of(localRead(read.getDeclaration(), read)), loc(member));
        if (linkedParseFailure != null && t instanceof Tree.QualifiedMemberExpression member
                && LinkedFloatParseResult.message(member))
            return new RuntimeMemberCall(Kind.STRING, receiver(member), "getMessage", List.of(), loc(member));
        if (t instanceof Tree.QualifiedMemberExpression member && originalResources != null
                && member.getDeclaration() == originalResources.cause() && member.getMemberOperator() instanceof Tree.MemberOp
                && !member.getStaticMethodReference()) {
            var target = expr(member.getPrimary());
            consume(target, ThrowableValue.PRESENT, member);
            return new MemberCall(ThrowableValue.OPTIONAL, boundary(target, ThrowableValue.PRESENT, member),
                    "getCause", List.of(), loc(member));
        }
        if (t instanceof Tree.This) {
            if (owner == null) reject(t, "this requires an admitted instance");
            return self(t);
        }
        if (t instanceof Tree.QualifiedMemberExpression m && storage.containsKey(m.getDeclaration()) && !m.getDeclaration().isShared()) {
            if (!(m.getPrimary() instanceof Tree.This) || m.getDeclaration().getContainer() != owner) reject(m, "Private storage requires owning this");
            self(t);
            return new FieldRead(required(bindingKinds.get(m.getDeclaration())), storage.get(m.getDeclaration()), loc(t));
        }
        if (t instanceof Tree.QualifiedMemberExpression m
                && (members.contains(m.getDeclaration()) || (objectString != null && m.getDeclaration() == objectString))) {
            return property(m.getDeclaration(), receiver(m), t, t.getTypeModel());
        }
        if (t instanceof Tree.BaseMemberExpression m) {
            var d = required(m.getDeclaration());
            if (floatAbsence != null && floatAbsence.extrema(d) != null)
                reject(m, "Polymorphic Float extrema values require direct local application");
            if (incomingSuperParameters != null && incomingSuperParameters.contains(d)) return localRead(d, m);
            if (entryConstructorParameters.contains(d))
                reject(m, "Entry constructor callbacks require direct invocation in their helper");
            if (entryMemberParameters.contains(d))
                reject(m, "Entry member callbacks require direct invocation in their helper");
            var capture = verifiedCaptures.get(d);
            if (capture != null) return sliceField(capture, m);
            if (sequences != null && d == sequences.emptyObject().syntax().getDeclarationModel()) return emptySequence(m);
            if (sequences != null && d == sequences.emptyIterator().syntax().getDeclarationModel())
                return new CastExpr(references.get(originalIterator),new SingletonRead(EMPTY_ITERATOR,loc(m)),loc(m));
            var linkedObject = linkedRuntimeObjects.get(d);
            if (linkedObject != null) return new SingletonRead(linkedObject, loc(t));
            if (runtimeObject(d))
                reject(t, "Runtime and system objects require the runtime-objects language runtime JAR");
            var singleton = singletons.get(d);
            if (singleton != null) {
                var ref = required(references.get(singleton.getAnonymousClass()));
                return new SingletonRead(ref, loc(t));
            }
            if (storage.containsKey(d) && !d.isShared() && d.getContainer() == owner) {
                self(t); return new FieldRead(required(bindingKinds.get(d)), storage.get(d), loc(t));
            }
            if (functions.contains(d) && d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) return reference(f, null, t);
            if (nonReturningGetters.contains(d))
                reject(t, "Nothing getter requires use as a return, argument or Boolean conditional arm");
            if (topLevelValues.contains(d))
                return new DirectCall(scalar(((Value)d).getType(), t), bind(d), List.of(), loc(t));
            if (members.contains(d) || (objectString != null && d == objectString))
                return property(d, self(t), t, t.getTypeModel());
            if (nativeNumbers != null && nativeDeclaration(d, nativeNumbers.infinity())) {
                if (linkedJvmLeaves) return jvmLeafCall(VerifiedJvmLeaves.Leaf.INFINITY, Kind.FLOAT, List.of(), t);
                return new FloatLiteral(Double.POSITIVE_INFINITY, loc(t));
            }
            if (language(d, "null")) return new NullLiteral(loc(t));
            var kind = bindingKinds.get(d);
            if (kind == FIXED_TUPLE) return tupleValue(t);
            if (kind != null && bindings.containsKey(d)) return localRead(d, t);
        }
        Kind k = scalar(t.getTypeModel(), t);
        if (t instanceof Tree.FloatLiteral n) return floating(n);
        if (t instanceof Tree.NaturalLiteral n) return integer(n, false);
        if (t instanceof Tree.CharLiteral character) return new CharacterLiteral(character.getText().codePointAt(1), loc(character));
        if (t instanceof Tree.StringLiteral s) return string(s);
        if (t instanceof Tree.StringTemplate st) {
            var parts = new ArrayList<Expr>();
            for (int i = 0; i < st.getStringLiterals().size(); i++) {
                parts.add(string(st.getStringLiterals().get(i)));
                if (i < st.getExpressions().size()) {
                    var part = expr(st.getExpressions().get(i));
                    if(owner==arithmeticOwners.get("Integral") && openArithmetic(st.getExpressions().get(i).getTypeModel()))
                        part=new MemberCall(Kind.STRING,new CastExpr(references.get(owner),part,loc(st)),bind(objectString),List.of(),loc(st));
                    if (integerParser != null && part.type() == Kind.CHARACTER)
                        part = new RuntimeCall(Kind.STRING, LanguageRuntime.CHARACTER, "toString", List.of(part), loc(st));
                    nonNull(part, st.getExpressions().get(i)); scalarValue(part, st.getExpressions().get(i)); if(part.type()==Kind.BYTE) part=nativeOperation("toString",part,List.of(),Kind.STRING,st); parts.add(part);
                }
            }
            return new StringTemplate(parts, loc(t));
        }
        if (t instanceof Tree.BaseMemberExpression m) {
            var d = required(m.getDeclaration());
            if (d == unit.getTrueValueDeclaration() || d == unit.getFalseValueDeclaration())
                return new BooleanLiteral(d == unit.getTrueValueDeclaration(), loc(t));
            if (!bindings.containsKey(d) || functions.contains(d)) reject(t, "Only local scalar reads are supported");
            return new LocalRead(k, bind(d), loc(t));
        }
        if (t instanceof Tree.FlipOp flip) {
            if(nativeType(flip.getTerm().getTypeModel())) return nativeOperation("getNot",expr(flip.getTerm()),List.of(),k,t);
            var protocol=arithmeticOwners.get("Binary");arithmeticApplication(flip.getTerm().getTypeModel(),protocol,t);
            return property(protocol.getDirectMember("not",null,false),new CastExpr(references.get(protocol),expr(flip.getTerm()),loc(t)),t,t.getTypeModel());
        }
        if (t instanceof Tree.UnaryOperatorExpression u) {
            UnaryOperator op = t instanceof Tree.NegativeOp ? UnaryOperator.NEGATIVE
                    : t instanceof Tree.PositiveOp ? UnaryOperator.POSITIVE : t instanceof Tree.NotOp ? UnaryOperator.NOT : null;
            if (op == null) reject(t, "Unsupported unary operator");
            if (t instanceof Tree.NegativeOp && u.getTerm() instanceof Tree.NaturalLiteral n) return integer(n, true);
            if (op!=UnaryOperator.NOT && !nativeType(u.getTerm().getTypeModel()))
                return arithmeticUnary(u);
            var operand = expr(u.getTerm());
            nonNull(operand, u);
            if (op==UnaryOperator.NOT ? operand.type()!=Kind.BOOLEAN : !numeric(operand.type())) reject(t, "Unsupported unary operand");
            return k==Kind.BYTE?(op==UnaryOperator.POSITIVE?operand:nativeOperation("getNegated",operand,List.of(),k,t)):new UnaryExpr(k, op, operand, loc(t));
        }
        if (linkedModulesGetter != null && t instanceof Tree.BinaryOperatorExpression comparison
                && (comparison instanceof Tree.IdenticalOp || comparison instanceof Tree.EqualityOp)
                && LinkedDeclarationContainers.equality(comparison)) {
            var at = loc(t);
            var carrier = new Reference("ceylon.language.Identifiable");
            var left = new CastExpr(carrier, expr(comparison.getLeftTerm()), at);
            var right = new CastExpr(carrier, expr(comparison.getRightTerm()), at);
            if (comparison instanceof Tree.IdenticalOp) return new IdentityExpr(left, right, at);
            var equal = new RuntimeMemberCall(Kind.BOOLEAN, left, "equals", List.of(right), at);
            return comparison instanceof Tree.EqualOp ? equal : new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, equal, at);
        }
        if (linkedEntryTuple && t instanceof Tree.EqualityOp equality
                && EntryTupleMetamodelProduct.entry(equality.getLeftTerm().getTypeModel(), unit)
                && EntryTupleMetamodelProduct.entry(equality.getRightTerm().getTypeModel(), unit)) {
            var equal = new RuntimeMemberCall(Kind.BOOLEAN, expr(equality.getLeftTerm()), "equals",
                    List.of(expr(equality.getRightTerm())), loc(equality));
            return equality instanceof Tree.EqualOp ? equal : new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, equal, loc(equality));
        }
        if (linkedTypeMetamodel && !sourceLibrary && t instanceof Tree.EqualOp equality
                && closedMetamodelType(equality.getLeftTerm().getTypeModel())
                && closedMetamodelType(equality.getRightTerm().getTypeModel()))
            return new RuntimeMemberCall(Kind.BOOLEAN, expr(equality.getLeftTerm()), "equals",
                    List.of(expr(equality.getRightTerm())), loc(equality));
        if (t instanceof Tree.IdenticalOp b) {
            var left = expr(b.getLeftTerm()); var right = expr(b.getRightTerm());
            if (!(left.type() instanceof CaughtFailure || left.type() == ThrowableValue.PRESENT || identityValue(left))
                    || !(right.type() instanceof CaughtFailure || right.type() == ThrowableValue.PRESENT || identityValue(right)))
                reject(t, "Identity operands require admitted source instances or proven Identifiable parameters");
            return new IdentityExpr(left, right, loc(t));
        }
        if (t instanceof Tree.NotEqualOp b && comparisonValue(b.getLeftTerm().getTypeModel()) && comparisonValue(b.getRightTerm().getTypeModel()))
            return new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,new IdentityExpr(expr(b.getLeftTerm()),expr(b.getRightTerm()),loc(b)),loc(b));
        if (t instanceof Tree.NotEqualOp b && openOrdering(b.getLeftTerm().getTypeModel(),b.getRightTerm().getTypeModel())) {
            var binding = checkedAllocation == null ? "equals" : checkedAllocation.equality(b, b.getLeftTerm().getTypeModel());
            var equality=new MemberCall(Kind.BOOLEAN,expr(b.getLeftTerm()),binding,List.of(boundary(expr(b.getRightTerm()),Kind.ERASED,b)),loc(b));
            return new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,equality,loc(b));
        }
        if(t instanceof Tree.BinaryOperatorExpression b && nativeType(b.getLeftTerm().getTypeModel()) && nativeType(b.getRightTerm().getTypeModel())
                && (nativeKind(b.getLeftTerm().getTypeModel())==Kind.FLOAT || nativeKind(b.getRightTerm().getTypeModel())==Kind.FLOAT
                    || nativeKind(b.getLeftTerm().getTypeModel())==Kind.BYTE || nativeKind(b.getRightTerm().getTypeModel())==Kind.BYTE
                    || t instanceof Tree.PowerOp || t instanceof Tree.CompareOp || t instanceof Tree.UnionOp || t instanceof Tree.IntersectionOp)) return nativeOperator(b);
        if (t instanceof Tree.BinaryOperatorExpression b && characterType(b.getLeftTerm().getTypeModel())
                && characterType(b.getRightTerm().getTypeModel())) {
            var method = switch (t) {
                case Tree.CompareOp ignored -> "compare";
                case Tree.SmallerOp ignored -> "smallerThan";
                case Tree.LargerOp ignored -> "largerThan";
                case Tree.SmallAsOp ignored -> "notLargerThan";
                case Tree.LargeAsOp ignored -> "notSmallerThan";
                default -> null;
            };
            if (method != null)
                return new RuntimeCall(k, LanguageRuntime.CHARACTER, method,
                        List.of(expr(b.getLeftTerm()), expr(b.getRightTerm())), loc(b));
        }
        if (t instanceof Tree.BinaryOperatorExpression b
                && (t instanceof Tree.CompareOp || (t instanceof Tree.SmallerOp || t instanceof Tree.LargerOp
                    || t instanceof Tree.SmallAsOp || t instanceof Tree.LargeAsOp)
                    && !b.getLeftTerm().getTypeModel().resolveAliases().isExactly(unit.getIntegerType())))
            return comparisonOperator(b);
        if (t instanceof Tree.BinaryOperatorExpression b
                && (t instanceof Tree.SumOp || t instanceof Tree.DifferenceOp || t instanceof Tree.ProductOp || t instanceof Tree.QuotientOp || t instanceof Tree.RemainderOp || t instanceof Tree.PowerOp || t instanceof Tree.UnionOp || t instanceof Tree.IntersectionOp || t instanceof Tree.ScaleOp)
                && (t instanceof Tree.ScaleOp || !b.getLeftTerm().getTypeModel().isExactly(unit.getIntegerType()))
                && !(t instanceof Tree.SumOp && b.getLeftTerm().getTypeModel().isExactly(unit.getStringType())))
            return arithmeticOperator(b);
        if (t instanceof Tree.BinaryOperatorExpression b) {
            BinaryOperator op = switch (t) {
                case Tree.SumOp x -> BinaryOperator.ADD; case Tree.DifferenceOp x -> BinaryOperator.SUBTRACT; case Tree.ProductOp x -> BinaryOperator.MULTIPLY;
                case Tree.QuotientOp x -> BinaryOperator.DIVIDE; case Tree.RemainderOp x -> BinaryOperator.REMAINDER;
                case Tree.SmallerOp x -> BinaryOperator.LESS; case Tree.LargerOp x -> BinaryOperator.GREATER; case Tree.SmallAsOp x -> BinaryOperator.LESS_EQUAL;
                case Tree.LargeAsOp x -> BinaryOperator.GREATER_EQUAL; case Tree.EqualOp x -> BinaryOperator.EQUAL; case Tree.NotEqualOp x -> BinaryOperator.NOT_EQUAL;
                case Tree.AndOp x -> BinaryOperator.AND; case Tree.OrOp x -> BinaryOperator.OR; default -> null;
            };
            if (op == null) reject(t, "Unsupported binary operator");
            var left = expr(b.getLeftTerm()); var right = expr(b.getRightTerm());
            nonNull(left, b.getLeftTerm()); nonNull(right, b.getRightTerm());
            if (left.type() != right.type()) reject(t, "Binary operands must have the same scalar type");
            boolean valid = switch (op) {
                case EQUAL, NOT_EQUAL -> left.type() == Kind.INTEGER || left.type() == Kind.BOOLEAN
                        || left.type() == Kind.STRING || left.type() == Kind.CHARACTER;
                case AND, OR -> left.type() == Kind.BOOLEAN;
                case ADD -> left.type() == Kind.INTEGER || left.type() == Kind.STRING;
                case SUBTRACT, MULTIPLY, DIVIDE, REMAINDER, LESS, GREATER, LESS_EQUAL, GREATER_EQUAL -> left.type() == Kind.INTEGER;
            };
            if (!valid) reject(t, "Unsupported scalar operator operands");
            return new BinaryExpr(k, op, left, right, loc(t));
        }
        reject(t, "Unsupported JVM scalar expression: " + t.getNodeType());
        throw new AssertionError();
    }
    private Expr within(Tree.WithinOp within) {
        return within(within, this::expr);
    }
    private Expr within(Tree.WithinOp within, java.util.function.Function<Tree.Term, Expr> operandExpression) {
        var middle = within.getTerm();
        var lowerBound = within.getLowerBound();
        var upperBound = within.getUpperBound();
        var lower = lowerBound.getTerm();
        var upper = upperBound.getTerm();
        boolean character = linkedFloatParser && middle.getTypeModel().resolveAliases().isExactly(unit.getCharacterType());
        var checked = character ? unit.getCharacterType() : unit.getIntegerType();
        var kind = character ? Kind.CHARACTER : Kind.INTEGER;
        for (var operand : List.of(middle, lower, upper))
            if (!operand.getTypeModel().resolveAliases().isExactly(checked))
                reject(operand, character ? "Chained Character comparisons require three exact Character operands"
                        : "Chained comparisons require three exact Integer operands");
        // The original JVM saves the middle operand before evaluating either bound.
        var name = "$s" + nextSnapshot++;
        var captured = operandExpression.apply(middle);
        consume(captured, kind, middle);
        var read = new LocalRead(kind, name, loc(middle));
        var start = operandExpression.apply(lower);
        var end = operandExpression.apply(upper);
        consume(start, kind, lower);
        consume(end, kind, upper);
        var lowerOperator = lowerBound instanceof Tree.OpenBound ? BinaryOperator.LESS : BinaryOperator.LESS_EQUAL;
        var upperOperator = upperBound instanceof Tree.OpenBound ? BinaryOperator.LESS : BinaryOperator.LESS_EQUAL;
        var afterStart = withinBound(character, lowerOperator, start, read, lower);
        var beforeEnd = withinBound(character, upperOperator, read, end, upper);
        var result = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, afterStart, beforeEnd, loc(within));
        return region(List.of(stmt("local", name, kind, captured, List.of(), List.of(), middle)), result, within);
    }
    private Expr withinBound(boolean character, BinaryOperator operator, Expr left, Expr right, Node site) {
        return character ? new RuntimeCall(Kind.BOOLEAN, LanguageRuntime.CHARACTER,
                operator == BinaryOperator.LESS ? "smallerThan" : "notLargerThan", List.of(left, right), loc(site))
                : new BinaryExpr(Kind.BOOLEAN, operator, left, right, loc(site));
    }
    private Expr let(Tree.LetExpression expression) {
        var clause=expression.getLetClause();
        if(clause.getVariables().size()!=1 || !(clause.getVariables().getFirst() instanceof Tree.Variable))
            reject(expression,"Let expressions require one simple immutable binding");
        var variable=(Tree.Variable)clause.getVariables().getFirst(); var model=variable.getDeclarationModel();
        if(model.isVariable() || variable.getSpecifierExpression()==null) reject(variable,"Let binding must be immutable and eagerly initialized");
        var initializer=variable.getSpecifierExpression().getExpression();
        var value=expr(initializer);
        var kind = localKind(model, variable.getType(), initializer, value, variable);
        if(kind!=Kind.BYTE && kind!=Kind.INTEGER && kind!=Kind.FLOAT && kind!=Kind.BOOLEAN && kind!=Kind.STRING && !(kind instanceof Reference)
                && !(kind instanceof Variable) && kind!=Kind.ERASED && !(kind instanceof UnionValue))
            reject(variable,"Let bindings require a scalar, admitted union, reference or proven self value");
        if((kind instanceof Variable || kind==Kind.ERASED) && !openArithmetic(model.getType())) reject(variable,"Let self values require a proven self owner");
        exactStreams(initializer,model.getType(),variable);
        if(!(kind instanceof UnionValue))nonNull(value,variable);
        consume(value,kind,variable);
        if (kind == OBJECT || kind instanceof UnionValue) value = boundary(value, kind, variable);
        var previous=bindingKinds.put(model,kind); var name=bind(model);
        try {
            return region(List.of(stmt("local",name,kind,value,List.of(),List.of(),variable)),expr(clause.getExpression()),expression);
        } finally { if(previous==null) bindingKinds.remove(model); else bindingKinds.put(model,previous); }
    }
    private static Tree.Destructure tupleLetDestructure(Tree.LetStatement let) {
        if (let.getMainToken() == null || !"let".equals(let.getMainToken().getText()) || let.getVariables().size() != 1
                || !(let.getVariables().getFirst() instanceof Tree.Destructure destructure)
                || !(destructure.getPattern() instanceof Tree.TuplePattern)
                || destructure.getSpecifierExpression() == null) return null;
        return destructure;
    }
    static List<Tree.Variable> tupleLetBindings(Tree.LetStatement let) {
        var destructure = tupleLetDestructure(let);
        return destructure == null ? List.of() : plainPairBindings(destructure.getPattern());
    }
    private static List<Tree.Variable> plainPairBindings(Tree.Pattern pattern) {
        if (!(pattern instanceof Tree.TuplePattern tuple) || tuple.getPatterns().size() != 2) return List.of();
        var first = plainPatternBinding(tuple.getPatterns().getFirst());
        var last = plainPatternBinding(tuple.getPatterns().getLast());
        return first == null || last == null ? List.of() : List.of(first, last);
    }
    private static List<Tree.Variable> entryPatternBindings(Tree.KeyValuePattern pattern, boolean inferredOnly) {
        var key = inferredOnly ? plainPatternBinding(pattern.getKey()) : immutablePatternBinding(pattern.getKey());
        var item = inferredOnly ? plainPatternBinding(pattern.getValue()) : immutablePatternBinding(pattern.getValue());
        return key == null || item == null ? List.of() : List.of(key, item);
    }
    private static Tree.Variable plainPatternBinding(Tree.Pattern pattern) {
        var binding = immutablePatternBinding(pattern);
        return binding != null && binding.getType() instanceof Tree.ValueModifier type && type.getMainToken() == null
                ? binding : null;
    }
    private static Tree.Variable immutablePatternBinding(Tree.Pattern pattern) {
        if (!(pattern instanceof Tree.VariablePattern variable)) return null;
        var binding = variable.getVariable();
        if (binding.getType() == null || binding.getType() instanceof Tree.SequencedType
                || binding.getIdentifier() == null || binding.getIdentifier().getText().equals("_")
                || !binding.getParameterLists().isEmpty()
                || binding.getDeclarationModel() != null && binding.getDeclarationModel().isVariable()) return null;
        return binding;
    }
    private void addEntryBindings(List<Statement> statements, Tree.KeyValuePattern pattern, Type type, Expr saved) {
        var bindings = entryPatternBindings(pattern, true);
        if (bindings.isEmpty() || !hasEntryOwner(type) || !entryApplications.containsKey(saved.type()))
            reject(pattern, "Entry traversal requires two plain immutable names and an exact Entry stream");
        for (int i = 0; i < bindings.size(); i++) {
            var variable = bindings.get(i);
            annotations(variable, false);
            var declaration = variable.getDeclarationModel();
            var field = originalEntry.fields().get(i).getDeclarationModel();
            var read = entryMemberRead(type.resolveAliases(), field, declaration.getType(), saved, variable);
            bindingKinds.put(declaration, read.type());
            statements.add(stmt("local", bind(declaration), read.type(), read, List.of(), List.of(), variable));
        }
    }
    private List<Statement> tupleLet(Tree.LetStatement let) {
        var bindings = tupleLetBindings(let);
        if (bindings.isEmpty()) reject(let, "Tuple let requires one pattern with two plain immutable names");
        var destructure = tupleLetDestructure(let);
        var rhs = destructure.getSpecifierExpression().getExpression();
        var type = rhs.getTypeModel();
        if (!hasTupleOwner(type, unit)) reject(rhs, "Tuple let requires a checked fixed pair");
        var shape = tupleShape(rhs);
        if (shape.terminal() != null || shape.positions().size() != 2)
            reject(rhs, "Tuple let requires a checked fixed pair");
        var value = expr(rhs);
        consume(value, FIXED_TUPLE, rhs);
        var temporary = "$s" + nextSnapshot++;
        var statements = new ArrayList<Statement>(3);
        statements.add(stmt("local", temporary, FIXED_TUPLE, value, List.of(), List.of(), rhs));
        var saved = new LocalRead(FIXED_TUPLE, temporary, loc(let));
        var projected = projectedStreamPair(type, unit) != null;
        var reference = projected ? references.get(originalIterable) : sequencePair(type, unit) != null ? SEQUENTIAL : null;
        addTupleBindings(statements, bindings, shape.positions(), saved, reference, "Tuple let");
        return statements;
    }
    private void addTupleBindings(List<Statement> statements, List<Tree.Variable> bindings, List<Type> positions,
            Expr saved, Reference reference, String operation) {
        for (int index = 0; index < bindings.size(); index++) {
            var variable = bindings.get(index);
            annotations(variable, false);
            var declaration = variable.getDeclarationModel();
            var position = declaration.getType();
            var declared = positions.get(index);
            boolean same = reference != null && reference.equals(references.get(originalIterable))
                    ? sameProjectedStream(position, declared) : sameTuplePosition(position, declared);
            if (!same)
                reject(variable, operation + " requires the checked positional type of each binding");
            var kind = reference == null ? tuplePositionKind(position, variable) : reference;
            var read = tupleIndexedRead(saved, new IntegerLiteral(index, loc(variable)), variable);
            bindingKinds.put(declaration, kind);
            statements.add(stmt("local", bind(declaration), kind, boundary(read, kind, variable),
                    List.of(), List.of(), variable));
        }
    }
    private Kind localKind(Value declaration, Tree.Type syntax, Tree.Term initializer, Expr value, Node site) {
        var floatView = namedFloatView(declaration, declaration.getType());
        if (floatView != null) return floatView;
        if (!declaration.isVariable() && value.type() instanceof Callable callable && callable.ranged()
                && declaration.getType().isExactly(initializer.getTypeModel())) return callable;
        if (floatStreams != null && !declaration.isVariable() && value.type() instanceof Callable
                && floatStreams.streamCallable(initializer) && declaration.getType().isExactly(initializer.getTypeModel())) return value.type();
        if (applicationIterable != null && applicationIterable.callback(declaration)) return LinkedCallable.OPTIONAL_SIGNATURE;
        if (applicationIterable != null && !declaration.isVariable() && LinkedIterable.projected(value.type())) {
            var carrier = linkedIterable.carrier(declaration.getType());
            if (carrier != null && linkedIterableTransport(value.type(), carrier)) return carrier;
        }
        if (floatStreams != null && !declaration.isVariable()
                && LinkedFloatStreams.exactCursor(declaration.getType(), unit)
                && linkedIterableTransport(value.type(), LinkedSingleton.Numeric.FLOAT.cursor))
            return LinkedSingleton.Numeric.FLOAT.cursor;
        if (usesLinkedEmptySlots()) {
            var carrier = linkedTupleType(declaration.getType());
            if (carrier != null && (carrier.equals(value.type()) || widensPublicSequence(value.type(), carrier))) return carrier;
            if (LinkedSingleton.OWNER.equals(carrier) && value.type().equals(references.get(originalIterable))) return value.type();
        }
        var type = declaration.getType();
        if (linkedFloatArray && !declaration.isVariable() && linkedIterable != null) {
            var carrier = linkedIterable.carrier(type);
            if (carrier != null && (floatListTransport(value.type(), carrier)
                    || LinkedIterable.FLOAT_NONEMPTY.equals(value.type()) && linkedIterableTransport(value.type(), carrier)))
                return carrier;
        }
        if (!declaration.isVariable() && runtimeNumericResult(value.type()) && type.isExactly(initializer.getTypeModel()))
            return value.type();
        if (!sourceLibrary && !declaration.isVariable()) {
            var failure = caughtFailure(type);
            if (failure != null) return failure;
        }
        if (!declaration.isVariable() && type.isExactly(initializer.getTypeModel())
                && (emptyCollectValues.contains(value.type())
                    || syntax instanceof Tree.ValueModifier && (provenListCarrier(type, value.type())
                        || canonicalEmptyChain(initializer)))) return value.type();
        return scalar(type, site);
    }
    private boolean admittedTraversalSource(Type type, Expr value) {
        if (applicationIterable != null && (LinkedIterable.projected(value.type())
                || applicationIterable.producer(type.resolveAliases().getDeclaration()))) return false;
        if (listType(type, sequences)) return value.type().equals(SEQUENTIAL);
        return value.type() == FIXED_TUPLE || references.containsKey(type.getDeclaration()) || sequenceShape(type) != null;
    }
    private boolean openArithmetic(Type argument) {
        if(!(argument.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p)) return false;
        return frames.isEmpty() && (p==arithmeticVariable
                || owner instanceof ClassOrInterface c && numericProtocols.contains(c) && c.getSelfType().getDeclaration()==p);
    }
    private Type arithmeticApplication(Type receiver, ClassOrInterface protocol, Node n) {
        var applied=protocol==null ? null : receiver.getSupertype(protocol);
        if(applied==null || !applied.getVarianceOverrides().isEmpty()) reject(n,"Arithmetic operators require the checked original self protocol");
        var argument=selfArgument(applied);
        if(!openArithmetic(argument)) {
            validateApplication(applied,n);
            if(!exactWitness(argument,protocol) || !receiver.isExactly(argument)
                    && (!numericProtocols.contains(receiver.getDeclaration()) || !receiver.getVarianceOverrides().isEmpty()
                        || !selfArgument(receiver).isExactly(argument)))
                reject(n,"Arithmetic operators require an exact source self view");
        }
        return applied;
    }
    private Expr arithmeticUnary(Tree.UnaryOperatorExpression n) {
        var protocol=arithmeticOwners.get("Invertible");
        var applied=arithmeticApplication(n.getTerm().getTypeModel(),protocol,n);
        var argument=applied.getTypeArgumentList().getFirst(); var value=expr(n.getTerm());
        if(n instanceof Tree.PositiveOp) return nativeType(argument)
                ? new NumericCastExpr(scalar(argument,n),value,loc(n))
                : new CastExpr(scalar(argument,n),value,loc(n));
        var getter=(Value)required(protocol.getDirectMember("negated",null,false));
        var receiver=new CastExpr(references.get(protocol),value,loc(n));
        var binding = checkedAllocation == null ? memberBinding(getter)
                : checkedAllocation.dispatch(n, getter, applied.getTypedReference(getter, List.of()));
        return adapt(new MemberCall(scalar(getter.getType(),n),receiver,binding,List.of(),loc(n)),argument,n);
    }
    private Expr arithmeticOperator(Tree.BinaryOperatorExpression n) {
        String protocolName=n instanceof Tree.SumOp ? "Summable" : n instanceof Tree.DifferenceOp ? "Invertible"
                : n instanceof Tree.ProductOp ? "Multiplicable" : n instanceof Tree.RemainderOp ? "Integral" : n instanceof Tree.PowerOp ? "Exponentiable" : n instanceof Tree.ScaleOp ? "Scalable" : n instanceof Tree.UnionOp || n instanceof Tree.IntersectionOp ? "Binary" : "Numeric";
        String memberName=n instanceof Tree.SumOp ? "plus" : n instanceof Tree.DifferenceOp ? "minus"
                : n instanceof Tree.ProductOp ? "times" : n instanceof Tree.RemainderOp ? "remainder" : n instanceof Tree.PowerOp ? "power" : n instanceof Tree.ScaleOp ? "scale" : n instanceof Tree.UnionOp ? "or" : n instanceof Tree.IntersectionOp ? "and" : "divided";
        var protocol=arithmeticOwners.get(protocolName);
        boolean scale=n instanceof Tree.ScaleOp;
        var receiverTerm=scale?n.getRightTerm():n.getLeftTerm();
        var inputTerm=scale?n.getLeftTerm():n.getRightTerm();
        var applied=arithmeticApplication(receiverTerm.getTypeModel(),protocol,n);
        var method=(org.eclipse.ceylon.model.typechecker.model.Function)required(protocol.getDirectMember(memberName,null,false));
        var parameter=applied.getTypedReference(method,List.of()).getTypedParameter(method.getFirstParameterList().getParameters().getFirst()).getType();
        var argument=selfArgument(applied);
        boolean widen=scale && parameter.isExactly(unit.getFloatType()) && inputTerm.getTypeModel().isExactly(unit.getIntegerType());
        if(!inputTerm.getTypeModel().isExactly(parameter) && !widen) reject(n,"Operator input requires the exact checked parameter type");
        var input=expr(inputTerm); if(widen) input=new NumericCastExpr(Kind.FLOAT,input,loc(n));
        var receiver=expr(receiverTerm);
        var prefix=new ArrayList<Statement>();
        if(scale) { var snapshot="$s"+nextSnapshot++; prefix.add(stmt("local",snapshot,input.type(),input,List.of(),List.of(),n)); input=new LocalRead(input.type(),snapshot,loc(n)); }
        var left=new CastExpr(references.get(protocol),boundary(receiver,references.get(protocol),n),loc(n));
        var right=boundary(input,Kind.ERASED,n);
        var binding = checkedAllocation == null ? memberBinding(method)
                : checkedAllocation.dispatch(n, method, applied.getTypedReference(method, List.of()));
        var result=adapt(new MemberCall(scalar(method.getType(),n),left,binding,List.of(right),loc(n)),argument,n);
        return prefix.isEmpty()?result:region(prefix,result,n);
    }

    /** Bind operator syntax to the verified language protocol, never a spelling-compatible user member. */
    private Expr comparisonOperator(Tree.BinaryOperatorExpression n) {
        var leftType = required(n.getLeftTerm().getTypeModel()).resolveAliases();
        var rightType = required(n.getRightTerm().getTypeModel()).resolveAliases();
        var applied = originalComparable == null ? null : leftType.getSupertype(originalComparable);
        boolean open = !projectedOrdering && openOrdering(leftType,rightType) && (n instanceof Tree.CompareOp || n instanceof Tree.SmallerOp || n instanceof Tree.LargerOp)
                || projectedOrdering && projectedBody!=null && frames.peek()==projectedBody && n instanceof Tree.CompareOp
                    && leftType.getDeclaration()==orderingVariable && rightType.getDeclaration()==orderingVariable;
        if (applied == null || !open && !references.containsKey(leftType.getDeclaration()))
            reject(n, "Comparison operators require an admitted original Comparable direct self-application");
        if (!open) validateApplication(applied, n);
        var argument = applied.getTypeArgumentList().getFirst().resolveAliases();
        if (!open && (!directSelf(argument) || !(leftType.isExactly(argument) || leftType.isExactly(applied)
                || numericProtocols.contains(leftType.getDeclaration()) && leftType.getVarianceOverrides().isEmpty()
                    && leftType.getTypeArgumentList().size()==1 && leftType.getTypeArgumentList().getFirst().isExactly(argument))
                || !rightType.isExactly(argument)))
            reject(n, "Comparison operator operands require the exact Comparable self-application");
        String name = switch (n) {
            case Tree.CompareOp ignored -> "compare";
            case Tree.SmallerOp ignored -> "smallerThan";
            case Tree.LargerOp ignored -> "largerThan";
            case Tree.SmallAsOp ignored -> "notLargerThan";
            case Tree.LargeAsOp ignored -> "notSmallerThan";
            default -> throw new IllegalStateException("Unexpected comparison operator");
        };
        var method = (org.eclipse.ceylon.model.typechecker.model.Function)required(originalComparable.getDirectMember(name, null, false));
        if (!members.contains(method) || !protocolMember(root(method)))
            reject(n, "Comparison operator protocol member is not executable");
        var left = expr(n.getLeftTerm());
        if (open) left=new CastExpr(references.get(originalComparable),left,loc(n));
        var right = expr(n.getRightTerm());
        consume(right, scalar(argument, n), n);
        var binding = checkedAllocation == null ? memberBinding(method)
                : checkedAllocation.dispatch(n, method, applied.getTypedReference(method, List.of()));
        return new MemberCall(scalar(method.getType(), n), left, binding,
                List.of(boundary(right, Kind.ERASED, n)), loc(n));
    }
    private boolean text(Expr e) {
        return e.type() == Kind.STRING || e.type() == Kind.NULLABLE_STRING || e.type() == Kind.NULL;
    }
    private boolean booleanCarrier(Kind kind) {
        return kind==Kind.BOOLEAN || kind instanceof UnionValue union && union.cases().contains(Kind.BOOLEAN)
            || kind instanceof OptionalValue optional && optional.present()==Kind.BOOLEAN;
    }
    private boolean contributesBooleanCase(Tree.Expression branch, Expr lowered, Type singleton) {
        if(!booleanCarrier(lowered.type()))return false;
        var checked=branch.getTypeModel().resolveAliases();
        return checked.isUnion()
            ? unionCases(checked).stream().anyMatch(part->part.isExactly(singleton))
            : checked.isExactly(singleton);
    }
    private Kind conditionalBooleanCarrier(Tree.IfExpression expression, Type type, Expr yes, Expr no) {
        if(!booleanCarrier(yes.type()) && !booleanCarrier(no.type()))return null;
        var union=type.resolveAliases();
        if(!union.isUnion())return null;
        var trueType=unit.getTrueValueDeclaration().getType().getDeclaration();
        var falseType=unit.getFalseValueDeclaration().getType().getDeclaration();
        var cases=unionCases(union);
        for(var part:cases) {
            var declaration=part.getDeclaration();
            if(declaration!=trueType && declaration!=falseType)continue;
            if(!contributesBooleanCase(expression.getIfClause().getExpression(),yes,part)
                    && !contributesBooleanCase(expression.getElseClause().getExpression(),no,part))continue;
            // A nested conditional can already carry the singleton in a
            // wider carrier. Keep that widening local to expression lowering.
            if(cases.size()==2 && cases.stream().anyMatch(c->c.isExactly(unit.getNullType())))
                return optionalPrimitive(Kind.BOOLEAN);
            var carriers=cases.stream().map(candidate->candidate==part?unit.getBooleanType():candidate).toList();
            return heterogeneous(carriers,expression);
        }
        return null;
    }
    private Expr select(Expr test, Expr yes, Expr no, Node n, Type semanticType) {
        consume(test, Kind.BOOLEAN, n);
        if(n instanceof Tree.IfExpression conditional && comparisonValue(semanticType)
                && conditional.getIfClause().getConditionList().getConditions().size()==1
                && conditional.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition
                && comparisonValue(conditional.getIfClause().getExpression().getTypeModel())
                && comparisonValue(conditional.getElseClause().getExpression().getTypeModel())) {
            var carrier=references.get(unit.getLanguageModuleDeclaration("Comparison"));
            return new SelectExpr(carrier,test,yes,no,loc(n));
        }
        if (insideJoinedSliceBody() && n == sequences.joins().split().choice()) {
            consume(yes, FIXED_TUPLE, n);
            consume(no, FIXED_TUPLE, n);
            return new SelectExpr(FIXED_TUPLE, test, yes, no, loc(n));
        }
        var transientCarrier=n instanceof Tree.IfExpression conditional?conditionalBooleanCarrier(conditional,semanticType,yes,no):null;
        var semantic = transientCarrier!=null?transientCarrier:scalar(semanticType, n);
        if ((insideArraySequenceBody() || insideSequenceViewBody() || insideJoinedSliceBody()) && semantic.equals(SEQUENTIAL)
                && yes.type().equals(SEQUENTIAL) && no.type().equals(SEQUENTIAL))
            return new SelectExpr(SEQUENTIAL, test, yes, no, loc(n));
        if (insideSubsequenceBody() && semantic.equals(OPEN_STREAM_OPTIONAL))
            return new SelectExpr(semantic, test, boundary(yes, semantic, n), boundary(no, semantic, n), loc(n));
        if (summaryCallbackContext && n instanceof Tree.IfExpression && semantic instanceof OptionalValue optional
                && (yes.type() == Kind.NULL || yes.type() == optional.present() || yes.type().equals(optional))
                && (no.type() == Kind.NULL || no.type() == optional.present() || no.type().equals(optional)))
            return new SelectExpr(optional, test, boundary(yes, optional, n), boundary(no, optional, n), loc(n));
        if (n instanceof Tree.IfExpression && semantic instanceof OptionalReference optional
                && concreteNongenericSourceClass(referenceModels.get(optional.element()))
                && optionalReferenceArm(yes, optional) && optionalReferenceArm(no, optional))
            return new SelectExpr(optional, test, boundary(yes, optional, n), boundary(no, optional, n), loc(n));
        if ((incomingSuperParameters != null || loweringTopLevelValue) && n instanceof Tree.IfExpression
                && sourceReferenceCarrier(semantic) && sourceReferenceCarrier(yes.type()) && sourceReferenceCarrier(no.type())) {
            consume(yes, semantic, n);
            consume(no, semantic, n);
            return new SelectExpr(semantic, test, boundary(yes, semantic, n), boundary(no, semantic, n), loc(n));
        }
        Kind kind;
        if(transientCarrier!=null || n instanceof Tree.IfExpression && semantic instanceof UnionValue) {
            consume(yes,semantic,n);consume(no,semantic,n);
            return new SelectExpr(semantic,test,boundary(yes,semantic,n),boundary(no,semantic,n),loc(n));
        }
        if (yes.type() == no.type() && (yes.type() == Kind.BYTE || yes.type() == Kind.INTEGER || yes.type() == Kind.FLOAT || yes.type() == Kind.BOOLEAN))
            kind = yes.type();
        else if (text(yes) && text(no) && semantic != Kind.NULL)
            kind = possiblyNull(yes) || possiblyNull(no) ? Kind.NULLABLE_STRING : Kind.STRING;
        else if(n instanceof Tree.DefaultOp && (semantic instanceof Variable || semantic==Kind.ERASED) && openArithmetic(semanticType)
                && semanticType.isExactly(((Tree.DefaultOp)n).getRightTerm().getTypeModel())
                && yes.type().equals(semantic) && no.type().equals(semantic)) kind=semantic;
        else if (n instanceof Tree.IfExpression conditional
                && conditional.getIfClause().getConditionList().getConditions().size()==1
                && conditional.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition
                && orderingVariable!=null && !projectedOrdering && frames.isEmpty() && semanticType.getDeclaration()==orderingVariable
                && yes.type().equals(variables.get(orderingVariable)) && no.type().equals(yes.type())) kind=yes.type();
        else { reject(n, "Conditional branches require matching primitive or text carriers"); throw new AssertionError(); }
        if (semantic instanceof Reference) reject(n, "Reference conditional results are unsupported");
        return new SelectExpr(kind, test, yes, no, loc(n));
    }
    private static boolean optionalReferenceArm(Expr arm, OptionalReference result) {
        var kind = arm.type();
        return kind == Kind.NULL || kind.equals(result.element()) || kind.equals(result);
    }
    private Expr region(List<Statement> statements, Expr value, Node n) {
        return new RegionExpr(new Region(statements, value), loc(n));
    }
    private Expr defaulting(Tree.DefaultOp d) {
        if (ungroup(d.getLeftTerm()) instanceof Tree.ThenOp then) {
            var test = expr(then.getLeftTerm());
            var yes = expr(then.getRightTerm());
            nonNull(yes, then.getRightTerm());
            var no = expr(d.getRightTerm());
            return select(test, yes, no, d, d.getTypeModel());
        }
        var left = expr(d.getLeftTerm());
        if (left.type() instanceof OptionalReference optional
                && concreteNongenericSourceClass(referenceModels.get(optional.element()))) {
            var result = optional.element();
            var checkedPresent = unit.getDefiniteType(specializedType(d.getLeftTerm().getTypeModel()));
            var checkedFallback = specializedType(d.getRightTerm().getTypeModel());
            if (specializedType(d.getTypeModel()).isExactly(checkedPresent)
                    && (checkedFallback.isExactly(checkedPresent) || nonReturningValue(d.getRightTerm()))) {
                var fallback = valueExpr(d.getRightTerm(), result);
                if (fallback.type().equals(result) || fallback.type() == NonReturning.INSTANCE) {
                    String snapshot = "$s" + nextSnapshot++;
                    var saved = stmt("local", snapshot, optional, left, List.of(), List.of(), d.getLeftTerm());
                    var read = new LocalRead(optional, snapshot, loc(d.getLeftTerm()));
                    // The condition proves this saved reference is non-null in the present arm.
                    var choice = new SelectExpr(result, new PresentExpr(read, loc(d)), boundary(read, result, d),
                            fallback, loc(d));
                    return region(List.of(saved), choice, d);
                }
                reject(d, "Reference defaulting requires an exact source-class fallback carrier");
            }
        }
        var right = expr(d.getRightTerm());
        String snapshot = "$s" + nextSnapshot++;
        boolean integer = right.type() == Kind.INTEGER && d.getTypeModel().isExactly(unit.getIntegerType());
        boolean floating = linkedFloatExtrema && right.type() == Kind.FLOAT && d.getTypeModel().isExactly(unit.getFloatType());
        if ((integer || floating)
                && (left.type() == Kind.NULL || left.type() instanceof OptionalValue optional && optional.present() == right.type())) {
            var saved = stmt("local", snapshot, left.type(), left, List.of(), List.of(), d.getLeftTerm());
            if (left.type() == Kind.NULL) return region(List.of(saved), right, d);
            var read = new LocalRead(left.type(), snapshot, loc(d.getLeftTerm()));
            var present = boundary(read, right.type(), d);
            var result = new SelectExpr(right.type(), new PresentExpr(read, loc(d)), present, right, loc(d));
            return region(List.of(saved), result, d);
        }
        if (replacingNullElements && (possiblyNull(left) && !(text(left) && text(right))
                || left.type()==Kind.ERASED && openStreamPresent(unit.getDefiniteType(d.getLeftTerm().getTypeModel())))) {
            var result=scalar(d.getTypeModel(),d);
            consume(right,result,d);
            var saved=stmt("local",snapshot,left.type(),left,List.of(),List.of(),d);
            if(left.type()==Kind.NULL)return region(List.of(saved),boundary(right,result,d),d);
            var read=new LocalRead(left.type(),snapshot,loc(d.getLeftTerm()));
            var presentKind=scalar(unit.getDefiniteType(d.getLeftTerm().getTypeModel()),d);
            // This read is confined to the present branch of the saved text value.
            var present=read.type()==Kind.NULLABLE_STRING && presentKind==Kind.STRING
                ? new LocalRead(Kind.STRING,snapshot,read.location()) : boundary(read,presentKind,d);
            consume(present,result,d);
            var choice=new SelectExpr(result,new PresentExpr(read,loc(d)),boundary(present,result,d),boundary(right,result,d),loc(d));
            return region(List.of(saved),choice,d);
        }
        if (!text(left) || !text(right)) reject(d, "Defaulting requires text or an optional Integer with an Integer fallback");
        var test = new PresentExpr(new LocalRead(Kind.NULLABLE_STRING, snapshot, loc(d)), loc(d));
        var present = new LocalRead(Kind.STRING, snapshot, loc(d.getLeftTerm()));
        var result = select(test, present, right, d, d.getTypeModel());
        return region(List.of(stmt("local", snapshot, Kind.NULLABLE_STRING, left, List.of(), List.of(), d)), result, d);
    }
    private Expr conditionalView(Capture capture,Kind kind,Expr expression,Node site) {
        var source=new LocalRead(capture.value().type(),capture.binding(),loc(site));
        return region(List.of(stmt("local",capture.binding()+"$view",kind,captureValue(source,kind,site),List.of(),List.of(),site)),expression,site);
    }
    private Expr captureValue(Expr snapshot,Kind kind,Node site) {
        return kind==Kind.NULL ? new NullLiteral(loc(site)) : boundary(snapshot,kind,site);
    }
    private Expr conditional(Tree.IfExpression i) {
        viewScopes.push(new ArrayList<>());
        try {
            var clause = required(i.getIfClause());
            var alternative = required(i.getElseClause());
            var trueTerm = required(clause.getExpression());
            var falseTerm = required(alternative.getExpression());
            boolean abruptTrue = nonReturningValue(trueTerm);
            boolean abruptFalse = nonReturningValue(falseTerm);
            if (abruptTrue || abruptFalse) {
                var test = condition(clause.getConditionList());
                consume(test, Kind.BOOLEAN, i);
                if (abruptTrue && abruptFalse)
                    reject(i, "Conditional with a Nothing expression requires a normally completing arm");
                var result = scalar(i.getTypeModel(), i);
                var yes = valueExpr(trueTerm, result);
                var no = valueExpr(falseTerm, result);
                var completingArm = abruptTrue ? no : yes;
                consume(completingArm, result, i);
                completingArm = boundary(completingArm, result, i);
                return new SelectExpr(result, test, abruptTrue ? yes : completingArm,
                        abruptFalse ? no : completingArm, loc(i));
            }
            var conditions = clause.getConditionList().getConditions();
            if (integerFormatter && conditions.size() == 2 && conditions.getFirst() instanceof Tree.ExistsCondition exists
                    && conditions.getLast() instanceof Tree.BooleanCondition bool) {
                var capture = existsCapture(exists);
                var result = scalar(i.getTypeModel(), i);
                var guard = expr(bool.getExpression());
                var yes = boundary(expr(trueTerm), result, trueTerm);
                var no = boundary(expr(falseTerm), result, falseTerm);
                var inner = new SelectExpr(result, guard, yes, no, loc(clause));
                var narrowed = capture.test() == null ? inner : conditionalView(capture, capture.view(), inner, clause);
                return guardedExpression(capture, narrowed, no, result, clause);
            }
            if (integerParser != null && conditions.size() == 2 && conditions.getFirst() instanceof Tree.ExistsCondition exists
                    && conditions.getLast() instanceof Tree.IsCondition is) {
                var first = existsCapture(exists);
                var second = isCapture(is);
                var result = scalar(i.getTypeModel(), i);
                var yes = boundary(expr(trueTerm), result, trueTerm);
                var no = boundary(expr(falseTerm), result, falseTerm);
                var inner = guardedExpression(second, conditionalView(second, second.view(), yes, clause), no, result, clause);
                var narrowed = first.test() == null ? inner : conditionalView(first, first.view(), inner, clause);
                return guardedExpression(first, narrowed, no, result, clause);
            }
            var snapshot = capture(clause.getConditionList());
            var test = snapshot == null ? condition(clause.getConditionList()) : snapshot.test()!=null ? snapshot.test()
                    : new PresentExpr(new LocalRead(snapshot.value().type(), snapshot.binding(), loc(clause.getConditionList())), loc(clause.getConditionList()));
            var yes = expr(trueTerm);
            if (snapshot != null && alternative.getVariable() != null)
                view(alternative.getVariable(), snapshot, snapshot.other());
            var no = expr(falseTerm);
            if(snapshot!=null && snapshot.test()!=null) {
                yes=conditionalView(snapshot,snapshot.view(),yes,clause);
                no=conditionalView(snapshot,snapshot.other(),no,alternative);
            }
            var result = select(test, yes, no, i, i.getTypeModel());
            return snapshot == null ? result : region(List.of(stmt("local", snapshot.binding(),
                    snapshot.value().type(), snapshot.value(), List.of(), List.of(), clause.getConditionList())), result, i);
        } finally {
            var restores = viewScopes.pop();
            for (int index = restores.size() - 1; index >= 0; index--) restores.get(index).run();
        }
    }
    private Expr guardedExpression(Capture capture, Expr yes, Expr no, Kind result, Node site) {
        var raw = new LocalRead(capture.value().type(), capture.binding(), loc(site));
        var test = capture.test() == null ? new PresentExpr(raw, loc(site)) : capture.test();
        var saved = stmt("local", capture.binding(), raw.type(), capture.value(), List.of(), List.of(), site);
        return region(List.of(saved), new SelectExpr(result, test, yes, no, loc(site)), site);
    }

    private static Kind carrier(JavaParameterKind p) {
        return switch (p) { case LONG -> Kind.INTEGER; case BOOLEAN -> Kind.BOOLEAN; case STRING -> Kind.NULLABLE_STRING; };
    }
    private static Kind carrier(JavaResultKind r) {
        return switch (r) { case LONG -> Kind.INTEGER; case BOOLEAN -> Kind.BOOLEAN; case VOID -> Kind.VOID;
            case STRING -> Kind.NULLABLE_STRING; };
    }
    private void scalarValue(Expr e, Node n) {
        var type = e.type();
        if (type != Kind.BYTE && type != Kind.INTEGER && type != Kind.FLOAT && type != Kind.BOOLEAN && type != Kind.STRING)
            reject(n, "Unsupported stringification: only Integer, Boolean and String are supported");
    }
    private boolean chainTransport(Type type) {
        var exact = type.resolveAliases();
        return exact.isExactly(originalIterable.getUnit().getEmptyType())
                || exact.getDeclaration() == originalIterable && boundedChainApplication(exact);
    }

    private boolean boundedChainApplication(Type type) {
        if (type == null || !type.getVarianceOverrides().isEmpty()) return false;
        var args = type.getTypeArgumentList();
        if (args.size() != 2) return false;
        var checking = originalIterable.getUnit();
        var absent = args.getLast();
        return boundedIntegerElement(args.getFirst(), checking)
                && (absent.isNothing() || absent.isExactly(checking.getNullType()));
    }

    private static boolean boundedIntegerElement(Type element, Unit checking) {
        var integer = checking.getIntegerType();
        return element.isExactly(integer) || element.isExactly(checking.getOptionalType(integer))
                || element.isUnion() && element.getCaseTypes().size() == 2
                        && element.getCaseTypes().stream().anyMatch(t -> t.isExactly(integer))
                        && element.getCaseTypes().stream().anyMatch(t -> t.isSubtypeOf(checking.getNullType()));
    }

    private boolean canonicalEmptyChain(Tree.Term term) {
        if (emptyChain == null || !(ungroup(term) instanceof Tree.InvocationExpression call)
                || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getDeclaration() != emptyChain || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getStaticMethodReference() || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null)
            return false;
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        if (arguments.size() != 1 || !(arguments.getFirst() instanceof Tree.ListedArgument argument))
            return false;
        var empty = unit.getEmptyType();
        return member.getPrimary().getTypeModel().isExactly(empty) && argument.getExpression().getTypeModel().isExactly(empty)
                && call.getTypeModel().isExactly(unit.getIterableType(unit.getNothingType()));
    }

    private Expr streamChain(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Iterable.chain requires one direct positional argument");
        var argument = ((Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression();
        var source = member.getPrimary();
        var left = source.getTypeModel().resolveAliases();
        var right = argument.getTypeModel().resolveAliases();
        var leftApplication = left.getSupertype(originalIterable);
        var rightApplication = right.getSupertype(originalIterable);
        var result = call.getTypeModel().getSupertype(originalIterable);
        boolean leftEmpty = left.isExactly(unit.getEmptyType());
        boolean rightEmpty = right.isExactly(unit.getEmptyType());
        boolean emptyResult = canonicalEmptyChain(call);
        if ((!emptyResult && !boundedChainApplication(result)) || !leftEmpty && !boundedChainApplication(leftApplication)
                || !rightEmpty && !boundedChainApplication(rightApplication)
                || !leftEmpty && !rightEmpty && !sameSequenceElement(leftApplication.getTypeArgumentList().getFirst(),
                        rightApplication.getTypeArgumentList().getFirst()))
            reject(call, "Iterable.chain requires matching Integer or nullable Integer streams with checked absence, or canonical Empty");
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var expected = member.getTarget().getTypedParameter(method.getFirstParameterList().getParameters().getFirst()).getType();
        exactStreams(argument, expected, argument);
        var iterable = references.get(originalIterable);
        var receiver = chainOperand(source, iterable);
        var other = chainOperand(argument, iterable);
        var dispatched = new MemberCall(iterable, receiver, memberBinding(inheritedChain.root()), List.of(other), loc(call));
        return emptyResult ? dispatched : adapt(dispatched, call.getTypeModel(), call);
    }

    private Expr chainOperand(Tree.Term term, Reference iterable) {
        var type = term.getTypeModel().resolveAliases();
        var lowered = expr(term);
        if (!admittedTraversalSource(type, lowered) || lowered.type() == ARRAY
                || integerSpan != null && integerRangeCarrier(type) || lowered.type() == FIXED_TUPLE)
            reject(term, "Iterable.chain requires an admitted inherited Iterable producer or canonical Empty");
        return boundary(lowered, iterable, term);
    }

    private VerifiedSequenceJoins.Slot sequenceJoinSlot(VerifiedSequences candidate, Declaration member) {
        if (candidate == null || member == null) return null;
        var joins = candidate.joins();
        if (joins.append().matches(member) || member == joins.tupleAppend()) return joins.append();
        if (joins.prepend().matches(member)) return joins.prepend();
        return null;
    }

    private boolean boundedJoinShape(SequenceShape shape, Unit checking) {
        if (shape == null) return false;
        var element = shape.element();
        return (element.isNothing() && shape.absence() == StreamAbsence.MAY_BE_EMPTY)
                || boundedIntegerElement(element, checking);
    }

    private Expr sequenceJoinCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
                                  VerifiedSequenceJoins.Slot join) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Sequence append and prepend require one direct positional sequence argument");
        var argument = ((Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression();
        var source = member.getPrimary();
        boolean tuple = hasTupleOwner(source.getTypeModel(), unit);
        if (tuple && !isAppend(join) || hasTupleOwner(argument.getTypeModel(), unit))
            reject(call, "Sequence composition requires canonical Empty, ArraySequence or JoinedSequence arguments, and an admitted receiver");
        var right = sequenceShape(argument.getTypeModel());
        if (!boundedJoinShape(right, unit))
            reject(argument, "Sequence composition requires an Integer or nullable Integer sequence argument, or canonical Empty");
        if (tuple) {
            var shape = tupleShape(source);
            if (shape.terminal() != null && !boundedJoinShape(sequenceShape(shape.terminal()), unit))
                reject(source, "Tuple append requires an Empty or Integer sequence terminal");
            tupleShape(call);
        } else {
            var left = sequenceShape(source.getTypeModel());
            if (!boundedJoinShape(left, unit) || !boundedJoinShape(sequenceShape(call.getTypeModel()), unit)
                    || !left.element().isNothing() && !right.element().isNothing() && !sameSequenceElement(left.element(), right.element()))
                reject(call, "Sequence append and prepend require matching Integer or nullable Integer sequences, or canonical Empty");
        }
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var expected = member.getTarget().getTypedParameter(method.getFirstParameterList().getParameters().getFirst()).getType();
        exactStreams(argument, expected, argument);
        var receiver = new CastExpr(joinCapability(join), expr(source), loc(source));
        var other = boundary(expr(argument), SEQUENTIAL, argument);
        List<Expr> inputs = isAppend(join) ? List.of(other, new BooleanLiteral(admitsNull(unit.getSequentialElementType(expected)), loc(argument)))
                : List.of(other);
        var dispatched = new MemberCall(SEQUENTIAL, receiver, bind(join.root()), inputs, loc(call));
        return tuple ? adapt(dispatched, call.getTypeModel(), call) : dispatched;
    }

    private boolean insideJoinedSliceBody() {
        return hasJoinedSlices() && owner == sequences.joins().sliceOwner().declaration() && selectedSequenceBody();
    }

    private Declaration joinedSliceFallback(Tree.InvocationExpression call) {
        if (!insideJoinedSliceBody()) return null;
        var span = sequences.joins().span();
        if (call == span.fallback()) return sequences.span().root();
        for (var slice : span.directional())
            if (call == slice.fallback()) return slice.slot().root();
        return null;
    }

    private boolean sequenceSplitSlot(Declaration member) {
        return sequences != null && sequenceSlots.get(member) == sequences.split().root();
    }

    private Expr sequenceSplit(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var input = member.getPrimary();
        var type = input.getTypeModel();
        if (!(hasTupleOwner(type, unit) ? tupleSplitInput(input) : boundedJoinShape(sequenceShape(type), unit))
                || sequencePair(call.getTypeModel(), unit) == null || call.getNamedArgumentList() != null
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || call.getPositionalArgumentList() == null
                || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Sequence split requires an admitted sequence, Empty or scalar Tuple and one Integer cut");
        tupleShape(call);
        var receiver = new CastExpr(SPLIT_SEQUENCE, receiver(member), loc(input));
        var arguments = arguments(call);
        consume(arguments.getFirst(), Kind.INTEGER, call);
        return new MemberCall(FIXED_TUPLE, receiver, memberBinding(member.getDeclaration()), arguments, loc(call));
    }
    private boolean tupleSplitInput(Tree.Term input) {
        var type = input.getTypeModel();
        var element = unit.getSequentialElementType(type);
        var terminal = tupleShape(input).terminal();
        if (sequencePair(type, unit) != null) return false;
        if (terminal == null) return boundedIntegerElement(element, unit) || taggedTupleElement(element, unit);
        return boundedIntegerElement(element, unit) && boundedJoinShape(sequenceShape(terminal), unit);
    }

    private Expr failureConstructor(Tree.InvocationExpression call, CaughtFailure failure) {
        var positional = call.getPositionalArgumentList();
        if (sourceLibrary || libraryUnits.contains(current) || call.getNamedArgumentList() != null || positional == null
                || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, failure.owner + " requires one positional non-null String argument in an application");
        var args = arguments(call);
        consume(args.getFirst(), Kind.STRING, call);
        return new ConstructExpr(failure, failure.owner, args, loc(call));
    }

    private Expr linkedSummaryCall(Tree.InvocationExpression call) {
        var primary = (Tree.StaticMemberOrTypeExpression) call.getPrimary();
        var function = (org.eclipse.ceylon.model.typechecker.model.Function) primary.getDeclaration();
        var formals = function.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        var result = call.getTypeModel().resolveAliases();
        if (written == null || !written.containsKey(formals.getFirst())
                || LinkedMapRuntime.face(result, unit) != LinkedMapRuntime.MAP)
            reject(call, "Checked Summary and map require an admitted Map result and checked arguments");
        var at = loc(call);
        var resultArguments = result.getTypeArgumentList();
        var key = entryTupleDescriptor(resultArguments.getFirst(), call);
        var item = entryTupleDescriptor(resultArguments.getLast(), call);
        var prelude = new ArrayList<Statement>();
        var lowered = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        Expr receiver = null;
        boolean summarize = primary instanceof Tree.QualifiedMemberExpression;
        Type element = null;
        if (summarize) {
            var member = (Tree.QualifiedMemberExpression) primary;
            var applied = member.getPrimary().getTypeModel().getSupertype(unit.getIterableDeclaration());
            element = required(applied).getTypeArgumentList().getFirst();
            receiver = snapshotArgument(summaryStream(member.getPrimary(), at), prelude);
            if (written.size() != 2) reject(call, "Checked summarize requires grouping and accumulating callbacks");
        }
        for (var argument : written.entrySet()) {
            var expression = argument.getValue();
            Expr value;
            if (summarize || argument.getKey() == formals.getLast()) {
                boolean saved = summaryCallbackContext;
                summaryCallbackContext = true;
                try { value = expr(expression); } finally { summaryCallbackContext = saved; }
                if (!LinkedCallable.nativeSignature(value.type()))
                    reject(expression, "Checked Summary and map callbacks require a closed native scalar signature");
            } else {
                var applied = expression.getTypeModel().getSupertype(unit.getIterableDeclaration());
                if (applied == null || !EntryTupleMetamodelProduct.entry(applied.getTypeArgumentList().getFirst(), unit))
                    reject(expression, "Checked map requires an Iterable of admitted reified Entry values");
                value = summaryStream(expression, at);
            }
            lowered.put(argument.getKey(), snapshotArgument(value, prelude));
        }
        var inputs = new ArrayList<Expr>();
        if (summarize) inputs.add(entryTupleDescriptor(required(element), call));
        inputs.add(key);
        inputs.add(item);
        for (var formal : formals) if (lowered.containsKey(formal)) inputs.add(lowered.get(formal));
        var slot = summarize ? summaryCalls.summarize() : written.size() == 1 ? summaryCalls.omitted() : summaryCalls.factory();
        Expr invocation = summarize
                ? new RuntimeMemberCall(LinkedMapRuntime.MAP, receiver, slot.member(), inputs, at)
                : new RuntimeCall(LinkedMapRuntime.MAP, slot.owner(), slot.member(), inputs, at);
        return region(prelude, invocation, call);
    }

    private static boolean initializedSummaryArray(Node site) {
        return site instanceof Tree.AttributeDeclaration attribute
                && attribute.getSpecifierOrInitializerExpression() != null
                && ungroup(attribute.getSpecifierOrInitializerExpression().getExpression()) instanceof Tree.InvocationExpression call
                && LinkedSummary.integerArraySize(call) != null;
    }

    private Expr keyViewMember(Tree.QualifiedMemberExpression member, LinkedKeyViews.Member supported, List<Expr> args, Tree.Term site) {
        if (args.size() != supported.arity) reject(site, "Checked key-view member requires its exact arguments");
        List<Expr> inputs = switch (supported) {
            case CONTAINS, EQUALS -> List.of(entryTupleBox(args.getFirst(), site));
            case ANY, EVERY -> {
                var value = args.getFirst();
                if (!(value.type() instanceof Reference carrier) || !Set.of(LinkedMapRuntime.ITERABLE.binding(),
                        LinkedKeyViews.SET.binding(), FloatArrayRuntimeProduct.OWNER, LinkedMapRuntime.COLLECTION.binding(),
                        LinkedMapRuntime.MAP.binding()).contains(carrier.binding()))
                    reject(site, "Checked Category membership requires a registered Iterable carrier");
                yield List.of(new CastExpr(LinkedMapRuntime.ITERABLE, value, loc(site)));
            }
            default -> args;
        };
        return new RuntimeMemberCall(scalar(site.getTypeModel(), site), expr(member.getPrimary()), supported.javaName, inputs, loc(site));
    }

    private Expr identityDescriptor(Type actual, Node site) {
        var type = actual.resolveAliases();
        if (type.isObject() || type.isAnything())
            return new NominalDescriptor(type.isAnything() ? LanguageRuntime.ANYTHING : "java.lang.Object", loc(site));
        var face = LinkedKeyViews.identityFace(type, unit);
        return face == null ? entryTupleDescriptor(type, site) : new NominalDescriptor(face.binding(),
                type.getTypeArgumentList().stream().map(argument -> identityDescriptor(argument, site)).toList(), loc(site));
    }

    private Expr keyFactoryCall(Tree.InvocationExpression call) {
        var target = (Tree.BaseMemberExpression) call.getPrimary();
        var function = (org.eclipse.ceylon.model.typechecker.model.Function) target.getDeclaration();
        var formals = function.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, function);
        if (written == null || !written.containsKey(formals.getFirst()))
            reject(call, "Checked set and identity require linked arguments");
        var at = loc(call);
        if (LinkedKeyViews.publicIdentity(call)) {
            var slot = keyViews.identity();
            var type = call.getTypeModel();
            var descriptor = identityDescriptor(type, call);
            var argument = entryTupleBox(expr(written.get(formals.getFirst())), call);
            return linkedBoxedRead(new RuntimeCall(Kind.ERASED, slot.owner(), slot.member(), List.of(descriptor, argument), at),
                    scalar(type, call), call);
        }
        if (LinkedKeyViews.face(call.getTypeModel(), unit) != LinkedKeyViews.SET)
            reject(call, "Checked set requires an admitted nonnull Element");
        var element = call.getTypeModel().getTypeArgumentList().getFirst();
        var descriptor = element.isObject() ? new NominalDescriptor("java.lang.Object", at) : entryTupleDescriptor(element, call);
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var argument : written.entrySet()) {
            var expression = argument.getValue();
            Expr value;
            if (argument.getKey() == formals.getFirst()) value = summaryStream(expression, at);
            else {
                var saved = summaryCallbackContext;
                summaryCallbackContext = true;
                try { value = expr(expression); } finally { summaryCallbackContext = saved; }
                if (!LinkedSummary.callback(value.type())) reject(expression, "Checked set requires a closed native binary chooser");
            }
            supplied.put(argument.getKey(), value);
        }
        var prelude = new ArrayList<Statement>();
        supplied.replaceAll((parameter, value) -> snapshotArgument(value, prelude));
        var slot = supplied.size() == 1 ? keyViews.omitted() : keyViews.full();
        var inputs = new ArrayList<Expr>();
        inputs.add(descriptor);
        for (var formal : formals) if (supplied.containsKey(formal)) inputs.add(supplied.get(formal));
        return region(prelude, new RuntimeCall(LinkedKeyViews.SET, slot.owner(), slot.member(), inputs, at), call);
    }

    private Expr summaryIntegerArray(Tree.InvocationExpression call, org.eclipse.ceylon.model.typechecker.model.Function constructor) {
        var formals = constructor.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null || written.size() != 2)
            reject(call, "Linked Integer Array construction requires size and element");
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var argument : written.entrySet()) {
            var value = expr(argument.getValue());
            consume(value, Kind.INTEGER, argument.getValue());
            supplied.put(argument.getKey(), value);
        }
        var at = loc(call);
        var owner = FloatArrayRuntimeProduct.OWNER;
        var marker = new RuntimeField(LinkedFloatArray.SIZE_MARKER, owner, "ofSize_", at);
        return completeCall(call, formals, supplied, (formal, prior) -> {
            throw new IllegalStateException("Unexpected Integer Array constructor default: " + formal.getName());
        }, args -> new ConstructExpr(LinkedSummary.INTEGER_ARRAY, owner, List.of(
                new NominalDescriptor(LanguageRuntime.INTEGER, at), marker, args.getFirst(),
                entryTupleBox(args.getLast(), call)), at));
    }

    private Expr summaryStream(Tree.Term stream, Location at) {
        var value = expr(stream);
        if (!(value.type() instanceof Reference carrier)
                || !Set.of(LinkedMapRuntime.ITERABLE.binding(), LinkedMapRuntime.MAP.binding(),
                        LinkedMapRuntime.COLLECTION.binding(), FloatArrayRuntimeProduct.OWNER,
                        KeyViewsRuntimeProduct.SET).contains(carrier.binding()))
            reject(stream, "Checked Summary and map require a registered Iterable carrier");
        return new CastExpr(LinkedMapRuntime.ITERABLE, value, at);
    }

    private Expr declarationContainerMember(Tree.QualifiedMemberExpression access, LinkedDeclarationContainers.Member member,
            List<Expr> arguments, Tree.Term site) {
        return declarationContainerMember(access, member, arguments, site, expr(access.getPrimary()));
    }

    private Expr declarationContainerMember(Tree.QualifiedMemberExpression access, LinkedDeclarationContainers.Member member,
            List<Expr> arguments, Tree.Term site, Expr receiver) {
        var at = loc(site);
        var result = scalar(site.getTypeModel(), site);
        var inputs = arguments;
        if (member == LinkedDeclarationContainers.Member.ANNOTATED) {
            if (!(access.getTypeArguments() instanceof Tree.TypeArgumentList types) || types.getTypes().size() != 1
                    || types.getTypes().getFirst().getTypeModel().getDeclaration()
                            != site.getUnit().getLanguageModuleDeclaration("Annotation"))
                reject(site, "Declaration annotated requires the installed Annotation descriptor");
            inputs = List.of(new NominalDescriptor("ceylon.language.Annotation", at));
        }
        var slot = member.slot;
        var declaring = new Reference(slot.owner());
        var owner = declaring.equals(receiver.type()) ? receiver : new CastExpr(declaring, receiver, at);
        if (member == LinkedDeclarationContainers.Member.EMPTY)
            return new BinaryExpr(Kind.BOOLEAN, BinaryOperator.EQUAL, new RuntimeMemberCall(Kind.INTEGER, owner,
                    slot.member(), List.of(), at), new IntegerLiteral(0, at), at);
        return new RuntimeMemberCall(result, owner, slot.member(), inputs, at);
    }

    private Expr call(Tree.InvocationExpression c, boolean statement) {
        return call(c, statement, false);
    }
    private Expr typeParameterMember(Tree.QualifiedMemberExpression member, LinkedTypeParameterMaps.Member slot,
            List<Expr> args, Tree.Term site, Expr receiver) {
        var at = loc(site);
        var carrier = new Reference(slot.owner());
        var target = carrier.equals(receiver.type()) ? receiver : new CastExpr(carrier,receiver,at);
        if (slot.method().equals("annotated")) {
            if (!(member.getTypeArguments() instanceof Tree.TypeArgumentList types) || types.getTypes().size() != 1
                    || types.getTypes().getFirst().getTypeModel().getDeclaration() != unit.getLanguageModuleDeclaration("Annotation"))
                reject(site,"Registered declaration annotated requires the installed Annotation descriptor");
            args = List.of(new NominalDescriptor("ceylon.language.Annotation", at));
        }
        if (member.getDeclaration().getName().equals("empty")) return new BinaryExpr(Kind.BOOLEAN,BinaryOperator.EQUAL,
                new RuntimeMemberCall(Kind.INTEGER,target,slot.method(),List.of(),at),new IntegerLiteral(0,at),at);
        var result = new RuntimeMemberCall(scalar(site.getTypeModel(),site), target, slot.method(), args, at);
        return linkedAppliedInterface && slot.method().equals("getTypeArgumentWithVariances")
                ? new CastExpr(LinkedMapRuntime.MAP, result, at) : result;
    }

    private Expr call(Tree.InvocationExpression c, boolean statement, boolean nonReturningValue) {
        if (linkedTypeParameterMaps && c.getPrimary() instanceof Tree.QualifiedMemberExpression access
                && access.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function function) {
            var slot = registeredTypeMember(access);
            if (slot != null) {
                var written = CheckedArguments.written(c,function);
                if (written == null || written.size()!=slot.arity()) reject(c,"Registered declaration calls require their checked arguments");
                if (slot.method().equals("contains")) {
                    var input = written.firstEntry().getValue();
                    return linkedMapRead(expr(access.getPrimary()), LinkedMapRuntime.Slot.CONTAINS,
                            List.of(entryTupleBox(expr(input), input)), c.getTypeModel(), c);
                }
                return typeParameterMember(access,slot,written.values().stream().map(this::expr).toList(),c,expr(access.getPrimary()));
            }
        }
        if (linkedModulesGetter != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function function) {
            var slot = LinkedDeclarationContainers.member(member);
            if (slot != null) {
                var written = CheckedArguments.written(c, function);
                var formals = function.getFirstParameterList().getParameters();
                if (written == null || written.size() != formals.size())
                    reject(c, "Declaration-container calls require their checked arguments");
                var prelude = new ArrayList<Statement>();
                var receiver = snapshotArgument(expr(member.getPrimary()), prelude);
                var values = new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
                written.forEach((parameter, input) -> values.put(parameter, snapshotArgument(expr(input), prelude)));
                var args = formals.stream().map(values::get).toList();
                return region(prelude, declarationContainerMember(member, slot, args, c, receiver), c);
            }
        }
        if (keyViews != null) {
            if (LinkedKeyViews.factory(c) || LinkedKeyViews.publicIdentity(c)) return keyFactoryCall(c);
            if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
                var supported = LinkedKeyViews.member(member);
                if (supported != null) return keyViewMember(member, supported, arguments(c), c);
            }
        }
        if (summaryCalls != null) {
            if (LinkedSummary.map(c) || LinkedSummary.summarize(c)) return linkedSummaryCall(c);
            var constructor = LinkedSummary.integerArraySize(c);
            if (constructor != null) return summaryIntegerArray(c, constructor);
        }
        if (linkedInternalMap && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function) {
            var slot = LinkedMapRuntime.slot(member, linkedTypeParameterMaps);
            if (slot != null) return linkedMapCall(c, member, slot);
        }
        if (linkedCompleteInteger) {
            var aggregate = IntegerCompleteRuntimeProduct.aggregate(ungroup(c.getPrimary()));
            if (aggregate != null) return linkedIntegerAggregate(aggregate, c);
        }
        if (linkedCompleteInteger && ungroup(c.getPrimary()) instanceof Tree.StaticMemberOrTypeExpression member) {
            var target = IntegerFormatRuntimeProduct.target(member, unit);
            if (target != null) {
                var parameters = arguments(c);
                if (parameters.isEmpty() || parameters.size() > 3)
                    reject(c, "Integer formatting requires one to three positional arguments");
                consume(parameters.getFirst(), Kind.INTEGER, c);
                if (parameters.size() >= 2) consume(parameters.get(1), Kind.INTEGER, c);
                if (parameters.size() == 3) {
                    var character = parameters.getLast();
                    consume(character, LinkedString.OPTIONAL_CHARACTER, c);
                    parameters.set(2, boundary(character, LinkedString.OPTIONAL_CHARACTER, c));
                }
                var name = target.equals(LanguageRuntime.INTEGER) ? "format" : "formatInteger";
                return new RuntimeCall(Kind.STRING, target, name, parameters, loc(c));
            }
        }
        if (linkedIntegerParser) {
            var parsed = integerParserCall(c);
            if (parsed != null) return parsed;
        }
        if (linkedTypeMetamodel && (!sourceLibrary || linkedEntryTuple)) {
            var metamodel = typeMetamodelCall(c);
            if (metamodel != null) return metamodel;
        }
        var alias = c.getPrimary() instanceof Tree.BaseTypeExpression type
                && floatConstructorAliases.contains(type.getDeclaration()) ? (org.eclipse.ceylon.model.typechecker.model.Class) type.getDeclaration() : null;
        if (linkedFloatDirect && (FloatDirectRuntimeProduct.constructor(c) || alias != null)) {
            if (linkedCompleteFloat && c.getNamedArgumentList() != null)
                return requiredLinkedCall(c, alias != null ? alias.getParameterList().getParameters()
                                : FloatDirectRuntimeProduct.constructorParameters(unit),
                        args -> linkedFloatConstruction(c, args));
            return linkedFloatConstruction(c, arguments(c));
        }
        if (linkedFloatDirect && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && FloatDirectRuntimeProduct.target(member) instanceof org.eclipse.ceylon.model.typechecker.model.Function method) {
            if (linkedCompleteFloat && c.getNamedArgumentList() != null) {
                var prelude = new ArrayList<Statement>();
                var receiver = snapshotArgument(runtimeFloatBox(expr(member.getPrimary()), member), prelude);
                return region(prelude, requiredLinkedCall(c, method.getFirstParameterList().getParameters(),
                        args -> linkedFloatMember(receiver, method, args, scalar(c.getTypeModel(), c), c)), c);
            }
            return linkedFloatMember(member, method, arguments(c), c);
        }
        if (floatStreams != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var floats = LinkedSingleton.Numeric.FLOAT;
            if (floatStreamIterator(member))
                return new RuntimeMemberCall(floats.cursor, expr(member.getPrimary()), "iterator", List.of(), loc(c));
            if (sourceFloatNext(member) || member.getDeclaration() == originalIterator.getDirectMember("next", null, false)
                    && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                    && floats.cursor.equals(linkedTupleReceiver(member.getPrimary())))
                return new RuntimeMemberCall(floats.next, expr(member.getPrimary()), "next", List.of(), loc(c));
        }
        var pair = FloatPairRuntimeProduct.target(c, linkedCompleteFloat);
        if (pair != null) {
            if (!linkedFloatPair) reject(c, "Float pair extrema require the verified Float pair runtime");
            if (linkedCompleteFloat && c.getNamedArgumentList() != null)
                return requiredLinkedCall(c, pair.getFirstParameterList().getParameters(),
                        args -> linkedFloatPair(c, pair.getName(), args));
            return linkedFloatPair(c, pair.getName(), arguments(c));
        }
        if (linkedFloatArray) {
            var construction = LinkedFloatArray.constructor(c);
            if (construction != null) return linkedFloatArrayConstruction(c, construction);
            if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
                var slot = LinkedFloatArray.slot(member);
                if (slot == LinkedFloatArray.Slot.READ || slot == LinkedFloatArray.Slot.SET || slot == LinkedFloatArray.Slot.ITERATOR)
                    return linkedFloatArrayCall(c, member, slot, statement);
            }
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression access) {
            var index = LinkedFloatIndex.slot(access);
            if (index == LinkedFloatIndex.Slot.LIST_INDEX || index == LinkedFloatIndex.Slot.ITERABLE_INDEX)
                return linkedFloatIndexed(c, access, index);
        }
        var formatter = LinkedFloatFormat.target(c, linkedCompleteFloat);
        if (formatter != null) return linkedFloatFormatCall(c, formatter);
        var parse = LinkedFloatParseResult.parse(c, linkedCompleteFloat);
        if (parse != null) {
            if (!linkedFloatParse) reject(c, "Float parsing requires the verified Float parser runtime");
            var site = floatUnaryArgument(c, "Linked Float parsing");
            var input = expr(site);
            boolean nullable = parse == LinkedFloatParseResult.Parse.NULLABLE;
            consume(input, nullable ? Kind.NULLABLE_STRING : Kind.STRING, site);
            var result = nullable ? new OptionalValue(Kind.FLOAT, true) : scalar(c.getTypeModel(), c);
            var raw = new RuntimeCall(result, parse.owner, parse.method, List.of(input), loc(c));
            return nullable ? linkedOptionalFloat(raw, c) : raw;
        }
        var extremum = FloatExtremaRuntimeProduct.target(c, linkedCompleteFloat);
        if (extremum != null) return linkedFloatExtremum(c, extremum.getName());
        if (floatAbsence != null && ungroup(c.getPrimary()) instanceof Tree.BaseMemberExpression member) {
            var generic = floatAbsence.function(member.getDeclaration());
            if (generic != null) return linkedFloatGeneric(c, member, generic);
            var callable = floatAbsence.extrema(member.getDeclaration());
            if (callable != null) return linkedFloatExtremum(c, callable.getName(), member, true);
        }
        var aggregate = LinkedFloatAggregates.target(c, linkedCompleteFloat);
        if (aggregate != null) return linkedFloatAggregate(c, aggregate.getName());
        if (linkedEveryPair && LinkedPairs.call(c) && (sourceLibrary || linkedPairApplication(c)))
            return linkedPairCall(c);
        if (LinkedStringBuilder.constructor(c)) {
            if (!linkedBuilder) reject(c, "StringBuilder requires the verified StringBuilder runtime");
            var args = arguments(c);
            if (!args.isEmpty()) reject(c, "Linked StringBuilder construction has no arguments");
            return new ConstructExpr(LinkedStringBuilder.CARRIER, LanguageRuntime.STRING_BUILDER, args, loc(c));
        }
        if (linkedFormatHelpers && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (LinkedFormatText.repeat(member)) {
                var text = expr(member.getPrimary());
                var count = expr(linkedUnaryArgument(c, "String.repeat"));
                consume(text, Kind.STRING, member);
                consume(count, Kind.INTEGER, c);
                return new RuntimeCall(Kind.STRING, LanguageRuntime.STRING, "repeat", List.of(text, count), loc(c));
            }
            if (LinkedCharacterSpan.iterator(member))
                return new RuntimeMemberCall(LinkedString.CURSOR, expr(member.getPrimary()), "iterator", arguments(c), loc(c));
        }
        if (linkedBuilder && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var slot = LinkedStringBuilder.slot(member);
            if (slot != null && slot != LinkedStringBuilder.Slot.STRING) return linkedBuilderCall(slot, member, c);
        }
        if (linkedString && LinkedString.constructor(c)) return linkedStringConstructor(c);
        if (linkedString && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (linkedCategory) {
                var categoryDefault = LinkedString.categoryDefault(member);
                if (categoryDefault != null) return linkedStringCategoryDefault(categoryDefault, member, c);
            }
            var slot = LinkedString.slot(member, linkedListPrefix);
            if (slot != null) {
                if (c.getNamedArgumentList() != null)
                    reject(c, "Linked String and Character collection methods require positional arguments");
                if (slot == LinkedString.Slot.PREFIX) return linkedStringPrefix(member, c);
                return linkedStringMember(slot, member.getPrimary(), arguments(c), c, statement);
            }
        }
        if (usesLinkedEmptySlots() && publicSingletonConstructor(c)) {
            var positional = c.getPositionalArgumentList();
            var carrier = LinkedSingleton.carrier(c.getTypeModel(), linkedOptionalSingleton, linkedNumericSingletons);
            var character = linkedString && LinkedString.SINGLETON.equals(LinkedString.carrier(c.getTypeModel(), c.getUnit()));
            if (character) carrier = LinkedString.SINGLETON;
            if ((!character && !LinkedSingleton.singleton(carrier) && LinkedSingleton.numericSingleton(carrier) == null)
                    || c.getNamedArgumentList() != null || positional == null
                    || positional.getPositionalArguments().size() != 1
                    || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
                reject(c, !linkedNumericSingletons.isEmpty()
                        ? "Linked Singleton construction requires exact Singleton<Integer>, Singleton<Integer?>"
                                + LinkedSingleton.numericApplications(linkedNumericSingletons) + " and one listed argument"
                        : linkedOptionalSingleton
                        ? "Linked Singleton construction requires exact Singleton<Integer> or Singleton<Integer?> and one listed argument"
                        : "Linked Singleton construction requires exact Singleton<Integer> and one listed Integer");
            return linkedSingleton(carrier, (Tree.ListedArgument) positional.getPositionalArguments().getFirst(), c);
        }
        if (usesLinkedEmptySlots() && LinkedEmptyOrSingleton.call(c)) {
            if (!linkedEmptyOrSingleton) reject(c, "emptyOrSingleton requires its linked language runtime owner");
            if (!LinkedEmptyOrSingleton.application(c) || c.getPositionalArgumentList() == null
                    || c.getPositionalArgumentList().getPositionalArguments().size() != 1
                    || !(c.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
                reject(c, "Linked emptyOrSingleton requires one listed argument in the checked Integer? application");
            return linkedEmptyOrSingleton(c);
        }
        if (usesLinkedEmptySlots() && linkedTuple && LinkedTuple.constructor(c)) {
            if (!LinkedTuple.TUPLE.equals(LinkedTuple.carrier(c.getTypeModel())) || c.getPositionalArgumentList() == null)
                reject(c, "Linked Tuple construction requires exact Tuple<Integer,Integer,Empty> and two positional arguments");
            var args = c.getPositionalArgumentList().getPositionalArguments();
            if (args.size() != 2 || args.stream().anyMatch(argument -> !(argument instanceof Tree.ListedArgument)))
                reject(c, "Linked Tuple construction requires two listed arguments");
            return linkedTuple((Tree.ListedArgument) args.get(0), ((Tree.ListedArgument) args.get(1)).getExpression(), c);
        }
        if (linkedArraySequenceSlices != null && linkedArraySequenceSlices.spanCall(c)) {
            var member = (Tree.QualifiedMemberExpression) c.getPrimary();
            var receiver = linkedSpanReceiver(member);
            var bounds = arguments(c);
            for (var bound : bounds) consume(bound, Kind.INTEGER, c);
            return new RuntimeMemberCall(LinkedSingleton.OPTIONAL_SEQUENTIAL, receiver, member.getDeclaration().getName(), bounds, loc(c));
        }
        if (linkedArraySequenceSlices != null && linkedArraySequenceSlices.call(c)) {
            var member = (Tree.QualifiedMemberExpression) c.getPrimary();
            var receiver = new CastExpr(LinkedArraySequenceSlices.SLICES, expr(member.getPrimary()), loc(member));
            var bounds = arguments(c);
            for (var bound : bounds) consume(bound, Kind.INTEGER, c);
            return new RuntimeMemberCall(LinkedSingleton.OPTIONAL_SEQUENTIAL, receiver, member.getDeclaration().getName(), bounds, loc(c));
        }
        if (usesLinkedEmptySlots() && linkedIterable != null && c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member) {
            if (sourceLibrary && member.getDeclaration() == linkedIterable.collect)
                return linkedIterableCollect(c, member);
            if (sourceLibrary && linkedIterable.slot(member, linkedIterable.map)
                    || applicationIterable != null && applicationIterable.map(c)) return linkedIterableMap(c, member);
            if (applicationIterableIterator(member)
                    || sourceLibrary && linkedIterable.slot(member, linkedIterable.iterator))
                return new RuntimeMemberCall(linkedTupleType(c.getTypeModel()), linkedIterableOperand(member),
                        linkedIterable.iterator.getName(), List.of(), loc(c));
            if (applicationIterableMember(member))
                reject(c, "Projected standalone Iterable supports direct iterator calls and map in the checked common helper");
        }
        if (usesLinkedEmptySlots() && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (linkedSingleton && LinkedSingleton.map(member)
                    && LinkedSingleton.singleton(linkedTupleType(member.getPrimary().getTypeModel())))
                return linkedSingletonMap(c, member);
            var slot = linkedSequenceSlot(member);
            if (slot != null && (linkedEmptyReceiver(member.getPrimary()) || linkedEmptyLiteralMember(member)))
                return linkedEmptyMember(slot, linkedEmptyOperand(member.getPrimary()), arguments(c), c, statement);
            if (slot != null) rejectPrivateSingletonSlot(member.getPrimary(), c);
            if (linkedTupleReceiver(member.getPrimary()) != null)
                reject(c, "Member is outside the projected public Tuple, Sequence and Iterator slots");
        }
        if (linkedBooleanParser != null && c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member) {
            var target = member.getDeclaration();
            if (target == linkedBooleanParser || target == linkedOptionalBooleanParser)
                return linkedBooleanParse(c, target == linkedOptionalBooleanParser);
        }
        if (c.getPrimary() instanceof Tree.BaseMemberExpression member
                && nativeDeclaration(member.getDeclaration(), identityHashHeader)) return identityHashCall(c);
        if (nonReturningInvocation(c) != null && (!nonReturningValue || c.getNamedArgumentList() != null))
            reject(c, "Nothing call requires direct positional use as a return, argument or Boolean conditional arm");
        var spread = finalCallSpread(c);
        if (spread != null) {
            var member = (Tree.BaseMemberExpression)c.getPrimary();
            var prefixSize = integerVariadicFunctions.get(member.getDeclaration());
            if (prefixSize == null)
                reject(spread, "SpreadArgument requires a direct Integer variadic call");
            var function = (org.eclipse.ceylon.model.typechecker.model.Function)member.getDeclaration();
            return integerVariadicCall(c, member, function, prefixSize, spread, statement);
        }
        if (c.getNamedArgumentList() != null && !libraryUnits.contains(current))
            return namedApplicationCall(c, statement);
        if (c.getPrimary() instanceof Tree.BaseTypeExpression constructor) {
            var failure = caughtFailure(constructor.getDeclaration());
            if (failure != null) return failureConstructor(c, failure);
        }
        if (c.getPrimary() instanceof Tree.BaseMemberExpression target) {
            var unzip = unzipOwner(target.getDeclaration());
            if (unzip != null) return unzipCall(c, target, unzip);
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == originalMap) {
            var source = specializedType(member.getPrimary().getTypeModel());
            if (entryStreamType(source)) return entryMap(c, member);
            if (pairStreamType(source, unit)) return pairMap(c, member, source.resolveAliases());
        }
        if (c.getPrimary() instanceof Tree.BaseTypeExpression constructor && singletonOwner(constructor.getDeclaration()))
            return constructIndexedSingleton(c);
        if ((linkedEntryTuple || originalEntry != null) && c.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() == unit.getEntryDeclaration()) {
            var positional = c.getPositionalArgumentList();
            if (c.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 2
                    || !positional.getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance))
                reject(c, "Entry requires two listed positional arguments");
            return constructEntry(c, positional.getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                    .map(Tree.ListedArgument::getExpression).toList());
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && chainMethod(member.getDeclaration()))
            return streamChain(c, member);
        if (insideJoinedSliceBody() && c == sequences.joins().split().fallback())
            return new SuperCall(FIXED_TUPLE, SPLIT_SEQUENCE, memberBinding(sequences.split().root()), arguments(c), loc(c));
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (sequenceSplitSlot(member.getDeclaration())) return sequenceSplit(c, member);
            var join = sequenceJoinSlot(sequences, member.getDeclaration());
            if (join != null) return sequenceJoinCall(c, member, join);
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && tupleConversionMembers.contains(member.getDeclaration()))
            return tupleConversion(c, member);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && leadingMembers.contains(member.getDeclaration()))
            return tupleLeading(c, member);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && hasTupleOwner(member.getPrimary().getTypeModel(), unit))
            return tupleCall(c, member);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && rangeReceiver(member)) {
            if (integerSpan.iteratorSlot(member.getDeclaration()) && arguments(c).isEmpty())
                return new MemberCall(references.get(originalIterator), receiver(member), bind(integerSpan.iterator()), List.of(), loc(c));
            if (!rangeCollections || !rangeCase(member.getPrimary()) || !integerSpan.collectionSlot(member.getDeclaration()))
                throw unsupportedRangeMember(c);
            var name = member.getDeclaration().getName();
            if (name.equals("get") || name.equals("getFromFirst")) {
                var target = name.equals("get") ? sequences.listGet().getDeclarationModel()
                        : originalIterable.getDirectMember("getFromFirst", null, false);
                return adapt(new MemberCall(OPEN_STREAM_OPTIONAL, receiver(member), memberBinding(target), arguments(c), loc(c)),
                        c.getTypeModel(), c);
            }
            for (var slice : sequences.slices()) {
                if (name.equals(slice.root().getName()))
                    return new MemberCall(SEQUENTIAL, receiver(member), memberBinding(slice.root()), arguments(c), loc(c));
            }
            throw unsupportedRangeMember(c);
        }
        if (insideOriginalSequenceBody() && c.getPrimary() instanceof Tree.BaseTypeExpression member
                && member.getDeclaration() == sequences.reversal().reverse().declaration())
            return new ConstructExpr(SEQUENTIAL, REVERSE.binding(), List.of(self(c)), loc(c));
        if (insideSequenceViewBody() && c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                && member.getDeclaration() == sequences.tails().subsequence().declaration())
            return constructSubsequence(c, member);
        if (c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member && collectMember(member))
            return collectCall(c, member);
        if (array != null && c.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == array.declaration())
            return arrayConstructor(c, type);
        var lexicalSlice = joinedSliceFallback(c);
        if (lexicalSlice != null)
            return new SuperCall(SEQUENTIAL, JOINED_SPAN_DEFAULT, memberBinding(lexicalSlice), arguments(c), loc(c));
        if (hasJoinedSlices() && insideOriginalSequenceBody() && sequences.spanBody().copies().stream().anyMatch(copy -> c == copy.wrap())) {
            var arguments = arguments(c);
            consume(arguments.getFirst(), ARRAY, c);
            return new ConstructExpr(SEQUENTIAL, ARRAY_SEQUENCE.binding(), arguments, loc(c));
        }
        if (inheritedSequence != null && c == inheritedSequence.arraySequence() && owner == originalIterable) {
            var arguments = arguments(c);
            consume(arguments.getFirst(),ARRAY,c);
            return new ConstructExpr(ARRAY_SEQUENCE,ARRAY_SEQUENCE.binding(),arguments,loc(c));
        }
        if (insideArraySequenceBody() && sequences.slices().stream().flatMap(slice -> slice.copies().stream())
                .anyMatch(copy -> c == copy.construction())) {
            var arguments = arguments(c);
            consume(arguments.getFirst(), ARRAY, c);
            return new ConstructExpr(SEQUENTIAL, ARRAY_SEQUENCE.binding(), arguments, loc(c));
        }
        if (array != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == array.iterator().getDeclarationModel()) {
            if (!arguments(c).isEmpty()) reject(c, "Array.iterator requires no arguments");
            return new MemberCall(scalar(c.getTypeModel(), c), receiver(member), ArrayOwner.ITERATOR, List.of(), loc(c));
        }
        if (sequences != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (insideSequenceViewBody()) {
                var navigation = sequences.viewNavigation();
                var target = member.getDeclaration();
                if (navigation.integerClamps().bodies().stream().anyMatch(body -> VerifiedSequences.declaration(body) == target))
                    return new DirectCall(Kind.INTEGER, bind(target), arguments(c), loc(c));
                if (navigation.namedBounds().containsKey(c))
                    return new MemberCall(SEQUENTIAL, sequenceSlotReceiver(root(target), receiver(member), c),
                            memberBinding(target), sequenceNamedBounds(c), loc(c));
            }
            if (selectedSequenceBody() && owner == sequences.sequential().declaration()
                    && sequences.trims().stream().anyMatch(trim -> trim.superCall() == c))
                return new MemberCall(SEQUENTIAL, sequenceSlotReceiver(root(member.getDeclaration()), self(c), c),
                        listTrimBinding(member.getDeclaration()), arguments(c), loc(c));
            if (selectedSequenceBody() && arrayOperations.containsKey(member.getDeclaration()))
                return nativeArrayCall(c, member);
            if (selectedSequenceBody() && owner == sequences.sequence().declaration()
                    && ungroup(member.getPrimary()) instanceof Tree.OfOp upcast && ungroup(upcast.getTerm()) instanceof Tree.Super
                    && member.getDeclaration().getContainer() == sequences.list().declaration()
                    && selectedSequenceBodies.contains(sequences.list().bodies().stream()
                            .filter(body -> VerifiedSequences.declaration(body) == member.getDeclaration()).findFirst().orElse(null)))
                return new SuperCall(Kind.BOOLEAN, SEQUENTIAL, memberBinding(member.getDeclaration()), arguments(c), loc(c));
        }
        if (classNameHeader != null && c.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == classNameHeader)
            return classNameCall(c);
        if (linkedCharacter != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var receiverType = member.getPrimary().getTypeModel();
            if (linkedCharacter.nativeMethod(member.getDeclaration()) && receiverType != null
                    && receiverType.resolveAliases().getDeclaration() == linkedCharacter.character) {
                var args = new ArrayList<Expr>();
                args.add(characterReceiver(member));
                args.addAll(arguments(c));
                return new RuntimeCall(scalar(c.getTypeModel(), c), LanguageRuntime.CHARACTER,
                        member.getDeclaration().getName(), args, loc(c));
            }
            if (linkedCharacter.application(receiverType)
                    && linkedCharacter.protocols.containsKey(member.getDeclaration().getContainer()))
                return characterProtocolCall(member, arguments(c), c);
        }
        if(c.getPrimary() instanceof Tree.BaseTypeExpression bt && language(bt.getDeclaration(),"Byte")) {
            var args=arguments(c); if(args.size()!=1 || args.getFirst().type()!=Kind.INTEGER) reject(c,"Byte requires one Integer");
            return new NativeCall(Kind.BYTE,Kind.INTEGER,"getByte",args,loc(c));
        }
        if(c.getPrimary() instanceof Tree.QualifiedMemberExpression m && nativeType(m.getPrimary().getTypeModel())) {
            if(!(m.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function)) reject(c,"Native value is not a method");
            return nativeMethod(m,expr(m.getPrimary()),arguments(c),c);
        }
        Declaration directTarget = c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression m ? m.getDeclaration() : null;
        boolean callableProperty = sourceLibrary && linkedCallable && directTarget instanceof Value
                && sourceLibraryCallable(c.getPrimary().getTypeModel()) != null;
        boolean unbound = !sourceLibrary && unboundCallableOwner(ungroup(c.getPrimary())) != null;
        boolean direct = !unbound && (functions.contains(directTarget) || members.contains(directTarget) && !callableProperty
                || directTarget != null && (language(directTarget, "print") || references.containsKey(directTarget) || javaBindings.staticTarget(directTarget).isPresent()));
        if (!direct) {
            var term = ungroup(c.getPrimary());
            var callee = term instanceof Tree.BaseMemberExpression callback
                    && (entryConstructorParameters.contains(callback.getDeclaration()) || entryMemberParameters.contains(callback.getDeclaration()))
                    ? localRead(callback.getDeclaration(), callback) : expr(c.getPrimary());
            if (!(callee.type() instanceof Callable)) reject(c, "Indirect invocation requires an admitted callable");
            var signature = (Callable)callee.type();
            if (LinkedSummary.callback(signature))
                reject(c, "Checked Summary closure values are admitted as grouping, accumulating and choosing arguments");
            if (floatStreams != null && floatStreams.streamCallable(term)) {
                var input = linkedUnaryArgument(c, "Linked Float callable");
                var expected = signature.parameters().getFirst().carrier();
                var value = LinkedFloatIndex.receiver(input.getTypeModel(), unit)
                        ? boundary(expr(input), LinkedIterable.FLOAT, input)
                        : linkedFloatStream(input, "Linked Float callable");
                return indirectCall(signature, callee, List.of(boundary(value, expected, input)), c);
            }
            if (LinkedCallable.binary(signature)) {
                var args = arguments(c);
                if (args.size() != 2) reject(c, "Linked Boolean predicate requires two listed arguments");
                return indirectCall(signature, callee, args, c);
            }
            if (emptyCollectValues.contains(signature)) {
                var expected = (Callable) signature.parameters().getFirst().carrier();
                return new IndirectCall(signature.result().carrier(), callee, List.of(discardedCallbackArgument(c, expected)), loc(c));
            }
            // Parentheses preserve the callable value. The inner term has
            // the checked application even when the wrapper has Unknown type.
            var checkedTarget = ungroup(c.getPrimary()).getTypeModel();
            var checkedResult = unit.getCallableReturnType(checkedTarget);
            var checkedParameters = unit.getCallableArgumentTypes(checkedTarget);
            if (checkedResult == null || checkedParameters.size() != signature.parameters().size())
                reject(c, "Indirect invocation requires a checked callable signature matching its argument slots");
            if (signature.ranged() && unit.getCallableRequiredParamCount(checkedTarget) != signature.requiredArity())
                reject(c, "Indirect invocation requires the checked callable arity range");
            // Exact Empty signatures can cross a function boundary.
            // Nothing supplies no arguments that could reach the callback.
            if ((checkedResult.isExactly(unit.getNullType()) || checkedResult.isExactly(unit.getEmptyType()))
                    && checkedParameters.size() == 1
                    && (emptyPredicateType(checkedParameters.getFirst())
                        || checkedResult.isExactly(unit.getEmptyType()) && emptyComparatorType(checkedParameters.getFirst()))) {
                var expected = (Callable) signature.parameters().getFirst().carrier();
                return new IndirectCall(signature.result().carrier(), callee, List.of(discardedCallbackArgument(c, expected)), loc(c));
            }
            var args = arguments(c,nullableStreamCallback(signature,checkedResult,checkedParameters));
            if(signature.defaultBit() && args.size()==1) args.add(binaryDefault(c));
            if (!signature.acceptsArity(args.size())) reject(c, "Indirect invocation requires its checked arity");
            for (int i = 0; i < args.size(); i++) {
                var parameter=signature.parameters().get(i).carrier();
                boolean sortCallback = false;
                if(i<c.getPositionalArgumentList().getPositionalArguments().size()) {
                    var argument=(Tree.ListedArgument)c.getPositionalArgumentList().getPositionalArguments().get(i);
                    exactStreams(argument.getExpression(),checkedParameters.get(i),argument);
                    // Retained sort can cross checked function boundaries; its
                    // binary Comparison parameter retains ordinary variance.
                    sortCallback = sequenceShape(checkedResult) != null && checkedParameters.size() == 1
                            && compatibleSortCallback(argument.getExpression(), checkedParameters.get(i));
                }
                boolean emptySelection = checkedResult.isExactly(unit.getEmptyType())
                        && emptyPredicateType(checkedParameters.get(i));
                if (!sortCallback) checkCallArgument(args.get(i), parameter, emptySelection, c);
                args.set(i,boundary(args.get(i),parameter,c));
            }
            return indirectCall(signature, callee, args, c);
        }
        if (c.getPrimary() instanceof Tree.BaseTypeExpression type && references.containsKey(type.getDeclaration())) {
            if (!(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class klass))
                reject(c, "Only concrete class construction is executable");
            var klass = (org.eclipse.ceylon.model.typechecker.model.Class)type.getDeclaration();
            if (klass.isAbstract()) reject(c, "Only concrete class construction is executable");
            scalar(c.getTypeModel(), c);
            var args = arguments(c);
            consumeArguments(args, required(klass.getParameterList()).getParameters(), c);
            return new ConstructExpr(required(references.get(klass)), references.get(klass).binding(), args, loc(c));
        }
        Declaration instanceTarget = c.getPrimary() instanceof Tree.QualifiedMemberExpression m ? m.getDeclaration()
                : c.getPrimary() instanceof Tree.BaseMemberExpression m ? m.getDeclaration() : null;
        if (members.contains(instanceTarget)) {
            if (!(instanceTarget instanceof org.eclipse.ceylon.model.typechecker.model.Function)) reject(c, "Member is not an instance method");
            var method = (org.eclipse.ceylon.model.typechecker.model.Function)instanceTarget;
            var primary = (Tree.StaticMemberOrTypeExpression)c.getPrimary();
            if(!method.getTypeParameters().isEmpty())memberActuals(method,required(primary.getTarget()).getTypeArgumentList(),c);
            else if (primary.getTypeArguments() instanceof Tree.TypeArgumentList) reject(c, "Generic member calls are unsupported");
            var recv = primary instanceof Tree.QualifiedMemberExpression m ? receiver(m) : self(c);
            checkStreamSlotReceiver(method, recv, primary);
            var slot = root(method);
            var linkedSlot = linkedNumericSlot(slot);
            if (linkedSlot != null) recv = new CastExpr(linkedSlot, recv, loc(primary));
            boolean linkedFloat = linkedSlot != null && linkedNumericProtocols.floating()
                    && linkedNumericProtocols.floatApplication(memberReceiverType(primary));
            boolean linkedInteger = linkedSlot != null && linkedNumericProtocols.integerApplication(memberReceiverType(primary));
            boolean linkedBinary = linkedSlot != null && linkedSlot.binding().equals(LanguageRuntime.BINARY);
            var indexSearch = sequenceIndexSearchSlot(slot);
            List<Expr> args;
            if (emptySequenceCallback(method)) {
                var parameter = method.getFirstParameterList().getParameters().getFirst();
                var expected = primary.getTarget().getTypedParameter(parameter).getFullType();
                args = new ArrayList<>();
                args.add(discardedCallbackArgument(c, nothingInputSignature(expected, c)));
            } else args = genericMember(method)?memberArguments(c,primary,method):arguments(c);
            if(streamMember(slot) || genericMember(method) || sequenceCallbackSlot(slot)) {
                var applied=required(primary.getTarget());var ps=method.getFirstParameterList().getParameters();
                if(args.size()!=ps.size()) reject(c,"Stream calls require exact required arity");
                var rootFunction=(org.eclipse.ceylon.model.typechecker.model.Function)slot;
                for(int i=0;i<args.size();i++) {
                    var argumentType=applied.getTypedParameter(ps.get(i)).getFullType();
                    var argument=(Tree.ListedArgument)c.getPositionalArgumentList().getPositionalArguments().get(i);
                    exactStreams(argument.getExpression(),argumentType,argument);
                    var expected=ps.get(i).getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid()
                        ? signature(new Logical(Kind.VOID,List.of()),unit.getCallableArgumentTypes(argumentType).stream().map(t->closed(t,c)).toList(),c):scalar(argumentType,c);
                    if (!sequenceSortSlot(slot) || !compatibleSortCallback(argument.getExpression(), argumentType))
                        checkCallArgument(args.get(i), expected, selectionMethod(method) && emptyPredicateType(argumentType), c);
                    args.set(i,boundary(args.get(i),parameterKind(rootFunction.getFirstParameterList().getParameters().get(i),c),c));
                }
            } else if (protocolMember(slot)) {
                var applied = required(primary.getTarget());
                var ps = method.getFirstParameterList().getParameters();
                boolean omittedBit = binarySet(method) && args.size() == 1;
                if (omittedBit && !linkedBinary) args.add(binaryDefault(c));
                if (args.size() != ps.size() && !(linkedBinary && omittedBit)) reject(c, "Protocol calls require exact arity");
                for (int i = 0; i < args.size(); i++) {
                    var expected = scalar(applied.getTypedParameter(ps.get(i)).getFullType(), c);
                    consume(args.get(i), expected, c);
                    if (linkedSlot != null && !LinkedNumericProtocols.erasedParameters(slot).get(i).equals("java.lang.Object"))
                        continue;
                    if (linkedInteger && expected == Kind.INTEGER) {
                        args.set(i, new RuntimeCall(new Reference(LanguageRuntime.INTEGER), LanguageRuntime.INTEGER, "instance",
                                List.of(args.get(i)), loc(c)));
                        continue;
                    }
                    if (linkedFloat && expected == Kind.FLOAT) {
                        args.set(i, runtimeFloatBox(args.get(i), c));
                        continue;
                    }
                    args.set(i, nativeType(((org.eclipse.ceylon.model.typechecker.model.Function)slot).getFirstParameterList().getParameters().get(i).getType()) ? new CastExpr(Kind.ERASED,args.get(i),loc(c)) : boundary(args.get(i), Kind.ERASED, c));
                }
            } else consumeArguments(args, method.getFirstParameterList().getParameters(), c);
            if (sequences != null && reduction(method)) args.add(reductionNullability(primary));
            if (sequenceMethod(method) || selectionMethod(method)) args.add(sequenceNullability(primary));
            Kind result = memberResult(method,c);
            if (!statement && result == Kind.VOID) reject(c, "Void call is only supported as a statement");
            var operands = new ArrayList<Expr>(); operands.add(recv); operands.addAll(args);
            var binding = checkedAllocation != null && checkedAllocation.member(slot) != null
                    ? checkedAllocation.dispatch(c, slot, primary.getTarget()) : memberBinding(method);
            var raw = new MemberCall(result, sequenceSlotReceiver(slot, operands.getFirst(), c),
                    binding, operands.subList(1, operands.size()), loc(c));
            if (indexSearch && !statement) return sequenceIndexResult(raw, scalar(c.getTypeModel(), c), c);
            if (sequenceListResultSlot(root(method)) && listType(c.getTypeModel(), sequences)) return raw;
            if(statement && !method.isDeclaredVoid() && streamDispatch(method)) scalar(c.getTypeModel(),c);
            if (linkedInteger && !statement && c.getTypeModel().isExactly(unit.getIntegerType())
                    && !LinkedNumericProtocols.erasedResultIsLong(slot))
                return new RuntimeMemberCall(Kind.INTEGER, new CastExpr(new Reference(LanguageRuntime.INTEGER), raw, loc(c)),
                        "longValue", List.of(), loc(c));
            if (linkedFloat && !statement && c.getTypeModel().isExactly(unit.getFloatType()))
                return unboxFloatProtocolResult(raw, c);
            return method.isDeclaredVoid() || statement ? raw : adapt(raw, c.getTypeModel(), c);
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var target = javaBindings.staticTarget(member.getDeclaration()).orElse(null);
            if (target == null || !member.getStaticMethodReference()
                    || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                    || !javaBindings.isOwner(qualifier.getDeclaration())
                    || member.getDeclaration().getContainer() != qualifier.getDeclaration()
                    || !(member.getMemberOperator() instanceof Tree.MemberOp)
                    || member.getTypeArguments() instanceof Tree.TypeArgumentList
                    || c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
                reject(c, "Only admitted resolved Java static calls are supported");
            var args = new ArrayList<Expr>();
            for (var argument : c.getPositionalArgumentList().getPositionalArguments()) {
                if (!(argument instanceof Tree.ListedArgument)) reject(argument, "Java calls require listed arguments");
                args.add(expr(((Tree.ListedArgument)argument).getExpression()));
            }
            if (target.parameters().size() != args.size()) throw new IllegalStateException("Invalid resolved Java arity");
            for (int i = 0; i < args.size(); i++) consume(args.get(i), carrier(target.parameters().get(i)), c);
            Kind result = carrier(target.result());
            if (result == Kind.VOID && !statement) reject(c, "Void Java call cannot be used as a value");
            var function = (org.eclipse.ceylon.model.typechecker.model.Function)member.getDeclaration();
            if (function.isDeclaredVoid() != (result == Kind.VOID)) throw new IllegalStateException("Invalid Java void model");
            if (result != Kind.VOID && scalar(c.getTypeModel(), c) != (result == Kind.NULLABLE_STRING ? Kind.STRING : result))
                throw new IllegalStateException("Invalid resolved Java result type");
            return new ExternalStaticCall(result, target, args, loc(c));
        }
        if (!(c.getPrimary() instanceof Tree.BaseMemberExpression)) reject(c, "Only direct top-level calls are supported");
        var member = (Tree.BaseMemberExpression)c.getPrimary();
        var d = required(member.getDeclaration());
        boolean print = language(d, "print");
        if (!print && !functions.contains(d)) reject(c, "Call target is outside the supplied scalar functions");
        if (c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
            reject(c, "Only positional arguments are supported");
        var function = (org.eclipse.ceylon.model.typechecker.model.Function)d;
        if (pairedStreams.containsKey(d)) return pairedStreamCall(c, member, function, statement);
        var prefixSize = integerVariadicFunctions.get(d);
        if (prefixSize != null) return integerVariadicCall(c, member, function, prefixSize, null, statement);
        var formals = function.getFirstParameterList().getParameters();
        var positional = c.getPositionalArgumentList().getPositionalArguments();
        boolean ordinaryPositional = ordinaryApplicationFunctions.contains(d) && positional.size() == formals.size();
        var args = new ArrayList<Expr>();
        for (var a : positional) {
            if (!(a instanceof Tree.ListedArgument)) reject(a, "Only listed scalar arguments are supported");
            var expression = ((Tree.ListedArgument)a).getExpression();
            int index = args.size();
            var formal = !print && index < formals.size() ? formals.get(index) : null;
            if (ordinaryPositional && nonReturningValue(expression))
                args.add(valueExpr(expression, parameterKind(formal, expression)));
            else args.add(directArgument(expression, formal, member));
        }
        if (print) {
            if (!statement || args.size() != 1) reject(c, "print requires one scalar argument and statement position");
            var argument = args.getFirst();
            if (floatStreams != null && argument.type() instanceof OptionalValue optional && optional.present() == Kind.FLOAT) {
                var prelude = new ArrayList<Statement>();
                var saved = snapshotArgument(argument, prelude);
                var present = new RuntimeCall(Kind.STRING, LanguageRuntime.FLOAT, "toString",
                        List.of(boundary(saved, Kind.FLOAT, c)), loc(c));
                var output = new SelectExpr(Kind.STRING, new PresentExpr(saved, loc(c)), present,
                        new StringLiteral("<null>", loc(c)), loc(c));
                return region(prelude, new PrintExpr(output, loc(c)), c);
            }
            if (linkedCompleteFloat && argument.type() instanceof UnionValue union && union.runtimeFloat() && !union.nullable())
                return new PrintExpr(new RuntimeMemberCall(Kind.STRING, argument, "toString", List.of(), loc(c)), loc(c));
            nonNull(argument, c); scalarValue(argument, c);
            return new PrintExpr(argument.type()==Kind.BYTE?nativeOperation("toString",argument,List.of(),Kind.STRING,c):argument, loc(c));
        }
        if (!function.getTypeParameters().isEmpty())
            for (var argument : required(member.getTarget()).getTypeArgumentList()) if(!numericFunction(function) || !nativeType(argument)) validateGenericArgument(argument, c);
        orderingActual(function, required(member.getTarget()).getTypeArgumentList(), c);
        if(ordering(function)) {
            var actual=member.getTarget().getTypeArgumentList().getFirst();
            for(var a:c.getPositionalArgumentList().getPositionalArguments())
                if(!((Tree.ListedArgument)a).getExpression().getTypeModel().isExactly(actual)) reject(a,"Ordering arguments require the exact concrete self type");
        }
        if (comparing(function)) {
            var actuals=member.getTarget().getTypeArgumentList();
            if (actuals.size()!=1) reject(c,"Listed factory requires a closed value type");
            closedArgument(actuals.getFirst(),c);
            var p=formals.getFirst();
            var expected=callable(unit.getSequentialElementType(member.getTarget().getTypedParameter(p).getFullType()),c);
            var pack=callbackPack(function,c);
            for (int i=0;i<args.size();i++) {
                var site=c.getPositionalArgumentList().getPositionalArguments().get(i);
                consume(args.get(i),expected,site);
                args.set(i,boundary(args.get(i),pack.element(),site));
            }
            var raw=new DirectCall(functionResult(function,1,c),bind(d),List.of(new PackExpr(pack,args,loc(c))),loc(c));
            return adapt(raw,c.getTypeModel(),c);
        }
        boolean defaulted = ordinaryApplicationFunctions.contains(d);
        if (args.size() != formals.size()
                && (!defaulted || args.size() > formals.size()
                    || formals.subList(args.size(), formals.size()).stream().anyMatch(p -> !p.isDefaulted())))
            reject(c, "Function requires exact required arity");
        for (int i = 0; i < args.size(); i++) {
            var p = formals.get(i);
            if (p.isDefaulted() && !defaulted || p.isSequenced()) reject(c, "Defaulted and sequenced parameters are unsupported");
            var expression = ((Tree.ListedArgument)c.getPositionalArgumentList().getPositionalArguments().get(i)).getExpression();
            if (args.get(i).type() != NonReturning.INSTANCE)
                args.set(i, checkDirectArgument(args.get(i), expression, p, member, c));
        }
        Kind result = functionResult(function, 1, c);
        if (!statement && result == Kind.VOID) reject(c, "Void call is only supported as a statement");
        Expr raw;
        if (args.size() == formals.size()) {
            raw = topLevelCall(d, result, args, member, c);
        } else {
            var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
            for (int i = 0; i < args.size(); i++) supplied.put(formals.get(i), args.get(i));
            raw = completeCall(c, result, d, formals, supplied);
        }
        if (raw instanceof RuntimeCall && !statement) return boundary(raw, scalar(c.getTypeModel(), c), c);
        return function.isDeclaredVoid() || statement || result == NonReturning.INSTANCE ? raw : adapt(raw, c.getTypeModel(), c);
    }

    private LinkedTypeParameterMaps.Member registeredTypeMember(Tree.QualifiedMemberExpression member) {
        if (linkedAppliedInterface) {
            var slot = LinkedAppliedInterface.member(member);
            if (slot != null) return slot;
        }
        var slots = linkedMapItems ? LinkedMapItems.member(member) : null;
        return slots != null ? slots : LinkedTypeParameterMaps.member(member);
    }

    private Expr typeMetamodelCall(Tree.InvocationExpression call) {
        if (!(ungroup(call.getPrimary()) instanceof Tree.StaticMemberOrTypeExpression member)) return null;
        var target = member.getDeclaration();
        if (member instanceof Tree.BaseMemberExpression
                && target == metamodelDeclaration("ceylon.language.meta", "typeLiteral")) {
            if (linkedAppliedInterface && member.getTypeArguments() instanceof Tree.TypeArgumentList types
                    && types.getTypes().size() == 1 && LinkedAppliedInterface.iterator(types.getTypes().getFirst().getTypeModel(), unit)
                    && arguments(call).isEmpty() && LinkedAppliedInterface.closedType(call.getTypeModel(), unit))
                return new RuntimeCall(CLOSED_TYPE, "ceylon.language.meta.typeLiteral_", "typeLiteral",
                        List.of(iteratorApplicationDescriptor(member)), loc(call));
            requireNothingReification(member);
            if (!arguments(call).isEmpty() || !closedMetamodelType(call.getTypeModel()))
                reject(call, "typeLiteral requires a checked closed Nothing result");
            return new RuntimeCall(CLOSED_TYPE, "ceylon.language.meta.typeLiteral_", "typeLiteral",
                    List.of(nothingMetamodelDescriptor(member)), loc(call));
        }
        if (!(member instanceof Tree.QualifiedMemberExpression qualified)
                || !(qualified.getMemberOperator() instanceof Tree.MemberOp) || qualified.getStaticMethodReference()
                || !(closedMetamodelType(qualified.getPrimary().getTypeModel())
                        || linkedAppliedInterface && LinkedAppliedInterface.typeMethod(qualified))
                || !(target instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != metamodelDeclaration("ceylon.language.meta.model", "Type"))
            return null;
        var methodName = method.getName();
        boolean reified = methodName.equals("union") || methodName.equals("intersection");
        Expr descriptor = null;
        if (reified) {
            var arguments = member.getTypeArguments() == null ? null : member.getTypeArguments().getTypeModels();
            var argument = arguments != null && arguments.size() == 1 ? arguments.getFirst() : null;
            if (linkedAppliedInterface && LinkedAppliedInterface.iterator(argument, unit))
                descriptor = iteratorApplicationDescriptor(member);
            else {
                requireNothingReification(member);
                descriptor = nothingMetamodelDescriptor(member);
            }
        }
        var receiver = expr(qualified.getPrimary());
        var parameters = arguments(call);
        boolean typeOf = methodName.equals("typeOf");
        if (parameters.size() != 1 || !(parameters.getFirst().type().equals(CLOSED_TYPE)
                || linkedAppliedInterface && LinkedAppliedInterface.widens(parameters.getFirst().type(), CLOSED_TYPE)
                || typeOf && (parameters.getFirst().type() == Kind.NULL || linkedAppliedInterface
                    && (parameters.getFirst().type() == Kind.CHARACTER || parameters.getFirst().type().equals(LinkedAppliedInterface.CURSOR)))))
            reject(call, "Selected Type calls require one checked closed Type or a null typeOf input");
        var argument = typeOf && linkedAppliedInterface ? entryTupleBox(parameters.getFirst(), call) : parameters.getFirst();
        var operands = reified ? List.of(descriptor, argument) : List.of(argument);
        return new RuntimeMemberCall(reified ? CLOSED_TYPE : Kind.BOOLEAN, receiver, methodName, operands, loc(call));
    }

    private NominalDescriptor iteratorApplicationDescriptor(Node site) {
        return new NominalDescriptor(LanguageRuntime.ITERATOR, List.of(nothingMetamodelDescriptor(site)), loc(site));
    }

    private void requireNothingReification(Tree.StaticMemberOrTypeExpression member) {
        if (!(member.getTypeArguments() instanceof Tree.TypeArgumentList arguments)
                || arguments.getTypes().size() != 1 || !arguments.getTypes().getFirst().getTypeModel().isNothing())
            reject(member, "Selected metamodel calls require an explicit reified Nothing argument");
    }

    private RuntimeField nothingMetamodelDescriptor(Node site) {
        return new RuntimeField(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "NothingType", loc(site));
    }

    private Expr linkedBooleanParse(Tree.InvocationExpression call, boolean optional) {
        var positional = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Linked Boolean parsing requires one positional String argument");
        var argument = arguments(call).getFirst();
        var expected = optional ? Kind.NULLABLE_STRING : Kind.STRING;
        consume(argument, expected, call);
        var location = loc(call);
        var raw = new RuntimeCall(Kind.ERASED, optional ? NominalRuntimeProduct.PARSER : NominalRuntimeProduct.BOOLEAN,
                optional ? "parseBoolean" : "parse", List.of(boundary(argument, expected, call)), location);
        return new RuntimeCall(scalar(call.getTypeModel(), call), NominalRuntimeProduct.PARSER,
                optional ? "$optionalCarrier" : "$unionCarrier", List.of(raw), location);
    }

    private Expr topLevelCall(Declaration target, Kind result, List<Expr> arguments, Tree.Term use, Node site) {
        var runtimeOwner = linkedExtrema.get(target);
        if (runtimeOwner != null) {
            var actual = ((Tree.StaticMemberOrTypeExpression)use).getTarget().getTypeArgumentList().getFirst().resolveAliases();
            if (sourceOwners.contains(actual.getDeclaration()) && actual.getSupertype(linkedComparable) != null) {
                var carrier = required(references.get(linkedComparable));
                var operands = arguments.stream().map(argument -> boundary(argument, carrier, site)).toList();
                return new RuntimeCall(carrier, runtimeOwner, target.getName(), operands, loc(site));
            }
            localExtremaUses.add(target);
        }
        return new DirectCall(result, bind(target), arguments, loc(site));
    }
    private Expr directArgument(Tree.Expression expression, org.eclipse.ceylon.model.typechecker.model.Parameter formal,
            Tree.BaseMemberExpression member) {
        if (formal != null && entryConstructorParameter(formal))
            return entryConstructorArgument(expression, member.getTarget().getTypedParameter(formal).getFullType());
        if (formal != null && entryMemberParameter(formal))
            return entryMemberArgument(expression, member.getTarget().getTypedParameter(formal).getFullType());
        return expr(expression);
    }
    private Expr integerVariadicCall(Tree.InvocationExpression call, Tree.BaseMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function function, int prefixSize,
            Tree.SpreadArgument spread, boolean statement) {
        var formals = function.getFirstParameterList().getParameters();
        var supplied = call.getPositionalArgumentList().getPositionalArguments();
        int listedCount = supplied.size() - (spread == null ? 0 : 1);
        if (listedCount < prefixSize)
            reject(call, "Listed variadic calls require all fixed arguments");
        boolean nonempty = formals.getLast().isAtLeastOne();
        if (spread == null && listedCount == prefixSize && nonempty)
            reject(call, "Listed nonempty variadic calls require at least one tail argument");
        if (spread != null) {
            if (nonempty && !integerSequenceSpread(spread, true)
                    && (listedCount == prefixSize || !integerSequenceSpread(spread, false)))
                reject(spread.getExpression(),
                        "Nonempty variadic spread requires a checked [Integer+] operand or an Integer[] after a listed tail argument");
            if (!nonempty && !integerSequenceSpread(spread, false))
                reject(spread.getExpression(), "Variadic spread requires a checked Integer[] operand");
        }
        var args = new ArrayList<Expr>();
        var tail = new ArrayList<Expr>();
        var nullable = new ArrayList<Expr>();
        for (int i = 0; i < listedCount; i++) {
            var argument = supplied.get(i);
            if (!(argument instanceof Tree.ListedArgument))
                reject(argument, "Variadic calls require listed positional arguments");
            var expression = ((Tree.ListedArgument)argument).getExpression();
            if (i < prefixSize) {
                var formal = formals.get(i);
                args.add(checkDirectArgument(directArgument(expression, formal, member), expression, formal, member, argument));
            } else {
                tail.add(tupleElement(expression, Kind.INTEGER));
                nullable.add(new BooleanLiteral(false, loc(expression)));
            }
        }
        Expr terminal = spread == null ? null : tupleTerminal(spread.getExpression());
        if (!tail.isEmpty()) terminal = boundary(new TupleExpr(tail, nullable, terminal, loc(call)), SEQUENTIAL, call);
        else if (terminal == null) terminal = emptySequence(call);
        args.add(terminal);
        Kind result = functionResult(function, 1, call);
        if (!statement && result == Kind.VOID) reject(call, "Void call is only supported as a statement");
        var raw = new DirectCall(result, bind(function), args, loc(call));
        return function.isDeclaredVoid() || statement ? raw : adapt(raw, call.getTypeModel(), call);
    }
    private Expr checkDirectArgument(Expr value, Tree.Expression expression,
            org.eclipse.ceylon.model.typechecker.model.Parameter formal, Tree.BaseMemberExpression member, Node site) {
        var parameter = parameterKind(formal, site);
        if (privateSingletonBindings.contains(formal.getModel()) && LinkedSingleton.OWNER.equals(value.type()))
            reject(expression, "A Singleton<Integer> helper cannot mix public and private indexed uses");
        if (parameter == Identity.IDENTIFIABLE && !expression.getTypeModel().isSubtypeOf(unit.getIdentifiableType()))
            reject(expression, "Identity argument lacks checked Identifiable subtype proof");
        var applied = required(member.getTarget()).getTypedParameter(formal).getFullType();
        exactStreams(expression, applied, site);
        var expected = parameter == Identity.IDENTIFIABLE || parameter instanceof CaughtFailure
                || entryConstructorParameter(formal) || entryMemberParameter(formal)
                ? parameter : appliedParameter(formal, applied, site);
        if (applicationIterable != null && applicationIterable.result(member.getDeclaration())
                && LinkedCallable.nativeSignature(parameter) && expression.getTypeModel().isSubtypeOf(applied))
            return boundary(value, parameter, site);
        consume(value, expected, site);
        return boundary(value, parameter, site);
    }
    private Expr namedApplicationCall(Tree.InvocationExpression call, boolean statement) {
        if (!(call.getPrimary() instanceof Tree.BaseMemberExpression member)
                || !ordinaryApplicationFunctions.contains(member.getDeclaration()))
            reject(call, "Named arguments require a direct ordinary top-level application function");
        var member = (Tree.BaseMemberExpression)call.getPrimary();
        var function = (org.eclipse.ceylon.model.typechecker.model.Function)member.getDeclaration();
        var named = call.getNamedArgumentList();
        if (named.getSequencedArgument() != null)
            reject(named.getSequencedArgument(), "Named calls require specified arguments only");
        var formals = function.getFirstParameterList().getParameters();
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var argument : named.getNamedArguments()) {
            if (!(argument instanceof Tree.SpecifiedArgument))
                reject(argument, "Named calls require specified arguments only");
            var formal = argument.getParameter();
            if (!formals.contains(formal) || supplied.containsKey(formal))
                throw new IllegalStateException("Invalid named argument binding after successful checking");
            var expression = ((Tree.SpecifiedArgument)argument).getSpecifierExpression().getExpression();
            var value = directArgument(expression, formal, member);
            supplied.put(formal, checkDirectArgument(value, expression, formal, member, argument));
        }
        Kind result = functionResult(function, 1, call);
        if (!statement && result == Kind.VOID) reject(call, "Void call is only supported as a statement");
        var raw = completeCall(call, result, function, formals, supplied);
        return function.isDeclaredVoid() || statement ? raw : adapt(raw, call.getTypeModel(), call);
    }
    private Expr linkedFloatConstruction(Tree.Term call, List<Expr> arguments) {
        var box = LinkedSingleton.Numeric.FLOAT;
        return new RuntimeMemberCall(Kind.FLOAT, new ConstructExpr(box.box, LanguageRuntime.FLOAT, arguments, loc(call)),
                box.read, List.of(), loc(call));
    }

    private Expr linkedFloatPair(Tree.Term call, String method, List<Expr> arguments) {
        for (var argument : arguments) consume(argument, Kind.FLOAT, call);
        return new RuntimeCall(Kind.FLOAT, LanguageRuntime.FLOAT, method, arguments, loc(call));
    }

    private Expr requiredLinkedCall(Tree.InvocationExpression call,
            List<org.eclipse.ceylon.model.typechecker.model.Parameter> formals,
            java.util.function.Function<List<Expr>, Expr> invocation) {
        var written = CheckedArguments.written(call, formals);
        if (written == null) reject(call, "Linked Float calls require listed or specified arguments");
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        written.forEach((formal, site) -> supplied.put(formal, expr(site)));
        return completeCall(call, formals, supplied, (formal, prior) -> {
            throw new IllegalStateException("Unexpected Float default: " + formal.getName());
        }, invocation);
    }

    private Expr linkedFloatFormatCall(Tree.InvocationExpression call, org.eclipse.ceylon.model.typechecker.model.Function target) {
        if (!linkedFloatFormat) reject(call, "Float formatting requires the verified Float formatter runtime");
        var written = CheckedArguments.written(call, target);
        if (written == null) reject(call, "Linked Float formatting requires listed or specified arguments");
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var entry : written.entrySet()) {
            var parameter = entry.getKey();
            var site = entry.getValue();
            var expected = formatterParameter(parameter, site);
            var value = expr(site);
            consume(value, expected, site);
            supplied.put(parameter, boundary(value, expected, site));
        }
        return completeFormatterCall(target, supplied, call);
    }

    private Expr completeFormatterCall(org.eclipse.ceylon.model.typechecker.model.Function target,
            LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr> supplied, Tree.Term site) {
        var owner = target.isStatic() ? LanguageRuntime.FLOAT : FloatFormatHelpersRuntimeProduct.OWNER;
        var method = target.getName();
        return completeCall(site, target.getFirstParameterList().getParameters(), supplied,
                (formal, prior) -> new RuntimeCall(formatterParameter(formal, site), owner,
                        method + "$" + formal.getName(), prior, loc(site)),
                args -> new RuntimeCall(Kind.STRING, owner, method, args, loc(site)));
    }

    private Expr defaultedReference(Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function target, boolean formatter) {
        var type = member.getTypeModel();
        var tuple = unit.getCallableTuple(type);
        var inputs = unit.getCallableArgumentTypes(type);
        var minimum = unit.getCallableRequiredParamCount(type);
        var formals = target.getFirstParameterList().getParameters();
        if (member.getTarget() == null || member.getTarget().getDeclaration() != target
                || !member.getTarget().getFullType().isExactly(type) || tuple == null || unit.isCallableVariadic(type)
                || minimum >= inputs.size() || unit.getTupleMaximumLength(tuple) != inputs.size()
                || inputs.size() != formals.size()) reject(member, "Defaulted references require their exact checked finite signature");
        for (int i = 0; i < inputs.size(); i++) {
            var formal = formals.get(i);
            if (formal.isSequenced() || formal.isDefaulted() != (i >= minimum) || !formal.getType().isExactly(inputs.get(i)))
                reject(member, "Defaulted references require a required prefix and checked trailing defaults");
        }
        var result = target.isDeclaredVoid() ? new Logical(Kind.VOID, List.of()) : closed(unit.getCallableReturnType(type), member);
        var parameters = inputs.stream().map(input -> closed(input, member)).toList();
        var signature = signature(result, parameters, minimum, member);
        var bodies = new ArrayList<Function>();
        for (int arity = signature.requiredArity(); arity <= parameters.size(); arity++) {
            var args = new ArrayList<Parameter>();
            var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
            for (int i = 0; i < arity; i++) {
                var name = "$arg" + i;
                var kind = parameters.get(i).carrier();
                var formal = formals.get(i);
                var physical = formatter ? formatterParameter(formal, member) : parameterKind(formal, member);
                args.add(new Parameter(kind, name));
                supplied.put(formal, boundary(new LocalRead(kind, name, loc(member)), physical, member));
            }
            var value = formatter ? completeFormatterCall(target, supplied, member)
                    : completeCall(member, functionResult(target, 1, member), target, formals, supplied);
            var returnValue = boundary(value, result.carrier(), member);
            var statement = stmt(result.carrier() == Kind.VOID ? "eval" : "return", null, null, returnValue, List.of(), List.of(), member);
            bodies.add(new Function("$invoke", result.carrier(), args, List.of(statement), loc(member)));
        }
        var name = "$closure" + nextClosure++;
        var full = bodies.removeLast();
        closures.add(new Closure(name, signature, List.of(), full, false, loc(member), null, bodies));
        return new ConstructExpr(signature, name, List.of(), loc(member));
    }

    private Kind formatterParameter(org.eclipse.ceylon.model.typechecker.model.Parameter formal, Node site) {
        if (LinkedFloatFormat.optionalCharacter(formal.getType(), unit)) return optionalPrimitive(Kind.CHARACTER);
        return scalar(formal.getType(), site);
    }

    private Expr completeCall(Tree.Term call, Kind result, Declaration target,
            List<org.eclipse.ceylon.model.typechecker.model.Parameter> formals,
            LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr> supplied) {
        return completeCall(call, formals, supplied,
                (formal, prior) -> new DirectCall(parameterKind(formal, call), defaultBinding(formal), prior, loc(call)),
                args -> new DirectCall(result, bind(target), args, loc(call)));
    }

    private Expr completeCall(Tree.Term call, List<org.eclipse.ceylon.model.typechecker.model.Parameter> formals,
            LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr> supplied,
            java.util.function.BiFunction<org.eclipse.ceylon.model.typechecker.model.Parameter, List<Expr>, Expr> defaultCall,
            java.util.function.Function<List<Expr>, Expr> invocation) {
        var prelude = new ArrayList<Statement>();
        // Insertion order follows the written arguments. Formal order governs only the defaults and final call.
        supplied.replaceAll((formal, value) -> snapshotArgument(value, prelude));
        var arguments = new ArrayList<Expr>();
        for (var formal : formals) {
            var value = supplied.get(formal);
            if (value == null) {
                if (!formal.isDefaulted())
                    reject(call, "Call requires an explicit argument for parameter '" + formal.getName() + "'");
                value = snapshotArgument(defaultCall.apply(formal, List.copyOf(arguments)), prelude);
            }
            arguments.add(value);
        }
        var direct = invocation.apply(List.copyOf(arguments));
        return prelude.isEmpty() ? direct : region(prelude, direct, call);
    }
    private Expr snapshotArgument(Expr value, List<Statement> prelude) {
        var snapshot = "$s" + nextSnapshot++;
        prelude.add(new Statement("local", snapshot, value.type(), value, List.of(), List.of(), value.location()));
        return new LocalRead(value.type(), snapshot, value.location());
    }
    private VerifiedLanguageFunction unzipOwner(Declaration declaration) {
        if (originalUnzipEntries != null && declaration == originalUnzipEntries.declaration()) return originalUnzipEntries;
        return originalUnzipPairs != null && declaration == originalUnzipPairs.declaration() ? originalUnzipPairs : null;
    }

    private Expr unzipCall(Tree.InvocationExpression call, Tree.BaseMemberExpression target, VerifiedLanguageFunction definition) {
        var operation = definition.declaration().getName();
        boolean entries = definition.unzip().entries();
        var positional = call.getPositionalArgumentList();
        if (positional == null || call.getNamedArgumentList() != null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, operation + " requires one listed stream argument");
        var types = target.getTarget().getTypeArgumentList();
        if (types.size() != 3 || !(entries
                ? types.getFirst().isExactly(unit.getIntegerType()) && nullableString(types.get(1), unit)
                : types.getFirst().isExactly(unit.getStringType()) && types.get(1).isExactly(unit.getIntegerType())))
            reject(call, entries ? "unzipEntries requires Integer keys and nullable String items"
                    : "unzipPairs requires exact [String,Integer] elements");
        var absent = types.getLast();
        if (!absent.isNothing() && !absent.isExactly(unit.getNullType()))
            reject(call, operation + " requires an exact Null or Nothing absence");
        var positions = projectedStreamPair(call.getTypeModel(), unit);
        if (positions == null || fixedPairProjection(positions, unit) == entries || positions.stream().anyMatch(position -> !position.resolveAliases()
                .getTypeArgumentList().getLast().isExactly(absent)))
            reject(call, operation + " requires the exact checked projection positions and absence");
        var argument = ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
        var row = entries ? unit.getEntryType(types.getFirst(), types.get(1)) : unit.getTupleType(types.subList(0, 2), null, -1);
        var expected = originalIterable.appliedType(null, List.of(row, absent));
        exactStreams(argument, expected, argument);
        var source = expr(argument);
        var iterable = references.get(originalIterable);
        consume(source, iterable, argument);
        var absence = absent.isNothing() ? StreamAbsence.NONEMPTY : StreamAbsence.MAY_BE_EMPTY;
        var application = new UnzipApplication(definition, absence);
        var binding = unzipApplications.computeIfAbsent(application, key -> bind(definition.declaration()) + "$unzip$" + key.absence());
        return new DirectCall(FIXED_TUPLE, binding, List.of(boundary(source, iterable, argument)), loc(call));
    }

    private void lowerUnzipApplications(List<Function> lowered) {
        if (unzipApplications.isEmpty()) return;
        var savedSource = current;
        var savedUnit = unit;
        var savedActuals = typeActuals;
        try {
            for (var application : unzipApplications.entrySet()) {
                var key = application.getKey();
                var definition = key.owner();
                current = definition.unit();
                unit = current.compilationUnit().getUnit();
                var declaration = definition.declaration();
                var types = declaration.getTypeParameters();
                var parameterModel = declaration.getFirstParameterList().getParameters().getFirst().getModel();
                var parameter = new Parameter(references.get(originalIterable), bind(parameterModel));
                boolean entries = definition.unzip().entries();
                typeActuals = Map.of(types.getFirst(), entries ? unit.getIntegerType() : unit.getStringType(),
                        types.get(1), entries ? unit.getOptionalType(unit.getStringType()) : unit.getIntegerType(),
                        types.getLast(), key.absence() == StreamAbsence.NONEMPTY ? unit.getNothingType() : unit.getNullType());
                activeUnzipResult = definition.unzip().result();
                bindingKinds.put(parameterModel, parameter.type());
                try {
                    var result = activeUnzipResult;
                    var value = tupleValue(result);
                    lowered.add(new Function(application.getValue(), FIXED_TUPLE, List.of(parameter),
                            List.of(collectReturn(value, result)), loc(definition.method()), BodyKind.IMPLEMENTED, bind(declaration)));
                } catch (Rejected ignored) { /* Keep checking the other specialization. */ }
                finally { bindingKinds.remove(parameterModel); }
            }
        } finally {
            activeUnzipResult = null;
            typeActuals = savedActuals;
            current = savedSource;
            unit = savedUnit;
        }
    }
    private Expr pairedStreamCall(Tree.InvocationExpression call, Tree.BaseMemberExpression target,
            org.eclipse.ceylon.model.typechecker.model.Function function, boolean statement) {
        boolean effect = function.isDeclaredVoid();
        boolean fold = function.getName().equals("foldPairs");
        boolean search = function.getName().equals("findPair");
        var definition = required(pairedStreams.get(function));
        boolean map = definition.pairedMap() != null;
        var zipBody = definition.zip();
        boolean zip = zipBody != null;
        boolean zippedMap = map && activeZip != null && call == activeZip.map();
        var result = zippedMap ? zipResult(activeZip) : zip ? zipResult(zipBody)
                : search ? PairedResult.TUPLE : PairedResult.INTEGER;
        if (effect && !statement) reject(call, "eachPair requires statement position");
        var operation = pairedOperation(function);
        var application = required(target.getTarget());
        var types = application.getTypeArgumentList().stream().map(this::specializedType).toList();
        var parameters = function.getFirstParameterList().getParameters();
        var positional = call.getPositionalArgumentList().getPositionalArguments();
        if (types.size() != function.getTypeParameters().size()
                || positional.size() != parameters.size() || !positional.stream().allMatch(Tree.ListedArgument.class::isInstance))
            reject(call, operation + " requires the exact positional stream and callback arguments");
        if (fold && !types.getFirst().isExactly(unit.getIntegerType()))
            reject(call, operation + " requires an exact Integer accumulator");
        if (map && !zippedMap && types.subList(0, 3).stream().anyMatch(type -> !type.isExactly(unit.getIntegerType())))
            reject(call, "mapPairs requires exactly two Integer streams and an Integer result");
        var left = pairedInput(types.get(fold || map ? 1 : 0));
        var right = pairedInput(types.get(fold || map ? 2 : 1));
        if (left == null || right == null || right == Kind.STRING
                || left == Kind.STRING && (fold || right != Kind.INTEGER))
            reject(call, operation + " requires an admitted exact pair of stream element types");
        if (!search && result == PairedResult.TUPLE && ((left != Kind.INTEGER && left != Kind.STRING) || right != Kind.INTEGER))
            reject(call, operation + " requires String/Integer or Integer/Integer inputs for zipped pairs");
        if (result == PairedResult.ENTRY && (left != Kind.STRING || right != Kind.INTEGER))
            reject(call, operation + " requires String keys and Integer items for zipped entries");
        var element = pairedResultType(result, left, right);
        if (search && (!optionalFixedPair(element, unit)
                || !specializedType(call.getTypeModel()).isExactly(unit.getOptionalType(element))))
            reject(call, "findPair requires exact String/Integer or Integer/nullable Integer inputs and its checked optional pair result");
        if (zippedMap && !types.getFirst().isExactly(element))
            reject(call, "mapPairs requires the verified zip result");
        int absenceIndex = map ? 3 : 2;
        var key = new PairedApplication(definition, left, right,
                map || zip ? mapInputAbsence(types.get(absenceIndex), call) : StreamAbsence.NONE,
                map || zip ? mapInputAbsence(types.get(absenceIndex + 1), call) : StreamAbsence.NONE, result);
        if (map || zip) {
            var expectedResult = key.mappedAbsence() == StreamAbsence.NONEMPTY
                    ? unit.getNonemptyIterableType(element) : unit.getIterableType(element);
            if (!specializedType(call.getTypeModel()).isExactly(expectedResult))
                reject(call, operation + " requires the checked union of both input absences");
        }
        var arguments = new ArrayList<Expr>(positional.size());
        for (int index = 0; index < positional.size(); index++) {
            var argument = ((Tree.ListedArgument) positional.get(index)).getExpression();
            var parameter = parameters.get(index);
            var expected = specializedType(application.getTypedParameter(parameter).getFullType());
            boolean callback = !zip && parameter == parameters.getLast();
            if (search && callback && !directPairPredicate(ungroup(argument)))
                reject(argument, "findPair requires an inline predicate or a direct top-level function reference");
            if (callback && !specializedType(ungroup(argument).getTypeModel()).isExactly(expected))
                reject(argument, operation + " requires the exact applied callback signature");
            exactStreams(argument, expected, argument);
            var value = callback && zippedMap && result == PairedResult.ENTRY && ungroup(argument) == activeZip.callback()
                    ? entryConstructorArgument(argument, expected) : expr(argument);
            var kind = callback && zippedMap ? pairedZipSignature(result, expected, argument)
                    : appliedParameter(parameter, expected, argument);
            consume(value, kind, argument);
            arguments.add(boundary(value, kind, argument));
        }
        var binding = pairedApplications.computeIfAbsent(key, added -> {
            pendingPairedApplications.addLast(added);
            return bind(function) + "$paired" + pairedApplications.size();
        });
        return new DirectCall(effect ? Kind.VOID : scalar(call.getTypeModel(), call), binding, arguments, loc(call));
    }
    private static boolean directPairPredicate(Tree.Term term) {
        return term instanceof Tree.FunctionArgument
                || term instanceof Tree.BaseMemberExpression member
                    && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function predicate
                    && predicate.isToplevel();
    }
    private static PairedResult zipResult(VerifiedZip zip) {
        return zip.entries() ? PairedResult.ENTRY : PairedResult.TUPLE;
    }
    private Type pairedResultType(PairedResult result, Kind left, Kind right) {
        return switch (result) {
            case INTEGER -> unit.getIntegerType();
            case TUPLE -> unit.getTupleType(List.of(pairedInputType(left), pairedInputType(right)), null, -1);
            case ENTRY -> unit.getEntryType(pairedInputType(left), pairedInputType(right));
        };
    }
    private Callable pairedZipSignature(PairedResult result, Type type, Node site) {
        return result == PairedResult.ENTRY ? entryConstructorSignature(specializedType(type), site)
                : zipCallbackSignature(type, site);
    }
    private Callable zipCallbackSignature(Type type, Node site) {
        var applied = specializedType(type);
        var positions = required(streamPairPositions(unit.getCallableReturnType(applied), unit));
        var result = fixedPairLogical(positions, site);
        return signature(result, unit.getCallableArgumentTypes(applied).stream().map(input -> closed(input, site)).toList(), site);
    }
    private Logical fixedPairLogical(List<Type> positions, Node site) {
        return new Logical(FIXED_TUPLE, positions.stream().map(position -> closed(position, site)).toList());
    }
    private Kind pairedInput(Type type) {
        if (type.isExactly(unit.getIntegerType())) return Kind.INTEGER;
        if (type.isExactly(unit.getOptionalType(unit.getIntegerType()))) return optionalPrimitive(Kind.INTEGER);
        if (type.isExactly(unit.getStringType())) return Kind.STRING;
        return null;
    }
    private Type pairedInputType(Kind kind) {
        if (kind == Kind.INTEGER) return unit.getIntegerType();
        if (kind == Kind.STRING) return unit.getStringType();
        if (kind.equals(optionalPrimitive(Kind.INTEGER))) return unit.getOptionalType(unit.getIntegerType());
        throw new IllegalStateException("Unrecognized paired stream element");
    }
    private StreamAbsence mapInputAbsence(Type type, Node site) {
        if (type.isNothing()) return StreamAbsence.NONEMPTY;
        if (type.isExactly(unit.getNullType())) return StreamAbsence.MAY_BE_EMPTY;
        reject(site, "mapPairs requires an exact Null or Nothing input absence");
        throw new AssertionError();
    }
    private void lowerPairedApplications(List<Function> lowered) {
        var savedUnit = unit;
        var savedSource = current;
        var savedResult = functionResult;
        var savedBindings = bindings;
        var savedKinds = bindingKinds;
        var savedCaptures = captures;
        try {
            while (!pendingPairedApplications.isEmpty()) {
                var application = pendingPairedApplications.removeFirst();
                var definition = application.owner();
                current = definition.unit();
                unit = current.compilationUnit().getUnit();
                var declaration = definition.declaration();
                var parameters = declaration.getTypeParameters();
                var actuals = new IdentityHashMap<TypeParameter, Type>();
                boolean map = definition.pairedMap() != null;
                activeZip = definition.zip();
                int firstInput = map || parameters.size() == 3 ? 1 : 0;
                if (firstInput == 1) actuals.put(parameters.getFirst(),
                        pairedResultType(application.result(), application.left(), application.right()));
                actuals.put(parameters.get(firstInput), pairedInputType(application.left()));
                actuals.put(parameters.get(firstInput + 1), pairedInputType(application.right()));
                if (map || activeZip != null) {
                    int absenceIndex = firstInput + 2;
                    actuals.put(parameters.get(absenceIndex), application.leftAbsence() == StreamAbsence.NONEMPTY
                            ? unit.getNothingType() : unit.getNullType());
                    actuals.put(parameters.get(absenceIndex + 1), application.rightAbsence() == StreamAbsence.NONEMPTY
                            ? unit.getNothingType() : unit.getNullType());
                }
                typeActuals = actuals;
                bindings = new IdentityHashMap<>(savedBindings);
                bindings.put(declaration, pairedApplications.get(application));
                bindingKinds = new IdentityHashMap<>();
                captures = new IdentityHashMap<>();
                try {
                    lowered.add(map ? pairedMap(definition, application) : function(definition.method()));
                } catch (Rejected ignored) { /* Keep checking the remaining applications. */ }
                finally { loops.clear(); }
            }
        } finally {
            typeActuals = Map.of();
            activeZip = null;
            unit = savedUnit;
            current = savedSource;
            functionResult = savedResult;
            bindings = savedBindings;
            bindingKinds = savedKinds;
            captures = savedCaptures;
        }
    }
    private Function pairedMap(VerifiedLanguageFunction definition, PairedApplication application) {
        var map = definition.pairedMap();
        var method = definition.method();
        var declaration = definition.declaration();
        var captures = new ArrayList<Parameter>();
        var parameters = declaration.getFirstParameterList().getParameters();
        for (var parameter : parameters) {
            var kind = parameter == parameters.getLast() && application.result() != PairedResult.INTEGER
                    ? pairedZipSignature(application.result(), parameterType(parameter), method) : parameterKind(parameter, method);
            bindingKinds.put(parameter.getModel(), kind);
            captures.add(new Parameter(kind, bind(parameter.getModel())));
        }
        var iterable = required(references.get(originalIterable));
        var iterator = required(references.get(originalIterator));
        var wrapperType = new Reference(bind(declaration) + "$iterable");
        var cursorType = new Reference(bind(declaration) + "$cursor");
        addPairedMapCursor(map, captures, cursorType, iterator,
                declaration.getFirstParameterList().getParameters().getLast().getModel());

        var open = map.iterator().getDeclarationModel();
        registerVerifiedRefinement(open);
        var cursor = new ConstructExpr(iterator, cursorType.binding(),
                captures.stream().map(capture -> sliceField(capture, map.cursor())).toList(), loc(map.cursor()));
        var iteratorMethod = new Function(memberBinding(open), iterator, List.of(),
                List.of(collectReturn(cursor, map.iteratorResult())), loc(map.iterator()), BodyKind.IMPLEMENTED, bind(open));
        var wrapperAt = loc(map.wrapper());
        streamObjects.add(new ObjectType(wrapperType, false, false, null, List.of(iterable), null,
                captures.stream().map(capture -> collectField(capture, wrapperAt)).toList(), captures,
                captures.stream().map(capture -> collectCapture(capture, map.wrapper())).toList(),
                List.of(iteratorMethod), application.mappedAbsence(), wrapperAt));
        var wrapper = new ConstructExpr(iterable, wrapperType.binding(),
                captures.stream().<Expr>map(capture -> new LocalRead(capture.type(), capture.binding(), wrapperAt)).toList(), wrapperAt);
        return new Function(bind(declaration), iterable, captures,
                List.of(collectReturn(wrapper, map.wrapperResult())), loc(method));
    }
    private void addPairedMapCursor(VerifiedPairedMap map, List<Parameter> captures, Reference cursorType,
            Reference iterator, Declaration callback) {
        var savedOwner = owner;
        var savedPairResult = pairedCursorResult;
        owner = map.cursor().getAnonymousClass();
        references.put(owner, cursorType);
        try {
            var at = loc(map.cursor());
            var callbackCapture = captures.getLast();
            var state = new ArrayList<State>();
            var initialization = new ArrayList<Statement>();
            state.add(collectField(callbackCapture, at));
            initialization.add(collectCapture(callbackCapture, map.cursor()));
            for (var opening : map.openings()) {
                var initializer = opening.getSpecifierOrInitializerExpression().getExpression();
                var value = expr(initializer);
                consume(value, iterator, opening);
                var saved = stored(opening.getDeclarationModel(), iterator, false, opening);
                state.add(saved);
                initialization.add(collectStore(saved.field(), value, opening));
            }
            registerVerifiedRefinement(map.next().getDeclarationModel());
            verifiedCaptures.put(callback, callbackCapture);
            var payload = ((Callable) callbackCapture.type()).result().carrier();
            if (payload == FIXED_TUPLE || entryApplications.containsKey(payload))
                pairedCursorResult = map.mappedResult();
            var next = function(map.next());
            streamObjects.add(new ObjectType(cursorType, false, false, null, List.of(iterator), null,
                    state, captures, initialization, List.of(next), StreamAbsence.NONE, at));
        } finally {
            verifiedCaptures.remove(callback);
            pairedCursorResult = savedPairResult;
            owner = savedOwner;
        }
    }
    private static String pairedOperation(org.eclipse.ceylon.model.typechecker.model.Function function) {
        return switch (function.getName()) {
            case "anyPair", "everyPair" -> "Paired predicates";
            default -> function.getName();
        };
    }
    private Expr tupleConversion(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var type = member.getPrimary().getTypeModel();
        var shape = sequenceShape(type);
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                || !call.getPositionalArgumentList().getPositionalArguments().isEmpty()
                || !hasTupleOwner(type, unit) && (shape == null || shape.absence() != StreamAbsence.NONEMPTY))
            reject(call, "Tuple conversion requires a direct zero-argument call on an admitted nonempty sequence");
        var result = sequenceShape(call.getTypeModel());
        var elementType = type.resolveAliases().getSupertype(sequences.sequence().declaration()).getTypeArgumentList().getFirst();
        if (result == null || result.absence() != StreamAbsence.NONEMPTY || !sameSequenceElement(elementType, result.element()))
            reject(call, "Tuple conversion requires its checked nonempty sequence result");
        element(result.element(), call);
        var receiver = receiver(member);
        return new MemberCall(SEQUENTIAL, new CastExpr(NONEMPTY_SEQUENCE, receiver, loc(member)),
                SEQUENCE_TUPLE, List.of(), loc(call));
    }
    private boolean rangeReceiver(Tree.QualifiedMemberExpression member) {
        return integerSpan != null && (integerRangeCarrier(member.getPrimary().getTypeModel())
                || provenRangeCase(member.getPrimary()));
    }

    private boolean integerRangeCarrier(Type type) {
        return integerSpan.integerRange(type) || integerSpan.integerRangeOrEmpty(type);
    }

    private boolean rangeCase(Tree.Term term) {
        return integerSpan != null && (integerSpan.integerRange(term.getTypeModel()) || provenRangeCase(term));
    }

    private Rejected unsupportedRangeMember(Node site) {
        reject(site, "An integer Range requires a supported direct collection operation");
        throw new AssertionError();
    }

    private boolean provenExpandedRange(Tree.Term term) {
        return integerRangeOrEmpty && integerSpan.expandedIntegerRange(term.getTypeModel()) && provenRangeCase(term);
    }

    private boolean provenRangeCase(Tree.Term term) {
        // The guard can establish Range even if visibility keeps the checked binding's public union type.
        return integerRangeOrEmpty && ungroup(term) instanceof Tree.BaseMemberExpression member
                && IntegerSpanLowering.RANGE.equals(bindingKinds.get(member.getDeclaration()))
                && (integerSpan.integerRangeOrEmpty(term.getTypeModel()) || integerSpan.expandedIntegerRange(term.getTypeModel()));
    }

    private static boolean nativeDeclaration(Declaration declaration, Declaration header) {
        // Explicit aliases can resolve an overload of the same checked native header.
        return declaration != null && header != null && (declaration == header
                || declaration.isNativeImplementation() && ModelUtil.getNativeHeader(declaration) == header);
    }

    private Expr identityHashCall(Tree.InvocationExpression call) {
        if (!linkedJvmLeaves) reject(call, "identityHash requires the JVM-leaves language runtime JAR");
        var arguments = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || arguments == null || arguments.getPositionalArguments().size() != 1
                || !(arguments.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "identityHash requires one positional argument");
        var argument = ((Tree.ListedArgument) arguments.getPositionalArguments().getFirst()).getExpression();
        if (!argument.getTypeModel().isSubtypeOf(unit.getIdentifiableType()))
            reject(argument, "identityHash requires a checked Identifiable argument");
        var value = expr(argument);
        consume(value, Identity.IDENTIFIABLE, argument);
        return jvmLeafCall(VerifiedJvmLeaves.Leaf.IDENTITY_HASH, Kind.INTEGER, List.of(value), call);
    }

    private RuntimeCall jvmLeafCall(VerifiedJvmLeaves.Leaf leaf, Kind type, List<Expr> args, Node site) {
        return new RuntimeCall(type, leaf.owner(), leaf.member(), args, loc(site));
    }

    private Expr classNameCall(Tree.InvocationExpression call) {
        if (linkedFinished == null) reject(call, "className requires an explicit language runtime JAR");
        var arguments = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || arguments == null || arguments.getPositionalArguments().size() != 1
                || !(arguments.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "className requires one positional argument");
        var argument = ((Tree.ListedArgument) arguments.getPositionalArguments().getFirst()).getExpression();
        var type = argument.getTypeModel().resolveAliases();
        if (type.isExactly(unit.getIntegerType())) {
            if (!linkedInteger) reject(call, "className on Integer requires the boxed Integer language runtime JAR");
            return new ClassNameCall(boundary(expr(argument), Kind.INTEGER, argument), loc(call));
        }
        if (linkedComparison != null && linkedComparison.owns(type.getDeclaration())) {
            var operand = expr(argument);
            // These checked declarations already use the runtime's reference carriers.
            consume(operand, required(references.get(type.getDeclaration())), argument);
            return new ClassNameCall(operand, loc(call));
        }
        if (linkedComparison == null && !type.isNothing() && comparisonValue(type))
            reject(call, "className on Comparison requires the boxed Comparison language runtime JAR");
        if (!(type.isSubtypeOf(unit.getNullType()) && !type.isNothing())
                && type.getDeclaration() != linkedFinished.baseDeclaration()
                && type.getDeclaration() != linkedFinished.singleton().getAnonymousClass())
            reject(call, linkedComparison == null
                    ? "className supports Null, the linked Finished sentinel, and Integer with the boxed Integer language runtime JAR"
                    : "className supports Null, the linked Finished sentinel, boxed Integer, and non-null linked Comparison values");
        return new ClassNameCall(expr(argument), loc(call));
    }

    private Reference namedFloatView(Declaration binding, Type type) {
        if (floatStreams == null || !floatStreams.publicBinding(binding)) return null;
        var carrier = linkedIterable.carrier(type);
        return LinkedIterable.floatTransport(carrier) ? carrier : null;
    }

    private static boolean publicFloatStreamKind(Kind kind) {
        return LinkedIterable.floatTransport(kind) || LinkedSingleton.Numeric.FLOAT.cursor.equals(kind);
    }

    private boolean publicFloatProtocolType(Tree.Type syntax) {
        if (floatStreams == null) return false;
        var enclosing = ModelUtil.getContainingClassOrInterface(syntax.getScope());
        if (LinkedFloatStreams.exactCursor(syntax.getTypeModel(), syntax.getUnit()))
            return enclosing != null && floatStreams.parent(enclosing) != null;
        if (!LinkedIterable.floatTransport(linkedIterable.carrier(syntax.getTypeModel()))) return false;
        // A source class that combines the original private protocols keeps those owners.
        return enclosing != null && floatStreams.parent(enclosing) != null;
    }

    private boolean floatStreamIterator(Tree.QualifiedMemberExpression member) {
        if (floatStreams == null || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp))
            return false;
        var declaration = member.getDeclaration();
        return LinkedSingleton.Numeric.FLOAT.cursor.equals(floatStreams.result(declaration))
                || declaration == linkedIterable.iterator
                && floatStreams.iterable(member.getPrimary(), linkedIterable) != null;
    }

    private boolean sourceFloatNext(Tree.QualifiedMemberExpression member) {
        return floatStreams != null && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && LinkedSingleton.Numeric.FLOAT.next.equals(floatStreams.result(member.getDeclaration()));
    }

    private void selectLinkedFloatInputs(List<CheckedUnit> units) {
        var locals = new IdentityHashMap<Declaration, Tree.Term>();
        var supplied = new ArrayList<Tree.Expression>();
        for (var checked : units) checked.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.AttributeDeclaration attribute) {
                var specification = attribute.getSpecifierOrInitializerExpression();
                if (!attribute.getDeclarationModel().isVariable() && specification != null)
                    locals.put(attribute.getDeclarationModel(), specification.getExpression());
                super.visit(attribute);
            }

            @Override public void visit(Tree.SequenceEnumeration sequence) {
                if (floatStreams != null && floatStreams.publicListing(sequence))
                    linkedFloatInputs.add(sequence);
                super.visit(sequence);
            }

            @Override public void visit(Tree.InvocationExpression call) {
                var construction = LinkedFloatArray.constructor(call);
                if (construction != null && !construction.sized()) {
                    var written = CheckedArguments.written(call, construction.formals());
                    if (written != null) supplied.addAll(written.values());
                } else if (floatStreams != null) {
                    Tree.Expression input = null;
                    if (LinkedFloatAggregates.target(call, true) != null || FloatExtremaRuntimeProduct.target(call, true) != null)
                        input = CheckedArguments.single(call);
                    else if (floatAbsence.streamCall(call)) {
                        input = CheckedArguments.single(call);
                        if (input == null) input = CheckedArguments.singleListed(call);
                    } else if (floatStreams.streamCallable(call.getPrimary()))
                        input = CheckedArguments.singleListed(call);
                    if (input != null) supplied.add(input);
                }
                super.visit(call);
            }
        }.setExceptionHandler((failure, site) -> { throw new IllegalStateException("Linked Float stream input selection failed", failure); }));
        for (var input : supplied) {
            var term = ungroup(input);
            var direct = true;
            var tracked = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            while (term instanceof Tree.BaseMemberExpression member && tracked.add(member.getDeclaration())
                    && locals.containsKey(member.getDeclaration())) {
                term = ungroup(locals.get(member.getDeclaration()));
                direct = false;
            }
            if (term instanceof Tree.SequenceEnumeration stream && LinkedFloatArray.listed(stream.getSequencedArgument(), stream.getUnit()) != null
                    || direct && term instanceof Tree.Tuple tuple && LinkedFloatArray.listed(tuple.getSequencedArgument(), tuple.getUnit()) != null)
                linkedFloatInputs.add(term);
        }
    }

    private Statement linkedFloatTraversal(Tree.ForStatement loop, Tree.Variable variable, Tree.Term input, Expr source) {
        if (variable == null) reject(loop, "Public Float traversal requires one immutable Float binding");
        annotations(variable, false);
        var declaration = variable.getDeclarationModel();
        if (declaration.isVariable() || !declaration.getType().isExactly(unit.getFloatType()))
            reject(variable, "Public Float traversal requires one immutable Float binding");
        bindingKinds.put(declaration, Kind.FLOAT);
        var binding = bind(declaration);
        var cursor = new RuntimeMemberCall(LinkedSingleton.Numeric.FLOAT.cursor, source, "iterator", List.of(), loc(input));
        var target = new Loop(nextLoop++);
        target.tracksExhaustion = true;
        target.next = "next";
        target.finished = new Reference(LanguageRuntime.SINGLETON);
        target.unboxing = new RuntimeUnboxing(LinkedSingleton.Numeric.FLOAT.box, "doubleValue");
        List<Statement> body;
        loops.push(target);
        try {
            body = block(loop.getForClause().getBlock());
        } finally {
            loops.pop();
        }
        var alternative = loop.getElseClause() == null ? List.<Statement>of() : block(loop.getElseClause().getBlock());
        return new Statement("stream", binding, Kind.FLOAT, cursor, body, alternative, loc(loop), null, target);
    }

    private Expr linkedFloatArrayConstruction(Tree.InvocationExpression call, LinkedFloatArray.Construction construction) {
        var written = CheckedArguments.written(call, construction.formals());
        if (written == null) reject(call, "Linked Float Array construction requires listed or specified arguments");
        var descriptor = new RuntimeField(NominalDescriptor.TYPE, LanguageRuntime.FLOAT, "$TypeDescriptor$", loc(call));
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var entry : written.entrySet()) {
            var site = entry.getValue();
            Expr value;
            if (construction.sized()) {
                value = expr(site);
                consume(value, entry.getKey() == construction.formals().getFirst() ? Kind.INTEGER : Kind.FLOAT, site);
            } else {
                var term = ungroup(site);
                var elements = term instanceof Tree.Tuple tuple ? LinkedFloatArray.listed(tuple.getSequencedArgument(), unit) : null;
                value = elements == null ? linkedFloatArrayInput(site)
                        : linkedListedFloats(elements, site, true);
            }
            supplied.put(entry.getKey(), value);
        }
        return completeCall(call, construction.formals(), supplied, (formal, prior) -> {
            throw new IllegalStateException("Unexpected Array constructor default: " + formal.getName());
        }, args -> {
            if (!construction.sized())
                return new ConstructExpr(LinkedFloatArray.CARRIER, FloatArrayRuntimeProduct.OWNER, List.of(descriptor, args.getFirst()), loc(call));
            var marker = new RuntimeField(LinkedFloatArray.SIZE_MARKER, FloatArrayRuntimeProduct.OWNER, "ofSize_", loc(call));
            return new ConstructExpr(LinkedFloatArray.CARRIER, FloatArrayRuntimeProduct.OWNER,
                    List.of(descriptor, marker, args.getFirst(), runtimeFloatBox(args.getLast(), call)), loc(call));
        });
    }

    private Expr linkedFloatArrayInput(Tree.Expression site) {
        if (LinkedFloatIndex.receiver(site.getTypeModel(), unit))
            return boundary(expr(site), LinkedIterable.FLOAT, site);
        return linkedFloatStream(site, "Linked Float Array construction");
    }

    private Expr linkedListedFloats(List<Tree.Expression> elements, Node site, boolean eager) {
        var prelude = new ArrayList<Statement>();
        var operands = new ArrayList<Expr>();
        for (var element : elements) {
            var value = eager ? snapshotArgument(expr(element), prelude) : producerFrame(frame -> expr(element));
            consume(value, Kind.FLOAT, element);
            operands.add(new DeferredFloat(new Region(List.of(), value), loc(element)));
        }
        return region(prelude, new RuntimeCall(LinkedIterable.FLOAT_NONEMPTY, FloatArrayRuntimeProduct.OWNER,
                "$listedFloats", operands, loc(site)), site);
    }

    private Expr linkedFloatArrayCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            LinkedFloatArray.Slot slot, boolean statement) {
        var receiver = expr(member.getPrimary());
        var written = CheckedArguments.written(call, (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration());
        if (written == null) reject(call, "Linked Float Array calls require listed or specified arguments");
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(receiver, prelude);
        var formals = ((org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration()).getFirstParameterList().getParameters();
        var inputs = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var entry : written.entrySet()) {
            var value = expr(entry.getValue());
            consume(value, entry.getKey() == formals.getFirst() ? Kind.INTEGER : Kind.FLOAT, entry.getValue());
            inputs.put(entry.getKey(), snapshotArgument(value, prelude));
        }
        return switch (slot) {
            case READ -> region(prelude, linkedFloatArrayRead(saved, required(inputs.get(formals.getFirst())), call), call);
            case SET -> {
                if (!statement) reject(call, "Array.set requires a statement");
                yield region(prelude, linkedFloatArraySet(saved, required(inputs.get(formals.getFirst())),
                        required(inputs.get(formals.getLast())), call), call);
            }
            case ITERATOR -> region(prelude, new RuntimeMemberCall(LinkedSingleton.Numeric.FLOAT.cursor,
                    saved, "iterator", List.of(), loc(call)), call);
            default -> throw new IllegalStateException("Unexpected Float Array method: " + slot);
        };
    }

    private Expr linkedFloatArrayRead(Expr receiver, Expr index, Node site) {
        return linkedOptionalFloat(new RuntimeMemberCall(new OptionalValue(Kind.FLOAT, true), receiver,
                "getFromFirst", List.of(index), loc(site)), site);
    }

    private Expr linkedFloatArraySet(Expr receiver, Expr index, Expr item, Node site) {
        return new RuntimeMemberCall(Kind.ERASED, receiver, "set", List.of(index, runtimeFloatBox(item, site)), loc(site));
    }

    private Expr linkedFloatArrayAssignment(Tree.IndexExpression index, Tree.Term item, Node site) {
        var prelude = new ArrayList<Statement>();
        var receiver = snapshotArgument(expr(index.getPrimary()), prelude);
        var key = snapshotArgument(expr(((Tree.Element) index.getElementOrRange()).getExpression()), prelude);
        var value = snapshotArgument(expr(item), prelude);
        consume(value, Kind.FLOAT, item);
        prelude.add(stmt("eval", null, null, linkedFloatArraySet(receiver, key, value, site), List.of(), List.of(), site));
        return region(prelude, value, site);
    }

    private Expr arrayConstructor(Tree.InvocationExpression call, Tree.BaseTypeExpression constructor) {
        var positional = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Array requires one positional stream argument");
        var argument = (Tree.ListedArgument) positional.getPositionalArguments().getFirst();
        var input = argument.getExpression();
        var parameter = array.constructor().getConstructor().getParameterList().getParameters().getFirst();
        var expected = required(constructor.getTarget()).getTypedParameter(parameter).getFullType();
        boolean originalSnapshot = inheritedSequence != null && call == inheritedSequence.array() && owner == originalIterable;
        if (!originalSnapshot) exactStreams(input, expected, argument);
        var value = expr(input);
        consume(value, references.get(originalIterable), argument);
        var arguments = new ArrayList<Expr>();
        arguments.add(value);
        if (insideOriginalSequenceBody() && hasJoinedSlices() && viewArrayCopies.contains(call)) {
            arguments.add(new MemberCall(Kind.BOOLEAN, new CastExpr(NONEMPTY_SEQUENCE, self(call), loc(call)),
                    SEQUENCE_ADMITS_NULL, List.of(), loc(call)));
        } else if (sequences != null) {
            arguments.add(originalSnapshot ? new LocalRead(Kind.BOOLEAN, SEQUENCE_NULLABILITY, loc(call))
                    : new BooleanLiteral(admitsNull(call.getTypeModel().getTypeArgumentList().getFirst()), loc(call)));
        }
        var result = scalar(call.getTypeModel(), call);
        if (viewArrayCopies.contains(call)) {
            arguments.set(0, boundary(value, SEQUENTIAL, input));
            return new DirectCall(result, ARRAY.binding() + "." + ArrayOwner.COPY_VIEW, arguments, loc(call));
        }
        return new ConstructExpr(result, ARRAY.binding(), arguments, loc(call));
    }
    private boolean admitsNull(Type type) { return unit.getNullValueDeclaration().getType().isSubtypeOf(type); }
    private Expr reductionNullability(Tree.StaticMemberOrTypeExpression member) {
        var type = member.getTarget().getTypeArgumentList().getFirst();
        return new BooleanLiteral(admitsNull(type),loc(member));
    }
    private Parameter sequenceParameter() { return new Parameter(Kind.BOOLEAN, SEQUENCE_NULLABILITY); }
    private Expr sequenceNullability(Tree.StaticMemberOrTypeExpression member) {
        if (inheritedSelect != null && member == inheritedSelect.sequence())
            return new LocalRead(Kind.BOOLEAN, SEQUENCE_NULLABILITY, loc(member));
        var receiver = memberReceiverType(member).getSupertype(originalIterable);
        var element = required(receiver).getTypeArgumentList().getFirst();
        return new BooleanLiteral(admitsNull(element),loc(member));
    }
    private Type memberReceiverType(Node site) {
        return site instanceof Tree.QualifiedMemberExpression qualified ? qualified.getPrimary().getTypeModel()
                : ((ClassOrInterface)owner).getType();
    }
    private static boolean pairLength(Tree.NaturalLiteral length) {
        // Literal analysis removes grouping before the checker parses the decimal length.
        try {
            return Integer.parseInt(length.getText().replace("_", "")) == 2;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
    private boolean hasEntryOwner(Type type) {
        return originalEntry != null && type != null && type.resolveAliases().getDeclaration() == originalEntry.declaration()
                && !(linkedEntryTuple && EntryTupleMetamodelProduct.entry(type, type.getDeclaration().getUnit()));
    }

    private boolean admittedEntry(Type type) {
        if (!hasEntryOwner(type) || !type.getVarianceOverrides().isEmpty()) return false;
        var arguments = type.getTypeArgumentList();
        if (arguments.size() != 2) return false;
        var key = arguments.getFirst();
        var item = arguments.getLast();
        var integer = unit.getIntegerType();
        var string = unit.getStringType();
        return key.isExactly(string) && item.isExactly(integer)
                || key.isExactly(integer) && (item.isExactly(integer) || item.isExactly(string) || nullableString(item, unit));
    }

    private boolean sameEntryComponent(Type checked, Type declared) {
        return checked.resolveAliases().isExactly(declared) || nullableString(checked, unit) && nullableString(declared, unit);
    }

    private boolean sameEntryType(Type source, Type target) {
        var left = source.resolveAliases();
        var right = target.resolveAliases();
        if (left.isExactly(right)) return true;
        if (!hasEntryOwner(left) || !hasEntryOwner(right)
                || !left.getVarianceOverrides().isEmpty() || !right.getVarianceOverrides().isEmpty()) return false;
        var from = left.getTypeArgumentList();
        var to = right.getTypeArgumentList();
        // Inference may normalize the singleton null in an indexed literal's item.
        return from.size() == 2 && to.size() == 2 && from.getFirst().isExactly(to.getFirst())
                && nullableString(from.getLast(), unit) && nullableString(to.getLast(), unit);
    }

    private boolean entryStreamType(Type type) {
        if (originalEntry == null || type == null) return false;
        var stream = type.resolveAliases();
        var declaration = stream.getDeclaration();
        if (declaration != originalIterable && declaration != originalIterator) return false;
        var arguments = stream.getTypeArgumentList();
        return !arguments.isEmpty() && hasEntryOwner(arguments.getFirst());
    }

    private Reference entryKind(Type type, Node site) {
        var arguments = type.getTypeArgumentList();
        if (arguments.size() != 2 || !type.getVarianceOverrides().isEmpty())
            reject(site, "Entry requires a closed checked key and item type");
        if (!admittedEntry(type))
            reject(site, "Entry requires String->Integer or an Integer key with an Integer, String or String? item");
        var carrier = new Reference("$entry$" + scalar(arguments.getFirst(), site) + "$" + scalar(arguments.getLast(), site));
        entryApplications.putIfAbsent(carrier, type);
        return carrier;
    }

    private Expr entryConstructorArgument(Tree.Term argument, Type expected) {
        var term = ungroup(argument);
        if (!(term instanceof Tree.BaseTypeExpression constructor)
                || constructor.getDeclaration() != originalEntry.declaration()
                || !(constructor.getTypeArguments() instanceof Tree.TypeArgumentList)
                || !(constructor.getTarget() instanceof Type application) || !hasEntryOwner(application)
                || !entryConstructorType(expected) || !specializedType(constructor.getTypeModel()).isExactly(expected)
                || !specializedType(application.getFullType()).isExactly(expected))
            reject(term, "Entry callback requires the directly supplied original Entry<String,Integer> constructor");

        var constructor = (Tree.BaseTypeExpression)term;
        var application = specializedType((Type)constructor.getTarget());
        var callback = entryConstructorSignature(expected, term);
        var carrier = entryKind(application, term);
        var parameters = new ArrayList<Parameter>();
        var arguments = new ArrayList<Expr>();
        for (var parameter : originalEntry.declaration().getParameterList().getParameters()) {
            var kind = scalar(application.getTypedParameter(parameter).getType(), term);
            var name = bind(parameter.getModel());
            parameters.add(new Parameter(kind, name));
            arguments.add(new LocalRead(kind, name, loc(term)));
        }
        var result = new ConstructExpr(carrier, carrier.binding(), arguments, loc(term));
        var adapter = "$closure" + nextClosure++;
        closures.add(new Closure(adapter, callback, List.of(),
                new Function("$invoke", carrier, parameters,
                        List.of(stmt("return", null, carrier, result, List.of(), List.of(), term)), loc(term)),
                false, loc(term)));
        return new ConstructExpr(callback, adapter, List.of(), loc(term));
    }

    private Expr entryMemberArgument(Tree.Term argument, Type expected) {
        var term = ungroup(argument);
        var input = entryMemberInput(expected);
        if (input == null || !(term instanceof Tree.QualifiedMemberExpression member)
                || !member.getStaticMethodReference() || !(member.getPrimary() instanceof Tree.BaseTypeExpression)
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !entryStoredMember(member.getDeclaration())
                || member.getTarget() == null || member.getTarget().getDeclaration() != member.getDeclaration())
            reject(term, "Entry callback requires a directly supplied exact original Entry.key or Entry.item reference");
        var member = (Tree.QualifiedMemberExpression) term;
        var actual = specializedType(member.getTypeModel());
        var actualInput = entryMemberInput(actual);
        var result = unit.getCallableReturnType(expected);
        // The chained indexed literal can retain the singleton null spelling in its Entry item.
        if (actualInput == null || !sameEntryType(actualInput, input)
                || !sameEntryComponent(unit.getCallableReturnType(actual), result))
            reject(member, "Entry callback requires the exact checked unary signature");
        var target = member.getTarget();
        var checkedQualifier = target.getQualifyingType();
        var qualifying = checkedQualifier == null ? null : specializedType(checkedQualifier).resolveAliases();
        if (!admittedEntry(qualifying) || !sameEntryType(qualifying, input)
                || !sameEntryComponent(result, specializedType(target.getType())))
            reject(member, "Entry callback requires the exact checked receiver and member result types");

        var signature = entryMemberSignature(expected, input, member);
        var receiver = new Parameter(signature.parameters().getFirst().carrier(), "$receiver");
        var value = entryMemberRead(qualifying, (Value) member.getDeclaration(), result,
                new LocalRead(receiver.type(), receiver.binding(), loc(member)), member);
        var output = signature.result().carrier();
        var adapter = "$closure" + nextClosure++;
        closures.add(new Closure(adapter, signature, List.of(),
                new Function("$invoke", output, List.of(receiver),
                        List.of(collectReturn(boundary(value, output, member), member)), loc(member)),
                false, loc(member)));
        return new ConstructExpr(signature, adapter, List.of(), loc(member));
    }

    private Expr entryMap(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var source = specializedType(member.getPrimary().getTypeModel()).resolveAliases();
        if (source.getDeclaration() != originalIterable || !source.getVarianceOverrides().isEmpty())
            reject(member, "Entry projection requires an exact Iterable receiver");
        var arguments = source.getTypeArgumentList();
        var element = arguments.getFirst();
        var absence = arguments.getLast();
        var positional = call.getPositionalArgumentList();
        if (!admittedEntry(element) || !absence.isNothing() && !absence.isExactly(unit.getNullType())
                || positional == null || call.getNamedArgumentList() != null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Entry map requires an admitted Entry stream and one listed projection");
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) originalMap;
        var parameter = method.getFirstParameterList().getParameters().getFirst();
        var callback = specializedType(member.getTarget().getTypedParameter(parameter).getFullType());
        var input = entryMemberInput(callback);
        if (input == null || !sameEntryType(element, input))
            reject(member, "Entry map requires an exact checked key or item projection");
        var expected = originalIterable.appliedType(null, List.of(unit.getCallableReturnType(callback), absence));
        if (!specializedType(call.getTypeModel()).isExactly(expected))
            reject(call, "Entry map requires the exact checked projection result and absence");

        var argument = ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
        var projection = entryMapArgument(argument, callback, input);
        return mapProjectionCall(call, member, expected, projection);
    }

    private Expr entryMapArgument(Tree.Term argument, Type callback, Type input) {
        if (ungroup(argument) instanceof Tree.FunctionArgument lambda
                && sameEntryType(input, unit.getEntryType(unit.getIntegerType(), unit.getOptionalType(unit.getStringType())))
                && nullableString(unit.getCallableReturnType(callback), unit)) {
            var actual = specializedType(lambda.getTypeModel());
            var actualInput = entryMemberInput(actual);
            if (actualInput == null || !sameEntryType(actualInput, input)
                    || !sameEntryComponent(unit.getCallableReturnType(actual), unit.getCallableReturnType(callback)))
                reject(lambda, "Inline Entry map requires the exact checked Entry<Integer,String?> to String? signature");
            return lambda(lambda, entryMemberSignature(callback, input, lambda), false, actualInput);
        }
        return entryMemberArgument(argument, callback);
    }

    private Expr pairMap(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member, Type source) {
        var arguments = source.getTypeArgumentList();
        var element = arguments.getFirst();
        var absence = arguments.getLast();
        var positions = projectablePairPositions(element, unit);
        var positional = call.getPositionalArgumentList();
        if (source.getDeclaration() != originalIterable || !source.getVarianceOverrides().isEmpty()
                || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || positions == null || !absence.isNothing() && !absence.isExactly(unit.getNullType())
                || positional == null || call.getNamedArgumentList() != null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Fixed-pair map requires an exact [String,Integer] Iterable and one listed projection");
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) originalMap;
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var callback = specializedType(member.getTarget().getTypedParameter(formal).getFullType());
        var argument = ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
        var projection = pairMapArgument(argument, element, positions, callback);
        var expected = originalIterable.appliedType(null, List.of(unit.getCallableReturnType(callback), absence));
        if (!specializedType(call.getTypeModel()).isExactly(expected))
            reject(call, "Fixed-pair map requires the exact checked projection result and absence");
        return mapProjectionCall(call, member, expected, projection);
    }

    private Expr pairMapArgument(Tree.Term argument, Type element, List<Type> positions, Type callback) {
        if (!(ungroup(argument) instanceof Tree.FunctionArgument lambda)
                || lambda.getTypeParameterList() != null || lambda.getParameterLists().size() != 1
                || lambda.getParameterLists().getFirst().getParameters().size() != 1
                || !(lambda.getParameterLists().getFirst().getParameters().getFirst() instanceof Tree.ValueParameterDeclaration row)
                || lambda.getExpression() == null
                || !(ungroup(lambda.getExpression()) instanceof Tree.IndexExpression index)
                || !(ungroup(index.getPrimary()) instanceof Tree.BaseMemberExpression receiver)
                || receiver.getDeclaration() != row.getParameterModel().getModel())
            throw unsupportedPairMapArgument(argument);
        var typed = row.getTypedDeclaration();
        var parameter = row.getParameterModel();
        var position = sequencePairIndex(index);
        if (typed.getType() instanceof Tree.ValueModifier || typed.getAnnotationList() != null
                    && !typed.getAnnotationList().getAnnotations().isEmpty()
                || parameter.isDefaulted() || parameter.isSequenced()
                || !specializedType(parameter.getType()).isExactly(element)
                || !specializedType(lambda.getTypeModel()).isExactly(callback)
                || position < 0 || !specializedType(index.getTypeModel()).isExactly(positions.get(position)))
            throw unsupportedPairMapArgument(argument);
        var output = closed(positions.get(position), index);
        if (!unit.getCallableReturnType(callback).isExactly(positions.get(position)))
            throw unsupportedPairMapArgument(argument);
        var signature = signature(output, List.of(fixedPairLogical(positions, row)), lambda);
        var at = loc(index);
        var input = new Parameter(FIXED_TUPLE, "$row");
        var read = tupleIndexedRead(new LocalRead(input.type(), input.binding(), loc(receiver)), new IntegerLiteral(position, at), index);
        var adapter = "$closure" + nextClosure++;
        closures.add(new Closure(adapter, signature, List.of(),
                new Function("$invoke", output.carrier(), List.of(input),
                        List.of(collectReturn(boundary(read, output.carrier(), index), index)), loc(lambda)),
                false, loc(lambda)));
        return new ConstructExpr(signature, adapter, List.of(), loc(lambda));
    }

    private Rejected unsupportedPairMapArgument(Node argument) {
        reject(argument, "Fixed-pair map requires an exact typed unary lambda reading its parameter at [0] or [1]");
        throw new AssertionError();
    }

    private Expr mapProjectionCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member, Type expected, Expr projection) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) originalMap;
        var parameter = method.getFirstParameterList().getParameters().getFirst();
        var owner = receiver(member);
        var argument = ((Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression();
        var adapted = boundary(projection, parameterKind(parameter, argument), argument);
        return new MemberCall(scalar(expected, call), owner, memberBinding(method), List.of(adapted), loc(call));
    }

    private Expr entryTupleDescriptor(Type actual, Node site) {
        var type = actual.resolveAliases();
        var at = loc(site);
        if (type.isUnion()) {
            var parts = type.getCaseTypes();
            return new RuntimeCall(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "tupleUnion",
                    List.of(entryTupleDescriptor(parts.getFirst(), site), entryTupleDescriptor(parts.getLast(), site)), at);
        }
        var kind = EntryTupleMetamodelProduct.component(type, unit);
        if (kind == null) reject(site, "Unlinked registered Entry or Tuple descriptor");
        if (kind.equals(CLOSED_TYPE)) return new RuntimeCall(NominalDescriptor.TYPE, LanguageRuntime.TUPLE,
                "closedTypeDescriptor", List.of(new BooleanLiteral(type.getTypeArgumentList().getFirst().isNothing(), at)), at);
        var box = switch (kind) {
            case Scalar.STRING -> LanguageRuntime.STRING;
            case Scalar.INTEGER -> LanguageRuntime.INTEGER;
            case Scalar.CHARACTER -> LanguageRuntime.CHARACTER;
            case Scalar.NULL -> LanguageRuntime.NULL_CLASS;
            case Reference reference -> reference.binding();
            default -> throw new IllegalStateException("Unlinked registered Entry or Tuple descriptor for " + type);
        };
        return new NominalDescriptor(box, at);
    }

    private Expr entryTupleBox(Expr value, Node site) {
        var owner = switch (value.type()) {
            case Scalar.STRING -> LanguageRuntime.STRING;
            case Scalar.INTEGER -> LanguageRuntime.INTEGER;
            case Scalar.CHARACTER -> LanguageRuntime.CHARACTER;
            default -> null;
        };
        if (owner != null) return new RuntimeCall(new Reference(owner), owner, "instance", List.of(value), loc(site));
        if (value.type() == Kind.NULLABLE_STRING || value.type() instanceof OptionalValue optional
                && optional.present() == Kind.INTEGER && !optional.runtimeBox()) {
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(value, prelude);
            var text = value.type() == Kind.NULLABLE_STRING;
            var box = new Reference(text ? LanguageRuntime.STRING : LanguageRuntime.INTEGER);
            var present = text ? saved : boundary(saved, Kind.INTEGER, site);
            return region(prelude, new SelectExpr(new OptionalReference(box), new PresentExpr(saved, loc(site)),
                    new RuntimeCall(box, box.binding(), "instance", List.of(present), loc(site)),
                    new NullLiteral(loc(site)), loc(site)), site);
        }
        return value;
    }

    private Expr constructEntry(Tree.Term site, List<? extends Tree.Term> operands) {
        var type = specializedType(site.getTypeModel()).resolveAliases();
        if (linkedEntryTuple && EntryTupleMetamodelProduct.entry(type, unit)) {
            var args = type.getTypeArgumentList();
            return new ConstructExpr(EntryTupleMetamodelProduct.ENTRY_TYPE, EntryTupleMetamodelProduct.ENTRY_TYPE.binding(),
                    List.of(entryTupleDescriptor(args.getFirst(), site), entryTupleDescriptor(args.getLast(), site),
                            entryTupleBox(expr(operands.getFirst()), site), entryTupleBox(expr(operands.getLast()), site)), loc(site));
        }
        if (!hasEntryOwner(type)) reject(site, "Entry construction requires the original checked Entry owner");
        var carrier = entryKind(type, site);
        var parameters = type.getTypeArgumentList();
        var arguments = new ArrayList<Expr>();
        for (int i = 0; i < operands.size(); i++) {
            var operand = operands.get(i);
            var parameter = parameters.get(i);
            var kind = scalar(parameter, operand);
            var actual = specializedType(operand.getTypeModel()).resolveAliases();
            if (!actual.isExactly(parameter) && !(kind == Kind.NULLABLE_STRING && actual.isSubtypeOf(parameter)))
                reject(operand, "Entry operands require the checked constructor parameter types");
            var value = expr(operand);
            consume(value, kind, operand);
            arguments.add(boundary(value, kind, operand));
        }
        return new ConstructExpr(carrier, carrier.binding(), arguments, loc(site));
    }

    private Expr entryRead(Tree.QualifiedMemberExpression member) {
        var receiverType = member.getPrimary().getTypeModel().resolveAliases();
        if (linkedEntryTuple && (EntryTupleMetamodelProduct.entry(receiverType, unit)
                || linkedTypeParameterMaps && LinkedTypeParameterMaps.entry(receiverType, unit))) {
            var model = unit.getEntryDeclaration();
            var declaration = member.getDeclaration();
            var name = declaration.getName();
            if (declaration != model.getDirectMember(name, null, false)
                    || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
                reject(member, "Expected checked public Entry getter");
            var receiver = expr(member.getPrimary());
            var at = loc(member);
            return switch (name) {
                case "pair" -> new RuntimeMemberCall(EntryTupleMetamodelProduct.PAIR_TYPE, receiver, "getPair", List.of(), at);
                case "coalesced" -> new RuntimeMemberCall(new OptionalReference(EntryTupleMetamodelProduct.ENTRY_TYPE), receiver, "getCoalesced", List.of(), at);
                case "hash" -> new RuntimeMemberCall(Kind.INTEGER, receiver, "getHash", List.of(), at);
                case "string" -> new RuntimeMemberCall(Kind.STRING, receiver, "getString", List.of(), at);
                case "key", "item" -> linkedBoxedRead(
                        new RuntimeMemberCall(Kind.ERASED, receiver, SourceLibrarySymbols.getter(name), List.of(), at),
                        scalar(member.getTypeModel(), member), member);
                default -> throw new IllegalStateException("Unlinked checked Entry property " + name);
            };
        }
        var carrier = entryKind(receiverType, member);
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
            reject(member, "Entry requires direct member reads");
        var declaration = member.getDeclaration();
        boolean pair = declaration == originalEntry.pair().getDeclarationModel();
        if (!pair && !entryStoredMember(declaration))
            reject(member, "Entry supports direct key, item and pair reads");
        var receiver = expr(member.getPrimary());
        consume(receiver, carrier, member);
        return entryMemberRead(receiverType, (Value) declaration, member.getTypeModel(), receiver, member);
    }

    private boolean entryStoredMember(Declaration declaration) {
        return originalEntry.fields().stream().anyMatch(field -> field.getDeclarationModel() == declaration);
    }

    private Expr entryMemberRead(Type receiverType, Value declaration, Type checked, Expr receiver, Node site) {
        var result = receiverType.getTypedMember(declaration, List.of()).getType();
        if (!sameEntryComponent(checked, result))
            reject(site, "Entry member reads require the exact checked member type");
        if (declaration == originalEntry.pair().getDeclarationModel()) {
            if (!result.isExactly(unit.getTupleType(receiverType.getTypeArgumentList(), null, -1)))
                reject(site, "Entry.pair requires its exact checked key and item positions");
            entryPairUses.add((Reference) receiver.type());
        }
        return new MemberCall(scalar(result, site), receiver, bind(declaration), List.of(), loc(site));
    }

    private ObjectType entryOwner(Reference carrier, Type applied) {
        var savedSource = current;
        var savedUnit = unit;
        var savedActuals = typeActuals;
        current = originalEntry.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
        typeActuals = applied.getTypeArguments();
        try {
            var parameters = new ArrayList<Parameter>();
            var state = new ArrayList<State>();
            var initializer = new ArrayList<Statement>();
            var fields = new IdentityHashMap<Declaration, State>();
            var constructor = originalEntry.syntax().getParameterList().getParameters();
            for (int i = 0; i < constructor.size(); i++) {
                var field = originalEntry.fields().get(i);
                var declaration = field.getDeclarationModel();
                var binding = bind(declaration);
                var kind = scalar(declaration.getType(), field);
                var fieldLocation = loc(field.getIdentifier());
                var parameterLocation = loc(constructor.get(i));
                var fieldName = "$field" + binding;
                parameters.add(new Parameter(kind, binding));
                initializer.add(new Statement("store", fieldName, null,
                        new LocalRead(kind, binding, parameterLocation), List.of(), List.of(), parameterLocation));
                var read = new Statement("return", null, kind, new FieldRead(kind, fieldName, fieldLocation),
                        List.of(), List.of(), fieldLocation);
                var getter = new Function(binding, kind, List.of(), List.of(read), fieldLocation);
                var saved = new State(fieldName, kind, false, fieldLocation, getter);
                state.add(saved);
                fields.put(declaration, saved);
            }
            var members = entryPairUses.contains(carrier) ? List.of(entryPairGetter(fields)) : List.<Function>of();
            return new ObjectType(carrier, false, false, null, List.of(), null, state, parameters, initializer,
                    members, StreamAbsence.NONE, loc(originalEntry.syntax()));
        } finally {
            typeActuals = savedActuals;
            current = savedSource;
            unit = savedUnit;
        }
    }

    private Function entryPairGetter(Map<Declaration, State> fields) {
        var pair = originalEntry.pair();
        var body = originalEntry.pairBody();
        var value = tupleValue(body, operand -> {
            var read = (Tree.BaseMemberExpression) ungroup(operand);
            var field = required(fields.get(read.getDeclaration()));
            return new FieldRead(field.type(), field.field(), loc(read));
        });
        return new Function(bind(pair.getDeclarationModel()), FIXED_TUPLE, List.of(),
                List.of(stmt("return", null, FIXED_TUPLE, value, List.of(), List.of(), body)),
                loc(pair.getIdentifier()));
    }

    private static boolean hasTupleOwner(Type type, Unit unit) {
        return type != null && type.resolveAliases().getDeclaration() == unit.getTupleDeclaration();
    }
    static Type optionalTuplePresent(Type type, Unit unit) {
        if (type == null) return null;
        var resolved = type.resolveAliases();
        if (!resolved.isUnion()) return null;
        var cases = resolved.getCaseTypes();
        if (cases.size() != 2) return null;
        var first = cases.getFirst();
        var second = cases.getLast();
        if (hasTupleOwner(first, unit) && second.isSubtypeOf(unit.getNullType())) return first;
        return hasTupleOwner(second, unit) && first.isSubtypeOf(unit.getNullType()) ? second : null;
    }
    private static boolean optionalFixedPair(Type present, Unit unit) {
        var positions = streamPairPositions(present, unit);
        if (positions == null) return false;
        var first = positions.getFirst();
        var second = positions.getLast();
        var integer = unit.getIntegerType();
        return first.isExactly(unit.getStringType()) && second.isExactly(integer)
                || first.isExactly(integer) && second.isExactly(unit.getOptionalType(integer));
    }
    private static boolean fixedTupleTransportType(Type type, Unit unit) {
        return hasTupleOwner(type, unit) || optionalFixedPair(optionalTuplePresent(type, unit), unit);
    }
    private static List<Type> streamPairPositions(Type type, Unit unit) {
        if (!hasTupleOwner(type, unit)) return null;
        var resolved = type.resolveAliases();
        if (unit.isTupleLengthUnbounded(resolved)) return null;
        var positions = unit.getTupleElementTypes(resolved);
        if (positions.size() != 2 || !resolved.isExactly(unit.getTupleType(positions, null, -1))) return null;
        var integer = unit.getIntegerType();
        var optionalInteger = unit.getOptionalType(integer);
        var first = positions.getFirst();
        var last = positions.getLast();
        return (first.isExactly(integer) || first.isExactly(optionalInteger) || first.isExactly(unit.getStringType()))
                && (last.isExactly(integer) || last.isExactly(optionalInteger)) ? positions : null;
    }
    private static boolean pairStreamType(Type type, Unit unit) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        var declaration = resolved.getDeclaration();
        if (declaration != unit.getIterableDeclaration() && declaration != unit.getIteratorDeclaration()) return false;
        var arguments = resolved.getTypeArgumentList();
        return !arguments.isEmpty() && streamPairPositions(arguments.getFirst(), unit) != null;
    }
    private static List<Type> projectablePairPositions(Type type, Unit unit) {
        var positions = streamPairPositions(type, unit);
        return positions != null && positions.getFirst().isExactly(unit.getStringType())
                && positions.getLast().isExactly(unit.getIntegerType()) ? positions : null;
    }
    private Tree.Term pairProjectionReceiver(Tree.InvocationExpression call) {
        if (originalUnzipPairs != null && call.getPrimary() instanceof Tree.BaseMemberExpression target
                && target.getDeclaration() == originalUnzipPairs.declaration() && call.getPositionalArgumentList() != null) {
            var arguments = call.getPositionalArgumentList().getPositionalArguments();
            var types = target.getTarget().getTypeArgumentList();
            if (types.size() == 3 && types.getFirst().isExactly(call.getUnit().getStringType())
                    && types.get(1).isExactly(call.getUnit().getIntegerType())
                    && arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument listed)
                return listed.getExpression();
        }
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member) || member.getDeclaration() != originalMap)
            return null;
        var receiver = member.getPrimary();
        return projectablePairStream(receiver.getTypeModel(), call.getUnit()) ? receiver : null;
    }
    private static boolean projectablePairStream(Type type, Unit unit) {
        if (type == null) return false;
        var source = type.resolveAliases();
        return source.getDeclaration() == unit.getIterableDeclaration()
                && projectablePairPositions(source.getTypeArgumentList().getFirst(), unit) != null;
    }
    private boolean defaultPairMapProducer(Tree.Term term) {
        if (!projectablePairStream(term.getTypeModel(), term.getUnit())) return false;
        if (term instanceof Tree.SequenceEnumeration stream) return isListed(stream);
        if (!(term instanceof Tree.InvocationExpression invocation)
                || !(invocation.getPrimary() instanceof Tree.BaseMemberExpression member)) return false;
        var verified = pairedStreams.get(member.getDeclaration());
        return verified != null && verified.zip() != null && !verified.zip().entries();
    }
    static boolean listedPairElement(Tree.SequenceEnumeration stream, Tree.Term element) {
        var type = stream.getTypeModel();
        return isListed(stream) && pairStreamType(type, stream.getUnit())
                && ungroup(element).getTypeModel().isExactly(type.getTypeArgumentList().getFirst());
    }
    // The checker represents both source spellings using two Tuple cells ending in Empty.
    private static List<Type> sequencePair(Type type, Unit unit) {
        if (!hasTupleOwner(type, unit)) return null;
        var first = type.resolveAliases().getTypeArgumentList();
        var rest = first.get(2).resolveAliases();
        if (!hasTupleOwner(rest, unit)) return null;
        var second = rest.getTypeArgumentList();
        if (!unit.isEmptyType(second.get(2).resolveAliases())) return null;
        var left = pairElement(first.get(1), unit);
        var right = pairElement(second.get(1), unit);
        if (left == null || right == null || !left.isNothing() && !right.isNothing()
                && (left.isExactly(unit.getIntegerType()) != right.isExactly(unit.getIntegerType())
                        || taggedTupleElement(left, unit) != taggedTupleElement(right, unit))) return null;
        return List.of(first.get(1), second.get(1));
    }
    private static Type pairElement(Type position, Unit unit) {
        var resolved = position.resolveAliases();
        if (unit.isEmptyType(resolved)) return unit.getNothingType();
        if (!resolved.getVarianceOverrides().isEmpty()
                || !unit.isSequenceType(resolved) && !unit.isSequentialType(resolved)) return null;
        var element = unit.getSequentialElementType(resolved);
        return boundedIntegerElement(element, unit) || taggedTupleElement(element, unit) ? element : null;
    }
    private static boolean taggedTupleElement(Type element, Unit unit) {
        return element.isUnion() && element.getCaseTypes().size() == 2
                && element.getCaseTypes().stream().anyMatch(part -> part.isExactly(unit.getIntegerType()))
                && element.getCaseTypes().stream().anyMatch(part -> part.isExactly(unit.getStringType()));
    }
    private List<Type> projectedStreamPair(Type type, Unit checking) {
        if (originalIterable == null || !hasTupleOwner(type, checking) || checking.isTupleLengthUnbounded(type)) return null;
        var exact = type.resolveAliases();
        var positions = checking.getTupleElementTypes(exact);
        if (positions.size() != 2 || !exact.isExactly(checking.getTupleType(positions, null, -1))) return null;
        var first = positions.getFirst().resolveAliases();
        var second = positions.getLast().resolveAliases();
        if (first.getDeclaration() != originalIterable || second.getDeclaration() != originalIterable) return null;
        var left = projectedStreamKind(first, checking);
        var right = projectedStreamKind(second, checking);
        if (left == Kind.INTEGER && right == Kind.NULLABLE_STRING) return positions;
        return left == Kind.STRING && right == Kind.INTEGER
                && first.getTypeArgumentList().getLast().isExactly(second.getTypeArgumentList().getLast()) ? positions : null;
    }
    private boolean fixedPairProjection(List<Type> positions, Unit checking) {
        return projectedStreamKind(positions.getFirst(), checking) == Kind.STRING;
    }
    private void checkProjectedPairs(List<CheckedUnit> units, List<Tree.Term> roots, boolean fixedPairs) {
        var checking = originalIterable.getUnit();
        var search = checking.getLanguageModuleDeclaration("findPair");
        var uses = new SequenceViewUses.BoundedStreamUses(type -> {
            var payload = projectedStreamKind(type, checking);
            return payload == Kind.INTEGER || (fixedPairs ? payload == Kind.STRING : payload == Kind.NULLABLE_STRING);
        }, Set.of(originalIterable.getDirectMember("iterator", null, false)),
                originalIterator.getDirectMember("next", null, false), member -> false, Set.of(),
                fixedPairs && pairedStreams.containsKey(search) ? Set.of(search) : Set.of(),
                "A projected stream in a Tuple requires traversal, direct iteration or a direct typed helper");
        var proof = new SequenceViewUses(uses, diagnostics);
        if (fixedPairs) proof.requireExactStreamTransport();
        proof.checkStreamPairs(units, roots, type -> {
            var positions = projectedStreamPair(type, checking);
            return positions != null && fixedPairProjection(positions, checking) == fixedPairs;
        });
    }
    private Kind projectedStreamKind(Type type, Unit checking) {
        if (type == null) return null;
        var exact = type.resolveAliases();
        var declaration = exact.getDeclaration();
        if (declaration != originalIterable && declaration != originalIterator || !exact.getVarianceOverrides().isEmpty())
            return null;
        var arguments = exact.getTypeArgumentList();
        if (declaration == originalIterable) {
            var absence = arguments.getLast();
            if (!absence.isNothing() && !absence.isExactly(checking.getNullType())) return null;
        }
        var payload = arguments.getFirst();
        if (payload.isExactly(checking.getIntegerType())) return Kind.INTEGER;
        if (payload.isExactly(checking.getStringType())) return Kind.STRING;
        return nullableString(payload, checking) ? Kind.NULLABLE_STRING : null;
    }
    private boolean sameProjectedStream(Type source, Type expected) {
        var actual = specializedType(source).resolveAliases();
        var target = specializedType(expected).resolveAliases();
        if (actual.getDeclaration() != originalIterable || target.getDeclaration() != originalIterable) return false;
        var payload = projectedStreamKind(actual, unit);
        return payload != null && payload == projectedStreamKind(target, unit)
                && actual.getTypeArgumentList().getLast().isExactly(target.getTypeArgumentList().getLast());
    }
    private boolean projectedStreamOperand(Tree.Term expression, int index) {
        if (!(ungroup(expression) instanceof Tree.InvocationExpression call)
                || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression map)
                || map.getDeclaration() != originalMap || !entryStreamType(specializedType(map.getPrimary().getTypeModel()))
                || call.getPositionalArgumentList() == null) return false;
        var inputs = call.getPositionalArgumentList().getPositionalArguments();
        return inputs.size() == 1 && inputs.getFirst() instanceof Tree.ListedArgument input
                && ungroup(input.getExpression()) instanceof Tree.QualifiedMemberExpression accessor
                && accessor.getDeclaration() == originalEntry.fields().get(index).getDeclarationModel();
    }
    static int sequencePairIndex(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element element)) return -1;
        var term = ungroup(element.getExpression());
        if (term instanceof Tree.PositiveOp positive) term = ungroup(positive.getTerm());
        if (!(term instanceof Tree.NaturalLiteral literal)) return -1;
        var text = literal.getText();
        var value = naturalValue(text, integerRadix(text));
        if (value.signum() == 0) return 0;
        return value.equals(BigInteger.ONE) ? 1 : -1;
    }
    private record TupleShape(List<Type> positions, Type terminal) {}
    private TupleShape tupleShape(Tree.Term term) {
        return tupleShape(term.getTypeModel(), term);
    }
    private TupleShape tupleShape(Type checked, Node site) {
        var type = specializedType(checked).resolveAliases();
        var positions = unit.getTupleElementTypes(type);
        Type terminal = null;
        if (unit.isTupleLengthUnbounded(type)) {
            terminal = positions.getLast().resolveAliases();
            var declaration = terminal.getDeclaration();
            if (declaration != unit.getSequenceDeclaration() && declaration != unit.getSequentialDeclaration())
                reject(site, "Tuple requires a checked Sequence or Sequential terminal");
            positions = positions.subList(0, positions.size() - 1);
            element(unit.getSequentialElementType(terminal), site);
        }
        if (positions.isEmpty() || !type.isExactly(unit.getTupleType(positions, terminal, -1)))
            reject(site, "Tuple requires a checked nonempty prefix and an Empty, Sequence or Sequential terminal");
        if (sequencePair(type, unit) == null && projectedStreamPair(type, unit) == null && !verifiedSequenceSplitPair(site))
            for (var position : positions) tuplePositionKind(position, site);
        return new TupleShape(positions, terminal);
    }
    private boolean verifiedSequenceSplitPair(Node site) {
        if (sequences == null) return false;
        var split = sequences.split();
        var joined = sequences.joins().split();
        // The pinned generic body carries the same two sequence references after erasure.
        return site == split.sequence() || site == split.empty() || site == split.sequencePair()
                || site == split.sequence().getSpecifierExpression() || site == joined.method() || site == joined.pair();
    }
    private boolean tupleTransport(Type type, Unit checkingUnit) {
        var declaration = type.resolveAliases().getDeclaration();
        return fixedTupleTransportType(type, checkingUnit) || declaration == originalIterable
                || sequences != null && (declaration == sequences.sequence().declaration()
                        || declaration == sequences.sequential().declaration());
    }
    private void checkTupleTransport(Type actual, Type expected, Node site) {
        tupleShape(actual, site);
        tupleShape(expected, site);
        if (!actual.isSubtypeOf(expected)) reject(site, "Tuple transport requires a checked subtype");
        var positions = sequencePair(actual, unit);
        if (positions == null) return;
        var destinations = sequencePair(expected, unit);
        if (destinations == null) reject(site, "Sequence-valued Tuple transport requires a checked pair");
        for (int index = 0; index < positions.size(); index++) {
            var source = pairElement(positions.get(index), unit);
            var destination = pairElement(destinations.get(index), unit);
            if (!source.isNothing() && !sameSequenceElement(source, destination))
                reject(site, "Sequence-valued Tuple transport requires matching positional element types");
        }
    }
    private boolean sameTuplePosition(Type left, Type right) {
        // Inferred locals can normalize the singleton null type to Null.
        left = specializedType(left);
        right = specializedType(right);
        return left.isExactly(right) || !left.isNothing() && !right.isNothing()
                && left.isSubtypeOf(unit.getNullType()) && right.isSubtypeOf(unit.getNullType());
    }
    private Kind tuplePositionKind(Type type, Node site) {
        var kind = scalar(type, site);
        if (kind instanceof UnionValue union && union.cases().equals(Set.of(Kind.INTEGER, Kind.STRING))) return kind;
        if (kind != Kind.INTEGER && kind != Kind.STRING && kind != Kind.NULL && kind != Kind.NULLABLE_STRING
                && !(kind instanceof OptionalValue optional && optional.present() == Kind.INTEGER))
            reject(site, "Fixed Tuple positions require Integer, String or their nullable forms");
        return kind;
    }
    // The checked use proof controls every escape from an exact producer.
    private Expr tupleValue(Tree.Term input) {
        return tupleValue(input, this::expr);
    }
    private Expr tupleValue(Tree.Term input, java.util.function.Function<Tree.Term, Expr> lowerElement) {
        var term = ungroup(input);
        var shape = tupleShape(term);
        if (term instanceof Tree.BaseMemberExpression read && bindingKinds.get(read.getDeclaration()) == FIXED_TUPLE) {
            var declaration = read.getDeclaration();
            if (frames.stream().anyMatch(frame -> frame.outer.contains(declaration)))
                reject(read, "Fixed Tuple locals cannot be captured");
            return new LocalRead(FIXED_TUPLE, bind(declaration), loc(read));
        }
        if (!(term instanceof Tree.Tuple tuple) || tuple.getSequencedArgument() == null)
            throw unsupportedTupleReceiver(term);
        var arguments = tuple.getSequencedArgument().getPositionalArguments();
        boolean spread = finalTupleSpread(arguments);
        boolean pair = sequencePair(term.getTypeModel(), unit) != null || verifiedSequenceSplitPair(term);
        var projectedPositions = projectedStreamPair(specializedType(term.getTypeModel()), unit);
        boolean projected = projectedPositions != null;
        if (pair && spread) reject(term, "Sequence-valued Tuple pairs require two listed expressions");
        if (projected && spread) reject(term, "Projected-stream Tuple pairs require two listed expressions");
        int length = arguments.size() - (spread ? 1 : 0);
        if (length > shape.positions().size() || !spread && (shape.terminal() != null || length != shape.positions().size()))
            throw unsupportedTupleReceiver(term);
        var prefix = new ArrayList<Expr>();
        var nullable = new ArrayList<Expr>();
        for (int index = 0; index < length; index++) {
            if (!(arguments.get(index) instanceof Tree.ListedArgument listed)) throw unsupportedTupleReceiver(term);
            var expression = listed.getExpression();
            var position = shape.positions().get(index);
            if (projected && !sameProjectedStream(expression.getTypeModel(), position))
                reject(expression, "Projected-stream Tuple requires exact checked positions");
            if (projected && tuple != activeUnzipResult) {
                if (fixedPairProjection(projectedPositions, unit))
                    reject(expression, "Fixed-pair projected Tuple construction requires original unzipPairs");
                if (!projectedStreamOperand(expression, index))
                    reject(expression, "Projected-stream Tuple positions require direct original Entry key and item maps");
            }
            if (!projected && !sameTuplePosition(position, expression.getTypeModel())) throw unsupportedTupleReceiver(expression);
            nullable.add(new BooleanLiteral(admitsNull(position), loc(expression)));
            var kind = projected ? references.get(originalIterable) : pair ? SEQUENTIAL : tuplePositionKind(position, expression);
            prefix.add(tupleElement(lowerElement.apply(expression), expression, kind));
        }
        Expr terminal = null;
        if (spread) {
            var expression = ((Tree.SpreadArgument) arguments.getLast()).getExpression();
            var checkedTail = term.getTypeModel();
            for (int index = 0; index < length; index++) checkedTail = tupleRestType(checkedTail);
            if (!checkedTail.isExactly(expression.getTypeModel()))
                reject(expression, "Tuple spread requires an exact checked Sequential tail");
            terminal = tupleTerminal(expression);
        }
        return new TupleExpr(prefix, nullable, terminal, loc(term));
    }
    private Expr tupleElement(Tree.Term term, Kind kind) {
        return tupleElement(expr(term), term, kind);
    }
    private Expr tupleElement(Expr value, Tree.Term term, Kind kind) {
        consume(value, kind, term);
        value = convertResult(value, kind, term);
        return kind == Kind.INTEGER ? boundary(value, Kind.ERASED, term) : new CastExpr(Kind.ERASED, value, loc(term));
    }
    private Type tupleRestType(Type tuple) {
        return tuple.resolveAliases().getTypeArgumentList().get(2);
    }
    private Expr tupleTerminal(Tree.Term expression) {
        var type = expression.getTypeModel();
        if (!hasTupleOwner(type, unit) && sequenceShape(type) == null)
            reject(expression, "Tuple tail requires an admitted Sequential, Sequence, Empty or Tuple");
        var value = expr(expression);
        consume(value, SEQUENTIAL, expression);
        return convertResult(value, SEQUENTIAL, expression);
    }
    private Expr tupleLeading(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        if (sequences == null || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                || call.getPositionalArgumentList().getPositionalArguments().size() != 1
                || !(call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument listed))
            throw unsupportedTupleReceiver(call);
        var type = call.getTypeModel();
        if (sequencePair(type, unit) != null) reject(call, "Sequence-valued Tuple pairs require two listed expressions");
        var head = tupleShape(type, call).positions().getFirst();
        var receiver = member.getPrimary();
        if (!receiver.getTypeModel().isSubtypeOf(tupleRestType(type)))
            reject(call, "withLeading requires a checked Tuple result with the receiver as its tail");
        return new MemberCall(FIXED_TUPLE, tupleTerminal(receiver), SEQUENCE_WITH_LEADING,
                List.of(tupleElement(listed.getExpression(), tuplePositionKind(head, listed)),
                        new BooleanLiteral(admitsNull(head), loc(listed))), loc(call));
    }
    private Rejected unsupportedTupleReceiver(Node site) {
        reject(site, "Tuple requires a listed literal, one final spread, withLeading or a checked immutable value");
        throw new AssertionError();
    }
    private Expr tupleProperty(Tree.QualifiedMemberExpression member) {
        var tuple = unit.getTupleDeclaration();
        var declaration = member.getDeclaration();
        var name = declaration.getName();
        if (tupleReversal && declaration == sequences.reversal().sequenceReverse()) {
            var input = member.getPrimary().getTypeModel();
            var element = unit.getSequentialElementType(input);
            var shape = tupleShape(member.getPrimary());
            if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                    || !boundedIntegerElement(element, unit)
                    || shape.terminal() != null && !boundedJoinShape(sequenceShape(shape.terminal()), unit)
                    || !member.getTypeModel().isExactly(unit.getSequenceType(element)))
                reject(member, "Fixed Tuple reversed requires a direct Integer or nullable Integer Tuple read");
            // The native Tuple forwarder delegates to the original Sequence default.
            return new MemberCall(SEQUENTIAL, expr(member.getPrimary()), memberBinding(sequences.reversal().slot()),
                    List.of(), loc(member));
        }
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || !Set.of("first", "last", "size", "rest", "empty").contains(name)
                || declaration != tuple.getMember(name, null, false))
            reject(member, "Fixed Tuple properties require direct first, last, size, rest or empty reads");
        var receiver = expr(member.getPrimary());
        var type = member.getTypeModel();
        if (name.equals("rest")) {
            if (!type.isExactly(tupleRestType(member.getPrimary().getTypeModel())))
                reject(member, "Tuple rest requires its checked suffix");
            return adapt(new MemberCall(SEQUENTIAL, receiver, tupleRestBinding(), List.of(), loc(member)), type, member);
        }
        if (name.equals("size"))
            return new MemberCall(Kind.INTEGER, receiver, sequenceReadBinding(name), List.of(), loc(member));
        if (name.equals("empty")) return new MemberCall(Kind.BOOLEAN, receiver, STREAM_PERMITS_EMPTY, List.of(), loc(member));
        var raw = new MemberCall(Kind.ERASED, receiver, sequenceReadBinding(name), List.of(), loc(member));
        if (name.equals("first")) {
            if (!sameTuplePosition(type, tupleShape(member.getPrimary()).positions().getFirst()))
                reject(member, "Fixed Tuple first requires its checked head type");
            var kind = sequencePair(member.getPrimary().getTypeModel(), unit) == null
                    ? tuplePositionKind(type, member) : SEQUENTIAL;
            return boundary(raw, kind, member);
        }
        return adapt(raw, type, member);
    }
    private Expr tupleCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var declaration = member.getDeclaration();
        var name = declaration.getName();
        var slice = nativeTupleSlice(sequences, declaration);
        if (slice != null) {
            if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                    || call.getNamedArgumentList() != null || call.getPositionalArgumentList() == null
                    || call.getPositionalArgumentList().getPositionalArguments().size() != slice.arity
                    || !call.getPositionalArgumentList().getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance))
                reject(call, "Fixed Tuple slicing requires a direct call with the checked Integer bounds");
            return tupleSlice(slice, member.getPrimary(), arguments(call), call);
        }
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()
                || !Set.of("iterator", "get", "getFromFirst").contains(name)
                || declaration != unit.getTupleDeclaration().getMember(name, null, false))
            reject(member, "Fixed Tuple requires a direct iterator or indexed read");
        var receiver = expr(member.getPrimary());
        var args = arguments(call);
        if (name.equals("iterator") && args.isEmpty())
            return new MemberCall(references.get(originalIterator), receiver,
                    memberBinding(originalIterable.getDirectMember("iterator", null, false)), List.of(), loc(call));
        if (!name.equals("iterator") && args.size() == 1) {
            consume(args.getFirst(), Kind.INTEGER, call);
            return adapt(new MemberCall(Kind.ERASED, receiver, sequenceReadBinding("getFromFirst"), args, loc(call)), call.getTypeModel(), call);
        }
        reject(call, "Fixed Tuple requires exact iterator or index arity");
        throw new AssertionError();
    }
    private Expr tupleIndex(Tree.IndexExpression index) {
        var slice = tupleBracketSlice(index);
        if (slice != null) {
            var range = (Tree.ElementRange) index.getElementOrRange();
            var bounds = new ArrayList<Expr>();
            if (range.getLowerBound() != null) bounds.add(expr(range.getLowerBound()));
            if (range.getUpperBound() != null) bounds.add(expr(range.getUpperBound()));
            if (range.getLength() != null) bounds.add(expr(range.getLength()));
            return tupleSlice(slice, index.getPrimary(), bounds, index);
        }
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element))
            reject(index, "Fixed Tuple indexes require a single Integer read");
        var key = ((Tree.Element) index.getElementOrRange()).getExpression();
        if (!key.getTypeModel().isExactly(unit.getIntegerType()))
            reject(key, "Fixed Tuple indexes require a single Integer read");
        var shape = key.getTerm();
        if (shape instanceof Tree.PositiveOp || shape instanceof Tree.NegativeOp)
            shape = ((Tree.UnaryOperatorExpression) shape).getTerm();
        var receiver = expr(index.getPrimary());
        var argument = expr(key);
        consume(argument, Kind.INTEGER, key);
        var raw = tupleIndexedRead(receiver, argument, index);
        var pair = sequencePair(index.getPrimary().getTypeModel(), unit);
        if (pair != null) {
            var position = sequencePairIndex(index);
            if (position < 0 || !sameTuplePosition(index.getTypeModel(), pair.get(position)))
                reject(index, "Sequence-valued Tuple pairs require a checked [0] or [1] read");
            return boundary(raw, SEQUENTIAL, index);
        }
        if (!(shape instanceof Tree.NaturalLiteral)) return adapt(raw, index.getTypeModel(), index);
        var position = literalValue(argument);
        var tuple = tupleShape(index.getPrimary());
        var positions = tuple.positions();
        if (position >= positions.size() && tuple.terminal() != null) return adapt(raw, index.getTypeModel(), index);
        var element = position < 0 || position >= positions.size() ? unit.getNullType() : positions.get((int) position);
        if (!sameTuplePosition(index.getTypeModel(), element))
            reject(index, "Fixed Tuple index requires its checked positional type");
        return boundary(raw, tuplePositionKind(element, index), index);
    }
    private MemberCall tupleIndexedRead(Expr receiver, Expr index, Node site) {
        return new MemberCall(Kind.ERASED, receiver, sequenceReadBinding("getFromFirst"), List.of(index), loc(site));
    }
    private static TupleSlice nativeTupleSlice(VerifiedSequences sequences, Declaration member) {
        if (sequences == null) return null;
        if (member == sequences.tupleSpan()) return TupleSlice.INCLUSIVE;
        if (member == sequences.tupleSpanTo()) return TupleSlice.PREFIX;
        if (member == sequences.tupleSpanFrom()) return TupleSlice.SUFFIX;
        if (member == sequences.tupleMeasure()) return TupleSlice.MEASURE;
        return null;
    }
    static TupleSlice tupleBracketSlice(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.ElementRange range)) return null;
        if (range.getLength() != null)
            return range.getLowerBound() != null && range.getUpperBound() == null ? TupleSlice.MEASURE : null;
        if (range.getLowerBound() == null) return range.getUpperBound() == null ? null : TupleSlice.PREFIX;
        return range.getUpperBound() == null ? TupleSlice.SUFFIX : TupleSlice.INCLUSIVE;
    }
    private void demandTupleSlice(TupleSlice slice, Tree.Term receiver) {
        tupleSlices.add(slice);
        if (receiver.getUnit().isTupleLengthUnbounded(receiver.getTypeModel())) {
            if (slice == TupleSlice.MEASURE) openTupleMeasures = true;
            else openTupleSpans = true;
        }
    }
    private Expr tupleSlice(TupleSlice slice, Tree.Term receiver, List<Expr> bounds, Tree.Term site) {
        var type = receiver.getTypeModel();
        var shape = tupleShape(receiver);
        var terminal = shape.terminal();
        var element = unit.getSequentialElementType(type);
        if (sequencePair(type, unit) != null || terminal != null
                && (!boundedIntegerElement(element, unit) || !boundedJoinShape(sequenceShape(terminal), unit)))
            reject(site, "Fixed Tuple slicing requires a closed scalar Tuple or an open Integer or nullable Integer Tuple");
        for (var bound : bounds) consume(bound, Kind.INTEGER, site);
        var result = new MemberCall(SEQUENTIAL, expr(receiver), slice.binding, bounds, loc(site));
        var checked = site.getTypeModel();
        if (checked.isExactly(unit.getSequentialType(element))) return result;
        if (slice == TupleSlice.SUFFIX && site instanceof Tree.IndexExpression) {
            var bound = bounds.getFirst();
            if (bound instanceof IntegerLiteral || bound instanceof UnaryExpr signed && signed.operand() instanceof IntegerLiteral) {
                int length = shape.positions().size();
                long literal = literalValue(bound);
                int offset = (int) Math.clamp(literal, 0L, (long) length);
                if (offset < length && checked.isExactly(unit.getTupleType(shape.positions().subList(offset, length), terminal, -1)))
                    return boundary(result, FIXED_TUPLE, site);
                if (offset == length && terminal == null && checked.isExactly(unit.getEmptyType())) return result;
                if (offset == length && terminal != null) {
                    // At the seam the suffix adopts the terminal's checked absence and element type.
                    var suffix = literal == length ? terminal : unit.getSequentialType(unit.getSequentialElementType(terminal));
                    if (checked.isExactly(suffix)) return result;
                }
            }
        }
        reject(site, "Fixed Tuple slicing requires its checked Sequential or literal suffix result");
        throw new AssertionError();
    }
    private Expr sequenceIndex(Tree.IndexExpression index) {
        var type = index.getPrimary().getTypeModel();
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element))
            reject(index, "Indexed reads require a Sequential, Sequence or Empty receiver and one Integer key");
        var receiver = expr(index.getPrimary());
        if (!(rangeCollections && rangeCase(index.getPrimary())) && sequenceShape(type, receiver) == null)
            reject(index, "Indexed reads require a Sequential, Sequence or Empty receiver and one Integer key");
        var key = ((Tree.Element) index.getElementOrRange()).getExpression();
        if (!key.getTypeModel().isExactly(unit.getIntegerType()))
            reject(key, "Indexed reads require an Integer key");
        var argument = expr(key);
        consume(argument, Kind.INTEGER, key);
        var lookup = sequences.listGet().getDeclarationModel();
        var raw = new MemberCall(memberResult(lookup,index), receiver, memberBinding(lookup), List.of(argument), loc(index));
        return adapt(raw, index.getTypeModel(), index);
    }
    private boolean insideArraySequenceBody() {
        return sequences != null && owner == sequences.arraySequence().declaration() && selectedSequenceBody();
    }
    private boolean insideReverseBody() {
        return sequenceReversal && owner == sequences.reversal().reverse().declaration() && selectedSequenceBody();
    }
    private boolean insideOriginalSequenceBody() {
        return hasCommonNonemptySequence() && owner == sequences.sequence().declaration() && selectedSequenceBody();
    }
    private boolean insideSubsequenceBody() {
        return subsequenceViews && owner == sequences.tails().subsequence().declaration() && selectedSequenceBody();
    }
    private boolean insideSequenceViewBody() {
        return insideSubsequenceBody()
                || hasCommonNonemptySequence() && owner == sequences.sequence().declaration() && selectedSequenceBody();
    }
    private static VerifiedSequences.Slice rangeSlice(Tree.ElementRange range, VerifiedSequences candidate) {
        if (candidate == null) return null;
        if (range.getLength() != null)
            return range.getLowerBound() != null && range.getUpperBound() == null ? candidate.measure() : null;
        if (range.getLowerBound() == null) return range.getUpperBound() == null ? null : candidate.spanTo();
        return range.getUpperBound() == null ? candidate.spanFrom() : candidate.span();
    }
    private Expr sequenceRange(Tree.IndexExpression index, Tree.ElementRange range) {
        if (index.getAssigned()) reject(index, "Sequence ranges require an unassigned read");
        var slice = rangeSlice(range, sequences);
        var type = index.getPrimary().getTypeModel();
        boolean backing = slice != null && insideArraySequenceBody() && slice.copies().stream().anyMatch(copy -> index == copy.backingRange());
        var receiver = privateSequenceOperand(expr(index.getPrimary()), index);
        if (slice == null || !backing && !(rangeCollections && rangeCase(index.getPrimary())) && sequenceShape(type, receiver) == null)
            reject(index, "Slicing requires a Sequential, Sequence or Empty receiver");
        var arguments = new ArrayList<Expr>();
        var second = slice == sequences.measure() ? range.getLength() : range.getUpperBound();
        for (var bound : Arrays.asList(range.getLowerBound(), second)) {
            if (bound == null) continue;
            if (!bound.getTypeModel().isExactly(unit.getIntegerType())) reject(bound, "Slicing requires an Integer bound");
            var argument = expr(bound);
            consume(argument, Kind.INTEGER, bound);
            arguments.add(argument);
        }
        if (backing) {
            var operation = slice == sequences.measure() ? ArrayOperation.MEASURE
                    : slice == sequences.spanFrom() ? ArrayOperation.SPAN_FROM
                    : slice == sequences.spanTo() ? ArrayOperation.SPAN_TO : ArrayOperation.SPAN;
            var method = arrayMethod(slice.array(), operation, index);
            return new MemberCall(ARRAY, receiver, method.binding(), arguments, loc(index));
        }
        var raw = new MemberCall(SEQUENTIAL, sequenceSlotReceiver(slice.root(), receiver, index),
                memberBinding(slice.root()), arguments, loc(index));
        return listType(index.getTypeModel(), sequences) ? raw : adapt(raw, index.getTypeModel(), index);
    }
    private Expr emptySequence(Node node) {
        return new CastExpr(SEQUENTIAL,new SingletonRead(EMPTY_SEQUENCE,loc(node)),loc(node));
    }

    private Expr linkedTuple(Tree.ListedArgument item, Tree.Term tail, Tree.Term site) {
        var location = loc(site);
        var payload = expr(item.getExpression());
        consume(payload, Kind.INTEGER, item);
        var boxed = new RuntimeCall(Kind.ERASED, LanguageRuntime.INTEGER, "instance", List.of(payload), loc(item));
        var rest = tail == null ? linkedEmptySingleton(LanguageRuntime.EMPTY_SINGLETON, site) : linkedEmptyOperand(tail);
        if (!rest.type().equals(LinkedEmptySequence.EMPTY)) reject(site, "Linked Tuple construction requires the canonical empty tail");
        var elementType = new NominalDescriptor(LanguageRuntime.INTEGER, location);
        var restType = new NominalDescriptor(LanguageRuntime.EMPTY, location);
        return new ConstructExpr(LinkedTuple.TUPLE, LanguageRuntime.TUPLE,
                List.of(elementType, elementType, restType, boxed, rest), location);
    }

    private Expr linkedEmptyOrSingleton(Tree.InvocationExpression site) {
        var location = loc(site);
        var argument = arguments(site).getFirst();
        return new RuntimeCall(LinkedEmptyOrSingleton.RESULT, LanguageRuntime.EMPTY_OR_SINGLETON, "emptyOrSingleton",
                List.of(new NominalDescriptor(LanguageRuntime.INTEGER, location), linkedOptionalIntegerBox(argument, site)), location);
    }

    private Expr linkedOptionalIntegerBox(Expr argument, Node site) {
        var location = loc(site);
        var optional = optionalPrimitive(Kind.INTEGER);
        consume(argument, optional, site);
        var boxed = boundary(argument, optional, site);
        if (!sourceLibrary) {
            var box = new Reference(LanguageRuntime.INTEGER);
            var name = "$s" + nextSnapshot++;
            var value = new LocalRead(optional, name, location);
            var present = new RuntimeCall(box, LanguageRuntime.INTEGER, "instance",
                    List.of(boundary(value, Kind.INTEGER, site)), location);
            var absent = new CastExpr(box, new NullLiteral(location), location);
            boxed = region(List.of(stmt("local", name, optional, boxed, List.of(), List.of(), site)),
                    new SelectExpr(box, new PresentExpr(value, location), present, absent, location), site);
        }
        return boxed;
    }

    private Expr indirectCall(Callable signature, Expr callee, List<Expr> arguments, Node site) {
        if (LinkedCallable.binary(signature)) {
            var left = binaryPredicateArgument(arguments.getFirst(), signature.parameters().getFirst().carrier(), site);
            var right = binaryPredicateArgument(arguments.getLast(), signature.parameters().getLast().carrier(), site);
            arguments = List.of(left, right);
        }
        if (!sourceLibrary && LinkedCallable.optionalInput(signature))
            arguments = List.of(linkedOptionalIntegerBox(arguments.getFirst(), site));
        return new IndirectCall(signature.result().carrier(), callee, arguments, loc(site));
    }

    private Expr binaryPredicateArgument(Expr input, Kind expected, Node site) {
        if (expected != Kind.ERASED) consume(input, expected, site);
        else if (input.type() != Kind.ERASED && input.type() != Kind.NULL && input.type() != Kind.CHARACTER
                && !input.type().equals(LinkedString.OPTIONAL_CHARACTER))
            reject(site, "Direct binary predicate arguments require Character, Character? or an erased Anything value");
        return input.type() == Kind.CHARACTER ? boundary(input, LinkedCharacter.BOX, site) : input;
    }

    private boolean linkedPairApplication(Tree.InvocationExpression call) {
        var positional = call.getPositionalArgumentList();
        if (positional == null) return false;
        var args = positional.getPositionalArguments();
        if (args.size() == 3 && args.getLast() instanceof Tree.ListedArgument predicate
                && LinkedCallable.binarySignature(predicate.getExpression().getTypeModel(), unit) != null) return true;
        return args.stream().limit(2).anyMatch(argument ->
                argument instanceof Tree.ListedArgument listed
                    && LinkedPairs.input(listed.getExpression().getTypeModel(), unit)
                    && !LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(listed.getExpression().getTypeModel())));
    }

    private Expr linkedFloatAggregate(Tree.InvocationExpression call, String method) {
        if (!linkedFloatAggregates)
            reject(call, "Float aggregation requires the verified Float aggregate runtime");
        var site = floatUnaryArgument(call, "Linked Float aggregation");
        if (!linkedFloatTupleInput(site)
                && !LinkedFloatAggregates.input(site.getTypeModel(), linkedIterable, linkedNativeFloatAggregates))
            reject(site, LinkedFloatAggregates.admittedInputs(linkedNativeFloatAggregates));
        var stream = linkedNativeFloatAggregates && LinkedFloatIndex.receiver(site.getTypeModel(), unit)
                ? boundary(expr(site), LinkedIterable.FLOAT, site)
                : linkedFloatStream(site, "Linked Float aggregation");
        return new RuntimeCall(Kind.FLOAT, LanguageRuntime.FLOAT, method, List.of(stream), loc(call));
    }

    private Expr linkedFloatExtremum(Tree.InvocationExpression call, String method) {
        return linkedFloatExtremum(call, method, (Tree.StaticMemberOrTypeExpression) call.getPrimary(), false);
    }

    private Expr linkedFloatExtremum(Tree.InvocationExpression call, String method,
            Tree.StaticMemberOrTypeExpression primary, boolean polymorphic) {
        if (!linkedFloatExtrema)
            reject(call, "Float stream extrema require the verified Float stream extrema runtime");
        var site = polymorphic ? linkedUnaryArgument(call, "Linked Float stream extrema value")
                : floatUnaryArgument(call, "Linked Float stream extrema");
        var absence = floatAbsence == null ? FloatExtremaRuntimeProduct.absence(call) : checkedFloatAbsence(primary, call);
        if (absence == null || !linkedFloatTupleInput(site)
                && !FloatExtremaRuntimeProduct.input(site.getTypeModel(), linkedIterable, linkedNativeFloatExtrema)
                && (activeFloatAbsence == null || !LinkedFloatAbsence.openStream(site.getTypeModel(), activeFloatAbsence.absent(), unit)))
            reject(site, "Linked Float stream extrema require exact Float input and Absent=Null or Nothing");
        var stream = linkedNativeFloatExtrema && LinkedFloatIndex.receiver(site.getTypeModel(), unit)
                ? boundary(expr(site), LinkedIterable.FLOAT, site)
                : linkedFloatStream(site, "Linked Float stream extrema");
        if (absence.getDeclaration() instanceof TypeParameter) {
            var descriptor = floatAbsentDescriptor(absence, call);
            var raw = new RuntimeCall(Kind.ERASED, LanguageRuntime.FLOAT, method, List.of(descriptor, stream), loc(call));
            return assertFloatExtremum(raw, descriptor, call);
        }
        return linkedFloatExtremum(method, absence, stream, call);
    }

    private Type checkedFloatAbsence(Tree.StaticMemberOrTypeExpression primary, Tree.InvocationExpression call) {
        var actual = LinkedFloatAbsence.actual(primary);
        if (actual == null) return null;
        var result = call.getTypeModel();
        if (actual.isNothing()) return result.isExactly(unit.getFloatType()) ? actual : null;
        if (actual.isExactly(unit.getNullType()))
            return result.isExactly(unit.getOptionalType(unit.getFloatType())) ? actual : null;
        return activeFloatAbsence != null && actual.getDeclaration() == activeFloatAbsence.absent()
                && LinkedFloatAbsence.openResult(result, activeFloatAbsence.absent(), unit) ? actual : null;
    }

    private Expr floatAbsentDescriptor(Type absence, Tree.Term site) {
        if (absence.isNothing())
            return new RuntimeCall(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "nothing", List.of(), loc(site));
        if (absence.isExactly(unit.getNullType())) return new NominalDescriptor(LanguageRuntime.NULL_CLASS, loc(site));
        if (activeFloatAbsence == null || absence.getDeclaration() != activeFloatAbsence.absent() || !frames.isEmpty())
            reject(site, "Open Float Absent requires its checked enclosing function descriptor");
        return new LocalRead(NominalDescriptor.TYPE, FLOAT_ABSENT_DESCRIPTOR, loc(site));
    }

    private Expr linkedFloatGeneric(Tree.InvocationExpression call, Tree.BaseMemberExpression primary, LinkedFloatAbsence.Generic generic) {
        var absence = checkedFloatAbsence(primary, call);
        if (absence == null || primary.getTarget() == null || primary.getTarget().getDeclaration() != generic.function())
            reject(call, "Float forwarding requires exact checked Null, Nothing or the enclosing Absent");
        var site = floatUnaryArgument(call, "Linked Float generic forwarding");
        var descriptor = floatAbsentDescriptor(absence, call);
        Expr input;
        if (generic.stream()) {
            var stream = LinkedFloatIndex.receiver(site.getTypeModel(), unit)
                    ? boundary(expr(site), LinkedIterable.FLOAT, site) : linkedFloatStream(site, "Linked Float generic forwarding");
            input = boundary(stream, LinkedIterable.FLOAT, site);
        } else {
            var value = expr(site);
            consume(value, REIFIED_FLOAT_BOX, site);
            input = boundary(value, REIFIED_FLOAT_BOX, site);
        }
        var boxed = new DirectCall(REIFIED_FLOAT_BOX, bind(generic.function()), List.of(descriptor, input), loc(call));
        if (absence.isNothing()) return boundary(boxed, Kind.FLOAT, call);
        return absence.isExactly(unit.getNullType()) ? linkedOptionalFloat(boxed, call) : boxed;
    }

    private Expr linkedFloatExtremum(String method, Type absence, Expr stream, Tree.Term call) {
        var descriptor = absence.isNothing()
                ? new RuntimeCall(new Reference(LanguageRuntime.TYPE_DESCRIPTOR), LanguageRuntime.TYPE_DESCRIPTOR, "nothing", List.of(), loc(call))
                : new NominalDescriptor(LanguageRuntime.NULL_CLASS, loc(call));
        var raw = new RuntimeCall(Kind.ERASED, LanguageRuntime.FLOAT, method, List.of(descriptor, stream), loc(call));
        if (!absence.isNothing()) {
            var boxed = new CastExpr(new OptionalValue(Kind.FLOAT, true), raw, loc(call));
            return linkedOptionalFloat(boxed, call);
        }
        if (!linkedNativeFloatExtrema)
            return new RuntimeMemberCall(Kind.FLOAT, new CastExpr(LinkedSingleton.Numeric.FLOAT.box, raw, loc(call)),
                    LinkedSingleton.Numeric.FLOAT.read, List.of(), loc(call));
        return assertFloatExtremum(raw, null, call);
    }

    private Expr assertFloatExtremum(Expr raw, Expr openDescriptor, Tree.Term call) {
        return assertNumericExtremum(raw, openDescriptor, Kind.FLOAT, LinkedSingleton.Numeric.FLOAT.box, "doubleValue", call);
    }

    private Expr assertNumericExtremum(Expr raw, Expr openDescriptor, Kind kind, Reference box, String read, Tree.Term call) {
        var at = loc(call);
        var prelude = new ArrayList<Statement>();
        var value = snapshotArgument(raw, prelude);
        Expr empty = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, new PresentExpr(value, at), at);
        if (openDescriptor != null) {
            var permits = new RuntimeMemberCall(Kind.BOOLEAN, openDescriptor, "containsNull", List.of(), at);
            empty = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, empty,
                    new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, permits, at), at);
        }
        var message = new StringTemplate(List.of(new StringLiteral("Assertion failed", at),
                new LineSeparator(at), new StringLiteral("\tviolated is Absent null", at)), at);
        var error = new ConstructExpr(CaughtFailure.ASSERTION, LanguageRuntime.ASSERTION_ERROR, List.of(message), at);
        var fail = stmt("throw", null, null, error, List.of(), List.of(), call);
        prelude.add(stmt("if", null, null, empty, List.of(fail), List.of(), call));
        if (openDescriptor != null) return region(prelude, new CastExpr(REIFIED_FLOAT_BOX, value, at), call);
        return region(prelude, new RuntimeMemberCall(kind, new CastExpr(box, value, at), read, List.of(), at), call);
    }

    private Expr linkedIntegerAggregate(Tree.StaticMemberOrTypeExpression aggregate, Tree.InvocationExpression call) {
        var site = linkedUnaryArgument(call, "Linked Integer aggregate");
        var input = site.getTypeModel().resolveAliases().getSupertype(unit.getIterableDeclaration());
        if (input == null || !input.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType()))
            reject(site, "Integer aggregation requires an exact Integer stream");
        var stream = expr(site);
        if (!(stream.type() instanceof Reference))
            reject(site, "Integer aggregation requires a linked Iterable receiver");
        var member = aggregate.getDeclaration().getName();
        if (member.equals("sum") || member.equals("product"))
            return new RuntimeCall(Kind.INTEGER, LanguageRuntime.INTEGER, member, List.of(stream), loc(call));
        var absence = LinkedFloatAbsence.actual(aggregate);
        if (absence == null || !absence.isNothing() && !absence.isExactly(unit.getNullType()))
            reject(call, "Linked Integer extrema require exact Null or Nothing absence");
        var descriptor = floatAbsentDescriptor(absence, call);
        var raw = new RuntimeCall(Kind.ERASED, LanguageRuntime.INTEGER, member, List.of(descriptor, stream), loc(call));
        if (absence.isNothing())
            return assertNumericExtremum(raw, null, Kind.INTEGER, new Reference(LanguageRuntime.INTEGER), "longValue", call);
        return linkedOptionalNumeric(new CastExpr(new OptionalValue(Kind.INTEGER, true), raw, loc(call)), Kind.INTEGER, call);
    }

    private Expr linkedFloatIndexed(Tree.InvocationExpression site, Tree.QualifiedMemberExpression receiver, LinkedFloatIndex.Slot slot) {
        if (!linkedFloatIndexed) reject(site, "Float indexing requires the verified indexed collection runtime");
        var index = expr(linkedUnaryArgument(site, "Linked Float index"));
        consume(index, Kind.INTEGER, site);
        var source = slot == LinkedFloatIndex.Slot.LIST_INDEX
                ? boundary(expr(receiver.getPrimary()), LinkedFloatIndex.LIST, receiver)
                : linkedFloatStream(receiver.getPrimary(), "Float indexing");
        var raw = new RuntimeMemberCall(new OptionalValue(Kind.FLOAT, true), source, "getFromFirst", List.of(index), loc(site));
        return linkedOptionalFloat(raw, site);
    }

    private static boolean optionalFloat(Kind type) {
        return type instanceof OptionalValue optional && optional.present() == Kind.FLOAT;
    }

    private Expr linkedOptionalFloat(Expr boxed, Node call) {
        return linkedOptionalNumeric(boxed, Kind.FLOAT, call);
    }

    private Expr linkedOptionalNumeric(Expr boxed, Kind primitive, Node call) {
        if (sourceLibrary) return boxed;
        var prelude = new ArrayList<Statement>();
        var snapshot = snapshotArgument(boxed, prelude);
        var result = optionalPrimitive(primitive);
        var present = boundary(boundary(snapshot, primitive, call), result, call);
        return region(prelude, new SelectExpr(result, new PresentExpr(snapshot, loc(call)), present,
                boundary(new NullLiteral(loc(call)), result, call), loc(call)), call);
    }

    private Tree.Expression floatUnaryArgument(Tree.InvocationExpression call, String operation) {
        if (linkedCompleteFloat && call.getNamedArgumentList() != null) {
            var supplied = CheckedArguments.single(call);
            if (supplied == null) reject(call, operation + " requires one specified input");
            return supplied;
        }
        return linkedUnaryArgument(call, operation);
    }

    private Tree.Expression linkedUnaryArgument(Tree.InvocationExpression call, String operation) {
        var positional = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || positional == null
                || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, operation + " requires one listed input");
        return ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
    }

    private boolean linkedFloatTupleInput(Tree.Term site) {
        return floatStreams != null && ungroup(site) instanceof Tree.Tuple tuple && linkedFloatInputs.contains(tuple);
    }

    private Expr linkedFloatStream(Tree.Term site, String operation) {
        if (linkedFloatTupleInput(site)) {
            var tuple = (Tree.Tuple) ungroup(site);
            return linkedListedFloats(LinkedFloatArray.listed(tuple.getSequencedArgument(), unit), site, true);
        }
        if (LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(site.getTypeModel()))) {
            var empty = linkedEmptyOperand(site);
            if (!LinkedEmptySequence.EMPTY.equals(empty.type()))
                reject(site, operation + " requires the public Empty representation");
            return new CastExpr(LinkedIterable.FLOAT, new CastExpr(Kind.ERASED, empty, loc(site)), loc(site));
        }
        var stream = expr(site);
        if (linkedFloatArray && stream.type().equals(LinkedFloatArray.CARRIER))
            return boundary(stream, LinkedIterable.FLOAT, site);
        if (!LinkedSingleton.Numeric.FLOAT.singleton.equals(stream.type())
                && !linkedIterableTransport(stream.type(), LinkedIterable.FLOAT))
            reject(site, operation + " requires a public Float stream");
        return stream;
    }

    private Expr linkedPairCall(Tree.InvocationExpression call) {
        var positional = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 3
                || positional.getPositionalArguments().stream().anyMatch(argument -> !(argument instanceof Tree.ListedArgument)))
            reject(call, "Linked everyPair requires three listed positional arguments");
        var inputs = positional.getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                .map(Tree.ListedArgument::getExpression).toList();
        var predicate = inputs.getLast();
        var signature = LinkedCallable.binarySignature(predicate.getTypeModel(), unit);
        if (signature == null) reject(predicate, "Linked everyPair requires an admitted fixed binary Boolean predicate");
        var left = linkedPairIterable(inputs.getFirst());
        var right = linkedPairIterable(inputs.get(1));
        var callback = expr(predicate);
        if (!signature.equals(callback.type())) reject(predicate, "Linked everyPair requires a public binary Callable");
        return new RuntimeCall(Kind.BOOLEAN, LanguageRuntime.EVERY_PAIR, "everyPair", List.of(left, right, callback), loc(call));
    }

    private Expr linkedBuilderCall(LinkedStringBuilder.Slot slot, Tree.QualifiedMemberExpression member,
            Tree.InvocationExpression call) {
        var receiver = expr(member.getPrimary());
        consume(receiver, LinkedStringBuilder.CARRIER, member);
        var args = switch (slot) {
            case ITERATOR -> arguments(call);
            case ANY -> {
                var site = linkedUnaryArgument(call, "StringBuilder.containsAny");
                var type = site.getTypeModel();
                if (linkedFormatHelpers && LinkedCharacterSpan.exact(type, unit)) yield List.of(expr(site));
                if (!LinkedStringBuilder.candidates(type, unit))
                    reject(site, "Linked StringBuilder.containsAny requires a public Character iterable or canonical Empty");
                yield List.of(LinkedStringBuilder.exact(type, unit) ? expr(site) : linkedPairIterable(site));
            }
            case APPEND, APPEND_CHARACTER, CONTAINS -> {
                var input = expr(linkedUnaryArgument(call, "StringBuilder." + slot.method));
                if (slot == LinkedStringBuilder.Slot.CONTAINS) input = linkedStringObject(input, call);
                else consume(input, slot == LinkedStringBuilder.Slot.APPEND ? Kind.STRING : Kind.CHARACTER, call);
                yield List.of(input);
            }
            case STRING -> throw new IllegalStateException("StringBuilder.string is a property");
        };
        return new RuntimeMemberCall(slot.result, receiver, slot.method, args, loc(call));
    }

    private Expr linkedPairIterable(Tree.Term site) {
        var type = site.getTypeModel();
        if (LinkedString.exact(type, unit)) return linkedStringBox(expr(site), site);
        if (LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))) return linkedEmptyOperand(site);
        var carrier = LinkedPairs.iterable(type, unit);
        if (carrier == null && LinkedString.SINGLETON.equals(LinkedString.carrier(type, unit))) carrier = LinkedString.SINGLETON;
        if (carrier != null) {
            var input = expr(site);
            if (carrier.equals(input.type())) return input;
        }
        reject(site, "Linked everyPair requires a checked Character iterable or canonical Empty");
        throw new AssertionError();
    }

    private Expr linkedSingleton(Reference carrier, Tree.ListedArgument input, Tree.InvocationExpression site) {
        var payload = expr(input.getExpression());
        var location = loc(site);
        if (LinkedString.SINGLETON.equals(carrier)) {
            consume(payload, Kind.CHARACTER, input);
            var descriptor = new NominalDescriptor(LanguageRuntime.CHARACTER, location);
            return new ConstructExpr(carrier, LanguageRuntime.SINGLETON_CLASS,
                    List.of(descriptor, boundary(payload, LinkedCharacter.BOX, input)), location);
        }
        var transport = LinkedSingleton.numericSingleton(carrier);
        if (transport != null) {
            consume(payload, transport.primitive, input);
            var descriptor = new NominalDescriptor(transport.box.binding(), location);
            var boxed = new RuntimeCall(transport.box, transport.box.binding(), "instance",
                    List.of(payload), location);
            return new ConstructExpr(carrier, LanguageRuntime.SINGLETON_CLASS, List.of(descriptor, boxed), location);
        }
        var integer = new NominalDescriptor(LanguageRuntime.INTEGER, location);
        if (LinkedSingleton.OPTIONAL_OWNER.equals(carrier)) {
            var optional = new RuntimeCall(new Reference(LanguageRuntime.TYPE_DESCRIPTOR), LanguageRuntime.TYPE_DESCRIPTOR,
                    "union", List.of(integer, new NominalDescriptor(LanguageRuntime.NULL_CLASS, location)), location);
            return new ConstructExpr(carrier, LanguageRuntime.SINGLETON_CLASS,
                    List.of(optional, linkedOptionalIntegerBox(payload, input)), location);
        }
        consume(payload, Kind.INTEGER, input);
        var boxed = new RuntimeCall(new Reference(LanguageRuntime.INTEGER), LanguageRuntime.INTEGER, "instance",
                List.of(boundary(payload, Kind.INTEGER, input)), loc(input));
        return new ConstructExpr(carrier, LanguageRuntime.SINGLETON_CLASS, List.of(integer, boxed), location);
    }

    private Expr linkedStringConstructor(Tree.InvocationExpression call) {
        var arguments = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || arguments == null || arguments.getPositionalArguments().size() != 1
                || !(arguments.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Linked String construction requires one listed Character iterable");
        var input = ((Tree.ListedArgument) arguments.getPositionalArguments().getFirst()).getExpression();
        var type = input.getTypeModel();
        var location = loc(call);
        Expr source;
        if (LinkedString.exact(type, unit)) {
            source = linkedStringBox(expr(input), input);
        } else if (LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))) {
            source = linkedEmptyOperand(input);
        } else if (LinkedString.SINGLETON.equals(LinkedString.carrier(type, unit))) {
            source = expr(input);
        } else {
            reject(input, "Linked String construction requires String, canonical Empty or Singleton<Character>");
            throw new AssertionError();
        }
        return linkedStringText(new ConstructExpr(LinkedString.BOX, LanguageRuntime.STRING, List.of(source), location), call);
    }

    private Expr linkedStringBox(Expr text, Node site) {
        consume(text, Kind.STRING, site);
        return new RuntimeCall(LinkedString.BOX, LanguageRuntime.STRING, "instance", List.of(text), loc(site));
    }

    private Expr linkedStringText(Expr box, Node site) {
        return new RuntimeMemberCall(Kind.STRING, box, "toString", List.of(), loc(site));
    }

    private Expr linkedStringPrefix(Tree.QualifiedMemberExpression member, Tree.InvocationExpression call) {
        var arguments = call.getPositionalArgumentList();
        if (arguments == null || arguments.getPositionalArguments().size() != 1
                || !(arguments.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Linked String.startsWith requires one listed List<Anything> argument");
        var input = ((Tree.ListedArgument) arguments.getPositionalArguments().getFirst()).getExpression();
        var type = input.getTypeModel();
        Expr prefix;
        if (LinkedString.exact(type, unit)) {
            prefix = linkedStringBox(expr(input), input);
        } else if (LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))) {
            prefix = linkedEmptyOperand(input);
            if (!prefix.type().equals(LinkedEmptySequence.EMPTY)) reject(input, "Linked prefix requires canonical Empty");
        } else if (LinkedString.SINGLETON.equals(LinkedString.carrier(type, unit))) {
            prefix = expr(input);
            if (!prefix.type().equals(LinkedString.SINGLETON)) reject(input, "Linked prefix requires the public Character Singleton");
        } else {
            reject(input, "Linked String.startsWith requires String, canonical Empty or Singleton<Character> in the checked List<Anything> slot");
            throw new AssertionError();
        }
        var receiver = linkedStringBox(expr(member.getPrimary()), member.getPrimary());
        return new RuntimeMemberCall(Kind.BOOLEAN, receiver, LinkedString.Slot.PREFIX.method, List.of(prefix), loc(call));
    }

    private Expr linkedStringCategoryDefault(String method, Tree.QualifiedMemberExpression member, Tree.InvocationExpression call) {
        var input = linkedUnaryArgument(call, "String." + method);
        if (!LinkedString.exact(input.getTypeModel(), unit))
            reject(input, "Linked String." + method + " requires an exact String operand in the checked {Object*} slot");
        var receiver = expr(member.getPrimary());
        consume(receiver, Kind.STRING, member);
        var characters = linkedStringBox(expr(input), input);
        return new RuntimeCall(Kind.BOOLEAN, LanguageRuntime.STRING, method, List.of(receiver, characters), loc(call));
    }

    private Expr linkedStringObject(Expr input, Node site) {
        if (input.type() == Kind.STRING) return linkedStringBox(input, site);
        if (input.type() == Kind.CHARACTER) return boundary(input, LinkedCharacter.BOX, site);
        if (input.type() == Kind.INTEGER || input.type() == Kind.BOOLEAN) {
            var owner = input.type() == Kind.INTEGER ? LanguageRuntime.INTEGER : NominalRuntimeProduct.BOOLEAN;
            return new RuntimeCall(new Reference(owner), owner, "instance", List.of(input), loc(site));
        }
        if (input.type() instanceof Reference) return input;
        reject(site, "Linked String Object argument requires a supported non-null JVM carrier");
        throw new AssertionError();
    }

    private Expr linkedStringMember(LinkedString.Slot slot, Tree.Term target, List<Expr> arguments, Tree.Term site,
            boolean discard) {
        var receiver = expr(target);
        var string = LinkedString.exact(target.getTypeModel(), unit);
        if (string) receiver = linkedStringBox(receiver, target);
        else if (!receiver.type().equals(slot == LinkedString.Slot.NEXT ? LinkedString.CURSOR : LinkedString.SINGLETON))
            reject(target, "Linked Character collection member requires its public runtime receiver");
        if (slot == LinkedString.Slot.GET || slot == LinkedString.Slot.INDEXED || slot == LinkedString.Slot.PAD)
            consume(arguments.getFirst(), Kind.INTEGER, site);
        if (slot == LinkedString.Slot.PAD && arguments.size() == 2) consume(arguments.getLast(), Kind.CHARACTER, site);
        if (slot == LinkedString.Slot.CONTAINS || slot == LinkedString.Slot.EQUALS)
            arguments = List.of(linkedStringObject(arguments.getFirst(), site));
        var result = switch (slot) {
            case SIZE -> Kind.INTEGER;
            case REST -> string ? LinkedString.BOX : Kind.ERASED;
            case FIRST -> Kind.ERASED;
            case GET, INDEXED -> LinkedString.OPTIONAL_CHARACTER;
            case ITERATOR -> LinkedString.CURSOR;
            case NEXT -> nextResult(Kind.CHARACTER);
            case PAD -> Kind.STRING;
            case CONTAINS, EQUALS -> Kind.BOOLEAN;
            case PREFIX -> throw new IllegalStateException("Prefix arguments must pass the checked List boundary");
        };
        var read = new RuntimeMemberCall(result, receiver, slot.method, arguments, loc(site));
        if (discard) return read;
        return switch (slot) {
            case REST -> string ? linkedStringText(read, site)
                    : new CastExpr(LinkedEmptySequence.EMPTY, new CastExpr(Kind.ERASED, read, loc(site)), loc(site));
            case FIRST -> boundary(read, Kind.CHARACTER, site);
            case GET, INDEXED -> new CastExpr(result, read, loc(site));
            default -> read;
        };
    }

    private Expr linkedSingletonMap(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        if (!linkedSingletonMap)
            reject(call, "Singleton.map requires the eager Singleton.map language runtime");
        if (!LinkedSingleton.integerMap(call, member))
            reject(call, "Linked Singleton.map requires an Integer result");
        var callback = linkedMapCallback(call, member, "Singleton");
        var receiver = expr(member.getPrimary());
        if (!LinkedSingleton.singleton(receiver.type()))
            reject(member.getPrimary(), "Singleton.map requires the public Singleton receiver");
        return new RuntimeMemberCall(LinkedSingleton.OWNER, receiver, member.getDeclaration().getName(),
                List.of(new NominalDescriptor(LanguageRuntime.INTEGER, loc(call)), callback), loc(call));
    }

    private Expr linkedSpanReceiver(Tree.QualifiedMemberExpression member) {
        return new CastExpr(LinkedArraySequenceSlices.SPAN_VIEWS, expr(member.getPrimary()), loc(member));
    }

    private Callable sourceLibraryCallable(Type type) {
        var legacy = LinkedCallable.signature(type, unit, linkedSingletonMap, linkedEveryPair,
                linkedIterable != null && linkedIterable.collectDefault);
        return legacy != null || summaryCalls == null ? legacy : LinkedSummary.callback(type, unit, linkedMapSignature);
    }

    private Expr linkedIterableCollect(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        if (!linkedIterable.collectDefault || !linkedIterable.inheritsCollectOnSelf(member)
                || !linkedIterable.nullableIntegerCollect(call, member))
            reject(call, "Linked Iterable.collect requires the inherited bodies and the checked Integer? result");
        var argument = linkedUnaryArgument(call, "Linked Iterable.collect");
        var signature = sourceLibraryCallable(ungroup(argument).getTypeModel());
        if (signature == null || !argument.getTypeModel().isSubtypeOf(LinkedSingleton.projection(member)))
            reject(argument, "Linked Iterable.collect requires a compatible fixed unary callback");
        var site = loc(call);
        var resultType = new RuntimeCall(new Reference(LanguageRuntime.TYPE_DESCRIPTOR), LanguageRuntime.TYPE_DESCRIPTOR,
                "union", List.of(new NominalDescriptor(LanguageRuntime.INTEGER, site),
                        new NominalDescriptor(LanguageRuntime.NULL_CLASS, site)), site);
        return new RuntimeCall(LinkedSingleton.OPTIONAL_SEQUENTIAL, LanguageRuntime.ITERABLE,
                SelectedSequenceRuntimeProduct.COLLECT_DEFAULT,
                List.of(resultType, linkedIterableOperand(member), boundary(expr(argument), signature, argument)), site);
    }

    private Expr linkedIterableMap(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        var receiver = linkedIterableOperand(member);
        if (!LinkedIterable.integerTransport(receiver.type()) || !linkedIterable.integerMap(call, member))
            reject(call, "Linked Iterable.map requires a projected Integer receiver and Integer result");
        var callback = linkedMapCallback(call, member, "Iterable");
        return new RuntimeMemberCall(LinkedIterable.INTEGER, receiver, linkedIterable.map.getName(),
                List.of(new NominalDescriptor(LanguageRuntime.INTEGER, loc(call)), callback), loc(call));
    }

    private Expr linkedIterableOperand(Tree.StaticMemberOrTypeExpression member) {
        var receiver = member instanceof Tree.QualifiedMemberExpression qualified ? expr(qualified.getPrimary()) : self(member);
        var type = linkedIterable.receiverType(member);
        var carrier = linkedIterable.carrier(type);
        if (carrier == null) carrier = linkedIterable.sourceProducer(type);
        if (carrier == null || !linkedIterableTransport(receiver.type(), carrier))
            reject(member, "Iterable member requires the public Iterable receiver");
        return receiver.type().equals(carrier) ? receiver : new CastExpr(carrier, receiver, loc(member));
    }

    private boolean widensFloatAbsence(Kind source, Kind target) {
        if (!sourceLibrary || !linkedFloatExtrema || !LinkedIterable.FLOAT.equals(target)) return false;
        if (LinkedIterable.FLOAT_NONEMPTY.equals(source)) return true;
        return source instanceof Reference reference && referenceModels.get(reference) instanceof ClassOrInterface model
                && LinkedIterable.FLOAT_NONEMPTY.equals(linkedIterable.sourceProducer(model.getType()));
    }

    private boolean linkedIterableTransport(Kind source, Kind target) {
        boolean stream = LinkedIterable.projected(target);
        boolean floatCursor = linkedIterable.floatSource && LinkedSingleton.Numeric.FLOAT.cursor.equals(target);
        if (!stream && !floatCursor && !publicIntegerCursor(target)) return false;
        if (stream && (source.equals(target) || LinkedIterable.INTEGER.equals(source) && LinkedIterable.OPTIONAL.equals(target)
                || LinkedIterable.FLOAT_NONEMPTY.equals(source) && LinkedIterable.FLOAT.equals(target)))
            return true;
        if (floatStreams != null && LinkedIterable.floatTransport(target)
                && (LinkedSingleton.Numeric.FLOAT.singleton.equals(source) || LinkedEmptySequence.EMPTY.equals(source)
                        && LinkedIterable.FLOAT.equals(target))) return true;
        if (stream && applicationIterable != null && LinkedSingleton.singleton(source))
            return LinkedSingleton.OWNER.equals(source) || LinkedIterable.OPTIONAL.equals(target);
        if (!(source instanceof Reference reference) || !(referenceModels.get(reference) instanceof ClassOrInterface model)) return false;
        if (floatStreams != null && publicFloatStreamKind(target)) {
            var parent = floatStreams.parent(model);
            return target.equals(parent)
                    || LinkedIterable.FLOAT.equals(target) && LinkedIterable.FLOAT_NONEMPTY.equals(parent);
        }
        if (!stream) {
            if (linkedIterator == null) return false;
            var cursor = model.getType().getSupertype(linkedIterator.owner());
            var element = linkedIterator.application(cursor);
            if (element == null) return false;
            if (floatCursor) return element.box().equals(LanguageRuntime.FLOAT);
            return element.box().equals(LanguageRuntime.INTEGER)
                    && (LinkedSingleton.OPTIONAL_CURSOR.equals(target) || element.type().isExactly(unit.getIntegerType()));
        }
        if (applicationIterable != null && !applicationIterable.producer(model)) return false;
        var carrier = linkedIterable.sourceProducer(model.getType());
        return target.equals(carrier) || LinkedIterable.INTEGER.equals(carrier) && LinkedIterable.OPTIONAL.equals(target)
                || LinkedIterable.FLOAT_NONEMPTY.equals(carrier) && LinkedIterable.FLOAT.equals(target);
    }

    private boolean applicationIterableView(Tree.Term site) {
        if (applicationIterable == null) return false;
        var type = site.getTypeModel();
        if (type != null && applicationIterable.producer(type.resolveAliases().getDeclaration())) return true;
        return switch (ungroup(site)) {
            case Tree.BaseMemberExpression member -> LinkedIterable.projected(bindingKinds.get(member.getDeclaration()))
                    || LinkedIterable.projected(applicationIterable.parameter(member.getDeclaration()));
            case Tree.InvocationExpression call when call.getPrimary() instanceof Tree.BaseMemberExpression function ->
                    applicationIterable.result(function.getDeclaration());
            default -> false;
        };
    }

    private boolean applicationIterableMember(Tree.StaticMemberOrTypeExpression member) {
        if (applicationIterable == null || member.getDeclaration() == null) return false;
        var declaration = member.getDeclaration();
        if (!applicationIterable.iterator(declaration)
                && linkedIterable.owner.getMember(declaration.getName(), null, false) != declaration) return false;
        if (member instanceof Tree.QualifiedMemberExpression qualified)
            return !qualified.getStaticMethodReference() && applicationIterableView(qualified.getPrimary());
        if (member instanceof Tree.BaseMemberExpression) {
            var receiver = linkedIterable.receiverType(member);
            return receiver != null && applicationIterable.producer(receiver.getDeclaration());
        }
        return false;
    }

    private boolean applicationIterableIterator(Tree.StaticMemberOrTypeExpression member) {
        return applicationIterableMember(member)
                && (member instanceof Tree.BaseMemberExpression
                        || member instanceof Tree.QualifiedMemberExpression qualified && qualified.getMemberOperator() instanceof Tree.MemberOp)
                && (applicationIterable.iterator(member.getDeclaration()) || member.getDeclaration() == linkedIterable.iterator);
    }

    private void requireApplicationCursor(Declaration declaration, Expr value, Node site) {
        if (applicationIterable != null && applicationIterable.iterator(declaration)
                && value.type() != NonReturning.INSTANCE && !publicIntegerCursor(value.type()))
            reject(site, "Projected Iterable.iterator must return a linked runtime Iterator");
    }

    private Expr linkedMapCallback(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member, String owner) {
        var listed = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || listed == null || listed.getPositionalArguments().size() != 1
                || !(listed.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Linked " + owner + ".map requires one listed callback argument");
        var projection = ((Tree.ListedArgument) listed.getPositionalArguments().getFirst()).getExpression();
        var actual = ungroup(projection).getTypeModel();
        var signature = LinkedCallable.signature(actual, unit, true);
        if (signature == null || !actual.isSubtypeOf(LinkedSingleton.projection(member)))
            reject(projection, "Linked " + owner + ".map requires a compatible fixed Integer(Integer) or Integer(Integer?) callback");
        return boundary(expr(projection), signature, projection);
    }

    private Expr linkedEmptySingleton(String owner, Tree.Term site) {
        var kind = owner.equals(LanguageRuntime.EMPTY_SINGLETON) ? LinkedEmptySequence.EMPTY : LinkedEmptySequence.CURSOR;
        return new RuntimeCall(kind, owner, "get_", List.of(), loc(site));
    }

    private Expr linkedEmptyOperand(Tree.Term source) {
        if (LinkedEmptySequence.literal(source)) return linkedEmptySingleton(LanguageRuntime.EMPTY_SINGLETON, source);
        var value = expr(source);
        if (value.type().equals(SEQUENTIAL) && LinkedEmptySequence.EMPTY.equals(linkedSequenceCarrier(source.getTypeModel())))
            return convertEmptyRepresentation(value, LinkedEmptySequence.EMPTY, source);
        return value;
    }

    private Expr privateSequenceOperand(Expr value, Node site) {
        if (!usesLinkedEmptySlots() || !LinkedEmptySequence.sequence(value.type())) return value;
        if (emptyRepresentationChange(value.type(), SEQUENTIAL))
            return convertEmptyRepresentation(value, SEQUENTIAL, site);
        reject(site, "Operation is outside the projected public List and Sequential slots");
        throw new AssertionError();
    }

    private boolean emptyRepresentationChange(Kind source, Kind target) {
        if (!usesLinkedEmptySlots() || sequences == null || sourceLibrary) return false;
        return source.equals(SEQUENTIAL) && LinkedEmptySequence.sequence(target)
                || target.equals(SEQUENTIAL) && (source.equals(LinkedEmptySequence.EMPTY)
                    || source.equals(LinkedEmptySequence.SEQUENTIAL));
    }

    private Expr convertEmptyRepresentation(Expr value, Kind target, Node site) {
        // At a checked boundary into the projected Nothing view, a private sequence can only be Empty.
        // Evaluate the caller's expression once before using the corresponding canonical instance.
        var empty = target.equals(SEQUENTIAL) ? emptySequence(site)
                : new RuntimeCall(target, LanguageRuntime.EMPTY_SINGLETON, "get_", List.of(), loc(site));
        return region(List.of(stmt("discard", null, null, value, List.of(), List.of(), site)), empty, site);
    }

    private Expr linkedEmptyMember(LinkedEmptySequence.Slot slot, Expr receiver, List<Expr> inputs, Tree.Term site, boolean discard) {
        var numericCursor = LinkedSingleton.numericCursor(receiver.type());
        var numericSingleton = LinkedSingleton.numericSingleton(receiver.type());
        if (slot == LinkedEmptySequence.Slot.NEXT
                ? !publicIntegerCursor(receiver.type()) && numericCursor == null
                : !publicSequence(receiver.type()) && numericSingleton == null)
            reject(site, "Linked sequence calls require the corresponding public receiver");
        var result = discard ? Kind.VOID : switch (slot) {
            case REST -> {
                if (LinkedEmptyOrSingleton.RESULT.equals(receiver.type()) && LinkedEmptyOrSingleton.view(site.getTypeModel()))
                    yield LinkedEmptyOrSingleton.RESULT;
                if (LinkedSingleton.optionalSequence(receiver.type())
                        && LinkedSingleton.OPTIONAL_SEQUENTIAL.equals(linkedTupleType(site.getTypeModel())))
                    yield LinkedSingleton.OPTIONAL_SEQUENTIAL;
                yield linkedSequenceCarrier(site.getTypeModel());
            }
            case ITERATOR -> numericSingleton != null ? numericSingleton.cursor
                    : LinkedSingleton.OPTIONAL_CURSOR.equals(linkedTupleType(site.getTypeModel()))
                        ? LinkedSingleton.OPTIONAL_CURSOR : LinkedEmptySequence.CURSOR;
            case NEXT -> numericCursor != null ? numericCursor.next : scalar(site.getTypeModel(), site);
            default -> scalar(site.getTypeModel(), site);
        };
        if (result == null) reject(site, "Rest requires the exact projected Empty result");
        return switch (slot) {
            case GET, INDEXED, FIRST -> {
                if (slot != LinkedEmptySequence.Slot.FIRST) consume(inputs.getFirst(), Kind.INTEGER, site);
                var read = new RuntimeMemberCall(Kind.ERASED, receiver, slot.method, inputs, loc(site));
                if (discard) yield read;
                if (numericSingleton != null) {
                    var box = new CastExpr(numericSingleton.box, read, loc(site));
                    yield new RuntimeMemberCall(numericSingleton.primitive, box, numericSingleton.read, List.of(), loc(site));
                }
                yield !sourceLibrary && publicIntegerSequence(receiver.type())
                        ? linkedIntegerRead(read, result, site)
                        : boundary(new CastExpr(Kind.ERASED, read, loc(site)), result, site);
            }
            case NEXT -> {
                var next = new RuntimeMemberCall(Kind.ERASED, receiver, slot.method, inputs, loc(site));
                if (!discard && !sourceLibrary && linkedTuple
                        && (LinkedSingleton.OPTIONAL_CURSOR.equals(receiver.type()) || linkedIntegerCursorCall(site)))
                    yield linkedIntegerRead(next, result, site);
                yield discard ? next : boundary(next, result, site);
            }
            case REST -> {
                if (discard || !LinkedTuple.TUPLE.equals(receiver.type()) && !LinkedSingleton.singleton(receiver.type()))
                    yield new RuntimeMemberCall(result, receiver, slot.method, inputs, loc(site));
                var rest = new RuntimeMemberCall(Kind.ERASED, receiver, slot.method, inputs, loc(site));
                // Singleton.getRest returns a Java Sequential<Element> carrier for the source Empty.
                var erased = LinkedSingleton.singleton(receiver.type()) ? new CastExpr(Kind.ERASED, rest, loc(site)) : rest;
                yield new CastExpr(result, erased, loc(site));
            }
            case ITERATOR -> !discard && (LinkedEmptyOrSingleton.RESULT.equals(receiver.type())
                    || LinkedSingleton.OPTIONAL_SEQUENTIAL.equals(receiver.type()))
                    ? new CastExpr(result, new RuntimeMemberCall(Kind.ERASED, receiver, slot.method, inputs, loc(site)), loc(site))
                    : new RuntimeMemberCall(result, receiver, slot.method, inputs, loc(site));
            case SIZE -> new RuntimeMemberCall(result, receiver, slot.method, inputs, loc(site));
        };
    }

    private static boolean linkedIntegerCursorCall(Tree.Term site) {
        return site instanceof Tree.InvocationExpression call && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && LinkedTuple.integerIterator(member.getPrimary().getTypeModel());
    }

    private Expr numericNextBoundary(Expr raw, NextResult target, Node site) {
        var location = loc(site);
        var name = "$s" + nextSnapshot++;
        var saved = new LocalRead(raw.type(), name, location);
        var finished = new FinishedTest(saved, finishedSingleton(site), false, location);
        var item = boundary(boundary(saved, target.element(), site), target, site);
        return region(List.of(stmt("local", name, raw.type(), raw, List.of(), List.of(), site)),
                new SelectExpr(target, finished, new CastExpr(target, saved, location), item, location), site);
    }

    private Expr linkedIntegerRead(Expr value, Kind target, Node site) {
        var box = new Reference(LanguageRuntime.INTEGER);
        var location = loc(site);
        if (target == Kind.INTEGER)
            return new RuntimeMemberCall(target, new CastExpr(box, value, location), "longValue", List.of(), location);
        if (target == Kind.NULL) return boundary(value, target, site);
        var name = "$s" + nextSnapshot++;
        var input = new LocalRead(Kind.ERASED, name, location);
        var unboxed = new RuntimeMemberCall(Kind.INTEGER, new CastExpr(box, input, location), "longValue", List.of(), location);
        boolean optional = target instanceof OptionalValue;
        var test = optional ? new PresentExpr(input, location) : new CaseTest(input, box, false, location);
        var absent = optional ? boundary(new NullLiteral(location), target, site) : boundary(input, target, site);
        return region(List.of(stmt("local", name, Kind.ERASED, value, List.of(), List.of(), site)),
                new SelectExpr(target, test, boundary(unboxed, target, site), absent, location), site);
    }
    private ArrayMethod arrayMethod(Declaration member, Node site) {
        return arrayMethod(member, arrayOperations.get(member), site);
    }
    private static boolean exactArrayReceiver(Tree.QualifiedMemberExpression member, VerifiedArray array) {
        var type = member.getPrimary().getTypeModel();
        if (type == null) return false;
        var resolved = type.resolveAliases();
        return resolved.getDeclaration() == array.declaration() && resolved.getVarianceOverrides().isEmpty();
    }
    private boolean collectMember(Tree.StaticMemberOrTypeExpression member) {
        var declaration = member.getDeclaration();
        return collectRoot != null && declaration != null && declaration.getRefinedDeclaration() == collectRoot
                && declaration.getUnit().getPackage().getModule() == collectRoot.getUnit().getPackage().getModule();
    }
    private Expr collectReceiver(Tree.StaticMemberOrTypeExpression member) {
        if (member.getStaticMethodReference())
            reject(member, "collect requires a bound instance receiver");
        var type = required(memberReceiverType(member)).resolveAliases();
        if (sequences == null || !type.getVarianceOverrides().isEmpty())
            reject(member, "collect requires an exact Array, Iterable, or sequence receiver");
        var result = member instanceof Tree.QualifiedMemberExpression qualified ? receiver(qualified) : self(member);
        var shape = sequenceShape(type, result);
        var declaration = member.getDeclaration();
        Logical logical;
        if (result.type().equals(ARRAY) && declaration == array.collect()
                && member instanceof Tree.QualifiedMemberExpression qualified && exactArrayReceiver(qualified, array)) {
            logical = closed(type, member);
        } else if (shape != null && result.type().equals(SEQUENTIAL) && sequenceSlots.get(declaration) == collectRoot) {
            if (!shape.element().isNothing()) element(shape.element(), member);
            logical = closedSequence(shape, member);
        } else {
            var application = type.getSupertype(originalIterable);
            if (declaration != collectRoot || application == null || !admittedTraversalSource(type, result))
                reject(member, "collect requires an exact Array, Iterable, or sequence receiver");
            streamApplication(application, member);
            logical = closed(application, member);
        }
        if (open(logical)) reject(member, "collect requires a closed element type");
        return result;
    }
    private Type collectResult(Tree.StaticMemberOrTypeExpression member) {
        var arguments = required(member.getTarget()).getTypeArgumentList();
        if (arguments.size() != 1) reject(member, "collect requires one result type");
        var result = arguments.getFirst();
        element(result, member);
        if (open(closed(result, member))) reject(member, "collect requires a closed result type");
        return result;
    }
    private Type appliedCollectCallback(Tree.StaticMemberOrTypeExpression member) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        return member.getTarget().getTypedParameter(method.getFirstParameterList().getParameters().getFirst()).getFullType();
    }
    private boolean exactEmptyCollect(Tree.StaticMemberOrTypeExpression member) {
        return member.getDeclaration() == sequences.collectRefinements().empty().getDeclarationModel();
    }
    private Callable nothingInputSignature(Type type, Node site) {
        var arity = unit.getCallableArgumentTypes(type).size();
        if (!emptyInputCallback(type, arity)) throw new IllegalStateException("Unexpected verified Empty callback");
        return signature(closed(unit.getCallableReturnType(type), site),
                Collections.nCopies(arity, new Logical(Kind.BOTTOM, List.of())), site);
    }
    private Callable emptyCollectValue(Logical result, Callable callback) {
        var parameters = List.of(new Logical(callback, List.of()));
        for (var value : emptyCollectValues)
            if (value.result().equals(result) && value.parameters().equals(parameters)) return value;
        // This retained slot can discard a checked callback whose input is wider
        // than Nothing. Ordinary callables keep their own signatures and checks.
        var value = new Callable("$sig" + signatures.size(), result, parameters);
        signatures.add(value);
        emptyCollectValues.add(value);
        return value;
    }
    private Expr discardedCallbackArgument(Tree.InvocationExpression call, Callable expected) {
        var positional = call.getPositionalArgumentList();
        if (call.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, "Nothing-input callback requires one positional argument");
        var expression = ((Tree.ListedArgument) positional.getPositionalArguments().getFirst()).getExpression();
        var value = discardedCallbackArgumentValue(expression, expected);
        // The checker permits the callback here because its required input
        // is Nothing, so an argument can never reach it during evaluation.
        if (!(value.type() instanceof Callable actual) || actual.parameters().size() != expected.parameters().size()
                || !discardedCallbackResult(actual.result(), expected.result()))
            consume(value, expected, call);
        return boundary(value, expected, call);
    }
    private boolean discardedCallbackResult(Logical actual, Logical expected) {
        if (actual.equals(expected)) return true;
        if (expected.carrier() == Kind.BOOLEAN && actual.carrier() == Kind.BOOLEAN) return true;
        var comparison = unit.getLanguageModuleDeclaration("Comparison");
        return expected.carrier().equals(references.get(comparison)) && actual.carrier() instanceof Reference reference
                && ancestry(referenceModels.get(reference)).contains(comparison);
    }
    private Expr discardedCallbackArgumentValue(Tree.Expression expression, Callable expected) {
        if (!(ungroup(expression) instanceof Tree.FunctionArgument lambda)) return expr(expression);
        var inputs = unit.getCallableArgumentTypes(expression.getTypeModel());
        if (inputs.size() != expected.parameters().size()) return expr(expression);
        var logical = inputs.stream().map(input -> input.isNothing() ? new Logical(Kind.BOTTOM, List.of()) : closed(input, lambda)).toList();
        return lambda(lambda, signature(expected.result(), logical, lambda), true);
    }
    private Expr collectCall(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member) {
        var recv = collectReceiver(member);
        var result = collectResult(member);
        var applied = appliedCollectCallback(member);
        Expr callback;
        if (exactEmptyCollect(member)) {
            callback = discardedCallbackArgument(call, nothingInputSignature(applied, call));
        } else {
            var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
            callback = memberArguments(call, member, method).getFirst();
            consume(callback, scalar(applied, call), call);
        }
        return adapt(collectDispatch(recv, callback, result, call), call.getTypeModel(), call);
    }
    private Expr collectReference(Tree.StaticMemberOrTypeExpression member) {
        var recv = collectReceiver(member);
        var result = collectResult(member);
        if (!(member.getTypeArguments() instanceof Tree.TypeArgumentList)
                || !member.getTarget().getFullType().isExactly(member.getTypeModel()))
            reject(member, "collect method values require an explicit closed result type and exact substituted signature");
        var at = loc(member);
        Callable signature;
        if (exactEmptyCollect(member)) {
            var callback = nothingInputSignature(appliedCollectCallback(member), member);
            signature = emptyCollectValue(closed(unit.getCallableReturnType(member.getTypeModel()), member), callback);
        } else signature = (Callable) scalar(member.getTypeModel(), member);
        var parameter = new Parameter(signature.parameters().getFirst().carrier(), "$callback");
        var capture = new Parameter(recv.type(), "$receiver");
        var call = collectDispatch(new LocalRead(recv.type(), capture.binding(), at),
                new LocalRead(parameter.type(), parameter.binding(), at), result, member);
        var name = "$closure" + nextClosure++;
        closures.add(new Closure(name, signature, List.of(capture),
                new Function("$invoke", signature.result().carrier(), List.of(parameter),
                        List.of(collectReturn(call, member)), at), false, at));
        return new ConstructExpr(signature, name, List.of(recv), at);
    }
    private Callable collectCallback(Node site) {
        if (collectCallback == null) {
            var value = new Logical(new Variable(bind(array.collect()), 0), List.of());
            collectCallback = signature(value, List.of(new Logical(Kind.ERASED, List.of())), site);
        }
        return collectCallback;
    }
    private Expr collectDispatch(Expr receiver, Expr callback, Type result, Node site) {
        var resultNull = new BooleanLiteral(admitsNull(result), loc(site));
        var transported = boundary(callback, collectCallback(site), site, true);
        if (receiver.type().equals(ARRAY)) return lowerArrayCollect(receiver, transported, resultNull, site);
        return new MemberCall(SEQUENTIAL, receiver, bind(collectRoot), List.of(transported, resultNull), loc(site));
    }
    private Expr lowerArrayCollect(Expr receiver, Expr callback, Expr resultNull, Node site) {
        return new DirectCall(SEQUENTIAL, bind(array.collect()), List.of(receiver, callback, resultNull), loc(site));
    }
    private ArrayMethod arrayMethod(Declaration member, ArrayOperation operation, Node site) {
        for (var method : sequenceArrayMethods) if (method.operation() == operation) return method;
        var callback = switch (operation) {
            case FIRST, LAST, GET_FROM_FIRST, SPAN_FROM, SPAN_TO, SPAN, MEASURE -> null;
            case SORT -> sortCallback(site);
            default -> {
                var slot = (org.eclipse.ceylon.model.typechecker.model.Function) originalIterable.getDirectMember(member.getName(),null,false);
                yield (Callable) parameterKind(slot.getFirstParameterList().getParameters().getFirst(),site);
            }
        };
        var method = new ArrayMethod(operation,"$array$" + operation.name(),callback,arrayLocation(arrayMemberSyntax(member)));
        sequenceArrayMethods.add(method);
        return method;
    }
    private Callable sortCallback(Node site) {
        return (Callable) parameterKind(sequences.sort().root().getFirstParameterList().getParameters().getFirst(), site);
    }
    private Expr nativeArrayCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression primary) {
        var method = arrayMethod(primary.getDeclaration(), call);
        var arguments = arguments(call);
        if (method.callback() != null) {
            var callback = boundary(arguments.getFirst(),method.callback(),call,true);
            arguments.set(0,callback);
        }
        var result = method.operation() == ArrayOperation.EACH ? Kind.VOID : scalar(call.getTypeModel(),call);
        return new MemberCall(result, expr(primary.getPrimary()), method.binding(), arguments, loc(call));
    }
    private Declaration root(Declaration d) {
        var parent = required(memberRoots.get(d));
        if (parent == d) return d;
        var result = root(parent); memberRoots.put(d, result); return result;
    }
    private String memberBinding(Declaration d) { return bind(root(d)); }
    private boolean ordinarySourceSlot(Declaration slot) {
        return sourceOwners.contains(slot.getContainer()) && !protocolMember(slot);
    }
    private boolean sourceReferenceCarrier(Kind kind) {
        return kind instanceof Reference ref && sourceOwners.contains(referenceModels.get(ref));
    }
    private Kind memberParameterKind(org.eclipse.ceylon.model.typechecker.model.Function method, int index, Node site) {
        var slot = (org.eclipse.ceylon.model.typechecker.model.Function)root(method);
        return parameterKind(slot.getFirstParameterList().getParameters().get(index), site);
    }
    private Expr self(Node n) {
        if (incomingSuperParameters != null) reject(n, "Superclass arguments cannot access the uninitialized receiver");
        if (owner == null) { reject(n, "Unbound instance member"); throw new AssertionError(); }
        if (!frames.isEmpty()) closed(((org.eclipse.ceylon.model.typechecker.model.ClassOrInterface)owner).getType(), n);
        for (var frame : frames) frame.owner = true;
        return new ThisExpr(required(references.get(owner)), loc(n));
    }
    private Expr receiver(Tree.QualifiedMemberExpression m) {
        if (!(m.getMemberOperator() instanceof Tree.MemberOp) || m.getStaticMethodReference()
                || m.getTypeArguments() instanceof Tree.TypeArgumentList && !(m.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f && genericMember(f))) reject(m, "Only direct instance navigation is executable");
        var value = privateSequenceOperand(expr(m.getPrimary()), m);
        if (value.type().equals(ARRAY) && !array.ownsMember(m.getDeclaration())
                && !(m.getDeclaration() == array.collect() && exactArrayReceiver(m, array))
                && (sequences == null || m.getDeclaration() != sequences.arraySequenceMethod()))
            reject(m, "Array supports empty, size and iterator");
        if (!(value.type() instanceof Reference)) {
            var type=m.getPrimary().getTypeModel();
            if(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p
                    && p.getSatisfiedTypes().size()==1 && numericProtocols.contains(p.getSatisfiedTypes().getFirst().getDeclaration())
                    && m.getDeclaration().getContainer() instanceof ClassOrInterface c && numericProtocols.contains(c)
                    && type.getSupertype(c)!=null) return new CastExpr(references.get(c), value, loc(m));
            reject(m, "Instance receiver must be an admitted source reference");
        }
        return value;
    }

    private Expr characterReceiver(Tree.QualifiedMemberExpression member) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
            reject(member, "Character operations require direct instance navigation");
        var receiver = expr(member.getPrimary());
        consume(receiver, Kind.CHARACTER, member);
        return receiver;
    }

    private boolean characterType(Type type) {
        return linkedCharacter != null && type != null && type.resolveAliases().getDeclaration() == linkedCharacter.character;
    }

    private Expr characterProtocolCall(Tree.QualifiedMemberExpression member, List<Expr> arguments, Tree.Term site) {
        if (sourceLibrary || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
            reject(site, "Character protocol calls require a direct applied receiver in an application");
        var declaration = member.getDeclaration();
        var method = declaration instanceof Value ? SourceLibrarySymbols.getter(declaration.getName()) : declaration.getName();
        var inputs = arguments.stream().map(argument -> argument.type() == Kind.CHARACTER
                ? boundary(argument, LinkedCharacter.BOX, site) : argument).toList();
        var result = scalar(site.getTypeModel(), site);
        var call = new MemberCall(result == Kind.CHARACTER ? Kind.ERASED : result, receiver(member), method, inputs, loc(site));
        return boundary(call, result, site);
    }

    private Expr property(Declaration d, Expr receiver, Node n, Type semanticType) {
        if (d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) return reference(f, receiver, (Tree.Term)n);
        if (!(d instanceof org.eclipse.ceylon.model.typechecker.model.Value)) reject(n, "Unsupported member reference");
        var slot = d == objectString ? (Value)objectString : (Value)root(d);
        checkStreamSlotReceiver(d,receiver,n);
        if (slot == objectString && (!(receiver.type() instanceof Reference ref)
                || !stringReceivers.contains(referenceModels.get(ref))))
            reject(n, "Object.string requires an executable refinement on the receiver");
        var physical = coalesced(slot) ? references.get(originalIterable)
                : scalar((ordinarySourceSlot(slot) ? (Value)d : slot).getType(), n);
        var binding = slot == objectString && receiver.type() instanceof Reference ref
                && LanguageRuntime.standaloneReference(ref.binding()) ? "getString"
                : slot == linkedComparisonReversed ? "getReversed" : bind(slot);
        var linkedSlot = linkedNumericSlot(slot);
        if (linkedSlot != null) receiver = new CastExpr(linkedSlot, receiver, loc(n));
        var raw = new MemberCall(physical, sequenceSlotReceiver(slot, receiver, n),
                linkedRuntimeProperties.getOrDefault(d, binding), List.of(), loc(n));
        if (sequenceLastIndexSlot(slot)) return sequenceIndexResult(raw, scalar(semanticType, n), n);
        if (linkedSlot != null && linkedNumericProtocols.floating() && semanticType.isExactly(unit.getFloatType())
                && linkedNumericProtocols.floatApplication(memberReceiverType(n)))
            return unboxFloatProtocolResult(raw, n);
        return adapt(raw, semanticType, n);
    }
    private Expr sequenceIndexResult(Expr raw, Kind target, Node site) {
        return boundary(target == Kind.NULL ? new CastExpr(Kind.ERASED, raw, loc(site)) : raw, target, site);
    }
    private void checkStreamSlotReceiver(Declaration declaration, Expr receiver, Node site) {
        if(originalIterable==null || !members.contains(declaration)) return;
        var slot=root(declaration);
        if (sequences != null && (slot == sequences.listGet().getDeclarationModel() || sequenceListResultSlot(slot)
                || sequenceQuerySlot(slot) || sequenceLastIndexSlot(slot) || sequenceCallbackSlot(slot))) {
            var type = memberReceiverType(site);
            if (sequenceShape(type, receiver) == null) reject(site, slot.getName() + " requires a Sequential, Sequence or Empty receiver");
            return;
        }
        if (sequences != null && (sequences.tails().isSlot(slot) || slot == sequences.reversal().slot())) {
            if (sequenceShape(memberReceiverType(site), receiver) == null)
                reject(site, slot.getName() + " requires a Sequential, Sequence or Empty receiver");
            return;
        }
        if(slot.getContainer()!=originalIterable) return;
        var type=memberReceiverType(site);
        if (sequenceShape(type, receiver) != null) return;
        if (selectedSequenceBody()) return;
        var application=required(type.getSupertype(originalIterable));
        boolean slice = iterableSliceSlot(slot);
        if (slice && type.getDeclaration() != originalIterable)
            reject(site, "Iterable.take and skip require an exact Iterable or immutable sequence receiver");
        if(nonemptyStream(application) && slot!=originalReduce && slot!=sequenceSlot && slot!=originalMap && !selectionMethod(declaration)
                && !slice && !chainQuerySites.contains(site)
                && slot!=originalIterable.getDirectMember("iterator",null,false)
                && slot!=originalIterable.getDirectMember("first",null,false))
            reject(site,"Iterable defaults on nonempty receivers are unsupported");
        if(slot==originalMap || elementAccess(declaration) || coalesced(declaration) || reduction(declaration) || replacement(declaration)
                || sequenceMethod(declaration) || selectionMethod(declaration) || slice)
            streamApplication(application,site);
    }
    private boolean sequenceLastIndexSlot(Declaration slot) {
        return sequences != null && slot == sequences.lastIndex().root();
    }
    private Expr adapt(Expr raw, Type semanticType, Node n) {
        var target = scalar(semanticType, n);
        if (emptyRepresentationChange(raw.type(), target)) return convertEmptyRepresentation(raw, target, n);
        if (raw.type() instanceof NextResult from && from.runtimeNumeric()
                && target instanceof NextResult next && from.element().equals(next.element())) return raw;
        if ((target.equals(SEQUENTIAL) || target == FIXED_TUPLE) && !raw.type().equals(target)) return boundary(raw,target,n);
        return raw.type() instanceof Callable || raw.type() instanceof Variable || raw.type() == Kind.ERASED || raw.type() instanceof NextResult
                || raw.type().equals(OPEN_STREAM_OPTIONAL) || raw.type() instanceof ReductionValue
                ? boundary(raw, target, n) : raw;
    }
    private void checkCallArgument(Expr argument, Kind expected, boolean emptySelection, Node site) {
        // The checker allows any compatible unary predicate for Empty's
        // Nothing input. The verified refinement never calls it.
        if (!emptySelection || !(argument.type() instanceof Callable predicate)
                || predicate.parameters().size() != 1 || predicate.result().carrier() != Kind.BOOLEAN)
            consume(argument, expected, site);
    }
    // Only called after semantic substitution/ordinary exact consumption proves the
    // boundary. Recursive callable conversion reverses inputs and forwards results.
    private boolean floatListTransport(Kind source, Kind target) {
        if (linkedFloatArray && source.equals(LinkedFloatArray.CARRIER))
            return target.equals(LinkedFloatIndex.LIST) || target.equals(LinkedIterable.FLOAT);
        if (source.equals(LinkedFloatIndex.LIST)) return target.equals(LinkedIterable.FLOAT);
        return source instanceof Reference ref && LinkedFloatIndex.implementation(referenceModels.get(ref))
                && (target.equals(LinkedFloatIndex.LIST) || target.equals(LinkedIterable.FLOAT));
    }

    private Expr boundary(Expr raw, Kind target, Node n) {
        return boundary(raw,target,n,false);
    }
    private Expr boundary(Expr raw,Kind target,Node n,boolean streamRefinement) {
        if (raw.type().equals(target) || keyViews != null && LinkedKeyViews.widens(raw.type(), target)
                || linkedAppliedInterface && LinkedAppliedInterface.widens(raw.type(), target)
                || linkedTypeParameterMaps && LinkedTypeParameterMaps.widens(raw.type(), target)) return raw;
        if (target == OBJECT) {
            consume(raw, target, n);
            return runtimeObject(raw, n);
        }
        if (floatAbsence != null && REIFIED_FLOAT_BOX.equals(target) && optionalFloat(raw.type())) {
            var prelude = new ArrayList<Statement>();
            var value = snapshotArgument(raw, prelude);
            var present = boundary(boundary(value, Kind.FLOAT, n), target, n);
            return region(prelude, new SelectExpr(target, new PresentExpr(value, loc(n)), present,
                    boundary(new NullLiteral(loc(n)), target, n), loc(n)), n);
        }
        if (linkedFloatIndexed && floatListTransport(raw.type(), target)) {
            if (linkedFloatArray && raw.type().equals(LinkedFloatArray.CARRIER)) return new CastExpr(target, raw, loc(n));
            var list = raw.type().equals(LinkedFloatIndex.LIST) ? raw : new CastExpr(LinkedFloatIndex.LIST, raw, loc(n));
            return target.equals(LinkedFloatIndex.LIST) ? list : new RuntimeCall(LinkedIterable.FLOAT,
                    ListPrefixRuntimeProduct.OWNER, "$floatIterable", List.of(list), loc(n));
        }
        if (raw.type() == Kind.FLOAT && target instanceof Reference protocol
                && linkedNumericProtocols.floatProtocolOwner(referenceModels.get(protocol)))
            return runtimeFloatBox(raw, n);
        if (floatStreams != null && LinkedIterable.FLOAT.equals(target) && LinkedEmptySequence.EMPTY.equals(raw.type()))
            return new CastExpr(target, new CastExpr(Kind.ERASED, raw, loc(n)), loc(n));
        if (widensFloatAbsence(raw.type(), target))
            return new CastExpr(target, new CastExpr(Kind.ERASED, raw, loc(n)), loc(n));
        if (linkedIterable != null && linkedIterableTransport(raw.type(), target)) return raw;
        if (emptyRepresentationChange(raw.type(), target)) return convertEmptyRepresentation(raw, target, n);
        if (linkedEmptySequence && widensPublicSequence(raw.type(), target)) return raw;
        if (raw.type() == Kind.CHARACTER || target == Kind.CHARACTER)
            return new CharacterCast(target, raw, loc(n));
        if (target == ThrowableValue.OPTIONAL && raw.type() == Kind.NULL)
            return new CastExpr(target, new CastExpr(Kind.ERASED, raw, loc(n)), loc(n));
        if (target instanceof ThrowableValue && (raw.type() instanceof CaughtFailure || raw.type() instanceof ThrowableValue))
            return new CastExpr(target, raw, loc(n));
        if (runtimeUnionBox(target) == raw.type()) {
            var box = publicNumericBox(raw.type());
            return new CastExpr(target, new RuntimeCall(box, box.binding(), "instance", List.of(raw), loc(n)), loc(n));
        }
        if (runtimeUnionBox(raw.type()) == target) return new NumericCastExpr(target, raw, loc(n));
        if(target instanceof UnionValue || raw.type() instanceof UnionValue
                || target instanceof ReductionValue || raw.type() instanceof ReductionValue
                || target instanceof DefaultedElement || raw.type() instanceof DefaultedElement) {
            if(numeric(target) || numeric(raw.type())) {
                nativeViews.computeIfAbsent(numeric(target)?target:raw.type(),k->Collections.newSetFromMap(new IdentityHashMap<>()));
                return new NumericCastExpr(target,raw,loc(n));
            }
            return new CastExpr(target,raw,loc(n));
        }
        if(raw.type()==Kind.NULL && (target instanceof OptionalValue || target instanceof OptionalReference))
            return new CastExpr(target,new CastExpr(Kind.ERASED,raw,loc(n)),loc(n));
        if(target instanceof NextResult next) {
            if (raw.type() instanceof NextResult from && from.element().equals(next.element())
                    && from.runtimeNumeric() != next.runtimeNumeric())
                return numericNextBoundary(raw, next, n);
            if (next.runtimeNumeric() && next.element().equals(raw.type()))
                return new NumericCastExpr(target, raw, loc(n));
            if(numeric(raw.type())) { nativeViews.computeIfAbsent(raw.type(),k->Collections.newSetFromMap(new IdentityHashMap<>()));return new NumericCastExpr(target,raw,loc(n)); }
            return new CastExpr(target,raw,loc(n));
        }
        if(raw.type() instanceof NextResult from) {
            if (from.runtimeNumeric() && from.element().equals(target))
                return new NumericCastExpr(target, raw, loc(n));
            if(numeric(target)) {
                nativeViews.computeIfAbsent(target,k->Collections.newSetFromMap(new IdentityHashMap<>()));
                return new NumericCastExpr(target,raw,loc(n));
            }
            return new CastExpr(target,raw,loc(n));
        }
        if(target instanceof OptionalValue || raw.type() instanceof OptionalValue) {
            return numeric(raw.type()) || numeric(target) ? new NumericCastExpr(target,raw,loc(n)) : new CastExpr(target,raw,loc(n));
        }
        if(target instanceof OptionalReference || raw.type() instanceof OptionalReference) return new CastExpr(target,raw,loc(n));
        if(raw.type()==Kind.BOOLEAN && (target==Kind.ERASED || target instanceof Variable)) return new CastExpr(target,raw,loc(n));
        if((raw.type()==Kind.ERASED || raw.type() instanceof Variable) && target==Kind.BOOLEAN) return new CastExpr(target,raw,loc(n));
        if (raw.type() instanceof Callable from && target instanceof Callable to) {
            if (LinkedCallable.widens(from, to))
                return new CastExpr(target, raw, loc(n));
            if (LinkedCallable.nativeSignature(from) && LinkedCallable.nativeSignature(to))
                reject(n, "A definite-input callable cannot accept an optional argument");
            if ((from.ranged() || to.ranged()) && !rangedPrefix(from, to))
                reject(n, "Defaulted callable views require an exact checked fixed prefix");
            if (!from.ranged() && from.parameters().size() != to.parameters().size())
                throw new IllegalStateException("Substitution changed arity");
            String name = "$closure" + nextClosure++;
            var parameters = new ArrayList<Parameter>(); var operands = new ArrayList<Expr>();
            operands.add(new LocalRead(from, "$target", loc(n)));
            for (int i = 0; i < to.parameters().size(); i++) {
                var k = to.parameters().get(i).carrier();
                parameters.add(new Parameter(k, "$arg" + i));
                var input=new LocalRead(k,"$arg"+i,loc(n));
                var destination=from.parameters().get(i).carrier();
                // Exact stream refinement has already proved that the open
                // callback input denotes this same nullable element type.
                if (k == Kind.BOTTOM && destination != Kind.BOTTOM)
                    operands.add(boundary(new CastExpr(Kind.ERASED,input,loc(n)),destination,n));
                else if (destination == Kind.BOTTOM || streamRefinement && (k==Kind.NULL || k==Kind.NULLABLE_STRING) && destination==Kind.ERASED)
                    operands.add(new CastExpr(destination,input,loc(n)));
                else operands.add(boundary(input,destination,n));
            }
            var call = indirectCall(from, operands.getFirst(), operands.subList(1, operands.size()), n);
            var result = boundary(call, to.result().carrier(), n);
            closures.add(new Closure(name, to, List.of(new Parameter(from, "$target")),
                    new Function("$invoke", to.result().carrier(), parameters,
                        List.of(stmt(to.result().carrier()==Kind.VOID?"eval":"return", null, null, result, List.of(), List.of(), n)), loc(n)), false, loc(n)));
            return new ConstructExpr(to, name, List.of(raw), loc(n));
        }
        if(numeric(raw.type()) && (target==Kind.ERASED || target instanceof Variable || target instanceof Reference)) {
            nativeViews.computeIfAbsent(raw.type(),k->Collections.newSetFromMap(new IdentityHashMap<>()));
            return new NumericCastExpr(target,raw,loc(n));
        }
        if ((raw.type() == Kind.ERASED || raw.type() instanceof Variable) && numeric(target)) {
            nativeViews.computeIfAbsent(target,k->Collections.newSetFromMap(new IdentityHashMap<>()));
            return new NumericCastExpr(target,raw,loc(n));
        }
        if ((raw.type() == Kind.ERASED || raw.type() instanceof Variable) && (target instanceof Reference || target == Kind.STRING))
            return new CastExpr(target,raw,loc(n));
        if ((raw.type()==Kind.ERASED || raw.type() instanceof Variable)
                && (target==Kind.NULLABLE_STRING || target==Kind.NULL)) return new CastExpr(target,raw,loc(n));
        if (target instanceof Variable || target == Kind.ERASED) {
            // Opaque method variables may carry null; ordinary erasure retains its presence fence.
            if(!(target instanceof Variable) && !(selectedSequenceBody() && raw.type() == Kind.NULL))nonNull(raw, n);
            return new CastExpr(target, raw, loc(n));
        }
        if (raw.type() instanceof Reference && target instanceof Reference) return new CastExpr(target,raw,loc(n));
        if(raw.type() instanceof Reference && numeric(target)) return new NumericCastExpr(target,raw,loc(n));
        consume(raw, target, n);
        return raw;
    }
    private List<Expr> memberArguments(Tree.InvocationExpression call,Tree.StaticMemberOrTypeExpression member,org.eclipse.ceylon.model.typechecker.model.Function method) {
        if(call.getNamedArgumentList()!=null || call.getPositionalArgumentList()==null)reject(call,"Generic members require listed arguments");
        var arguments=call.getPositionalArgumentList().getPositionalArguments();var parameters=method.getFirstParameterList().getParameters();
        if(arguments.size()!=parameters.size())reject(call,"Generic members require exact arity");
        var result=new ArrayList<Expr>();
        for(int i=0;i<arguments.size();i++) {
            if(!(arguments.get(i) instanceof Tree.ListedArgument))reject(arguments.get(i),"Generic members require listed arguments");
            var expression=((Tree.ListedArgument)arguments.get(i)).getExpression();
            var expected=scalar(member.getTarget().getTypedParameter(parameters.get(i)).getFullType(),call);
            if(ungroup(expression) instanceof Tree.FunctionArgument lambda && expected instanceof Callable context) {
                // Construct inline lambdas at their checked result; stored callable
                // values still pass exact logical consumption without variance.
                result.add(lambda(lambda,context,projectionResult(method) || reduction(method) || method.getRefinedDeclaration() == collectRoot));
            } else result.add(expr(expression));
        }
        return result;
    }
    private boolean nullableStreamResult(Kind kind) {
        return kind==Kind.NULL || kind==Kind.NULLABLE_STRING || kind instanceof OptionalReference || kind instanceof OptionalValue
            || kind instanceof UnionValue union && union.nullable();
    }
    private Callable nullableStreamCallback(Callable method, Type checkedResult, List<Type> checkedParameters) {
        if(method.parameters().size()!=1 || !(method.parameters().getFirst().carrier() instanceof Callable callback)
                || !nullableStreamResult(callback.result().carrier())) return null;
        var result=method.result();
        if((result.carrier().equals(references.get(originalIterable)) || result.carrier().equals(SEQUENTIAL)) && result.arguments().size()==1
                && callback.parameters().size()==1 && callback.result().equals(result.arguments().getFirst())) return callback;
        if(callback.parameters().size()!=2 || !callback.parameters().getFirst().equals(result))return null;
        // The retained value exposes only its checked closed signature. A
        // nullable Result supplies Null to both the partial and return union.
        var checkedCallback=checkedParameters.getFirst();
        var input=unit.getCallableArgumentTypes(checkedCallback);
        var output=unit.getCallableReturnType(checkedCallback);
        if(input.size()!=2 || output==null)return null;
        var partial=ModelUtil.union(List.of(output,input.getLast()),unit);
        return input.getFirst().isExactly(partial) && checkedResult.isExactly(partial)?callback:null;
    }
    private List<Expr> arguments(Tree.InvocationExpression c) {
        return arguments(c,null);
    }
    private List<Expr> sequenceNamedBounds(Tree.InvocationExpression call) {
        var args = new ArrayList<Expr>();
        for (var bound : sequences.viewNavigation().namedBounds().get(call)) {
            var value = expr(bound.getSpecifierExpression().getExpression());
            consume(value, Kind.INTEGER, bound);
            args.add(value);
        }
        return args;
    }
    private List<Expr> arguments(Tree.InvocationExpression c,Callable streamCallback) {
        if (c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
            reject(c, "Only required positional arguments are executable");
        var args = new ArrayList<Expr>();
        for (var a : c.getPositionalArgumentList().getPositionalArguments()) {
            if (!(a instanceof Tree.ListedArgument)) reject(a, "Only listed required arguments are executable");
            var expression=((Tree.ListedArgument)a).getExpression();
            args.add(streamCallback!=null && ungroup(expression) instanceof Tree.FunctionArgument lambda
                ? lambda(lambda,streamCallback,true) : expr(expression));
        }
        return args;
    }
    private void consumeArguments(List<Expr> args, List<org.eclipse.ceylon.model.typechecker.model.Parameter> parameters, Tree.InvocationExpression call) {
        // Checked calls may omit defaults or supply a variable number of sequenced
        // arguments. Reject these target shapes even if their declaration has not
        // been visited yet; only required parameters have an exact arity invariant.
        for (var parameter : parameters)
            if (parameter.isDefaulted() || parameter.isSequenced())
                reject(call, "Defaulted and sequenced parameters are unsupported");
        if (args.size() != parameters.size()) throw new IllegalStateException("Invalid checked source arity");
        var primary = (Tree.MemberOrTypeExpression)call.getPrimary();
        var target = required(primary.getTarget());
        for (int i = 0; i < args.size(); i++) {
            var parameter=parameters.get(i);
            var argument=(Tree.ListedArgument)call.getPositionalArgumentList().getPositionalArguments().get(i);
            var declared=parameterType(parameter);
            var applied=target.getTypedParameter(parameter).getFullType();
            exactStreams(argument.getExpression(),declared,argument);
            var input = args.get(i);
            if (!declared.isExactly(applied)) {
                exactStreams(argument.getExpression(), applied, argument, true);
                if (primary instanceof Tree.ExtendedTypeExpression) {
                    var appliedKind = appliedParameter(parameter, applied, argument);
                    consume(input, appliedKind, argument);
                    input = boundary(input, appliedKind, argument);
                }
            }
            var k=parameterKind(parameter,call);
            consume(input,k,call);
            if (parameter.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && members.contains(method) && ordinarySourceSlot(root(method)))
                k = sourceLibrary ? appliedParameter(parameter, applied, argument) : memberParameterKind(method, i, call);
            args.set(i,boundary(input,k,call));
        }
    }
    private Kind stateScalar(Type type, Node n) {
        var kind = scalar(type, n);
        if (LinkedCallable.nativeSignature(kind)) return kind;
        if (kind != Kind.BYTE && kind != Kind.INTEGER && kind != Kind.FLOAT && kind != Kind.BOOLEAN && kind != Kind.STRING
                && kind != Kind.ERASED && !(kind instanceof Reference) && !(kind instanceof NextResult)
                && !(kind instanceof OptionalReference) && !(kind instanceof OptionalValue) && kind!=Kind.NULLABLE_STRING)
            reject(n, "Properties require admitted non-null scalar, source-reference or type-parameter state/results");
        return kind;
    }
    private Kind propertyScalar(Value value,Node site) {
        var floatView = namedFloatView(value, value.getType());
        if (floatView != null) return floatView;
        if (hasEntryOwner(value.getType())) reject(site, "Entry values cannot be object state or properties");
        if (fixedTupleTransportType(value.getType(), unit)) reject(site, "Fixed Tuple values cannot be object state or properties");
        return elementAccess(value) ? scalar(value.getType(),site) : stateScalar(value.getType(),site);
    }
    private boolean stringRefinement(Declaration declaration, Unit declarationUnit) {
        return declaration instanceof Value value && value.isActual() && value.isShared() && !value.isVariable()
                && value.getRefinedDeclaration() == objectString
                && value.getType().isExactly(declarationUnit.getStringType());
    }
    private boolean stringShortcut(Tree.SpecifierStatement spec) {
        return spec.getRefinement() && spec.getRefined() == objectString
                && spec.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && stringRefinement(spec.getDeclaration(), spec.getUnit());
    }
    private void registerString(ClassOrInterface model, Declaration implementation) {
        members.add(implementation);
        memberRoots.put(objectString, objectString);
        memberRoots.put(implementation, objectString);
        stringReceivers.add(model);
    }
    private Function computedGetter(Value value, Tree.SpecifierOrInitializerExpression specifier, Node n, Kind kind) {
        exactStreams(specifier.getExpression(),value.getType(),n);
        var expression = expr(specifier.getExpression());
        consume(expression, kind, n);
        var result=resultCarrier(value,kind,n);
        return new Function(memberBinding(value), result, List.of(),
                List.of(stmt("return", null, result, convertMemberResult(expression,kind,value,n), List.of(), List.of(), specifier.getExpression())),
                loc(n), value.isDefault() ? BodyKind.OVERRIDABLE : BodyKind.IMPLEMENTED, bind(value));
    }
    private TopLevelValue topLevelValue(Tree.AttributeDeclaration attribute) {
        var value = attribute.getDeclarationModel();
        var specifier = attribute.getSpecifierOrInitializerExpression();
        if (value.isVariable() || value.isLate() || value.getSetter() != null || specifier == null)
            reject(attribute, "Top-level values require an immutable declaration with an initializer or expression getter");
        annotations(attribute, Set.of("shared"));
        var kind = scalar(value.getType(), attribute);
        var source = specifier.getExpression();
        exactStreams(source, value.getType(), attribute);
        Expr result;
        loweringTopLevelValue = true;
        try {
            result = expr(source);
        } finally {
            loweringTopLevelValue = false;
        }
        consume(result, kind, source);
        var body = List.of(stmt("return", null, kind, boundary(result, kind, source), List.of(), List.of(), source));
        return new TopLevelValue(value.getName(),
                new Function(bind(value), kind, List.of(), body, loc(attribute)),
                !(specifier instanceof Tree.LazySpecifierExpression));
    }
    private TopLevelValue topLevelBlockGetter(Tree.AttributeGetterDefinition getter) {
        var value = getter.getDeclarationModel();
        if (value.isVariable() || value.isLate() || value.getSetter() != null)
            reject(getter, "Nothing block getters require an immutable top-level declaration");
        if (originalNothing == null || getter != originalNothing.getter())
            annotations(getter, Set.of("shared"));
        var block = getter.getBlock();
        var statements = block.getStatements();
        var terminal = statements.isEmpty() ? null : statements.getLast();
        if (!block.getDefinitelyReturns() || !(terminal instanceof Tree.Throw || literalFalseAssertion(terminal)))
            reject(getter, "Nothing block getters require a terminal throw or literal-false assertion");
        functionResult = NonReturning.INSTANCE;
        return new TopLevelValue(value.getName(),
                new Function(bind(value), functionResult, List.of(), block(block, terminal), loc(getter)), false);
    }
    private boolean literalFalseAssertion(Tree.Statement terminal) {
        if (!(terminal instanceof Tree.Assertion assertion)) return false;
        var conditions = assertion.getConditionList().getConditions();
        return conditions.size() == 1 && conditions.getFirst() instanceof Tree.BooleanCondition condition
                && ungroup(condition.getExpression()) instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == unit.getFalseValueDeclaration();
    }
    private Function blockGetter(Tree.AttributeGetterDefinition getter) {
        var value=getter.getDeclarationModel();
        annotations(getter, formalOwner || concreteNongenericSourceClass(owner) ? Set.of("shared", "default", "actual") : Set.of("shared", "actual"));
        boolean listProperty = linkedFloatIndexed && List.of("size", "lastIndex").contains(value.getName())
                && LanguageRuntime.LIST.equals(LinkedFloatIndex.refinementOwner(value));
        if(!(elementAccess(value) || coalesced(value) || listProperty) || !value.isShared() || value.isVariable())
            reject(getter,"Block getters require a read-only exact Iterable element refinement");
        functionResult=scalar(value.getType(),getter);
        return new Function(memberBinding(value),resultCarrier(value,functionResult,getter),List.of(),block(getter.getBlock()),
            loc(getter),value.isDefault()?BodyKind.OVERRIDABLE:BodyKind.IMPLEMENTED,bind(value));
    }
    private boolean referenceResultRefinement(Type actual, Type inherited, Declaration slot, Node site) {
        if (!ordinarySourceSlot(slot) || !actual.isSubtypeOf(inherited) || actual.isNothing()) return false;
        var from = scalar(actual, site);
        var to = scalar(inherited, site);
        return sourceReferenceCarrier(from) && sourceReferenceCarrier(to)
                && ancestry(referenceModels.get((Reference)from)).contains(referenceModels.get((Reference)to));
    }
    private void signatureCompatible(Declaration implementation, Node n) {
        var container = (org.eclipse.ceylon.model.typechecker.model.ClassOrInterface)implementation.getContainer();
        if (!implementation.isActual()) return;
        if (collectRoot != null && implementation.getRefinedDeclaration() == collectRoot)
            reject(n, "Source-defined Iterable.collect refinements are unsupported");
        if (inheritedChain != null && implementation.getRefinedDeclaration() == inheritedChain.root())
            reject(n, "Source-defined Iterable.chain refinements are unsupported");
        if (inheritedPaired != null && implementation.getRefinedDeclaration() == inheritedPaired.root())
            reject(n, "Source-defined Iterable.paired refinements are unsupported");
        if (inheritedIndexed != null && implementation.getRefinedDeclaration() == inheritedIndexed.root())
            reject(n, "Source-defined Iterable.indexed refinements are unsupported");
        if (iterableSliceSlot(implementation.getRefinedDeclaration()))
            reject(n, "Source-defined Iterable.take and skip refinements are unsupported");
        if (floatStreams != null && floatStreams.result(implementation) != null) return;
        if (equalityRefinement(implementation)) return;
        if (linkedFloatIndexed && LinkedFloatIndex.refinementOwner(implementation) != null) return;
        for (var inherited : container.getInheritedMembers(implementation.getName())) {
            if (inherited == objectString && stringRefinement(implementation, unit)
                    && memberRoots.get(implementation) == objectString) continue;
            if (inherited == objectString || !members.contains(inherited))
                reject(n, "Refinement of inherited runtime members is unsupported");
            var implementationReference = container.getType().getTypedReference(implementation, implementation instanceof org.eclipse.ceylon.model.typechecker.model.Function f ? f.getTypeParameters().stream().map(p->p.getType()).toList():List.of());
            var inheritedReference = container.getType().getTypedReference(inherited, implementation instanceof org.eclipse.ceylon.model.typechecker.model.Function a && inherited instanceof org.eclipse.ceylon.model.typechecker.model.Function b && a.getTypeParameters().size()==b.getTypeParameters().size() ? a.getTypeParameters().stream().map(p->p.getType()).toList():List.of());
            var actualResult = implementationReference.getType();
            var inheritedResult = inheritedReference.getType();
            boolean same = false;
            if (implementation instanceof org.eclipse.ceylon.model.typechecker.model.Function a
                    && inherited instanceof org.eclipse.ceylon.model.typechecker.model.Function b) {
                same = a.isDeclaredVoid() == b.isDeclaredVoid()
                        && (a.isDeclaredVoid() || actualResult.isExactly(inheritedResult)
                            || referenceResultRefinement(actualResult, inheritedResult, root(inherited), n));
                if (!same && sequenceMethod(a) && sequenceMethod(b)) {
                    var from = sequenceShape(implementationReference.getType());
                    var to = sequenceShape(inheritedReference.getType());
                    same = from != null && to != null && from.absence() == to.absence()
                            && sameSequenceElement(from.element(),to.element());
                }
                if (a.getParameterLists().size() != 1 || b.getParameterLists().size() != 1) reject(n, "Refinement requires one parameter list");
                var ap = a.getFirstParameterList().getParameters(); var bp = b.getFirstParameterList().getParameters();
                same &= ap.size() == bp.size();
                for (int i = 0; same && i < ap.size(); i++) {
                    same &= implementationReference.getTypedParameter(ap.get(i)).getFullType()
                            .isExactly(inheritedReference.getTypedParameter(bp.get(i)).getFullType());
                    if (same && !protocolMember(inherited) && !streamMember(inherited)
                            && (!genericMember(b) || ordinaryGenericOwnerMember(b))) {
                        var actual = scalar(ap.get(i).getType(), n);
                        var parent = scalar(bp.get(i).getType(), n);
                        if (!actual.equals(parent) && !(ordinarySourceSlot(root(b))
                                && parent == Kind.ERASED && (sourceReferenceCarrier(actual)
                                        || sourceLibrary && actual == Kind.STRING)))
                            reject(n, "Parameter-carrier refinements require unsupported bridge adaptation");
                    }
                }
            } else if (implementation instanceof org.eclipse.ceylon.model.typechecker.model.Value a
                    && inherited instanceof org.eclipse.ceylon.model.typechecker.model.Value b) {
                same = actualResult.isExactly(inheritedResult) || !a.isVariable() && !b.isVariable()
                        && referenceResultRefinement(actualResult, inheritedResult, root(inherited), n);
            }
            if (!same) reject(n, "Refinement requires exact applied inputs and an admitted applied result");
        }
    }
    private ObjectType enumerationType(Tree.ClassDefinition syntax) {
        annotations(syntax, Set.of("abstract", "shared"));
        var model = syntax.getDeclarationModel();
        var cases = syntax.getCaseTypes();
        if (!model.isAbstract() || syntax.getParameterList() == null
                || syntax.getTypeParameterList() != null || syntax.getTypeConstraintList() != null
                || syntax.getExtendedType() != null || model.getExtendedType().getDeclaration() != unit.getBasicDeclaration()
                || syntax.getSatisfiedTypes() != null || syntax.getClassBody().getImportList() != null
                || syntax.getClassBody().getStatements().size() > 1 || !cases.getTypes().isEmpty()
                || cases.getBaseMemberExpressions().isEmpty())
            reject(syntax, "Enumerated bases require an empty abstract class or bounded String-state/formal-property shape with only singleton cases");
        var checkedCases = required(model.getCaseTypes());
        if (checkedCases.size() != cases.getBaseMemberExpressions().size())
            reject(cases, "Enumerated bases require one checked type per singleton case");
        for (var candidate : cases.getBaseMemberExpressions()) {
            var object = singletons.get(candidate.getDeclaration());
            if (object == null || object.getAnonymousClass().getExtendedType().getDeclaration() != model
                    || checkedCases.stream().noneMatch(t -> t.getDeclaration() == object.getAnonymousClass()))
                reject(candidate, "Each enumerated case must be a top-level singleton directly extending its base");
        }
        var state = new ArrayList<State>();
        var parameters = new ArrayList<Parameter>();
        var initializer = new ArrayList<Statement>();
        var ps = syntax.getParameterList().getParameters();
        if (ps.size() > 1) reject(syntax, "Enumerated bases support only one required actual String string parameter");
        for (var p : ps) {
            if (!(p instanceof Tree.ValueParameterDeclaration)) reject(p, "Enumerated base parameter must be an inline actual String string");
            var td = ((Tree.ValueParameterDeclaration)p).getTypedDeclaration();
            annotations(td, Set.of("shared", "actual"));
            var pm = p.getParameterModel();
            if (pm.isDefaulted() || pm.isSequenced() || !stringRefinement(pm.getModel(), unit))
                reject(p, "Enumerated base parameter must be a required immutable actual String string");
            var field = stored(pm.getModel(), Kind.STRING, false, p); state.add(field);
            var parameter = new Parameter(Kind.STRING, bind(pm.getModel())); parameters.add(parameter);
            initializer.add(stmt("store", field.field(), null, new LocalRead(Kind.STRING, parameter.binding(), loc(p)), List.of(), List.of(), p));
        }
        var methods = new ArrayList<Function>();
        if (ps.isEmpty() && stringReceivers.contains(model))
            methods.add(new Function(bind(objectString), Kind.STRING, List.of(), List.of(), loc(syntax), BodyKind.ABSTRACT, bind(objectString)));
        for (var item : syntax.getClassBody().getStatements()) {
            if (!(item instanceof Tree.AttributeDeclaration)) reject(item, "Enumerated bases require an empty abstract class or one exact-base formal property");
            var attribute = (Tree.AttributeDeclaration)item;
            annotations(attribute, Set.of("shared", "formal"));
            var value = attribute.getDeclarationModel();
            if (!value.isFormal() || !value.isShared() || value.isVariable() || value.isActual()
                    || !value.getType().isExactly(model.getType()) || attribute.getSpecifierOrInitializerExpression() != null)
                reject(item, "Enumerated base property must be one immutable shared formal exact-base value");
            methods.add(new Function(memberBinding(value), references.get(model), List.of(), List.of(), loc(item), BodyKind.ABSTRACT, bind(value)));
        }
        return new ObjectType(required(references.get(model)), false, true, null, List.of(), null, state, parameters,
                initializer, methods, StreamAbsence.NONE, loc(syntax));
    }
    private boolean ordinarySourceClass(Declaration declaration) {
        return declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && sourceOwners.contains(klass) && !klass.isAnonymous() && !enumerations.containsKey(klass);
    }
    private boolean concreteNongenericSourceClass(Declaration declaration) {
        return declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && ordinarySourceClass(klass) && !klass.isAbstract() && klass.getTypeParameters().isEmpty();
    }
    private boolean abstractSourceClass(Declaration declaration) {
        return declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && ordinarySourceClass(klass) && klass.isAbstract();
    }
    private Reference ordinarySuperclass(Tree.ClassDefinition syntax) {
        var extended = syntax.getExtendedType();
        var base = syntax.getDeclarationModel().getExtendedType().getDeclaration();
        var invocation = extended.getInvocationExpression();
        if (!concreteNongenericSourceClass(owner) || !ordinarySourceClass(base)
                || invocation == null || !(invocation.getPrimary() instanceof Tree.ExtendedTypeExpression primary)
                || primary.getDeclaration() != base
                || ((org.eclipse.ceylon.model.typechecker.model.Class)base).getParameterList() == null)
            reject(extended, "Inheritance requires a nongeneric concrete source child and an ordinary source parent with a positional initializer");
        var applied = required(((Tree.ExtendedTypeExpression)invocation.getPrimary()).getTarget()).getType();
        if (applied.involvesTypeParameters()) reject(extended, "Superclass applications require closed type arguments");
        validateApplication(applied, extended);
        return required(references.get(base));
    }
    private SuperInvocation superInvocation(Reference superclass, Tree.InvocationExpression invocation,
            Set<Declaration> incoming) {
        var base = (org.eclipse.ceylon.model.typechecker.model.Class)referenceModels.get(superclass);
        incomingSuperParameters = incoming;
        try {
            var args = arguments(invocation);
            consumeArguments(args, base.getParameterList().getParameters(), invocation);
            return new SuperInvocation(args, List.of(), loc(invocation));
        } finally { incomingSuperParameters = null; }
    }
    private Reference singletonSuperclass(Tree.ObjectDefinition syntax) {
        var model = syntax.getAnonymousClass();
        var extended = syntax.getExtendedType();
        var invocation = extended == null ? null : extended.getInvocationExpression();
        var base = model.getExtendedType().getDeclaration();
        if (syntax.getSatisfiedTypes() != null || invocation == null || invocation.getNamedArgumentList() != null
                || invocation.getPositionalArgumentList() == null
                || !enumerations.containsKey(base) || base.getCaseTypes() == null
                || base.getCaseTypes().stream().noneMatch(t -> t.getDeclaration() == model))
            reject(syntax, "Singletons must directly extend their enumerated base with literal/empty arguments and no interfaces");
        var parameters = enumerations.get(base).getParameterList().getParameters();
        var arguments = invocation.getPositionalArgumentList().getPositionalArguments();
        if (arguments.size() != parameters.size() || arguments.size() > 1
                || !arguments.isEmpty() && (!(arguments.getFirst() instanceof Tree.ListedArgument argument)
                    || !(argument.getExpression().getTerm() instanceof Tree.StringLiteral)))
            reject(syntax, "Singleton super arguments require the enumerated base's one plain String literal or empty arguments");
        return required(references.get(base));
    }
    private boolean enumerationRefinement(Declaration d) {
        return d instanceof Value value && value.isActual() && value.isShared() && !value.isVariable()
                && enumerationFormals.contains(value.getRefinedDeclaration())
                && value.getType().isExactly(((Value)value.getRefinedDeclaration()).getType());
    }
    private ObjectType objectType(Tree.Declaration syntax) {
        var singleton = syntax instanceof Tree.ObjectDefinition object ? object : null;
        owner = singleton == null ? required(syntax.getDeclarationModel()) : required(singleton.getAnonymousClass());
        formalOwner = syntax instanceof Tree.InterfaceDefinition;
        try {
            if (enumerations.containsKey(owner)) return enumerationType(enumerations.get(owner));
            boolean abstractClass = abstractSourceClass(owner);
            if (trustedProperties == null)
                annotations(syntax, abstractClass ? Set.of("shared", "abstract") : Set.of("shared"));
            var model = (ClassOrInterface)owner;
            boolean ordinaryObject = singleton != null && singleton.getExtendedType() == null;
            boolean enumeratedCase = singleton != null && !ordinaryObject;
            if (ordinaryObject && (!sourceOwners.contains(owner) || singleton.getSatisfiedTypes() != null
                    || model.getExtendedType().getDeclaration() != unit.getBasicDeclaration()))
                reject(singleton, "Ordinary objects require an implicit Basic superclass and no interfaces");
            Reference superclass = null;
            if (enumeratedCase) superclass = singletonSuperclass(singleton);
            else if (syntax instanceof Tree.ClassDefinition klass && klass.getExtendedType() != null
                    && !(sourceLibrary && linkedFloatIndexed && LinkedFloatIndex.explicitObject(klass)))
                superclass = ordinarySuperclass(klass);
            validateTypeParameters(model, syntax);
            var stream=originalIterable==null?null:model.getType().getSupertype(originalIterable);
            boolean publicFloatStream = floatStreams != null && LinkedIterable.floatTransport(floatStreams.parent(model));
            var streamAbsence=model==originalIterable?StreamAbsence.OPEN
                    :!formalOwner && !publicFloatStream && nonemptyStream(stream)?StreamAbsence.NONEMPTY:StreamAbsence.NONE;
            if(!formalOwner && originalIterator!=null) {
                var cursor=model.getType().getSupertype(originalIterator);
                if(cursor!=null && stream!=null && !cursor.getTypeArgumentList().getFirst().isExactly(stream.getTypeArgumentList().getFirst()))
                    reject(syntax,"Classes satisfying both stream protocols require exactly matching element arguments");
            }
            if (formalOwner && model.getSatisfiedTypes().size() > 1 && !numericProtocols.contains(model))
                reject(syntax, "Executable interfaces require at most one source-interface parent");
            var interfaces = new ArrayList<Reference>();
            var seen = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            if (superclass != null) seen.addAll(ancestry(referenceModels.get(superclass)));
            for (var satisfied : streamProtocol(model)?List.<Type>of():model.getSatisfiedTypes()) {
                var type = satisfied.resolveAliases();
                if (sourceLibrary && linkedFloatIndexed && LinkedFloatIndex.implementation(model)
                        && LinkedFloatIndex.list(type, unit)) {
                    interfaces.add(LinkedFloatIndex.LIST);
                    interfaces.add(LinkedIterable.FLOAT);
                    continue;
                }
                if (floatStreams != null && floatStreams.projectedParent(model, type, linkedIterable)) {
                    interfaces.add(floatStreams.parent(model));
                    continue;
                }
                if (applicationIterable != null && applicationIterable.producer(model) && type.getDeclaration() == linkedIterable.owner) {
                    if (!applicationIterable.iterator(model.getDirectMember(linkedIterable.iterator.getName(), null, false)))
                        reject(syntax, "Projected Iterable producers must implement the checked iterator formal");
                    interfaces.add(linkedIterable.carrier(type));
                    continue;
                }
                if (pairStreamType(type, unit)) reject(syntax, "Fixed-pair producers require a listed stream");
                if (entryStreamType(type)) reject(syntax, "Entry producers require a listed stream");
                var ref = references.get(type.getDeclaration());
                if (ref == null || !(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Interface)
                        ) reject(syntax, "Satisfaction requires admitted source interfaces");
                validateApplication(type, syntax);
                if (selfProtocols.contains(type.getDeclaration())
                        && (formalOwner ? !numericProtocols.contains(model) : !selfArgument(type).isExactly(model.getType())))
                    reject(syntax, "Protocol satisfaction requires direct self-application");
                for (var ancestor : ancestry(type.getDeclaration()))
                    if (!seen.add(ancestor) && !(ancestor instanceof ClassOrInterface c && selfProtocols.contains(c)
                            && model.getType().getSupertype(c)!=null && type.getSupertype(c).isExactly(model.getType().getSupertype(c)))) reject(syntax, "Repeated source-interface ancestors are unsupported");
                interfaces.add(ref);
            }
            var integral=arithmeticOwners.get("Integral");
            if(!formalOwner && integral!=null && model.getType().getSupertype(integral)!=null && !stringReceivers.contains(model))
                reject(syntax,"Executable source Integral witnesses require an executable Object.string refinement");
            Tree.Body body;
            var state = new ArrayList<State>();
            var parameters = new ArrayList<Parameter>();
            var initializer = new ArrayList<Statement>();
            SuperInvocation superInvocation = null;
            if (singleton != null) {
                body = singleton.getClassBody();
                if (enumeratedCase)
                    superInvocation = superInvocation(superclass, singleton.getExtendedType().getInvocationExpression(), Set.of());
            } else if (syntax instanceof Tree.ClassDefinition klass) {
                var cm = klass.getDeclarationModel();
                if (cm.isAbstract() && !abstractClass || klass.getCaseTypes() != null
                        || klass.getTypeConstraintList() != null || klass.getParameterList() == null)
                    reject(klass, "Source classes require one positional initializer");
                body = klass.getClassBody();
                var incoming = superclass == null ? Set.<Declaration>of()
                        : Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
                for (var p : klass.getParameterList().getParameters()) {
                    if (!(p instanceof Tree.ValueParameterDeclaration)) reject(p, "State requires inline typed immutable constructor parameters");
                    var pm = required(p.getParameterModel());
                    var td = ((Tree.ValueParameterDeclaration)p).getTypedDeclaration();
                    annotations(td, Set.of("shared", "actual"));
                    if (!(pm.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Value v)
                            || v.isVariable() || pm.isDefaulted() || pm.isSequenced())
                        reject(p, "State requires immutable required constructor parameters");
                    signatureCompatible(pm.getModel(), p);
                    var kind = propertyScalar((Value)pm.getModel(),p);
                    var stored = stored(pm.getModel(), kind, false, p);
                    state.add(stored);
                    var parameter = new Parameter(kind, bind(pm.getModel())); parameters.add(parameter);
                    if (superclass != null) incoming.add(pm.getModel());
                    initializer.add(stmt("store", stored.field(), null, new LocalRead(kind, parameter.binding(), loc(p)), List.of(), List.of(), p));
                }
                if(parameters.stream().mapToInt(p -> numeric(p.type())?2:1).sum()>254)
                    reject(klass.getParameterList(),"Constructor exceeds JVM parameter-slot limit (254 explicit slots)");
                if (superclass != null)
                    superInvocation = superInvocation(superclass, klass.getExtendedType().getInvocationExpression(), incoming);
            } else {
                var iface = (Tree.InterfaceDefinition)syntax;
                if (iface.getCaseTypes() != null && !numericProtocols.contains(model)
                        && !(originalResources != null && originalResources.owns(model))
                        || iface.getTypeConstraintList() != null && !selfProtocols.contains(model) && !streamProtocol(model) || iface.getDynamic())
                    reject(iface, "Only plain direct interfaces are executable");
                body = iface.getInterfaceBody();
            }
            if (trustedProperties == null && body.getImportList() != null) reject(body, "Object body imports are unsupported");
            List<? extends Tree.Statement> statements = trustedProperties == null ? body.getStatements() : trustedProperties;
            // Register every direct eager field before lowering member bodies. Frontend
            // identity/initialization checks have already run over the complete batch.
            if (!formalOwner && !enumeratedCase) for (var item : statements) {
                if (item instanceof Tree.AttributeDeclaration a
                        && a.getSpecifierOrInitializerExpression() != null
                        && !(a.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression)) {
                    var d = a.getDeclarationModel();
                    storage.put(d, "$field" + bind(d));
                    bindingKinds.put(d, propertyScalar(d,a));
                }
            }
            var lowered = new ArrayList<Function>();
            for (var statement : statements) {
                if(streamProtocol(model) && !streamBodies.get(model).contains(statement)) continue;
                try {
                    if (statement instanceof Tree.SpecifierStatement spec && !formalOwner
                            && (stringShortcut(spec) || spec.getRefinement() && (enumerationRefinement(spec.getDeclaration()) || elementAccess(spec.getDeclaration()) || coalesced(spec.getDeclaration()))
                                && spec.getSpecifierExpression() instanceof Tree.LazySpecifierExpression)) {
                        var value = (Value)spec.getDeclaration();
                        signatureCompatible(value, spec);
                        lowered.add(computedGetter(value, spec.getSpecifierExpression(), spec, propertyScalar(value, spec)));
                        continue;
                    }
                    if (enumeratedCase && !(statement instanceof Tree.AnyMethod)
                            && !(statement instanceof Tree.AttributeDeclaration attribute
                                && attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression))
                        reject(statement, "Singletons require empty initialization and only computed properties or methods");
                    if (!(statement instanceof Tree.Declaration)) {
                        if (formalOwner) reject(statement, "Interface initializer statements are unsupported");
                        functionResult = Kind.VOID;
                        initializerContext = true;
                        try { initializer.add(statement(statement)); }
                        finally { initializerContext = false; }
                        continue;
                    }
                    var declaration = (Tree.Declaration)statement;
                    var member = required(declaration.getDeclarationModel());
                    signatureCompatible(member, declaration);
                    if (formalOwner && member.isActual() && member.isFormal())
                        reject(declaration, "Interface re-abstraction is unsupported");
                    if (formalOwner && !member.isShared()) reject(declaration, "Interface members must be shared declarations");
                    if (!formalOwner && member.isFormal()
                            && (!abstractClass || !member.isShared() || member.isActual()))
                        reject(declaration, "Class formal members require plain shared declarations in an abstract source class");
                    if (inheritedCollect != null && declaration == inheritedCollect.method()) {
                        lowered.add(iterableCollect(inheritedCollect));
                    } else if (inheritedChain != null && declaration == inheritedChain.method()) {
                        lowered.add(iterableChain());
                    } else if (inheritedPaired != null && declaration == inheritedPaired.getter()) {
                        for (var payload : adjacentPayloads) lowered.add(adjacentGetter(payload));
                    } else if (inheritedIndexed != null && declaration == inheritedIndexed.getter()) {
                        for (var application : indexedApplications) lowered.add(indexedGetter(application));
                    } else if (iterableSliceSlot(member)) {
                        lowered.add(iterableSlice(iterableSlices.stream().filter(slice -> slice.root() == member).findFirst().orElseThrow()));
                    } else if (declaration instanceof Tree.AnyMethod method) {
                        lowered.add(function(method));
                    } else if (declaration instanceof Tree.AttributeGetterDefinition getter) {
                        lowered.add(blockGetter(getter));
                    } else if (declaration instanceof Tree.AttributeDeclaration attribute) {
                        var specifier = attribute.getSpecifierOrInitializerExpression();
                        if (trustedProperties == null) annotations(attribute, formalOwner ? Set.of("shared", "formal", "default", "actual")
                                : abstractClass && member.isFormal() ? Set.of("shared", "formal")
                                : concreteNongenericSourceClass(owner) && specifier instanceof Tree.LazySpecifierExpression
                                    ? Set.of("shared", "default", "actual") : Set.of("shared", "actual", "variable"));
                        var value = required(attribute.getDeclarationModel());
                        if (value.isVariable() && (formalOwner || value.isShared())) reject(attribute, "Shared/interface mutable properties are unsupported");
                        var kind = propertyScalar(value,attribute);
                        if (enumeratedCase && kind != Kind.BYTE && kind != Kind.INTEGER && kind != Kind.FLOAT && kind != Kind.BOOLEAN && kind != Kind.STRING
                                && !enumerationRefinement(value))
                            reject(attribute, "Singleton computed properties require non-null scalar results");
                        if (value.isFormal() && (formalOwner || abstractClass)) {
                            if (specifier != null) reject(attribute, "Formal properties require no body");
                            lowered.add(new Function(memberBinding(value), kind, List.of(), List.of(), loc(attribute), BodyKind.ABSTRACT, bind(value)));
                        } else if (!formalOwner && specifier != null && !(specifier instanceof Tree.LazySpecifierExpression)) {
                            var stored = stored(value, kind, value.isVariable(), attribute); state.add(stored);
                            exactStreams(specifier.getExpression(),value.getType(),attribute);
                            var expression = expr(specifier.getExpression()); consume(expression, kind, attribute);
                            initializer.add(stmt("store", stored.field(), null, boundary(expression,kind,attribute), List.of(), List.of(), attribute));
                        } else {
                            if (value.isVariable()) reject(attribute, "Computed variable properties are unsupported");
                            if (!(specifier instanceof Tree.LazySpecifierExpression)) reject(attribute, "Only expression-bodied computed properties are executable");
                            lowered.add(computedGetter(value, specifier, attribute, kind));
                        }
                    } else reject(declaration, "Unsupported object member declaration");
                } catch (Rejected ignored) { /* Admit every member, including unused ones. */ }
                finally { loops.clear(); }
            }
            if(owner==arithmeticOwners.get("Integral")) lowered.add(new Function(bind(objectString),Kind.STRING,List.of(),List.of(),loc(syntax),BodyKind.ABSTRACT,bind(objectString)));
            SingletonOwnership ownership = ordinaryObject ? new FirstAccessObject(singleton.getDeclarationModel().getName())
                    : enumeratedCase ? SingletonHolder.INSTANCE : null;
            return new ObjectType(required(references.get(owner)), formalOwner, abstractClass, superclass, interfaces, superInvocation,
                    state, parameters, initializer, lowered, streamAbsence, loc(syntax), ownership);
        } finally { owner = null; formalOwner = false; }
    }

}
