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
import org.eclipse.ceylon.model.typechecker.model.FunctionOrValue;
import org.eclipse.ceylon.model.typechecker.model.Scope;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Positive syntax gate followed by declaration-identity-based typed admission/lowering. */
final class ScalarLowering {
    private VerifiedEntry originalEntry;
    private static final Reference ENTRY_VALUE = new Reference("$entry");
    private boolean entryUsed;
    private boolean entryPairUsed;
    private final Set<Declaration> entryConstructorParameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> entryMemberParameters = Collections.newSetFromMap(new IdentityHashMap<>());

    // Concrete syntax classes only: unknown future grammar nodes fail closed.
    private static final Set<String> SYNTAX = Set.of(
        "SequenceEnumeration", "SequencedArgument", "Comprehension", "ForComprehensionClause", "IfComprehensionClause", "ExpressionComprehensionClause",
        "UnionType", "IterableType", "SequenceType", "TupleType", "Tuple", "EntryType", "EntryOp", "Nonempty", "NonemptyCondition",
        "IsCondition", "IsOp", "InitializerParameter", "ObjectDefinition", "ObjectExpression", "CaseTypes", "ExtendedType", "ExtendedTypeExpression",
        "FunctionType", "FunctionArgument", "FunctionModifier", "ClassDefinition", "ClassDeclaration", "ClassSpecifier", "InterfaceDefinition", "ClassBody", "InterfaceBody", "SatisfiedTypes", "This",
        "CompilationUnit", "ImportList", "Import", "ImportPath", "ImportMemberOrTypeList", "Outer",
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
    static List<Diagnostic> originalSyntax(List<SourceUnit> sources) {
        var diagnostics = new ArrayList<Diagnostic>();
        for (var source : sources) {
            var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
            diagnostics.addAll(parsed.diagnostics());
            // Collect diagnostics for every source, but never traverse broken trees.
            if (!parsed.successful()) continue;
            var tree = parsed.compilationUnit();
            syntax(tree, tree, source.sourceName(), Set.of(), diagnostics);
        }
        return diagnostics;
    }
    private static void syntax(Tree.CompilationUnit tree, String sourceName, Set<Node> metadata, List<Diagnostic> diagnostics) {
        syntax(tree, tree, sourceName, metadata, diagnostics);
    }
    private static void syntax(Node selected, Tree.CompilationUnit tree, String sourceName, Set<Node> metadata, List<Diagnostic> diagnostics) {
        syntax(selected, tree, sourceName, metadata, Set.of(), diagnostics);
    }

    private static void syntax(Node selected, Tree.CompilationUnit tree, String sourceName, Set<Node> metadata,
            Set<Node> unselected, List<Diagnostic> diagnostics) {
            selected.visit(new Visitor() {
                private final Set<Node> finalSpreads = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.QualifiedTypeExpression> memberInitializers = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Node> emptyKeys = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.KeyValuePattern> keyedLoops = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.Destructure> tupleLets = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ConditionList> orderedCursorLists = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.Package> switchQualifiers = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ConditionList> assertionLists = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.AnonymousAnnotation> assertionDescriptions = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ObjectDefinition> memberObjects = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Tree.ParameterizedExpression> memberShortcuts = Collections.newSetFromMap(new IdentityHashMap<>());
                @Override public void visit(Tree.ClassBody body) {
                    registerMemberSyntax(body);
                    super.visit(body);
                }
                @Override public void visit(Tree.InterfaceBody body) {
                    registerMemberSyntax(body);
                    super.visit(body);
                }
                private void registerMemberSyntax(Tree.Body body) {
                    for (var statement : body.getStatements()) {
                        if (statement instanceof Tree.ObjectDefinition definition) memberObjects.add(definition);
                        if (statement instanceof Tree.SpecifierStatement spec
                                && spec.getBaseMemberExpression() instanceof Tree.ParameterizedExpression shortcut
                                && shortcut.getPrimary() instanceof Tree.BaseMemberExpression
                                && shortcut.getParameterLists().size() == 1
                                && spec.getSpecifierExpression() instanceof Tree.LazySpecifierExpression) memberShortcuts.add(shortcut);
                    }
                }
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
                            if (condition instanceof Tree.NonemptyCondition nonempty
                                    && !nonempty.getNot() && nonempty.getVariable() instanceof Tree.Variable) continue;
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
                    if (boundSingletonSwitch(clause, cases)) {
                        if (switchCaseMember(cases.getCaseClauses().getFirst()) instanceof Tree.QualifiedMemberExpression qualified)
                            switchQualifiers.add((Tree.Package) qualified.getPrimary());
                        return true;
                    }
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
                    diagnostics.add(diagnostic(sourceName, n, Diagnostic.Origin.UNSUPPORTED, "Unsupported JVM scalar syntax: ClassDeclaration"));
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
                    if (n.getPrimary() instanceof Tree.QualifiedTypeExpression constructor) memberInitializers.add(constructor);
                    var spread = finalCallSpread(n, false);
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
                    if (metadata.contains(n) || emptyKeys.contains(n)) { super.visit(n); return; }
                    var arguments=n.getSequencedArgument();
                    var items=arguments==null?List.<Tree.PositionalArgument>of():arguments.getPositionalArguments();
                    boolean finalSpread = false;
                    if (finalSpread) finalSpreads.add(items.getLast());
                    if(!n.getStatements().isEmpty() || items.isEmpty()
                        || !(items.size()==1 && items.getFirst() instanceof Tree.Comprehension)
                            && !items.stream().allMatch(Tree.ListedArgument.class::isInstance) && !finalSpread) {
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
                    if (unselected.contains(n)) return;
                    if (!SYNTAX.contains(n.getClass().getSimpleName())
                                && !metadata.contains(n)
                                && !finalSpreads.contains(n) && !keyedLoops.contains(n) && !switchQualifiers.contains(n)
                                && !assertionDescriptions.contains(n) && !memberShortcuts.contains(n) && !memberInitializers.contains(n)
                            || memberObjects.contains(n)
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

    private static boolean boundSingletonSwitch(Tree.SwitchClause clause, Tree.SwitchCaseList cases) {
        var switched = clause.getSwitched();
        return switched != null && switched.getVariable() != null
                && switched.getVariable().getSpecifierExpression() != null
                && cases.getElseClause() != null && cases.getCaseClauses().size() == 1
                && switchCaseMember(cases.getCaseClauses().getFirst()) != null;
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
        return finalCallSpread(call, false);
    }

    private static Tree.SpreadArgument finalCallSpread(Tree.InvocationExpression call, boolean appliedClass) {
        var primary = call.getPrimary();
        boolean direct = primary instanceof Tree.BaseMemberExpression member
                && !(member.getTypeArguments() instanceof Tree.TypeArgumentList);
        boolean initializer = false;
        if ((!direct && !initializer) || call.getPositionalArgumentList() == null)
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
    private boolean fixedTuples;
    private VerifiedArray array;
    private final Map<String, ArrayInputBridge> arrayInputs = new LinkedHashMap<>();
    private static final Reference ARRAY = new Reference("ceylon.language.Array");
    private static final Reference SEQUENTIAL = new Reference("$sequential");
    private static final Reference NONEMPTY_SEQUENCE = new Reference("$nonemptySequence");
    private static final Reference EMPTY_SEQUENCE = new Reference("$emptySequence");
    private static final Reference EMPTY_ITERATOR = new Reference("$emptyIterator");
    private static final Reference PUBLIC_LIST = new Reference(LanguageRuntime.LIST);
    private static final Reference PUBLIC_SEQUENCE = new Reference(LanguageRuntime.SEQUENCE);
    private VerifiedSequences sequences;
    private boolean arraySequenceStorage;
    private boolean streamTupleNullability;
    private boolean streamProjectionNullability;
    private final List<ObjectType> streamObjects = new ArrayList<>();
    private final Map<Declaration, Parameter> verifiedCaptures = new IdentityHashMap<>();
    private final Map<Tree.Outer, Parameter> streamSliceOuter = new IdentityHashMap<>();
    private final Map<Declaration, Declaration> sequenceSlots = new IdentityHashMap<>();
    private final Map<Declaration, TypedDeclaration> sequenceContracts = new LinkedHashMap<>();
    private final Set<Declaration> commonSequenceQueries = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> nonemptySequenceQueries = Collections.newSetFromMap(new IdentityHashMap<>());
    private Declaration sequenceCardinality;

    private final List<VerifiedSequences.Owner> sequenceOwners = new ArrayList<>();
    private final Set<Tree.Statement> selectedSequenceBodies = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, EnumSet<QueryReceiver>> sequenceQueryBodies = new IdentityHashMap<>();
    private boolean sequenceOwner(Declaration declaration) {
        return sequences != null && sequenceOwners.stream().anyMatch(owner -> owner.declaration() == declaration);
    }
    private boolean selectedSequenceBody() {
        return current != null && owner != null && ((scopedSequenceClasses.containsKey(owner) || verifiedSequenceStreamClass(owner))
                && current == sequences.sequence().unit() || sequenceOwner(owner) && sequenceOwners.stream()
                    .anyMatch(candidate -> candidate.declaration() == owner && candidate.unit() == current));
    }

    private boolean verifiedSequenceStreamClass(Declaration owner) {
        var body = streamClassBodies.get(owner);
        return sequences != null && body != null && body.unit() == sequences.sequence().unit()
                && !appliedClassBodies.containsKey(owner);
    }
    private boolean sequenceElement(Declaration declaration) {
        return sequences != null && declaration instanceof TypeParameter parameter
                && (sequenceOwner((Declaration) parameter.getContainer()) || array != null && parameter.getContainer() == array.declaration());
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
        if (emptySequenceType(t, candidate))
            return new SequenceShape(t.getDeclaration().getUnit().getNothingType(), StreamAbsence.MAY_BE_EMPTY);
        if (declaration == candidate.sequence().declaration() || declaration == candidate.sequential().declaration()
                || arraySequenceStorage && declaration == candidate.arraySequence().declaration()) {
            var absence = declaration == candidate.sequential().declaration() ? StreamAbsence.MAY_BE_EMPTY : StreamAbsence.NONEMPTY;
            return new SequenceShape(t.getTypeArgumentList().getFirst(), absence);
        }
        var streamClass = streamClassBodies.get(declaration);
        if (scopedSequenceClasses.containsKey(declaration) || streamClass != null
                && streamClass.unit() == candidate.sequence().unit() && !appliedClassBodies.containsKey(declaration)) {
            var sequence = t.getSupertype(candidate.sequence().declaration());
            if (sequence != null) return sequenceShape(sequence, candidate);
        }
        if (t.isUnion() && t.getCaseTypes().size() == 2) {
            SequenceShape nonempty = null;
            boolean empty = false;
            for (var part : t.getCaseTypes()) {
                var resolved = part.resolveAliases();
                var shape = sequenceShape(resolved, candidate);
                if (shape != null && shape.absence() == StreamAbsence.NONEMPTY)
                    nonempty = new SequenceShape(shape.element(), StreamAbsence.MAY_BE_EMPTY);
                if (emptySequenceType(resolved, candidate)) empty = true;
            }
            if (empty && nonempty != null) return nonempty;
            var supertype = t.getSupertype(candidate.sequence().declaration());
            if (!sequenceCompositionSlots.isEmpty() && supertype != null
                    && t.getCaseTypes().stream().allMatch(part -> sequenceShape(part, candidate) != null))
                return sequenceShape(supertype, candidate);
            if (rangeSequenceSurface && owner instanceof ClassOrInterface currentOwner && storedRangeOwner(currentOwner)
                    && sequenceTransportOwners.contains(currentOwner)) {
                var sequential = t.getSupertype(candidate.sequential().declaration());
                if (sequential != null) return sequenceShape(sequential, candidate);
            }
        }
        return null;
    }

    private boolean emptySequenceType(Type type, VerifiedSequences candidate) {
        var empty = candidate.empty().declaration();
        var declaration = type.getDeclaration();
        if (declaration == empty || declaration == candidate.emptyObject().declaration()) return true;
        return arraySequenceStorage && type.isIntersection() && type.getSatisfiedTypes().stream()
                .anyMatch(part -> part.getDeclaration() == empty)
                && type.getSatisfiedTypes().stream().allMatch(part -> part.getDeclaration() == empty
                        || part.getDeclaration() == originalIterable);
    }
    private ReifiedIterableMembers reifiedIterableMembers;
    private final Set<Declaration> elementAccessRoots=Collections.newSetFromMap(new IdentityHashMap<>());
    private static final OptionalValue OPEN_STREAM_OPTIONAL=new OptionalValue(Kind.ERASED);
    private final Map<ClassOrInterface, List<Tree.Declaration>> streamBodies=new IdentityHashMap<>();
    private record StreamReceiver(Type type, Tree.Term origin) {}
    private final Map<Declaration, List<StreamReceiver>> streamDispatchReceivers = new IdentityHashMap<>();
    private CheckedValueOrigins sourceValueOrigins;
    private final Map<Tree.QualifiedMemberExpression, org.eclipse.ceylon.model.typechecker.model.Function>
            sequenceProjectionReceivers = new LinkedHashMap<>();
    private final Set<Tree.Declaration> streamMetadata=Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Kind,NextResult> nextResults=new HashMap<>();
    private final Map<Reference,OptionalReference> optionalReferences=new HashMap<>();
    private TypeParameter projectionVariable;
    private final Set<Declaration> publishedAbstractSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> publishedAbstractOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> publishedIterationOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean streamProtocol(Declaration declaration) {
        return declaration==originalIterator || declaration==originalIterable || publishedIterationOwners.contains(declaration);
    }
    private boolean streamMember(Declaration declaration) { return declaration.getContainer() instanceof ClassOrInterface c && streamProtocol(c); }
    private boolean receiverElementResult(Declaration declaration) {
        if (!(declaration instanceof Value value) || declaration.getContainer() != originalIterable) return false;
        var type = value.getType().resolveAliases();
        if (type.getDeclaration() != originalIterable || !type.getVarianceOverrides().isEmpty()) return false;
        var element = type.getTypeArgumentList().getFirst();
        return openIterableTuple(element, value.getUnit()) || openEntryApplication(element);
    }

    private boolean streamScalarRead(Tree.QualifiedMemberExpression member) {
        return ReifiedIterableMembers.direct(member) && member.getDeclaration() != null
                && streamScalarSlot(member.getDeclaration().getRefinedDeclaration());
    }

    private boolean streamScalarSlot(Declaration slot) {
        return slot instanceof Value value && value.getContainer() == originalIterable && !value.isVariable()
                && (value.getType().isExactly(value.getUnit().getBooleanType())
                    || value.getType().isExactly(value.getUnit().getIntegerType()));
    }
    private boolean streamDispatch(Declaration declaration) {
        return members.contains(declaration) && streamMember(root(declaration))
                && upstreamBoundRefinement(declaration) == null;
    }
    private boolean elementAccess(Declaration declaration) {
        return members.contains(declaration) && elementAccessRoots.contains(root(declaration));
    }
    private Kind resultCarrier(Declaration declaration, Kind semantic, Node site) {
        if (sourceLibrary && publishedProtocolSlot(declaration) != null) return semantic;
        var slot = memberRoots.containsKey(declaration) ? root(declaration) : null;
        if (slot != null && materializedSequenceSlots.contains(slot) && semantic != Kind.VOID) return SEQUENTIAL;
        var contract = slot == null ? null : sequenceContracts.get(slot);
        if (contract != null && semantic != Kind.VOID) return scalar(contract.getType(), site);
        return elementAccess(declaration) ? OPEN_STREAM_OPTIONAL : semantic;
    }
    /** The bounded opaque method capability, independent of its source name. */
    private boolean genericMember(org.eclipse.ceylon.model.typechecker.model.Function f) {
        if (multipleTypeMember(f)) return true;
        return f.getContainer() instanceof ClassOrInterface c && f.isShared()
            && f.getTypeParameters().size()==1 && f.getParameterLists().size()==1
            && (c.getTypeParameters().isEmpty() || c==originalIterable || sequenceOwner(c) || ordinaryGenericOwnerMember(f));
    }

    private boolean multipleTypeMember(org.eclipse.ceylon.model.typechecker.model.Function method) {
        return method.isShared() && method.getContainer() instanceof ClassOrInterface owner
                && (owner == originalIterable || sequenceOwner(owner) || sourceOwners.contains(owner))
                && method.getTypeParameters().size() == 2 && method.getParameterLists().size() == 1
                && method.getTypeParameters().stream().allMatch(parameter -> !parameter.isDefaulted()
                    && !parameter.isCovariant() && !parameter.isContravariant() && !parameter.isTypeConstructor()
                    && (!parameter.isConstrained() || parameter.getType().isSubtypeOf(method.getUnit().getNullType())))
                && method.getFirstParameterList().getParameters().stream()
                    .noneMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced());
    }

    private boolean openVirtualParameter(TypeParameter parameter) {
        return parameter.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && (multipleTypeMember(method) || sequenceCompositionSlots.contains(method.getRefinedDeclaration()))
                || parameter.getContainer() instanceof ClassOrInterface owner
                    && (streamProtocol(owner) || streamClassBodies.containsKey(owner) || reifiedNativeBases.contains(owner)
                        || sequenceOwner(owner) && !sequenceCompositionSlots.isEmpty());
    }

    private boolean openVirtualUnion(Type type) {
        return type.isUnion() && type.getCaseTypes().stream().allMatch(part ->
                part.getDeclaration() instanceof TypeParameter parameter && openVirtualParameter(parameter));
    }

    private boolean openVirtualAbsence(Type type) {
        return openVirtualAbsence(type, unit);
    }

    private boolean openVirtualAbsence(Type type, Unit checking) {
        if (type.isIntersection()) return type.getSatisfiedTypes().stream().allMatch(part -> openVirtualAbsence(part, checking));
        return type.getDeclaration() instanceof TypeParameter parameter
                && openVirtualParameter(parameter) && type.isSubtypeOf(checking.getNullType());
    }

    private boolean observesPrivateStreamDescriptors = true;

    private List<TypeParameter> streamDescriptorParameters(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!observesPrivateStreamDescriptors || !multipleTypeMember(method)) return List.of();
        var root = (org.eclipse.ceylon.model.typechecker.model.Function) method.getRefinedDeclaration();
        var parameters = root.getTypeParameters();
        var result = originalIterable == null ? null : root.getType().getSupertype(originalIterable);
        var element = result == null ? null : result.getTypeArgumentList().getFirst();
        return java.util.stream.IntStream.range(0, parameters.size())
                .filter(position -> parameters.get(position).getType().isSubtypeOf(root.getUnit().getNullType())
                    || element != null && usesElementParameter(element, parameters.get(position)))
                .mapToObj(method.getTypeParameters()::get).toList();
    }

    private static boolean usesElementParameter(Type type, TypeParameter parameter) {
        return type.getDeclaration() == parameter
                || type.isUnion() && type.getCaseTypes().stream().anyMatch(part -> usesElementParameter(part, parameter));
    }

    private List<Expr> streamDescriptorArguments(org.eclipse.ceylon.model.typechecker.model.Function method,
            Tree.StaticMemberOrTypeExpression member) {
        return streamDescriptorParameters(method).stream().map(parameter -> {
            var actual = specializedType(member.getTarget().getTypeArgumentList().get(method.getTypeParameters().indexOf(parameter)));
            return elementNullabilityValue(actual, member, false);
        }).toList();
    }

    private Expr elementNullabilityValue(Type type, Node site, boolean observing) {
        var at = loc(site);
        if (!type.involvesTypeParameters()) return new BooleanLiteral(admitsNull(type), at);
        if (type.isUnion()) {
            Expr result = new BooleanLiteral(false, at);
            for (var part : type.getCaseTypes())
                result = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.OR, elementNullabilityValue(part, site, observing), result, at);
            return result;
        }
        if (type.getDeclaration() instanceof TypeParameter parameter) {
            if (bindingKinds.get(parameter) == Kind.BOOLEAN) return localRead(parameter, site);
            if (observing && parameter.getContainer() == originalIterable)
                return new MemberCall(Kind.BOOLEAN, enclosingInstance(originalIterable, site), SEQUENCE_ADMITS_NULL, List.of(), at);
        }
        reject(site, "Open stream element requires a checked reified argument");
        throw new AssertionError();
    }

    private Expr absenceValue(Type type, Node site) {
        var at = loc(site);
        if (type.isNothing() || type.isExactly(unit.getNullType())) return new BooleanLiteral(!type.isNothing(), at);
        if (type.isIntersection()) {
            Expr result = new BooleanLiteral(true, at);
            for (var bound : type.getSatisfiedTypes())
                result = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, absenceValue(bound, site), result, at);
            return result;
        }
        if (type.getDeclaration() instanceof TypeParameter parameter) {
            if (bindingKinds.get(parameter) == Kind.BOOLEAN) return localRead(parameter, site);
            if (parameter.getContainer() == originalIterable)
                return new MemberCall(Kind.BOOLEAN, enclosingInstance(originalIterable, site), STREAM_PERMITS_EMPTY, List.of(), at);
        }
        reject(site, "Open stream absence requires a checked reified argument");
        throw new AssertionError();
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
        if(originalIterable==null || f.getTypeParameters().size() != 1 || !genericMember(f) || ordinaryGenericOwnerMember(f)
                || upstreamBoundRefinement(f) != null)return false;
        if (sequenceProjectionResult(f)) return true;
        var result=f.getType().resolveAliases();
        if(result.getDeclaration()!=originalIterable || !result.getVarianceOverrides().isEmpty())return false;
        var arguments=result.getTypeArgumentList();
        if(arguments.size()!=2 || arguments.getFirst().getDeclaration()!=f.getTypeParameters().getFirst())return false;
        if(f.getContainer()==originalIterable)
            return arguments.getLast().getDeclaration()==originalIterable.getTypeParameters().getLast();
        return arguments.getLast().isExactly(unit.getNullType());
    }
    private boolean projectionParameter(Declaration declaration) {
        return declaration instanceof TypeParameter parameter
                && parameter.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && (projectionResult(method) || method.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function slot
                    && sequenceProjectionResult(slot));
    }

    private boolean sequenceProjectionResult(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (sourceLibrary || originalIterable == null || method.getRefinedDeclaration().getContainer() != originalIterable
                || method.getTypeParameters().size() != 1) return false;
        var sequence = method.getType().getSupertype(method.getUnit().getSequentialDeclaration());
        return sequence != null && sequence.getVarianceOverrides().isEmpty()
                && sequence.getTypeArgumentList().getFirst().getDeclaration() == method.getTypeParameters().getFirst();
    }

    private void memberContract(org.eclipse.ceylon.model.typechecker.model.Function f,Node site) {
        if(!genericMember(f))reject(site,"Generic members require one opaque parameter on an admitted owner");
        if (multipleTypeMember(f) || sequenceCompositionSlots.contains(f.getRefinedDeclaration())) return;
        var t=f.getTypeParameters().getFirst();
        var projection=projectionResult(f);
        if(t.isDefaulted() || t.isCovariant() || t.isContravariant() || t.isTypeConstructor())
            reject(site,"Generic members require one invariant implicit-bound parameter");
        if (sequences != null && f.getContainer() == sequences.empty().declaration() && sequenceSlots.containsKey(f)) return;
        if(t.isConstrained())reject(site,"Generic members require one invariant implicit-bound parameter");
        var upstream = upstreamBoundRefinement(f);
        if (upstream != null) {
            var parameters = f.getFirstParameterList().getParameters();
            if (!upstream.result().equals(ReifiedIterableMembers.resultCarrier(f.getType(), t, unit))
                    || parameters.size() != upstream.parameters().size())
                reject(site, "Upstream Iterable refinement requires the checked reified result and parameters");
            for (int i = 0; i < parameters.size(); i++) {
                var formal = parameters.get(i);
                var type = parameterType(formal);
                if (formal.isDefaulted() || formal.isSequenced() || (upstream.parameters().get(i) == Kind.ERASED
                        ? !type.isExactly(t.getType()) : ReifiedIterableMembers.refinementCallback(type, t, Kind.ERASED, unit) == null))
                    reject(site, "Upstream Iterable refinement requires the checked erased parameter shape");
            }
            return;
        }
        // The pinned root is verified before selection. Source actuals must
        // pass the ordinary exact refinement check after owner substitution.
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
                    streamElement(inputs.getFirst(), site);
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
        if (multipleTypeMember(f)) {
            if (actuals.size() != f.getTypeParameters().size()) reject(site, "Generic member requires all checked arguments");
            for (int i = 0; i < actuals.size(); i++) {
                var actual = specializedType(actuals.get(i));
                var parameter = f.getTypeParameters().get(i);
                if (actual.isNothing() || parameter.isConstrained() && actual.isSubtypeOf(unit.getNullType())) continue;
                if (actual.involvesTypeParameters()) reject(site, "Generic member applications must be fully closed");
                element(actual, site);
            }
            return;
        }
        if(actuals.size()!=1)reject(site,"Generic member application requires one closed argument");
        var actual=specializedType(actuals.getFirst());
        if (actual.isNothing() && sequenceCompositionSlots.contains(f.getRefinedDeclaration())) return;
        if (projectionVariable != null && actual.getDeclaration() == projectionVariable && projectionResult(f)) return;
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
        return target == OBJECT
                || value.type() instanceof Callable from && target instanceof Callable to && rangedPrefix(from, to)
                || tupleWidening(value.type(), target)
                || target instanceof NextResult || target instanceof OptionalValue || target instanceof OptionalReference || target instanceof UnionValue
                || value.type() == Kind.CHARACTER && target instanceof Reference
            ? boundary(value,target,site):value;
    }
    private Expr convertMemberResult(Expr value,Kind target,Declaration member,Node site) {
        var converted=convertResult(value,target,site);
        var physical=resultCarrier(member,target,site);
        return upstreamIteratorReturn(physical.equals(target) ? converted : boundary(converted, physical, site),
                target, member, site);
    }

    private Expr upstreamIteratorReturn(Expr converted, Kind target, Declaration member, Node site) {
        var element = target instanceof NextResult next ? next.element() : target;
        if (!upstreamApplication() || !textIteratorElement(element) || member == null
                || !(sourceLibrary ? UpstreamIteration.slot(member, member.getUnit(), "next")
                        : "next".equals(upstreamIterationSlot(member)))) return converted;
        // A public next() can forward a runtime box, null, or Finished as well as a scalar String.
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(converted, prelude);
        var hostText = new CaseTest(saved, Kind.STRING, false, loc(site));
        var boxed = linkedStringBox(new CastExpr(Kind.STRING, saved, loc(site)), site);
        return region(prelude, new SelectExpr(Kind.ERASED, hostText, boxed, saved, loc(site)), site);
    }

    private static boolean textIteratorElement(Kind element) {
        return element == Kind.STRING || element == Kind.NULLABLE_STRING;
    }

    private Expr upstreamIteratorRead(Expr raw, Kind result, Node site) {
        if (textIteratorElement(result)) return linkedBoxedRead(raw, result, site);
        if (!(result instanceof NextResult next) || !textIteratorElement(next.element())) return raw;
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(raw, prelude);
        var finished = new FinishedTest(saved, finishedSingleton(site), false, loc(site));
        var text = linkedBoxedRead(saved, next.element(), site);
        return region(prelude, new SelectExpr(result, finished, saved, new CastExpr(result, text, loc(site)), loc(site)), site);
    }
    private NextResult nextResult(Kind element) { return nextResults.computeIfAbsent(element,NextResult::new); }
    private Kind element(Type type,Node n) {
        var t=type.resolveAliases();
        if (t.getDeclaration() == projectionVariable || sequenceElement(t.getDeclaration())
                || projectionParameter(t.getDeclaration())) return Kind.ERASED;
        if (originalIterable != null && openIterableElement(t, n.getUnit())) return Kind.ERASED;
        if (openVirtualUnion(t) || openStreamPresent(t)
                || t.getDeclaration() instanceof TypeParameter p && openVirtualParameter(p)) return Kind.ERASED;
        if (t.getDeclaration() instanceof TypeParameter p && p.getContainer() instanceof Declaration declaration
                && upstreamBoundRefinement(declaration) != null) return Kind.ERASED;
        var kind=scalar(t,n);
        if (kind.equals(OPTIONAL_FIXED_TUPLE))
            reject(n, "Optional fixed Tuple values require direct typed helpers or immutable locals");
        if(kind instanceof OptionalValue optional && optional.present()!=Kind.ERASED
                || kind instanceof UnionValue || kind==Kind.NULL) return kind;
        if ((owner == originalIterable && libraryUnits.contains(current) || selectedSequenceBody())
                && (openStreamPresent(t) || sequenceElement(t.getDeclaration()))) return kind;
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
        if (!nonemptyOnly && upstreamApplication() && (upstreamIterator(expected, n.getUnit()) || upstreamIterable(expected, n.getUnit())
                || !sourceLibrary && openUpstreamNonemptyElement(expected, n.getUnit()) != null)
                && sourceType.isSubtypeOf(expected)) return;
        if (!nonemptyOnly && upstreamApplication() && publicIntegerWidening(sourceType, expected, n.getUnit())) return;
        if (hasEntryOwner(sourceType) || hasEntryOwner(expected)) {
            if (!sameEntryType(sourceType, expected))
                reject(n, "Entry transport requires exactly matching checked types");
            return;
        }
        var actual=specializedType(expression.getTypeModel()).resolveAliases();
        expected=specializedType(expected).resolveAliases();
        if (publishedProtocols != null && publishedProtocols.owner(expected.getDeclaration()) != null
                && actual.isSubtypeOf(expected)) return;
        var optionalSource = optionalTuplePresent(actual, unit);
        var optionalTarget = optionalTuplePresent(expected, unit);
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
            var payload = fixedTupleCursorElement(expected, unit);
            if (payload != null) {
                checkTupleTransport(actual, payload, n);
                return;
            }
            reject(n, "Fixed Tuple transport requires a checked fixed shape or a supported collection type");
        }
        if(actual.isExactly(expected)) return;
        var sequenceFrom = sequenceShape(actual);
        var sequenceTo = sequenceShape(expected);
        if (sequenceFrom != null && sequenceTo != null) {
            if (sameSequenceElement(sequenceFrom.element(), sequenceTo.element())
                    || sequenceFrom.element().isNothing() && sequenceTo.absence() == StreamAbsence.MAY_BE_EMPTY
                    || selectedSequenceBody() && openVirtualUnion(sequenceTo.element()) && actual.isSubtypeOf(expected))
                return;
            reject(n, "Sequence transport requires exactly matching element types");
        }
        var term=ungroup(expression);
        for(var protocol:List.of(originalIterator,originalIterable)) {
            var to=specializedType(expected.getSupertype(protocol));
            if(to!=null) {
                var from=specializedType(actual.getSupertype(protocol));
                if(nonemptyOnly && (protocol!=originalIterable || !nonemptyStream(from) && !nonemptyStream(to))) continue;
                if(from!=null && from.isExactly(to)) continue;
                if (from != null && !upstreamApplication() && actual.isSubtypeOf(expected)
                        && openVirtualUnion(to.getTypeArgumentList().getFirst())) continue;
                if (from != null && protocol == originalIterable && !upstreamApplication()
                        && to.getTypeArgumentList().getLast().isExactly(unit.getNullType())
                        && openVirtualAbsence(from.getTypeArgumentList().getLast())
                        && sameSequenceElement(from.getTypeArgumentList().getFirst(), to.getTypeArgumentList().getFirst())) continue;
                // Inference may replace the singleton null type with Null in an Iterable result.
                if (protocol == originalIterable && from != null && from.getVarianceOverrides().isEmpty()
                        && to.getVarianceOverrides().isEmpty()
                        && from.getTypeArgumentList().getLast().isExactly(to.getTypeArgumentList().getLast())
                        && sameSequenceElement(from.getTypeArgumentList().getFirst(), to.getTypeArgumentList().getFirst())) continue;
                if (protocol == originalIterable && from != null && owner == originalIterable
                        && from.getVarianceOverrides().isEmpty() && to.getVarianceOverrides().isEmpty()
                        && from.getTypeArgumentList().getLast().getDeclaration() == originalIterable.getTypeParameters().getLast()
                        && to.getTypeArgumentList().getLast().isExactly(unit.getNullType())
                        && from.getTypeArgumentList().getFirst().isExactly(to.getTypeArgumentList().getFirst())) continue;
                if (from != null && from.getTypeArgumentList().getFirst().isNothing()
                        && (sequences != null || protocol == originalIterator && publishedProtocols != null
                            && publishedProtocols.owner(protocol) != null)) {
                    if (protocol == originalIterator || sequenceFrom != null
                            && to.getTypeArgumentList().getLast().isExactly(unit.getNullType())
                            || !upstreamApplication() && actual.isSubtypeOf(expected)) continue;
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
        var t=specializedType(type).resolveAliases();var args=t.getTypeArgumentList();
        if(!t.getVarianceOverrides().isEmpty() || args.size()!=(t.getDeclaration()==originalIterable?2:1)) reject(n,"Stream applications require exact unprojected arguments");
        if (!((sequences != null || t.getDeclaration() == originalIterator) && args.getFirst().isNothing())
                && (t.getDeclaration()!=originalIterable || projectionVariable==null || args.getFirst().resolveAliases().getDeclaration()!=projectionVariable))
            streamElement(args.getFirst(),n);
        if(t.getDeclaration()==originalIterable && !nonemptyStream(t) && !args.getLast().isExactly(unit.getNullType())
                && !(openVirtualAbsence(args.getLast())
                        && (args.getLast().isIntersection()
                            || args.getLast().getDeclaration().getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function))
                && !((owner==originalIterable || openEntryApplication(args.getFirst()) || n instanceof Tree.QualifiedMemberExpression member
                        && member.getPrimary() instanceof Tree.Outer outer
                        && (streamSliceOuter.containsKey(outer) || libraryUnits.contains(current)
                            && outer.getTypeModel().getDeclaration() == originalIterable))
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
        var publicSequenceLiterals = Collections.newSetFromMap(new IdentityHashMap<Tree.Term, Boolean>());
        var terminalReceiverCalls = Collections.newSetFromMap(new IdentityHashMap<Tree.InvocationExpression, Boolean>());
        var privateProjectionCalls = Collections.newSetFromMap(new IdentityHashMap<Tree.InvocationExpression, Boolean>());
        var arrayCandidate = checked.executableArray();
        if (arrayCandidate != null) sequenceCardinality = arrayCandidate.size().getDeclarationModel().getRefinedDeclaration();
        var sequenceCandidate = checked.executableSequences();
        var positionQueries = new LinkedHashSet<SequenceQuery>();
        var sequenceSlices = new LinkedHashMap<Tree.Term, SequenceQuery>();
        if (!sourceLibrary && sequenceCandidate != null) {
            registerIntegerVariadicFunctions(checked.units());
            if (!integerVariadicFunctions.isEmpty()) sequences = sequenceCandidate;
        }
        if (sequenceCandidate != null) indexSequenceSlots(sequenceCandidate);
        var availableClasses = new IdentityHashMap<Declaration, ClassBody>();
        for (var candidate : candidates) for (var source : candidate.classSources())
            for (var syntax : source.compilationUnit().getDeclarations())
                if (syntax instanceof Tree.ClassDefinition definition)
                    availableClasses.put(definition.getDeclarationModel(), new ClassBody(source, definition));
        if (sequenceCandidate != null && sequenceCandidate.singleton().syntax() instanceof Tree.ClassDefinition definition)
            availableClasses.put(definition.getDeclarationModel(), new ClassBody(sequenceCandidate.singleton().unit(), definition));
        if (sequenceCandidate != null)
            for (var syntax : sequenceCandidate.sequence().unit().compilationUnit().getDeclarations())
                if (syntax instanceof Tree.ClassDefinition definition)
                    availableClasses.put(definition.getDeclarationModel(), new ClassBody(sequenceCandidate.sequence().unit(), definition));
        Set<Declaration> selected = Collections.newSetFromMap(new IdentityHashMap<>());
        var receiverOrigins = sourceValueOrigins = new CheckedValueOrigins(checked.units());
        var sourceUnits = Collections.newSetFromMap(new IdentityHashMap<Unit, Boolean>());
        var sourceClassApplications = new LinkedHashMap<ClassBody, List<Type>>();
        for (var user : checked.units()) sourceUnits.add(user.compilationUnit().getUnit());
        for (var body : appliedClassBodies.values()) sourceUnits.add(body.syntax().getUnit());
        for (var source : List.copyOf(units)) visitDemand(source, new Visitor() {
            @Override public void visit(Tree.AnnotationList annotations) {}
            @Override public void visit(Tree.InvocationExpression call) {
                var constructed = call.getTypeModel();
                if (constructed != null && call.getPrimary() instanceof Tree.BaseTypeExpression target
                        && availableClasses.get(target.getDeclaration()) instanceof ClassBody body
                        && constructed.getSupertype(originalIterable) != null && !constructed.involvesTypeParameters()) {
                    sourceClassApplications.computeIfAbsent(body, ignored -> new ArrayList<>()).add(constructed);
                    sourceUnits.add(body.syntax().getUnit());
                    if (sequenceShape(constructed.getSupertype(call.getUnit().getSequenceDeclaration()), sequenceCandidate) != null)
                        sequences = sequenceCandidate;
                }
                super.visit(call);
            }
        }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Stream constructor demand failed", e); }));
        for(var u:List.copyOf(units)) visitDemand(u, new Visitor(){
            private final Set<Tree.SequenceType> pairStreamLengths = Collections.newSetFromMap(new IdentityHashMap<>());
            private final Set<Tree.Type> initializerModelTuples = Collections.newSetFromMap(new IdentityHashMap<>());
            private final Set<Tree.QualifiedMemberExpression> publicResultMembers = Collections.newSetFromMap(new IdentityHashMap<>());
            private final boolean publicSequences = upstreamRuntime && !sourceLibrary && !libraryUnits.contains(u);
            @Override public void visit(Tree.AnnotationList n) {}
            @Override public void visit(Tree.InvocationExpression call) {
                var binding = upstreamRuntime && !sourceLibrary && !libraryUnits.contains(u)
                        ? reifiedIterableMembers.appliedResult(call) : null;
                if (binding != null) {
                    terminalReceiverCalls.add(call);
                    var member = (Tree.QualifiedMemberExpression) call.getPrimary();
                    publicResultMembers.add(member);
                    var input = ungroup(member.getPrimary());
                    var element = UpstreamIteration.element(input.getTypeModel(), call.getUnit());
                    if (element != null && element.isExactly(call.getUnit().getStringType())) demand[1] = true;
                }
                if (arrayCandidate != null && sequenceCandidate != null
                        && call.getPrimary() instanceof Tree.BaseTypeExpression construct
                        && construct.getDeclaration() == arrayCandidate.declaration()
                        && CheckedArguments.singleListed(call) instanceof Tree.Expression input
                        && (input.getTypeModel().getSupertype(input.getUnit().getListDeclaration()) != null
                            || receiverOrigins.unproven(input, ScalarLowering.this::ordinaryIterableOrigin) != null)) {
                    var cardinality = input.getUnit().getIterableDeclaration().getDirectMember("size", null, false);
                    selected.add(cardinality);
                    demand[1] = true;
                }
                if (call.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)) {
                    var receiverIdentity = checkedSequenceIdentity(sequenceCandidate, member.getDeclaration());
                    if (receiverIdentity != null && member.getTarget() != null)
                        sequenceIdentityCandidates.put(call, receiverIdentity);
                    var aggregate = checkedSequenceAggregate(sequenceCandidate, member);
                    if (aggregate != null) sequenceAggregateAccesses.put(member, aggregate);
                    var composition = checkedSequenceComposition(sequenceCandidate, member);
                    if (composition != null) sequenceCompositionCandidates.put(call, composition);
                    if (arrayCandidate != null && sequenceCandidate != null
                            && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                            && method.getContainer() == arrayCandidate.declaration() && method.isNative()
                            && !method.isDeclaredVoid() && orderingContract(method) != null
                            && sequenceShape(call.getTypeModel(), sequenceCandidate) != null) {
                        array = arrayCandidate;
                        sequences = sequenceCandidate;
                        arraySequenceStorage = true;
                    }
                    var callback = checkedProjectionCallback(call, member);
                    if (callback != null) {
                        if (arrayCandidate != null && sequenceCandidate != null
                                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                                && method.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function slot
                                && sequenceProjectionResult(slot))
                            queuedListProjections.put(member, method);
                        var input = call.getUnit().getCallableArgumentTypes(callback).getFirst();
                        boolean privateReceiver = privateStreamUse(member, member.getDeclaration(), sourceUnits);
                        if (privateReceiver) privateProjectionCalls.add(call);
                        if (streamPairPositions(input, call.getUnit()) != null || hasEntryOwner(input)
                                || privateReceiver && nonemptyStream(member.getPrimary().getTypeModel().getSupertype(originalIterable)))
                            streamProjectionNullability = true;
                    }
                }
                if (reifiedIterableMembers != null && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                        && publicIterationFormals.get(parameterRead(member.getPrimary())) == UpstreamIteration.PUBLIC_ITERABLE
                        && ReifiedIterableMembers.direct(member) && reifiedIterableMembers.resolve(member.getDeclaration()) != null)
                    publicResultMembers.add(member);
                super.visit(call);
            }
            @Override public void visitAny(Node n) {
                if (initializerModelTuples.contains(n)) {
                    super.visitAny(n);
                    return;
                }
                if (sourceLibrary && publishedProtocols.unaryCallable() && n instanceof Tree.Type syntax
                        && syntax.getTypeModel() != null
                        && syntax.getTypeModel().getDeclaration() == n.getUnit().getCallableDeclaration()) return;
                if (n instanceof Tree.Term term && !libraryUnits.contains(u)) {
                    if (pairStreamType(term.getTypeModel(), n.getUnit())) pairStreams.add(term);
                    if (entryStreamType(term.getTypeModel())) entryStreams.add(term);
                    if (projectedStreamPair(term.getTypeModel(), n.getUnit()) != null) projectedPairs.add(term);
                    if (term instanceof Tree.InvocationExpression call && hasPackedVariadicTail(call))
                        fixedTuples = true;
                }
                if (publicSequences) {
                    switch (n) {
                        case Tree.AttributeDeclaration attribute when attribute.getSpecifierOrInitializerExpression() != null ->
                                publicLiteral(attribute.getSpecifierOrInitializerExpression().getExpression(), attribute.getDeclarationModel().getType());
                        case Tree.MethodDeclaration method when method.getSpecifierExpression() != null ->
                                publicLiteral(method.getSpecifierExpression().getExpression(), method.getDeclarationModel().getType());
                        case Tree.Return returned when returned.getDeclaration() instanceof TypedDeclaration typed ->
                                publicLiteral(returned.getExpression(), typed.getType());
                        case Tree.AssignOp assignment when assignmentDeclaration(assignment.getLeftTerm()) instanceof Value value ->
                                publicLiteral(assignment.getRightTerm(), value.getType());
                        case Tree.SpecifierStatement assignment when !assignment.getRefinement()
                                && assignmentDeclaration(assignment.getBaseMemberExpression()) instanceof Value value ->
                                publicLiteral(assignment.getSpecifierExpression().getExpression(), value.getType());
                        case Tree.ListedArgument argument when argument.getParameter() != null ->
                                publicLiteral(argument.getExpression(), parameterType(argument.getParameter()));
                        case Tree.SpecifiedArgument argument when argument.getParameter() != null ->
                                publicLiteral(argument.getSpecifierExpression().getExpression(), parameterType(argument.getParameter()));
                        default -> {}
                    }
                }
                var tupleType = n instanceof Tree.Term term ? term.getTypeModel()
                        : n instanceof Tree.Type type ? type.getTypeModel() : null;
                if (hasTupleOwner(tupleType, n.getUnit())) {
                    if (originalEntry != null && n instanceof Tree.QualifiedMemberExpression member
                            && member.getDeclaration() == originalEntry.pair().getDeclarationModel())
                        entryPairReads.add(member);
                    if (!(n instanceof Tree.Term term && publicSequenceLiterals.contains(ungroup(term))))
                        fixedTuples = true;
                } else if (optionalFixedPair(optionalTuplePresent(tupleType, n.getUnit()), n.getUnit())) {
                    fixedTuples = true;
                }
                if (n instanceof Tree.QualifiedMemberExpression member && hasTupleOwner(member.getPrimary().getTypeModel(), n.getUnit())) {
                    super.visitAny(n);
                    return;
                }
                Declaration d=n instanceof Tree.StaticMemberOrTypeExpression m?m.getDeclaration()
                    :n instanceof Tree.AnyMethod || n instanceof Tree.AnyAttribute ? ((Tree.Declaration)n).getDeclarationModel()
                    :n instanceof Tree.SpecifierStatement spec && spec.getRefinement() ? spec.getDeclaration():null;
                if (upstreamRuntime && n instanceof Tree.Term term && upstreamEmptyInputs.contains(term)) return;
                if(d!=null) {
                    if (n instanceof Tree.QualifiedMemberExpression member && publishedSequenceProtocol(member.getPrimary().getTypeModel())
                            && publishedProtocolSlot(d) != null) {
                        super.visitAny(n);
                        return;
                    }
                    if (n instanceof Tree.QualifiedMemberExpression view && ReifiedIterableMembers.direct(view)
                            && sequenceViewDeclaration(sequenceCandidate, d) instanceof TypedDeclaration actualView)
                        sequenceViewAccesses.put(view, actualView);
                    boolean materializedOrdering = n instanceof Tree.QualifiedMemberExpression read
                            && ReifiedIterableMembers.direct(read)
                            && d instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                            && orderingSequenceResult(method) && orderingContract(method) != null
                            && sequenceShape(read.getPrimary().getTypeModel(), sequenceCandidate) != null;
                    if (storedSpan != null && sequenceCandidate != null && n instanceof Tree.QualifiedMemberExpression read
                            && ReifiedIterableMembers.direct(read)
                            && d instanceof org.eclipse.ceylon.model.typechecker.model.Function ordered
                            && orderingContract(ordered) != null && orderingSequenceResult(ordered)
                            && receiverOrigins.unproven(read.getPrimary(), ScalarLowering.this::rangeOrderingOrigin) == null) {
                        var actual = sequenceCandidate.sequence().declaration().getMember(d.getName(), null, false);
                        if (actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                                && actual.getRefinedDeclaration() == d.getRefinedDeclaration()
                                && orderingContract(method) != null) {
                            rangeOrderReceivers.add(read.getPrimary());
                            rangeDependencies.add(actual);
                            var root = actual.getRefinedDeclaration();
                            sequenceOrderDefaults.add(root);
                            materializedSequenceSlots.add(root);
                            positionQueries.add(new SequenceQuery(method, QueryReceiver.SEQUENTIAL));
                            array = arrayCandidate;
                            sequences = sequenceCandidate;
                            arraySequenceStorage = true;
                            selected.add(originalIterable.getDirectMember("size", null, false));
                            demand[1] = true;
                        }
                    }
                    if (!materializedOrdering && !(n instanceof Tree.QualifiedMemberExpression ordered
                            && rangeOrderReceivers.contains(ordered.getPrimary()))
                            && !publicResultMembers.contains(n) && privateStreamUse(n, d, sourceUnits)) {
                        selected.add(d.getRefinedDeclaration());
                        recordStreamReceiver(n, d.getRefinedDeclaration());
                    }
                    if (n instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                            && !materializedOrdering && streamMember(d.getRefinedDeclaration())
                            && sequenceShape(member.getPrimary().getTypeModel(), sequenceCandidate) != null
                            && !(upstreamRuntime && UpstreamIteration.stringSequence(member.getPrimary().getTypeModel(), n.getUnit()))) {
                        sequences = sequenceCandidate;
                        selected.add(d.getRefinedDeclaration());
                        sequenceSlots.put(d, d.getRefinedDeclaration());
                    }
                    if (n instanceof Tree.QualifiedMemberExpression member) {
                        var query = sequencePositionQuery(member, sequenceCandidate);
                        if (query != null) {
                            sequences = sequenceCandidate;
                            positionQueries.add(query);
                            if (closedStoredRange(member.getPrimary().getTypeModel())) rangeListQueries.add(query.declaration());
                            sequenceSlots.put(d, d.getRefinedDeclaration());
                        } else if (d instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                                && !sequenceViewAccesses.containsKey(member) && ReifiedIterableMembers.direct(member)
                                && sequenceShape(member.getPrimary().getTypeModel(), sequenceCandidate) instanceof SequenceShape shape
                                && (materializedOrdering || d.getRefinedDeclaration().getContainer() == n.getUnit().getRangedDeclaration()
                                    && integerBounds(method, member.getPrimary().getTypeModel())
                                    || orderingSequenceResult(method) && (integerBounds(method, member.getPrimary().getTypeModel())
                                        || checkedSequencePredicate(method)))) {
                            sequenceSlices.put(member.getPrimary(), new SequenceQuery(method, queryReceiver(shape)));
                        }
                    }
                    if (sequenceCandidate != null && (d == sequenceCandidate.emptyObject().syntax().getDeclarationModel()
                            || d == sequenceCandidate.emptyIterator().syntax().getDeclarationModel()
                                && (publishedProtocols == null || publishedProtocols.singleton(d) == null)
                            || sequenceSlots.containsKey(d))) sequences = sequenceCandidate;
                    if (arrayCandidate != null && (d == arrayCandidate.declaration() || arrayCandidate.ownsMember(d))) {
                        array = arrayCandidate;
                        super.visitAny(n);
                        return;
                    }
                }
                super.visitAny(n);
            }
            private void publicLiteral(Tree.Term term, Type expected) {
                if (term != null && stringSequenceType(expected, term.getUnit())) {
                    var literal = sequenceLiteral(term);
                    if (literal != null) publicSequenceLiterals.add(literal);
                }
            }
            @Override public void visit(Tree.BaseType n) {
                if (n.getDeclarationModel() == originalIterator
                        && !(upstreamRuntime && upstreamIterator(n.getTypeModel(), n.getUnit()))) demand[0] = true;
                if (n.getDeclarationModel() == originalIterable
                        && !publicIterableType(n)) demand[1] = true;
                var arguments = n.getTypeArgumentList();
                if (arguments != null && !arguments.getTypes().isEmpty() && pairStreamType(n.getTypeModel(), n.getUnit()))
                    admitPairStreamLength(arguments.getTypes().getFirst());
                if(arrayCandidate != null && n.getDeclarationModel() == arrayCandidate.declaration()) array = arrayCandidate;
                if (sequenceCandidate != null && sequenceTypeOwner(sequenceCandidate, n.getDeclarationModel())
                        && !publishedSequenceProtocol(n.getTypeModel())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.SequenceEnumeration n) {
                demand[1] = true;
                super.visit(n);
            }
            @Override public void visit(Tree.IterableType n) {
                if (!publicIterableType(n)) demand[1] = true;
                if (n.getElementType() instanceof Tree.SequencedType element && pairStreamType(n.getTypeModel(), n.getUnit()))
                    admitPairStreamLength(element.getType());
                super.visit(n);
            }
            private boolean publicIterableType(Tree.Type n) {
                return upstreamRuntime && (upstreamIterable(n.getTypeModel(), n.getUnit())
                        || !sourceLibrary && !libraryUnits.contains(u)
                            && openUpstreamNonemptyElement(n.getTypeModel(), n.getUnit()) != null);
            }
            private void admitPairStreamLength(Tree.Type element) {
                while (element instanceof Tree.GroupedType group) element = group.getType();
                if (element instanceof Tree.SequenceType sequence && sequence.getLength() != null
                        && streamPairPositions(sequence.getTypeModel(), sequence.getUnit()) != null)
                    pairStreamLengths.add(sequence);
            }
            @Override public void visit(Tree.SequenceType n) {
                if (!publishedSequenceProtocol(n.getTypeModel())) sequences = sequenceCandidate;
                if (n.getLength() != null && sequencePair(n.getTypeModel(), n.getUnit()) == null
                        && !pairStreamLengths.contains(n))
                    diagnostics.add(diagnostic(u.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                            "Fixed-length Tuple syntax requires an admitted pair stream element or a matching sequence-valued pair"));
                super.visit(n);
            }
            @Override public void visit(Tree.TupleType n) {
                if (!initializerModelTuples.contains(n)
                        && !hasTupleOwner(n.getTypeModel(), n.getUnit())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.Tuple n) {
                if (upstreamRuntime && upstreamEmptyInputs.contains(n)) return;
                if (!publicSequenceLiterals.contains(n) && !hasTupleOwner(n.getTypeModel(), n.getUnit())) sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.ListedArgument n) {
                if (upstreamRuntime && n.getParameter() != null) {
                    var term = ungroup(n.getExpression());
                    if (directEmpty(term) && upstreamIterable(parameterType(n.getParameter()), n.getUnit()))
                        upstreamEmptyInputs.add(term);
                }
                super.visit(n);
            }
            @Override public void visit(Tree.Return n) {
                if (upstreamRuntime && !sourceLibrary && !libraryUnits.contains(u) && n.getExpression() != null
                        && n.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f
                        && upstreamRefinementResult(f.getType(), n.getUnit())) {
                    var term = ungroup(n.getExpression());
                    if (directEmpty(term)) upstreamEmptyInputs.add(term);
                }
                super.visit(n);
            }
            @Override public void visit(Tree.IndexExpression n) {
                if (sourceLibrary && publishedProtocols.index(n) != null
                        || upstreamRuntime && !sourceLibrary && !libraryUnits.contains(u) && upstreamIndexKey(n) != null
                        || linkedIndexed(n) || publicSequences && publicStringSequenceIndex(n) || upstreamSliceBounds(n) != null) {
                    super.visit(n);
                    return;
                }
                var type = n.getPrimary().getTypeModel();
                if (sequenceShape(type, sequenceCandidate) != null || listType(type, sequenceCandidate)) {
                    var index = n.getElementOrRange();
                    if (index instanceof Tree.Element) {
                        sequences = sequenceCandidate;
                        selected.add(originalIterable.getDirectMember("getFromFirst", null, false));
                        demand[1] = true;
                    } else if (index instanceof Tree.ElementRange bounds && sequenceShape(type, sequenceCandidate) instanceof SequenceShape shape) {
                        var method = checkedSlice(n, bounds);
                        if (integerBounds(method, type)) sequenceSlices.put(n.getPrimary(), new SequenceQuery(method, queryReceiver(shape)));
                    }
                }
                super.visit(n);
            }
            @Override public void visit(Tree.ImportMemberOrType n) {
                if(!upstreamRuntime && n.getDeclarationModel()==originalIterator)demand[0]=true;
                if(!upstreamRuntime && n.getDeclarationModel()==originalIterable)demand[1]=true;
                if(arrayCandidate != null && n.getDeclarationModel() == arrayCandidate.declaration()) array = arrayCandidate;
                if (sequenceCandidate != null && (sequenceTypeOwner(sequenceCandidate, n.getDeclarationModel())
                        && !(sourceLibrary && publishedProtocols.owner(n.getDeclarationModel()) != null)
                        || n.getDeclarationModel() == sequenceCandidate.emptyObject().syntax().getDeclarationModel()))
                    sequences = sequenceCandidate;
                super.visit(n);
            }
            @Override public void visit(Tree.ForStatement n) {
                var iterator = n.getForClause().getForIterator();
                if (iterator instanceof Tree.PatternIterator pattern && pattern.getPattern() instanceof Tree.TuplePattern)
                    fixedTuples = true;
                var expression = iterator.getSpecifierExpression().getExpression();
                var t = expression.getTypeModel();
                if (t != null && (t.getDeclaration() == originalIterable
                        || t.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class
                        && checked.units().stream().anyMatch(user -> user.compilationUnit().getUnit() == t.getDeclaration().getUnit()))
                        && t.getSupertype(originalIterable) != null
                        && !(upstreamRuntime && upstreamIterationElement(t, n.getUnit()) != null)) demand[1] = true;
                super.visit(n);
            }
        });
        if (!pairStreams.isEmpty()) {
            var checking = originalIterable.getUnit();
            var uses = new SequenceViewUses.BoundedStreamUses(type -> pairStreamType(type, checking),
                    Set.of(originalIterable.getDirectMember("iterator", null, false)),
                    originalIterator.getDirectMember("next", null, false), this::streamScalarRead, Set.of(), Set.of(),
                    value -> value.isActual() && receiverElementResult(value.getRefinedDeclaration()),
                    "A fixed-pair stream requires ordinary traversal, direct iteration, an immutable local or a direct typed helper");
            var proof = new SequenceViewUses(uses, diagnostics);
            proof.allowAppliedFunctions(this::requiresAppliedFunction);
            proof.allowTerminalReceiverCalls(privateProjectionCalls);
            proof.check(checked.units(), pairStreams);
        }
        if (!entryStreams.isEmpty()) {
            var uses = new SequenceViewUses.BoundedStreamUses(this::entryStreamType,
                    Set.of(originalIterable.getDirectMember("iterator", null, false)),
                    originalIterator.getDirectMember("next", null, false), ignored -> false, Set.of(), Set.of(),
                    value -> value.isActual() && receiverElementResult(value.getRefinedDeclaration()),
                    "An Entry stream requires ordinary traversal, direct iteration, an immutable local or a direct typed helper");
            var proof = new SequenceViewUses(uses, diagnostics);
            proof.allowAppliedFunctions(this::requiresAppliedFunction);
            proof.allowTerminalReceiverCalls(privateProjectionCalls);
            proof.check(checked.units(), entryStreams);
        }
        if (!projectedPairs.isEmpty()) checkProjectedPairs(checked.units(), projectedPairs);
        if (fixedTuples || !sequenceTransportOwners.isEmpty()) sequences = sequenceCandidate;
        for (var entry : queuedListProjections.entrySet()) {
            var access = entry.getKey();
            var method = entry.getValue();
            var slot = method.getRefinedDeclaration();
            var declaration = sequenceCandidate.list().declaration().getMember(slot.getName(), null, false);
            if (!(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function nativePath)
                    || nativePath.getRefinedDeclaration() != slot || !sequenceProjectionResult(nativePath)) continue;
            var receiver = access.getPrimary();
            boolean arrayReceiver = receiver.getTypeModel().getDeclaration() == arrayCandidate.declaration();
            var candidate = receiverOrigins.unproven(receiver, this::ordinaryIterableOrigin);
            boolean privateSequence = !arrayReceiver && candidate != null && sequences != null
                    && (privateArraySequenceOrigin(candidate) || materializedArrayOrigin(candidate));
            if (!arrayReceiver && !privateSequence) continue;
            array = arrayCandidate;
            sequences = sequenceCandidate;
            arraySequenceStorage = true;
            indexedListRoots.add(nativePath);
            selected.add(originalIterable.getDirectMember("size", null, false));
            selected.add(originalIterable.getDirectMember("empty", null, false));
            selected.add(originalIterable.getDirectMember("getFromFirst", null, false));
            demand[1] = true;
            if (privateSequence) {
                materializedSequenceSlots.add(slot);
                indexedProjectionSlots.add(slot);
                positionQueries.add(new SequenceQuery(method, QueryReceiver.SEQUENTIAL));
            }
        }
        boolean addedView;
        do {
            addedView = false;
            var compositions = new LinkedHashSet<>(sequenceCompositionCandidates.keySet());
            boolean removed;
            do {
                removed = compositions.removeIf(call -> {
                    var receiver = ((Tree.QualifiedMemberExpression) call.getPrimary()).getPrimary();
                    var input = CheckedArguments.single(call);
                    java.util.function.Predicate<Tree.Term> known = value -> compositions.contains(value)
                            || admittedSequenceViewOrigin(value, sequenceCandidate);
                    return input == null || receiverOrigins.unproven(receiver, known) != null
                            || receiverOrigins.unproven(input, known) != null;
                });
            } while (removed);
            for (var call : compositions) {
                if (arrayCandidate == null || sequenceCompositionCalls.contains(call)) continue;
                var member = (Tree.QualifiedMemberExpression) call.getPrimary();
                var actual = sequenceCompositionCandidates.get(call);
                var slot = actual.getRefinedDeclaration();
                sequenceCompositionCalls.add(call);
                sequenceCompositionSlots.add(slot);
                sequences = sequenceCandidate;
                array = arrayCandidate;
                arraySequenceStorage = true;
                demand[1] = true;
                sequenceViewSeeds.add(actual);
                resolvedSequenceViews.put(slot, actual);
                positionQueries.add(new SequenceQuery(actual, QueryReceiver.EMPTY));
                sequenceSlots.put(member.getDeclaration(), slot);
                addedView = true;
            }
            for (var entry : sequenceIdentityCandidates.entrySet()) {
                var call = entry.getKey();
                if (arrayCandidate == null || checkedSequenceIdentityCalls.contains(call)) continue;
                var member = (Tree.QualifiedMemberExpression) call.getPrimary();
                if (receiverOrigins.unproven(member.getPrimary(), value -> admittedSequenceViewOrigin(value, sequenceCandidate)) != null)
                    continue;
                checkedSequenceIdentityCalls.add(call);
                if (storedSpan != null && rangeViewSource(member.getPrimary(), receiverOrigins)) {
                    rangeDerivedViews.add(call);
                    rangeSequenceSlots.add(entry.getValue().getRefinedDeclaration());
                }
                array = arrayCandidate;
                sequences = sequenceCandidate;
                arraySequenceStorage = true;
                var actual = entry.getValue();
                sequenceViewSeeds.add(actual);
                resolvedSequenceViews.put(actual.getRefinedDeclaration(), actual);
                positionQueries.add(new SequenceQuery(actual, QueryReceiver.EMPTY));
                demand[1] = true;
                addedView = true;
            }
            for (var entry : sequenceViewAccesses.entrySet()) {
                var access = entry.getKey();
                if (arrayCandidate == null || checkedSequenceViews.contains(access)
                        || receiverOrigins.unproven(access.getPrimary(), value ->
                            admittedSequenceViewOrigin(value, sequenceCandidate)) != null) continue;
                checkedSequenceViews.add(access);
                var actual = entry.getValue();
                if (storedSpan != null && rangeViewSource(access.getPrimary(), receiverOrigins)) {
                    rangeDerivedViews.add(access);
                    rangeSequenceSlots.add(actual.getRefinedDeclaration());
                }
                sequenceViewSeeds.add(actual);
                resolvedSequenceViews.put(actual.getRefinedDeclaration(), actual);
                array = arrayCandidate;
                sequences = sequenceCandidate;
                arraySequenceStorage = true;
                positionQueries.add(new SequenceQuery(actual, QueryReceiver.EMPTY));
                demand[1] = true;
                addedView = true;
            }
        } while (addedView);
        if (sequenceCandidate != null && arrayCandidate != null) {
            for (var entry : sequenceAggregateAccesses.entrySet()) {
                var member = entry.getKey();
                if (receiverOrigins.unproven(member.getPrimary(), value ->
                        admittedSequenceViewOrigin(value, sequenceCandidate)) != null) continue;
                var actual = entry.getValue();
                var slot = actual.getRefinedDeclaration();
                sequences = sequenceCandidate;
                array = arrayCandidate;
                arraySequenceStorage = true;
                scopedViewDispatch = true;
                fixedTuples = true;
                demand[1] = true;
                sequenceAggregateSlots.add(slot);
                checkedSequenceAggregateAccesses.add(member);
                if (receiverOrigins.matching(member.getPrimary(), sequenceCompositionCalls::contains) != null)
                    composedViewDispatch = true;
                sequenceViewSeeds.add(actual);
                resolvedSequenceViews.put(slot, actual);
                positionQueries.add(new SequenceQuery(actual, QueryReceiver.EMPTY));
                sequenceSlots.put(member.getDeclaration(), slot);
            }
        }
        if (sequenceCandidate != null && arrayCandidate != null)
            for (var unit : checked.units()) visitDemand(unit, new Visitor() {
                @Override public void visit(Tree.AnnotationList ignored) {}
                @Override public void visit(Tree.QualifiedMemberExpression member) {
                    var declaration = member.getDeclaration();
                    if (ReifiedIterableMembers.direct(member) && declaration != null
                            && declaration.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                            && sequenceProjectionResult(method) && receiverOrigins.matching(member.getPrimary(), ScalarLowering.this::checkedSequenceViewResult) != null
                            && receiverOrigins.unproven(member.getPrimary(), value -> admittedSequenceViewOrigin(value, sequenceCandidate)) == null) {
                        var owner = sequenceCandidate.sequence().declaration();
                        var actual = owner.getMember(method.getName(), null, false);
                        if (actual instanceof org.eclipse.ceylon.model.typechecker.model.Function projection
                                && actual.getRefinedDeclaration() == method && actual.getContainer() == owner
                                && sequenceProjectionResult(projection)) {
                            sequenceViewSeeds.add(actual);
                            var indexed = sequenceCandidate.list().declaration();
                            var cursor = originalIterable.getDirectMember("iterator", null, false);
                            var indexedCursor = indexed.getMember(cursor.getName(), null, false);
                            if (indexedCursor != null && indexedCursor.getRefinedDeclaration() == cursor)
                                indexedListRoots.add(indexedCursor);
                            var indexedProjection = indexed.getMember(method.getName(), null, false);
                            if (indexedProjection instanceof org.eclipse.ceylon.model.typechecker.model.Function nativePath
                                    && nativePath.getRefinedDeclaration() == method && sequenceProjectionResult(nativePath)) {
                                indexedListRoots.add(nativePath);
                                positionQueries.add(new SequenceQuery(method, QueryReceiver.SEQUENTIAL));
                            }
                            selected.add(originalIterable.getDirectMember("size", null, false));
                            selected.add(originalIterable.getDirectMember("empty", null, false));
                            selected.add(originalIterable.getDirectMember("getFromFirst", null, false));
                        }
                    }
                    super.visit(member);
                }
            });
        for (var use : sequenceSlices.entrySet()) {
            if (storedSpan == null || sequences == null
                    || !(use.getValue().declaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    || !integerBounds(method, use.getKey().getTypeModel())
                    || !rangeViewSource(use.getKey(), receiverOrigins)) continue;
            var slot = method.getRefinedDeclaration();
            rangeSequenceSlots.add(slot);
            rangeSequenceSurface = true;
        }
        selectRangeVirtualRefinements(selected);
        if (!sequenceViewSeeds.isEmpty()) selectSequenceDefaultDependencies(selected);
        for (var use : sequenceSlices.entrySet()) {
            if (arrayCandidate == null || sequenceCandidate == null) break;
            var receiver = use.getKey();
            var slot = use.getValue().declaration().getRefinedDeclaration();
            var missing = sequences == null ? receiver : receiverOrigins.unproven(receiver, this::materializedArraySequenceOrigin);
            var view = derivedSequenceView(missing, receiverOrigins, Collections.newSetFromMap(new IdentityHashMap<>()));
            if (!view && !checkedMaterializedDefault(sequenceCandidate, slot, receiver, receiverOrigins)) continue;
            array = arrayCandidate;
            sequences = sequenceCandidate;
            arraySequenceStorage = true;
            demand[1] = true;
            scopedViewDispatch = true;
            if (receiverOrigins.matching(receiver, sequenceCompositionCalls::contains) != null) {
                composedViewDispatch = true;
                requireComposedViewDefault(slot);
            }
            requireViewSlot(slot);
        }
        if (!sequenceViewSeeds.isEmpty()) {
            selectSequenceDefaultDependencies(selected);
            for (var dependency : checkedViewDependencies)
                positionQueries.add(new SequenceQuery(dependency, QueryReceiver.EMPTY));
            selectComputedRangeLoops(checked.executableSpan(), units, selected);
            for (var dependency : scopedViewQueryDependencies) {
                materializedSequenceSlots.add(dependency.getRefinedDeclaration());
                positionQueries.add(new SequenceQuery(dependency, QueryReceiver.SEQUENTIAL));
            }
        }
        if (sequences != null) {
            demand[1] = true;
            var tupleUses = tupleUses();
            if (fixedTuples) {
                selected.addAll(tupleUses.reads().stream().filter(d -> d != null && d.getContainer() == originalIterable).toList());
                var proof = new SequenceViewUses(tupleUses, sequenceSlots, diagnostics);
                proof.allowAppliedFunctions(this::requiresAppliedFunction);
                proof.allowTerminalReceiverCalls(terminalReceiverCalls);
                var materialized = Collections.newSetFromMap(new IdentityHashMap<Tree.Term, Boolean>());
                materialized.addAll(linkedFloatInputs);
                materialized.addAll(linkedInitializerTuples);
                materialized.addAll(nativePredicateTuples);
                materialized.addAll(publicSequenceLiterals);
                proof.allowMaterializedTuples(materialized);
                proof.check(checked.units(), entryPairReads);
                selected.add(originalIterable.getDirectMember("getFromFirst", null, false));

            }
        }
        var checkedBodies = new IdentityHashMap<Declaration, Tree.Declaration>();
        for (var candidate : candidates) {
            sourceUnits.add(candidate.unit().compilationUnit().getUnit());
            if (sourceLibrary && publishedProtocols.owner(candidate.declaration()) != null) continue;
            for (var statement : candidate.syntax().getInterfaceBody().getStatements()) {
                if (statement instanceof Tree.Declaration body && body.getDeclarationModel().isShared())
                    checkedBodies.put(body.getDeclarationModel(), body);
            }
        }
        selectStreamDependencies(selected, checkedBodies, sourceUnits, arrayCandidate, sequenceCandidate,
                availableClasses, sourceClassApplications, units);
        selectRangeVirtualRefinements(selected);
        if (selected.stream().anyMatch(declaration -> declaration instanceof Value value
                && receiverElementResult(value) && openEntryApplication(value.getType().getTypeArgumentList().getFirst())))
            streamProjectionNullability = true;
        if (streamTupleNullability) {
            fixedTuples = true;
            sequences = sequenceCandidate;
            selected.add(originalIterable.getDirectMember("getFromFirst", null, false));
        }
        if (rangeSequenceBridge && sequences != null && arrayCandidate != null) {
            array = arrayCandidate;
            arraySequenceStorage = true;
        }
        if (array != null) {
            demand[1] = true;
            references.put(array.declaration(), ARRAY);
            referenceModels.put(ARRAY, array.declaration());
        }
        for (var declaration : selected) {
            if (!checkedBodies.containsKey(declaration)) continue;
            demand[declaration.getContainer() == originalIterator ? 0 : 1] = true;
        }
        if(demand[1])demand[0]=true;
        for(int i=0;i<2;i++) if(demand[i]) {
            var candidate=candidates.get(i);
            if (sourceLibrary && publishedProtocols.owner(candidate.declaration()) instanceof String published) {
                publishedClassNames.put(candidate.declaration(), published);
                publishedUnits.add(candidate.unit());
            }
            var declared = candidate.syntax().getInterfaceBody().getStatements().stream()
                    .filter(Tree.Declaration.class::isInstance).map(Tree.Declaration.class::cast)
                    .filter(body -> body.getDeclarationModel().isShared()).toList();
            var demanded = declared.stream().filter(body -> body.getDeclarationModel().isFormal()
                    || selected.contains(body.getDeclarationModel())).toList();
            for (var body : demanded) {
                if (body instanceof Tree.AttributeGetterDefinition getter
                        && openElementGetter(getter.getDeclarationModel(), candidate.declaration()))
                    elementAccessRoots.add(getter.getDeclarationModel());
            }
            streamBodies.put(candidate.declaration(), demanded);
            streamMetadata.add(candidate.syntax());
            for (var member : demanded) member.visit(new Visitor() {
                @Override public void visit(Tree.Declaration declaration) {
                    streamMetadata.add(declaration);
                    super.visit(declaration);
                }
            });
            libraryUnits.add(candidate.unit());units.add(candidate.unit());
            var metadata = new HashSet<>(candidate.metadata());
            metadata.addAll(streamMetadata);
            metadata.addAll(checkedStreamSyntax);
            for(var member:streamBodies.get(candidate.declaration()))
                syntax(member, candidate.unit().compilationUnit(), candidate.unit().sourceName(), metadata, unselectedStreamBodies, diagnostics);
        }
        if (sequences != null) {
            if (arraySequenceStorage || streamTupleNullability) indexSequenceSlots(sequences);
            registerSequenceOwners(selected);
            if (!indexedListRoots.isEmpty()) selectIndexedListBodies();
            if (!sequenceSlices.isEmpty()) {
                var origins = new CheckedValueOrigins(checked.units());
                boolean added;
                do {
                    added = false;
                    for (var use : sequenceSlices.entrySet()) {
                        var receiver = use.getKey();
                        if (privateArraySequenceReceivers.contains(receiver)
                                || origins.unproven(receiver, this::privateArraySequenceOrigin) != null) continue;
                        var query = use.getValue();
                        var slot = query.declaration().getRefinedDeclaration();
                        if (!scopedViewDefaults.contains(slot)
                                && (slot.getContainer() != receiver.getUnit().getRangedDeclaration()
                                    && (!(query.declaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                                        || orderingContract(method) == null))) continue;
                        privateArraySequenceReceivers.add(receiver);
                        if (!checkedSequenceViews.isEmpty() && origins.unproven(receiver, this::materializedArraySequenceOrigin) != null)
                            scopedViewDispatch = true;
                        materializedSequenceSlots.add(slot);
                        positionQueries.add(query);
                        positionQueries.add(new SequenceQuery(query.declaration(), QueryReceiver.EMPTY));
                        added = true;
                    }
                } while (added);
            }
            selectSequenceQueries(positionQueries);
            for (var entry : resolvedSequenceViews.entrySet()) {
                var slot = entry.getKey();
                var contract = slot.getContainer() == originalIterable ? (TypedDeclaration) slot : entry.getValue();
                sequenceContracts.put(slot, contract);
                commonSequenceQueries.add(slot);
                sequenceSlots.put(entry.getKey(), entry.getKey());
                sequenceSlots.put(entry.getValue(), entry.getKey());
                for (var access : checkedSequenceViews)
                    if (sequenceViewAccesses.get(access) == entry.getValue())
                        sequenceSlots.put(access.getDeclaration(), entry.getKey());
                for (var call : checkedSequenceIdentityCalls)
                    if (sequenceIdentityCandidates.get(call) == entry.getValue())
                        sequenceSlots.put(((Tree.QualifiedMemberExpression) call.getPrimary()).getDeclaration(), entry.getKey());
            }
        } else sequenceSlots.clear();
        if (languageRuntime == null && !sourceLibrary && !streamTupleNullability && !streamProjectionNullability
                && scopedSequenceClasses.isEmpty() && selected.stream().anyMatch(declaration ->
                    declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method && multipleTypeMember(method)))
            observesPrivateStreamDescriptors = observesOpenStreamDescriptors(units);
    }

    private boolean observesOpenStreamDescriptors(List<CheckedUnit> units) {
        var observers = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var element = originalIterable.getTypeParameters().getFirst();
        var absence = originalIterable.getTypeParameters().getLast();
        for (var body : streamBodies.getOrDefault(originalIterable, List.of())) {
            var declaration = body.getDeclarationModel();
            if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method && sequenceMaterializer(method)) {
                observers.add(declaration.getRefinedDeclaration());
                continue;
            }
            body.visit(new Visitor() {
                @Override public void visit(Tree.IsCondition assertion) {
                    var type = assertion.getType().getTypeModel();
                    if (type != null && (usesElementParameter(type, element) || usesElementParameter(type, absence)))
                        observers.add(declaration.getRefinedDeclaration());
                    super.visit(assertion);
                }
            });
        }
        var proof = new Visitor() {
            boolean needsDescriptor;
            boolean materializingSelf;
            Tree.BaseTypeExpression selfStorage;
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.InvocationExpression call) {
                var savedStorage = selfStorage;
                // Materialization of this owner's elements observes the same receiver as its assertion.
                var input = materializingSelf ? CheckedArguments.singleListed(call) : null;
                if (materializingSelf && array != null && call.getPrimary() instanceof Tree.BaseTypeExpression type
                        && type.getDeclaration() == array.declaration() && input != null
                        && ungroup(input) instanceof Tree.This)
                    selfStorage = type;
                super.visit(call);
                selfStorage = savedStorage;
            }
            @Override public void visit(Tree.BaseTypeExpression type) {
                if (array != null && type.getDeclaration() == array.declaration() && type != selfStorage)
                    needsDescriptor = true;
                super.visit(type);
            }
            @Override public void visit(Tree.BaseMemberExpression member) {
                if (member.getDeclaration() != null && observers.contains(member.getDeclaration().getRefinedDeclaration()))
                    needsDescriptor = true;
                super.visit(member);
            }
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if (member.getDeclaration() != null && observers.contains(member.getDeclaration().getRefinedDeclaration())
                        && !freshListedStream(member.getPrimary())) needsDescriptor = true;
                super.visit(member);
            }
        };
        for (var source : units) {
            if (source.compilationUnit().getUnit() == originalIterable.getUnit()) {
                for (var body : streamBodies.getOrDefault(originalIterable, List.of())) {
                    proof.materializingSelf = body.getDeclarationModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                            && sequenceMaterializer(method);
                    body.visit(proof);
                }
                proof.materializingSelf = false;
            } else visitDemand(source, proof);
            if (proof.needsDescriptor) return true;
        }
        return false;
    }

    private boolean freshListedStream(Tree.Term term) {
        if (!(ungroup(term) instanceof Tree.SequenceEnumeration listed) || listed.getSequencedArgument() == null
                || !listed.getSequencedArgument().getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance))
            return false;
        var application = listed.getTypeModel().getSupertype(originalIterable);
        return application != null && !application.involvesTypeParameters();
    }

    private boolean openElementGetter(Value getter, ClassOrInterface declaration) {
        if (declaration != originalIterable) return false;
        var type = getter.getType().resolveAliases();
        var element = declaration.getTypeParameters().getFirst().getType();
        var absence = declaration.getTypeParameters().getLast().getType();
        return type.isUnion() && type.getCaseTypes().size() == 2
                && type.getCaseTypes().stream().anyMatch(part -> part.isExactly(element))
                && type.getCaseTypes().stream().anyMatch(part -> part.isExactly(absence));
    }

    private Type checkedProjectionCallback(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        if (!(member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || !(method.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function slot)
                || !projectionResult(slot) || method.getFirstParameterList().getParameters().size() != 1
                || member.getTarget() == null || call.getTypeModel().getSupertype(originalIterable) == null)
            return null;
        var argument = CheckedArguments.single(call);
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var expected = member.getTarget().getTypedParameter(formal).getFullType().resolveAliases();
        var checking = call.getUnit();
        return argument != null && expected.getDeclaration() == checking.getCallableDeclaration()
                && checking.getCallableArgumentTypes(expected).size() == 1
                && argument.getTypeModel().isSubtypeOf(expected) ? expected : null;
    }

    private boolean privateStreamUse(Node use, Declaration declaration, Set<Unit> sourceUnits) {
        if (!streamMember(declaration.getRefinedDeclaration())) return false;
        if (privateIndexedRead(declaration)) return true;
        if (use instanceof Tree.QualifiedMemberExpression member) {
            if (!ReifiedIterableMembers.direct(member)) return false;
            var receiver = ungroup(member.getPrimary());
            if (storedSpan != null && checkedRange(storedSpan, receiver.getTypeModel()))
                return hasAppliedClassDispatch(storedSpan.range(), declaration);
            if (receiver.getTypeModel() != null
                    && receiver.getTypeModel().resolveAliases().getDeclaration() instanceof ClassOrInterface model
                    && !hasAppliedClassDispatch(model, declaration)) return false;
            return receiver instanceof Tree.SequenceEnumeration || privateStreamReceiver(receiver.getTypeModel(), use.getUnit(), sourceUnits);
        }
        ClassOrInterface receiver = null;
        if (use instanceof Tree.BaseMemberExpression && use.getScope() != null)
            receiver = ModelUtil.getContainingClassOrInterface(use.getScope());
        else if (declaration.isActual() && declaration.getContainer() instanceof ClassOrInterface container)
            receiver = container;
        return receiver != null && privateStreamReceiver(receiver.getType(), use.getUnit(), sourceUnits);
    }

    private boolean privateIndexedRead(Declaration declaration) {
        return declaration != null && originalIterable != null && originalEntry != null
                && declaration.getRefinedDeclaration() == originalIterable.getDirectMember("indexed", null, false);
    }

    private void recordStreamReceiver(Node use, Declaration slot) {
        if (slot.getContainer() != originalIterable) return;
        Type type = null;
        if (use instanceof Tree.QualifiedMemberExpression member) type = member.getPrimary().getTypeModel();
        else if (use instanceof Tree.BaseMemberExpression && use.getScope() != null) {
            var owner = ModelUtil.getContainingClassOrInterface(use.getScope());
            if (owner != null) type = owner.getType();
        }
        if (type != null) {
            var origin = use instanceof Tree.QualifiedMemberExpression member ? member.getPrimary() : null;
            streamDispatchReceivers.computeIfAbsent(slot, ignored -> new ArrayList<>()).add(new StreamReceiver(type, origin));
        }
        if (use instanceof Tree.QualifiedMemberExpression member
                && slot instanceof org.eclipse.ceylon.model.typechecker.model.Function method && sequenceProjectionResult(method))
            sequenceProjectionReceivers.put(member, method);
    }

    private boolean privateStreamReceiver(Type type, Unit checking, Set<Unit> sourceUnits) {
        if (type == null) return false;
        var receiver = type.resolveAliases();
        var model = receiver.getDeclaration();
        if (model == originalIterator) return !upstreamRuntime || !upstreamIterator(receiver, checking);
        if (model == originalIterable)
            return !upstreamRuntime || !upstreamIterable(receiver, checking)
                    && (sourceLibrary || openUpstreamNonemptyElement(receiver, checking) == null);
        if (!sourceUnits.contains(model.getUnit())) return false;
        if (upstreamRuntime) {
            for (var ancestor = model; ancestor instanceof org.eclipse.ceylon.model.typechecker.model.Class source
                    && sourceUnits.contains(source.getUnit()); ancestor = source.getExtendedType().getDeclaration()) {
                if (checkedUpstreamIterationBase(source, checking) != null) return false;
            }
        }
        return true;
    }

    private void selectStreamDependencies(Set<Declaration> selected, Map<Declaration, Tree.Declaration> bodies,
            Set<Unit> sourceUnits, VerifiedArray arrayCandidate, VerifiedSequences sequenceCandidate,
            Map<Declaration, ClassBody> availableClasses, Map<ClassBody, List<Type>> sourceClassApplications,
            List<CheckedUnit> units) {
        var pending = new ArrayDeque<Tree.Declaration>();
        for (var declaration : selected) {
            var body = bodies.get(declaration);
            if (body != null) pending.addLast(body);
        }
        var deferred = new IdentityHashMap<Tree.Statement, Declaration>();
        var dependencyVisitor = new Visitor() {
            @Override public void visit(Tree.AnnotationList annotations) {
                annotations.visit(new Visitor() {
                    @Override public void visitAny(Node annotation) {
                        checkedStreamSyntax.add(annotation);
                        super.visitAny(annotation);
                    }
                });
            }
            @Override public void visit(Tree.Declaration declaration) {
                if (availableClasses.get(ModelUtil.getContainingClassOrInterface(declaration.getScope())) != null)
                    streamMetadata.add(declaration);
                super.visit(declaration);
            }
            @Override public void visit(Tree.IntersectionType intersection) {
                if (intersection.getTypeModel() != null && (openVirtualAbsence(intersection.getTypeModel(), intersection.getUnit())
                        || openStreamPresent(intersection.getTypeModel(), intersection.getUnit())))
                    checkedStreamSyntax.add(intersection);
                super.visit(intersection);
            }
            @Override public void visit(Tree.ClassBody body) {
                for (var statement : body.getStatements()) {
                    var member = deferredObjectMember(statement);
                    if (member == null) statement.visit(this);
                    else if (!deferred.containsKey(statement)) deferred.put(statement, member.getRefinedDeclaration());
                }
            }
            @Override public void visit(Tree.Tuple tuple) {
                if (openIterableTuple(tuple.getTypeModel(), tuple.getUnit())) streamTupleNullability = true;
                super.visit(tuple);
            }
            @Override public void visit(Tree.InvocationExpression call) {
                if (call.getPrimary() instanceof Tree.BaseTypeExpression target) {
                    var body = availableClasses.get(target.getDeclaration());
                    if (body != null) selectClass(body);
                    if (arrayCandidate != null && target.getDeclaration() == arrayCandidate.declaration())
                        array = arrayCandidate;
                    if (sequenceCandidate != null && target.getDeclaration() == sequenceCandidate.arraySequence().declaration()) {
                        sequences = sequenceCandidate;
                        arraySequenceStorage = true;
                    }
                }
                super.visit(call);
            }
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                if (sequences != null && member instanceof Tree.QualifiedMemberExpression read
                        && read.getPrimary() instanceof Tree.Super && member.getDeclaration() != null
                        && member.getDeclaration().getContainer() == sequences.sequence().declaration()
                        && verifiedSequenceStreamClass(ModelUtil.getContainingClassOrInterface(member.getScope()))
                        && inheritedSequenceDefaults.contains(member.getDeclaration())) {
                    checkedStreamSyntax.add(read.getPrimary());
                }
                demand(member, member.getDeclaration());
                super.visit(member);
            }
            @Override public void visit(Tree.SpecifierStatement refinement) {
                if (refinement.getRefinement()) demand(refinement, refinement.getDeclaration());
                super.visit(refinement);
            }
            private void selectClass(ClassBody body) {
                var model = body.syntax().getDeclarationModel();
                if (streamClassBodies.putIfAbsent(model, body) != null) return;
                if (sourceClassApplications.containsKey(body) && !model.getTypeParameters().isEmpty())
                    selectAppliedClass(body.unit(), body.syntax(), units);
                else {
                    libraryUnits.add(body.unit());
                    selectedOwners.computeIfAbsent(body.unit(), ignored -> Collections.newSetFromMap(new IdentityHashMap<>())).add(body.syntax());
                    if (!units.contains(body.unit())) units.add(body.unit());
                }
                sourceUnits.add(body.syntax().getUnit());
                streamMetadata.add(body.syntax());
                body.syntax().visit(this);
            }
            private void demand(Node use, Declaration declaration) {
                if (declaration == null || !privateStreamUse(use, declaration, sourceUnits)) return;
                var slot = declaration.getRefinedDeclaration();
                recordStreamReceiver(use, slot);
                var body = bodies.get(slot);
                if (body != null && selected.add(slot)) pending.addLast(body);
            }
        };
        var dependencies = dependencyVisitor.setExceptionHandler((e, n) -> { throw new IllegalStateException("Stream body selection failed", e); });
        sourceClassApplications.keySet().forEach(dependencyVisitor::selectClass);
        if (!sequenceCompositionSlots.isEmpty())
            for (var owner : List.of(sequences.sequence(), sequences.empty()))
                for (var statement : sequenceDeclarations(owner)) {
                    var declaration = VerifiedSequences.declaration(statement);
                    if (selectedSequenceBodies.contains(statement)
                            && sequenceCompositionSlots.contains(declaration.getRefinedDeclaration()))
                        statement.visit(dependencies);
                }
        var examined = Collections.newSetFromMap(new IdentityHashMap<Tree.Statement, Boolean>());
        boolean more;
        do {
            while (!pending.isEmpty()) pending.removeFirst().visit(dependencies);
            more = false;
            for (var statement : List.copyOf(deferred.keySet())) {
                var slot = deferred.get(statement);
                var member = VerifiedSequences.declaration(statement);
                var applications = member == null ? null : sourceClassApplications.get(streamClassBodies.get(member.getContainer()));
                boolean sequenceSlot = composedViewDispatch && member != null
                        && verifiedSequenceStreamClass((Declaration) member.getContainer())
                        && (sequenceAggregateSlots.contains(slot) || scopedViewSlots.contains(slot));
                if ((sequenceSlot || selected.contains(slot) && demandedStreamRefinement(slot, applications)
                        || bodies.containsKey(slot) && slot.isFormal()) && examined.add(statement)) {
                    if (sequenceSlot) sequenceSlots.put(member, slot);
                    statement.visit(dependencies);
                    more = true;
                }
            }
        } while (more);
        unselectedStreamBodies.addAll(deferred.keySet());
        unselectedStreamBodies.removeAll(examined);
        for (var body : streamClassBodies.values()) {
            var statements = body.syntax().getClassBody().getStatements().stream()
                    .filter(statement -> !unselectedStreamBodies.contains(statement)).toList();
            appliedClassMembers.put(body.syntax().getDeclarationModel(), statements);
            var metadata = new HashSet<Node>(streamMetadata);
            metadata.addAll(checkedStreamSyntax);
            syntax(body.syntax(), body.unit().compilationUnit(), body.unit().sourceName(), metadata, unselectedStreamBodies, diagnostics);
        }
    }

    private boolean demandedStreamRefinement(Declaration slot, List<Type> applications) {
        var receivers = streamDispatchReceivers.get(slot);
        return applications == null || receivers == null
                || applications.stream().anyMatch(actual -> receivers.stream().anyMatch(receiver -> possibleReceiver(actual, receiver.type())));
    }

    private boolean possibleReceiver(Type actual, Type receiver) {
        var target = receiver.resolveAliases();
        if (!target.involvesTypeParameters()) return actual.isSubtypeOf(target);
        if (target.isUnion()) return target.getCaseTypes().stream().anyMatch(part -> possibleReceiver(actual, part));
        if (target.isIntersection()) return target.getSatisfiedTypes().stream().allMatch(part -> possibleReceiver(actual, part));
        if (target.getDeclaration() instanceof TypeParameter parameter)
            return parameter.getSatisfiedTypes().stream().allMatch(bound -> bound.involvesTypeParameters() || actual.isSubtypeOf(bound));
        var projected = actual.getSupertype(target.getDeclaration());
        if (projected == null) return false;
        for (var parameter : target.getDeclaration().getTypeParameters()) {
            if (parameter.isContravariant() || target.isContravariant(parameter)) continue;
            var given = projected.getTypeArguments().get(parameter);
            var expected = target.getTypeArguments().get(parameter);
            if (given != null && expected != null && !possibleReceiver(given, expected)) return false;
        }
        return true;
    }

    private static Declaration directCallTarget(Tree.Term term) {
        return term instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression target ? target.getDeclaration() : null;
    }

    private SequenceViewUses.TupleUses tupleUses() {
        var reads = new HashSet<Declaration>();
        var checking = sequences.sequence().syntax().getUnit();
        var tuple = checking.getTupleDeclaration();
        reads.add(originalIterable.getDirectMember("getFromFirst", null, false));
        reads.add(originalIterable.getDirectMember("iterator", null, false));
        return new SequenceViewUses.TupleUses(type -> fixedTupleTransportType(type, checking),
                type -> sequencePair(type, checking) != null,
                type -> tupleTransport(type, checking), type -> fixedCallableTuple(type, checking),
                tuple.getDirectMember("rest", null, false),
                reads, this::hasNonemptyVariadicSpread);
    }

    private boolean sequenceTypeOwner(VerifiedSequences candidate, Declaration declaration) {
        return declaration == candidate.sequential().declaration() || declaration == candidate.sequence().declaration()
                || declaration == candidate.empty().declaration();
    }
    private List<VerifiedSequences.Owner> sequenceOwners(VerifiedSequences candidate) {
        var owners = new ArrayList<>(List.of(candidate.sequential(), candidate.sequence(), candidate.empty(), candidate.list(),
                candidate.emptyObject(), candidate.emptyIterator()));
        if (arraySequenceStorage) owners.add(candidate.arraySequence());
        return owners;
    }
    private List<Tree.Statement> sequenceDeclarations(VerifiedSequences.Owner owner) {
        var statements = switch (owner.syntax()) {
            case Tree.InterfaceDefinition declaration -> declaration.getInterfaceBody().getStatements();
            case Tree.ClassDefinition declaration -> declaration.getClassBody().getStatements();
            case Tree.ObjectDefinition declaration -> declaration.getClassBody().getStatements();
            default -> throw new IllegalStateException("Unsupported checked sequence owner");
        };
        return statements.stream().filter(statement -> {
            var declaration = VerifiedSequences.declaration(statement);
            return declaration != null && (declaration.isShared() || inheritedSequenceDefaults.contains(declaration))
                    && declaration.getContainer() == owner.declaration();
        }).toList();
    }

    private enum QueryReceiver { EMPTY, NONEMPTY, SEQUENTIAL }
    private record SequenceQuery(TypedDeclaration declaration, QueryReceiver receiver) {}

    private QueryReceiver queryReceiver(SequenceShape shape) {
        if (shape.element().isNothing()) return QueryReceiver.EMPTY;
        return shape.absence() == StreamAbsence.NONEMPTY ? QueryReceiver.NONEMPTY : QueryReceiver.SEQUENTIAL;
    }

    private SequenceQuery sequencePositionQuery(Tree.QualifiedMemberExpression member, VerifiedSequences candidate) {
        var input = member.getPrimary().getTypeModel();
        var shape = sequenceShape(input, candidate);
        if (candidate != null && shape == null && closedStoredRange(input))
            shape = sequenceShape(input.getSupertype(candidate.sequence().declaration()), candidate);
        if (candidate == null || !ReifiedIterableMembers.direct(member)
                || !(member.getDeclaration() instanceof TypedDeclaration selected)
                || shape == null || upstreamRuntime && UpstreamIteration.stringSequence(input, member.getUnit())) return null;
        var list = candidate.list().declaration();
        var slot = list.getMember(selected.getName(), null, false);
        if (slot instanceof Value value && value.getContainer() == list && !value.isVariable()
                && value.getRefinedDeclaration() == selected.getRefinedDeclaration()
                && value.getType().isExactly(value.getUnit().getOptionalType(value.getUnit().getIntegerType())))
            return new SequenceQuery(value, queryReceiver(shape));
        if (!(slot instanceof org.eclipse.ceylon.model.typechecker.model.Function query) || query.getContainer() != list
                || query.getRefinedDeclaration() != selected.getRefinedDeclaration()
                || !query.getTypeParameters().isEmpty() || query.getParameterLists().size() != 1) return null;
        var parameters = query.getFirstParameterList().getParameters();
        var checking = query.getUnit();
        var element = list.getTypeParameters().getFirst().getType();
        if (parameters.size() != 1 || parameters.getFirst().isDefaulted() || parameters.getFirst().isSequenced()
                || !parameters.getFirst().getType().isExactly(checking.getIntegerType())) return null;
        var result = query.getType();
        return result.isExactly(checking.getBooleanType()) || result.isExactly(checking.getOptionalType(element))
                ? new SequenceQuery(query, queryReceiver(shape)) : null;
    }

    private record SequenceQueryUse(ClassOrInterface receiver, TypedDeclaration target, QueryReceiver surface, boolean concrete) {
        SequenceQueryUse(ClassOrInterface receiver, TypedDeclaration target, QueryReceiver surface) {
            this(receiver, target, surface, false);
        }
    }

    private void selectSequenceQueries(Set<SequenceQuery> queries) {
        if (queries.isEmpty()) return;
        var declarations = new IdentityHashMap<Declaration, Tree.Statement>();
        for (var candidate : sequenceOwners) for (var body : sequenceDeclarations(candidate))
            declarations.put(VerifiedSequences.declaration(body), body);
        var receivers = new ArrayList<ClassOrInterface>();
        receivers.add(sequences.empty().declaration());
        if (arraySequenceStorage) receivers.add(sequences.arraySequence().declaration());
        if (fixedTuples || !arraySequenceStorage) receivers.add(sequences.sequence().declaration());
        var seen = new HashSet<SequenceQueryUse>();
        var pending = new ArrayDeque<SequenceQueryUse>();
        for (var query : queries) {
            if (!materializedSequenceSlots.contains(query.declaration().getRefinedDeclaration())) {
                enqueueSequenceQuery(query, receivers, pending);
                continue;
            }
            for (var receiver : receivers) {
                if (receiver == sequences.sequence().declaration()) continue;
                var surface = receiver == sequences.empty().declaration() ? QueryReceiver.EMPTY : QueryReceiver.NONEMPTY;
                if (query.receiver() == QueryReceiver.SEQUENTIAL || query.receiver() == surface)
                    pending.addLast(new SequenceQueryUse(receiver, query.declaration(), surface, true));
            }
        }
        while (!pending.isEmpty()) {
            var use = pending.removeFirst();
            var slot = use.target().getRefinedDeclaration();
            if (!seen.add(new SequenceQueryUse(use.receiver(), (TypedDeclaration) slot, use.surface(), use.concrete()))) continue;
            var list = sequences.list().declaration();
            var contract = list.getMember(slot.getName(), null, false);
            if (!(contract instanceof TypedDeclaration typed) || typed.getRefinedDeclaration() != slot) contract = use.target();
            sequenceContracts.putIfAbsent(slot, (TypedDeclaration) contract);
            if (use.surface() == QueryReceiver.SEQUENTIAL) commonSequenceQueries.add(slot);
            else if (use.surface() == QueryReceiver.NONEMPTY) nonemptySequenceQueries.add(slot);
            sequenceSlots.put(use.target(), slot);
            sequenceSlots.put(contract, slot);
            var refinement = use.receiver().getMember(slot.getName(), null, false);
            if (refinement == null || refinement.getRefinedDeclaration() != slot) continue;
            var body = declarations.get(refinement);
            if (body == null || refinement.isFormal()) continue;
            sequenceSlots.put(refinement, slot);
            sequenceQueryBodies.computeIfAbsent(refinement, ignored -> EnumSet.noneOf(QueryReceiver.class)).add(use.surface());
            selectSequenceBody(body);
            body.visit(new Visitor() {
                @Override public void visit(Tree.AnnotationList annotations) {}
                @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                    var target = member.getDeclaration();
                    if (target instanceof TypedDeclaration typed && target.isShared() && target.isClassOrInterfaceMember()
                            && use.receiver().inherits((ClassOrInterface) target.getContainer())
                            && (member instanceof Tree.BaseMemberExpression
                                || member instanceof Tree.QualifiedMemberExpression access && ungroup(access.getPrimary()) instanceof Tree.This))
                        if (use.concrete()) pending.addLast(new SequenceQueryUse(use.receiver(), typed, use.surface(), true));
                        else enqueueSequenceQuery(new SequenceQuery(typed, use.surface()), receivers, pending);
                    super.visit(member);
                }
            }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Sequence query selection failed", e); }));
        }
    }

    private void enqueueSequenceQuery(SequenceQuery query, List<ClassOrInterface> receivers, Deque<SequenceQueryUse> pending) {
        for (var receiver : receivers) {
            boolean empty = receiver == sequences.empty().declaration();
            if (query.receiver() == QueryReceiver.SEQUENTIAL || empty == (query.receiver() == QueryReceiver.EMPTY))
                pending.addLast(new SequenceQueryUse(receiver, query.declaration(), query.receiver()));
        }
    }

    private boolean nonemptyOnlyQuery(Declaration slot) {
        return nonemptySequenceQueries.contains(slot) && !commonSequenceQueries.contains(slot);
    }

    private boolean sharedSequenceBody(Tree.Statement body) {
        var demand = sequenceQueryBodies.get(VerifiedSequences.declaration(body));
        return demand == null || demand.contains(QueryReceiver.SEQUENTIAL);
    }

    private boolean localSequenceBody(Tree.Statement body, QueryReceiver receiver) {
        var demand = sequenceQueryBodies.get(VerifiedSequences.declaration(body));
        return demand != null && demand.contains(receiver) && !demand.contains(QueryReceiver.SEQUENTIAL);
    }

    private void indexSequenceSlots(VerifiedSequences candidate) {
        var storage = new HashSet<>(List.of(originalIterable.getDirectMember("getFromFirst", null, false),
                originalIterable.getDirectMember("iterator", null, false)));
        if (arraySequenceStorage) for (var member : originalIterable.getMembers()) {
            if (member instanceof org.eclipse.ceylon.model.typechecker.model.Function method && sequenceMaterializer(method)
                    || member instanceof Value value && (value.getType().isExactly(value.getUnit().getBooleanType())
                        || value.getType().isExactly(value.getUnit().getIntegerType()))) storage.add(member);
        }
        for (var owner : sequenceOwners(candidate)) {
            for (var declaration : sequenceDeclarations(owner)) {
                var member = VerifiedSequences.declaration(declaration);
                var root = member.getRefinedDeclaration();

                if (root.getContainer() == originalIterator || storage.contains(root)
                        || owner == candidate.arraySequence() && array != null && arraySequenceDelegate(declaration)
                        || owner == candidate.empty() && (receiverElementResult(root)
                            || root instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                                && (multipleTypeMember(method) || projectionResult(method))))
                    sequenceSlots.put(member, root);
            }
        }
    }

    private void registerSequenceOwners(Set<Declaration> selected) {
        sequenceOwners.addAll(sequenceOwners(sequences));
        sequenceOwners.forEach(candidate -> libraryUnits.add(candidate.unit()));
        for (var sequenceOwner : List.of(sequences.sequential(),sequences.sequence(),sequences.empty(),sequences.list()))
            references.put(sequenceOwner.declaration(), SEQUENTIAL);
        referenceModels.put(SEQUENTIAL, sequences.sequential().declaration());
        references.put(sequences.emptyObject().declaration(), EMPTY_SEQUENCE);
        references.put(sequences.emptyIterator().declaration(), EMPTY_ITERATOR);
        referenceModels.put(EMPTY_SEQUENCE, sequences.emptyObject().declaration());
        referenceModels.put(EMPTY_ITERATOR, sequences.emptyIterator().declaration());
        if (arraySequenceStorage) {
            var model = sequences.arraySequence().declaration();
            var carrier = new Reference("$t" + references.size());
            references.put(model, carrier);
            referenceModels.put(carrier, model);
            streamMetadata.add(sequences.arraySequence().syntax());
        }
        for (var candidate : sequenceOwners) for (var body : sequenceDeclarations(candidate)) {
            var declaration = VerifiedSequences.declaration(body);
            if (!declaration.isFormal() && candidate != sequences.empty() && candidate != sequences.emptyIterator()
                    && !(arraySequenceStorage && (candidate == sequences.sequence()
                        || candidate == sequences.sequential() || candidate == sequences.arraySequence()))) continue;
            var root = sequenceSlots.get(declaration);
            if (body instanceof Tree.AttributeDeclaration attribute && attribute.getSpecifierOrInitializerExpression() == null)
                continue;
            if (candidate == sequences.arraySequence() && !arraySequenceDelegate(body)) continue;
            if (indexedProjectionSlots.contains(root) && candidate == sequences.sequence()) continue;
            if (selected.contains(root) || streamBodies.values().stream().flatMap(Collection::stream)
                    .anyMatch(node -> node.getDeclarationModel() == root)) {
                selectSequenceBody(body);
            }
        }
    }

    private void selectIndexedListBodies() {
        var list = sequences.list();
        var bodies = new IdentityHashMap<Declaration, Tree.Statement>();
        for (var body : ((Tree.InterfaceDefinition) list.syntax()).getInterfaceBody().getStatements()) {
            var declaration = VerifiedSequences.declaration(body);
            if (declaration != null) bodies.put(declaration, body);
        }
        var pending = new ArrayDeque<Declaration>(indexedListRoots);
        var iterator = originalIterable.getDirectMember("iterator", null, false);
        var actual = list.declaration().getMember(iterator.getName(), null, false);
        if (actual != null && actual.getRefinedDeclaration() == iterator) pending.add(actual);
        var demand = new Visitor() {
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.ObjectDefinition object) {
                for (var body : object.getClassBody().getStatements())
                    if (deferredObjectMember(body) == null) body.visit(this);
            }
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                var declaration = member.getDeclaration();
                if (declaration != null) {
                    var slot = declaration.getRefinedDeclaration();
                    if (streamScalarSlot(slot) || elementAccessRoots.contains(slot)) sequenceSlots.put(declaration, slot);
                    else if (bodies.containsKey(declaration)) pending.add(declaration);
                }
                super.visit(member);
            }
        };
        while (!pending.isEmpty()) {
            var member = pending.removeFirst();
            if (!indexedListBodies.add(member)) continue;
            var body = bodies.get(member);
            if (body == null || member.isFormal()) continue;
            inheritedSequenceDefaults.add(member);
            var slot = member.getRefinedDeclaration();
            sequenceSlots.put(member, slot);
            sequenceSlots.put(slot, slot);
            selectSequenceBody(body);
            body.visit(demand);
        }
        references.put(list.declaration(), INDEXED_LIST);
        referenceModels.put(INDEXED_LIST, list.declaration());
    }

    private void selectSequenceBody(Tree.Statement body) {
        if (!selectedSequenceBodies.add(body)) return;
        body.visit(new Visitor() {
            @Override public void visit(Tree.Declaration declaration) {
                streamMetadata.add(declaration);
                super.visit(declaration);
            }
        });
    }

    private boolean sequenceMaterializer(org.eclipse.ceylon.model.typechecker.model.Function method) {
        return sequences != null && method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1
                && sequenceShape(method.getType()) != null && (method.getFirstParameterList().getParameters().isEmpty() || elementPredicateResult(method));
    }

    private boolean elementPredicateResult(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (originalIterable == null || method.getContainer() != originalIterable
                || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || method.getFirstParameterList().getParameters().size() != 1) return false;
        var unit = method.getUnit();
        var element = originalIterable.getTypeParameters().getFirst().getType();
        var result = method.getType().getSupertype(originalIterable);
        if (result == null || !element.isExactly(result.getTypeArgumentList().getFirst())) return false;
        var formal = method.getFirstParameterList().getParameters().getFirst();
        if (formal.isDefaulted() || formal.isSequenced()) return false;
        var input = parameterType(formal);
        if (input.getDeclaration() != unit.getCallableDeclaration()) return false;
        var parameters = unit.getCallableArgumentTypes(input);
        return parameters.size() == 1 && parameters.getFirst().isExactly(element)
                && unit.getCallableReturnType(input).isExactly(unit.getBooleanType());
    }

    private boolean sequenceStorageClass(Declaration model) {
        return arraySequenceStorage && model instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && sequenceOwner(model) && sequenceShape(klass.getType()) != null;
    }

    private static final Reference INDEXED_LIST = new Reference("$indexedList");
    private final Set<Declaration> indexedListRoots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> indexedProjectionSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Tree.QualifiedMemberExpression, org.eclipse.ceylon.model.typechecker.model.Function> queuedListProjections =
            new LinkedHashMap<>();
    private final Set<Declaration> indexedListBodies = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean ordinaryIterableOrigin(Tree.Term value) {
        return value instanceof Tree.SequenceEnumeration && value.getTypeModel().getSupertype(value.getUnit().getListDeclaration()) == null
                || value instanceof Tree.ObjectExpression object
                    && object.getAnonymousClass().getType().getSupertype(value.getUnit().getListDeclaration()) == null;
    }

    private final Set<Tree.Term> rangeOrderReceivers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> sequenceOrderDefaults = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> sequenceViewSeeds = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Tree.QualifiedMemberExpression, TypedDeclaration> sequenceViewAccesses = new LinkedHashMap<>();
    private final Set<Tree.QualifiedMemberExpression> checkedSequenceViews = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, TypedDeclaration> resolvedSequenceViews = new LinkedHashMap<>();
    private final Map<Tree.InvocationExpression, TypedDeclaration> sequenceIdentityCandidates = new LinkedHashMap<>();
    private final Set<Tree.InvocationExpression> checkedSequenceIdentityCalls = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean admittedSequenceViewOrigin(Tree.Term value, VerifiedSequences verified) {
        return emptySequenceType(value.getTypeModel(), verified)
                || materializedArrayOrigin(value, true) || checkedSequenceViewResult(value)
                || linkedSequenceOrigin(value)
                || materializedDerivedProjection(value, verified)
                || checkedSequenceIdentityCalls.contains(value) || storedSpan != null && rangeOrderingOrigin(value);
    }

    private boolean materializedDerivedProjection(Tree.Term term, VerifiedSequences verified) {
        if (sourceValueOrigins == null || !(term instanceof Tree.InvocationExpression call)
                || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression read)
                || !ReifiedIterableMembers.direct(read)
                || !(read.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || !(method.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function slot)
                || !sequenceProjectionResult(slot)) return false;
        var owner = verified.sequence().declaration();
        var actual = owner.getMember(slot.getName(), null, false);
        if (!(actual instanceof org.eclipse.ceylon.model.typechecker.model.Function body)
                || body.getContainer() != owner || body.getRefinedDeclaration() != slot
                || !sequenceProjectionResult(body)
                || sourceValueOrigins.matching(read.getPrimary(), this::checkedSequenceViewResult) == null) return false;
        return sourceValueOrigins.unproven(read.getPrimary(), origin -> emptySequenceType(origin.getTypeModel(), verified)
                || materializedArrayOrigin(origin, true) || checkedSequenceViewResult(origin)) == null;
    }

    private TypedDeclaration checkedSequenceIdentity(VerifiedSequences verified, Declaration use) {
        if (verified == null || !(use instanceof org.eclipse.ceylon.model.typechecker.model.Function)) return null;
        TypedDeclaration selected = null;
        for (var owner : List.of(verified.sequence(), verified.empty())) {
            var actual = owner.declaration().getMember(use.getName(), null, false);
            if (!(actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    || actual.getRefinedDeclaration() != use.getRefinedDeclaration()
                    || actual.getContainer() != owner.declaration() || !actual.isActual()
                    || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                    || !method.getFirstParameterList().getParameters().isEmpty() || !orderingSequenceResult(method)) return null;
            boolean body = sequenceDeclarations(owner).stream().anyMatch(statement ->
                    VerifiedSequences.declaration(statement) == actual && statement instanceof Tree.MethodDeclaration declaration
                        && declaration.getSpecifierExpression() != null
                        && ungroup(declaration.getSpecifierExpression().getExpression()) instanceof Tree.This);
            if (!body) return null;
            if (selected == null) selected = method;
        }
        return selected;
    }

    private boolean checkedSequenceViewResult(Tree.Term value) {
        if (value instanceof Tree.QualifiedMemberExpression member)
            return member.getDeclaration() instanceof Value && checkedSequenceViews.contains(member);
        if (!(value instanceof Tree.InvocationExpression call)) return false;
        if (sequenceCompositionCalls.contains(call)) return true;
        if (call.getPrimary() instanceof Tree.QualifiedMemberExpression member && checkedSequenceViews.contains(member))
            return true;
        return sourceValueOrigins != null && !checkedSequenceViews.isEmpty()
                && sourceValueOrigins.unproven(call.getPrimary(), leaf ->
                    leaf instanceof Tree.QualifiedMemberExpression access
                        && access.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                        && checkedSequenceViews.contains(access)) == null;
    }

    private TypedDeclaration sequenceViewDeclaration(VerifiedSequences verified, Declaration use) {
        if (verified == null || !(use instanceof TypedDeclaration selected) || selected.isVariable()) return null;
        var owner = verified.sequence();
        var value = owner.declaration().getMember(selected.getName(), null, false);
        if (!(value instanceof TypedDeclaration actual) || actual.getRefinedDeclaration() != use.getRefinedDeclaration()
                || actual.getContainer() != owner.declaration() || !actual.isActual() || actual.isFormal()
                || actual.getType().getSupertype(actual.getUnit().getSequentialDeclaration()) == null
                || actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && !integerBounds(method, owner.declaration().getType())) return null;
        var indexed = ((Tree.InterfaceDefinition) owner.syntax()).getInterfaceBody().getStatements();
        var body = indexed.stream().filter(statement -> VerifiedSequences.declaration(statement) == actual)
                .findFirst().orElse(null);
        if (body == null) return null;
        boolean[] constructs = {false};
        body.visit(new Visitor() {
            @Override public void visit(Tree.BaseTypeExpression construction) {
                var target = construction.getDeclaration();
                if (target instanceof org.eclipse.ceylon.model.typechecker.model.Class nested
                        && nested.getContainer() == owner.declaration() && nested.getParameterList() != null
                        && nested.inherits(owner.declaration())) constructs[0] = true;
                super.visit(construction);
            }
        });
        return constructs[0] ? actual : null;
    }

    private boolean checkedSequencePredicate(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || method.getFirstParameterList().getParameters().size() != 1
                || !(method.getContainer() instanceof ClassOrInterface owner)) return false;
        var formal = method.getFirstParameterList().getParameters().getFirst();
        if (formal.isDefaulted() || formal.isSequenced()) return false;
        var type = parameterType(formal);
        var checking = method.getUnit();
        var input = owner.getType().getSupertype(checking.getListDeclaration());
        var result = method.getType().getSupertype(checking.getListDeclaration());
        if (input == null || result == null || type.getDeclaration() != checking.getCallableDeclaration()
                || !checking.getCallableReturnType(type).isExactly(checking.getBooleanType())) return false;
        var element = input.getTypeArgumentList().getFirst();
        var positions = checking.getCallableArgumentTypes(type);
        return element.isExactly(result.getTypeArgumentList().getFirst()) && positions.size() == 1
                && positions.getFirst().isExactly(checking.getDefiniteType(element));
    }

    private boolean rangeOrderingOrigin(Tree.Term value) {
        var type = value.getTypeModel();
        if (checkedRange(storedSpan, type)) return true;
        if (value instanceof Tree.IndexExpression index && index.getElementOrRange() instanceof Tree.ElementRange bounds
                && checkedRange(storedSpan, index.getPrimary().getTypeModel()))
            return checkedSlice(index, bounds) != null;
        if (value instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && ReifiedIterableMembers.direct(member) && checkedRange(storedSpan, member.getPrimary().getTypeModel())
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
            return method.getRefinedDeclaration().getContainer() == value.getUnit().getRangedDeclaration()
                    && integerBounds(method, member.getPrimary().getTypeModel());
        return false;
    }

    private Type arrayOrderingSignature(Declaration candidate) {
        if (array == null || !(candidate instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != array.declaration() || !method.isNative()) return null;
        return method.isDeclaredVoid() || orderingSequenceResult(method) ? orderingContract(method) : null;
    }

    private boolean orderingSequenceResult(org.eclipse.ceylon.model.typechecker.model.Function method) {
        return !method.isDeclaredVoid() && method.getType() != null
                && !hasTupleOwner(method.getType(), method.getUnit())
                && method.getType().getSupertype(method.getUnit().getSequentialDeclaration()) != null;
    }

    private Type orderingContract(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!method.isShared() || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || method.getFirstParameterList().getParameters().size() != 1
                || !(method.getContainer() instanceof ClassOrInterface owner)
                || owner.getTypeParameters().isEmpty()) return null;
        var unit = method.getUnit();
        var formal = method.getFirstParameterList().getParameters().getFirst();
        if (formal.isDefaulted() || formal.isSequenced()) return null;
        var callback = parameterType(formal);
        if (callback.getDeclaration() != unit.getCallableDeclaration()) return null;
        var inputs = unit.getCallableArgumentTypes(callback);
        var result = unit.getCallableReturnType(callback);
        var element = owner.getTypeParameters().getFirst().getType();
        if (inputs.size() != 2 || !inputs.stream().allMatch(input -> input.isExactly(element))
                || result.getDeclaration() != unit.getLanguageModuleDeclaration("Comparison")) return null;
        return callback;
    }

    private boolean checkedArrayElementRead(Declaration candidate) {
        if (array == null || !(candidate instanceof Value value) || candidate.getContainer() != array.declaration()
                || !candidate.isNative() || !candidate.isShared() || value.isVariable()) return false;
        var element = array.declaration().getTypeParameters().getFirst().getType();
        return value.getType().isExactly(value.getUnit().getOptionalType(element));
    }

    private Reference sequenceSlotCarrier(Declaration slot) {
        return materializedSequenceSlots.contains(slot) && !sequenceOrderDefaults.contains(slot)
                ? new Reference("$sequenceSlot" + bind(slot)) : SEQUENTIAL;
    }

    private List<Reference> sequenceSlotCarriers(Collection<Declaration> slots) {
        return slots.stream().sorted(Comparator.comparing(Declaration::getQualifiedNameString))
                .map(this::sequenceSlotCarrier).filter(carrier -> !carrier.equals(SEQUENTIAL)).distinct().toList();
    }
    private final Set<Tree.Term> privateArraySequenceReceivers = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean scopedViewDispatch;
    private boolean rangeSequenceSurface;
    private final Map<Tree.QualifiedMemberExpression, org.eclipse.ceylon.model.typechecker.model.Function>
            sequenceAggregateAccesses = new LinkedHashMap<>();
    private final Set<Declaration> sequenceAggregateSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.QualifiedMemberExpression> checkedSequenceAggregateAccesses =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Tree.InvocationExpression, org.eclipse.ceylon.model.typechecker.model.Function>
            sequenceCompositionCandidates = new LinkedHashMap<>();
    private final Set<Tree.InvocationExpression> sequenceCompositionCalls = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> sequenceCompositionSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean composedViewDispatch;
    private final Set<TypedDeclaration> checkedViewDependencies = new LinkedHashSet<>();
    private final Set<Tree.Term> rangeDerivedViews = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> rangeSequenceSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> rangeListQueries = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> scopedViewDefaults = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> scopedViewSlots = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<org.eclipse.ceylon.model.typechecker.model.Function> scopedViewQueryDependencies = new LinkedHashSet<>();

    private boolean checkedMaterializedDefault(VerifiedSequences verified, Declaration slot,
            Tree.Term receiver, CheckedValueOrigins origins) {
        var scope = verified.sequential().declaration();
        var actual = scope.getMember(slot.getName(), null, false);
        if (!(actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || actual.getRefinedDeclaration() != slot || actual.getContainer() != scope || actual.isFormal()
                || !orderingSequenceResult(method)
                || !integerBounds(method, scope.getType()) && !checkedSequencePredicate(method)) return false;
        return origins.unproven(receiver, value -> emptySequenceType(value.getTypeModel(), verified)
                || materializedArrayOrigin(value, true)) == null;
    }

    private boolean derivedSequenceView(Tree.Term value, CheckedValueOrigins origins, Set<Tree.Term> visited) {
        if (checkedSequenceViewResult(value)) return true;
        if (value instanceof Tree.IndexExpression index && visited.add(index)
                && index.getElementOrRange() instanceof Tree.ElementRange bounds && checkedSlice(index, bounds) != null)
            return derivedSequenceView(origins.unproven(index.getPrimary(), this::materializedArraySequenceOrigin), origins, visited);
        return false;
    }

    private void requireComposedViewDefault(Declaration slot) {
        var owner = sequences.sequence().declaration();
        var body = owner.getMember(slot.getName(), null, false);
        if (body != null && body.getContainer() == owner && body.getRefinedDeclaration() == slot && !body.isFormal()) {
            sequenceViewSeeds.add(body);
            scopedViewDefaults.add(slot);
        }
    }

    private void requireViewSlot(Declaration slot) {

        var sequence = sequences.sequence().declaration();
        scopedViewSlots.add(slot);
        var implementations = new ArrayList<ClassOrInterface>();
        implementations.add(sequences.arraySequence().declaration());
        scopedSequenceClasses.keySet().forEach(owner -> implementations.add((ClassOrInterface) owner));
        boolean inherited = implementations.stream().map(owner -> owner.getMember(slot.getName(), null, false))
                .anyMatch(member -> member != null && member.getRefinedDeclaration() == slot
                        && (member.getContainer() == sequence || member.getContainer() == sequences.sequential().declaration()));
        if (!inherited) return;
        var body = sequence.getMember(slot.getName(), null, false);
        if (body == null || body.isFormal() || body.getRefinedDeclaration() != slot) return;
        sequenceViewSeeds.add(body);
        scopedViewDefaults.add(slot);
    }

    private boolean privateArraySequenceOrigin(Tree.Term value) {
        return checkedSequenceViewResult(value) || checkedSequenceIdentityCalls.contains(value)
                || materializedArraySequenceOrigin(value)
                || rangeSequenceSurface && rangeOrderingOrigin(value);
    }

    private boolean rangeViewSource(Tree.Term receiver, CheckedValueOrigins origins) {
        return origins.matching(receiver, value -> rangeDerivedViews.contains(value) || rangeOrderingOrigin(value)) != null
                && origins.unproven(receiver, value -> materializedArraySequenceOrigin(value) || rangeOrderingOrigin(value)
                    || checkedSequenceViewResult(value) || checkedSequenceIdentityCalls.contains(value)) == null;
    }

    private boolean materializedArraySequenceOrigin(Tree.Term value) {
        var type = value.getTypeModel();
        if (type == null) return false;
        if (emptySequenceType(type, sequences)) return true;
        if (!arraySequenceStorage) return false;
        if (type.getDeclaration() == sequences.arraySequence().declaration()) return true;
        if (value instanceof Tree.IndexExpression index && index.getElementOrRange() instanceof Tree.ElementRange
                && privateArraySequenceReceivers.contains(index.getPrimary())) return true;
        if (!(value instanceof Tree.InvocationExpression call)
                || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !ReifiedIterableMembers.direct(member)
                || !(member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)) return false;
        if (orderingSequenceResult(method) && arrayOrderingSignature(method) != null) return true;
        if (privateArraySequenceReceivers.contains(member.getPrimary())
                && materializedSequenceSlots.contains(method.getRefinedDeclaration())) return true;
        return materializedArrayOrigin(value);
    }

    private boolean materializedArrayOrigin(Tree.Term value) {
        return materializedArrayOrigin(value, false);
    }

    private boolean materializedArrayOrigin(Tree.Term value, boolean checkingView) {
        if (!(value instanceof Tree.InvocationExpression call)
                || !(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !ReifiedIterableMembers.direct(member)
                || !(member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != originalIterable || !method.getFirstParameterList().getParameters().isEmpty()
                || !(checkingView ? method.getType().getSupertype(method.getUnit().getSequentialDeclaration()) != null
                    : sequenceMaterializer(method))) return false;
        return ungroup(member.getPrimary()) instanceof Tree.SequenceEnumeration source && source.getSequencedArgument() != null
                && source.getSequencedArgument().getPositionalArguments().stream().allMatch(argument ->
                    argument instanceof Tree.ListedArgument || checkingView && argument instanceof Tree.Comprehension)
                && !(upstreamApplication() && publishedSequenceProtocol(value.getTypeModel()));
    }

    private final Set<Declaration> materializedSequenceSlots = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean integerBounds(org.eclipse.ceylon.model.typechecker.model.Function method, Type receiver) {
        if (method == null || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1) return false;
        var parameters = method.getFirstParameterList().getParameters();
        var target = receiver.getTypedMember(method, List.of());
        return !parameters.isEmpty() && parameters.size() <= 2 && parameters.stream().allMatch(formal -> !formal.isDefaulted()
                && !formal.isSequenced() && target.getTypedParameter(formal).getType().isExactly(method.getUnit().getIntegerType()));
    }


    private boolean checkedArraySlice(Declaration declaration) {
        if (array == null || !(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != array.declaration() || !method.isNative() || !method.isShared()
                || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || !method.getType().isExactly(array.declaration().getType())) return false;
        var parameters = method.getFirstParameterList().getParameters();
        var target = array.declaration().getType().getTypedMember(method, List.of());
        return !parameters.isEmpty() && parameters.size() <= 2 && parameters.stream().allMatch(formal -> !formal.isDefaulted()
                && !formal.isSequenced() && target.getTypedParameter(formal).getType().isExactly(method.getUnit().getIntegerType()));
    }

    private boolean checkedArrayPredicate(Declaration declaration) {
        if (array == null || !(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != array.declaration() || !method.isNative() || !method.isShared()
                || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || method.getFirstParameterList().getParameters().size() != 1) return false;
        var checking = method.getUnit();
        var element = array.declaration().getTypeParameters().getFirst().getType();
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var type = parameterType(formal);
        if (formal.isDefaulted() || formal.isSequenced() || type.getDeclaration() != checking.getCallableDeclaration()) return false;
        var inputs = checking.getCallableArgumentTypes(type);
        return method.getType().isExactly(checking.getOptionalType(element)) && inputs.size() == 1
                && inputs.getFirst().isExactly(checking.getDefiniteType(element))
                && checking.getCallableReturnType(type).isExactly(checking.getBooleanType());
    }

    private boolean arraySequenceDelegate(Tree.Statement body) {
        if (!sequenceViewSeeds.isEmpty() && body instanceof Tree.AttributeGetterDefinition getter) {
            boolean[] reads = {false};
            getter.getBlock().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression read) {
                    if (checkedArrayElementRead(read.getDeclaration())) reads[0] = true;
                    super.visit(read);
                }
            });
            return reads[0];
        }
        if (!(body instanceof Tree.SpecifierStatement specifier)) return false;
        var term = ungroup(specifier.getSpecifierExpression().getExpression());
        var member = term instanceof Tree.InvocationExpression call ? call.getPrimary() : term;
        return member instanceof Tree.QualifiedMemberExpression read
                && (array.ownsMember(read.getDeclaration()) || read.getDeclaration() == array.indexedRead()
                    || checkedArrayPredicate(read.getDeclaration()));
    }
    private void registerSequenceMembers() {
        if (sequences == null) return;
        for (var slot : sequenceContracts.keySet()) {
            members.add(slot);
            memberRoots.putIfAbsent(slot, slot);
        }
        var demandedSlots = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var body : selectedSequenceBodies) demandedSlots.add(sequenceSlots.get(VerifiedSequences.declaration(body)));
        for (var entry : sequenceSlots.entrySet()) {
            var slot = entry.getValue();
            if (!members.contains(slot) && !demandedSlots.contains(slot) && !sequenceContracts.containsKey(slot)) continue;
            members.add(entry.getKey());
            memberRoots.put(entry.getKey(), slot);
        }
    }
    private VerifiedNativeNumbers nativeNumbers;
    private JvmInstanceMembers upstreamScalarMembers;
    private static boolean numeric(Kind k) { return k==Kind.INTEGER || k==Kind.FLOAT || k==Kind.BYTE; }
    private boolean nativeType(Type t) {
        if (nativeNumbers == null || t == null) return false;
        var type = specializedType(t).resolveAliases().getDeclaration();
        return type == nativeNumbers.integer() || type == nativeNumbers.floating() || type == nativeNumbers.bytes();
    }
    private Kind nativeKind(Type t) {
        var type = specializedType(t).resolveAliases().getDeclaration();
        return type == nativeNumbers.integer() ? Kind.INTEGER : type == nativeNumbers.bytes() ? Kind.BYTE : Kind.FLOAT;
    }
    private boolean nativeProtocol(Declaration d) { return arithmeticOwners.get(d.getName())==d || d==originalComparable; }
    private final List<Diagnostic> diagnostics;
    private final Set<CheckedUnit> libraryUnits = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> metadataSites = Collections.newSetFromMap(new IdentityHashMap<>());
    private IdentityHashMap<Declaration, String> bindings = new IdentityHashMap<>();
    // Runtime null state is independent of the frontend's nominal String type.
    private IdentityHashMap<Declaration, Kind> bindingKinds = new IdentityHashMap<>();
    private final Set<Declaration> deferredLocals = Collections.newSetFromMap(new IdentityHashMap<>());
    private IdentityHashMap<Tree.ConditionList, Capture> captures = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Reference> references = new IdentityHashMap<>();
    private final IdentityHashMap<Reference, Declaration> referenceModels = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Tree.ObjectDefinition> singletons = new IdentityHashMap<>();
    private final Map<Declaration, ClassOrInterface> localObjectNames = new IdentityHashMap<>();
    private final IdentityHashMap<Declaration, Tree.ClassDefinition> enumerations = new IdentityHashMap<>();
    private final Set<Declaration> stringReceivers = Collections.newSetFromMap(new IdentityHashMap<>());
    private Declaration objectString;
    private final Set<Declaration> enumerationFormals = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> comparisonOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Declaration> finishedOwners = Collections.newSetFromMap(new IdentityHashMap<>());
    private final IdentityHashMap<Declaration, List<Declaration>> parents = new IdentityHashMap<>();
    private ClassOrInterface originalComparable;
    private org.eclipse.ceylon.model.typechecker.model.TypeParameter orderingVariable;
    private final IdentityHashMap<CheckedUnit, Set<Tree.Declaration>> selectedOwners = new IdentityHashMap<>();
    private record FunctionBody(CheckedUnit unit, Tree.AnyMethod syntax, String binding) {}
    private record AppliedFunctionUse(CheckedUnit unit, Node site, AppliedFunction caller) {}
    private record AppliedFunction(FunctionBody body, List<Type> arguments, Map<TypeParameter, Type> substitution,
                                   String binding, AppliedFunction caller, List<AppliedFunctionUse> uses) {}
    private final Map<Declaration, FunctionBody> appliedFunctionBodies = new IdentityHashMap<>();
    private final Map<Declaration, List<AppliedFunction>> functionApplications = new IdentityHashMap<>();
    private final Deque<AppliedFunction> pendingApplications = new ArrayDeque<>();
    private AppliedFunction currentApplication;
    private record ClassBody(CheckedUnit unit, Tree.ClassDefinition syntax) {}
    private final Map<ClassOrInterface, ClassBody> streamClassBodies = new IdentityHashMap<>();
    private final Set<Node> unselectedStreamBodies = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Node> checkedStreamSyntax = Collections.newSetFromMap(new IdentityHashMap<>());
    private record AppliedClass(ClassBody body, List<Type> arguments, Map<TypeParameter, Type> substitution,
                                Reference reference, AppliedClass caller) {}
    private final Map<ClassOrInterface, ClassBody> appliedClassBodies = new IdentityHashMap<>();
    private final Map<ClassOrInterface, Reference> appliedClassTemplates = new IdentityHashMap<>();
    private final Map<ClassOrInterface, List<AppliedClass>> classApplications = new IdentityHashMap<>();
    private final Map<Reference, AppliedClass> classRepresentations = new IdentityHashMap<>();
    private final Deque<AppliedClass> pendingClasses = new ArrayDeque<>();
    private final Map<ClassOrInterface, List<Tree.Statement>> appliedClassMembers = new IdentityHashMap<>();
    private AppliedClass currentClass;
    private VerifiedSpan storedSpan;
    private final Set<Declaration> rangeMemberUses = Collections.newSetFromMap(new IdentityHashMap<>());
    private Map<TypeParameter, Type> typeActuals = Map.of();
    private Type specializedType(Type type) {
        return type == null || typeActuals.isEmpty() ? type : type.substitute(typeActuals, null);
    }

    private boolean usesAppliedClass(Type application) {
        if (application == null) return false;
        var type = application.resolveAliases();
        var body = appliedClassBodies.get(type.getDeclaration());
        return body != null && (libraryUnits.contains(body.unit())
                || type.getTypeArgumentList().stream().anyMatch(this::nativeType));
    }

    private boolean usesAppliedSupertype(Type receiver, org.eclipse.ceylon.model.typechecker.model.Scope owner) {
        return owner instanceof ClassOrInterface model && usesAppliedClass(specializedType(receiver.getSupertype(model)));
    }

    private Reference classApplication(Type type, Node site) {
        var model = (ClassOrInterface) type.getDeclaration();
        var body = required(appliedClassBodies.get(model));
        var arguments = type.getTypeArgumentList();
        var parameters = model.getTypeParameters();
        if (arguments.size() != parameters.size() || arguments.stream().anyMatch(Type::involvesTypeParameters)
                || !type.getVarianceOverrides().isEmpty())
            reject(site, "Applied classes require concrete checked type arguments");
        var applications = classApplications.computeIfAbsent(model, ignored -> new ArrayList<>());
        for (var application : applications)
            if (sameApplications(application.arguments(), arguments)) return application.reference();
        for (var caller = currentClass; caller != null; caller = caller.caller())
            if (caller.body() == body && growsApplication(caller.arguments(), arguments))
                reject(site, "Recursive class application expands its checked type arguments");
        var substitution = new IdentityHashMap<TypeParameter, Type>();
        for (int i = 0; i < arguments.size(); i++) substitution.put(parameters.get(i), arguments.get(i));
        var reference = new Reference(required(appliedClassTemplates.get(model)).binding() + "$" + applications.size());
        var application = new AppliedClass(body, arguments, substitution, reference, currentClass);
        applications.add(application);
        referenceModels.put(reference, model);
        classRepresentations.put(reference, application);
        pendingClasses.addLast(application);
        return reference;
    }

    private void lowerAppliedClasses(List<ObjectType> lowered) {
        while (!pendingClasses.isEmpty()) {
            var application = pendingClasses.removeFirst();
            var model = application.body().syntax().getDeclarationModel();
            var savedUnit = unit;
            var savedSource = current;
            var savedActuals = typeActuals;
            var savedReference = references.put(model, application.reference());
            var savedKinds = bindingKinds;
            var savedCaptures = captures;
            var savedResult = functionResult;
            current = application.body().unit();
            unit = current.compilationUnit().getUnit();
            typeActuals = application.substitution();
            currentClass = application;
            bindingKinds = new IdentityHashMap<>(bindingKinds);
            captures = new IdentityHashMap<>();
            try {
                lowered.add(objectType(application.body().syntax()));
            } catch (Rejected ignored) {
                // A failed application keeps the located diagnostic from its checked body.
            } finally {
                unit = savedUnit;
                current = savedSource;
                typeActuals = savedActuals;
                references.put(model, savedReference);
                bindingKinds = savedKinds;
                captures = savedCaptures;
                functionResult = savedResult;
                currentClass = null;
                loops.clear();
            }
        }
    }

    private boolean requiresAppliedFunction(org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!method.isToplevel() || method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || numericFunction(method) || ordering(method)) return false;
        if (method.getFirstParameterList().getParameters().stream().anyMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced()))
            return false;
        var checking = method.getUnit();
        if (upstreamApplication() && method.getTypeParameters().stream().anyMatch(parameter -> upstreamNonemptyVariable(parameter, checking)))
            return false;
        return method.getFirstParameterList().getParameters().stream().map(this::parameterType)
                .anyMatch(type -> requiresAppliedStream(type, method))
                || fixedTuplePositions(method.getType(), checking).stream().anyMatch(type -> type.involvesTypeParameters(method));
    }

    private boolean requiresAppliedStream(Type type, org.eclipse.ceylon.model.typechecker.model.Function method) {
        var checking = method.getUnit();
        var iterable = type.getSupertype(checking.getIterableDeclaration());
        var iterator = type.getSupertype(checking.getIteratorDeclaration());
        return iterable != null && iterable.involvesTypeParameters(method)
                || iterator != null && iterator.involvesTypeParameters(method);
    }

    private AppliedFunction functionApplication(Declaration declaration, List<Type> arguments, Node site) {
        var body = required(appliedFunctionBodies.get(declaration));
        var parameters = body.syntax().getDeclarationModel().getTypeParameters();
        if (arguments.size() != parameters.size() || arguments.stream().anyMatch(Type::involvesTypeParameters))
            reject(site, "Applied functions require concrete checked type arguments");
        var applications = functionApplications.computeIfAbsent(declaration, ignored -> new ArrayList<>());
        for (var application : applications) {
            if (sameApplications(application.arguments(), arguments)) return application;
        }
        for (var caller = currentApplication; caller != null; caller = caller.caller())
            if (caller.body() == body && growsApplication(caller.arguments(), arguments))
                reject(site, "Recursive generic invocation expands its checked type arguments");
        var substitution = new IdentityHashMap<TypeParameter, Type>();
        for (int i = 0; i < arguments.size(); i++) substitution.put(parameters.get(i), arguments.get(i));
        var application = new AppliedFunction(body, arguments, substitution, body.binding() + "$" + applications.size(),
                currentApplication, new ArrayList<>());
        applications.add(application);
        pendingApplications.addLast(application);
        return application;
    }

    private static boolean sameApplications(List<Type> first, List<Type> second) {
        for (int i = 0; i < first.size(); i++) if (!first.get(i).isExactly(second.get(i))) return false;
        return true;
    }

    private static boolean growsApplication(List<Type> previous, List<Type> current) {
        boolean nominalGrowth = false;
        for (int i = 0; i < previous.size(); i++) {
            var before = previous.get(i);
            var after = current.get(i);
            if (!containsApplication(after, before)) return false;
            nominalGrowth |= nominalTypeDepth(after) > nominalTypeDepth(before);
        }
        return nominalGrowth;
    }

    private static boolean containsApplication(Type enclosing, Type contained) {
        if (enclosing.isExactly(contained)) return true;
        if (enclosing.isUnion()) return enclosing.getCaseTypes().stream().anyMatch(type -> containsApplication(type, contained));
        if (enclosing.isIntersection()) return enclosing.getSatisfiedTypes().stream().anyMatch(type -> containsApplication(type, contained));
        var qualifier = enclosing.getQualifyingType();
        if (qualifier != null && containsApplication(qualifier, contained)) return true;
        var elements = enclosing.getTypeArgumentList();
        if (elements.stream().anyMatch(type -> containsApplication(type, contained))) return true;
        if (enclosing.getDeclaration() != contained.getDeclaration()) return false;
        var priorQualifier = contained.getQualifyingType();
        if (priorQualifier != null && (qualifier == null || !containsApplication(qualifier, priorQualifier))) return false;
        var prior = contained.getTypeArgumentList();
        if (elements.size() != prior.size()) return false;
        for (int i = 0; i < elements.size(); i++) if (!containsApplication(elements.get(i), prior.get(i))) return false;
        return qualifier != null || !elements.isEmpty();
    }

    private static int nominalTypeDepth(Type type) {
        // Adding a nullable case can reach a fixed point at the next recursive call.
        if (type.isUnion()) return type.getCaseTypes().stream().mapToInt(ScalarLowering::nominalTypeDepth).max().orElse(0);
        if (type.isIntersection()) return type.getSatisfiedTypes().stream().mapToInt(ScalarLowering::nominalTypeDepth).max().orElse(0);
        var qualifier = type.getQualifyingType();
        int depth = qualifier == null ? 0 : nominalTypeDepth(qualifier) + 1;
        for (var argument : type.getTypeArgumentList()) depth = Math.max(depth, nominalTypeDepth(argument) + 1);
        return depth;
    }

    private void lowerAppliedFunctions(List<Function> lowered) {
        var failed = Collections.newSetFromMap(new IdentityHashMap<AppliedFunction, Boolean>());
        var failures = new ArrayDeque<AppliedFunction>();
        while (!pendingApplications.isEmpty()) {
            var application = pendingApplications.removeFirst();
            var body = application.body();
            var declaration = body.syntax().getDeclarationModel();
            var savedUnit = unit;
            var savedSource = current;
            var savedActuals = typeActuals;
            var savedBinding = bindings.put(declaration, application.binding());
            var savedKinds = bindingKinds;
            var savedCaptures = captures;
            var savedResult = functionResult;
            current = body.unit();
            unit = current.compilationUnit().getUnit();
            typeActuals = application.substitution();
            currentApplication = application;
            bindingKinds = new IdentityHashMap<>(bindingKinds);
            captures = new IdentityHashMap<>();
            int previousDiagnostics = diagnostics.size();
            try {
                lowered.add(function(body.syntax()));
            } catch (Rejected ignored) {
                if (failed.add(application)) failures.addLast(application);
            }
            finally {
                if (diagnostics.subList(previousDiagnostics, diagnostics.size()).stream()
                        .anyMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR)
                        && failed.add(application)) failures.addLast(application);
                typeActuals = savedActuals;
                current = savedSource;
                unit = savedUnit;
                bindings.put(declaration, savedBinding);
                bindingKinds = savedKinds;
                captures = savedCaptures;
                functionResult = savedResult;
                currentApplication = null;
                loops.clear();
            }
        }
        while (!failures.isEmpty()) {
            for (var use : failures.removeFirst().uses()) {
                diagnostics.add(diagnostic(use.unit().sourceName(), use.site(), Diagnostic.Origin.UNSUPPORTED,
                        "Applied generic body cannot be lowered for the checked type arguments"));
                if (use.caller() != null && failed.add(use.caller())) failures.addLast(use.caller());
            }
        }
    }
    private void visitDemand(CheckedUnit unit, Visitor visitor) {
        if (sourceLibrary && publishedUnits.contains(unit)) return;
        if (selectedOwners.containsKey(unit)) {
            for (var declaration : declarations(unit)) {
                if (declaration instanceof Tree.ClassDefinition klass && appliedClassBodies.containsKey(klass.getDeclarationModel())) {
                    if (klass.getExtendedType() != null) klass.getExtendedType().visit(visitor);
                    if (klass.getSatisfiedTypes() != null) klass.getSatisfiedTypes().visit(visitor);
                    klass.getParameterList().visit(visitor);
                    appliedClassMembers.get(klass.getDeclarationModel()).forEach(member -> member.visit(visitor));
                } else declaration.visit(visitor);
            }
        } else unit.compilationUnit().visit(visitor);
    }

    private final Set<Tree.Term> computedRangeLoops = Collections.newSetFromMap(new IdentityHashMap<>());

    private void selectComputedRangeLoops(VerifiedSpan span, List<CheckedUnit> units, Set<Declaration> slots) {
        if (span == null || sourceLibrary || upstreamRuntime || computedRangeLoops.isEmpty()) return;
        storedSpan = span;
        if (!appliedClassBodies.containsKey(span.range())) selectAppliedClass(span.rangeUnit(), span.rangeSyntax(), units);
        if (!appliedClassBodies.containsKey(span.span().getDeclarationModel()))
            selectRangeFactory(span.unit(), span.span(), span.factory(), units);
        for (var body : List.of(span.rangeSyntax(), span.span()))
            body.visit(new Visitor() {
                @Override public void visit(Tree.Declaration site) {
                    metadataSites.add(site);
                    super.visit(site);
                }
            });
        var rangeSlots = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        rangeSlots.add(span.iterator().getRefinedDeclaration());
        selectRangeMembers(rangeSlots);
        slots.addAll(rangeSlots);
    }

    private void selectStoredRanges(VerifiedSpan span, List<CheckedUnit> units) {
        if (span == null || upstreamRuntime || sourceLibrary) return;
        var measure = span.measure();
        var spanFactory = span.factory().getDeclarationModel();
        var measureFactory = measure.factory().getDeclarationModel();
        var slots = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var directLoops = Collections.newSetFromMap(new IdentityHashMap<Tree.Term, Boolean>());
        var factories = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var source : List.copyOf(units)) visitDemand(source, new Visitor() {
            @Override public void visit(Tree.AnnotationList node) {}
            @Override public void visit(Tree.ForStatement loop) {
                var input = ungroup(loop.getForClause().getForIterator().getSpecifierExpression().getExpression());
                if (input instanceof Tree.RangeOp) directLoops.add(input);
                else if (checkedRange(span, input.getTypeModel())) slots.add(span.iterator().getRefinedDeclaration());
                super.visit(loop);
            }
            @Override public void visit(Tree.IndexExpression index) {
                if (checkedRange(span, index.getPrimary().getTypeModel())) {
                    if (index.getElementOrRange() instanceof Tree.Element) {
                        var iterable = index.getUnit().getIterableDeclaration();
                        var lookup = iterable.getDirectMember("getFromFirst", null, false);
                        if (lookup != null) slots.add(lookup.getRefinedDeclaration());
                    } else if (index.getElementOrRange() instanceof Tree.ElementRange range) {
                        var method = checkedSlice(index, range);
                        if (method != null) {
                            slots.add(method.getRefinedDeclaration());
                            rangeMemberUses.add(method);
                        }
                    }
                }
                super.visit(index);
            }
            @Override public void visit(Tree.RangeOp operator) {
                if (!directLoops.contains(operator) && span.integerRange(operator.getTypeModel())) factories.add(spanFactory);
                super.visit(operator);
            }
            @Override public void visit(Tree.SegmentOp operator) {
                if (span.integerRangeOrEmpty(operator.getTypeModel())) factories.add(measureFactory);
                super.visit(operator);
            }
            @Override public void visit(Tree.InvocationExpression call) {
                if (call.getPrimary() instanceof Tree.BaseMemberExpression member) {
                    if (member.getDeclaration() == spanFactory && span.integerRange(call.getTypeModel())) factories.add(spanFactory);
                    if (member.getDeclaration() == measureFactory && span.integerRangeOrEmpty(call.getTypeModel())) factories.add(measureFactory);
                }
                super.visit(call);
            }
            @Override public void visit(Tree.QualifiedMemberExpression read) {
                if (checkedRange(span, read.getPrimary().getTypeModel()) && read.getDeclaration() != null) {
                    slots.add(read.getDeclaration().getRefinedDeclaration());
                    rangeMemberUses.add(read.getDeclaration());
                }
                super.visit(read);
            }
        });
        if (factories.isEmpty()) return;
        storedSpan = span;
        // The applied superclass implements the checked Iterable interface.
        // Its concrete instances provide the required cursor slot even for endpoint-only callers.
        slots.add(span.iterator().getRefinedDeclaration());
        selectAppliedClass(span.rangeUnit(), span.rangeSyntax(), units);
        if (factories.contains(spanFactory)) selectRangeFactory(span.unit(), span.span(), span.factory(), units);
        if (factories.contains(measureFactory)) selectRangeFactory(measure.unit(), measure.owner(), measure.factory(), units);
        for (var body : appliedClassBodies.values()) body.syntax().visit(new Visitor() {
            @Override public void visit(Tree.Declaration site) {
                metadataSites.add(site);
                super.visit(site);
            }
        });
        selectRangeMembers(slots);
    }

    private boolean storedRangeOwner(Declaration declaration) {
        return storedSpan != null && declaration instanceof ClassOrInterface model
                && (model == storedSpan.range() || model.inherits(storedSpan.range()));
    }

    private final Set<Declaration> rangeDependencies = Collections.newSetFromMap(new IdentityHashMap<>());

    private void selectRangeMembers(Set<Declaration> slots) {
        var dependency = new Visitor() {
            @Override public void visit(Tree.AnnotationList node) {}
            @Override public void visitAny(Node node) {
                if (node instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() != null) {
                    rangeDependencies.add(member.getDeclaration());
                    if (member instanceof Tree.QualifiedMemberExpression qualified
                            && !(qualified.getPrimary() instanceof Tree.Super)
                            && qualified.getPrimary().getTypeModel().getSupertype(storedSpan.range()) != null)
                        slots.add(member.getDeclaration().getRefinedDeclaration());
                }
                if (node instanceof Tree.IndexExpression index && index.getElementOrRange() instanceof Tree.Element) {
                    var lookup = index.getUnit().getIterableDeclaration().getDirectMember("getFromFirst", null, false);
                    if (lookup != null) slots.add(lookup.getRefinedDeclaration());
                }
                super.visitAny(node);
            }
        };
        appliedClassMembers.entrySet().stream().filter(entry -> storedRangeOwner(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream()).forEach(statement -> statement.visit(dependency));
        boolean changed;
        do {
            changed = false;
            for (var body : appliedClassBodies.values()) {
                if (!storedRangeOwner(body.syntax().getDeclarationModel())) continue;
                var chosen = appliedClassMembers.get(body.syntax().getDeclarationModel());
                for (var statement : body.syntax().getClassBody().getStatements()) {
                    if (chosen.contains(statement)) continue;
                    var member = VerifiedSequences.declaration(statement);
                    boolean deferred = statement instanceof Tree.Declaration
                            && !(statement instanceof Tree.AttributeDeclaration attribute
                                && !attribute.getDeclarationModel().isFormal()
                                && !(attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression))
                            || statement instanceof Tree.SpecifierStatement specification
                                && specification.getSpecifierExpression() instanceof Tree.LazySpecifierExpression;
                    if (deferred && !(member != null && (slots.contains(member.getRefinedDeclaration())
                            || rangeDependencies.contains(member)))) continue;
                    chosen.add(statement);
                    statement.visit(dependency);
                    changed = true;
                }
            }
        } while (changed);
        var sequenced = appliedClassMembers.entrySet().stream().filter(entry -> storedRangeOwner(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .map(VerifiedSequences::declaration).filter(TypedDeclaration.class::isInstance)
                .map(TypedDeclaration.class::cast).anyMatch(member ->
                        member.getType().getSupertype(member.getUnit().getSequentialDeclaration()) != null);
        if (sequenced || rangeMemberUses.stream().anyMatch(member -> member instanceof TypedDeclaration typed
                && typed.getType().getSupertype(typed.getUnit().getSequentialDeclaration()) != null))
            appliedClassBodies.keySet().stream().filter(this::storedRangeOwner)
                .map(ClassOrInterface.class::cast).forEach(sequenceTransportOwners::add);
    }

    private void selectRangeVirtualRefinements(Set<Declaration> selectedStreamSlots) {
        if (sequenceTransportOwners.isEmpty()) return;
        var element = storedSpan.range().getUnit().getIntegerType();
        var placements = sequenceTransportOwners.stream()
                .filter(model -> model instanceof org.eclipse.ceylon.model.typechecker.model.Class owner && !owner.isAbstract())
                .map(model -> model.appliedType(null, List.of(element))).toList();
        var slots = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        slots.addAll(rangeSequenceSlots);
        for (var use : streamDispatchReceivers.entrySet())
            if (placements.stream().anyMatch(actual -> use.getValue().stream().anyMatch(receiver -> possibleRangeReceiver(actual, receiver))))
                slots.add(use.getKey());
        if (!rangeOrderReceivers.isEmpty())
            slots.add(originalIterable.getDirectMember("size", null, false));
        selectRangeMembers(slots);
        for (var placement : placements) for (var slot : slots) {
            var owner = (ClassOrInterface) placement.getDeclaration();
            var member = owner.getMember(slot.getName(), null, false);
            if (member != null && member.getRefinedDeclaration() == slot && !member.isFormal()
                    && (member.getContainer() == sequences.sequence().declaration()
                        || member.getContainer() == sequences.sequential().declaration()
                        || member.getContainer() == sequences.list().declaration()))
                rangeDependencies.add(member);
        }
        selectSequenceDefaultDependencies(slots);
        selectedStreamSlots.addAll(slots.stream().filter(this::streamMember).toList());
        selectRangeMembers(slots);
    }

    private final Map<Declaration, Tree.ClassDefinition> scopedSequenceClasses = new IdentityHashMap<>();
    private final Map<Declaration, MemberClassSite> sourceMemberClasses = new IdentityHashMap<>();
    private final Map<Declaration, List<MemberClassApplication>> memberClassApplications = new IdentityHashMap<>();
    private final Map<Reference, Type> memberClassRepresentations = new HashMap<>();
    private record MemberClassSite(CheckedUnit unit, Tree.ClassDefinition syntax) {}
    private record MemberClassApplication(Type application, Reference receiver, Reference instance) {}

    private void indexMemberClasses(List<CheckedUnit> units) {
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.ClassDefinition declaration) {
                var model = declaration.getDeclarationModel();
                if (model.getContainer() instanceof ClassOrInterface && declaration.getParameterList() != null
                        && !model.isAbstract() && !model.isStatic() && model.getTypeParameters().isEmpty())
                    sourceMemberClasses.put(model, new MemberClassSite(unit, declaration));
                super.visit(declaration);
            }
        });
    }
    private final Set<Declaration> inheritedSequenceDefaults = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> sequenceSuperDefaults = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> scopedSequenceSuperMethods = Collections.newSetFromMap(new IdentityHashMap<>());

    private void selectSequenceDefaultDependencies(Set<Declaration> slots) {
        if (sequences == null) return;
        var sequence = sequences.sequence();
        var bodies = new IdentityHashMap<Declaration, Tree.Statement>();
        var statements = ((Tree.InterfaceDefinition) sequence.syntax()).getInterfaceBody().getStatements();
        for (var statement : statements) {
            var declaration = VerifiedSequences.declaration(statement);
            if (statement instanceof Tree.ClassDefinition nested) declaration = nested.getDeclarationModel();
            if (declaration != null) bodies.put(declaration, statement);
        }
        for (var inherited : List.of(sequences.sequential(), sequences.list()))
            for (var statement : ((Tree.InterfaceDefinition) inherited.syntax()).getInterfaceBody().getStatements()) {
                var declaration = VerifiedSequences.declaration(statement);
                if (declaration != null) bodies.put(declaration, statement);
            }
        var demanded = new ArrayDeque<Declaration>();
        var queued = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var dependency : bodies.keySet())
            if ((rangeDependencies.contains(dependency) || sequenceViewSeeds.contains(dependency)
                    || rangeListQueries.contains(dependency))
                    && queued.add(dependency))
                demanded.add(dependency);
        var discoveredBodies = Collections.newSetFromMap(new IdentityHashMap<Tree.Statement, Boolean>());
        var discover = new Visitor() {
            @Override public void visit(Tree.AnnotationList node) {}
            @Override public void visit(Tree.ForStatement node) {
                var input = ungroup(node.getForClause().getForIterator().getSpecifierExpression().getExpression());
                if (input instanceof Tree.RangeOp) {
                    var applied = input.getTypeModel().getSupertype(input.getUnit().getRangeDeclaration());
                    if (applied != null && applied.getTypeArgumentList().size() == 1
                            && applied.getTypeArgumentList().getFirst().isExactly(input.getUnit().getIntegerType()))
                        computedRangeLoops.add(input);
                }
                super.visit(node);
            }
            @Override public void visit(Tree.IndexExpression index) {
                if (index.getPrimary().getTypeModel().getSupertype(sequences.list().declaration()) != null) {
                    if (index.getElementOrRange() instanceof Tree.Element)
                        slots.add(originalIterable.getDirectMember("getFromFirst", null, false));
                    if (scopedViewDispatch && index.getElementOrRange() instanceof Tree.ElementRange bounds) {
                        var method = checkedSlice(index, bounds);
                        if (method != null) demand(method);
                    }
                }
                super.visit(index);
            }

            private void demand(Declaration declaration) {
                var slot = declaration.getRefinedDeclaration();
                var actual = sequence.declaration().getMember(slot.getName(), null, false);
                if (scopedViewDispatch && actual != null && actual.isFormal() && actual.getRefinedDeclaration() == slot
                        && declaration.getContainer() == sequences.list().declaration()) {
                    sequenceSlots.put(declaration, slot);
                    return;
                }
                if (scopedViewDispatch && actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                        && actual.getRefinedDeclaration() == slot && orderingSequenceResult(method)
                        && (integerBounds(method, sequence.declaration().getType()) || checkedSequencePredicate(method))) {
                    requireViewSlot(slot);
                    if (composedViewDispatch && slot.getContainer() == method.getUnit().getRangedDeclaration())
                        requireComposedViewDefault(slot);
                    scopedViewQueryDependencies.add(method);
                    sequenceSlots.put(declaration, slot);
                    sequenceSlots.put(method, slot);
                    if (!scopedViewDefaults.contains(slot)) return;
                }
                if (bodies.containsKey(declaration) && queued.add(declaration)) demanded.add(declaration);
                if (scopedViewDefaults.contains(slot) && bodies.containsKey(actual) && queued.add(actual))
                    demanded.add(actual);
            }
            @Override public void visit(Tree.ClassDefinition node) {
                for (var body : node.getClassBody().getStatements()) {
                    var member = deferredObjectMember(body);
                    if (member != null) {
                        var root = member.getRefinedDeclaration();
                        boolean needsFormal = false;
                        for (var inherited : node.getDeclarationModel().getInheritedMembers(member.getName()))
                            if (bodies.containsKey(inherited) && inherited.isFormal()) {
                                needsFormal = true;
                                if (queued.add(inherited)) demanded.add(inherited);
                            }
                        if (needsFormal && streamMember(root)) slots.add(root);
                        if (!(slots.contains(root) || sequenceSlots.containsKey(root)
                                || root.isFormal() && (root.getContainer() == originalIterator
                                    || root.getContainer() == originalIterable))) continue;
                    }
                    if (discoveredBodies.add(body)) body.visit(this);
                }
            }
            @Override public void visit(Tree.ObjectDefinition node) {
                if (!indexedListRoots.isEmpty() && node.getAnonymousClass().inherits(sequences.list().declaration()))
                    for (var body : node.getClassBody().getStatements()) {
                        var member = deferredObjectMember(body);
                        if (!(member instanceof Value value) || !(value.getRefinedDeclaration() instanceof Value slot)
                                || !slot.isFormal() || slot.getContainer() != sequences.list().declaration()) continue;
                        var type = value.getType().resolveAliases();
                        if (!type.isExactly(value.getUnit().getIntegerType())
                                && !type.isExactly(value.getUnit().getOptionalType(value.getUnit().getIntegerType()))) continue;
                        sequenceSlots.put(value, slot);
                        sequenceSlots.putIfAbsent(slot, slot);
                        localObjectMembers.add(value);
                        selectSequenceBody(body);
                    }
                super.visit(node);
            }

            @Override public void visit(Tree.ObjectExpression node) {
                for (var body : node.getClassBody().getStatements()) {
                    var member = deferredObjectMember(body);
                    if (member == null || members.contains(member.getRefinedDeclaration())
                            || streamMember(member.getRefinedDeclaration())) body.visit(this);
                }
            }
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                var declaration = member.getDeclaration();
                if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function && bodies.containsKey(declaration)
                        && member instanceof Tree.QualifiedMemberExpression read && read.getPrimary() instanceof Tree.Super) {
                    scopedSequenceSuperMethods.add(declaration);
                    if (queued.add(declaration)) demanded.add(declaration);
                } else if (member instanceof Tree.QualifiedMemberExpression read && declaration != null
                        && !sequenceCompositionCalls.isEmpty()
                        && sequenceViewDeclaration(sequences, declaration) instanceof Value view
                        && sequenceShape(read.getPrimary().getTypeModel()) != null) {
                    var slot = view.getRefinedDeclaration();
                    checkedViewDependencies.add(view);
                    resolvedSequenceViews.put(slot, view);
                    sequenceSlots.put(declaration, slot);
                    demand(view);
                } else if (bodies.containsKey(declaration)) demand(declaration);
                if (declaration != null && streamMember(declaration.getRefinedDeclaration()))
                    slots.add(declaration.getRefinedDeclaration());
                super.visit(member);
            }
        };
        while (!demanded.isEmpty()) {
            var declaration = demanded.removeFirst();
            var statement = bodies.get(declaration);
            if (statement instanceof Tree.ClassDefinition nested) {
                scopedSequenceClasses.put(declaration, nested);
            } else if (declaration.isFormal()) {
                var slot = declaration.getRefinedDeclaration();
                sequenceSlots.put(declaration, slot);
                sequenceSlots.putIfAbsent(slot, slot);
            } else {
                inheritedSequenceDefaults.add(declaration);
                var root = declaration.getRefinedDeclaration();
                sequenceSlots.putIfAbsent(root, root);
                sequenceSlots.put(declaration, root);
                selectSequenceBody(statement);
            }
            statement.visit(discover);
        }
        var superUses = new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                if (member.getPrimary() instanceof Tree.Super && inheritedSequenceDefaults.contains(member.getDeclaration()))
                    sequenceSuperDefaults.add(member.getDeclaration());
                super.visit(member);
            }
        };
        appliedClassMembers.entrySet().stream().filter(entry -> storedRangeOwner(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream()).forEach(statement -> statement.visit(superUses));
    }

    private boolean checkedRange(VerifiedSpan span, Type type) {
        return span.integerRange(type) || span.integerRangeOrEmpty(type) || span.expandedIntegerRange(type);
    }

    private void selectRangeFactory(CheckedUnit source, Tree.ClassDefinition syntax,
            Tree.MethodDeclaration factory, List<CheckedUnit> units) {
        selectAppliedClass(source, syntax, units);
        selectedOwners.get(source).add(factory);
        metadataSites.add(factory);
    }

    private void selectAppliedClass(CheckedUnit source, Tree.ClassDefinition syntax, List<CheckedUnit> units) {
        libraryUnits.add(source);
        if (!units.contains(source)) units.add(source);
        selectedOwners.computeIfAbsent(source, ignored -> Collections.newSetFromMap(new IdentityHashMap<>())).add(syntax);
        appliedClassBodies.put(syntax.getDeclarationModel(), new ClassBody(source, syntax));
        appliedClassMembers.put(syntax.getDeclarationModel(), new ArrayList<>());
    }

    private void selectSourceAppliedHierarchies(List<CheckedUnit> units) {
        var sourceClasses = new IdentityHashMap<Declaration, ClassBody>();
        var superclassDeclarations = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        for (var source : units) for (var declaration : source.compilationUnit().getDeclarations()) {
            if (!(declaration instanceof Tree.ClassDefinition klass) || klass.getCaseTypes() != null) continue;
            var model = klass.getDeclarationModel();
            superclassDeclarations.add(model.getExtendedType().getDeclaration());
            if (!model.getTypeParameters().isEmpty()) sourceClasses.put(model, new ClassBody(source, klass));
        }
        if (sourceClasses.isEmpty() || sourceLibrary) return;
        var uses = new Visitor() {
            @Override public void visit(Tree.AnnotationList node) {}
            @Override public void visit(Tree.InvocationExpression call) {
                var type = call.getTypeModel();
                if (type != null && sourceMemberClasses.containsKey(type.getDeclaration()))
                    for (var enclosing = type.getQualifyingType(); enclosing != null; enclosing = enclosing.getQualifyingType())
                        select(enclosing, true);
                super.visit(call);
            }
            @Override public void visitAny(Node node) {
                var type = node instanceof Tree.Term term ? term.getTypeModel()
                        : node instanceof Tree.Type syntax ? syntax.getTypeModel() : null;
                select(type, false);
                super.visitAny(node);
            }
            private void select(Type type, boolean enclosing) {
                if (type == null || type.involvesTypeParameters() || type.getTypeArgumentList().stream().noneMatch(ScalarLowering.this::nativeType))
                    return;
                var body = sourceClasses.get(type.getDeclaration());
                if (body == null || !enclosing && !superclassDeclarations.contains(type.getDeclaration())
                        && !sourceClasses.containsKey(body.syntax().getDeclarationModel().getExtendedType().getDeclaration())) return;
                for (var current = body; current != null;
                        current = sourceClasses.get(current.syntax().getDeclarationModel().getExtendedType().getDeclaration())) {
                    var model = current.syntax().getDeclarationModel();
                    if (appliedClassBodies.putIfAbsent(model, current) != null) break;
                    appliedClassMembers.put(model, new ArrayList<>(current.syntax().getClassBody().getStatements()));
                }
            }
        };
        for (var source : units) visitDemand(source, uses);
        boolean more;
        do {
            more = false;
            for (var body : sourceClasses.values()) {
                var model = body.syntax().getDeclarationModel();
                if (!appliedClassBodies.containsKey(model) && appliedClassBodies.containsKey(model.getExtendedType().getDeclaration())) {
                    appliedClassBodies.put(model, body);
                    appliedClassMembers.put(model, new ArrayList<>(body.syntax().getClassBody().getStatements()));
                    more = true;
                }
            }
        } while (more);
    }

    private List<Tree.Declaration> declarations(CheckedUnit u) {
        var declarations = streamBodies.keySet().stream().anyMatch(d->d.getUnit()==u.compilationUnit().getUnit()) ? u.compilationUnit().getDeclarations().stream().filter(d->streamProtocol(d.getDeclarationModel())).toList() : selectedOwners.containsKey(u) ? u.compilationUnit().getDeclarations().stream().filter(selectedOwners.get(u)::contains).toList() : u.compilationUnit().getDeclarations();
        return declarations;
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
            if (!nativeType(actuals.getFirst()) && !exactWitness(actuals.getFirst(), protocol))
                reject(n, "Arithmetic calls require an exact concrete source self-application");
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
    private final Map<Callable, Callable> erasedCallbackViews = new HashMap<>();
    private final List<Closure> closures = new ArrayList<>();
    private final List<Producer> producers = new ArrayList<>();
    private final List<ListedProducer> listedProducers=new ArrayList<>();
    private int nextProducer;
    private int nextLocalObject;
    private final IdentityHashMap<Declaration, Variable> variables = new IdentityHashMap<>();
    private final Set<Declaration> eagerMutableIntegers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<String> integerCells = new HashSet<>();
    private int nextClosure;
    private static final class Frame {
        final boolean callable;
        boolean fixedArgumentSequence;
        Reference listedEntryPayload;
        final Set<Declaration> outer = Collections.newSetFromMap(new IdentityHashMap<>());
        final IdentityHashMap<Declaration, Parameter> captured = new IdentityHashMap<>();
        final List<Declaration> captureOrder = new ArrayList<>();
        final Declaration instance;
        final Declaration enclosingInstance;
        boolean owner;
        boolean usesEnclosingInstance;
        Reference enclosingCarrier;
        Frame(boolean callable) { this(callable, null, null); }
        Frame(boolean callable, Declaration instance, Declaration enclosingInstance) {
            this.callable = callable;
            this.instance = instance;
            this.enclosingInstance = enclosingInstance;
        }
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
    private final Map<Declaration, List<Function>> memberDefaultExpressions = new IdentityHashMap<>();
    private final Set<Declaration> topLevelValues = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> nonReturningGetters = Collections.newSetFromMap(new IdentityHashMap<>());
    private VerifiedNothingGetter originalNothing;
    private VerifiedResourceProtocols originalResources;
    private boolean loweringTopLevelValue;
    private boolean sourceLibrary;
    private boolean linkedNativeThrowables;
    private final Set<Tree.Term> nativePredicateTuples = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean upstreamRuntime;
    private boolean readsProcessArguments;
    private final Map<IterationBridgeKey, IterationBridge> iterationBridges = new LinkedHashMap<>();
    private final Map<Declaration, Kind> publicIterationFormals = new IdentityHashMap<>();
    private final Set<Declaration> privateIterationOverrides = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, List<Declaration>> privateIterationImplementations = new IdentityHashMap<>();
    private Reference privateIterationDispatch;
    private Reference privateCursorDispatch;
    private final Set<Tree.Term> linkedFloatInputs = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Term> linkedInitializerTuples = Collections.newSetFromMap(new IdentityHashMap<>());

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
        var target = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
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
    private LanguageRuntime languageRuntime;
    private boolean linkedInteger;
    private static final Reference BYTE_BOX = new Reference(LanguageRuntime.BYTE);
    private UpstreamCharacter linkedCharacter;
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
                || VerifiedLanguageFunction.RESOURCES.stream().anyMatch(d -> d.source().equals(source))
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
        if (test instanceof CaseTest branch && UpstreamIteration.PUBLIC_SEQUENTIAL.equals(branch.operand().type())) {
            if (narrowed.isSubtypeOf(unit.getEmptyType())) return new Reference(LanguageRuntime.EMPTY);
            if (UpstreamIteration.integerRange(narrowed, unit)) return UpstreamIteration.RANGE;
            if (integerSequential(narrowed, unit)) return UpstreamIteration.PUBLIC_SEQUENTIAL;
        }
        if (test instanceof CaseTest branch && nominalUnion(branch.operand().type())
                && narrowed.isSubtypeOf(unit.getEmptyType())) return EMPTY_SEQUENCE;
        if (test instanceof FinishedTest branch && branch.operand().type() instanceof NextResult next
                && next.element().equals(PUBLIC_LIST) && streamPairPositions(narrowed, unit) != null) return PUBLIC_LIST;
        var kind = caseKind(narrowed, site);
        return kind;
    }
    private Expr exactCaseTest(Expr value, Type input, Type tested, boolean negative, Node site) {
        if(value.type() instanceof NextResult || tested.getDeclaration()==unit.getLanguageModuleDeclaration("Finished"))
            return finishedTest(value,tested,negative,site);
        if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(value.type())) {
            if (tested.isExactly(unit.getEmptyType())) return new CaseTest(value, new Reference(LanguageRuntime.EMPTY), negative, loc(site));
            if (UpstreamIteration.integerRange(tested, unit) && UpstreamIteration.integerRangeOrEmpty(input, unit))
                return new CaseTest(value, UpstreamIteration.RANGE, negative, loc(site));
        }
        var sourceSequence = sequenceShape(input);
        var testedSequence = sequenceShape(tested);
        if (sourceSequence != null && testedSequence != null) {
            if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(value.type())
                    && testedSequence.absence() == StreamAbsence.NONEMPTY
                    && sourceSequence.element().isExactly(testedSequence.element()))
                return new CaseTest(value, PUBLIC_SEQUENCE, negative, loc(site));
            var operand = switch (site) {
                case Tree.IsCondition guard -> ((Tree.Variable) guard.getVariable()).getSpecifierExpression().getExpression();
                case Tree.IsOp test -> test.getTerm();
                default -> null;
            };
            rejectPrivateIterableDispatch(value, operand, site);
            if (testedSequence.element().isNothing()) return new CaseTest(value,EMPTY_SEQUENCE,negative,loc(site));
            if (testedSequence.absence() == StreamAbsence.NONEMPTY && sourceSequence.element().isExactly(testedSequence.element()))
                return new CaseTest(value,NONEMPTY_SEQUENCE,negative,loc(site));
            reject(site,"Sequence type tests require the same-element nonempty case or Empty");
        }
        var shape=input.resolveAliases();
        boolean closedUnion=value.type() instanceof UnionValue || value.type() instanceof OptionalValue optional && optional.present()!=Kind.ERASED
                || value.type() instanceof OptionalReference || value.type()==Kind.NULLABLE_STRING;
        if(!closedUnion || !shape.isUnion() || unionCases(shape).stream().noneMatch(part->part.isExactly(tested)))
            reject(site,"Type tests require an exact admitted union case");
        var kind = testedSequence != null && testedSequence.element().isNothing() ? EMPTY_SEQUENCE : caseKind(tested,site);
        return new CaseTest(value,kind,negative,loc(site));
    }
    private boolean openStreamPresent(Type type) {
        return openStreamPresent(type, unit);
    }
    private boolean openStreamPresent(Type type, Unit checking) {
        if (originalIterable == null) return false;
        if (type.isUnion()) return type.getCaseTypes().stream().allMatch(part -> openStreamPresent(part, checking));
        if (!type.isIntersection()) return false;
        var element = originalIterable.getTypeParameters().getFirst();
        var parts = type.getSatisfiedTypes();
        return parts.size() == 2 && parts.stream().anyMatch(part -> part.getDeclaration() == element
                || sequenceElement(part.getDeclaration()) || openVirtualUnion(part)
                || part.getDeclaration() instanceof TypeParameter parameter && openVirtualParameter(parameter))
                && parts.stream().anyMatch(part -> part.isExactly(checking.getObjectType()));
    }
    private OptionalValue optionalPrimitive(Kind primitive) {
        // The private sequence ABI still returns its own boxed elements from erased reads.
        boolean upstreamInteger = !sourceLibrary && upstreamApplication() && sequences == null;
        boolean publicBox = (upstreamInteger)
                        && primitive == Kind.INTEGER;
        return new OptionalValue(primitive, publicBox);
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
        boolean runtimeFloat = false;
        return new UnionValue(carriers, cases.size() != union.size(), runtimeFloat);
    }
    private boolean publishedSequenceProtocol(Type type) {
        return sourceLibrary && type != null && type.getDeclaration() instanceof ClassOrInterface declaration
                && publishedProtocols.owner(declaration) != null
                && type.getSupertype(declaration.getUnit().getListDeclaration()) != null;
    }

    private Kind scalar(Type type, Node n) {
        var t = specializedType(required(type)).resolveAliases();
        var d = required(t.getDeclaration());
        if (upstreamRuntime) {
            if (upstreamApplication() && UpstreamIteration.integerRange(t, unit))
                return UpstreamIteration.RANGE;
            if (upstreamApplication() && UpstreamIteration.integerRangeOrEmpty(t, unit))
                return UpstreamIteration.PUBLIC_SEQUENTIAL;
            if (!sourceLibrary && upstreamApplication() && UpstreamIteration.stringSequence(t, unit))
                return UpstreamIteration.STRING_SEQUENCE;
            if (!sourceLibrary && upstreamApplication()) {
                var map = PublicAppliedTypes.map(t, unit);
                if (map != null) return map;
            }
            if (sourceLibrary && UpstreamIteration.characterRange(t, unit))
                return UpstreamIteration.CHARACTER_RANGE;
            if (d == unit.getObjectDeclaration()) return OBJECT;
            if (upstreamApplication() && upstreamIterator(t, unit)) return UpstreamIteration.PUBLIC_CURSOR;
            if (upstreamIterable(t, unit) || !sourceLibrary && upstreamApplication()
                    && openUpstreamNonemptyElement(t, unit) != null)
                return UpstreamIteration.PUBLIC_ITERABLE;
        }
        if (publishedSequenceProtocol(t))
            return new Reference(publishedProtocols.owner(d));
        if (originalResources != null && d == originalResources.throwable()) return ThrowableValue.PRESENT;
        if (hasEntryOwner(t)) return entryKind(t, n);
        if (hasTupleOwner(t, unit)) {
            tupleShape(t, n);
            return FIXED_TUPLE;
        }
        var sequence = sequenceShape(t);
        if (sequence != null) {
            if (!t.getVarianceOverrides().isEmpty()) reject(n, "Sequence applications require an exact element type");
            if (!sequence.element().isNothing()) element(sequence.element(),n);
            return SEQUENTIAL;
        }
        if (selectedSequenceBody() && t.isNothing()) return Kind.BOTTOM;
        if (t.isUnion() && publishedAbstractOwners.contains(owner)
                && t.getCaseTypes().stream().allMatch(part -> part.isSubtypeOf(unit.getNullType())
                    || part.getDeclaration() instanceof TypeParameter parameter && openVirtualParameter(parameter)))
            return Kind.ERASED;
        if (sequenceElement(d)) return Kind.ERASED;
        if (sequences != null && d == sequences.list().declaration()
                && !selectedSequenceBody())
            reject(n, "Executable sequence types require Sequential, Sequence or Empty");
        if(openStreamPresent(t))return Kind.ERASED;
        if(t.isUnion()) {
            var cases=unionCases(t);
            var finished = ((ClassOrInterface) unit.getLanguageModuleDeclaration("Finished")).getType();
            if (cases.stream().anyMatch(part -> part.isSubtypeOf(finished))) {
                var payload = ModelUtil.union(cases.stream().filter(part -> !part.isSubtypeOf(finished)).toList(), unit);
                var element = streamElement(payload, n);
                if (upstreamApplication() && numeric(element)) return new NextResult(element, true);
                return nextResult(element);
            }
            if(originalIterable!=null && cases.size()==2
                    && cases.stream().anyMatch(c->c.getDeclaration()==originalIterable.getTypeParameters().getFirst())
                    && cases.stream().anyMatch(c->c.getDeclaration()==originalIterable.getTypeParameters().getLast() || c.isExactly(unit.getNullType())))
                return OPEN_STREAM_OPTIONAL;
            if (sequences != null && cases.size() == 2 && cases.stream().anyMatch(c -> sequenceElement(c.getDeclaration())
                        || projectionParameter(c.getDeclaration()))
                    && cases.stream().anyMatch(c -> c.isExactly(unit.getNullType()))) return OPEN_STREAM_OPTIONAL;
            if (cases.stream().anyMatch(part -> part.isExactly(unit.getNullType()))
                    && cases.stream().allMatch(part -> part.isExactly(unit.getNullType()) || openStreamPresent(part)
                        || part.getDeclaration() instanceof TypeParameter parameter && openVirtualParameter(parameter)))
                return OPEN_STREAM_OPTIONAL;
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
        if (openVirtualUnion(t)) return Kind.ERASED;
        if (d instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter)
            return variables.containsKey(d) ? variables.get(d) : Kind.ERASED;
        if (linkedCharacter != null && d == linkedCharacter.character) return Kind.CHARACTER;
        if (linkedCharacter != null && linkedCharacter.application(t)) return linkedCharacter.protocols.get(d);
        if (usesAppliedClass(t)) return classApplication(t, n);
        if (sourceMemberClasses.containsKey(d)) {
            var applications = memberClassApplications.getOrDefault(d, List.of());
            for (var application : applications)
                if (application.application().isExactly(t)) return application.instance();
            reject(n, "Member class transport requires an executable checked class application");
        }
        if (references.containsKey(d)) {
            validateApplication(t, n);
            return references.get(d);
        }
        if (d == unit.getIntegerDeclaration()) return Kind.INTEGER;
        if (d == unit.getNullDeclaration() || d == unit.getNullValueDeclaration().getType().getDeclaration()) return Kind.NULL;
        if ((sourceLibrary || publishedIterationOwners.contains(owner)) && d == unit.getObjectDeclaration()) return OBJECT;
        if (sourceLibrary && d == unit.getAnythingDeclaration()) return Kind.ERASED;
        if (language(d,"Byte")) return Kind.BYTE;
        if (nativeNumbers!=null && d==nativeNumbers.floating()) return Kind.FLOAT;
        if (d == unit.getStringDeclaration()) return Kind.STRING;
        if (nullableString(t, unit)) return Kind.NULLABLE_STRING;
        if (booleanType(t)) return Kind.BOOLEAN;
        if(t.isUnion()) {
            var nominal = appliedNominalUnion(t, n);
            if (nominal != null) return nominal;
            var union=heterogeneous(unionCases(t),n);
            if(union!=null)return union;
        }
        reject(n, "Unsupported JVM scalar type: " + t.asString());
        throw new AssertionError();
    }

    private Kind appliedNominalUnion(Type type, Node site) {
        if (appliedClassBodies.isEmpty()) return null;
        var alternatives = unionCases(type).stream().map(Type::resolveAliases).toList();
        if (alternatives.stream().anyMatch(t -> !(t.getDeclaration() instanceof ClassOrInterface))) return null;
        Type common = null;
        for (var owner : appliedClassBodies.keySet()) {
            var projected = alternatives.getFirst().getSupertype(owner);
            if (usesAppliedClass(projected) && alternatives.stream().allMatch(t -> exactProjection(t, owner, projected))
                    && (common == null || projected.isSubtypeOf(common))) common = projected;
        }
        if (common != null) return classApplication(common, site);
        if (alternatives.size() != 2 || alternatives.stream().noneMatch(this::usesAppliedClass)) return null;
        var first = scalar(alternatives.getFirst(), site);
        var second = scalar(alternatives.getLast(), site);
        return first instanceof Reference && second instanceof Reference && !first.equals(second)
                ? new UnionValue(Set.of(first, second), false, false) : null;
    }

    private static boolean nominalUnion(Kind kind) {
        return kind instanceof UnionValue union && !union.nullable()
                && union.cases().stream().allMatch(Reference.class::isInstance);
    }

    private static boolean exactProjection(Type actual, ClassOrInterface owner, Type expected) {
        var projected = actual.getSupertype(owner);
        return projected != null && projected.isExactly(expected);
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
        return signature(entryLogical(result, site),
                unit.getCallableArgumentTypes(type).stream().map(input -> closed(input, site)).toList(), site);
    }

    private boolean entryMemberParameter(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return entryCallbackHelper(parameter) && entryMemberInput(parameterType(parameter)) != null;
    }
    private Type entryMemberInput(Type type) {
        var input = checkedEntryCallbackInput(type);
        if (input == null) return null;
        var result = unit.getCallableReturnType(type);
        return input.getTypeArgumentList().stream().anyMatch(component -> sameEntryComponent(result, component))
                ? input : null;
    }

    private Type checkedEntryCallbackInput(Type type) {
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return null;
        var parameters = unit.getCallableArgumentTypes(callable);
        if (parameters.size() != 1) return null;
        var input = parameters.getFirst().resolveAliases();
        if (!admittedEntry(input)
                || !unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(input), null, -1)))
            return null;
        return input;
    }
    private Callable entryMemberSignature(Type type, Type input, Node site) {
        return signature(closed(unit.getCallableReturnType(type), site),
                List.of(entryLogical(input, site)), site);
    }

    // Identity has a distinct logical kind and is admitted only at this bounded parameter site.
    private Kind parameterKind(org.eclipse.ceylon.model.typechecker.model.Parameter p, Node n) {
        if (publicSequenceFormals.contains(p.getModel())) return UpstreamIteration.PUBLIC_SEQUENTIAL;
        var iterationCarrier = publicIterationFormals.get(p.getModel());
        if (iterationCarrier != null) return iterationCarrier;
        if (upstreamBoundRefinement(p.getDeclaration()) != null) {
            var method = (org.eclipse.ceylon.model.typechecker.model.Function) p.getDeclaration();
            var variable = method.getTypeParameters().getFirst();
            var callback = ReifiedIterableMembers.refinementCallback(parameterType(p), variable, scalar(variable.getType(), n), unit);
            if (callback != null) return callback;
        }
        if ((!sourceLibrary) && p.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                && !p.isDefaulted() && !p.isSequenced()) {
            var failure = caughtFailure(p.getType());
            if (failure != null && failure != CaughtFailure.JVM_THROWABLE) return failure;
        }
        if (entryConstructorParameter(p)) return entryConstructorSignature(parameterType(p), n);
        if (entryMemberParameter(p)) {
            var type = parameterType(p);
            return entryMemberSignature(type, entryMemberInput(type), n);
        }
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
        if(parameter.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid())
            return signature(new Logical(Kind.VOID,List.of()),unit.getCallableArgumentTypes(type).stream().map(t->closed(t,site)).toList(),site);
        return scalar(type,site);
    }
    private Kind appliedFunctionParameter(org.eclipse.ceylon.model.typechecker.model.Parameter parameter, Type type, Node site) {
        var checked = specializedType(type).resolveAliases();
        if (checked.getDeclaration() == unit.getCallableDeclaration()
                && hasEntryOwner(unit.getCallableReturnType(checked)))
            return callable(checked, site, true);
        return appliedParameter(parameter, checked, site);
    }
    private boolean identityValue(Expr value) {
        return value.type() == Identity.IDENTIFIABLE
                || value.type() instanceof Reference r
                    && (linkedRuntimeObjects.values().stream().anyMatch(r::equals)
                        || referenceModels.get(r) instanceof org.eclipse.ceylon.model.typechecker.model.Class c
                            && c.getType().isSubtypeOf(unit.getIdentifiableType()));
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
        if (ENTRY_VALUE.equals(k)) reject(n, "Entry callable signatures require direct typed top-level helpers");
        if (k == FIXED_TUPLE) {
            if (!fixedCallableTuple(t, unit))
                reject(n, "Callable Tuple positions require a closed fixed scalar shape");
            return new Logical(k, unit.getTupleElementTypes(t).stream().map(position -> closed(position, n)).toList());
        }
        if (k.equals(OPTIONAL_FIXED_TUPLE))
            reject(n, "Fixed Tuple callable signatures require direct typed helpers");
        var sequence = sequenceShape(t);
        if (sequence != null) {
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
                else arguments.add((sequences != null && t.getDeclaration()==originalIterator) && argument.isNothing()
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
        return callable(t, n, false);
    }
    private Callable callable(Type t, Node n, boolean applied) {
        if (sourceLibrary) {
            var types = unit.getCallableArgumentTypes(t);
            if (!publishedProtocols.unaryCallable() || types.size() != 1
                    || !unit.getCallableTuple(t).isExactly(unit.getTupleType(types, null, -1)))
                reject(n, "JVM callable publication requires a supported public calling convention");
            var input = scalar(types.getFirst(), n);
            var result = scalar(unit.getCallableReturnType(t), n);
            if (!publicCallableReference(input) || !(publicCallableReference(result)
                    || result == Kind.BOOLEAN && publishedProtocols.nativeBooleanBox()))
                reject(n, "JVM callable publication requires checked reference carriers");
            return new Callable(PUBLIC_UNARY_CALLABLE, new Logical(result, List.of()), List.of(new Logical(input, List.of())));
        }
        var tuple = required(unit.getCallableTuple(t));
        var types = unit.getCallableArgumentTypes(t);
        // Nothing-input callbacks have declared inputs but no inhabitable argument tuple.
        if (emptyPredicateType(t) || emptyComparatorType(t)) return nothingInputSignature(t, n);
        if (unit.isCallableVariadic(t) || unit.getCallableRequiredParamCount(t) != types.size()
                || unit.getTupleMaximumLength(tuple) != types.size())
            reject(n, "Callables require one finite required positional signature");
        var parameters = types.stream().map(a -> closed(a, n)).toList();
        var resultType=unit.getCallableReturnType(t);
        var result = resultType.isExactly(unit.getAnythingType()) && voidCallableSite(n)
            ? new Logical(Kind.VOID,List.of())
            : applied && hasEntryOwner(resultType) ? entryLogical(resultType, n)
            : closed(resultType, n);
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
        if (!from.ranged() || to.ranged() || !from.acceptsArity(arity)
                || !from.result().equals(to.result())) return false;
        for (int i = 0; i < arity; i++) {
            var offered = to.parameters().get(i);
            var accepted = from.parameters().get(i);
            if (!offered.equals(accepted) && !(new OptionalValue(Kind.CHARACTER).equals(accepted.carrier())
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
        if (parameters.size() == 1 && requiredArity == 1
                && (result.carrier() == Kind.BOOLEAN || result.carrier() == Kind.VOID)
                && parameters.getFirst().carrier() instanceof Variable) {
            var erased = signature(result, List.of(new Logical(Kind.ERASED, List.of())), requiredArity, n);
            var view = new Callable(erased.binding(), result, parameters, requiredArity);
            return erasedCallbackViews.computeIfAbsent(view, ignored -> view);
        }
        for (var signature : signatures)
            if (signature.requiredArity() == requiredArity
                    && signature.result().equals(result) && signature.parameters().equals(parameters)) return signature;
        var signature = new Callable("$sig" + signatures.size(), result, parameters, requiredArity);
        signatures.add(signature); return signature;
    }

    private static boolean sharedErasedCallback(Callable from, Callable to) {
        return from.binding().equals(to.binding()) && from.result().equals(to.result())
                && erasedUnaryCallback(from) && erasedUnaryCallback(to)
                && !UpstreamCallable.accepts(from) && !UpstreamCallable.accepts(to)
                && !ReifiedIterableMembers.refinementCallback(from) && !ReifiedIterableMembers.refinementCallback(to);
    }

    private static boolean erasedUnaryCallback(Callable callback) {
        return callback.parameters().size() == 1 && callback.requiredArity() == 1
                && (callback.result().carrier() == Kind.BOOLEAN || callback.result().carrier() == Kind.VOID)
                && (callback.parameters().getFirst().carrier() == Kind.ERASED
                    || callback.parameters().getFirst().carrier() instanceof Variable);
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
            var capturedType = switch (d) {
                case org.eclipse.ceylon.model.typechecker.model.Function f when f.isParameter() -> parameterType(f.getInitializerParameter());
                case TypeParameter parameter when bindingKinds.get(parameter) == Kind.BOOLEAN -> unit.getBooleanType();
                default -> ((TypedDeclaration) d).getType();
            };
            var k = required(bindingKinds.get(d));
            if (!(k instanceof CallbackPack) && !(k instanceof Callable callable && (callable.ranged()
                    || d.isParameter() && appliedFunctionBodies.containsKey(d.getContainer())))
                    && !k.equals(frame.listedEntryPayload)
                    && !provenListCarrier(capturedType, k))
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
        if (sequences != null && (n.getSequencedArgument() == null || n.getSequencedArgument().getPositionalArguments().isEmpty())
                && n.getTypeModel().isExactly(unit.getIterableType(unit.getNothingType())))
            return new CastExpr(references.get(originalIterable), emptySequence(n), loc(n));
        if (n.getSequencedArgument() != null && n.getSequencedArgument().getPositionalArguments().stream()
                .anyMatch(Tree.SpreadArgument.class::isInstance))
            reject(n, "Registered enumerations require a checked scalar element and a bound Iterable tail");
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
        var nullability = reifiedStreamNullability() ? producerElementNullability(element, n) : null;
        var captures=producerCaptures(frame,n);
        var name="$producer"+nextProducer++;
        listedProducers.add(new ListedProducer(name,references.get(originalIterable),references.get(originalIterator),
            memberBinding(originalIterable.getDirectMember("iterator",null,false)),
            memberBinding(originalIterator.getDirectMember("next",null,false)),finishedSingleton(n),
            captures.fields(),frame.owner,yielded,loc(n),null,nullability,
            arraySequenceStorage ? producerElementDescriptor(element, n) : null));
        return new ConstructExpr(references.get(originalIterable),name,captures.values(),loc(n));
    }
    private Expr comprehension(Tree.SequenceEnumeration n,Frame frame) {
        var checked = CheckedProducerSyntax.from(n);
        if (checked == null) reject(n, "Comprehension requires one checked value generator, optional guard and yield");
        var iterator = checked.iterator();
        var input=iterator.getSpecifierExpression().getExpression();
        var sourceType=input.getTypeModel().resolveAliases();
        var applied=sourceType.getSupertype(originalIterable);
        if (applied == null)
            reject(input,"Comprehension requires an exact admitted Iterable source");
        if (array != null && sourceType.getDeclaration() == array.declaration())
            reject(input, "Array supports direct traversal");
        var source = privateIterationSource(expr(input), sourceType, input);
        if (nativeIterableReceiver(source) && applied.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType())) {
            source = iterationValue(publicIterable(source, input), required(references.get(originalIterable)),
                    sourceType, sourceType, input);
        }
        if (!admittedTraversalSource(sourceType, source))
            reject(input, "Comprehension requires an exact admitted Iterable source");
        var initialization = new MemberCall(references.get(originalIterator), source,
                memberBinding(originalIterable.getDirectMember("iterator", null, false)), List.of(), loc(input));
        streamApplication(applied,input);
        var inputType=applied.getTypeArgumentList().getFirst();
        var payload=element(inputType,input);
        var resultType=n.getTypeModel().getSupertype(originalIterable);
        if(resultType==null)reject(n,"Comprehension requires an Iterable result");
        streamApplication(resultType,n);
        if (nonemptyStream(resultType) && (checked.guard() != null || !nonemptyStream(applied)))
            reject(n,"A nonempty comprehension requires an unguarded nonempty source");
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
        var recovery = sequenceValueBoundary(new LocalRead(nextResult(payload), "$pulled", loc(variable)), payload, variable);
        Expr guard=null;
        Capture presence=null;
        if (checked.guard() != null) {
            var conditional = checked.guard();
            var conditions=conditional.getConditionList();
            if(conditions.getConditions().getFirst() instanceof Tree.ExistsCondition exists)
                presence=existsCapture(exists);
            else guard=condition(conditions);
        }
        var expression=checked.yield().getExpression();
        if(!expression.getTypeModel().isExactly(resultElement))reject(expression,"Comprehension result requires its exact logical yield type");
        // Admit the final logical element, independently of internal producer expressions.
        var yielded=boundary(expr(expression),nextResult(outputPayload),expression);
        var nullability = reifiedStreamNullability() ? producerElementNullability(resultElement, n) : null;
        var captures=producerCaptures(frame,n);
        producers.add(new Producer(name,references.get(originalIterable),references.get(originalIterator),
            memberBinding(originalIterable.getDirectMember("iterator",null,false)),memberBinding(originalIterator.getDirectMember("next",null,false)),
            finishedSingleton(n),captures.fields(),frame.owner,ProducerSource.ITERATOR,
            initialization,element,recovery,guard,presence,yielded,loc(n),closed(applied,input),closed(resultType,n),nullability,
            arraySequenceStorage ? producerElementDescriptor(resultElement, n) : null));
        return new ConstructExpr(references.get(originalIterable),name,captures.values(),loc(n));
    }

    private Expr producerElementNullability(Type element, Node site) {
        var at = loc(site);
        if (element.getDeclaration() == originalIterable.getTypeParameters().getFirst()) {
            self(site);
            var receiver = new FieldRead(required(references.get(owner)), "$owner", at);
            return new MemberCall(Kind.BOOLEAN, receiver, SEQUENCE_ADMITS_NULL, List.of(), at);
        }
        var callback = producerResultCallback(element, site);
        if (callback != null) return callbackNullability(callback, site);
        return admitsNull(element) ? new BooleanLiteral(true, at) : null;
    }

    private Expr producerElementDescriptor(Type element, Node site) {
        var known = knownElementDescriptor(element, site);
        if (known != null) return known;
        if (element.getDeclaration() == originalIterable.getTypeParameters().getFirst())
            return privateElementDescriptor(new FieldRead(required(references.get(owner)), "$owner", loc(site)), site);
        var callback = producerResultCallback(element, site);
        return callback == null ? null : callbackElementDescriptor(callback, site);
    }

    private Expr producerResultCallback(Type element, Node site) {
        if (!(element.getDeclaration() instanceof TypeParameter parameter)
                || !(parameter.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)) return null;
        for (var formal : method.getFirstParameterList().getParameters()) {
            var callable = parameterType(formal);
            if (callable.getDeclaration() != unit.getCallableDeclaration()
                    || !unit.getCallableReturnType(callable).isExactly(element)) continue;
            var capture = (LocalRead) localRead(formal.getModel(), site);
            return new FieldRead(capture.type(), capture.binding(), loc(site));
        }
        return null;
    }

    private boolean reifiedStreamNullability() {
        return arraySequenceStorage || streamTupleNullability || streamProjectionNullability || !scopedSequenceClasses.isEmpty();
    }

    private Expr callbackNullability(Expr source, Node site) {
        return new RuntimeCall(Kind.BOOLEAN, CeylonJvmCompiler.MAIN_CLASS, CALLABLE_RESULT_ADMITS_NULL,
                List.of(source), loc(site));
    }

    private Expr callbackElementDescriptor(Expr source, Node site) {
        return new RuntimeCall(NominalDescriptor.TYPE, CeylonJvmCompiler.MAIN_CLASS, CALLABLE_RESULT_DESCRIPTOR,
                List.of(source), loc(site));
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
        return closure(signature, checked, n.getParameterLists().getFirst().getParameters(),
                n.getExpression(), n.getBlock(), entryInput, n);
    }

    private Expr closure(Callable signature, Type checked, List<Tree.Parameter> checkedParameters,
            Tree.Expression resultExpression, Tree.Block statements, Type entryInput, Node n) {
        String name = "$closure" + nextClosure++;
        var frame = new Frame(true); frame.outer.addAll(bindingKinds.keySet()); frames.push(frame);
        var savedResult = functionResult; var savedLoops = new ArrayDeque<>(loops);
        boolean savedInitializer = initializerContext;
        functionResult = signature.result().carrier(); loops.clear(); initializerContext = false;
        try {
            var parameters = new ArrayList<Parameter>();
            for (var p : checkedParameters) {
                boolean inferred=p instanceof Tree.InitializerParameter && owner==originalIterable && libraryUnits.contains(current);
                if (!(p instanceof Tree.ValueParameterDeclaration) && !inferred) reject(p, "Lambda parameters must be inline typed values");
                var pm = required(p.getParameterModel());
                if(!inferred) {
                    var td = ((Tree.ValueParameterDeclaration)p).getTypedDeclaration(); annotations(td,false);
                    if (td.getType() instanceof Tree.ValueModifier || td.getType() instanceof Tree.FunctionModifier
                        || td.getAnnotationList() != null && !td.getAnnotationList().getAnnotations().isEmpty())
                        reject(p, "Lambda parameters require explicit inline types without modifiers");
                }
                if (pm.isDefaulted() || pm.isSequenced())
                    reject(p, "Lambda parameters require the checked fixed prefix and sequenced tail");
                var input = signature.parameters().get(parameters.size()).carrier();
                // The verified Empty predicate signature already represents its uninhabited input.
                Kind k;
                if (entryInput != null) k = entryKind(specializedType(pm.getType()).resolveAliases(), p);
                else k = input == Kind.BOTTOM && pm.getType().isNothing() ? input : closed(pm.getType(), p).carrier();
                frame.outer.remove(pm.getModel());
                bindingKinds.put(pm.getModel(), k); parameters.add(new Parameter(k, bind(pm.getModel())));
            }
            List<Statement> body;
            if (resultExpression != null) {
                var term=resultExpression.getTerm();
                var value = functionResult==Kind.VOID && term instanceof Tree.InvocationExpression call?call(call,true):expr(resultExpression);

                if(functionResult!=Kind.VOID)consume(value,functionResult,n);
                body = List.of(stmt(functionResult==Kind.VOID?"eval":"return", null, null, convertResult(value,functionResult,n), List.of(), List.of(), n));
            } else body = block(statements);
            var fields = new ArrayList<>(frame.captureOrder.stream().map(frame.captured::get).toList());
            var values = new ArrayList<>(captureArguments(fields, loc(n)));
            if (frame.owner) {
                fields.add(new Parameter(references.get(owner), "$owner"));
                values.add(new ThisExpr(references.get(owner), loc(n)));
            }
            if (fields.stream().mapToInt(p -> numeric(p.type()) && p.type()!=Kind.BYTE ? 2 : 1).sum() > 254)
                reject(n, "Closure capture exceeds JVM constructor parameter-slot limit");
            closures.add(new Closure(name, signature, fields,
                    new Function("$invoke", functionResult, parameters, body, loc(n)), frame.owner, loc(n),
                    (sourceLibrary || publishedIterationOwners.contains(owner)) ? required(references.get(owner)) : null, List.of()));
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
        if (appliedFunctionBodies.containsKey(f)) reject(n, "Applied generic functions require a direct invocation");
        if (nonReturningFunctions.contains(f))
            reject(n, "Nothing-result function values are unsupported");
        if (receiver == null && ordinaryApplicationFunctions.contains(f)
                && f.getFirstParameterList().getParameters().stream().anyMatch(org.eclipse.ceylon.model.typechecker.model.Parameter::isDefaulted)
                && n instanceof Tree.StaticMemberOrTypeExpression member)
            return defaultedReference(member, f);
        var published = receiver == null ? null : publishedProtocolSlot(f);
        if (published != null && !published.reifiedResult() && n instanceof Tree.StaticMemberOrTypeExpression member) {
            var formals = f.getFirstParameterList().getParameters();
            var signature = published.arities().size() > 1
                    ? defaultedSignature(member, f, formals) : (Callable) scalar(callableType, n);
            return finiteClosure(signature, receiver, (captured, arguments) -> {
                var inputs = new ArrayList<Expr>();
                for (int i = 0; i < arguments.size(); i++)
                    inputs.add(publicProtocolArgument(arguments.get(i), published.arguments().get(i), n));
                var value = publishedProtocolInvocation(published, captured, inputs, n);
                return publishedProtocolResult(published, value, unit.getCallableReturnType(callableType), n);
            }, n);
        }
        if (receiver != null && memberDefaultRoot(f) != null && n instanceof Tree.StaticMemberOrTypeExpression member
                && ReifiedIterableMembers.direct(member))
            return defaultedMemberReference(member, f, receiver);
        if (f.isDeclaredVoid() && !f.getTypeParameters().isEmpty() || !f.getTypeParameters().isEmpty() && !genericMember(f) && (receiver!=null || !f.isToplevel())
                || receiver != null && f.getParameterLists().size() != 1)
            reject(n, "Function references require non-generic non-void required signatures");
        for (var p : f.getFirstParameterList().getParameters())
            if (p.isDefaulted() || p.isSequenced())
                reject(n, "Function references require checked argument parameters");
        boolean ownCollector = false;
        if (receiver != null && !f.isShared()) reject(n, "Bound references require shared methods");
        if (receiver != null) {
            checkStreamSlotReceiver(f, receiver, n);
            var shape = sequenceShape(receiverType, receiver);
            var logical = shape != null && listType(receiverType, sequences) ? closedSequence(shape, n) : closed(receiverType, n);
            if (open(logical)) reject(n, "Open bound receivers are unsupported");
        }
        if(!f.getTypeParameters().isEmpty()) {
            if (!sourceLibrary && upstreamApplication()
                    && f.getTypeParameters().stream().anyMatch(parameter -> upstreamNonemptyVariable(parameter, unit)))
                reject(n, "Generic nonempty Iterable helpers require direct calls");
            if(!(n instanceof Tree.StaticMemberOrTypeExpression member) || !(member.getTypeArguments() instanceof Tree.TypeArgumentList)
                    || member.getTypeArguments().getTypeModels().size()!=f.getTypeParameters().size()
                    || member.getTarget().getDeclaration()!=f) reject(n,"Generic function values require explicit complete type arguments");
            var member=(Tree.StaticMemberOrTypeExpression)n;
            if(genericMember(f))memberActuals(f,member.getTarget().getTypeArgumentList(),n);
            else for(var t:member.getTarget().getTypeArgumentList()) if(!numericFunction(f) || !nativeType(t)) closedArgument(t,n);
            orderingActual(f,member.getTarget().getTypeArgumentList(),n);
            if(!member.getTarget().getFullType().isExactly(n.getTypeModel())) reject(n,"Function value requires its exact substituted signature");
        }
        var signature = (Callable) scalar(callableType, n);
        if(elementAccess(f) && (!(n instanceof Tree.StaticMemberOrTypeExpression m)
                || !m.getTarget().getFullType().isExactly(n.getTypeModel())))
            reject(n,"Stream method values require their exact substituted signatures");
        if(open(new Logical(signature,List.of()))) reject(n,"Function values require closed signatures");
        var checkedParameters = unit.getCallableArgumentTypes(callableType);
        var application = receiver == null ? null : appliedMemberApplication(receiver, f);
        var parameters = new ArrayList<Parameter>(); var args = new ArrayList<Expr>();
        if (receiver != null) args.add(new LocalRead(receiver.type(), "$receiver", loc(n)));
        for (int i = 0; i < signature.parameters().size(); i++) {
            var k = signature.parameters().get(i).carrier();
            parameters.add(new Parameter(k, "$arg" + i));
            var input=new LocalRead(k, "$arg" + i, loc(n));
            var formal = f.getFirstParameterList().getParameters().get(i);
            var physical = receiver == null ? parameterKind(formal, n)
                    : application == null ? memberParameterKind(f, i, n)
                    : scalar(application.getTypedParameter(formal).getFullType(), n);
            var checked = checkedParameters.get(i);
            var transported = iterationValue(input, physical, checked, checked, n);
            args.add(checkedCallableOperand(transported, physical, parameterType(formal), checked, n));
        }
        if (receiver != null && n instanceof Tree.StaticMemberOrTypeExpression member)
            args.addAll(streamDescriptorArguments(f, member));
        Kind rawKind = receiver == null ? functionResult(f, 1, n) : appliedMemberResult(f, application, n);
        Expr value;
        if (receiver == null) {
            value = new DirectCall(rawKind, bind(f), args, loc(n));
        } else if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(receiver.type())
                && UpstreamIteration.integerRangeOrEmpty(receiverType, unit)
                && n instanceof Tree.QualifiedMemberExpression member && UpstreamIteration.iterator(member)) {
            value = new RuntimeMemberCall(UpstreamIteration.PUBLIC_CURSOR, publicIterable(args.getFirst(), n),
                    "iterator", List.of(), loc(n));
        } else {
            value = new MemberCall(rawKind, args.getFirst(), memberBinding(f), args.subList(1, args.size()), loc(n));
        }
        var checkedResult = unit.getCallableReturnType(callableType);
        value = iterationValue(value, signature.result().carrier(), checkedResult, checkedResult, n);
        value = receiver == null ? boundary(value, signature.result().carrier(), n)
                : memberResultBoundary(f, value, signature.result().carrier(), n);
        consume(value, signature.result().carrier(), n);
        return fixedClosure(signature, receiver, parameters, value, n);
    }

    private Expr fixedClosure(Callable signature, Expr receiver, List<Parameter> parameters, Expr value, Tree.Term site) {
        String name = "$closure" + nextClosure++;
        var result = signature.result().carrier();
        var captures = receiver == null ? List.<Parameter>of() : List.of(new Parameter(receiver.type(), "$receiver"));
        var body = stmt(result == Kind.VOID ? "eval" : "return", null, null, value, List.of(), List.of(), site);
        closures.add(new Closure(name, signature, captures,
                new Function("$invoke", result, parameters, List.of(body), loc(site)), false, loc(site),
                null, List.of()));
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
        if(declaration == originalIterable || declaration == originalIterator) { streamApplication(t,n);return; }
        if (publishedIterationOwners.contains(declaration)) return;
        if (array != null && declaration == array.declaration()) {
            if (t.getTypeArgumentList().size() != 1 || !t.getVarianceOverrides().isEmpty())
                reject(n, "Array requires an exact invariant element type");
            element(t.getTypeArgumentList().getFirst(), n);
            return;
        }
        var parameters = ((org.eclipse.ceylon.model.typechecker.model.ClassOrInterface)declaration).getTypeParameters();
        var arguments = t.getTypeArgumentList();
        if (parameters.size() != arguments.size()) reject(n, "Generic source application requires all type arguments");
        if (selectedSequenceBody() && streamClassBodies.containsKey(declaration)
                && parameters.size() == 1 && t.getVarianceOverrides().isEmpty()) {
            var stream = t.getSupertype(originalIterable);
            if (stream != null && stream.getTypeArgumentList().getFirst().isExactly(arguments.getFirst())) {
                element(arguments.getFirst(), n);
                return;
            }
        }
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
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function f && multipleTypeMember(f)) return;
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function f && (ordering(f) || projected(f) || numericFunction(f))) return;
        var libraryOwner = declaration instanceof ClassOrInterface c && !sourceOwners.contains(c) && !streamClassBodies.containsKey(c) ? c : null;
        for (var parameter : declaration.getTypeParameters()) {
            if (parameter.isDefaulted() || parameter.isConstrained() && !typeActuals.containsKey(parameter) || parameter.isTypeConstructor())
                reject(n, "Generic defaults, constraints and higher-kinded parameters are unsupported");
            if (libraryOwner != null && (parameter.isContravariant()
                    || parameter.isCovariant() && libraryOwner instanceof org.eclipse.ceylon.model.typechecker.model.Class
                        && !sequenceStorageClass(libraryOwner)))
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

    private boolean allowedImport(Declaration d) {
        if (sourceLibrary && publishedProtocols.owner(d) != null) return true;
        if (sequences != null && d == sequences.list().declaration())
            return false;
        return RuntimeTopLevels.header(d)
                || publishedProtocols != null && (publishedProtocols.singleton(d) != null
                    || publishedProtocols.unaryCallable() && d == d.getUnit().getCallableDeclaration())
                || linkedCharacter != null && (d == linkedCharacter.character || linkedCharacter.protocols.containsKey(d))
                || (!sourceLibrary || linkedNativeThrowables) && caughtFailure(d) != null
                || originalResources != null && d == originalResources.throwable()
                || originalEntry != null && d == originalEntry.declaration()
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
        if (list == null || comparableOwners.contains(n) || comparisonOwners.contains(n) || streamMetadata.contains(n)
                || originalResources != null && originalResources.ownsMetadata(n)) return;
        if (metadataSites.contains(n)) return;
        boolean finished = finishedOwners.contains(n);
        if (list.getAnonymousAnnotation() != null && !finished) reject(list, "Documentation annotations are outside JVM scalar scope");
        for (var a : list.getAnnotations()) {
            if (finished && (a == list.getAnnotations().get(0) || a == list.getAnnotations().get(1))) continue;
            if (!(a.getPrimary() instanceof Tree.BaseMemberExpression m)
                    || !allowed.stream().anyMatch(name -> language(m.getDeclaration(), name))
                    || a.getPositionalArgumentList() == null
                    || !a.getPositionalArgumentList().getPositionalArguments().isEmpty()
                    || a.getNamedArgumentList() != null)
                reject(a, "Unsupported annotation for JVM scalar declaration");
        }
    }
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
    private boolean selectNumeric(TypecheckResult checked, List<CheckedUnit> units) {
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
            if (!upstreamRuntime) {
                var source = checked.units().getFirst();
                diagnostics.add(diagnostic(source.sourceName(), source.compilationUnit(), Diagnostic.Origin.UNSUPPORTED,
                        "Numeric protocols require the pinned historical language runtime JAR"));
                return false;
            }
            libraryUnits.add(candidate.unit()); comparableOwners.addAll(candidate.metadataOwners());
            arithmeticOwners.put(candidate.declaration().getName(),candidate.declaration());
            if (publishedProtocols != null) {
                var published = publishedProtocols.owner(candidate.declaration());
                if (published != null) {
                    publishedClassNames.put(candidate.declaration(), published);
                    publishedUnits.add(candidate.unit());
                }
            }
            syntax(candidate.unit().compilationUnit(),candidate.unit().sourceName(),candidate.metadata(),diagnostics);
            units.add(candidate.unit());
        }
        return true;
    }
    Application lower(TypecheckResult checked, EntryPoint entry) {
        return lower(checked, entry, null);
    }
    private PublishedProtocols publishedProtocols;
    private record LibraryImport(CheckedUnit unit, Tree.ImportMemberOrType site) {}
    private final Set<Tree.AnyMethod> failedLibraryFunctions = Collections.newSetFromMap(new IdentityHashMap<>());

    Application lowerLibrary(TypecheckResult checked, LanguageRuntime runtime, PublishedProtocols protocols) {
        sourceLibrary = true;
        publishedProtocols = protocols;
        return lower(checked, null, runtime);
    }
    private final Map<Declaration, org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member> publishedPlatform = new IdentityHashMap<>();
    private final Set<Declaration> publishedNative = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<ClassOrInterface, VerifiedRuntimeObjects> nativeObjects = new IdentityHashMap<>();
    private final Set<ClassOrInterface> publishedSingletons = Collections.newSetFromMap(new IdentityHashMap<>());

    private final Map<Declaration, Integer> publishedNativeConstructorArities = new IdentityHashMap<>();
    private final Set<ClassOrInterface> reifiedNativeBases = Collections.newSetFromMap(new IdentityHashMap<>());

    private Function publishedFormal(TypedDeclaration formal, Node site) {
        var parameters = new ArrayList<Parameter>();
        var result = CheckedLibraryExports.carrier(formal.getType());
        if (formal instanceof org.eclipse.ceylon.model.typechecker.model.Function method) {
            for (var argument : method.getFirstParameterList().getParameters())
                parameters.add(new Parameter(CheckedLibraryExports.carrier(parameterType(argument)), bind(argument.getModel())));
            if (method.isDeclaredVoid()) result = Kind.VOID;
        }
        var binding = bind(formal);
        return new Function(binding, result, parameters, List.of(), loc(site), BodyKind.ABSTRACT, binding);
    }

    private boolean publicIterationInput(org.eclipse.ceylon.model.typechecker.model.Function method) {
        return method.isShared() && method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1
                && method.getFirstParameterList().getParameters().stream().anyMatch(parameter ->
                        parameter.getType().resolveAliases().getDeclaration() == originalIterable);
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
        if (sourceLibrary) return;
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
    private final Map<ClassOrInterface, String> publishedClassNames = new IdentityHashMap<>();
    private final Set<CheckedUnit> publishedUnits = Collections.newSetFromMap(new IdentityHashMap<>());

    private record LinkedObjectProperty(Reference receiver, String getter, Kind result) {}
    private final Map<Declaration, LinkedObjectProperty> linkedRuntimeProperties = new IdentityHashMap<>();

    private void selectLinkedRuntimeObjects(List<CheckedUnit> units, LanguageRuntime runtime) {
        if (runtime == null) return;
        var demand = new Visitor() {
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                bindObject(member.getDeclaration());
                super.visit(member);
            }
            @Override public void visit(Tree.ImportMemberOrType member) {
                bindObject(member.getDeclarationModel());
                super.visit(member);
            }
            private void bindObject(Declaration declaration) {
                if (!(declaration instanceof Value value) || !RuntimeTopLevels.header(value) || linkedRuntimeObjects.containsKey(value)
                        || value.getType() == null
                        || !(value.getType().getDeclaration() instanceof ClassOrInterface model)
                        || !model.isAnonymous()) return;
                if (value.getType().isSubtypeOf(value.getUnit().getBooleanType())) return;
                var receiver = RuntimeTopLevels.singleton(value, runtime.members());
                if (receiver == null) return;
                linkedRuntimeObjects.put(value, receiver);
                references.put(model, receiver);
                referenceModels.put(receiver, model);
                for (var member : model.getMembers()) {
                    if (!(member instanceof Value property) || !property.isShared() || property.isVariable()) continue;
                    var result = CheckedLibraryExports.carrier(property.getType());
                    var getter = CheckedLibraryExports.memberName(property);
                    var descriptor = CheckedLibraryExports.descriptor(List.of(), result);
                    if (!runtime.members().contains(receiver.binding(), getter, descriptor)
                            && property.getRefinedDeclaration() == property.getUnit().getObjectDeclaration().getDirectMember("string", null, false))
                        getter = "toString";
                    if (runtime.members().contains(receiver.binding(), getter, descriptor))
                        linkedRuntimeProperties.put(property, new LinkedObjectProperty(receiver, getter, result));
                }
            }
        };
        for (var source : units) visitDemand(source, demand);
    }

    private boolean selectPublishedOrdering(TypecheckResult checked, LanguageRuntime runtime, List<CheckedUnit> units,
            boolean implementationDemand) {
        var comparison = checked.executableComparisonUnit();
        var comparable = checked.executableComparableUnit();
        if (runtime == null || sourceLibrary || comparison == null || comparable == null) return false;
        var owners = new LinkedHashMap<ClassOrInterface, String>();
        for (var declaration : comparison.unit().compilationUnit().getDeclarations()) {
            var model = declaration instanceof Tree.ObjectDefinition item ? item.getAnonymousClass()
                    : (ClassOrInterface) declaration.getDeclarationModel();
            owners.put(model, publishedOwner(declaration.getDeclarationModel()));
            if (declaration instanceof Tree.ObjectDefinition item) {
                var binary = owners.get(model);
                if (!runtime.members().containsStatic(binary, "get_", "()L" + binary.replace('.', '/') + ";")) return false;
            }
        }
        var slots = new IdentityHashMap<Declaration, String>();
        for (var entry : owners.entrySet()) {
            for (var declaration : entry.getKey().getMembers()) {
                if (!(declaration instanceof TypedDeclaration typed) || !typed.isShared()) continue;
                var name = CheckedLibraryExports.memberName(typed);
                var parameters = CheckedLibraryExports.argumentCarriers(typed);
                var result = CheckedLibraryExports.carrier(typed.getType());
                if (runtime.members().contains(entry.getValue(), name, CheckedLibraryExports.descriptor(parameters, result)))
                    slots.put(typed, name);
            }
        }
        if (!implementationDemand && !demandPublishedOrdering(checked, comparison, comparable))
            return false;
        selectPublishedComparison(comparison, units, owners, slots);
        return true;
    }

    private void selectPublishedComparison(VerifiedComparisonUnit comparison, List<CheckedUnit> units,
            Map<ClassOrInterface, String> owners, Map<Declaration, String> slots) {
        comparisonOwners.addAll(comparison.metadataOwners());
        publishedClassNames.putAll(owners);
        bindings.putAll(slots);
        publishedUnits.add(comparison.unit());
        libraryUnits.add(comparison.unit());
        units.add(comparison.unit());
    }

    private boolean demandPublishedOrdering(TypecheckResult checked, VerifiedComparisonUnit comparison,
            VerifiedComparableUnit comparable) {
        boolean[] demanded = {false};
        for (var source : checked.units()) source.compilationUnit().visit(new Visitor() {
            @Override public void visitAny(Node node) {
                var declaration = switch (node) {
                    case Tree.StaticMemberOrTypeExpression member -> member.getDeclaration();
                    case Tree.Type type when type.getTypeModel() != null -> type.getTypeModel().getDeclaration();
                    case Tree.Term term when term.getTypeModel() != null -> term.getTypeModel().getDeclaration();
                    default -> null;
                };
                if (declaration != null && (comparison.owns(declaration) || comparable.owns(declaration)))
                    demanded[0] = true;
                if (!demanded[0]) super.visitAny(node);
            }
        }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Public declaration demand failed", e); }));
        return demanded[0];
    }

    private static String publishedOwner(Declaration declaration) {
        return declaration.getUnit().getPackage().getNameAsString() + "."
                + SourceLibrarySymbols.ownerName(declaration.getName(), declaration instanceof ClassOrInterface);
    }

    private static Declaration parameterRead(Tree.Term term) {
        return ungroup(term) instanceof Tree.BaseMemberExpression member ? member.getDeclaration() : null;
    }

    private String publicIterationInput(Declaration parameter) {
        return bind(parameter) + "$input";
    }

    private Expr publicIterationRead(Tree.Term term) {
        var parameter = parameterRead(term);
        if (publicIterationFormals.get(parameter) != UpstreamIteration.PUBLIC_ITERABLE) return expr(term);
        if (frames.stream().noneMatch(frame -> frame.outer.contains(parameter)))
            return new LocalRead(UpstreamIteration.PUBLIC_ITERABLE, publicIterationInput(parameter), loc(term));
        var checked = term.getTypeModel();
        return iterationValue(expr(term), UpstreamIteration.PUBLIC_ITERABLE, checked, checked, term);
    }

    private static boolean optionalInteger(Type type, Unit checking) {
        return type != null && type.isExactly(checking.getOptionalType(checking.getIntegerType()));
    }

    private void selectPublicIterationFormals(List<CheckedUnit> units) {
        if (reifiedIterableMembers == null) return;
        for (var checked : units) for (var declaration : checked.compilationUnit().getDeclarations()) {
            if (!(declaration instanceof Tree.AnyMethod syntax)) continue;
            var method = syntax.getDeclarationModel();
            if (!method.isToplevel() || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1) continue;
            var formals = method.getFirstParameterList().getParameters();
            var checking = syntax.getUnit();
            if (formals.stream().anyMatch(formal -> formal.isDefaulted() || formal.isSequenced())) continue;
            var streams = formals.stream().filter(formal -> {
                var type = formal.getType().resolveAliases();
                var application = ReifiedIterableMembers.iterable(type, checking);
                return type.getDeclaration() == checking.getIterableDeclaration() && application != null
                        && optionalInteger(application.getTypeArgumentList().getFirst(), checking);
            }).toList();
            if (streams.isEmpty()) continue;
            boolean usesPublicCallable = false;
            for (var formal : formals) {
                var callable = parameterType(formal);
                if (callable.getDeclaration() != checking.getCallableDeclaration()) continue;
                var positions = checking.getCallableArgumentTypes(callable);
                var result = checking.getCallableReturnType(callable);
                if (positions.isEmpty() || !optionalInteger(positions.getLast(), checking)
                        || ReifiedIterableMembers.scalar(result, checking) == null
                        || positions.size() == 2 && !positions.getFirst().isExactly(result)) continue;
                var carrier = UpstreamCallable.signature(callable, checking);
                if (carrier != null) {
                    publicIterationFormals.put(formal.getModel(), carrier);
                    usesPublicCallable = true;
                }
            }
            if (usesPublicCallable) for (var stream : streams)
                publicIterationFormals.put(stream.getModel(), UpstreamIteration.PUBLIC_ITERABLE);
        }
    }

    Application lower(TypecheckResult checked, EntryPoint entry, LanguageRuntime runtime) {
        originalEntry = checked.executableEntry();
        languageRuntime = runtime;
        upstreamRuntime = runtime != null;
        if (runtime != null && runtime.owns(LanguageRuntime.FINISHED)) {
            linkedFinished = Objects.requireNonNull(checked.executableFinishedUnit());
        }
        if (upstreamRuntime && !sourceLibrary)
            reifiedIterableMembers = runtime.reifiedIterableMembers();
        if (upstreamRuntime) {
            linkedInteger = true;
            upstreamScalarMembers = runtime.upstreamMembers();
            linkedCharacter = new UpstreamCharacter(checked.units().getFirst().compilationUnit().getUnit(), upstreamScalarMembers);
            if (!sourceLibrary) publishedProtocols = PublishedProtocols.resolveNumeric(checked, runtime);
        }
        javaBindings = checked.javaBindings();
        nativeNumbers=checked.executableNativeNumbers();
        var units = new ArrayList<>(checked.units());
        indexMemberClasses(units);
        selectPublishedOrdering(checked, runtime, units, false);
        selectNothing(checked, units);
        selectResourceProtocols(checked, units);
        var libraryDeclarations = new IdentityHashMap<Declaration, Tree.AnyMethod>();
        var declaringUnits = new IdentityHashMap<Tree.AnyMethod, CheckedUnit>();
        for (var libraryUnit : checked.libraryFunctionUnits()) {
            for (var declaration : libraryUnit.compilationUnit().getDeclarations()) {
                if (declaration instanceof Tree.AnyMethod method && method.getDeclarationModel().isShared()
                        && !method.getDeclarationModel().isNative()) {
                    libraryDeclarations.put(method.getDeclarationModel(), method);
                    declaringUnits.put(method, libraryUnit);
                }
            }
        }
        var pending = new ArrayDeque<Tree.AnyMethod>();
        var demanded = Collections.newSetFromMap(new IdentityHashMap<Tree.AnyMethod, Boolean>());
        var imports = new IdentityHashMap<Tree.AnyMethod, List<LibraryImport>>();
        var dependents = new IdentityHashMap<Tree.AnyMethod, Set<Tree.AnyMethod>>();
        var demandVisitor = new Visitor() {
            CheckedUnit importingSource;
            Tree.AnyMethod checkedBody;
            private void demand(Declaration declaration) {
                var method = libraryDeclarations.get(declaration);
                if (method == null) return;
                if (checkedBody != null) dependents.computeIfAbsent(method,
                        ignored -> Collections.newSetFromMap(new IdentityHashMap<>())).add(checkedBody);
                if (demanded.add(method)) pending.addLast(method);
            }
            @Override public void visit(Tree.AnnotationList annotations) {}
            @Override public void visit(Tree.BaseMemberExpression member) {
                demand(member.getDeclaration());
                super.visit(member);
            }
            @Override public void visit(Tree.ImportMemberOrType imported) {
                var declaration = imported.getDeclarationModel();
                var body = libraryDeclarations.get(declaration);
                if (importingSource != null && body != null)
                    imports.computeIfAbsent(body, ignored -> new ArrayList<>()).add(new LibraryImport(importingSource, imported));
                demand(declaration);
                super.visit(imported);
            }
        };
        demandVisitor.setExceptionHandler((e, n) -> { throw new IllegalStateException("Library selection failed", e); });
        for (var u : checked.units()) {
            demandVisitor.importingSource = u;
            visitDemand(u, demandVisitor);
        }
        demandVisitor.importingSource = null;
        while (!pending.isEmpty()) {
            var method = pending.removeFirst();
            var libraryUnit = declaringUnits.get(method);
            libraryUnits.add(libraryUnit);
            Set<Node> docs = Collections.newSetFromMap(new IdentityHashMap<>());
            method.visit(new Visitor() {
                @Override public void visit(Tree.Declaration site) {
                    metadataSites.add(site);
                    super.visit(site);
                }
                @Override public void visit(Tree.AnnotationList annotations) {
                    annotations.visit(new Visitor() {
                        @Override public void visitAny(Node n) { docs.add(n); super.visitAny(n); }
                    });
                }
            });
            selectedOwners.computeIfAbsent(libraryUnit, key -> Collections.newSetFromMap(new IdentityHashMap<>())).add(method);
            int before = diagnostics.size();
            syntax(method, libraryUnit.compilationUnit(), libraryUnit.sourceName(), docs, diagnostics);
            if (diagnostics.subList(before, diagnostics.size()).stream().anyMatch(d ->
                    d.severity() == Diagnostic.Severity.ERROR && d.origin() == Diagnostic.Origin.UNSUPPORTED))
                failedLibraryFunctions.add(method);
            if (!units.contains(libraryUnit)) units.add(libraryUnit);
            demandVisitor.checkedBody = method;
            method.visit(demandVisitor);
        }
        selectStoredRanges(checked.executableSpan(), units);
        selectSourceAppliedHierarchies(checked.units());
        selectPublicIterationFormals(checked.units());
        selectPublicSequenceCarriers(checked.units());
        selectStreams(checked,units);
        checkSequenceProjectionTransport(checked.units());
        if (!selectNumeric(checked, units)) return new Application(List.of(), null);
        selectFinished(checked, units);
        var comparable = checked.executableComparableUnit();
        boolean[] selectedComparable = {false};
        if (comparable != null && publishedProtocols != null
                && publishedProtocols.owner(comparable.declaration().getDeclarationModel()) != null) {
            originalComparable = comparable.declaration().getDeclarationModel();
            comparableOwners.addAll(comparable.metadataOwners());
            publishedUnits.add(comparable.unit());
        }
        if (comparable != null && !publishedUnits.contains(comparable.unit())) {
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
                if (!upstreamRuntime) {
                    var source = checked.units().getFirst();
                    diagnostics.add(diagnostic(source.sourceName(), source.compilationUnit(), Diagnostic.Origin.UNSUPPORTED,
                            "Comparable requires the pinned historical language runtime JAR"));
                    return new Application(List.of(), null);
                }
                originalComparable = comparable.declaration().getDeclarationModel();
                libraryUnits.add(comparable.unit()); comparableOwners.addAll(comparable.metadataOwners());
                syntax(comparable.unit().compilationUnit(), comparable.unit().sourceName(), comparable.metadata(), diagnostics);
                units.add(comparable.unit());
            }
        }
        var comparison = checked.executableComparisonUnit();
        if (comparison != null && !publishedUnits.contains(comparison.unit())) {
            boolean[] selected = {selectedComparable[0]};
            for (var u : List.copyOf(units)) visitDemand(u, new Visitor() {
                @Override public void visit(Tree.CompareOp n) {
                    if(nativeType(n.getLeftTerm().getTypeModel()) || characterType(n.getLeftTerm().getTypeModel())) selected[0]=true;
                    super.visit(n);
                }
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    if((nativeType(n.getPrimary().getTypeModel()) || characterType(n.getPrimary().getTypeModel()))
                            && n.getTypeModel() != null && comparison.owns(n.getTypeModel().getDeclaration())) selected[0]=true;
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
            if (selected[0] && !upstreamRuntime) {
                var source = checked.units().getFirst();
                diagnostics.add(diagnostic(source.sourceName(), source.compilationUnit(), Diagnostic.Origin.UNSUPPORTED,
                        "Comparison requires the pinned historical language runtime JAR"));
                return new Application(List.of(), null);
            }
            if (selected[0] && !selectPublishedOrdering(checked, runtime, units, true)) {
                libraryUnits.add(comparison.unit()); comparisonOwners.addAll(comparison.metadataOwners());
                syntax(comparison.unit().compilationUnit(), comparison.unit().sourceName(), comparison.metadata(), diagnostics);
                units.add(comparison.unit());
            }
        }
        selectLinkedRuntimeObjects(units, runtime);
        var application = lowerUnits(units, entry);
        var failed = new ArrayDeque<>(failedLibraryFunctions);
        while (!failed.isEmpty())
            for (var dependent : dependents.getOrDefault(failed.removeFirst(), Set.of()))
                if (failedLibraryFunctions.add(dependent)) failed.addLast(dependent);
        for (var imported : imports.entrySet()) if (failedLibraryFunctions.contains(imported.getKey()))
            for (var site : imported.getValue())
                diagnostics.add(diagnostic(site.unit().sourceName(), site.site(), Diagnostic.Origin.UNSUPPORTED,
                        "Imported declaration requires an executable checked JVM body: "
                                + imported.getKey().getDeclarationModel().getName()));
        return application;
    }

    private Application lowerUnits(List<CheckedUnit> units, EntryPoint entry) {
        for (var u : units) for (var d : declarations(u))
            if (d instanceof Tree.AnyMethod m) {
                var model = required(m.getDeclarationModel()); functions.add(model); bind(model);
                if (requiresAppliedFunction(model) || storedSpan != null && (storedSpan.factory().getDeclarationModel() == model
                        || storedSpan.measure().factory().getDeclarationModel() == model))
                    appliedFunctionBodies.put(model, new FunctionBody(u, m, bind(model)));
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
        if (publishedProtocols != null) {
            publishedProtocols.registerTypes(references, referenceModels);
            for (var member : publishedProtocols.slotDeclarations()) {
                members.add(member);
                memberRoots.putIfAbsent(member, member);
            }
        }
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
        registerGenericMemberVariables(members);
        selectLocalObjectMembers(units);
        for (var member:members) if (equalityRefinement(member)) bindings.put(member,"equals");
        if (upstreamRuntime && objectString != null) bindings.put(objectString, "toString");
        String entryBinding = null;
        var objects = new ArrayList<ObjectType>();
        var lowered = new ArrayList<Function>();
        var values = new ArrayList<TopLevelValue>();
        for (var u : units) {
            if (publishedUnits.contains(u) || linkedFinished != null && u == linkedFinished.unit()) continue;
            current = u; unit = u.compilationUnit().getUnit();
            if (u.compilationUnit().getImportList() != null
                    && !(libraryUnits.contains(u) && appliedClassBodies.values().stream().anyMatch(body -> body.unit() == u)))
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
                    if (libraryUnits.contains(u) && d instanceof Tree.ClassDefinition klass
                            && appliedClassBodies.containsKey(klass.getDeclarationModel())) continue;
                    if (d instanceof Tree.ObjectDefinition || d instanceof Tree.ClassDefinition || d instanceof Tree.InterfaceDefinition)
                        objects.add(objectType(d));
                    else if (d instanceof Tree.ClassDeclaration)
                        reject(d, "Unsupported JVM scalar syntax: ClassDeclaration");
                    else if (d instanceof Tree.AnyMethod m) {
                        if (!appliedFunctionBodies.containsKey(m.getDeclarationModel())) lowered.add(function(m));
                    } else if (d instanceof Tree.AttributeGetterDefinition getter && publishedNative.contains(getter.getDeclarationModel())) {
                        var result = scalar(getter.getDeclarationModel().getType(), getter);
                        functionResult = result;
                        lowered.add(new Function(bind(getter.getDeclarationModel()), result, List.of(),
                                block(getter.getBlock(), null), loc(getter)));
                    }
                    else if (d instanceof Tree.AttributeDeclaration attribute && topLevelValues.contains(attribute.getDeclarationModel()))
                        values.add(topLevelValue(attribute));
                    else if (d instanceof Tree.AttributeGetterDefinition getter && nonReturningGetters.contains(getter.getDeclarationModel()))
                        values.add(topLevelBlockGetter(getter));
                    else reject(d, "Only top-level functions and admitted reference declarations are executable");
                } catch (Rejected ignored) {
                    if (d instanceof Tree.AnyMethod method && libraryUnits.contains(u)) failedLibraryFunctions.add(method);
                }
                finally { loops.clear(); }
            }
        }
        if (entry != null && entryBinding == null && diagnostics.stream().noneMatch(d -> d.message().startsWith("Entry must")))
            diagnostics.add(diagnostic(entry.packageName() + "::" + entry.functionName(), null,
                    Diagnostic.Origin.UNSUPPORTED, "Entry function not found"));
        do {
            lowerAppliedFunctions(lowered);
            lowerAppliedClasses(objects);
        } while (!pendingApplications.isEmpty() || !pendingClasses.isEmpty());
        if (entryUsed) objects.add(entryOwner());
        if (sequences != null) {
            try {
                addSequenceObjects(objects);
            }
            catch (Rejected ignored) { /* Keep existing source diagnostics. */ }
        }
        while (!pendingApplications.isEmpty() || !pendingClasses.isEmpty()) {
            lowerAppliedFunctions(lowered);
            lowerAppliedClasses(objects);
        }
        objects.addAll(streamObjects);
        lowered.addAll(defaultExpressions);
        var application = new Application(lowered, entryBinding, objects, values, signatures, closures,
                producers, listedProducers, List.copyOf(arrayInputs.values()), fixedTupleOwner(),
                readsProcessArguments, List.copyOf(iterationBridges.values()),
                privateIterationDispatch, privateCursorDispatch, upstreamRuntime);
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
        var cardinality = sequenceContracts.containsKey(sequenceCardinality) ? memberBinding(sequenceCardinality) : null;
        return new FixedTupleOwner(NONEMPTY_SEQUENCE, SEQUENTIAL, EMPTY_SEQUENCE, references.get(originalIterator),
                sequenceReadBinding("getFromFirst"),
                sequenceReadBinding("iterator"), memberBinding(originalIterator.getDirectMember("next", null, false)),
                SEQUENCE_ADMITS_NULL, cardinality, publicTupleTailCursor);
    }
    private String sequenceReadBinding(String name) {
        return memberBinding(originalIterable.getDirectMember(name, null, false));
    }
    private void registerReferenceDeclarations(List<CheckedUnit> units) {
        for (var u : units) for (var d : declarations(u)) {
            ClassOrInterface model;
            Tree.Body body;
            if (d instanceof Tree.ObjectDefinition object) {
                model = required(object.getAnonymousClass());
                body = object.getClassBody();
                singletons.put(required(object.getDeclarationModel()), object);
            } else if (d instanceof Tree.ClassDefinition klass) {
                model = required(klass.getDeclarationModel());
                body = klass.getClassBody();
                if (klass.getCaseTypes() != null && !appliedClassBodies.containsKey(model)) enumerations.put(model, klass);
            } else if (d instanceof Tree.InterfaceDefinition iface) {
                model = required(iface.getDeclarationModel());
                body = iface.getInterfaceBody();
            } else continue;
            if (objectString == null)
                objectString = required(d.getUnit().getObjectDeclaration().getDirectMember("string", null, false));
            var linkedName = linkedReferenceName(model);
            var ref = new Reference(linkedName == null ? "$t" + references.size() : linkedName);
            references.put(model, ref); referenceModels.put(ref, model);
            if (appliedClassBodies.containsKey(model)) appliedClassTemplates.put(model, ref);
            if (!libraryUnits.contains(u)) {
                sourceOwners.add(model);
                registerPrivateIterationOverrides(model, d.getUnit());
            }
            registerObjectMembers(model, body);
            var nativeObject = nativeObjects.get(model);
            if (nativeObject != null) {
                bind(d.getDeclarationModel());
                for (var property : nativeObject.properties()) {
                    var value = property.getDeclarationModel();
                    var header = value.isNativeImplementation() ? ModelUtil.getNativeHeader(value) : value;
                    members.add(value);
                    members.add(header);
                    memberRoots.putIfAbsent(value, value);
                    memberRoots.put(header, value);
                    if (value.getRefinedDeclaration() == objectString) registerString(model, value);
                }
            }
            if (appliedClassBodies.containsKey(model)) registerAppliedClassContracts(model);
            if (d instanceof Tree.ClassDefinition klass && klass.getParameterList() != null)
                for (var parameter : klass.getParameterList().getParameters())
                    if (parameter instanceof Tree.ValueParameterDeclaration value
                            && stringRefinement(value.getTypedDeclaration().getDeclarationModel(), d.getUnit()))
                        registerString(model, value.getTypedDeclaration().getDeclarationModel());
        }
    }

    private void registerObjectMembers(ClassOrInterface model, Tree.Body body) {
        for (var member : model.getMembers()) {
            if (streamProtocol(model) && streamBodies.get(model).stream().noneMatch(syntax -> syntax.getDeclarationModel() == member)) continue;
            members.add(member);
            memberRoots.putIfAbsent(member, member);
        }
        for (var item : body.getStatements()) {
            if (item instanceof Tree.SpecifierStatement spec && spec.getRefinement() && spec.getDeclaration() != null) {
                members.add(spec.getDeclaration());
                memberRoots.putIfAbsent(spec.getDeclaration(), spec.getDeclaration());
                if (stringShortcut(spec)) registerString(model, spec.getDeclaration());
            }
            if (item instanceof Tree.AttributeDeclaration attribute
                    && attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression
                    && model instanceof org.eclipse.ceylon.model.typechecker.model.Class
                    && stringRefinement(attribute.getDeclarationModel(), attribute.getUnit()))
                registerString(model, attribute.getDeclarationModel());
        }
    }

    private void registerAppliedClassContracts(ClassOrInterface model) {
        for (var body : appliedClassMembers.get(model)) {
            var actual = VerifiedSequences.declaration(body);
            if (actual == null || !actual.isActual()) continue;
            var slot = actual.getRefinedDeclaration();
            if (sequenceTransportOwners.contains(model) && actual instanceof TypedDeclaration typed
                    && typed.getType().getSupertype(typed.getUnit().getSequentialDeclaration()) != null) {
                members.add(slot);
                memberRoots.putIfAbsent(slot, slot);
            }
            for (var inherited : model.getInheritedMembers(actual.getName())) {
                if (inherited.getRefinedDeclaration() != slot) continue;
                members.add(inherited);
                memberRoots.putIfAbsent(inherited, inherited);
            }
        }
    }

    private record LocalMember(Declaration declaration, ClassOrInterface owner, Tree.Statement body) {}
    private final Set<Declaration> localObjectMembers = Collections.newSetFromMap(new IdentityHashMap<>());

    private Declaration deferredObjectMember(Tree.Statement statement) {
        return switch (statement) {
            case Tree.AnyMethod method -> method.getDeclarationModel();
            case Tree.AttributeGetterDefinition getter -> getter.getDeclarationModel();
            case Tree.AttributeDeclaration attribute when attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression ->
                attribute.getDeclarationModel();
            case Tree.SpecifierStatement specifier when specifier.getRefinement()
                    && specifier.getSpecifierExpression() instanceof Tree.LazySpecifierExpression -> specifier.getDeclaration();
            default -> null;
        };
    }

    private void selectLocalObjectMembers(List<CheckedUnit> units) {
        var candidates = new ArrayList<LocalMember>();
        var discovered = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        var uses = new IdentityHashMap<Declaration, Set<ClassOrInterface>>();
        var demand = new Visitor() {
            @Override public void visit(Tree.ObjectDefinition object) {
                if (object.getDeclarationModel().isToplevel()) super.visit(object);
                else construction(object.getAnonymousClass(), object.getClassBody());
            }
            @Override public void visit(Tree.ObjectExpression object) {
                construction(object.getAnonymousClass(), object.getClassBody());
            }
            @Override public void visit(Tree.ClassDefinition declaration) {
                if (scopedSequenceClasses.containsKey(declaration.getDeclarationModel()))
                    construction(declaration.getDeclarationModel(), declaration.getClassBody());
                else super.visit(declaration);
            }
            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                if (member.getDeclaration() instanceof TypedDeclaration declaration && declaration.isClassOrInterfaceMember()) {
                    var target = member instanceof Tree.QualifiedMemberExpression qualified ? qualified.getPrimary().getTypeModel()
                            : member.getTarget() == null ? null : member.getTarget().getQualifyingType();
                    var receivers = uses.computeIfAbsent(declaration, ignored -> Collections.newSetFromMap(new IdentityHashMap<>()));
                    if (target != null && target.getDeclaration() instanceof ClassOrInterface receiver) receivers.add(receiver);
                }
                super.visit(member);
            }
            private void construction(ClassOrInterface owner, Tree.ClassBody body) {
                for (var statement : body.getStatements()) {
                    if (unselectedStreamBodies.contains(statement)) continue;
                    var member = deferredObjectMember(statement);
                    if (member == null) statement.visit(this);
                    else if (discovered.add(member)) candidates.add(new LocalMember(member, owner, statement));
                }
            }
        }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Local object member demand failed", e); });
        for (var source : units) visitDemand(source, demand);
        if (sequences != null) {
            for (var checkedOwner : List.of(sequences.list(), sequences.sequence()))
                for (var statement : sequenceDeclarations(checkedOwner))
                    if (selectedSequenceBodies.contains(statement)) statement.visit(demand);
            for (var statement : ((Tree.InterfaceDefinition) sequences.sequence().syntax()).getInterfaceBody().getStatements())
                if (statement instanceof Tree.ClassDefinition nested && scopedSequenceClasses.containsKey(nested.getDeclarationModel()))
                    nested.visit(demand);
        }
        boolean more;
        do {
            more = false;
            for (var candidate : List.copyOf(candidates)) {
                var member = candidate.declaration();
                if (localObjectMembers.contains(member)) continue;
                var slot = member.getRefinedDeclaration();
                if (sequences != null && !indexedListRoots.isEmpty() && candidate.owner().isAnonymous()
                        && candidate.owner().inherits(sequences.list().declaration())
                        && !candidate.owner().inherits(sequences.sequential().declaration())
                        && slot.getContainer() == sequences.list().declaration()
                        && !indexedListBodies.contains(slot)
                        && uses.getOrDefault(member, Set.of()).stream().noneMatch(receiver -> receiver == candidate.owner()))
                    continue;
                var contract = members.contains(slot) && references.containsKey(slot.getContainer())
                        || scopedSequenceClasses.containsKey(candidate.owner()) && materializedSequenceSlots.contains(slot);
                if (!contract && !uses.containsKey(member) && uses.entrySet().stream().noneMatch(use ->
                        use.getKey().getRefinedDeclaration() == slot && use.getValue().stream().anyMatch(candidate.owner()::inherits))) continue;
                localObjectMembers.add(member);
                candidate.body().visit(demand);
                more = true;
            }
        } while (more);
    }

    private void registerPrivateIterationOverrides(ClassOrInterface model, Unit checking) {
        if (reifiedIterableMembers == null || !optionalInteger(UpstreamIteration.element(model.getType(), checking), checking)) return;
        for (var member : model.getMembers()) {
            if (!(member instanceof org.eclipse.ceylon.model.typechecker.model.Function method) || !method.isActual()
                    || reifiedIterableMembers.resolve(method) == null && reifiedIterableMembers.resolveOrdinary(method) == null) continue;
            var slot = method.getRefinedDeclaration();
            privateIterationOverrides.add(slot);
            privateIterationImplementations.computeIfAbsent(model, ignored -> new ArrayList<>()).add(slot);
        }
    }
    private String linkedReferenceName(ClassOrInterface model) {
        var exported = publishedClassNames.get(model);
        if (exported != null) return exported;
        if (linkedFinished != null) {
            if (model == linkedFinished.baseDeclaration()) return LanguageRuntime.FINISHED;
            if (model == linkedFinished.singleton().getAnonymousClass()) return LanguageRuntime.SINGLETON;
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
                if (arraySequenceStorage && model == sequences.arraySequence().declaration())
                    directParents.add(sequences.sequential().declaration());
                if (model == sequences.emptyObject().declaration())
                    directParents.add(sequences.sequential().declaration());
                if (model == sequences.emptyIterator().declaration()) directParents.add(originalIterator);
            } else if ((!streamProtocol(model) || publishedProtocols != null && publishedProtocols.owner(model) != null)
                    && (array == null || model != array.declaration())) {
                for (var satisfied : model.getSatisfiedTypes())
                    directParents.add(streamClassBodies.containsKey(model) && partialIterableInterface(model, satisfied)
                            ? originalIterable : satisfied.resolveAliases().getDeclaration());
            }
            if (model instanceof org.eclipse.ceylon.model.typechecker.model.Class klass) {
                var base = klass.getExtendedType().getDeclaration();
                if (klass.isAnonymous() && enumerations.containsKey(base)
                        || sourceClass(klass) && sourceClass(base)) directParents.add(base);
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
    private void registerGenericMemberVariables(Collection<Declaration> declarations) {
        // Only the first member of a refinement family allocates its root binding.
        // Order those allocations without relying on the identity map's traversal.
        var ordered = declarations.stream()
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
        for (var member : rangeMemberUses) {
            var slot = member.getRefinedDeclaration();
            if (members.contains(slot) && hasAppliedClassDispatch(storedSpan.range(), member)) {
                members.add(member);
                memberRoots.putIfAbsent(member, slot);
            }
        }
        for (var member : members) registerReferenceRefinement(member);
    }

    private void registerReferenceRefinement(Declaration member) {
        if (sequenceSlots.containsKey(member)) return;
        var upstreamSlot = upstreamIterationSlot(member);
        if (upstreamSlot != null) {
            bindings.put(member, upstreamSlot);
            return;
        }
        if (member.isActual() && members.contains(required(member.getRefinedDeclaration())))
            memberRoots.put(root(member), root(member.getRefinedDeclaration()));
    }
    private Statement collectReturn(Expr value, Node site) {
        return stmt("return", null, null, value, List.of(), List.of(), site);
    }

    private void registerVerifiedRefinement(Declaration declaration) {
        members.add(declaration);
        memberRoots.put(declaration, declaration.getRefinedDeclaration());
    }

    private Expr sliceField(Parameter capture, Node site) {
        return new FieldRead(capture.type(), capture.binding(), loc(site));
    }
    private void addSequenceObjects(List<ObjectType> objects) {
        var saved = current;
        var savedUnit = unit;
        try {
            var declaration = sequences.sequential();
            if (!indexedListRoots.isEmpty())
                objects.add(sequenceInterface(INDEXED_LIST, List.of(references.get(originalIterable)),
                        sequenceMembers(sequences.list(), body -> indexedListBodies.contains(VerifiedSequences.declaration(body))),
                        loc(sequences.list().syntax())));
            var listDefaults = sequenceMembers(sequences.list(), body -> sharedSequenceBody(body)
                    && !indexedListBodies.contains(VerifiedSequences.declaration(body)));
            listDefaults.addAll(sequenceMembers(declaration, this::sharedSequenceBody));
            var nonemptyDefaults = sequenceMembers(sequences.list(), body -> localSequenceBody(body, QueryReceiver.NONEMPTY));
            nonemptyDefaults.addAll(sequenceMembers(declaration, body -> localSequenceBody(body, QueryReceiver.NONEMPTY)));
            current = declaration.unit();
            unit = current.compilationUnit().getUnit();
            var at = loc(declaration.syntax());
            var common = new HashSet<>(commonSequenceQueries);
            common.removeAll(materializedSequenceSlots);
            common.addAll(sequenceOrderDefaults);
            addSequenceQueryContracts(listDefaults, common, declaration.syntax());
            var collection = indexedListRoots.isEmpty() ? required(references.get(originalIterable)) : INDEXED_LIST;
            objects.add(sequenceInterface(SEQUENTIAL, List.of(collection), listDefaults, at));
            for (var slot : materializedSequenceSlots.stream()
                    .sorted(Comparator.comparing(Declaration::getQualifiedNameString)).toList()) {
                var carrier = sequenceSlotCarrier(slot);
                if (carrier.equals(SEQUENTIAL)) continue;
                var physical = new ArrayList<Function>();
                addSequenceQueryContracts(physical, Set.of(slot), declaration.syntax());
                objects.add(sequenceInterface(carrier, List.of(SEQUENTIAL), physical, at));
            }
            nonemptyDefaults.addAll(sequenceMembers(sequences.sequence()));
            addSequenceQueryContracts(nonemptyDefaults, nonemptySequenceQueries.stream().filter(this::nonemptyOnlyQuery)
                    .filter(slot -> !materializedSequenceSlots.contains(slot)).toList(),
                    sequences.sequence().syntax());
            if (fixedTuples) nonemptyDefaults.add(new Function(SEQUENCE_ADMITS_NULL, Kind.BOOLEAN, List.of(), List.of(), at, BodyKind.ABSTRACT, SEQUENCE_ADMITS_NULL));
            objects.add(sequenceInterface(NONEMPTY_SEQUENCE, List.of(SEQUENTIAL), nonemptyDefaults, at));

            var iter = sequenceMembers(sequences.emptyIterator());
            objects.add(new ObjectType(EMPTY_ITERATOR,false,false,null,List.of(references.get(originalIterator)),null,List.of(),List.of(),
                    List.of(),iter,StreamAbsence.NONE,loc(sequences.emptyIterator().syntax()),SingletonHolder.INSTANCE,List.of()));

            var empty = sequenceMembers(sequences.empty());
            empty.addAll(sequenceMembers(sequences.list(), body -> localSequenceBody(body, QueryReceiver.EMPTY)));
            empty.addAll(sequenceMembers(declaration, body -> localSequenceBody(body, QueryReceiver.EMPTY)));
            var emptyInterfaces = sequenceSlotCarriers(materializedSequenceSlots);
            if (emptyInterfaces.isEmpty()) emptyInterfaces = List.of(SEQUENTIAL);
            objects.add(new ObjectType(EMPTY_SEQUENCE,false,false,null,emptyInterfaces,
                    null,List.of(),List.of(),
                    List.of(),empty,StreamAbsence.NONE,loc(sequences.emptyObject().syntax()),SingletonHolder.INSTANCE,List.of()));

            if (arraySequenceStorage) {
                current = sequences.arraySequence().unit();
                unit = current.compilationUnit().getUnit();
                objects.add(objectType(sequences.arraySequence().syntax()));
            }

        } finally {
            current = saved;
            unit = savedUnit;
            owner = null;
            formalOwner = false;
        }
    }

    private List<Function> sequenceMembers(VerifiedSequences.Owner candidate) {
        return sequenceMembers(candidate, slot -> true);
    }

    private boolean emittedStreamSlot(Declaration slot) {
        return streamBodies.values().stream().flatMap(Collection::stream)
                .anyMatch(member -> member.getDeclarationModel() == slot);
    }

    private void addSequenceQueryContracts(List<Function> methods, Collection<Declaration> slots, Node site) {
        for (var entry : sequenceContracts.entrySet()) {
            var slot = entry.getKey();
            if (!slots.contains(slot)) continue;
            var contract = entry.getValue();
            var binding = memberBinding(contract);
            if (methods.stream().anyMatch(member -> member.binding().equals(binding)) || emittedStreamSlot(slot)) continue;
            var parameters = new ArrayList<Parameter>();
            if (contract instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                for (var formal : method.getFirstParameterList().getParameters())
                    parameters.add(new Parameter(parameterKind(formal, site), bind(formal.getModel())));
            var result = materializedSequenceSlots.contains(slot) ? SEQUENTIAL : scalar(contract.getType(), site);
            methods.add(new Function(binding, result, parameters, List.of(), loc(site), BodyKind.ABSTRACT, binding));
        }
    }

    private Function elementNullabilityMethod(Expr permitsNull, Node site) {
        return new Function(SEQUENCE_ADMITS_NULL, Kind.BOOLEAN, List.of(),
                List.of(collectReturn(permitsNull, site)), loc(site));
    }
    private List<Function> sequenceMembers(VerifiedSequences.Owner candidate, java.util.function.Predicate<Tree.Statement> select) {
        current = candidate.unit();
        unit = current.compilationUnit().getUnit();
        owner = candidate.declaration();
        formalOwner = candidate == sequences.list() || candidate == sequences.sequential();
        var functions = new ArrayList<Function>();
        for (var body : sequenceDeclarations(candidate)) {
            if (!selectedSequenceBodies.contains(body)) continue;
            if (!select.test(body)) continue;
            try {
                switch (body) {
                    case Tree.AnyMethod method -> {
                        var lowered = function(method);
                        if (!scopedSequenceSuperMethods.contains(method.getDeclarationModel())) functions.add(lowered);
                        else functions.add(new Function(sequenceSuperBinding(method.getDeclarationModel()), lowered.result(),
                                lowered.parameters(), lowered.body(), lowered.location(), lowered.bodyKind(), lowered.implementation()));
                    }
                    case Tree.AttributeGetterDefinition getter -> functions.add(blockGetter(getter));
                    case Tree.AttributeDeclaration attribute -> functions.add(computedGetter(attribute.getDeclarationModel(),
                            attribute.getSpecifierOrInitializerExpression(), attribute, scalar(attribute.getDeclarationModel().getType(),attribute)));
                    case Tree.SpecifierStatement specifier -> functions.add(memberShortcut(specifier));
                    default -> reject(body, "Unknown verified sequence member");
                }
            } catch (Rejected ignored) { /* Keep checking the remaining verified bodies. */ }
            finally { loops.clear(); }
        }
        return functions;
    }
    private Function memberShortcut(Tree.SpecifierStatement spec) {
        var declaration = spec.getDeclaration();
        var expression = spec.getSpecifierExpression();
        if (declaration instanceof Value value)
            return computedGetter(value, expression, spec, scalar(value.getType(), spec));
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) declaration;
        var parameters = new ArrayList<Parameter>();
        var declared = method.getFirstParameterList().getParameters();
        for (int i = 0; i < declared.size(); i++) {
            var argument = declared.get(i).getModel();
            var kind = memberParameterKind(method, i, spec);
            bindingKinds.put(argument, kind);
            parameters.add(new Parameter(kind,bind(argument)));
        }
        var result = method.isDeclaredVoid() ? Kind.VOID : scalar(method.getType(), spec);
        var term = expression.getExpression().getTerm();
        if (result == Kind.VOID && !(term instanceof Tree.InvocationExpression))
            reject(term, "Void member shortcuts require an invocation");
        var value = result == Kind.VOID ? call((Tree.InvocationExpression) term, true) : expr(term);
        if (result != Kind.VOID) {
            exactStreams(term, method.getType(), spec);
            value = iterationValue(value, result, term.getTypeModel(), method.getType(), term);
            consume(value, result, spec);
        }
        return new Function(memberBinding(method),resultCarrier(method,result,spec),parameters,
                List.of(stmt(result == Kind.VOID ? "eval" : "return",null,result,
                        convertMemberResult(value,result,method,spec),List.of(),List.of(),term)),
                loc(spec),BodyKind.IMPLEMENTED,bind(method));
    }
    private boolean privateTupleSignature(Type type) {
        return fixedTupleTransportType(type, unit);
    }

    private Function function(Tree.AnyMethod m) {
        annotations(m, owner == null ? Set.of("shared") : formalOwner ? Set.of("shared", "formal", "default", "actual")
                : abstractSourceClass(owner) && m.getDeclarationModel().isFormal() ? Set.of("shared", "formal")
                : ordinarySourceClass(owner) ? Set.of("shared", "default", "actual") : Set.of("shared", "actual"));
        boolean inferredMethod = scopedSequenceClasses.containsKey(owner) && !m.getDeclarationModel().isShared();
        if (m.getTypeConstraintList() != null && !appliedFunctionBodies.containsKey(m.getDeclarationModel())
                && !multipleTypeMember(m.getDeclarationModel())
                && !ordering(m.getDeclarationModel()) && !projected(m.getDeclarationModel())
                && !numericFunction(m.getDeclarationModel()) || m.getParameterLists().isEmpty()
                || owner != null && m.getParameterLists().size() != 1
                || m.getType() instanceof Tree.FunctionModifier && !inferredMethod
                || owner != null && m.getTypeParameterList() != null && !genericMember(m.getDeclarationModel()))
            reject(m, "Function requires an explicit admitted result, required lists, no constraints, and no generic/curried members");
        var model = required(m.getDeclarationModel());
        boolean entrySignature = hasEntryOwner(model.getType()) || model.getParameterLists().stream()
                .flatMap(list -> list.getParameters().stream()).anyMatch(p -> hasEntryOwner(p.getType()));
        if (entrySignature && (!model.isToplevel() || m.getParameterLists().size() != 1 || m.getTypeParameterList() != null))
            reject(m, "Entry signatures require direct typed top-level helpers");
        boolean tupleSignature = privateTupleSignature(model.getType()) || model.getParameterLists().stream()
                .flatMap(list -> list.getParameters().stream()).anyMatch(p -> privateTupleSignature(p.getType()));
        if (tupleSignature && !sequenceAggregateSlots.contains(model.getRefinedDeclaration())
                && (!model.isToplevel() || m.getParameterLists().size() != 1
                    || m.getTypeParameterList() != null && currentApplication == null))
            reject(m, "Fixed Tuple signatures require direct typed top-level helpers");
        if(owner!=null && !model.getTypeParameters().isEmpty())memberContract(model,m);
        validateTypeParameters(model, m);
        if (model.isDeclaredVoid() && m.getParameterLists().size() > 1) reject(m, "Curried functions require non-void results");
        var saved=orderingVariable; boolean savedProjected=projectedOrdering;
        var savedArithmetic=arithmeticVariable;
        var savedProjection=projectionVariable;
        projectionVariable=projectionResult(model)?model.getTypeParameters().getFirst():null;
        arithmeticVariable=numericFunction(model) ? model.getTypeParameters().getFirst() : null;
        projectedOrdering=projected(model);
        orderingVariable=projectedOrdering ? model.getTypeParameters().getLast() : ordering(model) ? model.getTypeParameters().getFirst() : null;
        try { return functionStage(m, 0); } finally {
            orderingVariable=saved; projectedOrdering=savedProjected; arithmeticVariable=savedArithmetic; projectionVariable=savedProjection;
        }
    }
    private Kind memberResult(org.eclipse.ceylon.model.typechecker.model.Function method,Node site) {
        var slot=(org.eclipse.ceylon.model.typechecker.model.Function)root(method);
        if(method.isDeclaredVoid())return Kind.VOID;
        if (materializedSequenceSlots.contains(slot)) return SEQUENTIAL;
        var contract = sequenceContracts.get(slot);
        if (contract != null) return scalar(contract.getType(), site);
        // The checked projection result has one private carrier for all exact applications.
        // The raw slot still uses the declaration's Result and, on Iterable, owner Absent.
        if (projectionResult(slot))
            return sequenceProjectionResult(slot) ? SEQUENTIAL : required(references.get(originalIterable));
        var declaration = ordinarySourceSlot(slot) || upstreamOrdinaryRefinement(method) != null ? method : slot;
        return scalar(declaration.getType(), site);
    }
    private Kind functionResult(org.eclipse.ceylon.model.typechecker.model.Function model, int list, Node n) {
        if (nonReturningFunctions.contains(model)) return NonReturning.INSTANCE;
        if (publicSequenceResults.contains(model)) return UpstreamIteration.PUBLIC_SEQUENTIAL;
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
        return type.carrier() instanceof Variable || type.arguments().stream().anyMatch(this::open)
                || type.carrier() instanceof Callable c && (open(c.result()) || c.parameters().stream().anyMatch(this::open));
    }
    private Function functionStage(Tree.AnyMethod m, int list) {
        var model = required(m.getDeclarationModel());
        var slot = owner == null ? null : root(model);
        Kind result = functionResult(model, list + 1, m);
        if (slot != null && slot != model && streamDispatch(model) && upstreamIterationSlot(model) == null) {
            var inherited = memberResult(model, m);
            if (cursorBoundary(inherited, result) || iterableBoundary(inherited, result)) result = inherited;
        }
        functionResult = result;
        var parameters = new ArrayList<Parameter>();
        var recovery = new ArrayList<Statement>();
        var defaults = owner == null ? null : memberDefaultRoot(model);
        boolean applied = appliedFunctionBodies.containsKey(model) && !typeActuals.isEmpty();
        for (var p : m.getParameterLists().get(list).getParameters()) {
            var pm = required(p.getParameterModel());
            boolean entryConstructor = entryConstructorParameter(pm);
            boolean entryMember = entryMemberParameter(pm);
            if (!(p instanceof Tree.ValueParameterDeclaration) && !(p instanceof Tree.FunctionalParameterDeclaration
                    && (entryConstructor || entryMember || upstreamOrdinaryRefinement(model) != null
                            || sourceLibrary && publishedProtocols.unaryCallable()
                            || projected(model) && list == 0 || streamDispatch(model) || genericMember(model)
                            || selectedSequenceBody() && checkedSequencePredicate(model) && (scopedViewDefaults.contains(slot)
                                || scopedSequenceSuperMethods.contains(model)) || voidParameter(p, model) || applied)))
                reject(p, "Only required value parameters and admitted projection parameters are supported");
            if (pm.isDefaulted() && !ordinaryApplicationFunctions.contains(model) && defaults == null
                    && !(model.isFormal() && libraryUnits.contains(current))
                    && !(model.isActual() && publishedProtocolSlot(root(model)) != null
                        && p instanceof Tree.ValueParameterDeclaration value
                        && value.getTypedDeclaration() instanceof Tree.AttributeDeclaration attribute
                        && attribute.getSpecifierOrInitializerExpression() == null)
                    || pm.isSequenced() && !(list == 0 && (comparing(model) || integerVariadicFunctions.containsKey(model))))
                reject(p, "Defaulted and sequenced parameters are unsupported");
            var td = p instanceof Tree.ValueParameterDeclaration v ? v.getTypedDeclaration() : ((Tree.FunctionalParameterDeclaration)p).getTypedDeclaration();
            annotations(td, false);
            if(p instanceof Tree.FunctionalParameterDeclaration functional) {
                var callback=(org.eclipse.ceylon.model.typechecker.model.Function)pm.getModel();
                int arity = callback.getFirstParameterList().getParameters().size();
                boolean orderingSlot = model.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function ordered
                        && (materializedSequenceSlots.contains(ordered) || inheritedSequenceDefaults.contains(model))
                        && orderingContract(ordered) != null;
                if(callback.isDeclaredVoid() && !streamDispatch(model) && !voidParameter(p,model) && !applied
                        || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size()!=1
                        || !applied && (entryConstructor ? arity != 2
                            : orderingSlot ? arity != 2 : genericMember(model) ? arity < 1 || arity > 2 : arity != 1)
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
            var dispatchContract = slot instanceof org.eclipse.ceylon.model.typechecker.model.Function f
                    && scopedViewDefaults.contains(slot) && sequenceContracts.get(slot) instanceof org.eclipse.ceylon.model.typechecker.model.Function source
                        ? source : streamDispatch(model) && root(model) != model
                            ? (org.eclipse.ceylon.model.typechecker.model.Function) root(model) : null;
            var physicalSequenceParameter = selectedSequenceBody() && dispatchContract != null
                    ? dispatchContract.getFirstParameterList().getParameters().get(parameters.size()) : null;
            var kind = applied ? appliedFunctionParameter(pm, parameterType(pm), p)
                    : parameterKind(physicalSequenceParameter == null ? pm : physicalSequenceParameter, p);
            if (pm.isDefaulted() && ordinaryApplicationFunctions.contains(model))
                defaultExpressions.add(lowerDefault(p, td, kind, parameters, List.of()));
            if (pm.isDefaulted() && defaults == model)
                memberDefaultExpressions.computeIfAbsent(owner, ignored -> new ArrayList<>())
                        .add(lowerDefault(p, td, kind, parameters, recovery));
            bindingKinds.put(pm.getModel(), kind);
            if (entryConstructor) entryConstructorParameters.add(pm.getModel());
            if (entryMember) entryMemberParameters.add(pm.getModel());
            var numericSlot = owner == null || sourceLibrary ? null : publishedProtocolSlot(model);
            if (numericSlot != null && historicalSelfInterface((ClassOrInterface) owner)
                    && parameterType(pm).isExactly(((ClassOrInterface) owner).getSelfType())
                    && numericSlot.arguments().get(parameters.size()) instanceof Reference) {
                parameters.add(new Parameter(PROTOCOL_SELF, bind(pm.getModel())));
            } else if (numericSlot != null && numeric(kind) && numericSlot.arguments().get(parameters.size()) instanceof Reference) {
                var box = publicNumericBox(kind);
                var input = bind(pm.getModel()) + "$input";
                parameters.add(new Parameter(box, input));
                recovery.add(stmt("local", bind(pm.getModel()), kind,
                        new RuntimeMemberCall(kind, new LocalRead(box, input, loc(p)), publicNumericRead(kind),
                                List.of(), loc(p)), List.of(), List.of(), p));
            } else if (!sourceLibrary && slot != null && slot != model && ordinarySourceSlot(slot)
                    && !usesAppliedSupertype(((ClassOrInterface)owner).getType(), slot.getContainer())
                    && sourceReferenceCarrier(kind) && memberParameterKind(model, parameters.size(), p) == Kind.ERASED) {
                // The checked refinement fixes an owner parameter to this source reference.
                // Keep one erased dispatch entry and recover its input before the actual body.
                var input = bind(pm.getModel()) + "$input";
                parameters.add(new Parameter(Kind.ERASED, input));
                var value = boundary(new LocalRead(Kind.ERASED, input, loc(p)), kind, p);
                recovery.add(stmt("local", bind(pm.getModel()), kind, value, List.of(), List.of(), p));
            } else if(owner!=null && !publishedIterationOwners.contains(owner) && streamDispatch(model) && slot!=model) {
                var physical = memberParameterKind(model, parameters.size(), p);
                if(!physical.equals(kind)) {
                    var input=bind(pm.getModel())+"$input";parameters.add(new Parameter(physical,input));
                    recovery.add(stmt("local",bind(pm.getModel()),kind,boundary(new LocalRead(physical,input,loc(p)),kind,p,true),List.of(),List.of(),p));
                } else parameters.add(new Parameter(kind,bind(pm.getModel())));
            } else if (owner != null && numericSlot == null && protocolMember(root(model))
                    && kind != Kind.ERASED) {
                String erased = bind(pm.getModel()) + "$input";
                parameters.add(new Parameter(Kind.ERASED, erased));
                recovery.add(stmt("local", bind(pm.getModel()), kind,
                        (numeric(kind) && ((org.eclipse.ceylon.model.typechecker.model.Function)root(model)).getFirstParameterList().getParameters().get(parameters.size()-1).getType().getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter
                            ? new NumericCastExpr(kind,new LocalRead(Kind.ERASED,erased,loc(p)),loc(p))
                            : new CastExpr(kind,new LocalRead(Kind.ERASED,erased,loc(p)),loc(p))), List.of(), List.of(), p));
            } else if (publicIterationFormals.containsKey(pm.getModel())) {
                var checked = parameterType(pm);
                var logical = scalar(checked, p);
                var input = publicIterationInput(pm.getModel());
                parameters.add(new Parameter(kind, input));
                bindingKinds.put(pm.getModel(), logical);
                var value = iterationValue(new LocalRead(kind, input, loc(p)), logical, checked, checked, p);
                recovery.add(stmt("local", bind(pm.getModel()), logical, value, List.of(), List.of(), p));
            } else parameters.add(new Parameter(kind, bind(pm.getModel())));
        }
        if (list == 0) for (var parameter : streamDescriptorParameters(model)) {
            bindingKinds.put(parameter, Kind.BOOLEAN);
            parameters.add(new Parameter(Kind.BOOLEAN, bind(parameter)));
        }
        if (list == 0 && upstreamBoundRefinement(model) instanceof ReifiedIterableMembers.Binding reifiedSlot
                && reifiedSlot.result().equals(UpstreamIteration.PUBLIC_ITERABLE))
            parameters.add(new Parameter(NominalDescriptor.TYPE, "$reifiedType"));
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
                    if (model.isFormal() && (formalOwner || executableAbstractClass(owner)))
                        return new Function(memberBinding(model), result, parameters, List.of(), loc(m), BodyKind.ABSTRACT, bind(model));
                    reject(m, "Function must have a body"); throw new AssertionError();
                }
                boolean nativeResult = false;
                if (!nonReturningValue(spec.getExpression()))
                    exactStreams(spec.getExpression(),model.getType(),spec);
                var term = spec.getExpression().getTerm();
                var e = result == Kind.VOID && term instanceof Tree.InvocationExpression c
                        ? call(c, true) : valueExpr(spec.getExpression(), result);
                e = iterationValue(e, result, spec.getExpression().getTypeModel(), model.getType(), spec);
                e = upstreamGenericStreamResult(model, e, spec);
                if (result != Kind.VOID && e.type() != NonReturning.INSTANCE) consume(e, result, spec);
                body = List.of(stmt(result == Kind.VOID ? "eval" : "return", null, result,
                    convertMemberResult(e,result,model,term), List.of(), List.of(), term));
            }
        } finally { projectedBody=savedBody; packBody=savedPack; }
        if (!recovery.isEmpty()) { recovery.addAll(body); body = recovery; }
        var binding = owner == null ? bind(model) : memberBinding(model);
        return new Function(binding, resultCarrier(model,result,m), parameters, body, loc(m),
                model.isDefault() ? BodyKind.OVERRIDABLE : BodyKind.IMPLEMENTED, bind(model));
    }
    private Function lowerDefault(Tree.Parameter parameter, Tree.TypedDeclaration declaration, Kind kind,
            List<Parameter> earlier, List<Statement> recovery) {
        var specifier = declaration instanceof Tree.AttributeDeclaration attribute
                ? attribute.getSpecifierOrInitializerExpression() : null;
        if (!(specifier instanceof Tree.SpecifierExpression)
                || kind != Kind.INTEGER && kind != Kind.FLOAT && kind != Kind.BYTE
                    && kind != Kind.BOOLEAN && kind != Kind.STRING)
            reject(parameter, "Positional defaults require ordinary non-null scalar value parameters");
        var value = expr(specifier.getExpression());
        consume(value, kind, specifier);
        var body = new ArrayList<>(recovery);
        body.add(stmt("return", null, kind, boundary(value, kind, specifier), List.of(), List.of(), specifier));
        return new Function(defaultBinding(parameter.getParameterModel()), kind, List.copyOf(earlier),
                body, loc(specifier));
    }
    private String defaultBinding(org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return bind(parameter.getModel()) + "$default";
    }
    private Statement stmt(String op, String name, Kind type, Expr e, List<Statement> body, List<Statement> alt, Node n) {
        if(e!=null && type instanceof Reference && (numeric(e.type()) || e.type() == Kind.CHARACTER)) e=boundary(e,type,n);
        return new Statement(op, name, type, e, body, alt, loc(n));
    }
    private static Declaration assignmentDeclaration(Tree.Term target) {
        if (target instanceof Tree.BaseMemberExpression member) return member.getDeclaration();
        if (target instanceof Tree.QualifiedMemberExpression member && member.getPrimary() instanceof Tree.This)
            return member.getDeclaration();
        return null;
    }
    private Statement assignment(Tree.Term target, Tree.Term rhs, Node n) {
        var d = assignmentDeclaration(target);
        if (!(d instanceof Value v) || !v.isVariable() && !deferredLocals.contains(d))
            reject(n, "Assignment requires a mutable local or private owning-instance field");
        boolean field = storage.containsKey(d);
        if (field ? d.isShared() || d.getContainer() != owner
                : !bindings.containsKey(d) || !bindingKinds.containsKey(d) || members.contains(d))
            reject(n, "Assignment requires a mutable local or private owning-instance field");
        if (field) self(n);
        else localRead(d, n);
        exactStreams(rhs,((org.eclipse.ceylon.model.typechecker.model.TypedDeclaration)d).getType(),n);
        var value = upstreamEmptyBoundary(lowerValue(rhs, required(bindingKinds.get(d))), rhs, required(bindingKinds.get(d)));
        value = iterationValue(value, required(bindingKinds.get(d)), rhs.getTypeModel(),
                ((TypedDeclaration) d).getType(), rhs);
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
        if (block.getImportList() != null && !block.getImportList().getImports().stream().allMatch(item -> {
            var imports = item.getImportMemberOrTypeList();
            return imports.getImportWildcard() == null && imports.getImportMemberOrTypes().stream().allMatch(imported ->
                    imported.getImportMemberOrTypeList() == null && publishedPlatform.keySet().stream()
                            .anyMatch(member -> member.getContainer() == imported.getDeclarationModel()));
        })) reject(block, "Block imports are unsupported");
        var result = new ArrayList<Statement>();
        for (var s : block.getStatements()) {
            if (s == terminal && s instanceof Tree.Throw thr) result.add(throwStatement(thr, true));
            else if (s instanceof Tree.LetStatement let) result.addAll(tupleLet(let));
            // An assertion's checked bindings extend through the remaining source block.
            else if (s instanceof Tree.Assertion assertion && !sourceLibrary) {
                var streamGuard = owner == originalIterable && libraryUnits.contains(current)
                        ? streamAbsenceAssertion(assertion) : null;
                if (streamGuard == null) result.addAll(sourceAssertion(assertion, s == terminal));
                else result.add(streamGuard);
            }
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
            boolean inferredException = false;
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
        return current.sourceName().equals(VerifiedNumericUnit.RESOURCES.stream()
                    .filter(resource -> resource.name().equals("Integral")).findFirst().orElseThrow().source());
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
        if (sourceLibrary || failure == null)
            reject(thr, "Explicit throw requires a ceylon.language OverflowException or AssertionError operand in an application");
        var finalizer = activeCleanup();
        if (finalizer != null && !finalizer.caughtFailures().contains(failure))
            reject(thr, "Explicit throw cannot leave a finally block");
        var value = expr(expression);
        consume(value, failure, thr);
        if (failure == CaughtFailure.JVM_THROWABLE)
            return stmt("throwMapped", null, null, value, List.of(), List.of(), thr);
        return stmt(terminal ? "throw" : "throwExplicit", null, null, value, List.of(), List.of(), thr);
    }

    private Statement switchStatement(Tree.SwitchStatement statement) {
        var choice = switchChoice(statement.getSwitchClause(), statement.getSwitchCaseList());
        var other = statement.getSwitchCaseList().getElseClause();
        var fallback = other == null ? List.<Statement>of()
                : switchResidual(choice, other, () -> block(other.getBlock()));
        var branches = switchBranches(choice, fallback, arm -> block(arm.getBlock()));
        return stmt("scope", null, null, null, List.of(choice.snapshot(), branches), List.of(), statement);
    }

    private Expr switchExpression(Tree.SwitchExpression expression) {
        var choice = switchChoice(expression.getSwitchClause(), expression.getSwitchCaseList());
        var type = required(expression.getTypeModel()).resolveAliases();
        Kind carrier;
        if (choice.residual() != null) carrier = scalar(type, expression);
        else if (type.isExactly(unit.getIntegerType())) carrier = Kind.INTEGER;
        else if (type.isExactly(unit.getStringType())) carrier = Kind.STRING;
        else if (booleanType(type)) carrier = Kind.BOOLEAN;
        else {
            reject(expression, "Switch expression requires a non-null Integer, Boolean or String result");
            throw new AssertionError();
        }

        var result = "$s" + nextSnapshot++;
        var declaration = stmt("declare", result, carrier, null, List.of(), List.of(), expression);
        var other = expression.getSwitchCaseList().getElseClause();
        var fallback = other == null
                ? List.of(stmt("unreachable", null, null, null, List.of(), List.of(), expression))
                : switchResidual(choice, other, () -> switchAssign(result, carrier, other.getExpression()));
        var branches = switchBranches(choice, fallback, arm -> {
            var branch = required(arm.getExpression());
            if (choice.residual() != null) return switchAssign(result, carrier, branch);
            var value = expr(branch);
            if (value.type() != carrier)
                reject(branch, "Switch arm requires the same non-null result carrier as the switch expression");
            return List.of(stmt("assign", result, null, value, List.of(), List.of(), branch));
        });
        return region(List.of(choice.snapshot(), declaration, branches), new LocalRead(carrier, result, loc(expression)), expression);
    }

    private List<Statement> switchAssign(String result, Kind carrier, Tree.Expression branch) {
        var value = valueExpr(branch, carrier);
        return List.of(stmt("assign", result, null, boundary(value, carrier, branch), List.of(), List.of(), branch));
    }

    private record SwitchChoice(Statement snapshot, LocalRead saved, List<SwitchArm> arms, Type residual) {}
    private record SwitchArm(Tree.CaseClause clause, Kind carrier, Type checkedType, Expr test, Tree.Variable variable) {}

    private SwitchChoice switchChoice(Tree.SwitchClause clause, Tree.SwitchCaseList cases) {
        if (boundSingletonSwitch(clause, cases)) return boundSwitchChoice(clause, cases);
        var selector = clause.getSwitched().getExpression();
        var type = required(selector.getTypeModel()).resolveAliases();
        var declaration = type.getDeclaration();
        var enumeration = enumerations.get(declaration);
        Kind carrier;
        if (enumeration != null && type.isExactly(enumeration.getDeclarationModel().getType())
                && (sourceOwners.contains(declaration) || comparisonOwners.contains(enumeration))) {
            carrier = required(references.get(declaration));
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
        return new SwitchChoice(local, saved, arms, null);
    }

    private SwitchChoice boundSwitchChoice(Tree.SwitchClause clause, Tree.SwitchCaseList cases) {
        var declared = clause.getSwitched().getVariable();
        var selector = declared.getSpecifierExpression().getExpression();
        var type = specializedType(declared.getDeclarationModel().getType()).resolveAliases();
        var arm = cases.getCaseClauses().getFirst();
        var named = switchCaseMember(arm);
        var singleton = singletons.get(named.getDeclaration());
        if (singleton == null) reject(named, "Switch case requires an admitted checked singleton");
        var checkedCase = singleton.getAnonymousClass().getType();
        if (!checkedCase.isSubtypeOf(type) || type.isExactly(checkedCase))
            reject(named, "Switch case requires a distinct checked alternative");
        var residual = unit.denotableType(type.minus(checkedCase));
        var alias = cases.getElseClause().getVariable();
        if (alias != null && !specializedType(alias.getDeclarationModel().getType()).isExactly(residual))
            reject(alias, "Switch residual requires the checked complement");
        var value = expr(selector);
        var snapshot = "$s" + nextSnapshot++;
        var saved = new LocalRead(value.type(), snapshot, loc(declared));
        var singletonCarrier = required(references.get(singleton.getAnonymousClass()));
        var test = value.type() instanceof NextResult
                && named.getDeclaration() == unit.getLanguageModuleDeclaration("finished")
                ? new FinishedTest(saved, singletonCarrier, false, loc(named))
                : new IdentityExpr(saved, new SingletonRead(singletonCarrier, loc(named)), loc(named));
        if (!(test instanceof FinishedTest) && !(value.type() instanceof Reference || value.type() instanceof UnionValue))
            reject(selector, "Switch selector requires a checked reference or cursor result");
        var variable = ((Tree.MatchCase) arm.getCaseItem()).getVariable();
        var local = stmt("local", snapshot, value.type(), value, List.of(), List.of(), declared);
        return new SwitchChoice(local, saved,
                List.of(new SwitchArm(arm, singletonCarrier, checkedCase, test, variable)), residual);
    }

    private List<Statement> switchResidual(SwitchChoice selection, Tree.ElseClause clause,
            java.util.function.Supplier<List<Statement>> lowerBody) {
        var variable = clause.getVariable();
        if (variable == null || variable.getDeclarationModel().isDropped()) return lowerBody.get();
        return switchBinding(variable, selection.residual(), caseKind(selection.residual(), variable),
                selection.saved(), clause, lowerBody);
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
        return switchBinding(variable, selected.checkedType(), caseCarrier, saved, arm, () -> lowerBody.apply(arm));
    }

    private List<Statement> switchBinding(Tree.Variable variable, Type checked, Kind carrier, LocalRead saved,
            Node site, java.util.function.Supplier<List<Statement>> lowerBody) {
        var binding = variable.getDeclarationModel();
        if (!(variable.getType() instanceof Tree.SyntheticVariable)
                || !specializedType(binding.getType()).isExactly(checked))
            reject(site, "Switch arm narrowing requires the exact checked case type");
        var local = stmt("local", bind(binding), carrier, captureValue(saved, carrier, site),
                List.of(), List.of(), site);
        var body = new ArrayList<Statement>();
        body.add(local);
        var previous = bindingKinds.put(binding, carrier);
        try {
            body.addAll(lowerBody.get());
        } finally {
            if (previous == null) bindingKinds.remove(binding);
            else bindingKinds.put(binding, previous);
        }
        return body;
    }

    private Statement statement(Tree.Statement s) {
        if (s instanceof Tree.ObjectDefinition definition) {
            var declaration = definition.getDeclarationModel();
            var model = definition.getAnonymousClass();
            localObjectNames.put(declaration, model);
            var value = constructLocalObject(definition, model, definition.getClassBody());
            bindingKinds.put(declaration, value.type());
            return stmt("local", bind(declaration), value.type(), value, List.of(), List.of(), definition);
        }
        if (s instanceof Tree.Assertion assertion && owner == originalIterable && libraryUnits.contains(current)) {
            var guard = streamAbsenceAssertion(assertion);
            if (guard != null) return guard;
        }
        if (s instanceof Tree.Assertion assertion && !sourceLibrary && !libraryUnits.contains(current))
            return stmt("scope", null, null, null, sourceAssertion(assertion), List.of(), assertion);
        if (s instanceof Tree.Assertion assertion && initializerContext && (selectedSequenceBody() || currentClass != null))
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
            if (a.getSpecifierOrInitializerExpression() == null && !d.isVariable() && !d.isLate()) {
                var kind = scalar(d.getType(), a);
                deferredLocals.add(d);
                bindingKinds.put(d, kind);
                return stmt("declare", bind(d), kind, null, List.of(), List.of(), a);
            }
            if (a.getSpecifierOrInitializerExpression() == null || a.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression)
                reject(a, "Locals must have eager scalar initializers");
            var initializer = a.getSpecifierOrInitializerExpression().getExpression();
            if (hasEntryOwner(d.getType()) && d.isVariable())
                reject(a, "Entry storage requires an immutable local");
            if (fixedTupleTransportType(d.getType(), unit) && d.isVariable())
                reject(a, "Fixed Tuple storage requires an immutable local");
            var init = lowerValue(initializer, publicStringSequence(d.getType(), unit) ? UpstreamIteration.STRING_SEQUENCE : null);
            Kind k = !d.isVariable() && init.type().equals(UpstreamIteration.PUBLIC_SEQUENTIAL)
                    && integerSequential(d.getType(), unit) ? init.type() : localKind(d, a.getType(), initializer, init, a);
            if (a.getType() instanceof Tree.ValueModifier && d.hasUncheckedNullType() && k == Kind.STRING)
                k = Kind.NULLABLE_STRING;
            exactStreams(initializer,d.getType(),a);
            if (a.getType() instanceof Tree.ValueModifier && k == Kind.STRING && possiblyNull(init))
                k = Kind.NULLABLE_STRING;
            init = widenMaterialized(init, k, initializer);
            init = upstreamEmptyBoundary(init, initializer, k);
            init = upstreamIterableArgument(init, initializer, k, d.getType());
            init = iterationValue(init, k, initializer.getTypeModel(), d.getType(), initializer);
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
            var checkedResult = r.getExpression() != null
                    && !nonReturningValue(r.getExpression())
                    && r.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypedDeclaration typed
                    ? typed.getType() : null;
            boolean nativeResult = false;
            if (checkedResult != null) exactStreams(r.getExpression(), checkedResult, r);
            var value = r.getExpression() == null ? null : valueExpr(r.getExpression(), functionResult);
            if (value != null && value.type() != NonReturning.INSTANCE) {
                value = iterationValue(value, functionResult, r.getExpression().getTypeModel(), checkedResult, r.getExpression());
                value = upstreamGenericStreamResult(r.getDeclaration(), value, r);
                consume(value, functionResult, r);
                value = boundary(boundary(value, functionResult, r), resultCarrier(r.getDeclaration(), functionResult, r), r);
                value = upstreamIteratorReturn(value, functionResult, r.getDeclaration(), r);
            }
            return stmt("return", null, null, value, List.of(), List.of(), s);
        }
        if (s instanceof Tree.ExpressionStatement es) {
            var t = es.getExpression().getTerm();
            if (t instanceof Tree.AssignOp a) {
                return assignment(a.getLeftTerm(), a.getRightTerm(), s);
            }
            if(update(t)) return stmt("discard",null,null,expr(t),List.of(),List.of(),s);
            if (!(t instanceof Tree.InvocationExpression)) reject(s, "Only direct calls are expression statements");
            var action = call((Tree.InvocationExpression)t, true);
            boolean discard = action.type() != Kind.VOID;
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
            if (!(input instanceof Tree.RangeOp) || upstreamRuntime || computedRangeLoops.contains(input)) {
                var sourceType=input.getTypeModel().resolveAliases();var applied=originalIterable==null?null:sourceType.getSupertype(originalIterable);
                var source = nominalIterationReceiver(expr(input), sourceType, input);
                if (PublicAppliedTypes.map(source.type()))
                    return linkedRuntimeTraversal(f, single, input, source, required(UpstreamIteration.element(sourceType, unit)));
                if (nativeIterableReceiver(source)) {
                    var element = UpstreamIteration.element(sourceType, unit);
                    return linkedRuntimeTraversal(f, single, input, publicIterable(source, input), required(element));
                }
                boolean sourceFloat = false;
                boolean publicFloats = false;
                boolean upstream = upstreamApplication();
                if ((upstream) && exactString(sourceType, unit)) {
                    if (upstream)
                        return linkedRuntimeTraversal(f, single, input, publicIterable(linkedStringBox(source, input), input),
                                required(UpstreamIteration.element(sourceType, unit)));
                    consume(source, Kind.STRING, input);
                    var cursor = new RuntimeCall(UpstreamIteration.PUBLIC_CURSOR, LanguageRuntime.STRING, "iterator", List.of(source), loc(input));
                    return linkedIteratorTraversal(f, single, cursor, unit.getCharacterType());
                }
                var sequence = sequenceShape(sourceType, source);
                if(applied==null || !admittedTraversalSource(sourceType, source))
                    reject(input,"Traversal requires an exact admitted Iterable source");
                boolean bottom = sequence != null && sequence.element().isNothing();
                if (!bottom) streamApplication(applied,input);
                var element = applied.getTypeArgumentList().getFirst();
                var payload = bottom ? Kind.BOTTOM : streamElement(element,input);
                var iteratorSlot = memberBinding(originalIterable.getDirectMember("iterator", null, false));
                var iteratorValue=new MemberCall(references.get(originalIterator),source,iteratorSlot,List.of(),loc(input));
                String binding;
                var pullCarrier = payload;
                var body = new ArrayList<Statement>();
                if (single != null) {
                    annotations(single, false);
                    var declaration = single.getDeclarationModel();
                    var checked = declaration.getType();
                    if (declaration.isVariable() || !(hasEntryOwner(element) ? sameEntryType(checked, element) : checked.isExactly(element)))
                        reject(single, "Stream loop requires its exact immutable element");
                    bindingKinds.put(declaration, payload);
                    binding = bind(declaration);
                    if (upstream && (sequenceScalarBox(payload) != null || payload instanceof OptionalValue
                            || payload instanceof UnionValue)) {
                        var raw = "$s" + nextSnapshot++;
                        var decoded = sequenceValueBoundary(new LocalRead(Kind.ERASED, raw, loc(single)), payload, single);
                        body.add(stmt("local", binding, payload, decoded, List.of(), List.of(), single));
                        binding = raw;
                        pullCarrier = Kind.ERASED;
                    }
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
                return new Statement("stream",binding,pullCarrier,iteratorValue,body,alternative,loc(f),null,target);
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
            if (f.getElseClause() != null) reject(f, "Literal Integer spans do not support loop else");
            long first = endpoint(range.getLeftTerm());
            long last = endpoint(range.getRightTerm());
            if (BigInteger.valueOf(last).subtract(BigInteger.valueOf(first)).abs()
                    .compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0)
                reject(range, "Integer span endpoint distance exceeds Long.MAX_VALUE");
            var span = new IntegerSpan(new IntegerLiteral(first, loc(range.getLeftTerm())),
                    new IntegerLiteral(last, loc(range.getRightTerm())), first <= last, bind(declaration));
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

    private Statement streamAbsenceAssertion(Tree.Assertion assertion) {
        var conditions = assertion.getConditionList().getConditions();
        if (conditions.size() != 1 || !(conditions.getFirst() instanceof Tree.IsCondition test) || test.getNot()
                || !(test.getVariable() instanceof Tree.Variable variable)
                || variable.getSpecifierExpression() == null) return null;
        var target = test.getType().getTypeModel();
        var source = variable.getSpecifierExpression().getExpression();
        var absence = originalIterable.getTypeParameters().getLast();
        boolean usesNull = target.getDeclaration() == absence && parameterRead(source) == unit.getNullValueDeclaration();
        boolean usesEmpty = sequences != null && target.isExactly(originalIterable.getType())
                && source.getTypeModel().isExactly(unit.getEmptyType());
        if (!usesNull && !usesEmpty) return null;
        var at = loc(assertion);
        var permitsEmpty = new MemberCall(Kind.BOOLEAN, self(assertion), STREAM_PERMITS_EMPTY, List.of(), at);
        var failure = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, permitsEmpty, at);
        var description = assertion.getAnnotationList().getAnonymousAnnotation();
        var message = description == null ? string("Assertion failed", assertion) : string(description.getStringLiteral());
        var error = new ConstructExpr(new Reference(LanguageRuntime.ASSERTION_ERROR), LanguageRuntime.ASSERTION_ERROR, List.of(message), at);
        var raise = stmt("throw", null, null, error, List.of(), List.of(), assertion);
        var check = stmt("if", null, null, failure, List.of(raise), List.of(), assertion);
        var binding = variable.getDeclarationModel();
        var kind = usesNull ? Kind.NULL : SEQUENTIAL;
        bindingKinds.put(binding, kind);
        return stmt("local", bind(binding), kind, region(List.of(check), expr(source), assertion),
                List.of(), List.of(), assertion);
    }
    private Map<Tree.Term, LocalRead> assertionReads;

    private record AssertionSource(String prefix, List<String> texts) {}

    private List<Statement> sourceAssertion(Tree.Assertion assertion) {
        return sourceAssertion(assertion, false);
    }
    private List<Statement> sourceAssertion(Tree.Assertion assertion, boolean terminal) {
        var list = assertion.getConditionList();
        var conditions = list.getConditions();
        var source = assertionSourceText();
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

    private String assertionSourceText() {
        if (originalNothing != null && current == originalNothing.unit()) return originalNothing.sourceText();
        if (!libraryUnits.contains(current)) return required(sourceTexts.get(current.sourceName()));
        try (var input = ScalarLowering.class.getClassLoader().getResourceAsStream(current.sourceName())) {
            return new String(required(input).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        }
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
        if (condition instanceof Tree.NonemptyCondition nonempty) {
            var binding = nonemptyCapture(nonempty);
            var variable = (Tree.Variable) nonempty.getVariable();
            var raw = new LocalRead(binding.value().type(), binding.binding(), loc(condition));
            checks.add(stmt("local", binding.binding(), raw.type(), binding.value(), List.of(), List.of(), condition));
            checks.add(assertionGuard(list, message, failed, binding.test(), List.of(), false));
            checks.add(stmt("local", bind(variable.getDeclarationModel()), binding.view(),
                    captureValue(raw, binding.view(), variable), List.of(), List.of(), variable));
        } else if (condition instanceof Tree.ExistsCondition exists) {
            var variable = (Tree.Variable) exists.getVariable();
            var input = variable.getSpecifierExpression().getExpression();
            var inputType = specializedType(input.getTypeModel()).resolveAliases();
            var presentType = specializedType(variable.getDeclarationModel().getType());
            if (!nullableString(inputType, unit) && !(scalar(inputType, input) instanceof OptionalValue)
                    || !presentType.isExactly(unit.getDefiniteType(inputType)))
                reject(condition, "Exists assertion requires an admitted optional input and its exact checked binding");
            var capture = existsCapture(exists);
            var raw = new LocalRead(capture.value().type(), capture.binding(), loc(input));
            checks.add(stmt("local", capture.binding(), raw.type(), capture.value(), List.of(), List.of(), input));
            var test = capture.test() == null ? new PresentExpr(raw, loc(condition)) : capture.test();
            checks.add(assertionGuard(list, message, failed, test, List.of(), false));
            if (capture.test() != null)
                checks.add(stmt("local", bind(variable.getDeclarationModel()), capture.view(),
                        captureValue(raw, capture.view(), variable), List.of(), List.of(), variable));
        } else {
            var is = (Tree.IsCondition) condition;
            var variable = (Tree.Variable) is.getVariable();
            var input = variable.getSpecifierExpression().getExpression();
            var tested = specializedType(is.getType().getTypeModel());
            if (selectedSequenceBody() && reifiedStreamNullability() && tested.getDeclaration() instanceof TypeParameter parameter
                    && (parameter.getContainer() == owner || scopedSequenceClasses.containsKey(owner))
                    && sequenceElement(parameter) && parameterRead(input) == unit.getNullValueDeclaration()) {
                var test = new MemberCall(Kind.BOOLEAN, self(condition), SEQUENCE_ADMITS_NULL, List.of(), loc(condition));
                checks.add(assertionGuard(list, message, failed, test, List.of(), false));
                bindingKinds.put(variable.getDeclarationModel(), Kind.NULL);
                checks.add(stmt("local", bind(variable.getDeclarationModel()), Kind.NULL, expr(input), List.of(), List.of(), variable));
                return;
            }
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
        if (condition instanceof Tree.IsCondition is && is.getType().getTypeModel().isExactly(unit.getIntegerType())) {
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

    private final Deque<List<Runnable>> viewScopes = new ArrayDeque<>();
    private void view(Tree.Variable variable, Capture capture, Kind kind) {
        var d = required(variable.getDeclarationModel());
        if (capture.test() instanceof CaseTest test) {
            var type = d.getType();
            var checkedKind = guardViewKind(type, test, variable);
            boolean checked = checkedKind.equals(kind)
                    || variable.getType() instanceof Tree.SyntheticVariable && d.getOriginalDeclaration() != null
                        && (nominalUnion(test.operand().type())
                            || UpstreamIteration.PUBLIC_SEQUENTIAL.equals(test.operand().type())
                                && UpstreamIteration.integerRangeOrEmpty(type, unit))
                        && checkedKind.equals(test.operand().type());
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
    private Capture nonemptyCapture(Tree.NonemptyCondition nonempty) {
        if (!(nonempty.getVariable() instanceof Tree.Variable variable)) {
            reject(nonempty,"Nonempty requires a sequence binding");
            throw new AssertionError();
        }
        var expression = required(variable.getSpecifierExpression()).getExpression();
        var value = expr(expression);
        if (UpstreamIteration.RANGE.equals(value.type())) {
            var at = loc(nonempty);
            var range = UpstreamIteration.RANGE;
            var empty = new Reference(LanguageRuntime.EMPTY);
            var result = new Capture("$s" + nextSnapshot++, value, nonempty.getNot() ? empty : range,
                    nonempty.getNot() ? range : empty, new BooleanLiteral(!nonempty.getNot(), at));
            view(variable, result, result.view());
            return result;
        }
        if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(value.type())) {
            var at = loc(nonempty);
            var name = "$s" + nextSnapshot++;
            var empty = new Reference(LanguageRuntime.EMPTY);
            var present = UpstreamIteration.integerRangeOrEmpty(expression.getTypeModel(), unit)
                    ? UpstreamIteration.RANGE : UpstreamIteration.PUBLIC_SEQUENTIAL;
            var check = new CaseTest(new LocalRead(value.type(), name, at), empty, !nonempty.getNot(), at);
            var result = new Capture(name, value, nonempty.getNot() ? empty : present,
                    nonempty.getNot() ? present : empty, check);
            view(variable, result, result.view());
            return result;
        }
        var present = nonemptyNominalCase(expression.getTypeModel(), value.type());
        if (present != null) {
            var at = loc(nonempty);
            var name = "$s" + nextSnapshot++;
            var snapshot = new LocalRead(value.type(), name, at);
            var test = new CaseTest(snapshot, EMPTY_SEQUENCE, !nonempty.getNot(), at);
            var range = scalar(present, nonempty);
            var result = new Capture(name, value, nonempty.getNot() ? EMPTY_SEQUENCE : range,
                    nonempty.getNot() ? range : EMPTY_SEQUENCE, test);
            view(variable, result, result.view());
            return result;
        }
        if (value.type() instanceof Reference range && classRepresentations.containsKey(range)
                && storedRangeOwner(classRepresentations.get(range).body().syntax().getDeclarationModel())
                && closedStoredRange(variable.getDeclarationModel().getType())) {
            var at = loc(nonempty);
            var name = "$s" + nextSnapshot++;
            var check = new CaseTest(new LocalRead(range, name, at), range, nonempty.getNot(), at);
            var result = new Capture(name, value, range, range, check);
            view(variable, result, range);
            return result;
        }
        if (sequenceShape(expression.getTypeModel()) == null) reject(nonempty,"Nonempty requires an exact sequence");
        rejectPrivateIterableDispatch(value, expression, nonempty);
        var name = "$s" + nextSnapshot++;
        var test = new CaseTest(new LocalRead(SEQUENTIAL,name,loc(nonempty)), NONEMPTY_SEQUENCE,nonempty.getNot(),loc(nonempty));
        var result = new Capture(name,value,SEQUENTIAL,SEQUENTIAL,test);
        view(variable,result,SEQUENTIAL);
        return result;
    }

    private Capture capture(Tree.ConditionList list) {
        if (list.getConditions().size() != 1)
            reject(list, "Requires exactly one Boolean or positive exists condition");
        if (list.getConditions().getFirst() instanceof Tree.NonemptyCondition nonempty) {
            var result = nonemptyCapture(nonempty);
            captures.put(list, result);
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
            var variable = (Tree.Variable) is.getVariable();
            var pull = ungroup(variable.getSpecifierExpression().getExpression());
            boolean saved = pull instanceof Tree.BaseMemberExpression read
                    && read.getDeclaration() instanceof Value && scalar(pull.getTypeModel(), pull) instanceof NextResult;
            boolean acquired = pull instanceof Tree.InvocationExpression call
                    && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                    && ReifiedIterableMembers.direct(member) && call.getPositionalArgumentList() != null
                    && call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().isEmpty()
                    && next != null && memberRoots.containsKey(member.getDeclaration()) && root(member.getDeclaration()) == next;
            if (is.getType().getTypeModel().getDeclaration() != unit.getLanguageModuleDeclaration("Finished") || !saved && !acquired)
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
        var tested=is.getType().getTypeModel();
        var name="$s"+nextSnapshot++;
        var snapshot=new LocalRead(value.type(),name,loc(is));
        var test=exactCaseTest(snapshot,expression.getTypeModel(),tested,is.getNot(),is);
        Kind matching = guardViewKind(tested, test, is);
        Kind complement = value.type() instanceof NextResult next ? next.element()
                : guardViewKind(expression.getTypeModel().minus(tested), test, is);
        Kind present=is.getNot()?complement:matching;
        Kind other=is.getNot()?matching:complement;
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
        else { reject(e,"exists requires an admitted nullable value");throw new AssertionError(); }
        var name="$s"+nextSnapshot++;
        Capture captured;
        if (!scalar(variable.getDeclarationModel().getType(),variable).equals(present))
            reject(variable,"Exists binding must narrow to its exact present type");
        if(value.type() instanceof OptionalValue || value.type() instanceof UnionValue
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
            return (!other.nullable() || union.nullable())
                    && other.cases().stream().allMatch(kind -> unionContains(union, kind));
        if(input==Kind.NULLABLE_STRING)return union.nullable() && union.cases().contains(Kind.STRING);
        if(input instanceof OptionalReference optional)return union.nullable() && union.cases().contains(optional.element());
        if(input instanceof OptionalValue optional)return union.nullable() && union.cases().contains(optional.present());
        if (input instanceof Reference ref && nominalUnion(union)) {
            var application = classRepresentations.get(ref);
            if (application != null)
                return union.cases().stream().anyMatch(kind -> kind.equals(ref)
                        || kind instanceof Reference target && classRepresentations.containsKey(target)
                            && exactProjection(appliedReceiver(application), (ClassOrInterface) referenceModels.get(target),
                                appliedReceiver(classRepresentations.get(target))));
        }
        return input==Kind.NULL?union.nullable():union.cases().contains(input);
    }
    private void consume(Expr value, Kind expected, Node n) {
        if (PublicAppliedTypes.map(expected) && expected.equals(value.type())) return;
        if (expected instanceof Callable signature && signature.binding().equals(PUBLIC_UNARY_CALLABLE)
                && expected.equals(value.type())) return;
        if (ENTRY_VALUE.equals(value.type()) || ENTRY_VALUE.equals(expected)) {
            var payload = expected instanceof NextResult next ? next.element() : expected;
            if (!value.type().equals(payload)) reject(n, "Entry requires an exact checked carrier");
            return;
        }
        if(value.type()==Kind.NULL && expected==Kind.NULL)return;
        if (selectedSequenceBody() && value.type() == Kind.NULL && expected == Kind.ERASED) return;
        if(expected instanceof UnionValue union && unionContains(union,value.type()))return;
        if (upstreamIterationTransport(value.type(), expected)) return;
        if(expected instanceof NextResult result) {
            if (value.type() instanceof NextResult actual && actual.element().equals(result.element())
                    || value.type() instanceof Reference r && referenceModels.containsKey(r)
                    && ancestry(referenceModels.get(r)).contains(unit.getLanguageModuleDeclaration("Finished"))) return;
            consume(value,result.element(),n);return;
        }
        if(expected instanceof OptionalReference optional && (value.type()==Kind.NULL || value.type().equals(optional.element()) || value.type().equals(expected))) return;
        if (expected instanceof OptionalValue optional && (value.type()==Kind.NULL || value.type().equals(optional.present())
                || value.type().equals(expected) || optional.present() == Kind.ERASED && value.type() instanceof Variable)) return;
        if (expected instanceof ThrowableValue && (value.type() instanceof CaughtFailure
                || value.type() == expected || expected == ThrowableValue.OPTIONAL
                    && (value.type() == Kind.NULL || value.type() == ThrowableValue.PRESENT))) return;
        if (expected != Kind.NULLABLE_STRING) nonNull(value, n);
        if (expected == OBJECT && (objectTransport(value.type())
                || value.type() == Kind.ERASED && publishedIterationOwners.contains(owner))) return;
        if (expected == Identity.IDENTIFIABLE) {
            if (!identityValue(value)) reject(n, "Identifiable requires an admitted non-null source instance or proven parameter");
            return;
        }
        if (value.type() == FIXED_TUPLE) {
            if (expected == FIXED_TUPLE || tupleWidening(value.type(), expected)) return;
            reject(n, "Fixed Tuple requires a checked fixed shape or supported collection carrier");
        }
        if (expected == FIXED_TUPLE) reject(n, "Fixed Tuple requires a checked fixed shape");
        if (expected == Kind.ERASED && (value.type() == Kind.ERASED || value.type() instanceof Variable || value.type() instanceof Reference
                || value.type() == Kind.STRING)) return;
        if (value.type() instanceof Callable from && expected instanceof Callable to && rangedPrefix(from, to)) return;
        boolean text = expected == Kind.NULLABLE_STRING && text(value);
        boolean upcast = numeric(value.type()) && expected instanceof Reference ref && nativeProtocol(referenceModels.get(ref));
        if (value.type() == Kind.CHARACTER && expected instanceof Reference ref && linkedCharacter != null)
            upcast = linkedCharacter.ownsReference(ref);
        if (value.type() instanceof Reference actual && expected instanceof Reference target) {
            var model = referenceModels.get(actual);
            upcast = actual.equals(target) || actual.equals(ARRAY) && target.equals(PUBLIC_LIST)
                    || target.equals(UpstreamIteration.PUBLIC_SEQUENTIAL)
                        && (actual.equals(UpstreamIteration.RANGE) || actual.binding().equals(LanguageRuntime.EMPTY))
                    || actual.equals(NONEMPTY_SEQUENCE) && target.equals(SEQUENTIAL)
                    || target.equals(INDEXED_LIST) && !indexedListRoots.isEmpty()
                        && (actual.equals(SEQUENTIAL) || actual.equals(NONEMPTY_SEQUENCE))
                    || model != null && ancestry(model).contains(referenceModels.get(target));
            if (!upcast && (target.equals(SEQUENTIAL) || target.equals(NONEMPTY_SEQUENCE))
                    && model instanceof ClassOrInterface source && sequenceShape(source.getType()) != null
                    && !partialIterableInterface(source, source.getType()))
                upcast = source.inherits(sequences.sequence().declaration());
            if (!upcast && (target.equals(SEQUENTIAL) || target.equals(NONEMPTY_SEQUENCE))
                    && model instanceof ClassOrInterface owner && sequenceTransportOwners.contains(owner)
                    && classRepresentations.containsKey(actual)) {
                var application = appliedReceiver(classRepresentations.get(actual));
                upcast = application.getSupertype(unit.getSequenceDeclaration()) != null;
                if (upcast) checkPartialIterableWidening(owner, application, n);
            }
            if (upcast && target.equals(references.get(originalIterable))
                    && model instanceof ClassOrInterface source && classRepresentations.containsKey(actual))
                checkPartialIterableWidening(source, appliedReceiver(classRepresentations.get(actual)), n);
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

    private Expr floating(Tree.FloatLiteral n) {
        double value=Double.parseDouble(n.getText());
        if(Double.isInfinite(value)) reject(n,"Float literal exceeds JVM binary64 range");
        if(value==0.0 && n.getText().split("[eE]",2)[0].chars().anyMatch(c -> c>='1' && c<='9')) {
            var at=loc(n);
            diagnostics.add(new Diagnostic(at.source(),Diagnostic.Severity.WARNING,Diagnostic.Origin.CODEGEN,at.line(),at.column(),"Float literal underflows to zero",0));
        }
        return new FloatLiteral(value,loc(n));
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
            var slot = publishedProtocolSlot(member);
            for (int i = 0; i < args.size(); i++)
                args.set(i, publicProtocolArgument(args.get(i), slot == null ? Kind.ERASED : slot.arguments().get(i), t));
            var invocation = slot == null
                    ? new MemberCall(scalar(member.getType(), t), new CastExpr(references.get(protocol), oldRead, loc(t)),
                            memberBinding(member), args, loc(t))
                    : publishedProtocolInvocation(slot, oldRead, args, t);
            result = adapt(invocation, selfArgument(applied), t);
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
        if (result instanceof NativeCall call && n instanceof Tree.PowerOp
                && left instanceof IntegerLiteral base && right instanceof IntegerLiteral exponent && exponent.value() >= 0
                && n.getLeftTerm().getTypeModel().isExactly(unit.getIntegerType())
                && n.getRightTerm().getTypeModel().isExactly(unit.getIntegerType())
                && n.getTypeModel().isExactly(unit.getIntegerType())) {
            // The checked native Integer operation wraps each multiplication to one JVM word.
            var modulus = java.math.BigInteger.ONE.shiftLeft(Long.SIZE);
            long constant = java.math.BigInteger.valueOf(base.value())
                    .modPow(java.math.BigInteger.valueOf(exponent.value()), modulus).longValue();
            return new NativeCall(call.type(), call.owner(), call.method(), call.arguments(), call.location(), constant);
        }
        return n instanceof Tree.NotEqualOp?new UnaryExpr(Kind.BOOLEAN,UnaryOperator.NOT,result,loc(n)):result;
    }
    private Expr nativeOperation(String method, Expr receiver, List<Expr> args, Kind result, Node site) {
        var values = new ArrayList<Expr>();
        values.add(receiver);
        values.addAll(args);
        if (method.equals("equals")) {
            if (args.size() != 1 || !numeric(args.getFirst().type()))
                reject(site, "Numeric equals requires a statically numeric argument");
            values.set(1, new CastExpr(Kind.ERASED, upstreamBoxedObject(args.getFirst(), site), loc(site)));
        }
        return numericJvmCall(publicNumericBox(receiver.type()).binding(), receiver.type(), method, result, values, site);
    }
    private Declaration checkedNumericMember(Tree.QualifiedMemberExpression member) {
        var declaration = member.getDeclaration();
        var raw = member.getPrimary().getTypeModel().resolveAliases();
        var model = specializedType(raw).getDeclaration();
        if (!ReifiedIterableMembers.direct(member) || declaration == null || !declaration.isShared()
                || declaration.isStatic() || member.getTarget() == null || member.getTarget().getDeclaration() != declaration)
            reject(member, "Numeric members require a direct checked receiver and declaration");
        var actual = model.getMember(declaration.getName(), null, false);
        if (actual == declaration || raw.getDeclaration() != model && actual != null && actual.isActual()
                && actual.isShared() && !actual.isStatic()
                && actual.getRefinedDeclaration() == declaration.getRefinedDeclaration()) return actual;
        throw unsupportedNumericMember(member);
    }

    private org.eclipse.ceylon.model.typechecker.model.Reference numericMemberApplication(
            Tree.QualifiedMemberExpression member, TypedDeclaration declaration) {
        return declaration == member.getDeclaration() ? member.getTarget()
                : specializedType(member.getPrimary().getTypeModel()).getTypedMember(declaration, List.of());
    }

    private Expr nativeMethod(Tree.QualifiedMemberExpression member, Expr receiver, List<Expr> arguments, Node site) {
        receiver = checkedNativeReceiver(member, receiver);
        if (!(checkedNumericMember(member) instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || !method.isNative() || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1)
            throw unsupportedNumericMember(site);
        var formals = method.getFirstParameterList().getParameters();
        var root = (org.eclipse.ceylon.model.typechecker.model.Function) method.getRefinedDeclaration();
        var rootFormals = root.getFirstParameterList().getParameters();
        if (arguments.size() > formals.size() || formals.stream().anyMatch(f -> f.isSequenced())
                || rootFormals.size() != formals.size())
            throw unsupportedNumericMember(site);
        for (int index = arguments.size(); index < formals.size(); index++)
            if (!formals.get(index).isDefaulted() && !rootFormals.get(index).isDefaulted())
                throw unsupportedNumericMember(site);
        var operands = new ArrayList<Expr>();
        operands.add(receiver);
        var applied = numericMemberApplication(member, method);
        for (int index = 0; index < arguments.size(); index++) {
            var parameter = applied.getTypedParameter(formals.get(index)).getFullType();
            var value = arguments.get(index);
            var expected = parameter.isExactly(unit.getObjectType()) || parameter.isExactly(unit.getAnythingType())
                    ? Kind.ERASED : scalar(parameter, site);
            if (expected == Kind.ERASED && upstreamRuntime)
                operands.add(new CastExpr(Kind.ERASED, upstreamObjectValue(value, site), loc(site)));
            else {
                if (expected != Kind.ERASED) consume(value, expected, site);
                operands.add(boundary(value, expected, site));
            }
        }
        var result = method.isDeclaredVoid() ? Kind.VOID : scalar(applied.getType(), site);
        var owner = publicNumericBox(receiver.type()).binding();
        return numericJvmCall(owner, receiver.type(), method.getName(), result, operands, site);
    }

    private String numericParameters(List<Expr> operands, Node site) {
        var parameters = new StringBuilder("(");
        for (var operand : operands) parameters.append(numericDescriptor(operand.type(), site));
        return parameters.toString();
    }

    private String numericDescriptor(Kind kind, Node site) {
        return switch (kind) {
            case Scalar.BYTE -> "B";
            case Scalar.CHARACTER -> "I";
            case Scalar.FLOAT -> "D";
            case Scalar.INTEGER -> "J";
            case Scalar.BOOLEAN -> "Z";
            case Scalar.STRING, Scalar.NULLABLE_STRING -> "Ljava/lang/String;";
            case Scalar.VOID -> "V";
            case Erased ignored -> "Ljava/lang/Object;";
            case Reference reference when reference.binding().equals(LanguageRuntime.COMPARISON) ->
                "Lceylon/language/Comparison;";
            default -> throw unsupportedNumericMember(site);
        };
    }

    private Expr numericJvmCall(String owner, Kind receiver, String member, Kind result, List<Expr> operands, Node site) {
        var parameters = numericParameters(operands, site) + ")";
        var slots = upstreamScalarMembers;
        if (slots == null) reject(site, "Numeric operations require the pinned historical language runtime JAR");
        var at = loc(site);
        if (slots.containsStatic(owner, member, parameters + numericDescriptor(result, site)))
            return new NativeCall(result, receiver, member, operands, at);
        if (result == Kind.INTEGER && slots.containsStatic(owner, member, parameters + "I"))
            return new CastExpr(Kind.INTEGER, new NativeCall(result, receiver, member, operands, at), at);
        throw unsupportedNumericMember(site);
    }

    private Rejected unsupportedNumericMember(Node site) {
        reject(site, "Numeric member has no matching checked JVM binding");
        throw new AssertionError();
    }

    private Expr checkedNativeReceiver(Tree.QualifiedMemberExpression member, Expr receiver) {
        var type = specializedType(member.getPrimary().getTypeModel());
        if (!nativeType(type) || receiver.type() != nativeKind(type))
            reject(member, "Numeric member requires the checked primitive receiver carrier");
        return receiver;
    }

    private Expr nativeProperty(Tree.QualifiedMemberExpression member) {
        var declaration = checkedNumericMember(member);
        var receiver = checkedNativeReceiver(member, expr(member.getPrimary()));
        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method) {
            var root = (org.eclipse.ceylon.model.typechecker.model.Function) method.getRefinedDeclaration();
            var formals = root.getFirstParameterList().getParameters();
            var signature = formals.stream().anyMatch(p -> p.isDefaulted())
                    ? defaultedSignature(member, method, formals) : callable(member.getTypeModel(), member);
            return finiteClosure(signature, receiver, (captured, arguments) -> nativeMethod(member, captured, arguments, member), member);
        }
        if (!(declaration instanceof Value value)) throw unsupportedNumericMember(member);
        return lowerNumericRead(value, numericMemberApplication(member, value).getType(), receiver, member);
    }

    private Expr lowerNumericRead(Value declaration, Type type, Expr receiver, Node site) {
        var result = scalar(type, site);
        var name = switch (declaration.getName()) {
            case "hash" -> "hashCode";
            case "string" -> "toString";
            default -> SourceLibrarySymbols.getter(declaration.getName());
        };
        return numericJvmCall(publicNumericBox(receiver.type()).binding(), receiver.type(), name, result, List.of(receiver), site);
    }

    private Expr checkedNumericStaticCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        if (nativeNumbers == null || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)) return null;
        var body = nativeNumbers.sourceMethod(member.getDeclaration());
        if (body == null || qualifier.getDeclaration() != member.getDeclaration().getContainer()) return null;
        var target = body.declaration().getDeclarationModel();
        if (!target.getTypeParameters().isEmpty() || target.getParameterLists().size() != 1
                || !nativeType(target.getType()) || target.getFirstParameterList().getParameters().stream().anyMatch(
                    formal -> formal.isDefaulted() || formal.isSequenced() || !nativeType(formal.getType()))) return null;
        var formals = target.getFirstParameterList().getParameters();
        var supplied = CheckedArguments.written(call, formals);
        if (supplied == null || supplied.size() != formals.size()) reject(call, "Static scalar calls require their checked arguments");
        var prelude = new ArrayList<Statement>();
        var operands = new Expr[formals.size()];
        for (var entry : supplied.entrySet()) {
            var argument = entry.getValue();
            var value = expr(argument);
            consume(value, nativeKind(entry.getKey().getType()), argument);
            operands[formals.indexOf(entry.getKey())] = snapshotArgument(value, prelude);
        }
        var kind = nativeKind(((ClassOrInterface) qualifier.getDeclaration()).getType());
        var result = numericJvmCall(publicNumericBox(kind).binding(), kind, target.getName(),
                nativeKind(target.getType()), List.of(operands), call);
        return region(prelude, result, call);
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
        return concreteNongenericSourceClass(owner) && members.contains(declaration) ? owner : null;
    }

    private Expr checkedCallableReference(Tree.Term site) {
        var constructor = constructorReference(site, null, null);
        if (constructor != null) return constructor;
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
                return fixedClosure(signature, null, arguments -> {
                    var receiver = arguments.getFirst();
                    if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                        return reference(method, receiver, applied, qualifier.getType(), member);
                    return property(declaration, receiver, member, applied);
                }, member);
            }
        }
        return null;
    }

    private Expr constructorReference(Tree.Term site, Type expected, Callable contextual) {
        if (site instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class constructor
                && type.getTarget() instanceof Type application && constructor.getParameterList() != null) {
            var applied = specializedType(application);
            var actual = specializedType(type.getTypeModel());
            boolean checkedEntry = contextual != null && hasEntryOwner(applied);
            if (specializedType(application.getFullType()).isExactly(actual)
                    && (expected == null || actual.isExactly(expected))
                    && (checkedEntry || concreteNongenericSourceClass(constructor)
                        || contextual != null && ordinarySourceClass(constructor) && !constructor.isAbstract())) {
                var parameters = constructor.getParameterList().getParameters();
                if (parameters.stream().anyMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced()))
                    reject(site, "Constructor values require fixed required parameters");
                var signature = contextual == null ? callable(actual, type) : contextual;
                boolean specializedOwner = usesAppliedClass(applied);
                var carrier = checkedEntry ? entryKind(applied, type)
                        : specializedOwner ? classApplication(applied, type) : required(references.get(constructor));
                return fixedClosure(signature, null, inputs -> {
                    var arguments = new ArrayList<Expr>();
                    for (int index = 0; index < inputs.size(); index++) {
                        var parameter = parameters.get(index);
                        var kind = checkedEntry || specializedOwner ? scalar(applied.getTypedParameter(parameter).getType(), type)
                                : parameterKind(parameter, type);
                        arguments.add(boundary(inputs.get(index), kind, type));
                    }
                    return checkedEntry ? newEntry(carrier, arguments, applied.getTypeArgumentList(), type)
                            : new ConstructExpr(carrier, carrier.binding(), arguments, loc(type));
                }, type);
            }
        }
        return null;
    }

    private static boolean objectTransport(Kind type) {
        return type instanceof Reference || type instanceof Callable || runtimeFloatUnion(type)
                || type == Identity.IDENTIFIABLE || type instanceof CaughtFailure || type == ThrowableValue.PRESENT
                || numeric(type) || type == Kind.BOOLEAN || type == Kind.STRING || type == Kind.CHARACTER;
    }

    private Expr upstreamBoxedObject(Expr value, Node site) {
        if (value.type() == Kind.FLOAT) return runtimeFloatBox(value, site);
        if (value.type() == Kind.BYTE) return runtimeByteBox(value, site);
        var owner = switch (value.type()) {
            case Scalar.INTEGER -> LanguageRuntime.INTEGER;
            case Scalar.BOOLEAN -> LanguageRuntime.BOOLEAN;
            case Scalar.STRING -> LanguageRuntime.STRING;
            case Scalar.CHARACTER -> LanguageRuntime.CHARACTER;
            default -> null;
        };
        return owner == null ? new CastExpr(OBJECT, value, loc(site))
                : new RuntimeCall(new Reference(owner), owner, "instance", List.of(value), loc(site));
    }

    private Expr upstreamObjectValue(Expr value, Node site) {
        var at = loc(site);
        if (value.type() instanceof OptionalValue optional && optional.present() != Kind.ERASED) {
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(value, prelude);
            var present = upstreamBoxedObject(boundary(saved, optional.present(), site), site);
            return region(prelude, new SelectExpr(OBJECT, new PresentExpr(saved, at), present, new NullLiteral(at), at), site);
        }
        if (value.type() instanceof UnionValue union) {
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(value, prelude);
            Expr result = new CastExpr(OBJECT, saved, at);
            for (var kind : Scalar.values()) {
                if (!union.cases().contains(kind) || kind == union.runtimeBox()) continue;
                result = new SelectExpr(OBJECT, new CaseTest(saved, kind, false, at),
                        upstreamBoxedObject(boundary(saved, kind, site), site), result, at);
            }
            return region(prelude, result, site);
        }
        return value.type() == Kind.NULLABLE_STRING ? entryTupleBox(value, site) : upstreamBoxedObject(value, site);
    }

    private Expr runtimeFloatBox(Expr value, Node site) {
        var box = new Reference(LanguageRuntime.FLOAT);
        // A direct scalar view of a known runtime box can cross back without allocating a fresh one.
        if (value instanceof RuntimeMemberCall read && read.type() == Kind.FLOAT
                && read.receiver().type().equals(box)
                && read.method().equals("doubleValue") && read.arguments().isEmpty())
            return read.receiver();
        return new RuntimeCall(box, box.binding(), "instance", List.of(value), loc(site));
    }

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
        if (!nonReturningValue(term)) {
            if (expected != null && expected.equals(references.get(originalIterable))
                    && ungroup(term) instanceof Tree.QualifiedMemberExpression read && ReifiedIterableMembers.direct(read)
                    && members.contains(read.getDeclaration()) && receiverElementResult(root(read.getDeclaration()))
                    && pairStreamType(read.getTypeModel(), unit)) {
                var source = receiver(read);
                return new MemberCall(expected, source, memberBinding(read.getDeclaration()), List.of(), loc(read));
            }
            var value = upstreamEmptyBoundary(widenMaterialized(lowerValue(term, expected), expected, term), term, expected);
            return stockSequenceBoundary(value, expected, term);
        }
        if (!nonReturningContext(expected))
            reject(term, "Nothing expression requires a String, Integer, Boolean or concrete source-class value position");
        var shape = ungroup(term);
        if (shape instanceof Tree.InvocationExpression call) return call(call, false, true);
        var read = (Tree.BaseMemberExpression) shape;
        return new DirectCall(NonReturning.INSTANCE, bind(read.getDeclaration()), List.of(), loc(read));
    }
    private Tree.Expression upstreamIndexKey(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element key)
                || PublicAppliedTypes.map(index.getPrimary().getTypeModel().resolveAliases(), index.getUnit()) == null)
            return null;
        var lookup = index.getUnit().getMapDeclaration().getDirectMember("get", null, false);
        return lookup != null && publicObjectMember(lookup, index.getUnit()) ? key.getExpression() : null;
    }

    private boolean publicObjectMember(Declaration declaration, Unit unit) {
        if (!(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != unit.getMapDeclaration() || !method.getTypeParameters().isEmpty()
                || method.getParameterLists().size() != 1) return false;
        var parameters = method.getFirstParameterList().getParameters();
        return parameters.size() == 1 && parameters.getFirst().getType().isExactly(unit.getObjectType())
                && reifiedIterableMembers.binds(PublicAppliedTypes.MAP, method, method.getName(),
                        "(Ljava/lang/Object;)Ljava/lang/Object;");
    }

    private Expr upstreamMapLookup(Tree.Term primary, Tree.Expression key, Type result, Node site, String method) {
        var receiver = expr(primary);
        var input = upstreamObjectValue(expr(key), key);
        return linkedBoxedRead(new RuntimeMemberCall(Kind.ERASED, receiver, method, List.of(input), loc(site)),
                scalar(result, site), site);
    }

    private Expr linkedBoxedRead(Expr raw, Kind result, Node site) {
        var at = loc(site);
        if (result == Kind.NULL)
            return region(List.of(stmt("discard", null, null, raw, List.of(), List.of(), site)), new NullLiteral(at), site);
        if (result instanceof UnionValue union) {
            var bridged = List.of(Kind.STRING, Kind.INTEGER).stream()
                    .filter(kind -> union.cases().contains(kind) && union.runtimeBox() != kind)
                    .toList();
            if (bridged.isEmpty()) return new CastExpr(union, raw, at);
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(raw, prelude);
            Expr converted = new CastExpr(union, saved, at);
            // A linked default returns Item|Default in public Ceylon boxes.
            // Translate only the cases whose local union representation differs.
            for (var kind : bridged) {
                var owner = kind == Kind.STRING ? PUBLIC_STRING : publicNumericBox(kind);
                var test = new CaseTest(saved, owner, false, at);
                var value = boundary(linkedBoxedRead(saved, kind, site), union, site);
                converted = new SelectExpr(union, test, value, converted, at);
            }
            return region(prelude, converted, site);
        }
        if (result == Kind.STRING)
            return new RuntimeMemberCall(result, new CastExpr(PUBLIC_STRING, raw, at), "toString", List.of(), at);
        if (result == Kind.NULLABLE_STRING) {
            var prelude = new ArrayList<Statement>();
            var value = snapshotArgument(raw, prelude);
            var string = new RuntimeMemberCall(Kind.STRING, new CastExpr(PUBLIC_STRING, value, at), "toString", List.of(), at);
            return region(prelude, new SelectExpr(result, new PresentExpr(value, at), string, new NullLiteral(at), at), site);
        }
        if (numeric(result) || result == Kind.BOOLEAN) {
            var box = sequenceScalarBox(result);
            return new RuntimeMemberCall(result, new CastExpr(box, raw, at),
                    result == Kind.BOOLEAN ? "booleanValue" : publicNumericRead(result), List.of(), at);
        }
        if (result == Kind.CHARACTER) return new CharacterCast(result, raw, at);
        if (result instanceof OptionalValue optional && optional.present() == Kind.INTEGER)
            return linkedOptionalNumeric(new CastExpr(new OptionalValue(Kind.INTEGER, true), raw, at), Kind.INTEGER, site);
        return new CastExpr(result, raw, at);
    }

    private Statement linkedRuntimeTraversal(Tree.ForStatement loop, Tree.Variable variable, Tree.Term input, Expr source, Type element) {
        var cursor = new RuntimeMemberCall(UpstreamIteration.PUBLIC_CURSOR, source, "iterator", List.of(), loc(input));
        var carrier = PublicAppliedTypes.entryForMap(source.type());
        return linkedIteratorTraversal(loop, variable, cursor, element, carrier);
    }

    private Statement linkedIteratorTraversal(Tree.ForStatement loop, Tree.Variable variable, Expr cursor, Type element) {
        return linkedIteratorTraversal(loop, variable, cursor, element, null);
    }

    private Statement linkedIteratorTraversal(Tree.ForStatement loop, Tree.Variable variable, Expr cursor, Type element, Kind carrier) {
        var target = new Loop(nextLoop++);
        target.tracksExhaustion = true;
        target.next = "next";
        target.finished = new Reference(LanguageRuntime.SINGLETON);
        var raw = "$s" + nextSnapshot++;
        var body = new ArrayList<Statement>();
        if (variable == null && loop.getForClause().getForIterator() instanceof Tree.PatternIterator pattern) {
            var bindings = plainPairBindings(pattern.getPattern());
            var positions = streamPairPositions(element, unit);
            if (bindings.isEmpty() || positions == null) reject(pattern, "Checked collection traversal requires two exact Tuple positions");
            var saved = new LocalRead(Kind.ERASED, raw, loc(pattern));
            addTupleBindings(body, bindings, positions, publicIndexedReceiver(saved, pattern), null, "Tuple traversal");
        } else {
            if (variable == null) reject(loop, "Checked collection traversal requires one immutable element");
            var model = variable.getDeclarationModel();
            if (model.isVariable() || !model.getType().isExactly(element))
                reject(variable, "Checked collection traversal requires the exact element");
            annotations(variable, false);
            var payload = carrier != null ? carrier
                    : element.isNothing() ? Kind.BOTTOM
                    : streamPairPositions(element, unit) != null ? PUBLIC_LIST : scalar(element, variable);
            bindingKinds.put(model, payload);
            body.add(stmt("local", bind(model), payload,
                    linkedBoxedRead(new LocalRead(Kind.ERASED, raw, loc(variable)), payload, variable),
                    List.of(), List.of(), variable));
        }
        loops.push(target);
        try { body.addAll(block(loop.getForClause().getBlock())); } finally { loops.pop(); }
        var alternative = loop.getElseClause() == null ? List.<Statement>of() : block(loop.getElseClause().getBlock());
        return new Statement("stream", raw, Kind.ERASED, cursor, body, alternative, loc(loop), null, target);
    }

    private static Type upstreamIterationElement(Type type, Unit unit) {
        var element = UpstreamIteration.element(type, unit);
        return element != null && UpstreamIteration.elementBox(element, unit) != null ? element : null;
    }

    private final Set<Tree.Term> upstreamEmptyInputs = Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean upstreamIterator(Type type, Unit unit) {
        var iterator = type == null ? null : type.resolveAliases();
        return iterator != null && iterator.getDeclaration() == unit.getIteratorDeclaration()
                && UpstreamIteration.elementBox(iterator.getTypeArgumentList().getFirst(), unit) != null;
    }

    private boolean upstreamApplication() {
        return upstreamRuntime && !libraryUnits.contains(current);
    }

    private boolean upstreamIterable(Type type, Unit unit) {
        var iterable = type == null ? null : type.resolveAliases();
        return iterable != null && iterable.getDeclaration() == unit.getIterableDeclaration()
                && (upstreamIterationElement(iterable, unit) != null || upstreamRefinementResult(iterable, unit));
    }

    private static TypeParameter nonemptyIterableParameter(Type type, Unit unit) {
        var iterable = type == null ? null : type.resolveAliases();
        if (iterable == null || iterable.getDeclaration() != unit.getIterableDeclaration()
                || !iterable.getVarianceOverrides().isEmpty()) return null;
        var arguments = iterable.getTypeArgumentList();
        return arguments.size() == 2 && arguments.getLast().isNothing()
                && arguments.getFirst().getDeclaration() instanceof TypeParameter parameter ? parameter : null;
    }

    private static TypeParameter openUpstreamNonemptyElement(Type type, Unit unit) {
        var parameter = nonemptyIterableParameter(type, unit);
        return parameter != null && upstreamNonemptyVariable(parameter, unit) ? parameter : null;
    }

    private static boolean upstreamNonemptyVariable(TypeParameter parameter, Unit unit) {
        if (!(parameter.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function function)
                || !function.isToplevel() || function.getParameterLists().size() != 1
                || function.isDeclaredVoid() || parameter.isDefaulted() || parameter.isConstrained()
                || parameter.isTypeConstructor()) return false;
        var parameters = function.getFirstParameterList().getParameters();
        return parameters.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced())
                && parameters.stream().anyMatch(p -> p.getModel() instanceof Value
                        && nonemptyIterableParameter(p.getType(), unit) == parameter);
    }

    private Kind upstreamNonemptyScalar(Type variable, Type actual) {
        if (!sourceLibrary && upstreamApplication()
                && variable.resolveAliases().getDeclaration() instanceof TypeParameter parameter
                && upstreamNonemptyVariable(parameter, unit))
            return ReifiedIterableMembers.scalar(actual, unit);
        return null;
    }

    private static boolean directEmpty(Tree.Term term) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() != null
                    && read.getDeclaration().getName().equals("empty")
                    && read.getDeclaration() == read.getUnit().getLanguageModuleDeclaration("empty")
                || term instanceof Tree.Tuple tuple && tuple.getSequencedArgument() == null && tuple.getTypeModel().isEmpty();
    }

    private Expr upstreamEmptyBoundary(Expr input, Tree.Term source, Kind target) {
        if (!upstreamApplication()
                || !(UpstreamIteration.PUBLIC_ITERABLE.equals(target) || UpstreamIteration.PUBLIC_SEQUENTIAL.equals(target))
                || target.equals(input.type())) return input;
        var type = source.getTypeModel().resolveAliases();
        if (!type.isEmpty() && !type.isEmptyValue()) return input;
        // Evaluate an exact Empty producer before substituting the upstream singleton at this boundary.
        var empty = upstreamEmpty(source);
        return region(List.of(stmt("discard", null, null, input, List.of(), List.of(), source)),
                UpstreamIteration.PUBLIC_SEQUENTIAL.equals(target) ? new CastExpr(target, empty, loc(source)) : empty, source);
    }

    private Expr upstreamIterableArgument(Expr input, Tree.Term source, Kind target, Type expected) {
        if (!upstreamApplication() || !UpstreamIteration.PUBLIC_ITERABLE.equals(target)
                || !source.getTypeModel().isSubtypeOf(expected)) return input;
        if (nativeIterableReceiver(input)) return publicIterable(input, source);
        var actual = source.getTypeModel();
        if (input.type() == Kind.STRING && exactString(actual, unit))
            return publicIterable(linkedStringBox(input, source), source);
        return input;
    }

    private Expr upstreamEmpty(Node source) {
        return new RuntimeCall(UpstreamIteration.PUBLIC_ITERABLE, LanguageRuntime.EMPTY_SINGLETON, "get_", List.of(), loc(source));
    }

    private Reference upstreamIterationBase(ClassOrInterface model, Unit unit) {
        return sourceOwners.contains(model) ? checkedUpstreamIterationBase(model, unit) : null;
    }

    private Reference checkedUpstreamIterationBase(ClassOrInterface model, Unit unit) {
        if (!upstreamRuntime || !(model instanceof org.eclipse.ceylon.model.typechecker.model.Class c)
                || c.isAnonymous() || c.isAbstract() || !model.getTypeParameters().isEmpty()
                || model.getExtendedType().getDeclaration() != unit.getBasicDeclaration()
                || model.getSatisfiedTypes().size() != 1) return null;
        var indexed = unit.getIterableDeclaration().getDirectMember("indexed", null, false);
        if (model.getMembers().stream().anyMatch(member -> member.isActual() && member.getRefinedDeclaration() == indexed))
            return null;
        var applied = model.getSatisfiedTypes().getFirst().resolveAliases();
        if (upstreamIterator(applied, unit)) {
            var element = UpstreamIteration.elementBox(applied.getTypeArgumentList().getFirst(), unit);
            return new Reference(UpstreamIteration.BASE_ITERATOR, List.of(element));
        }
        if (applied.getDeclaration() != unit.getIterableDeclaration()
                || !applied.getTypeArgumentList().getLast().isExactly(unit.getNullType())) return null;
        var element = UpstreamIteration.elementBox(applied.getTypeArgumentList().getFirst(), unit);
        return element == null ? null : new Reference(UpstreamIteration.BASE_ITERABLE,
                List.of(element, new Reference(LanguageRuntime.NULL)));
    }

    private String upstreamIterationSlot(Declaration member) {
        if (!upstreamRuntime || !member.isActual() || !(member.getContainer() instanceof ClassOrInterface model)) return null;
        var base = upstreamIterationBase(model, member.getUnit());
        if (base == null) return null;
        var slot = base.binding().equals(UpstreamIteration.BASE_ITERATOR) ? "next" : "iterator";
        return UpstreamIteration.slot(member, member.getUnit(), slot) ? slot : null;
    }

    private ReifiedIterableMembers.Binding upstreamOrdinaryRefinement(Declaration method) {
        if (!upstreamApplication() || sourceLibrary || !method.isActual()
                || !(method.getContainer() instanceof ClassOrInterface model) || !upstreamIterableOwner(model)) return null;
        return reifiedIterableMembers.resolveOrdinary(method);
    }

    private boolean upstreamIterableOwner(ClassOrInterface model) {
        var base = upstreamLinkedIterationBase(model, unit);
        return base != null && base.binding().equals(UpstreamIteration.BASE_ITERABLE);
    }

    private Reference upstreamLinkedIterationBase(ClassOrInterface model, Unit unit) {
        TypeDeclaration declaration = model;
        while (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class source && sourceOwners.contains(source)) {
            var base = upstreamIterationBase(source, unit);
            if (base != null) return base;
            declaration = source.getExtendedType().getDeclaration();
        }
        return null;
    }

    private ReifiedIterableMembers.Binding checkedUpstreamRefinement(Declaration method) {
        if (reifiedIterableMembers == null || !method.isActual()
                || !(method.getContainer() instanceof ClassOrInterface model)) return null;
        var checking = method.getUnit();
        var element = UpstreamIteration.element(model.getType(), checking);
        return ReifiedIterableMembers.scalar(element, checking) != null ? reifiedIterableMembers.resolve(method) : null;
    }

    private ReifiedIterableMembers.Binding upstreamBoundRefinement(Declaration method) {
        if (method == null || !upstreamApplication()) return null;
        var binding = checkedUpstreamRefinement(method);
        return binding != null && upstreamIterableOwner((ClassOrInterface) method.getContainer()) ? binding : null;
    }

    private Expr upstreamGenericStreamResult(Declaration method, Expr value, Node site) {
        var target = UpstreamIteration.PUBLIC_ITERABLE;
        var slot = upstreamBoundRefinement(method);
        if (slot == null || !target.equals(slot.result()) || target.equals(value.type())) return value;
        if (nativeIterableReceiver(value)) return publicIterable(value, site);
        var source = required(references.get(originalIterable));
        consume(value, source, site);
        var bridge = arrayInputs.computeIfAbsent("java.lang.Object", owner -> arrayInputBridge(source, owner));
        var at = loc(site);
        return new RuntimeCall(target, CeylonJvmCompiler.MAIN_CLASS, bridge.binding(),
                List.of(value, new LocalRead(NominalDescriptor.TYPE, "$reifiedType", at)), at);
    }

    private boolean upstreamRefinementResult(Type type, Unit unit) {
        var iterable = ReifiedIterableMembers.iterable(type, unit);
        if (iterable == null || type.getDeclaration() != unit.getIterableDeclaration()
                || !(iterable.getTypeArgumentList().getFirst().getDeclaration() instanceof TypeParameter parameter)
                || !(parameter.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)) return false;
        // Stream selection needs this result before source ownership and JVM bases are registered.
        var binding = checkedUpstreamRefinement(method);
        return binding != null && binding.result().equals(UpstreamIteration.PUBLIC_ITERABLE);
    }

    private Function upstreamReifiedOverride(Tree.AnyMethod syntax, Function implementation) {
        var slot = upstreamBoundRefinement(syntax.getDeclarationModel());
        if (slot == null) return null;
        var at = loc(syntax);
        var parameters = new ArrayList<Parameter>();
        var arguments = new ArrayList<Expr>();
        parameters.add(new Parameter(NominalDescriptor.TYPE, "$reifiedType"));
        for (var carrier : slot.parameters()) {
            var parameter = new Parameter(carrier, "$argument" + arguments.size());
            parameters.add(parameter);
            arguments.add(new LocalRead(carrier, parameter.binding(), at));
        }
        if (slot.result().equals(UpstreamIteration.PUBLIC_ITERABLE))
            arguments.add(new LocalRead(NominalDescriptor.TYPE, "$reifiedType", at));
        var result = new MemberCall(slot.result(), self(syntax), implementation.binding(), arguments, at);
        return new Function(slot.name(), slot.result(), parameters,
                List.of(stmt("return", null, slot.result(), result, List.of(), List.of(), syntax)), at);
    }

    private Function upstreamOrdinaryOverride(ClassOrInterface model, Tree.AnyMethod syntax, Function implementation) {
        var method = syntax.getDeclarationModel();
        var binding = upstreamOrdinaryRefinement(method);
        if (binding == null) return upstreamSequenceOverride(model, syntax, implementation);
        var formals = method.getFirstParameterList().getParameters();
        if (!binding.result().equals(implementation.result()) || implementation.parameters().size() != formals.size())
            reject(syntax, "Upstream Iterable." + binding.name() + " refinement has an unsupported JVM signature");
        var at = loc(syntax);
        var parameters = new ArrayList<Parameter>();
        var operands = new ArrayList<Expr>();
        for (int position = 0; position < formals.size(); position++) {
            var carrier = binding.parameters().get(position);
            Kind kind = carrier.equals(ReifiedIterableMembers.CALLABLE)
                    ? UpstreamCallable.signature(parameterType(formals.get(position)), unit) : carrier;
            if (kind == null) reject(syntax, "Upstream Iterable refinement has an unsupported Callable");
            var parameter = new Parameter(kind, "$argument" + position);
            parameters.add(parameter);
            operands.add(boundary(new LocalRead(kind, parameter.binding(), at), implementation.parameters().get(position).type(), syntax));
        }
        var result = new MemberCall(binding.result(), new ThisExpr(required(references.get(model)), at),
                implementation.binding(), operands, at);
        return new Function(binding.name(), binding.result(), parameters,
                List.of(stmt("return", null, binding.result(), result, List.of(), List.of(), syntax)), at);
    }

    private Function upstreamSequenceOverride(ClassOrInterface model, Tree.AnyMethod syntax, Function implementation) {
        var method = syntax.getDeclarationModel();
        if (!upstreamApplication() || sourceLibrary || !method.isActual() || !upstreamIterableOwner(model)
                || !(method.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function root)
                || root.getContainer() != originalIterable || !sequenceMaterializer(root)
                || !upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, "sequence", "()Lceylon/language/Sequential;"))
            return null;
        var at = loc(syntax);
        var type = UpstreamIteration.PUBLIC_SEQUENTIAL;
        Expr value = new MemberCall(implementation.result(), new ThisExpr(required(references.get(model)), at),
                implementation.binding(), List.of(), at);
        if (!value.type().equals(type)) {
            var source = iterationValue(value, UpstreamIteration.PUBLIC_ITERABLE, method.getType(), method.getType(), syntax);
            if (!nativeIterableReceiver(source)) reject(syntax, "Iterable.sequence refinement requires a checked stream result");
            value = new RuntimeMemberCall(type, publicIterable(source, syntax), "sequence", List.of(), at);
        }
        return new Function("sequence", type, List.of(),
                List.of(stmt("return", null, type, value, List.of(), List.of(), syntax)), at);
    }

    private boolean upstreamIterationTransport(Kind from, Kind target) {
        if (!upstreamRuntime || !(from instanceof Reference reference)
                || !target.equals(UpstreamIteration.PUBLIC_ITERABLE) && !target.equals(UpstreamIteration.PUBLIC_CURSOR)) return false;
        if (target.equals(UpstreamIteration.PUBLIC_ITERABLE)
                && (UpstreamIteration.RANGE.equals(from) || UpstreamIteration.CHARACTER_RANGE.equals(from)
                    || UpstreamIteration.STRING_SEQUENCE.equals(from) || UpstreamIteration.PUBLIC_SEQUENTIAL.equals(from)
                    || ARRAY.equals(from) || PUBLIC_LIST.equals(from)
                    || LanguageRuntime.EMPTY.equals(reference.binding()))) return true;
        var model = referenceModels.get(reference);
        if (!(model instanceof ClassOrInterface owner)) return false;
        var base = upstreamLinkedIterationBase(owner, unit);
        return base != null && (base.binding().equals(UpstreamIteration.BASE_ITERATOR) ? target.equals(UpstreamIteration.PUBLIC_CURSOR)
                : target.equals(UpstreamIteration.PUBLIC_ITERABLE));
    }

    private boolean nativeIterableReceiver(Expr input) {
        return upstreamRuntime && (UpstreamIteration.PUBLIC_ITERABLE.equals(input.type())
                || ARRAY.equals(input.type()) || PUBLIC_LIST.equals(input.type())
                || upstreamIterationTransport(input.type(), UpstreamIteration.PUBLIC_ITERABLE));
    }

    private Expr publicIterable(Expr input, Node site) {
        return UpstreamIteration.PUBLIC_ITERABLE.equals(input.type()) ? input
                : new CastExpr(UpstreamIteration.PUBLIC_ITERABLE, input, loc(site));
    }

    private Expr upstreamIterableReceiver(Tree.Term input) {
        var source = publicIterationRead(input);
        if (nativeIterableReceiver(source)) return source;
        if (source.type() == Kind.STRING) return linkedStringBox(source, input);
        var view = iterationValue(source, UpstreamIteration.PUBLIC_ITERABLE,
                input.getTypeModel(), input.getTypeModel(), input);
        if (!UpstreamIteration.PUBLIC_ITERABLE.equals(view.type()))
            reject(input, "The public Iterable boundary requires a supported checked receiver");
        return view;
    }

    private final Set<Declaration> publicSequenceFormals = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> publicSequenceResults = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean rangeSequenceBridge;
    private String publicTupleTailCursor;

    private boolean integerSequential(Type type, Unit checking) {
        if (type == null) return false;
        var sequence = type.getSupertype(checking.getSequentialDeclaration());
        return sequence != null && sequence.getVarianceOverrides().isEmpty()
                && sequence.getTypeArgumentList().getFirst().isExactly(checking.getIntegerType());
    }

    private boolean stockIntegerSequenceReceiver(Tree.Term term) {
        if (!upstreamApplication() || sourceLibrary) return false;
        var type = term.getTypeModel();
        if (UpstreamIteration.integerRange(type, term.getUnit()) || UpstreamIteration.integerRangeOrEmpty(type, term.getUnit())
                || linkedSequenceOrigin(ungroup(term))) return true;
        var value = parameterRead(term);
        return value != null && (publicSequenceFormals.contains(value)
                || UpstreamIteration.PUBLIC_SEQUENTIAL.equals(bindingKinds.get(value)));
    }

    private Expr stockIntegerSequenceRead(Tree.QualifiedMemberExpression member) {
        if (!ReifiedIterableMembers.direct(member) || !stockIntegerSequenceReceiver(member.getPrimary())
                || !(member.getDeclaration() instanceof Value value)) return null;
        var name = SourceLibrarySymbols.getter(value.getName());
        var at = loc(member);
        switch (value.getName()) {
            case "size", "empty" -> {
                var result = value.getName().equals("size") ? Kind.INTEGER : Kind.BOOLEAN;
                var signature = result == Kind.INTEGER ? "()J" : "()Z";
                if (!upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, name, signature)) return null;
                return new RuntimeMemberCall(result, expr(member.getPrimary()), name, List.of(), at);
            }
            case "first", "last", "lastIndex" -> {
                var result = scalar(member.getTypeModel(), member);
                var raw = new RuntimeMemberCall(Kind.ERASED, expr(member.getPrimary()), name, List.of(), at);
                return linkedBoxedRead(raw, result, member);
            }
            case "reversed", "rest", "exceptLast" -> {
                if (!integerSequential(member.getTypeModel(), unit)
                        || !upstreamScalarMembers.contains(LanguageRuntime.SEQUENTIAL, name, "()Lceylon/language/Sequential;"))
                    return null;
                return new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, expr(member.getPrimary()), name, List.of(), at);
            }
            default -> { return null; }
        }
    }

    private boolean stockIntegerSequenceMethod(Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!ReifiedIterableMembers.direct(member) || !stockIntegerSequenceReceiver(member.getPrimary())) return false;
        return switch (method.getName()) {
            case "sort" -> orderingContract(method) != null;
            case "span", "spanFrom", "spanTo", "measure" -> integerBounds(method, member.getPrimary().getTypeModel());
            case "sequence" -> method.getFirstParameterList().getParameters().isEmpty();
            case "get", "getFromFirst", "getFromLast", "defines" ->
                method.getFirstParameterList().getParameters().size() == 1
                    && method.getFirstParameterList().getParameters().getFirst().getType().isExactly(member.getUnit().getIntegerType());
            default -> false;
        };
    }

    private Expr stockIntegerSequenceCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        var source = expr(member.getPrimary());
        var at = loc(call);
        if (method.getName().equals("sort"))
            return new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, source, "sort",
                    List.of(orderingCallback(call, member, method)), at);
        var formals = method.getFirstParameterList().getParameters();
        var supplied = CheckedArguments.written(call, formals);
        if (supplied == null || supplied.size() != formals.size()) reject(call, "Sequence operation requires checked arguments");
        var prelude = new ArrayList<Statement>();
        if (call.getNamedArgumentList() != null) source = snapshotArgument(source, prelude);
        var operands = new Expr[formals.size()];
        for (var entry : supplied.entrySet()) {
            var input = entry.getValue();
            var position = formals.indexOf(entry.getKey());
            var value = expr(input);
            consume(value, Kind.INTEGER, input);
            if (call.getNamedArgumentList() != null) value = snapshotArgument(value, prelude);
            operands[position] = switch (method.getName()) {
                case "getFromFirst", "getFromLast" -> value;
                case "measure" -> position == 1 ? value : upstreamObjectValue(value, input);
                default -> upstreamObjectValue(value, input);
            };
        }
        var result = switch (method.getName()) {
            case "get", "getFromFirst", "getFromLast" -> linkedBoxedRead(
                    new RuntimeMemberCall(Kind.ERASED, source, method.getName(), List.of(operands), at),
                    scalar(call.getTypeModel(), call), call);
            case "defines" -> new RuntimeMemberCall(Kind.BOOLEAN, source, "defines", List.of(operands), at);
            default -> new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, source, method.getName(), List.of(operands), at);
        };
        return prelude.isEmpty() ? result : region(prelude, result, call);
    }

    private String checkedPublicRangeRead(Tree.Term term) {
        if (!upstreamRuntime || sourceLibrary || !(term instanceof Tree.QualifiedMemberExpression read)
                || !ReifiedIterableMembers.direct(read) || !(read.getDeclaration() instanceof Value value)
                || !UpstreamIteration.integerRange(read.getPrimary().getTypeModel(), read.getUnit())
                || !integerSequential(read.getTypeModel(), read.getUnit())
                || read.getTypeModel().getSupertype(read.getUnit().getSequenceDeclaration()) == null) return null;
        var accessor = SourceLibrarySymbols.getter(value.getName());
        return upstreamScalarMembers.contains(UpstreamIteration.RANGE_OWNER, accessor, "()Lceylon/language/Sequence;")
                ? accessor : null;
    }

    private boolean linkedSequenceOrigin(Tree.Term term) {
        return term instanceof Tree.IndexExpression index && upstreamSliceBounds(index) != null
                || checkedPublicRangeRead(term) != null
                || term instanceof Tree.InvocationExpression direct
                    && direct.getPrimary() instanceof Tree.BaseMemberExpression member
                    && publicSequenceResults.contains(member.getDeclaration())
                || term instanceof Tree.InvocationExpression call
                    && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                    && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && integerSequential(term.getTypeModel(), term.getUnit())
                    && stockIntegerSequenceMethod(member, method);
    }

    private void selectPublicSequenceCarriers(List<CheckedUnit> units) {
        if (!upstreamRuntime || sourceLibrary) return;
        var origins = new CheckedValueOrigins(units);
        var calls = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Function,List<Tree.InvocationExpression>>();
        var expressionBodies = new IdentityHashMap<Declaration, Tree.Term>();
        var direct = Collections.newSetFromMap(new IdentityHashMap<Tree.BaseMemberExpression,Boolean>());
        var references = new ArrayList<Tree.BaseMemberExpression>();
        for (var unit : units) visitDemand(unit, new Visitor() {
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.MethodDeclaration declaration) {
                if (declaration.getDeclarationModel().isToplevel() && declaration.getSpecifierExpression() != null)
                    expressionBodies.put(declaration.getDeclarationModel(), declaration.getSpecifierExpression().getExpression());
                super.visit(declaration);
            }
            @Override public void visit(Tree.InvocationExpression invocation) {
                if (invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                        && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                        && stockIntegerSequenceMethod(member, method) && integerSequential(invocation.getTypeModel(), unit.compilationUnit().getUnit()))
                    rangeSequenceBridge = true;
                if (invocation.getPrimary() instanceof Tree.BaseMemberExpression use
                        && use.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                        && method.isToplevel()) {
                    direct.add(use);
                    calls.computeIfAbsent(method, unused -> new ArrayList<>()).add(invocation);
                }
                super.visit(invocation);
            }
            @Override public void visit(Tree.IndexExpression index) {
                if (upstreamSliceBounds(index) != null) rangeSequenceBridge = true;
                super.visit(index);
            }
            @Override public void visit(Tree.BaseMemberExpression use) {
                references.add(use);
                super.visit(use);
            }
        });
        var retained = references.stream().filter(use -> !direct.contains(use))
                .map(Tree.BaseMemberExpression::getDeclaration).collect(java.util.stream.Collectors.toSet());
        for (var entry : calls.entrySet()) {
            var method = entry.getKey();
            if (retained.contains(method) || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1)
                continue;
            var parameters = method.getFirstParameterList().getParameters();
            if (parameters.stream().anyMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced())) continue;
            var inputs = parameters.stream().filter(parameter -> integerSequential(parameter.getType(), method.getUnit())
                    && !UpstreamIteration.integerRange(parameter.getType(), method.getUnit())
                    && !UpstreamIteration.integerRangeOrEmpty(parameter.getType(), method.getUnit())).toList();
            if (entry.getValue().stream().anyMatch(call -> {
                var arguments = CheckedArguments.written(call, parameters);
                return arguments == null || inputs.stream().anyMatch(parameter -> !arguments.containsKey(parameter)
                        || origins.unproven(arguments.get(parameter), this::linkedSequenceOrigin) != null);
            })) continue;
            for (var parameter : inputs) publicSequenceFormals.add(parameter.getModel());
            if (integerSequential(method.getType(), method.getUnit())
                    && (expressionBodies.containsKey(method) && linkedSequenceOrigin(ungroup(expressionBodies.get(method)))
                        || entry.getValue().stream().allMatch(call -> origins.unproven(call, this::linkedSequenceOrigin) == null)))
                publicSequenceResults.add(method);
        }
    }

    private Tree.ElementRange upstreamSliceBounds(Tree.IndexExpression index) {
        if (!upstreamRuntime || sourceLibrary || index.getAssigned()
                || !(index.getElementOrRange() instanceof Tree.ElementRange bounds)
                || !(UpstreamIteration.integerRange(index.getPrimary().getTypeModel(), index.getUnit())
                    || linkedSequenceOrigin(ungroup(index.getPrimary())))
                || !integerSequential(index.getTypeModel(), index.getUnit())) return null;
        var method = checkedSlice(index, bounds);
        if (method == null) return null;
        var parameters = switch (method.getName()) {
            case "span" -> "Lceylon/language/Integer;Lceylon/language/Integer;";
            case "measure" -> "Lceylon/language/Integer;J";
            default -> "Lceylon/language/Integer;";
        };
        return upstreamScalarMembers.contains(LanguageRuntime.LIST, method.getName(),
                "(" + parameters + ")Lceylon/language/List;") ? bounds : null;
    }

    private boolean linkedIndexed(Tree.IndexExpression index) {
        if (!upstreamRuntime)
            return false;
        if (index.getAssigned()
                || !(index.getElementOrRange() instanceof Tree.Element key)) return false;
        var unit = index.getUnit();
        return unit.getIntegerType().isExactly(key.getExpression().getTypeModel())
                && UpstreamIteration.integerRange(index.getPrimary().getTypeModel(), unit);
    }

    private boolean stringSequenceType(Type type, Unit checking) {
        return type != null && UpstreamIteration.stringSequence(specializedType(type).resolveAliases(), checking);
    }

    private boolean publicStringSequence(Type type, Unit checking) {
        return upstreamApplication() && !sourceLibrary && stringSequenceType(type, checking);
    }

    private boolean publicStringSequenceIndex(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element key
                && key.getExpression().getTypeModel().isExactly(index.getUnit().getIntegerType())
                && stringSequenceType(index.getPrimary().getTypeModel(), index.getUnit());
    }

    private Tree.Term sequenceLiteral(Tree.Term source) {
        var term = ungroup(source);
        var checking = term.getUnit();
        return (term instanceof Tree.Tuple || directEmpty(term))
                && specializedType(term.getTypeModel()).isSubtypeOf(checking.getSequentialType(checking.getStringType()))
                ? term : null;
    }

    private Expr lowerValue(Tree.Term source, Kind expected) {
        if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(expected) && directEmpty(ungroup(source)))
            return new CastExpr(expected, upstreamEmpty(source), loc(source));
        var term = UpstreamIteration.STRING_SEQUENCE.equals(expected) ? sequenceLiteral(source) : null;
        if (term == null) return expr(source);
        var at = loc(term);
        Expr value;
        if (directEmpty(term)) {
            if (!upstreamScalarMembers.containsStatic(LanguageRuntime.EMPTY_SINGLETON, "get_", "()Lceylon/language/empty_;"))
                reject(term, "Public empty sequence requires the verified runtime singleton");
            value = new RuntimeCall(Kind.ERASED, LanguageRuntime.EMPTY_SINGLETON, "get_", List.of(), at);
        } else {
            var tuple = (Tree.Tuple) term;
            if (!upstreamScalarMembers.containsStatic(LanguageRuntime.TUPLE, "instance",
                    "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;[Ljava/lang/Object;)Lceylon/language/Tuple;")
                    || !upstreamScalarMembers.containsStatic(LanguageRuntime.STRING, "instance", "(Ljava/lang/String;)Lceylon/language/String;"))
                reject(tuple, "Public sequence construction requires the verified tuple and element factories");
            var elements = new ArrayList<Expr>();
            for (var argument : tuple.getSequencedArgument().getPositionalArguments()) {
                if (!(argument instanceof Tree.ListedArgument listed) || !exactString(listed.getExpression().getTypeModel(), unit))
                    reject(argument, "Public String sequence literals require listed String elements");
                var input = ((Tree.ListedArgument) argument).getExpression();
                elements.add(linkedStringBox(expr(input), input));
            }
            value = new RuntimeCall(Kind.ERASED, LanguageRuntime.TUPLE, "instance",
                    List.of(new NominalDescriptor(LanguageRuntime.STRING, at), new ObjectArray(elements, at)), at);
        }
        // The JVM factories expose erased type arguments. The checked literal fixes Element to String.
        return new CastExpr(expected, new CastExpr(Kind.ERASED, value, at), at);
    }

    private boolean processArguments(Tree.Term term) {
        return upstreamRuntime && !sourceLibrary && term instanceof Tree.QualifiedMemberExpression member
                && member.getMemberOperator() instanceof Tree.MemberOp
                && !member.getStaticMethodReference()
                && member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                && receiver.getDeclaration() instanceof Value process
                && process == member.getUnit().getLanguageModuleDeclaration("process")
                && member.getDeclaration() == process.getType().getDeclaration().getDirectMember("arguments", null, false);
    }

    private Expr fixedOptionalBoundary(Expr value, Kind target, Node site) {
        if (target instanceof OptionalValue expected && expected.present() == Kind.INTEGER
                && value.type() instanceof OptionalValue actual && actual.present() == Kind.INTEGER
                && actual.runtimeBox() != expected.runtimeBox()) {
            var at = loc(site);
            var prelude = new ArrayList<Statement>();
            var saved = snapshotArgument(value, prelude);
            var present = new NumericCastExpr(target, new NumericCastExpr(Kind.INTEGER, saved, at), at);
            var absent = new CastExpr(target, new NullLiteral(at), at);
            return region(prelude, new SelectExpr(target, new PresentExpr(saved, at), present, absent, at), site);
        }
        return value;
    }

    private Expr expr(Tree.Term t) {
        if (t instanceof Tree.QualifiedMemberExpression member) checkAppliedClassMember(member);
        if (upstreamRuntime && upstreamEmptyInputs.contains(t)) return upstreamEmpty(t);
        if (processArguments(t) && upstreamApplication()) {
            readsProcessArguments = true;
            var owner = new Reference("ceylon.language.process_");
            var at = loc(t);
            var singleton = new RuntimeCall(owner, owner.binding(), "get_", List.of(), at);
            return new RuntimeMemberCall(UpstreamIteration.STRING_SEQUENCE, singleton, "getArguments", List.of(), at);
        }
        if (!sourceLibrary && upstreamApplication() && t instanceof Tree.IndexExpression index) {
            var key = upstreamIndexKey(index);
            if (key != null) return upstreamMapLookup(index.getPrimary(), key, index.getTypeModel(), index, "get");
            if (publicStringSequenceIndex(index)) {
                var receiver = expr(index.getPrimary());
                if (UpstreamIteration.STRING_SEQUENCE.equals(receiver.type()))
                    return publicStringIndex(index, receiver);
                return sequenceIndex(index, receiver);
            }
        }
        if (!sourceLibrary && upstreamApplication() && t instanceof Tree.QualifiedMemberExpression member
                && ReifiedIterableMembers.direct(member)) {
            var input = member.getPrimary();
            if (member.getDeclaration() != null && receiverElementResult(member.getDeclaration().getRefinedDeclaration())
                    && pairStreamType(member.getTypeModel(), unit)) {
                var projection = reifiedIterableMembers.iterableRead(member.getDeclaration());
                if (projection != null) {
                    var receiver = publicIterationRead(input);
                    if (nativeIterableReceiver(receiver))
                        return new RuntimeMemberCall(projection.result(), publicIterable(receiver, input),
                                projection.name(), List.of(), loc(t));
                }
            }
            var binding = reifiedIterableMembers.resolveRead(member.getDeclaration());
            var iterable = binding == null ? null : ReifiedIterableMembers.iterable(input.getTypeModel(), unit);
            if (iterable != null) {
                var checkedResult = member.getTypeModel();
                var element = iterable.getTypeArgumentList().getFirst();
                var result = binding.result();
                if (result == Kind.ERASED && iterable.getTypeArgumentList().getLast().isNothing()
                        && checkedResult.isExactly(element)) {
                    result = ReifiedIterableMembers.scalar(element, unit);
                    if (result == null && openUpstreamNonemptyElement(input.getTypeModel(), unit) != null)
                        result = scalar(element, t);
                } else if (result == Kind.ERASED) result = optionalInteger(checkedResult, unit) ? optionalPrimitive(Kind.INTEGER) : null;
                if (result != null) {
                    var receiver = publicIterationRead(input);
                    if (nativeIterableReceiver(receiver)) {
                        var raw = new RuntimeMemberCall(binding.result(), publicIterable(receiver, input),
                                binding.name(), List.of(), loc(t));
                        return binding.result() == Kind.ERASED ? linkedBoxedRead(raw, result, t) : raw;
                    }
                }
            }
        }
        if (t instanceof Tree.IndexExpression index && sourceLibrary
                && publishedProtocols.index(index) instanceof PublishedProtocols.Slot lookup) {
            var receiver = expr(index.getPrimary());
            var key = ((Tree.Element) index.getElementOrRange()).getExpression();
            var argument = publicProtocolArgument(expr(key), lookup.arguments().getFirst(), key);
            return publishedProtocolResult(lookup, publishedProtocolInvocation(lookup, receiver, List.of(argument), index),
                    index.getTypeModel(), index);
        }
        var publicRangeAccessor = checkedPublicRangeRead(t);
        if (publicRangeAccessor != null) {
            var member = (Tree.QualifiedMemberExpression) t;
            var receiver = expr(member.getPrimary());
            consume(receiver, UpstreamIteration.RANGE, member.getPrimary());
            return new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, receiver, publicRangeAccessor, List.of(), loc(t));
        }
        if (t instanceof Tree.IndexExpression index && upstreamSliceBounds(index) instanceof Tree.ElementRange bounds) {
            var receiver = expr(index.getPrimary());
            if (!UpstreamIteration.RANGE.equals(receiver.type()) && !UpstreamIteration.PUBLIC_SEQUENTIAL.equals(receiver.type()))
                reject(index, "Slicing requires a Sequential, Sequence or Empty receiver");
            var operands = new ArrayList<Expr>();
            for (var bound : new Tree.Expression[] {bounds.getLowerBound(), bounds.getLength(), bounds.getUpperBound()}) {
                if (bound == null) continue;
                var position = expr(bound);
                consume(position, Kind.INTEGER, bound);
                operands.add(bound == bounds.getLength() ? position : upstreamObjectValue(position, bound));
            }
            var at = loc(index);
            var view = new CastExpr(PUBLIC_LIST, receiver, at);
            var slice = new RuntimeMemberCall(PUBLIC_LIST, view, checkedSlice(index, bounds).getName(), operands, at);
            return new CastExpr(UpstreamIteration.PUBLIC_SEQUENTIAL, slice, at);
        }
        if (t instanceof Tree.IndexExpression index && linkedIndexed(index)) {
            var receiver = expr(index.getPrimary());
            if (upstreamRuntime && !receiver.type().equals(UpstreamIteration.RANGE))
                return sequenceIndex(index, receiver);
            var key = ((Tree.Element) index.getElementOrRange()).getExpression();
            return linkedIndexedRead(receiver, expr(key), index.getTypeModel(), index);
        }
        if (assertionReads != null) {
            var saved = assertionReads.get(t);
            if (saved != null) return saved;
        }
        required(t);
        if (t instanceof Tree.Expression e) return expr(e.getTerm());
        if (upstreamRuntime && t instanceof Tree.RangeOp range) {
            var element = upstreamIterationElement(range.getTypeModel(), unit);
            if (element == null || !(element.isExactly(unit.getIntegerType()) || element.isExactly(unit.getCharacterType())))
                reject(range, "Upstream range construction requires checked Integer or Character endpoints");
            var kind = scalar(element, range);
            var owner = kind == Kind.INTEGER ? LanguageRuntime.INTEGER : LanguageRuntime.CHARACTER;
            var start = expr(range.getLeftTerm());
            var end = expr(range.getRightTerm());
            consume(start, kind, range.getLeftTerm());
            consume(end, kind, range.getRightTerm());
            var at = loc(range);
            var carrier = kind == Kind.INTEGER ? UpstreamIteration.RANGE : UpstreamIteration.CHARACTER_RANGE;
            return new RuntimeCall(carrier, "ceylon.language.span_", "span", List.of(
                    new NominalDescriptor(owner, at),
                    new RuntimeCall(new Reference(owner), owner, "instance", List.of(start), at),
                    new RuntimeCall(new Reference(owner), owner, "instance", List.of(end), at)), at);
        }
        if (t instanceof Tree.Outer outer && streamSliceOuter.containsKey(outer))
            return sliceField(streamSliceOuter.get(outer), outer);
        if (t instanceof Tree.Outer outer)
            return enclosingInstance(outer.getTypeModel().getDeclaration(), outer);
        if (t instanceof Tree.QualifiedMemberExpression member && member.getPrimary() instanceof Tree.Super
                && owner instanceof ClassOrInterface model && sequenceTransportOwners.contains(model)
                && sequenceSuperDefaults.contains(member.getDeclaration())
                && member.getDeclaration() instanceof Value value) {
            return new MemberCall(scalar(specializedType(value.getType()), member), self(member),
                    sequenceSuperBinding(value), List.of(), loc(member));
        }
        if (t instanceof Tree.ObjectExpression object)
            return constructLocalObject(object, object.getAnonymousClass(), object.getClassBody());
        if (t instanceof Tree.EntryOp entry)
            return constructEntry(entry, List.of(entry.getLeftTerm(), entry.getRightTerm()));
        if (t instanceof Tree.QualifiedMemberExpression member && (hasEntryOwner(member.getPrimary().getTypeModel())))
            return entryRead(member);
        if (t instanceof Tree.LetExpression let) return let(let);
        if (t instanceof Tree.OfOp of) {
            if (owner instanceof ClassOrInterface declaration && selectedSequenceBody()
                    && ungroup(of.getTerm()) instanceof Tree.This
                    && declaration.getCaseTypes() != null
                    && of.getTypeModel().isExactly(ModelUtil.union(declaration.getCaseTypes(), unit)))
                return self(of);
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
            if (sequenceShape(test.getTerm().getTypeModel()) == null) reject(test,"Nonempty requires an exact sequence");
            var value = expr(test.getTerm());
            if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(value.type()))
                return new CaseTest(value, PUBLIC_SEQUENCE, false, loc(test));
            rejectPrivateIterableDispatch(value, test.getTerm(), test);
            return new CaseTest(value,NONEMPTY_SEQUENCE,false,loc(test));
        }
        if (t instanceof Tree.Tuple tuple) {
            if (hasTupleOwner(tuple.getTypeModel(), unit)) return tupleValue(tuple);
            if (sequences == null || tuple.getTypeModel().getDeclaration() != sequences.empty().declaration())
                reject(tuple,"Fixed Tuple values require exact local storage or a direct positional read");
            return emptySequence(tuple);
        }
        if (t instanceof Tree.IndexExpression index) {
            if (hasTupleOwner(index.getPrimary().getTypeModel(), unit)) return tupleIndex(index);
            if (index.getElementOrRange() instanceof Tree.ElementRange range)
                return sliceIndex(index, range);
            return sequenceIndex(index);
        }
        if (t instanceof Tree.WithinOp within) return within(within);
        if (t instanceof Tree.SequenceEnumeration sequence) return enumeration(sequence);
        if (t instanceof Tree.FunctionArgument f) return lambda(f);
        if (t instanceof Tree.IfExpression i) return conditional(i);
        if (t instanceof Tree.SwitchExpression choice) return switchExpression(choice);
        if (t instanceof Tree.DefaultOp d) return defaulting(d);
        if (t instanceof Tree.ThenOp then) {
            var test = expr(then.getLeftTerm());
            var yes = expr(then.getRightTerm());
            var result = scalar(then.getTypeModel(), then);
            if (result instanceof OptionalValue optional && optional.present().equals(yes.type())) {
                consume(test, Kind.BOOLEAN, then);
                return new SelectExpr(result, test, boundary(yes, result, then),
                        boundary(new NullLiteral(loc(then)), result, then), loc(then));
            }
            if (yes.type() != Kind.STRING) reject(then, "Standalone then requires physically non-null String RHS");
            return select(test, yes, new NullLiteral(loc(then)), then, then.getTypeModel());
        }
        if (t instanceof Tree.InvocationExpression call) return call(call, false);
        if (t instanceof Tree.RangeOp range) {
            if (storedSpan == null || !storedSpan.integerRange(specializedType(range.getTypeModel())))
                reject(t, "Stored range values require an admitted checked range application");
            var applied = specializedType(range.getTypeModel());
            return appliedRangeOperator(range, storedSpan.factory().getDeclarationModel(), applied, applied);
        }
        if (t instanceof Tree.SegmentOp measure) {
            var result = specializedType(measure.getTypeModel());
            if (upstreamApplication() && UpstreamIteration.integerRangeOrEmpty(result, unit)) {
                var start = expr(measure.getLeftTerm());
                var length = expr(measure.getRightTerm());
                consume(start, Kind.INTEGER, measure.getLeftTerm());
                consume(length, Kind.INTEGER, measure.getRightTerm());
                var at = loc(measure);
                var descriptor = new RuntimeField(NominalDescriptor.TYPE, LanguageRuntime.INTEGER, "$TypeDescriptor$", at);
                var invocation = new RuntimeCall(Kind.ERASED, "ceylon.language.measure_", "measure",
                        List.of(descriptor, upstreamObjectValue(start, measure), length), at);
                return new CastExpr(UpstreamIteration.PUBLIC_SEQUENTIAL, invocation, at);
            }
            if (storedSpan == null || !storedSpan.integerRangeOrEmpty(result))
                reject(t, "Stored measure values require supported JVM range and Empty transport");
            var range = result.getCaseTypes().stream().filter(storedSpan::integerRange).findFirst().orElseThrow();
            return appliedRangeOperator(measure, storedSpan.measure().factory().getDeclarationModel(), range, result);
        }
        if (array != null && t instanceof Tree.QualifiedMemberExpression member
                && member.getPrimary().getTypeModel() != null
                && member.getPrimary().getTypeModel().resolveAliases().getDeclaration() == array.declaration()) {
            if (checkedArrayElementRead(member.getDeclaration())) {
                var raw = new RuntimeMemberCall(Kind.ERASED, expr(member.getPrimary()),
                        SourceLibrarySymbols.getter(member.getDeclaration().getName()), List.of(), loc(member));
                return sequenceValueBoundary(raw, scalar(member.getTypeModel(), member), member);
            }
            boolean empty = member.getDeclaration() == array.empty().getDeclarationModel();
            if (empty || member.getDeclaration() == array.size().getDeclarationModel())
                return new RuntimeMemberCall(empty ? Kind.BOOLEAN : Kind.INTEGER, receiver(member),
                        empty ? "getEmpty" : "getSize", List.of(), loc(member));
            reject(member, "Array supports empty, size and iterator()");
        }
        if (t instanceof Tree.QualifiedMemberExpression read) {
            if (!sourceLibrary && ReifiedIterableMembers.direct(read)
                    && privateIndexedRead(read.getDeclaration()) && members.contains(read.getDeclaration())) {
                var input = read.getPrimary();
                var checked = input.getTypeModel();
                var source = iterationValue(publicIterationRead(input), required(references.get(originalIterable)),
                        checked, checked, input);
                return property(read.getDeclaration(), source, read, read.getTypeModel());
            }
            var linkedReference = upstreamReifiedReference(read);
            if (linkedReference != null) return linkedReference;
            var stock = stockIntegerSequenceRead(read);
            if (stock != null) return stock;
            if (read.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && method.getName().equals("sort") && stockIntegerSequenceMethod(read, method)) {
                var target = unit.getCallableArgumentTypes(read.getTypeModel()).getFirst();
                var signature = signature(new Logical(UpstreamIteration.PUBLIC_SEQUENTIAL, List.of()),
                        List.of(closed(target, read)), read);
                return finiteClosure(signature, expr(read.getPrimary()),
                        (captured, inputs) -> new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL,
                                captured, "sort", List.of(arrayCallback((Callable) inputs.getFirst().type(),
                                inputs.getFirst(), read)), loc(read)), read);
            }
            if (!libraryUnits.contains(current) && read.getDeclaration() != null
                    && (sequenceCompositionSlots.contains(read.getDeclaration().getRefinedDeclaration())
                        || sequenceAggregateSlots.contains(read.getDeclaration().getRefinedDeclaration())))
                reject(read, "Sequence aggregate references require direct checked invocation");
            if (sequencePairFirst(read)) {
                var raw = tupleIndexedRead(expr(read.getPrimary()), new IntegerLiteral(0, loc(read)), read);
                return boundary(raw, SEQUENTIAL, read);
            }
            if (sequenceViewAccesses.containsKey(read) && !checkedSequenceViews.contains(read)
                    && resolvedSequenceViews.containsKey(read.getDeclaration().getRefinedDeclaration())
                    && (storedSpan == null || !checkedRange(storedSpan, specializedType(read.getPrimary().getTypeModel()))
                        && !closedStoredRange(read.getPrimary().getTypeModel())))
                reject(read, "Sequence view requires its checked executable receiver");
            if (read.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && checkedSequenceSlice(read, method)) {
                var signature = scalar(read.getTypeModel(), read);
                if (!(signature instanceof Callable)) reject(read, "Sequence slice reference requires a fixed callable");
                return finiteClosure((Callable) signature, expr(read.getPrimary()),
                        (captured, inputs) -> arraySequenceSlice(method, captured, inputs, read), read);
            }
            if (ReifiedIterableMembers.direct(read)
                    && read.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && checkedSequenceOrdering(read, method)) {
                var original = scalar(read.getTypeModel(), read);
                if (!(original instanceof Callable)) reject(read, "Sequence ordering reference requires a fixed callable");
                var signature = (Callable) original;
                return finiteClosure(signature, expr(read.getPrimary()),
                        (captured, inputs) -> checkedSequenceCallbackInvocation(read, method, captured, inputs.getFirst(), read), read);
            }
            if (linkedRuntimeProperties.get(read.getDeclaration()) instanceof LinkedObjectProperty slot
                    && read.getMemberOperator() instanceof Tree.MemberOp) {
                var receiver = expr(read.getPrimary());
                if (!slot.receiver().equals(receiver.type())) reject(read, "Native object read requires its checked JVM receiver");
                return adapt(new RuntimeMemberCall(slot.result(), receiver, slot.getter(), List.of(), loc(read)), read.getTypeModel(), read);
            }
            var property = detachedNativeProperty(read);
            if (property != null) return property;
        }
        if (t instanceof Tree.StaticMemberOrTypeExpression member
                && platformMember(member) instanceof org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member target
                && (target.field() || target.property()))
            return platformAccess(member, target, List.of(), t.getTypeModel());
        if (linkedCharacter != null && t instanceof Tree.QualifiedMemberExpression member) {
            var binding = member.getDeclaration() instanceof Value ? linkedCharacter.resolve(member) : null;
            if (binding != null) return characterNativeCall(member, binding, List.of(), member);
            if (linkedCharacter.application(member.getPrimary().getTypeModel()) && member.getDeclaration() instanceof Value
                    && linkedCharacter.protocols.containsKey(member.getDeclaration().getContainer()))
                return characterProtocolCall(member, List.of(), member);
        }
        if (!sourceLibrary) {
            var callable = checkedCallableReference(t);
            if (callable != null) return callable;
        }
        if(t instanceof Tree.QualifiedMemberExpression m && nativeType(m.getPrimary().getTypeModel())) return nativeProperty(m);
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
            var declaration = (Value) m.getDeclaration();
            if (m.getPrimary() instanceof Tree.Outer && memberInstance(declaration) == declaration.getContainer()) {
                var enclosing = enclosingInstance((Declaration) declaration.getContainer(), m);
                var field = new FieldRead(physicalMemberResult(enclosing, declaration, m), storage.get(declaration), enclosing, loc(m));
                return adapt(field, m.getTypeModel(), m);
            }
            if (!(m.getPrimary() instanceof Tree.This) || declaration.getContainer() != owner)
                reject(m, "Private storage requires owning this");
            self(t);
            return new FieldRead(required(bindingKinds.get(declaration)), storage.get(declaration), loc(t));
        }
        if (t instanceof Tree.QualifiedMemberExpression m
                && (members.contains(m.getDeclaration()) || (objectString != null && m.getDeclaration() == objectString))) {
            return property(m.getDeclaration(), receiver(m), t, t.getTypeModel());
        }
        if (t instanceof Tree.BaseMemberExpression m) {
            var d = required(m.getDeclaration());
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
            var singleton = singletons.get(d);
            if (singleton != null) {
                var ref = required(references.get(singleton.getAnonymousClass()));
                return new SingletonRead(ref, loc(t));
            }
            if (publishedProtocols != null && publishedProtocols.singleton(d) instanceof Reference published)
                return new RuntimeCall(published, published.binding(), "get_", List.of(), loc(t));
            var localObject = localObjectNames.get(d);
            if (localObjectFrame(localObject) != null)
                return owner == localObject ? self(t) : enclosingInstance(localObject, t);
            if (storage.containsKey(d) && !d.isShared() && d.getContainer() instanceof ClassOrInterface)
                return new FieldRead(required(bindingKinds.get(d)), storage.get(d), memberSelf(d, t), loc(t));
            if (functions.contains(d) && d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) return reference(f, null, t);
            if (nonReturningGetters.contains(d))
                reject(t, "Nothing getter requires use as a return, argument or Boolean conditional arm");
            if (topLevelValues.contains(d))
                return new DirectCall(scalar(((Value)d).getType(), t), bind(d), List.of(), loc(t));
            if (members.contains(d) || (objectString != null && d == objectString))
                return property(d, memberSelf(d, t), t, t.getTypeModel());
            if (linkedRuntimeObjects.get(d) instanceof Reference linkedSingleton)
                return new RuntimeCall(linkedSingleton, linkedSingleton.binding(), "get_", List.of(), loc(t));
            if (languageRuntime != null && d instanceof Value && RuntimeTopLevels.header(d)) {
                var slot = languageRuntime.topLevels.resolve(d);
                if (slot != null) return new RuntimeCall(slot.result(), slot.owner(), slot.member(), List.of(), loc(t));
            }
            if (nativeNumbers != null && nativeDeclaration(d, nativeNumbers.infinity())) {
                return new FloatLiteral(Double.POSITIVE_INFINITY, loc(t));
            }
            if (language(d, "null")) return new NullLiteral(loc(t));
            var kind = bindingKinds.get(d);
            if (kind == FIXED_TUPLE) return tupleValue(t);
            if (kind != null && bindings.containsKey(d)) {
                var read = localRead(d, t);
                var type = specializedType(m.getTypeModel());
                if (read.type() == Kind.ERASED && currentClass != null && m.getTypeModel().involvesTypeParameters()
                        && nativeType(type))
                    return boundary(read, nativeKind(type), m);
                return read;
            }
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
                    if ((upstreamApplication()) && part.type() == Kind.CHARACTER)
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
            var equality = new RuntimeMemberCall(Kind.BOOLEAN, expr(b.getLeftTerm()), "equals",
                    List.of(boundary(expr(b.getRightTerm()), Kind.ERASED, b)), loc(b));
            return new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, equality, loc(b));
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
            if ((op == BinaryOperator.EQUAL || op == BinaryOperator.NOT_EQUAL)
                    && publishedIterationOwners.contains(owner)
                    && b.getLeftTerm().getTypeModel().isSubtypeOf(unit.getObjectType())
                    && b.getRightTerm().getTypeModel().isSubtypeOf(unit.getObjectType())
                    && (left.type() == Kind.ERASED || left.type().equals(OBJECT))
                    && (right.type() == Kind.ERASED || right.type().equals(OBJECT))) {
                var equality = new RuntimeMemberCall(Kind.BOOLEAN, left, "equals", List.of(right), loc(t));
                return op == BinaryOperator.EQUAL ? equality : new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, equality, loc(t));
            }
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
        boolean character = false;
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
        if (bindings.isEmpty() || !hasEntryOwner(type) || !ENTRY_VALUE.equals(saved.type()))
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
        var type = specializedType(rhs.getTypeModel());
        if (!hasTupleOwner(type, unit)) reject(rhs, "Tuple let requires a checked fixed pair");
        var shape = tupleShape(rhs);
        if (shape.terminal() != null || shape.positions().size() != 2)
            reject(rhs, "Tuple let requires a checked fixed pair");
        var value = expr(rhs);
        var carrier = value.type().equals(PUBLIC_LIST) ? PUBLIC_LIST : FIXED_TUPLE;
        consume(value, carrier, rhs);
        var temporary = "$s" + nextSnapshot++;
        var statements = new ArrayList<Statement>(3);
        statements.add(stmt("local", temporary, carrier, value, List.of(), List.of(), rhs));
        var saved = new LocalRead(carrier, temporary, loc(let));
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
            var key = new IntegerLiteral(index, loc(variable));
            var read = saved.type().equals(PUBLIC_LIST)
                    ? linkedIndexedRead(saved, key, position, variable)
                    : sequenceValueBoundary(tupleIndexedRead(saved, key, variable), kind, variable);
            bindingKinds.put(declaration, kind);
            statements.add(stmt("local", bind(declaration), kind, read,
                    List.of(), List.of(), variable));
        }
    }
    private Kind localKind(Value declaration, Tree.Type syntax, Tree.Term initializer, Expr value, Node site) {
        if (!declaration.isVariable() && value.type() instanceof Callable callable && callable.ranged()
                && declaration.getType().isExactly(initializer.getTypeModel())) return callable;
        var type = declaration.getType();
        if (!declaration.isVariable() && value.type() instanceof Callable callable
                && callable.result().carrier().equals(UpstreamIteration.PUBLIC_SEQUENTIAL)
                && declaration.getType().isExactly(initializer.getTypeModel())) return callable;
        if (!declaration.isVariable() && upstreamApplication() && type.isExactly(initializer.getTypeModel())
                && value.type().equals(references.get(originalIterable))
                && ungroup(initializer) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && ReifiedIterableMembers.direct(member)
                && checkedProjectionCallback(invocation, member) != null) return value.type();
        if (!declaration.isVariable() && upstreamApplication() && type.isExactly(initializer.getTypeModel())
                && value.type().equals(UpstreamIteration.PUBLIC_ITERABLE)
                && type.getDeclaration() == unit.getIterableDeclaration()
                && (optionalInteger(type.getTypeArgumentList().getFirst(), unit) || pairStreamType(type, unit))) return value.type();
        if (!declaration.isVariable() && upstreamApplication() && type.isExactly(initializer.getTypeModel())
                && (value.type().equals(UpstreamIteration.PUBLIC_CURSOR) && pairStreamType(type, unit)
                    || value.type().equals(PUBLIC_LIST) && streamPairPositions(type, unit) != null
                    || value.type() instanceof NextResult next && next.element().equals(PUBLIC_LIST)
                        && fixedTupleCursorElement(type, unit) != null)) return value.type();
        if (!declaration.isVariable() && runtimeNumericResult(value.type()) && type.isExactly(initializer.getTypeModel()))
            return value.type();
        if ((!sourceLibrary) && !declaration.isVariable()) {
            var failure = caughtFailure(type);
            if (failure != null && failure != CaughtFailure.JVM_THROWABLE) return failure;
        }
        if (!declaration.isVariable() && type.isExactly(initializer.getTypeModel())
                && syntax instanceof Tree.ValueModifier && provenListCarrier(type, value.type())) return value.type();
        return scalar(type, site);
    }
    private boolean admittedTraversalSource(Type type, Expr value) {
        if (nativeIterableReceiver(value)) return false;
        if (listType(type, sequences)) return value.type().equals(SEQUENTIAL);
        return value.type() == FIXED_TUPLE || value.type().equals(references.get(originalIterable))
                || references.containsKey(type.getDeclaration()) || sequenceShape(type) != null;
    }

    private Type nonemptyNominalCase(Type type, Kind carrier) {
        if (!nominalUnion(carrier) || !type.isUnion()
                || unionCases(type).stream().noneMatch(t -> t.isExactly(unit.getEmptyType()))) return null;
        var present = type.minus(unit.getEmptyType());
        return present.isSubtypeOf(unit.getSequenceType(unit.getAnythingType())) ? present : null;
    }

    private Expr nominalIterationReceiver(Expr receiver, Type checked, Node site) {
        if (!nominalUnion(receiver.type()) || originalIterable == null) return receiver;
        var cases = unionCases(checked);
        if (cases.stream().allMatch(t -> t.isExactly(unit.getEmptyType())
                || usesAppliedClass(t) && t.getSupertype(originalIterable) != null
                    && !upstreamIterationTransport(classApplication(t, site), UpstreamIteration.PUBLIC_ITERABLE)))
            return new CastExpr(required(references.get(originalIterable)), receiver, loc(site));
        return receiver;
    }

    private Expr appliedRangeOperator(Tree.BinaryOperatorExpression operator,
            org.eclipse.ceylon.model.typechecker.model.Function factory, Type range, Type result) {
        var application = functionApplication(factory, range.getTypeArgumentList(), operator);
        var operands = List.of(expr(operator.getLeftTerm()), expr(operator.getRightTerm()));
        for (var operand : operands) consume(operand, Kind.INTEGER, operator);
        application.uses().add(new AppliedFunctionUse(current, operator, currentApplication));
        return new DirectCall(scalar(result, operator), application.binding(), operands, loc(operator));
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
        var binding = memberBinding(getter);
        var published = publishedProtocolSlot(getter);
        return adapt(published == null ? new MemberCall(scalar(getter.getType(),n),receiver,binding,List.of(),loc(n))
                : publishedProtocolInvocation(published, receiver, List.of(), n), argument, n);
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
        var binding = memberBinding(method);
        var published = publishedProtocolSlot(method);
        var result = adapt(published == null ? new MemberCall(scalar(method.getType(),n),left,binding,List.of(right),loc(n))
                : publishedProtocolInvocation(published, left,
                        List.of(boundary(right, published.arguments().getFirst(), n)), n), argument, n);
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
        var published = publishedProtocolSlot(method);
        if (published == null && (!members.contains(method) || !protocolMember(root(method))))
            reject(n, "Comparison operator protocol member is not executable");
        var left = expr(n.getLeftTerm());
        if (open) left=new CastExpr(references.get(originalComparable),left,loc(n));
        var right = expr(n.getRightTerm());
        consume(right, scalar(argument, n), n);
        var binding = memberBinding(method);
        if (published != null)
            return publishedProtocolInvocation(published, left,
                    List.of(publicProtocolArgument(right, published.arguments().getFirst(), n)), n);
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
        var transientCarrier=n instanceof Tree.IfExpression conditional?conditionalBooleanCarrier(conditional,semanticType,yes,no):null;
        var semantic = transientCarrier!=null?transientCarrier:scalar(semanticType, n);
        if (n instanceof Tree.IfExpression conditional && !sourceLibrary && upstreamApplication()
                && openUpstreamNonemptyElement(semanticType, unit) != null
                && conditional.getIfClause().getExpression().getTypeModel().isExactly(semanticType)
                && conditional.getElseClause().getExpression().getTypeModel().isExactly(semanticType)
                && UpstreamIteration.PUBLIC_ITERABLE.equals(yes.type()) && yes.type().equals(no.type()))
            return new SelectExpr(semantic, test, yes, no, loc(n));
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
        if (semantic instanceof OptionalValue || semantic instanceof NextResult && checkedSelectArms(n, semanticType)
                || semantic == FIXED_TUPLE && selectedSequenceBody() && yes.type() == FIXED_TUPLE && no.type() == FIXED_TUPLE
                || semantic.equals(SEQUENTIAL)
                && yes.type() instanceof Reference && no.type() instanceof Reference) {
            consume(yes, semantic, n);
            consume(no, semantic, n);
            return new SelectExpr(semantic, test, boundary(yes, semantic, n), boundary(no, semantic, n), loc(n));
        }
        Kind kind;
        if(transientCarrier!=null || n instanceof Tree.IfExpression && semantic instanceof UnionValue
                || n instanceof Tree.DefaultOp && nominalUnion(semantic)) {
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
    private boolean checkedSelectArms(Node node, Type result) {
        return switch (node) {
            case Tree.IfExpression conditional -> conditional.getIfClause().getExpression().getTypeModel().isSubtypeOf(result)
                    && conditional.getElseClause().getExpression().getTypeModel().isSubtypeOf(result);
            case Tree.DefaultOp otherwise when ungroup(otherwise.getLeftTerm()) instanceof Tree.ThenOp then ->
                    then.getRightTerm().getTypeModel().isSubtypeOf(result) && otherwise.getRightTerm().getTypeModel().isSubtypeOf(result);
            default -> false;
        };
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
        boolean integer = right.type() == Kind.INTEGER && specializedType(d.getTypeModel()).isExactly(unit.getIntegerType());
        boolean floating = false;
        if ((integer || floating)
                && (left.type() == Kind.NULL || left.type() instanceof OptionalValue optional && optional.present() == right.type())) {
            var saved = stmt("local", snapshot, left.type(), left, List.of(), List.of(), d.getLeftTerm());
            if (left.type() == Kind.NULL) return region(List.of(saved), right, d);
            var read = new LocalRead(left.type(), snapshot, loc(d.getLeftTerm()));
            var present = boundary(read, right.type(), d);
            var result = new SelectExpr(right.type(), new PresentExpr(read, loc(d)), present, right, loc(d));
            return region(List.of(saved), result, d);
        }
        if (left.type().equals(OPEN_STREAM_OPTIONAL)) {
            var result=scalar(d.getTypeModel(),d);
            consume(right,result,d);
            var saved=stmt("local",snapshot,left.type(),left,List.of(),List.of(),d);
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

    private static boolean boundedIntegerElement(Type element, Unit checking) {
        var integer = checking.getIntegerType();
        return element.isExactly(integer) || element.isExactly(checking.getOptionalType(integer))
                || element.isUnion() && element.getCaseTypes().size() == 2
                        && element.getCaseTypes().stream().anyMatch(t -> t.isExactly(integer))
                        && element.getCaseTypes().stream().anyMatch(t -> t.isSubtypeOf(checking.getNullType()));
    }

    private Expr linkedIndexedRead(Expr receiver, Expr key, Type checkedResult, Node site) {
        return linkedBoxedRead(new RuntimeMemberCall(Kind.ERASED, receiver, "getFromFirst", List.of(key), loc(site)),
                scalar(checkedResult, site), site);
    }

    private Expr publicStringIndex(Tree.IndexExpression index, Expr receiver) {
        var key = ((Tree.Element) index.getElementOrRange()).getExpression();
        var operand = expr(key);
        consume(operand, Kind.INTEGER, key);
        return linkedIndexedRead(publicIndexedReceiver(receiver, index), operand, index.getTypeModel(), index);
    }

    private Expr publicIndexedReceiver(Expr receiver, Node site) {
        var list = unit.getLanguageModuleDeclaration("List");
        var slot = list.getDirectMember("getFromFirst", null, false);
        if (!reifiedIterableMembers.binds(LanguageRuntime.LIST, slot, "getFromFirst", "(J)Ljava/lang/Object;"))
            reject(site, "Public indexed reads require the verified List slot");
        return receiver.type().equals(PUBLIC_LIST) ? receiver : new CastExpr(PUBLIC_LIST, receiver, loc(site));
    }

    private Expr widenMaterialized(Expr value, Kind target, Tree.Term source) {
        return value;
    }

    private Expr failureConstructor(Tree.InvocationExpression call, CaughtFailure failure) {
        var positional = call.getPositionalArgumentList();
        if (sourceLibrary || call.getNamedArgumentList() != null || positional == null
                || positional.getPositionalArguments().size() != 1
                || !(positional.getPositionalArguments().getFirst() instanceof Tree.ListedArgument))
            reject(call, failure.owner + " requires one positional non-null String argument in an application");
        var args = arguments(call);
        consume(args.getFirst(), Kind.STRING, call);
        return new ConstructExpr(failure, failure.owner, args, loc(call));
    }

    private Expr call(Tree.InvocationExpression c, boolean statement) {
        return call(c, statement, false);
    }

    private Expr checkedArgumentBox(Expr value, Node site) {
        return value.type() == Kind.BOOLEAN ? new RuntimeCall(new Reference(LanguageRuntime.BOOLEAN),
                LanguageRuntime.BOOLEAN, "instance", List.of(value), loc(site)) : entryTupleBox(value, site);
    }

    private Expr checkedArgumentResult(Expr raw, Kind kind, Node site) {
        var at = loc(site);
        if (kind == Kind.BOOLEAN)
            return new RuntimeMemberCall(kind, new CastExpr(new Reference(LanguageRuntime.BOOLEAN), raw, at),
                    "booleanValue", List.of(), at);
        if (kind == Kind.ERASED) return raw;
        return linkedBoxedRead(raw, kind, site);
    }

    private final Set<Tree.InvocationExpression> publicBinaryStreamResults =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean publicBinaryStreamOrigin(Tree.Term value) {
        if (linkedSequenceOrigin(value) || publicBinaryStreamResults.contains(value)) return true;
        if (value instanceof Tree.RangeOp)
            return UpstreamIteration.integerRange(value.getTypeModel(), value.getUnit());
        if (value instanceof Tree.SequenceEnumeration source && source.getSequencedArgument() != null)
            return source.getSequencedArgument().getPositionalArguments().stream().allMatch(argument ->
                    argument instanceof Tree.ListedArgument || argument instanceof Tree.Comprehension);
        return false;
    }

    private Expr upstreamBinaryStreamApplication(Tree.InvocationExpression call, Tree.QualifiedMemberExpression access) {
        if (!upstreamApplication() || !ReifiedIterableMembers.direct(access) || access.getTarget() == null
                || !(access.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != originalIterable || !multipleTypeMember(method)) return null;
        var parameters = method.getTypeParameters();
        var input = CheckedArguments.single(call);
        var formals = method.getFirstParameterList().getParameters();
        if (input == null || formals.size() != 1 || sourceValueOrigins == null
                || sourceValueOrigins.unproven(access.getPrimary(), this::publicBinaryStreamOrigin) != null
                || sourceValueOrigins.unproven(input, this::publicBinaryStreamOrigin) != null
                || !parameters.getLast().getType().isSubtypeOf(unit.getNullType())
                || !parameterType(formals.getFirst()).isExactly(originalIterable.appliedType(null,
                    List.of(parameters.getFirst().getType(), parameters.getLast().getType())))) return null;
        var result = method.getType().getSupertype(originalIterable);
        if (result == null || !openVirtualUnion(result.getTypeArgumentList().getFirst())
                || !openVirtualAbsence(result.getTypeArgumentList().getLast())) return null;
        var arguments = access.getTarget().getTypeArgumentList();
        if (arguments.size() != 2 || !arguments.getFirst().isExactly(unit.getIntegerType())
                || !arguments.getLast().isNothing() && !arguments.getLast().isExactly(unit.getNullType())
                || !unit.getIntegerType().isExactly(UpstreamIteration.element(access.getPrimary().getTypeModel(), unit))) return null;
        var name = method.getName();
        var descriptor = "L" + LanguageRuntime.TYPE_DESCRIPTOR.replace('.', '/') + ";";
        var stream = "L" + LanguageRuntime.ITERABLE.replace('.', '/') + ";";
        if (!upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, name, "(" + descriptor + descriptor + stream + ")" + stream))
            return null;
        var receiver = upstreamIterableReceiver(access.getPrimary());
        var other = upstreamIterableReceiver(input);
        var at = loc(call);
        Expr absent = arguments.getLast().isNothing()
                ? new RuntimeField(Kind.ERASED, LanguageRuntime.TYPE_DESCRIPTOR, "NothingType", at)
                : new NominalDescriptor(LanguageRuntime.NULL, at);
        publicBinaryStreamResults.add(call);
        return new RuntimeMemberCall(UpstreamIteration.PUBLIC_ITERABLE, publicIterable(receiver, access),
                name, List.of(new NominalDescriptor(LanguageRuntime.INTEGER, at), absent, publicIterable(other, input)), at);
    }

    private Expr upstreamOrdinaryCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            ReifiedIterableMembers.Binding binding, Expr source) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var formals = method.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null || written.size() != formals.size())
            reject(call, "Upstream Iterable." + binding.name() + " requires all checked arguments");
        var at = loc(call);
        var receiver = new CastExpr(UpstreamIteration.ERASED_ITERABLE, source, at);
        var prelude = new ArrayList<Statement>();
        boolean named = call.getNamedArgumentList() != null;
        Expr target = named ? snapshotArgument(receiver, prelude) : receiver;
        var operands = new Expr[formals.size()];
        for (var entry : written.entrySet()) {
            var position = formals.indexOf(entry.getKey());
            var argument = entry.getValue();
            var expected = member.getTarget().getTypedParameter(entry.getKey()).getFullType();
            var carrier = binding.parameters().get(position);
            var value = expr(argument);
            if (carrier.equals(ReifiedIterableMembers.CALLABLE)) {
                var callback = UpstreamCallable.signature(expected, unit);
                if (callback == null || !argument.getTypeModel().isExactly(expected))
                    reject(argument, "Upstream Iterable." + binding.name() + " requires a supported checked Callable");
                value = boundary(value, callback, argument);
            } else consume(value, carrier, argument);
            operands[position] = named ? snapshotArgument(value, prelude) : value;
        }
        var invocation = new RuntimeMemberCall(binding.result(), target, binding.name(), List.of(operands), at);
        return prelude.isEmpty() ? invocation : region(prelude, invocation, call);
    }

    private Expr upstreamReifiedReceiver(Node site, Tree.QualifiedMemberExpression member,
            ReifiedIterableMembers.Binding slot) {
        var primary = member.getPrimary();
        var type = primary.getTypeModel();
        if (openUpstreamNonemptyElement(type, unit) != null)
            reject(site, "Upstream Iterable." + slot.name() + " requires a checked Character or Integer iterable");
        var iterable = ReifiedIterableMembers.iterable(type, unit);
        if (iterable == null || ReifiedIterableMembers.scalar(iterable.getTypeArgumentList().getFirst(), unit) == null
                && !optionalInteger(iterable.getTypeArgumentList().getFirst(), unit))
            return null;
        var source = publicIterationRead(primary);
        if (nativeIterableReceiver(source)) return source;
        return source.type() == Kind.STRING && exactString(type, unit) ? linkedStringBox(source, member) : null;
    }

    private Expr upstreamReifiedReference(Tree.QualifiedMemberExpression read) {
        if (sourceLibrary || !upstreamApplication() || !ReifiedIterableMembers.direct(read)
                || !(read.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method)) return null;
        var binding = reifiedIterableMembers.resolve(method);
        if (binding == null) return null;
        var checked = required(read.getTarget());
        var typeArguments = checked.getTypeArgumentList();
        if (typeArguments.size() != 1 || reifiedIterableArgument(typeArguments.getFirst()) == null) return null;
        var descriptor = arrayDescriptor(typeArguments.getFirst(), read);
        var formals = method.getFirstParameterList().getParameters();
        var callbacks = new ArrayList<Callable>();
        for (int i = 0; i < formals.size(); i++) {
            var expected = checked.getTypedParameter(formals.get(i)).getFullType();
            var callback = binding.parameters().get(i) == Kind.ERASED ? null : UpstreamCallable.signature(expected, unit);
            if (binding.parameters().get(i) == Kind.ERASED ? ReifiedIterableMembers.scalar(expected, unit) == null
                    : callback == null) return null;
            callbacks.add(callback);
        }
        var source = upstreamReifiedReceiver(read, read, binding);
        if (source == null) return null;
        var signature = (Callable) scalar(read.getTypeModel(), read);
        var at = loc(read);
        return finiteClosure(signature, source, (captured, inputs) -> {
            var operands = new ArrayList<Expr>();
            operands.add(descriptor);
            for (int i = 0; i < inputs.size(); i++)
                operands.add(callbacks.get(i) == null ? checkedArgumentBox(inputs.get(i), read)
                        : boundary(inputs.get(i), callbacks.get(i), read));
            var receiver = new CastExpr(UpstreamIteration.ERASED_ITERABLE, captured, at);
            var result = new RuntimeMemberCall(binding.result(), receiver, binding.name(), operands, at);
            var expected = signature.result().carrier();
            return binding.result() == Kind.ERASED ? checkedArgumentResult(result, expected, read)
                    : iterationValue(result, expected, checked.getType(), checked.getType(), read);
        }, read);
    }

    private Kind reifiedIterableArgument(Type type) {
        return optionalInteger(type, unit) ? new OptionalValue(Kind.INTEGER, true) : ReifiedIterableMembers.scalar(type, unit);
    }

    private String iterationOverrideBinding(Declaration slot) {
        return memberBinding(slot) + "$privateRefinement";
    }

    private Function iterationOverrideMarker(Declaration slot, boolean refined, Node site) {
        var result = new BooleanLiteral(refined, loc(site));
        return new Function(iterationOverrideBinding(slot), Kind.BOOLEAN, List.of(),
                List.of(stmt("return", null, Kind.BOOLEAN, result, List.of(), List.of(), site)), loc(site));
    }

    private Expr publicIterationCall(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            Expr receiver, java.util.function.Function<Expr, Expr> publicCall) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var slot = method.getRefinedDeclaration();
        var application = ReifiedIterableMembers.iterable(member.getPrimary().getTypeModel(), unit);
        if (!privateIterationOverrides.contains(slot) || application == null
                || !optionalInteger(application.getTypeArgumentList().getFirst(), unit)) return publicCall.apply(receiver);
        privateIterationDispatch = required(references.get(originalIterable));
        var prelude = new ArrayList<Statement>();
        var publicReceiver = snapshotArgument(receiver, prelude);
        var at = loc(call);
        var source = snapshotArgument(new RuntimeCall(privateIterationDispatch, CeylonJvmCompiler.MAIN_CLASS,
                "$privateIterationSource", List.of(publicReceiver), at), prelude);
        var override = new MemberCall(Kind.BOOLEAN, source, iterationOverrideBinding(slot), List.of(), at);
        var condition = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, new PresentExpr(source, at), override, at);
        var publicValue = publicCall.apply(publicReceiver);
        var privateValue = privateIterationInvocation(call, member, method, source);
        privateValue = iterationValue(privateValue, publicValue.type(), call.getTypeModel(), call.getTypeModel(), call);
        privateValue = boundary(privateValue, publicValue.type(), call);
        return region(prelude, new SelectExpr(publicValue.type(), condition, privateValue, publicValue, at), call);
    }

    private Expr privateIterationInvocation(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method, Expr source) {
        var target = required(member.getTarget());
        if (!method.getTypeParameters().isEmpty()) memberActuals(method, target.getTypeArgumentList(), call);
        var formals = method.getFirstParameterList().getParameters();
        var supplied = CheckedArguments.written(call, formals);
        if (supplied == null || supplied.size() != formals.size()) reject(call, "Private Iterable refinement requires checked arguments");
        var prelude = new ArrayList<Statement>();
        var operands = new Expr[formals.size()];
        for (var entry : supplied.entrySet()) {
            var formal = entry.getKey();
            var position = formals.indexOf(formal);
            var argument = entry.getValue();
            var checked = target.getTypedParameter(formal).getFullType();
            exactStreams(argument, checked, argument);
            var expected = scalar(checked, argument);
            var value = ungroup(argument) instanceof Tree.FunctionArgument lambda && expected instanceof Callable context
                    ? lambda(lambda, context, projectionResult(method)) : expr(argument);
            if (value.type() instanceof Callable && expected instanceof Callable && argument.getTypeModel().isExactly(checked))
                value = boundary(value, expected, argument);
            consume(value, expected, argument);
            value = checkedCallableOperand(value, memberParameterKind(method, position, argument), parameterType(formal), checked, argument);
            operands[position] = snapshotArgument(value, prelude);
        }
        var invocation = new MemberCall(memberResult(method, call), source, memberBinding(method), List.of(operands), loc(call));
        return prelude.isEmpty() ? invocation : region(prelude, invocation, call);
    }

    private Expr reifiedIterableCall(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member,
            ReifiedIterableMembers.Binding slot, Expr source) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var target = required(member.getTarget());
        var formals = method.getFirstParameterList().getParameters();
        var supplied = CheckedArguments.written(call, formals);
        var operation = "Linked Iterable." + slot.name();
        var typeArguments = target.getTypeArgumentList();
        var reified = typeArguments.size() == 1 ? reifiedIterableArgument(typeArguments.getFirst()) : null;
        var result = target.getType();
        if (reified == null || supplied == null || supplied.size() != formals.size()
                || formals.size() != slot.parameters().size() || !result.isExactly(call.getTypeModel()))
            reject(call, operation + " requires explicit checked arguments and a Character or Integer reified type");

        Kind resultKind;
        if (slot.result() == Kind.ERASED) {
            resultKind = ReifiedIterableMembers.scalar(result, unit);
        } else {
            var stream = ReifiedIterableMembers.iterable(result, unit);
            resultKind = stream != null && stream.getTypeArgumentList().getFirst().isExactly(typeArguments.getFirst())
                    ? slot.result() : null;
        }
        if (resultKind == null) reject(call, operation + " requires a supported checked result");

        var at = loc(call);
        var prelude = new ArrayList<Statement>();
        boolean named = call.getNamedArgumentList() != null;
        Expr receiver = upstreamRuntime ? new CastExpr(UpstreamIteration.ERASED_ITERABLE, source, at) : source;
        if (named) receiver = snapshotArgument(receiver, prelude);
        var operands = new Expr[formals.size() + 1];
        operands[0] = arrayDescriptor(typeArguments.getFirst(), call);
        for (var entry : supplied.entrySet()) {
            var position = formals.indexOf(entry.getKey());
            var argument = entry.getValue();
            var expected = target.getTypedParameter(entry.getKey()).getFullType();
            var actual = argument.getTypeModel();
            if (!(slot.parameters().get(position) == Kind.ERASED ? expected.isExactly(actual) : actual.isSubtypeOf(expected)))
                reject(argument, operation + " requires a compatible substituted parameter type");
            var value = expr(argument);
            if (slot.parameters().get(position) == Kind.ERASED) {
                var carrier = ReifiedIterableMembers.scalar(expected, unit);
                if (carrier == null) reject(argument, operation + " requires a supported erased argument");
                consume(value, carrier, argument);
                value = checkedArgumentBox(value, argument);
            } else {
                var callback = UpstreamCallable.signature(expected, unit);
                if (callback == null) reject(argument, operation + " requires a supported checked Callable");
                value = boundary(value, callback, argument);
            }
            operands[position + 1] = named ? snapshotArgument(value, prelude) : value;
        }
        var invocation = new RuntimeMemberCall(slot.result() == Kind.ERASED ? slot.result() : resultKind,
                receiver, slot.name(), List.of(operands), at);
        var converted = slot.result() == Kind.ERASED ? checkedArgumentResult(invocation, resultKind, call) : invocation;
        return prelude.isEmpty() ? converted : region(prelude, converted, call);
    }

    private Expr call(Tree.InvocationExpression c, boolean statement, boolean nonReturningValue) {
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && stockIntegerSequenceMethod(member, method))
            return stockIntegerSequenceCall(c, member, method);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression superUse && superUse.getPrimary() instanceof Tree.Super
                && verifiedSequenceStreamClass(owner)
                && superUse.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getContainer() == sequences.sequence().declaration() && members.contains(method)) {
            var args = arguments(c);
            consumeArguments(args, method.getFirstParameterList().getParameters(), c);
            return new SuperCall(memberResult(method, c), NONEMPTY_SEQUENCE, memberBinding(method), args, loc(c));
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression superUse && superUse.getPrimary() instanceof Tree.Super
                && scopedSequenceSuperMethods.contains(superUse.getDeclaration()) && selectedSequenceBody()) {
            var method = (org.eclipse.ceylon.model.typechecker.model.Function) superUse.getDeclaration();
            var arguments = arguments(c);
            consumeArguments(arguments, method.getFirstParameterList().getParameters(), c);
            return new MemberCall(SEQUENTIAL, self(superUse), sequenceSuperBinding(method), arguments, loc(c));
        }
        if (c.getPrimary() instanceof Tree.BaseMemberExpression member && selectedSequenceBody()
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && scopedViewSlots.contains(method.getRefinedDeclaration())
                && integerBounds(method, ((ClassOrInterface) owner).getType()))
            return sliceCall(c, member, self(member));
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var numeric = checkedNumericStaticCall(c, member);
            if (numeric != null) return numeric;
        }
        if (c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression type
                && type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class model
                && (sourceMemberClasses.containsKey(model) || scopedSequenceClasses.containsKey(model)))
            return constructMemberClass(c, type, model);
        if (c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                && platformMember(member) instanceof org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member target
                && !target.field() && !target.property()) {
            var positional = c.getPositionalArgumentList();
            if (positional == null || positional.getPositionalArguments().size() != target.parameterTypes().size()
                    || !positional.getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance))
                reject(c, "Checked Java platform bindings require listed inputs");
            var arguments = positional.getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                    .map(Tree.ListedArgument::getExpression).toList();
            return platformAccess(member, target, arguments, c.getTypeModel());
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            checkAppliedClassMember(member);
            if (!libraryUnits.contains(current) && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method) {
                var slot = method.getRefinedDeclaration();
                if (sequenceCompositionSlots.contains(slot)) {
                    if (!sequenceCompositionCalls.contains(c))
                        reject(member, "Sequence composition requires checked executable operands");
                    return scopedSequenceInvocation(c, member, method);
                }
                if (sequenceAggregateSlots.contains(slot)) {
                    if (!checkedSequenceAggregateAccesses.contains(member))
                        reject(member, "Sequence aggregate requires its checked executable receiver");
                    return scopedSequenceInvocation(c, member, method);
                }
            }
        }
        if (arraySequenceStorage && !sourceLibrary && upstreamApplication()
                && c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getContainer() == originalIterable && method.getName().equals("sequence")
                && sequenceMaterializer(method)
                && upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, "sequence", "()Lceylon/language/Sequential;")) {
            var source = publicIterationRead(member.getPrimary());
            if (nativeIterableReceiver(source)) return arraySequenceResult(new RuntimeMemberCall(
                    UpstreamIteration.PUBLIC_SEQUENTIAL, publicIterable(source, member), "sequence", List.of(), loc(c)), c);
        }
        if (arraySequenceStorage && !sourceLibrary && upstreamApplication()
                && c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getContainer() == originalIterable && method.getName().equals("select")
                && upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, "select",
                        "(Lceylon/language/Callable;)Lceylon/language/Sequential;")) {
            var source = publicIterationRead(member.getPrimary());
            if (nativeIterableReceiver(source)) {
                var input = CheckedArguments.single(c);
                if (input == null) reject(c, "Iterable.select requires its checked predicate");
                var formal = method.getFirstParameterList().getParameters().getFirst();
                var expected = UpstreamCallable.signature(member.getTarget().getTypedParameter(formal).getFullType(), unit);
                if (expected == null) reject(input, "Iterable.select requires a checked scalar predicate");
                var predicate = boundary(expr(input), expected, input);
                return arraySequenceResult(new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL,
                        publicIterable(source, member), "select", List.of(predicate), loc(c)), c);
            }
        }
        if (arraySequenceStorage && !sourceLibrary && upstreamApplication()
                && c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getContainer() == originalIterable && method.getName().equals("collect")
                && sequenceProjectionResult(method) && sequenceShape(c.getTypeModel()) instanceof SequenceShape shape
                && upstreamIterable(member.getPrimary().getTypeModel(), unit)
                && upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, "collect",
                        "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Callable;)Lceylon/language/Sequential;")) {
            var input = CheckedArguments.single(c);
            if (input == null) reject(c, "Iterable projection requires its checked callback");
            var expected = member.getTarget().getTypedParameter(method.getFirstParameterList().getParameters().getFirst()).getFullType();
            if (!(scalar(expected, input) instanceof Callable)) reject(input, "Iterable projection requires a fixed callable");
            var callback = (Callable) scalar(expected, input);
            var supplied = ungroup(input) instanceof Tree.FunctionArgument lambda ? lambda(lambda, callback, false) : expr(input);
            consume(supplied, callback, input);
            var source = upstreamIterableReceiver(member.getPrimary());
            return stockListProjection(publicIterable(source, member), supplied, callback, shape.element(), c, input);
        }
        var resultBinding = !sourceLibrary && upstreamApplication() ? reifiedIterableMembers.appliedResult(c) : null;
        if (resultBinding != null) {
            var input = ((Tree.QualifiedMemberExpression) c.getPrimary()).getPrimary();
            var receiver = new CastExpr(UpstreamIteration.ERASED_ITERABLE, upstreamIterableReceiver(input), loc(c));
            return new CastExpr(resultBinding.result(), new RuntimeMemberCall(resultBinding.result(), receiver,
                    resultBinding.name(), List.of(), loc(c)), loc(c));
        }
        if (!sourceLibrary && upstreamApplication() && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && ReifiedIterableMembers.direct(member) && publicObjectMember(member.getDeclaration(), unit)
                && PublicAppliedTypes.map(member.getPrimary().getTypeModel().resolveAliases(), unit) != null) {
            var key = CheckedArguments.single(c);
            if (key == null) reject(c, "Public Map member requires one checked object argument");
            return upstreamMapLookup(member.getPrimary(), key, c.getTypeModel(), c, member.getDeclaration().getName());
        }
        if (!sourceLibrary && upstreamApplication() && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            if (!member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp) {
                var binding = reifiedIterableMembers.resolve(member.getDeclaration());
                if (binding != null) {
                    var source = upstreamReifiedReceiver(c, member, binding);
                    if (source != null) return publicIterationCall(c, member, source,
                            receiver -> reifiedIterableCall(c, member, binding, receiver));
                }
            }
            if (ReifiedIterableMembers.direct(member) && !sourceOwners.contains(member.getDeclaration().getContainer())) {
                var binding = reifiedIterableMembers.resolveOrdinary(member.getDeclaration());
                var input = member.getPrimary();
                var iterable = binding == null ? null : ReifiedIterableMembers.iterable(input.getTypeModel(), unit);
                if (iterable != null && (ReifiedIterableMembers.scalar(iterable.getTypeArgumentList().getFirst(), unit) != null
                        || optionalInteger(iterable.getTypeArgumentList().getFirst(), unit))) {
                    var receiver = publicIterationRead(input);
                    if (nativeIterableReceiver(receiver)) return publicIterationCall(c, member, receiver,
                            source -> upstreamOrdinaryCall(c, member, binding, source));
                    if (receiver.type() == Kind.STRING && exactString(input.getTypeModel(), unit))
                        return upstreamOrdinaryCall(c, member, binding, linkedStringBox(receiver, input));
                }
            }
        }
        if (upstreamRuntime && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && UpstreamIteration.iterator(member)) {
            var source = publicIterationRead(member.getPrimary());
            if (nativeIterableReceiver(source)) {
                var cursor = new RuntimeMemberCall(UpstreamIteration.PUBLIC_CURSOR,
                        publicIterable(source, member), "iterator", arguments(c), loc(c));
                if (pairStreamType(c.getTypeModel(), unit)) return cursor;
                var result = scalar(c.getTypeModel(), c);
                if (array != null && member.getPrimary().getTypeModel().resolveAliases().getDeclaration() == array.declaration())
                    return result.equals(cursor.type()) ? cursor : arrayCursor(cursor, result, c.getTypeModel(), c);
                var adapted = iterationValue(cursor, result, c.getTypeModel(), c.getTypeModel(), c);
                return result.equals(adapted.type()) ? adapted : new CastExpr(result, adapted, loc(c));
            }
        }
        if (upstreamRuntime && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && UpstreamIteration.slot(member.getDeclaration(), unit, "next")) {
            var source = expr(member.getPrimary());
            if (source.type().equals(UpstreamIteration.PUBLIC_CURSOR)
                    || upstreamIterationTransport(source.type(), UpstreamIteration.PUBLIC_CURSOR)) {
                var result = fixedTupleCursorElement(c.getTypeModel(), unit) != null ? nextResult(PUBLIC_LIST) : scalar(c.getTypeModel(), c);
                if (result instanceof NextResult next && numeric(next.element()))
                    result = new NextResult(next.element(), true);
                var raw = new RuntimeMemberCall(result, source, "next", arguments(c), loc(c));
                return upstreamIteratorRead(raw, result, c);
            }
        }
        if (c.getPrimary() instanceof Tree.BaseMemberExpression member && RuntimeTopLevels.header(member.getDeclaration()))
            return nativeTopLevel(c, member);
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
        if (c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                && ReifiedIterableMembers.direct(member)
                && !(member instanceof Tree.QualifiedMemberExpression qualified
                    && nativeType(qualified.getPrimary().getTypeModel()))
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && publishedProtocolSlot(method) instanceof PublishedProtocols.Slot published)
            return publishedProtocolCall(c, member, method, published, statement);
        if (c.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && memberDefaultRoot(method) != null) {
            var receiver = member instanceof Tree.QualifiedMemberExpression qualified ? receiver(qualified)
                    : memberSelf(member.getDeclaration(), member);
            return defaultedMemberCall(c, member, method, receiver, statement);
        }
        if (c.getPrimary() instanceof Tree.BaseMemberExpression member
                && appliedFunctionBodies.containsKey(member.getDeclaration()))
            return appliedFunctionCall(c, member, statement);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var original = upstreamBinaryStreamApplication(c, member);
            if (original != null) return original;
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && checkedArrayPredicate(member.getDeclaration())) return nativeArrayPredicate(c, member);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && (array != null && member.getPrimary().getTypeModel().getDeclaration() == array.declaration()
                    && indexedListRoots.contains(method) || indexedProjectionSlots.contains(method.getRefinedDeclaration())
                        && emptySequenceType(member.getPrimary().getTypeModel(), sequences)))
            return nativeListProjection(c, member);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && arrayOrderingSignature(method) != null
                && (method.isDeclaredVoid() || sequences != null && arraySequenceStorage))
            return nativeArrayOrdering(c, member, method);
        if (upstreamApplication() && !sourceLibrary && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && ReifiedIterableMembers.direct(member) && linkedSequenceOrigin(ungroup(member.getPrimary()))
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getName().equals("sort") && orderingContract(method) != null && integerSequential(c.getTypeModel(), unit)
                && upstreamScalarMembers.contains(LanguageRuntime.ITERABLE, "sort",
                        "(Lceylon/language/Callable;)Lceylon/language/Sequential;")) {
            var source = expr(member.getPrimary());
            return new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, source, "sort",
                    List.of(orderingCallback(c, member, method)), loc(c));
        }
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && (checkedSequenceOrdering(member, method) || checkedSequencePredicate(method)
                    && scopedViewDefaults.contains(method.getRefinedDeclaration())
                    && privateArraySequenceReceivers.contains(member.getPrimary())))
            return materializedSequenceCallback(c, member, method);
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member && ReifiedIterableMembers.direct(member)
                && (checkedArraySlice(member.getDeclaration()) || privateArraySequenceReceivers.contains(member.getPrimary())
                    && materializedSequenceSlots.contains(member.getDeclaration().getRefinedDeclaration())
                    || member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                        && (checkedSequenceViews.contains(member) || scopedSequenceReceiver(member.getPrimary())
                            && (resolvedSequenceViews.containsKey(member.getDeclaration().getRefinedDeclaration())
                                || scopedViewSlots.contains(member.getDeclaration().getRefinedDeclaration())))))
            return sliceCall(c, member, expr(member.getPrimary()));
        if (c.getNamedArgumentList() != null && !libraryUnits.contains(current))
            return namedApplicationCall(c, statement);
        if (c.getPrimary() instanceof Tree.BaseTypeExpression constructor) {
            var failure = caughtFailure(constructor.getDeclaration());
            if (failure != null) return failureConstructor(c, failure);
        }
        if ((originalEntry != null) && c.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() == unit.getEntryDeclaration()) {
            var positional = c.getPositionalArgumentList();
            if (c.getNamedArgumentList() != null || positional == null || positional.getPositionalArguments().size() != 2
                    || !positional.getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance))
                reject(c, "Entry requires two listed positional arguments");
            return constructEntry(c, positional.getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                    .map(Tree.ListedArgument::getExpression).toList());
        }
        if (array != null && c.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == array.declaration())
            return arrayConstructor(c, type);
        if (array != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == array.iterator().getDeclarationModel()) {
            if (!arguments(c).isEmpty()) reject(c, "Array.iterator requires no arguments");
            var result = scalar(c.getTypeModel(), c);
            var cursor = new RuntimeMemberCall(UpstreamIteration.PUBLIC_CURSOR, receiver(member), "iterator", List.of(), loc(c));
            if (result.equals(cursor.type())) return cursor;
            return arrayCursor(cursor, result, c.getTypeModel(), c);
        }
        if (array != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == array.indexedRead()) {
            var operands = arguments(c);
            if (operands.size() != 1) reject(c, "Array indexed access requires one checked position");
            consume(operands.getFirst(), Kind.INTEGER, c);
            var source = expr(member.getPrimary());
            var raw = new RuntimeMemberCall(Kind.ERASED, source, "getFromFirst", operands, loc(c));
            return sequenceValueBoundary(raw, scalar(c.getTypeModel(), c), c);
        }
        if (linkedCharacter != null && c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var receiverType = member.getPrimary().getTypeModel();
            var binding = member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                    ? linkedCharacter.resolve(member) : null;
            if (binding != null) return characterNativeCall(member, binding, arguments(c), c);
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
        boolean callableProperty = false;
        boolean unbound = !sourceLibrary && unboundCallableOwner(ungroup(c.getPrimary())) != null;
        boolean direct = !unbound && (functions.contains(directTarget) || members.contains(directTarget)
                || directTarget != null && (language(directTarget, "print") || references.containsKey(directTarget) || javaBindings.staticTarget(directTarget).isPresent()));
        if (!direct) {
            var term = ungroup(c.getPrimary());
            var callee = term instanceof Tree.BaseMemberExpression callback
                    && (entryConstructorParameters.contains(callback.getDeclaration()) || entryMemberParameters.contains(callback.getDeclaration()))
                    ? localRead(callback.getDeclaration(), callback) : expr(c.getPrimary());
            if (!(callee.type() instanceof Callable)) reject(c, "Indirect invocation requires an admitted callable");
            var signature = (Callable)callee.type();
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
            if (!signature.acceptsArity(args.size())) reject(c, "Indirect invocation requires its checked arity");
            for (int i = 0; i < args.size(); i++) {
                var parameter=signature.parameters().get(i).carrier();
                boolean sortCallback = false;
                if(i<c.getPositionalArgumentList().getPositionalArguments().size()) {
                    var argument=(Tree.ListedArgument)c.getPositionalArgumentList().getPositionalArguments().get(i);
                    exactStreams(argument.getExpression(),checkedParameters.get(i),argument);
                    args.set(i, iterationValue(args.get(i), parameter, argument.getExpression().getTypeModel(),
                            checkedParameters.get(i), argument));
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
            var checkedResult = scalar(c.getTypeModel(), c);
            var carrier = usesAppliedClass(specializedType(c.getTypeModel())) ? (Reference) checkedResult : required(references.get(klass));
            var args = arguments(c);
            consumeArguments(args, required(klass.getParameterList()).getParameters(), c);
            return new ConstructExpr(carrier, carrier.binding(), args, loc(c));
        }
        Declaration instanceTarget = c.getPrimary() instanceof Tree.QualifiedMemberExpression m ? m.getDeclaration()
                : c.getPrimary() instanceof Tree.BaseMemberExpression m ? m.getDeclaration() : null;
        if (members.contains(instanceTarget)) {
            if (!(instanceTarget instanceof org.eclipse.ceylon.model.typechecker.model.Function)) reject(c, "Member is not an instance method");
            var method = (org.eclipse.ceylon.model.typechecker.model.Function)instanceTarget;
            var primary = (Tree.StaticMemberOrTypeExpression)c.getPrimary();
            if(!method.getTypeParameters().isEmpty())memberActuals(method,required(primary.getTarget()).getTypeArgumentList(),c);
            else if (primary.getTypeArguments() instanceof Tree.TypeArgumentList) reject(c, "Generic member calls are unsupported");
            var recv = primary instanceof Tree.QualifiedMemberExpression m ? receiver(m) : memberSelf(method, c);
            checkStreamSlotReceiver(method, recv, primary);
            var slot = root(method);
            boolean linkedFloat = false;
            boolean linkedInteger = false;
            boolean linkedBinary = false;
            List<Expr> args = genericMember(method) ? memberArguments(c, primary, method) : arguments(c);
            if(streamMember(slot) || genericMember(method)) {
                var applied=required(primary.getTarget());var ps=method.getFirstParameterList().getParameters();
                if(args.size()!=ps.size()) reject(c,"Stream calls require exact required arity");
                var rootFunction=(org.eclipse.ceylon.model.typechecker.model.Function)slot;
                for(int i=0;i<args.size();i++) {
                    var argumentType=applied.getTypedParameter(ps.get(i)).getFullType();
                    var argument=(Tree.ListedArgument)c.getPositionalArgumentList().getPositionalArguments().get(i);
                    var declared = parameterType(ps.get(i));
                    exactStreams(argument.getExpression(), argumentType, argument,
                            !streamMember(slot) && !declared.isExactly(argumentType));
                    var expected=ps.get(i).getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function callback && callback.isDeclaredVoid()
                        ? signature(new Logical(Kind.VOID,List.of()),unit.getCallableArgumentTypes(argumentType).stream().map(t->closed(t,c)).toList(),c)
                        : memberArgumentKind(method, argumentType, c);
                    var original = args.get(i);
                    var argumentSource = argument.getExpression().getTypeModel();
                    var value = iterationValue(original, expected, argumentSource, argumentType, argument);
                    if (!(value.type() instanceof Callable source && expected instanceof Callable target
                            && sharedErasedCallback(source, target)
                            && argument.getExpression().getTypeModel().isSubtypeOf(argumentType)))
                        checkCallArgument(value, expected, false, c);
                    var physical = parameterKind(rootFunction.getFirstParameterList().getParameters().get(i), c);
                    var delivery = physical.equals(expected) ? value
                            : iterationValue(original, physical, argumentSource, argumentType, argument);
                    args.set(i, checkedCallableOperand(delivery, physical, declared, argumentType, argument));
                }
            } else if (protocolMember(slot)) {
                var applied = required(primary.getTarget());
                var ps = method.getFirstParameterList().getParameters();
                if (args.size() != ps.size()) reject(c, "Protocol calls require exact arity");
                for (int i = 0; i < args.size(); i++) {
                    var expected = scalar(applied.getTypedParameter(ps.get(i)).getFullType(), c);
                    consume(args.get(i), expected, c);
                    if (linkedInteger && expected == Kind.INTEGER) {
                        args.set(i, new RuntimeCall(new Reference(LanguageRuntime.INTEGER), LanguageRuntime.INTEGER, "instance",
                                List.of(args.get(i)), loc(c)));
                        continue;
                    }
                    args.set(i, nativeType(((org.eclipse.ceylon.model.typechecker.model.Function)slot).getFirstParameterList().getParameters().get(i).getType()) ? new CastExpr(Kind.ERASED,args.get(i),loc(c)) : boundary(args.get(i), Kind.ERASED, c));
                }
            } else consumeArguments(args, method.getFirstParameterList().getParameters(), c);
            args.addAll(streamDescriptorArguments(method, primary));
            Kind result = appliedMemberResult(method, appliedMemberApplication(recv, method), c);
            if (!statement && result == Kind.VOID) reject(c, "Void call is only supported as a statement");
            var operands = new ArrayList<Expr>(); operands.add(recv); operands.addAll(args);
            var binding = memberBinding(method);
            var raw = new MemberCall(result, operands.getFirst(),
                    binding, operands.subList(1, operands.size()), loc(c));
            if(statement && !method.isDeclaredVoid() && streamDispatch(method)) scalar(c.getTypeModel(),c);
            if (method.isDeclaredVoid() || statement) return raw;
            if (sequenceContracts.containsKey(slot))
                return memberResultBoundary(method, raw, scalar(c.getTypeModel(), c), c);
            return adapt(raw, c.getTypeModel(), c);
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
            var argumentSite = ((Tree.ListedArgument) positional.getFirst()).getExpression();
            if (argumentSite.getTypeModel().resolveAliases().getDeclaration() instanceof TypeParameter parameter
                    && (!(parameter.getContainer() instanceof Declaration declaration)
                        || upstreamBoundRefinement(declaration) == null))
                reject(c, "Unsupported stringification: print requires a checked scalar argument");
            var argument = args.getFirst();
            if (upstreamRuntime)
                return new RuntimeCall(Kind.VOID, "ceylon.language.print_", "print",
                        List.of(upstreamObjectValue(argument, c)), loc(c));
            nonNull(argument, c); scalarValue(argument, c);
            return new PrintExpr(argument.type()==Kind.BYTE?nativeOperation("toString",argument,List.of(),Kind.STRING,c):argument, loc(c));
        }
        if (!function.getTypeParameters().isEmpty()) {
            var actuals = required(member.getTarget()).getTypeArgumentList();
            for (int i = 0; i < actuals.size(); i++) {
                var argument = actuals.get(i);
                if (!sourceLibrary && upstreamApplication()
                        && upstreamNonemptyVariable(function.getTypeParameters().get(i), unit)) {
                    if (ReifiedIterableMembers.scalar(argument, unit) == null
                            && !(argument.resolveAliases().getDeclaration() instanceof TypeParameter open
                                && upstreamNonemptyVariable(open, unit)))
                        reject(c, "Generic nonempty Iterable helpers require Character or Integer elements");
                } else if (!numericFunction(function) || !nativeType(argument)) {
                    validateGenericArgument(argument, c);
                }
            }
        }
        orderingActual(function, required(member.getTarget()).getTypeArgumentList(), c);
        if(ordering(function)) {
            var actual=member.getTarget().getTypeArgumentList().getFirst();
            for(var a:c.getPositionalArgumentList().getPositionalArguments())
                if(!((Tree.ListedArgument)a).getExpression().getTypeModel().isExactly(actual)) reject(a,"Ordering arguments require the exact concrete self type");
            var extremum = historicalExtremum(function, actual, args, c);
            if (extremum != null) return extremum;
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
            raw = new DirectCall(result, bind(d), args, loc(c));
        } else {
            var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
            for (int i = 0; i < args.size(); i++) supplied.put(formals.get(i), args.get(i));
            raw = completeCall(c, result, d, formals, supplied);
        }
        if (raw instanceof RuntimeCall && !statement) return boundary(raw, scalar(c.getTypeModel(), c), c);
        if (!statement && !function.isDeclaredVoid() && result instanceof Variable) {
            var kind = upstreamNonemptyScalar(function.getType(), c.getTypeModel());
            if (kind != null) return linkedBoxedRead(raw, kind, c);
        }
        return function.isDeclaredVoid() || statement || result == NonReturning.INSTANCE ? raw : adapt(raw, c.getTypeModel(), c);
    }

    private Expr historicalExtremum(org.eclipse.ceylon.model.typechecker.model.Function method,
            Type actual, List<Expr> args, Node site) {
        if (!upstreamRuntime || args.size() != 2 || method != unit.getLanguageModuleDeclaration(method.getName()))
            return null;
        var owner = switch (method.getName()) {
            case "smallest" -> LanguageRuntime.SMALLEST;
            case "largest" -> LanguageRuntime.LARGEST;
            default -> null;
        };
        if (owner == null) return null;
        var slot = new Reference(LanguageRuntime.COMPARABLE);
        var descriptor = CheckedLibraryExports.descriptor(List.of(NominalDescriptor.TYPE, slot, slot), slot);
        if (!upstreamScalarMembers.containsStatic(owner, method.getName(), descriptor)) return null;
        var result = scalar(actual, site);
        var resultClass = numeric(result) ? publicNumericBox(result) : (Reference) result;
        var operands = new ArrayList<Expr>();
        operands.add(new NominalDescriptor(resultClass.binding(), loc(site)));
        for (var value : args) operands.add(publicProtocolArgument(value, slot, site));
        return boundary(new CastExpr(Kind.ERASED,
                new RuntimeCall(slot, owner, method.getName(), operands, loc(site)), loc(site)), result, site);
    }

    private Expr appliedFunctionCall(Tree.InvocationExpression call, Tree.BaseMemberExpression member, boolean statement) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var target = required(member.getTarget());
        var arguments = target.getTypeArgumentList().stream().map(this::specializedType).map(Type::resolveAliases).toList();
        var application = functionApplication(method, arguments, call);
        var formals = method.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null || written.size() != formals.size()) reject(call, "Applied functions require all checked arguments");
        var operands = new Expr[formals.size()];
        var prelude = new ArrayList<Statement>();
        boolean named = call.getNamedArgumentList() != null;
        for (var entry : written.entrySet()) {
            var formal = entry.getKey();
            var expression = entry.getValue();
            var expected = specializedType(target.getTypedParameter(formal).getFullType());
            var actual = specializedType(expression.getTypeModel());
            exactStreams(expression, expected, expression);
            var kind = appliedFunctionParameter(formal, expected, expression);
            var value = kind instanceof Callable callback ? constructorReference(ungroup(expression), expected, callback) : null;
            if (value == null) value = ungroup(expression) instanceof Tree.FunctionArgument lambda && kind instanceof Callable callback
                    && unit.getCallableReturnType(actual).isSubtypeOf(unit.getNullType())
                    ? lambda(lambda, callback, true) : valueExpr(expression, kind);
            value = upstreamEmptyBoundary(value, expression, kind);
            value = upstreamIterableArgument(value, expression, kind, expected);
            value = iterationValue(value, kind, actual, expected, expression);
            if (value.type() instanceof Callable && kind instanceof Callable && actual.isSubtypeOf(expected))
                value = boundary(value, kind, expression);
            if (value.type() != NonReturning.INSTANCE) {
                consume(value, kind, expression);
                value = boundary(value, kind, expression);
            }
            operands[formals.indexOf(formal)] = named ? snapshotArgument(value, prelude) : value;
        }
        var result = method.isDeclaredVoid() ? Kind.VOID : scalar(specializedType(target.getType()), call);
        if (!statement && result == Kind.VOID) reject(call, "Void call is only supported as a statement");
        application.uses().add(new AppliedFunctionUse(current, call, currentApplication));
        var invocation = new DirectCall(result, application.binding(), List.of(operands), loc(call));
        return prelude.isEmpty() ? invocation : region(prelude, invocation, call);
    }
    private Expr directArgument(Tree.Expression expression, org.eclipse.ceylon.model.typechecker.model.Parameter formal,
            Tree.BaseMemberExpression member) {
        if (formal != null && entryConstructorParameter(formal))
            return entryConstructorArgument(expression, member.getTarget().getTypedParameter(formal).getFullType());
        if (formal != null && entryMemberParameter(formal))
            return entryMemberArgument(expression, member.getTarget().getTypedParameter(formal).getFullType());
        if (formal != null && ungroup(expression) instanceof Tree.BaseTypeExpression) {
            var expected = specializedType(member.getTarget().getTypedParameter(formal).getFullType());
            if (expected.resolveAliases().getDeclaration() == unit.getCallableDeclaration()) {
                var constructor = constructorReference(ungroup(expression), expected, callable(expected.resolveAliases(), expression));
                if (constructor != null) return constructor;
            }
        }
        return valueForParameter(expression, formal);
    }

    private Expr valueForParameter(Tree.Expression expression, org.eclipse.ceylon.model.typechecker.model.Parameter formal) {
        return lowerValue(expression, upstreamApplication() && formal != null && publicStringSequence(parameterType(formal), unit)
                ? UpstreamIteration.STRING_SEQUENCE : null);
    }
    private Expr integerVariadicCall(Tree.InvocationExpression call, Tree.BaseMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function function, int prefixSize,
            Tree.SpreadArgument spread, boolean statement) {
        var formals = function.getFirstParameterList().getParameters();
        boolean publicTail = false;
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
        Expr terminal;
        terminal = spread == null ? null : tupleTerminal(spread.getExpression());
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
        if (parameter.equals(UpstreamIteration.PUBLIC_SEQUENTIAL)) {
            exactStreams(expression, formal.getType(), expression);
            value = upstreamEmptyBoundary(value, expression, parameter);
            consume(value, parameter, expression);
            return value;
        }
        if (parameter == Identity.IDENTIFIABLE && !expression.getTypeModel().isSubtypeOf(unit.getIdentifiableType()))
            reject(expression, "Identity argument lacks checked Identifiable subtype proof");
        var applied = required(member.getTarget()).getTypedParameter(formal).getFullType();
        if (publicIterationFormals.containsKey(formal.getModel()) && parameter instanceof Callable) {
            if (!expression.getTypeModel().isExactly(applied))
                reject(expression, "Public callable transport requires its exact checked signature");
            return boundary(value, parameter, expression);
        }
        if (!sourceLibrary && upstreamApplication()
                && openUpstreamNonemptyElement(parameterType(formal), unit) != null) {
            if (!nativeIterableReceiver(value) || !expression.getTypeModel().isSubtypeOf(applied))
                reject(expression, "Generic nonempty Iterable arguments require the checked public Iterable carrier");
            return publicIterable(value, expression);
        }
        value = upstreamEmptyBoundary(value, expression, parameter);
        value = upstreamIterableArgument(value, expression, parameter, applied);
        value = iterationValue(value, parameter, expression.getTypeModel(), applied, expression);
        value = stockSequenceBoundary(value, parameter, expression);
        if (upstreamRuntime && UpstreamIteration.PUBLIC_ITERABLE.equals(parameter)
                && nativeIterableReceiver(value) && expression.getTypeModel().isSubtypeOf(applied))
            return publicIterable(value, expression);
        if (publicIterationFormals.get(formal.getModel()) == UpstreamIteration.PUBLIC_ITERABLE)
            reject(expression, "Public Iterable arguments require a checked Integer element carrier");
        exactStreams(expression, applied, site);
        var expected = parameter == Identity.IDENTIFIABLE || parameter instanceof CaughtFailure
                || entryConstructorParameter(formal) || entryMemberParameter(formal)
                ? parameter : appliedParameter(formal, applied, site);
        consume(value, expected, site);
        if (parameter instanceof Variable && upstreamNonemptyScalar(parameterType(formal), applied) != null)
            return new CastExpr(parameter, upstreamObjectValue(value, site), loc(site));
        return boundary(value, parameter, site);
    }

    private Expr namedApplicationCall(Tree.InvocationExpression call, boolean statement) {
        if (!(call.getPrimary() instanceof Tree.BaseMemberExpression))
            reject(call, "Named arguments require a direct ordinary top-level application function");
        var member = (Tree.BaseMemberExpression)call.getPrimary();
        if (!(member.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function))
            reject(call, "Named arguments require a direct ordinary top-level application function");
        var function = (org.eclipse.ceylon.model.typechecker.model.Function)member.getDeclaration();
        boolean checkedOrdering = upstreamRuntime && functions.contains(function) && ordering(function);
        if (!ordinaryApplicationFunctions.contains(function) && !checkedOrdering)
            reject(call, "Named arguments require a direct ordinary top-level application function");
        if (checkedOrdering) orderingActual(function, required(member.getTarget()).getTypeArgumentList(), call);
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
            if (checkedOrdering && !expression.getTypeModel().isExactly(member.getTarget().getTypeArgumentList().getFirst()))
                reject(argument, "Ordering arguments require the exact concrete self type");
            var value = directArgument(expression, formal, member);
            supplied.put(formal, checkDirectArgument(value, expression, formal, member, argument));
        }
        Kind result = functionResult(function, 1, call);
        if (!statement && result == Kind.VOID) reject(call, "Void call is only supported as a statement");
        var raw = completeCall(call, result, function, formals, supplied);
        return function.isDeclaredVoid() || statement ? raw : adapt(raw, call.getTypeModel(), call);
    }

    private Expr defaultedReference(Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function target) {
        var formals = target.getFirstParameterList().getParameters();
        var signature = defaultedSignature(member, target, formals);
        return finiteClosure(signature, null, (receiver, inputs) -> {
            var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
            for (int i = 0; i < inputs.size(); i++) {
                var formal = formals.get(i);
                supplied.put(formal, boundary(inputs.get(i), parameterKind(formal, member), member));
            }
            return completeCall(member, functionResult(target, 1, member), target, formals, supplied);
        }, member);
    }

    private Callable defaultedSignature(Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function target,
            List<org.eclipse.ceylon.model.typechecker.model.Parameter> defaults) {
        var type = member.getTypeModel();
        var tuple = unit.getCallableTuple(type);
        var inputs = unit.getCallableArgumentTypes(type);
        var minimum = unit.getCallableRequiredParamCount(type);
        var formals = target.getFirstParameterList().getParameters();
        if (member.getTarget() == null || member.getTarget().getDeclaration() != target
                || !member.getTarget().getFullType().isExactly(type) || tuple == null || unit.isCallableVariadic(type)
                || minimum >= inputs.size() || unit.getTupleMaximumLength(tuple) != inputs.size()
                || inputs.size() != formals.size() || inputs.size() != defaults.size())
            reject(member, "Defaulted references require their exact checked finite signature");
        for (int i = 0; i < inputs.size(); i++) {
            var formal = formals.get(i);
            var applied = member.getTarget().getTypedParameter(formal).getFullType();
            if (formal.isSequenced() || defaults.get(i).isDefaulted() != (i >= minimum) || !applied.isExactly(inputs.get(i)))
                reject(member, "Defaulted references require a required prefix and checked trailing defaults");
        }
        var result = target.isDeclaredVoid() ? new Logical(Kind.VOID, List.of()) : closed(unit.getCallableReturnType(type), member);
        var parameters = inputs.stream().map(input -> closed(input, member)).toList();
        return signature(result, parameters, minimum, member);
    }

    private Expr scopedSequenceInvocation(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (!method.getTypeParameters().isEmpty())
            memberActuals(method, member.getTarget().getTypeArgumentList(), call);
        var source = receiver(member);
        var expression = CheckedArguments.single(call);
        if (expression == null) reject(call, "Sequence invocation requires its one checked argument");
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var type = member.getTarget().getTypedParameter(formal).getFullType();
        exactStreams(expression, type, expression);
        var carrier = scalar(type, expression);
        var input = expr(expression);
        consume(input, carrier, expression);
        var raw = new MemberCall(memberResult(method, call), source, memberBinding(method),
                List.of(boundary(input, carrier, expression)), loc(call));
        return adapt(raw, call.getTypeModel(), call);
    }

    private org.eclipse.ceylon.model.typechecker.model.Function checkedSequenceComposition(VerifiedSequences verified,
            Tree.QualifiedMemberExpression access) {
        if (verified == null || !ReifiedIterableMembers.direct(access) || access.getTarget() == null
                || sequenceShape(access.getPrimary().getTypeModel(), verified) == null
                || !(access.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function member)) return null;
        var slot = member.getRefinedDeclaration();
        var owner = verified.sequence().declaration();
        var actual = owner.getMember(slot.getName(), null, false);
        if (!(actual instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                || method.getContainer() != owner || method.getRefinedDeclaration() != slot || method.isFormal()
                || method.getTypeParameters().size() != 1 || method.getParameterLists().size() != 1) return null;
        var parameters = method.getFirstParameterList().getParameters();
        var argument = method.getTypeParameters().getFirst().getType();
        if (parameters.size() != 1 || parameters.getFirst().isDefaulted() || parameters.getFirst().isSequenced()
                || !parameterType(parameters.getFirst()).isExactly(method.getUnit().getSequentialType(argument))) return null;
        var result = sequenceShape(method.getType(), verified);
        var element = owner.getTypeParameters().getFirst().getType();
        return result != null && result.absence() == StreamAbsence.NONEMPTY
                && result.element().isExactly(ModelUtil.union(List.of(element, argument), method.getUnit())) ? method : null;
    }

    private org.eclipse.ceylon.model.typechecker.model.Function checkedSequenceAggregate(VerifiedSequences verified,
            Tree.QualifiedMemberExpression access) {
        if (verified == null || !ReifiedIterableMembers.direct(access) || access.getTarget() == null
                || !(access.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function member)
                || sequenceShape(access.getPrimary().getTypeModel(), verified) == null
                || sequencePair(access.getTarget().getType(), access.getUnit()) == null) return null;
        var slot = member.getRefinedDeclaration();
        var owner = verified.sequence().declaration();
        var actual = owner.getMember(slot.getName(), null, false);
        if (!(actual instanceof org.eclipse.ceylon.model.typechecker.model.Function body)
                || body.getContainer() != owner || actual.getRefinedDeclaration() != slot || body.isFormal()
                || sequencePair(body.getType(), body.getUnit()) == null
                || !integerBounds(body, owner.getType())) return null;
        return body;
    }

    private boolean checkedSequenceSlice(Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        return ReifiedIterableMembers.direct(member)
                && (checkedSequenceViews.contains(member) || privateArraySequenceReceivers.contains(member.getPrimary())
                    && materializedSequenceSlots.contains(method.getRefinedDeclaration()))
                && integerBounds(method, member.getPrimary().getTypeModel());
    }

    private Expr sliceCall(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member, Expr receiver) {
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var formal = method.getFirstParameterList().getParameters();
        var arguments = CheckedArguments.written(call, formal);
        if (arguments == null || arguments.size() != formal.size())
            reject(call, "Native Array operation requires checked position arguments");
        var prelude = new ArrayList<Statement>();
        var source = snapshotArgument(receiver, prelude);
        var operands = new Expr[formal.size()];
        arguments.forEach((parameter, expression) -> {
            var operand = expr(expression);
            consume(operand, Kind.INTEGER, expression);
            operands[formal.indexOf(parameter)] = snapshotArgument(operand, prelude);
        });
        var supplied = List.of(operands);
        var result = checkedArraySlice(method) ? nativeArraySlice(method, source, supplied, call)
                : arraySequenceSlice(method, source, supplied, call);
        return region(prelude, result, call);
    }

    private Expr arraySequenceSlice(org.eclipse.ceylon.model.typechecker.model.Function method, Expr source,
            List<Expr> positions, Node site) {
        var slot = method.getRefinedDeclaration();
        if (!materializedSequenceSlots.contains(slot) && !resolvedSequenceViews.containsKey(slot)
                || !sequenceContracts.containsKey(slot) || !members.contains(slot))
            reject(site, "Sequence slicing requires its checked executable refinement");
        var receiver = sequenceSlotCarrier(slot);
        return new MemberCall(SEQUENTIAL, new CastExpr(receiver, source, loc(site)),
                memberBinding(slot), positions, loc(site));
    }

    private Expr nativeArraySlice(org.eclipse.ceylon.model.typechecker.model.Function method, Expr source,
            List<Expr> positions, Node site) {
        if (!source.type().equals(PUBLIC_LIST)) consume(source, ARRAY, site);
        var operands = new ArrayList<Expr>();
        for (int i = 0; i < positions.size(); i++) {
            var position = positions.get(i);
            operands.add(method.getName().equals("measure") && i == 1 ? position
                    : new RuntimeCall(publicNumericBox(Kind.INTEGER), LanguageRuntime.INTEGER, "instance",
                            List.of(position), loc(site)));
        }
        return new RuntimeMemberCall(source.type(), source, method.getName(), operands, loc(site));
    }

    private boolean checkedSequenceOrdering(Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        return orderingContract(method) != null
                && (rangeOrderReceivers.contains(member.getPrimary()) || privateArraySequenceReceivers.contains(member.getPrimary())
                    && materializedSequenceSlots.contains(method.getRefinedDeclaration()));
    }

    private Expr materializedSequenceCallback(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        var source = expr(member.getPrimary());
        var site = CheckedArguments.single(call);
        if (site == null) reject(call, "Sequence ordering requires a checked callback");
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var applied = member.getTarget().getTypedParameter(formal).getFullType();
        var expected = scalar(applied, site);
        Expr supplied;
        if (expected instanceof Callable signature && unit.getCallableArgumentTypes(applied).stream().allMatch(Type::isNothing))
            supplied = discardedCallbackArgument(call, signature);
        else {
            supplied = ungroup(site) instanceof Tree.FunctionArgument lambda && expected instanceof Callable callable
                    ? lambda(lambda, callable, false) : expr(site);
            if (orderingContract(method) == null || !compatibleSortCallback(site, applied))
                consume(supplied, expected, site);
        }
        return checkedSequenceCallbackInvocation(member, method, source, supplied, call);
    }

    private Expr checkedSequenceCallbackInvocation(Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method, Expr source, Expr supplied, Node site) {
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var applied = member.getTarget().getTypedParameter(formal).getFullType();
        var slot = method.getRefinedDeclaration();
        var body = sequenceContracts.get(slot);
        boolean rangeOrder = rangeOrderReceivers.contains(member.getPrimary());
        if (rangeOrder) {
            var sequence = sequences.sequence().declaration();
            body = (TypedDeclaration) sequence.getMember(slot.getName(), null, false);
        }
        if (!(body instanceof org.eclipse.ceylon.model.typechecker.model.Function contract) || !members.contains(slot))
            reject(site, "Sequence ordering requires the checked executable refinement");
        var contextual = (org.eclipse.ceylon.model.typechecker.model.Function) body;
        var raw = contextual.getFirstParameterList().getParameters().getFirst();
        var operand = checkedCallableOperand(supplied, parameterKind(raw, site), parameterType(raw), applied, site);
        var carrier = sequenceSlotCarrier(slot);
        return new MemberCall(SEQUENTIAL, new CastExpr(carrier, source, loc(member)),
                memberBinding(slot), List.of(operand), loc(site));
    }

    private Expr nativeArrayOrdering(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        var source = expr(member.getPrimary());
        var result = new RuntimeMemberCall(method.isDeclaredVoid() ? Kind.VOID : UpstreamIteration.PUBLIC_SEQUENTIAL,
                source, method.getName(), List.of(orderingCallback(call, member, method)), loc(call));
        return method.isDeclaredVoid() ? result : arraySequenceResult(result, call);
    }

    private Expr orderingCallback(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        var site = CheckedArguments.single(call);
        if (site == null) reject(call, "Array ordering requires a checked callback");
        var parameter = method.getFirstParameterList().getParameters().getFirst();
        var context = member.getTarget().getTypedParameter(parameter).getFullType();
        if (!(scalar(context, site) instanceof Callable)) reject(site, "Array ordering requires a fixed callable");
        var callable = (Callable) scalar(context, site);
        var supplied = ungroup(site) instanceof Tree.FunctionArgument lambda ? lambda(lambda, callable, false) : expr(site);
        if (!compatibleSortCallback(site, context)) consume(supplied, callable, site);
        return arrayCallback((Callable) supplied.type(), supplied, site);
    }

    private Expr nativeListProjection(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var source = expr(member.getPrimary());
        boolean empty = emptySequenceType(member.getPrimary().getTypeModel(), sequences);
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var input = CheckedArguments.single(call);
        if (input == null) reject(call, "List projection requires its checked callback");
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var applied = member.getTarget().getTypedParameter(formal).getFullType();
        var expected = scalar(empty ? input.getTypeModel() : applied, input);
        var supplied = ungroup(input) instanceof Tree.FunctionArgument lambda && expected instanceof Callable callable
                ? lambda(lambda, callable, true) : expr(input);
        consume(supplied, expected, input);
        if (!empty) {
            var element = sequenceShape(call.getTypeModel()).element();
            return stockListProjection(source, supplied, (Callable) expected, element, call, input);
        }
        var slot = root(method);
        var operand = checkedCallableOperand(supplied, memberParameterKind(method, 0, input),
                parameterType(slot instanceof org.eclipse.ceylon.model.typechecker.model.Function root
                        ? root.getFirstParameterList().getParameters().getFirst() : formal), applied, input);
        var receiver = new CastExpr(EMPTY_SEQUENCE, source, loc(member));
        return new MemberCall(SEQUENTIAL, receiver, memberBinding(method), List.of(operand), loc(call));
    }

    private Expr stockListProjection(Expr source, Expr supplied, Callable expected, Type element,
            Tree.InvocationExpression call, Tree.Term input) {
        var prelude = new ArrayList<Statement>();
        var descriptor = knownElementDescriptor(element, call);
        if (descriptor == null) {
            source = snapshotArgument(source, prelude);
            supplied = snapshotArgument(supplied, prelude);
            descriptor = callbackElementDescriptor(supplied, input);
        }
        var projection = new RuntimeMemberCall(UpstreamIteration.PUBLIC_SEQUENTIAL, source, "collect",
                List.of(descriptor, arrayCallback(expected, supplied, input)), loc(call));
        var result = arraySequenceResult(projection, call);
        return prelude.isEmpty() ? result : region(prelude, result, call);
    }

    private Expr nativeArrayPredicate(Tree.InvocationExpression call, Tree.QualifiedMemberExpression member) {
        var source = expr(member.getPrimary());
        var site = CheckedArguments.single(call);
        if (site == null) reject(call, "Array predicate requires a checked callback");
        var method = (org.eclipse.ceylon.model.typechecker.model.Function) member.getDeclaration();
        var formal = method.getFirstParameterList().getParameters().getFirst();
        var type = member.getTarget().getTypedParameter(formal).getFullType();
        if (!(scalar(type, site) instanceof Callable)) reject(site, "Array predicate requires a fixed callable");
        var callable = (Callable) scalar(type, site);
        var supplied = ungroup(site) instanceof Tree.FunctionArgument lambda ? lambda(lambda, callable, false) : expr(site);
        consume(supplied, callable, site);
        var adapter = arrayCallback(callable, supplied, site);
        var result = new RuntimeMemberCall(Kind.ERASED, source, method.getName(), List.of(adapter), loc(call));
        return sequenceValueBoundary(result, scalar(call.getTypeModel(), call), call);
    }

    private Expr arrayCallback(Callable callable, Expr value, Tree.Term site) {
        if (UpstreamCallable.accepts(callable)) return value;
        var runtime = UpstreamCallable.fixed(callable);
        return finiteClosure(runtime, value, (captured, inputs) -> indirectCall(callable, captured, inputs, site), site);
    }

    private Expr arraySequenceResult(Expr value, Node site) {
        var at = loc(site);
        var prelude = new ArrayList<Statement>();
        var sequence = snapshotArgument(value, prelude);
        var empty = new RuntimeMemberCall(Kind.BOOLEAN, sequence, "getEmpty", List.of(), at);
        var owner = required(references.get(sequences.arraySequence().declaration()));
        var wrapped = new CastExpr(SEQUENTIAL, new ConstructExpr(owner, owner.binding(), List.of(sequence), at), at);
        return region(prelude, new SelectExpr(SEQUENTIAL, empty, emptySequence(site), wrapped, at), site);
    }

    private Expr stockSequenceBoundary(Expr value, Kind target, Node site) {
        return arraySequenceStorage && SEQUENTIAL.equals(target)
                && UpstreamIteration.PUBLIC_SEQUENTIAL.equals(value.type()) ? arraySequenceResult(value, site) : value;
    }

    private Expr arrayCursor(Expr cursor, Kind target, Type actual, Node site) {
        var adapted = iterationValue(cursor, target, actual, actual, site);
        if (adapted.type().equals(target)) return adapted;
        var bridge = iterationBridge(new IterationBridgeKey(false, true, false, Kind.ERASED));
        return new RuntimeCall(target, CeylonJvmCompiler.MAIN_CLASS, bridge.binding(), List.of(cursor), loc(site));
    }

    private Expr finiteClosure(Callable signature, Expr receiver,
            java.util.function.BiFunction<Expr, List<Expr>, Expr> invoke, Tree.Term site) {
        var bodies = new ArrayList<Function>();
        var at = loc(site);
        var captured = receiver == null ? null : new LocalRead(receiver.type(), "$receiver", at);
        var result = signature.result().carrier();
        for (int arity = signature.requiredArity(); arity <= signature.parameters().size(); arity++) {
            var args = new ArrayList<Parameter>();
            var inputs = new ArrayList<Expr>();
            for (int i = 0; i < arity; i++) {
                var name = "$arg" + i;
                var kind = signature.parameters().get(i).carrier();
                args.add(new Parameter(kind, name));
                inputs.add(new LocalRead(kind, name, at));
            }
            var value = boundary(invoke.apply(captured, inputs), result, site);
            var statement = stmt(result == Kind.VOID ? "eval" : "return", null, null, value, List.of(), List.of(), site);
            bodies.add(new Function("$invoke", result, args, List.of(statement), at));
        }
        var name = "$closure" + nextClosure++;
        var full = bodies.removeLast();
        var captures = receiver == null ? List.<Parameter>of() : List.of(new Parameter(receiver.type(), "$receiver"));
        closures.add(new Closure(name, signature, captures, full, false, at, null, bodies));
        return new ConstructExpr(signature, name, receiver == null ? List.of() : List.of(receiver), at);
    }

    private org.eclipse.ceylon.model.typechecker.model.Function memberDefaultRoot(
            org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (sourceLibrary || !members.contains(method) || !method.isShared()
                || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || !(root(method) instanceof org.eclipse.ceylon.model.typechecker.model.Function original)) return null;
        if (!original.isFormal() && !original.isDefault()) return null;
        var formals = original.getFirstParameterList().getParameters();
        return formals.stream().anyMatch(p -> p.isDefaulted()) && formals.stream().noneMatch(p -> p.isSequenced())
                ? original : null;
    }

    private Expr defaultedMemberCall(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method, Expr receiver, boolean statement) {
        var defaultRoot = required(memberDefaultRoot(method));
        var formals = method.getFirstParameterList().getParameters();
        var defaults = defaultRoot.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null) reject(call, "Defaulted methods require checked specified or listed arguments");
        var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var argument : written.entrySet()) {
            var formal = argument.getKey();
            var source = argument.getValue();
            var applied = member.getTarget().getTypedParameter(formal).getFullType();
            exactStreams(source, applied, source);
            var value = valueForParameter(source, formal);
            consume(value, appliedParameter(formal, applied, source), source);
            var original = defaults.get(formals.indexOf(formal));
            supplied.put(original, defaultedMemberOperand(value, defaultRoot, original, source));
        }
        var result = memberResult(method, call);
        if (result == Kind.VOID && !statement) reject(call, "Void call is only supported as a statement");
        var value = completeMemberCall(call, method, defaultRoot, receiver, supplied);
        return statement ? value : adapt(value, call.getTypeModel(), call);
    }

    private PublishedProtocols.Slot publishedProtocolSlot(Declaration member) {
        if (publishedProtocols == null) return null;
        var selected = publishedProtocols.slot(member);
        return selected != null ? selected : publishedProtocols.slot(PublishedProtocols.root(member));
    }

    private List<VerifiedRuntimeObjects> detachedRuntimeObjects;

    private Expr detachedNativeProperty(Tree.QualifiedMemberExpression read) {
        if (!(read.getPrimary() instanceof Tree.BaseMemberExpression primary)
                || !(primary.getDeclaration() instanceof Value object) || !object.isNative() || !object.isToplevel()
                || !(read.getDeclaration() instanceof Value field) || !field.isNative()
                || !(read.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var root = object.isNativeImplementation() ? ModelUtil.getNativeHeader(object) : object;
        var origin = VerifiedRuntimeObjects.Source.values();
        if (java.util.Arrays.stream(origin).noneMatch(source -> unit.getLanguageModuleDeclaration(source.declaration()) == root))
            return null;
        if (detachedRuntimeObjects == null)
            detachedRuntimeObjects = VerifiedLanguageSlice.checkWithRuntimeObjects(
                    ScalarLowering.class.getClassLoader()::getResourceAsStream).runtimeObjects();
        var fieldHeader = field.isNativeImplementation() ? ModelUtil.getNativeHeader(field) : field;
        for (var certificate : detachedRuntimeObjects) for (var property : certificate.properties()) {
            var checked = property.getDeclarationModel();
            var original = checked.isNativeImplementation() ? ModelUtil.getNativeHeader(checked) : checked;
            if (!original.getQualifiedNameString().equals(fieldHeader.getQualifiedNameString())) continue;
            if (!(property.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression lazy)
                    || !(ungroup(lazy.getExpression()) instanceof Tree.QualifiedMemberExpression platform)
                    || !(certificate.platform().get(platform.getDeclaration()) instanceof org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member target)
                    || !target.isStatic() || !target.field()) return null;
            var savedUnit = unit;
            var savedSource = current;
            try {
                current = certificate.unit();
                unit = current.compilationUnit().getUnit();
                return platformAccess(platform, target, List.of(), platform.getTypeModel());
            } finally {
                current = savedSource;
                unit = savedUnit;
            }
        }
        return null;
    }

    private org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member platformMember(Tree.StaticMemberOrTypeExpression member) {
        var target = publishedPlatform.get(member.getDeclaration());
        if (target == null) return null;
        if (member instanceof Tree.BaseMemberExpression) return target.isStatic() ? target : null;
        if (!(member instanceof Tree.QualifiedMemberExpression qualified)
                || !(qualified.getMemberOperator() instanceof Tree.MemberOp)) return null;
        if (!target.isStatic()) return qualified.getStaticMethodReference() ? null : target;
        return qualified.getStaticMethodReference() && qualified.getPrimary() instanceof Tree.BaseTypeExpression qualifier
                && qualifier.getDeclaration() == member.getDeclaration().getContainer() ? target : null;
    }

    private Expr platformAccess(Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member target, List<Tree.Expression> arguments, Type result) {
        Expr receiver = null;
        if (!target.isStatic()) {
            receiver = expr(((Tree.QualifiedMemberExpression) member).getPrimary());
            if (!receiver.type().equals(new Reference(target.key().owner())))
                reject(member, "Checked Java platform receiver has no matching published carrier");
        }
        var values = new ArrayList<Expr>();
        for (int i = 0; i < arguments.size(); i++) {
            var argument = arguments.get(i);
            var value = expr(argument);
            var parameter = platformCarrier(target.parameterTypes().get(i), argument);
            if (parameter == Kind.ERASED && (value.type() instanceof Reference || value.type() == Identity.IDENTIFIABLE
                    || value.type() == Kind.NULL || value.type() == Kind.ERASED))
                values.add(value);
            else {
                consume(value, parameter, argument);
                values.add(boundary(value, parameter, argument));
            }
        }
        var physical = platformCarrier(target.resultType(), member);
        var kind = physical instanceof Reference nominal && result.getDeclaration().isJava()
                && result.getDeclaration().getQualifiedNameString().replace("::", ".").equals(nominal.binding())
                ? physical : scalar(result, member);
        if (!kind.equals(physical))
            reject(member, "Checked Java platform result has no matching published carrier");
        return new PlatformAccess(kind, target, receiver, values, loc(member.getIdentifier()));
    }

    private Kind platformCarrier(String descriptor, Node site) {
        return switch (descriptor) {
            case "I", "J" -> Kind.INTEGER;
            case "D" -> Kind.FLOAT;
            case "Ljava/lang/Object;" -> Kind.ERASED;
            case "Ljava/lang/String;" -> Kind.STRING;
            default -> {
                if (descriptor.startsWith("L") && descriptor.endsWith(";"))
                    yield new Reference(descriptor.substring(1, descriptor.length() - 1).replace('/', '.'));
                reject(site, "No supported checked Java platform carrier for " + descriptor);
                throw new AssertionError();
            }
        };
    }

    private Expr publishedProtocolInvocation(PublishedProtocols.Slot slot, Expr receiver, List<Expr> inputs, Node site) {
        var cast = new CastExpr(new Reference(slot.owner()), receiver, loc(site));
        var result = slot.result();
        if (result.equals(new Reference(LanguageRuntime.COMPARISON))) {
            var comparison = references.get(unit.getLanguageModuleDeclaration("Comparison"));
            if (comparison != null) result = comparison;
        }
        var invocation = new RuntimeMemberCall(result, cast, slot.name(), inputs, loc(site));
        if (slot.result().equals(cast.type()) && !slot.reifiedResult()) return new CastExpr(Kind.ERASED, invocation, loc(site));
        return invocation;
    }

    private Expr publishedProtocolCall(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method, PublishedProtocols.Slot slot, boolean statement) {
        var formals = method.getFirstParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null || !slot.arities().contains(written.size())
                || !written.keySet().containsAll(formals.subList(0, written.size())))
            reject(call, "Public protocol calls require an authenticated positional signature");
        var prelude = new ArrayList<Statement>();
        var receiver = member instanceof Tree.QualifiedMemberExpression qualified ? receiver(qualified)
                : memberSelf(method, member);
        receiver = snapshotArgument(receiver, prelude);
        var values = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        for (var entry : written.entrySet()) {
            var formal = entry.getKey();
            var source = entry.getValue();
            var actual = member.getTarget().getTypedParameter(formal).getFullType();
            var value = valueForParameter(source, formal);
            consume(value, appliedParameter(formal, actual, source), source);
            var carrier = slot.arguments().get(formals.indexOf(formal));
            value = publicProtocolArgument(value, carrier, source);
            values.put(formal, snapshotArgument(value, prelude));
        }
        var inputs = new ArrayList<Expr>();
        if (slot.reifiedResult()) {
            var arguments = member.getTarget().getTypeArgumentList();
            if (arguments.size() != 1) reject(call, "Public projection requires one checked result type");
            inputs.add(publicTextDescriptor(arguments.getFirst(), call));
        }
        inputs.addAll(formals.subList(0, values.size()).stream().map(values::get).toList());
        var invocation = publishedProtocolInvocation(slot, receiver, inputs, call);
        return region(prelude, statement ? invocation : publishedProtocolResult(slot, invocation, call.getTypeModel(), call), call);
    }

    private Expr publicTextDescriptor(Type type, Node site) {
        var at = loc(site);
        var text = new NominalDescriptor(LanguageRuntime.STRING, at);
        if (type.isExactly(unit.getStringType())) return text;
        if (type.isExactly(unit.getOptionalType(unit.getStringType())))
            return new RuntimeCall(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "union",
                    List.of(text, new NominalDescriptor(LanguageRuntime.NULL, at)), at);
        reject(site, "Public projection requires a checked String or String? result");
        throw new AssertionError();
    }

    private Expr publishedProtocolResult(PublishedProtocols.Slot slot, Expr value, Type checked, Node site) {
        if (slot.owner().equals(LanguageRuntime.ITERATOR) && slot.name().equals("next")) {
            var result = scalar(checked, site);
            var converted = upstreamIteratorRead(value, result, site);
            if (converted != value) return converted;
        }
        if (slot.owner().equals(LanguageRuntime.ITERABLE) || slot.owner().equals(LanguageRuntime.LIST)
                || slot.owner().equals(LanguageRuntime.SEQUENTIAL) || slot.owner().equals(LanguageRuntime.SEQUENCE)) {
            var kind = scalar(checked, site);
            if (value.type() == Kind.ERASED && (kind == Kind.STRING || kind == Kind.NULLABLE_STRING)
                    || value.type().equals(new Reference(LanguageRuntime.INTEGER)) && kind == Kind.INTEGER)
                return linkedBoxedRead(value, kind, site);
        }
        return adapt(value, checked, site);
    }

    private Expr publicProtocolArgument(Expr value, Kind carrier, Node source) {
        if (numeric(value.type()) && carrier instanceof Reference) {
            var box = publicNumericBox(value.type());
            return new CastExpr(carrier, new RuntimeCall(box, box.binding(), "instance", List.of(value), loc(source)), loc(source));
        }
        if (value.type() instanceof Callable callback && callback.binding().equals(PUBLIC_UNARY_CALLABLE)
                && carrier.equals(new Reference(LanguageRuntime.CALLABLE))) return value;
        return boundary(value, carrier, source);
    }

    private Expr defaultedMemberReference(Tree.StaticMemberOrTypeExpression member,
            org.eclipse.ceylon.model.typechecker.model.Function method, Expr receiver) {
        var defaultRoot = required(memberDefaultRoot(method));
        var defaults = defaultRoot.getFirstParameterList().getParameters();
        var signature = defaultedSignature(member, method, defaults);
        return finiteClosure(signature, receiver, (captured, inputs) -> {
            var supplied = new LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
            for (int i = 0; i < inputs.size(); i++) {
                var formal = defaults.get(i);
                supplied.put(formal, defaultedMemberOperand(inputs.get(i), defaultRoot, formal, member));
            }
            return completeMemberCall(member, method, defaultRoot, captured, supplied);
        }, member);
    }

    private Expr defaultedMemberOperand(Expr value, org.eclipse.ceylon.model.typechecker.model.Function root,
            org.eclipse.ceylon.model.typechecker.model.Parameter formal, Node site) {
        if (!protocolMember(root)) return boundary(value, parameterKind(formal, site), site);
        if (nativeType(formal.getType())) return new CastExpr(Kind.ERASED, value, loc(site));
        return boundary(value, Kind.ERASED, site);
    }

    private Expr completeMemberCall(Tree.Term site, org.eclipse.ceylon.model.typechecker.model.Function method,
            org.eclipse.ceylon.model.typechecker.model.Function defaultRoot, Expr receiver,
            LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr> supplied) {
        var prelude = new ArrayList<Statement>();
        var captured = snapshotArgument(receiver, prelude);
        var formals = defaultRoot.getFirstParameterList().getParameters();
        return completeCall(site, formals, supplied, (formal, prior) -> {
            var value = new MemberCall(parameterKind(formal, site), captured, defaultBinding(formal), prior, loc(site));
            return defaultedMemberOperand(value, defaultRoot, formal, site);
        }, args -> new MemberCall(memberResult(method, site), captured, memberBinding(method), args, loc(site)), prelude);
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
        return completeCall(call, formals, supplied, defaultCall, invocation, new ArrayList<>());
    }

    private Expr completeCall(Tree.Term call, List<org.eclipse.ceylon.model.typechecker.model.Parameter> formals,
            LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr> supplied,
            java.util.function.BiFunction<org.eclipse.ceylon.model.typechecker.model.Parameter, List<Expr>, Expr> defaultCall,
            java.util.function.Function<List<Expr>, Expr> invocation, List<Statement> prelude) {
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
    private static boolean nativeDeclaration(Declaration declaration, Declaration header) {
        // Explicit aliases can resolve an overload of the same checked native header.
        return declaration != null && header != null && (declaration == header
                || declaration.isNativeImplementation() && ModelUtil.getNativeHeader(declaration) == header);
    }

    private Expr nativeTopLevel(Tree.InvocationExpression call, Tree.BaseMemberExpression member) {
        var target = member.getDeclaration();
        if (languageRuntime == null) {
            var requirement = VerifiedJvmLeaves.ownsHeader(target)
                    ? " requires the JVM-leaves language runtime JAR" : " requires an explicit language runtime JAR";
            reject(call, target.getName() + requirement);
        }
        var slot = languageRuntime.topLevels.resolve(target);
        if (slot == null) reject(call, "No public JVM binding for " + target.getQualifiedNameString());
        var arguments = CheckedArguments.written(call, ((org.eclipse.ceylon.model.typechecker.model.Function) target)
                .getFirstParameterList().getParameters());
        if (arguments == null) reject(call, "Expected the checked arguments of " + target.getName());
        var values = new ArrayList<Expr>();
        var prelude = new ArrayList<Statement>();
        var byParameter = new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Expr>();
        var formals = ((org.eclipse.ceylon.model.typechecker.model.Function) target).getFirstParameterList().getParameters();
        for (var supplied : arguments.entrySet()) {
            var site = supplied.getValue();
            var value = expr(site);
            var expected = slot.parameters().get(formals.indexOf(supplied.getKey()));
            if (expected == Kind.ERASED) {
                if (value.type() != Kind.NULL) value = upstreamObjectValue(value, site);
            } else value = boundary(value, expected, site);
            if (call.getNamedArgumentList() != null) value = snapshotArgument(value, prelude);
            byParameter.put(supplied.getKey(), value);
        }
        for (var formal : formals) values.add(byParameter.get(formal));
        var invocation = new RuntimeCall(slot.result(), slot.owner(), slot.member(), values, loc(call));
        return prelude.isEmpty() ? invocation : region(prelude, invocation, call);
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
        exactStreams(input, expected, argument);
        var value = expr(input);
        var at = loc(call);
        var element = specializedType(call.getTypeModel()).getTypeArgumentList().getFirst();
        var prelude = new ArrayList<Statement>();
        boolean publicSource = nativeIterableReceiver(value);
        Expr descriptor;
        if (element.getDeclaration() instanceof TypeParameter) {
            value = snapshotArgument(value, prelude);
            descriptor = publicSource ? runtimeElementDescriptor(value, call) : privateElementDescriptor(value, call);
            if (!publicSource) descriptor = snapshotArgument(descriptor, prelude);
        } else descriptor = arrayDescriptor(element, call);
        if (!publicSource) {
            var source = required(references.get(originalIterable));
            boolean privateList = input.getTypeModel().getSupertype(unit.getListDeclaration()) != null
                    && (value.type().equals(SEQUENTIAL) || value.type().equals(NONEMPTY_SEQUENCE)
                        || value.type().equals(INDEXED_LIST) || !indexedListRoots.isEmpty());
            if (!privateList) consume(value, source, argument);
            var box = arrayElementBox(element, call);
            var bridge = arrayInputs.computeIfAbsent(box, owner -> arrayInputBridge(source, owner));
            value = new RuntimeCall(UpstreamIteration.PUBLIC_ITERABLE, CeylonJvmCompiler.MAIN_CLASS,
                    bridge.binding(), List.of(value, descriptor), at);
        }
        var result = new ConstructExpr(ARRAY, ARRAY.binding(), List.of(descriptor, value), at);
        return prelude.isEmpty() ? result : region(prelude, result, call);
    }

    private ArrayInputBridge arrayInputBridge(Reference source, String box) {
        var lists = new ArrayList<Reference>();
        var size = originalIterable.getDirectMember("size", null, false);
        var indexed = originalIterable.getDirectMember("getFromFirst", null, false);
        if (memberRoots.containsKey(size) && memberRoots.containsKey(indexed)) {
            if (!indexedListRoots.isEmpty()) lists.add(INDEXED_LIST);
            else if (arraySequenceStorage && (emittedStreamSlot(indexed) || commonSequenceQueries.contains(indexed))
                    && (emittedStreamSlot(size) || commonSequenceQueries.contains(size)))
                lists.add(SEQUENTIAL);
        }
        Reference sequenceOwner = null;
        String sequenceListField = null;
        if (arraySequenceStorage && sequences.arraySequence().syntax() instanceof Tree.ClassDefinition sequence) {
            sequenceOwner = references.get(sequences.arraySequence().declaration());
            var initializer = sequence.getParameterList().getParameters().getFirst().getParameterModel().getModel();
            sequenceListField = "$field" + bind(initializer);
        }
        return new ArrayInputBridge("$arrayInput" + arrayInputs.size(), source,
                memberBinding(originalIterable.getDirectMember("iterator", null, false)),
                memberBinding(originalIterator.getDirectMember("next", null, false)),
                sequenceOwner, sequenceListField, lists, lists.isEmpty() ? null : memberBinding(size),
                lists.isEmpty() ? null : memberBinding(indexed), box);
    }

    private String arrayElementBox(Type element, Node site) {
        var checking = site.getUnit();
        if (element.getDeclaration() instanceof TypeParameter) return "java.lang.Object";
        var definite = checking.getDefiniteType(element);
        var kind = scalar(definite, site);
        if (kind == Kind.BOTTOM || kind == Kind.ERASED || kind instanceof UnionValue || kind instanceof Variable)
            return "java.lang.Object";
        if (kind == Kind.INTEGER || kind == Kind.FLOAT || kind == Kind.BYTE || kind == Kind.CHARACTER
                || kind == Kind.BOOLEAN || kind == Kind.STRING) return UpstreamCallable.box(kind);
        if (kind instanceof Reference) return "java.lang.Object";
        reject(site, "Array requires a reifiable checked element type");
        throw new AssertionError();
    }

    private Expr arrayDescriptor(Type element, Node site) {
        var at = loc(site);
        if (element.isNothing()) return new RuntimeField(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "NothingType", at);
        if (element.isExactly(unit.getNullType()))
            return new RuntimeField(NominalDescriptor.TYPE, LanguageRuntime.NULL, "$TypeDescriptor$", at);
        if (element.isUnion() && !booleanType(element)) {
            var parts = unionCases(element).stream().map(part -> arrayDescriptor(part, site)).toList();
            return new RuntimeCall(NominalDescriptor.TYPE, LanguageRuntime.TYPE_DESCRIPTOR, "union", parts, at);
        }
        if (element.getDeclaration() instanceof TypeParameter)
            reject(site, "Array requires a reifiable checked element type");
        var kind = scalar(element, site);
        if (kind.equals(OBJECT)) return new NominalDescriptor(UpstreamIteration.OBJECT_DESCRIPTOR_OWNER, at);
        if (kind instanceof Reference reference)
            return new NominalDescriptor(reference.binding(), element.getTypeArgumentList().stream()
                    .map(argument -> arrayDescriptor(argument, site)).toList(), at);
        return new RuntimeField(NominalDescriptor.TYPE, UpstreamCallable.box(kind), "$TypeDescriptor$", at);
    }

    private Expr privateElementDescriptor(Expr source, Node site) {
        return new MemberCall(NominalDescriptor.TYPE, source, SEQUENCE_ELEMENT_DESCRIPTOR, List.of(), loc(site));
    }

    private Expr runtimeElementDescriptor(Expr source, Node site) {
        var at = loc(site);
        var reified = new Reference("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType");
        var generic = new Reference(LanguageRuntime.TYPE_DESCRIPTOR + "$Generic");
        var type = new RuntimeMemberCall(NominalDescriptor.TYPE, new CastExpr(reified, source, at), "$getType$", List.of(), at);
        return new RuntimeMemberCall(NominalDescriptor.TYPE, new CastExpr(generic, type, at), "getTypeArgument",
                List.of(new CharacterLiteral(0, at)), at);
    }

    private Expr runtimeElementAdmitsNull(Expr source, Node site) {
        return new RuntimeMemberCall(Kind.BOOLEAN, runtimeElementDescriptor(source, site), "containsNull", List.of(), loc(site));
    }

    private Expr knownElementDescriptor(Type element, Node site) {
        if (element.getDeclaration() instanceof TypeParameter || element.isIntersection()) return null;
        if (element.isUnion() && unionCases(element).stream().anyMatch(type -> type.getDeclaration() instanceof TypeParameter))
            return null;
        return arrayDescriptor(element, site);
    }

    private Function elementDescriptorMethod(Expr descriptor, Node site) {
        return new Function(SEQUENCE_ELEMENT_DESCRIPTOR, NominalDescriptor.TYPE, List.of(),
                List.of(collectReturn(descriptor, site)), loc(site));
    }

    private boolean admitsNull(Type type) { return unit.getNullValueDeclaration().getType().isSubtypeOf(type); }
    private Type memberReceiverType(Node site) {
        return site instanceof Tree.QualifiedMemberExpression qualified ? qualified.getPrimary().getTypeModel()
                : memberInstance(site instanceof Tree.BaseMemberExpression member ? member.getDeclaration() : null).getType();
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
;
    }

    private boolean openEntryApplication(Type type) {
        if (!hasEntryOwner(type) || !type.getVarianceOverrides().isEmpty()) return false;
        var arguments = type.getTypeArgumentList();
        var checking = type.getDeclaration().getUnit();
        return arguments.getFirst().isExactly(checking.getIntegerType())
                && openIterableElement(arguments.getLast(), checking);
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
        if (!admittedEntry(type) && !openEntryApplication(type))
            reject(site, "Entry requires String->Integer or an Integer key with an Integer, String or String? item");
        entryUsed = true;
        return ENTRY_VALUE;
    }

    private Logical entryLogical(Type type, Node site) {
        return new Logical(entryKind(type, site),
                type.getTypeArgumentList().stream().map(argument -> closed(argument, site)).toList());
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

        return required(constructorReference(term, expected, entryConstructorSignature(expected, term)));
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
        return fixedClosure(signature, null, arguments ->
                entryMemberRead(qualifying, (Value) member.getDeclaration(), result, arguments.getFirst(), member), member);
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
        return newEntry(carrier, arguments, parameters, site);
    }

    private Expr newEntry(Reference carrier, List<Expr> fields, List<Type> arguments, Node site) {
        var operands = new ArrayList<Expr>();
        for (int i = 0; i < fields.size(); i++) {
            var field = fields.get(i);
            operands.add(numeric(field.type())
                    ? upstreamRuntime ? upstreamBoxedObject(field, site) : boundary(field, Kind.ERASED, site)
                    : eraseEntryField(field, site));
        }
        for (var argument : arguments)
            operands.add(elementNullabilityValue(argument, site, true));
        return new ConstructExpr(carrier, carrier.binding(), operands, loc(site));
    }

    private Expr eraseEntryField(Expr field, Node site) {
        var at = loc(site);
        if (!upstreamRuntime || field.type() != Kind.ERASED) return new CastExpr(Kind.ERASED, field, at);
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(field, prelude);
        var string = new CastExpr(Kind.ERASED, linkedBoxedRead(saved, Kind.STRING, site), at);
        var normalized = new SelectExpr(Kind.ERASED, new CaseTest(saved, PUBLIC_STRING, false, at), string, saved, at);
        return region(prelude, normalized, site);
    }

    private Expr entryRead(Tree.QualifiedMemberExpression member) {
        var receiverType = specializedType(member.getPrimary().getTypeModel()).resolveAliases();
        var receiver = expr(member.getPrimary());
        boolean upstream = PublicAppliedTypes.entry(receiver.type());
        if (upstream) {
            var model = unit.getEntryDeclaration();
            var declaration = member.getDeclaration();
            var name = declaration.getName();
            if (declaration != model.getDirectMember(name, null, false)
                    || !(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
                reject(member, "Expected checked public Entry getter");
            var getter = SourceLibrarySymbols.getter(name);
            if (!reifiedIterableMembers.binds(PublicAppliedTypes.ENTRY, declaration, getter, "()Ljava/lang/Object;"))
                reject(member, "Expected an erased public Entry getter");
            return linkedBoxedRead(new RuntimeMemberCall(Kind.ERASED, receiver, getter, List.of(), loc(member)),
                    scalar(member.getTypeModel(), member), member);
        }
        var carrier = entryKind(receiverType, member);
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference())
            reject(member, "Entry requires direct member reads");
        var declaration = member.getDeclaration();
        boolean pair = declaration == originalEntry.pair().getDeclarationModel();
        if (!pair && !entryStoredMember(declaration))
            reject(member, "Entry supports direct key, item and pair reads");
        consume(receiver, carrier, member);
        return entryMemberRead(receiverType, (Value) declaration, specializedType(member.getTypeModel()), receiver, member);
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
            entryPairUsed = true;
            return new MemberCall(FIXED_TUPLE, receiver, bind(declaration), List.of(), loc(site));
        }
        var semantic = scalar(result, site);
        Kind stored = Kind.ERASED;
        if (numeric(semantic)) {
            if (upstreamRuntime) stored = publicNumericBox(semantic);
        }
        return new MemberCall(semantic, receiver, bind(declaration), List.of(), loc(site), stored);
    }

    private ObjectType entryOwner() {
        var savedSource = current;
        var savedUnit = unit;
        current = originalEntry.unit();
        unit = current.compilationUnit().getUnit();
        libraryUnits.add(current);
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
                var kind = Kind.ERASED;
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
            for (var field : originalEntry.fields()) {
                var fieldState = fields.get(field.getDeclarationModel());
                var nullable = fieldState.field() + "$nullable";
                var at = fieldState.location();
                parameters.add(new Parameter(Kind.BOOLEAN, nullable));
                state.add(new State(nullable, Kind.BOOLEAN, false, at, null));
                initializer.add(new Statement("store", nullable, null, new LocalRead(Kind.BOOLEAN, nullable, at),
                        List.of(), List.of(), at));
            }
            var members = entryPairUsed ? List.of(entryPairGetter(fields)) : List.<Function>of();
            return new ObjectType(ENTRY_VALUE, false, false, null, List.of(), null, state, parameters, initializer,
                    members, StreamAbsence.NONE, loc(originalEntry.syntax()));
        } finally {
            current = savedSource;
            unit = savedUnit;
        }
    }

    private Function entryPairGetter(Map<Declaration, State> fields) {
        var pair = originalEntry.pair();
        var body = originalEntry.pairBody();
        var values = new ArrayList<Expr>();
        var nullable = new ArrayList<Expr>();
        for (var operand : body.getSequencedArgument().getPositionalArguments()) {
            var read = (Tree.BaseMemberExpression) ungroup(((Tree.ListedArgument) operand).getExpression());
            var field = required(fields.get(read.getDeclaration()));
            values.add(new FieldRead(field.type(), field.field(), loc(read)));
            nullable.add(new FieldRead(Kind.BOOLEAN, field.field() + "$nullable", loc(read)));
        }
        var value = new TupleExpr(values, nullable, null, loc(body));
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

    private boolean fixedCallableTuple(Type type, Unit unit) {
        if (!hasTupleOwner(type, unit)) return false;
        var resolved = type.resolveAliases();
        if (unit.isTupleLengthUnbounded(resolved)) return false;
        var positions = unit.getTupleElementTypes(resolved);
        return !positions.isEmpty() && resolved.isExactly(unit.getTupleType(positions, null, -1))
                && sequencePair(resolved, unit) == null && projectedStreamPair(resolved, unit) == null;
    }

    static Type fixedTupleCursorElement(Type type, Unit unit) {
        if (type == null) return null;
        var result = type.resolveAliases();
        if (!result.isUnion() || !(unit.getLanguageModuleDeclaration("Finished") instanceof ClassOrInterface finished)
                || result.getCaseTypes().stream().noneMatch(part -> part.getDeclaration() == finished)) return null;
        var payload = result.minus(finished.getType());
        var positions = fixedTuplePositions(payload, unit);
        return streamPairPositions(payload, unit) != null || positions.size() == 2
                && positions.stream().allMatch(position -> position.getDeclaration() instanceof TypeParameter) ? payload : null;
    }
    private static List<Type> streamPairPositions(Type type, Unit unit) {
        var positions = fixedTuplePositions(type, unit);
        if (positions.size() != 2) return null;
        if (positions.stream().allMatch(position -> openIterableElement(position, unit))) return positions;
        var integer = unit.getIntegerType();
        var optionalInteger = unit.getOptionalType(integer);
        return positions.stream().allMatch(position -> position.isExactly(integer) || position.isExactly(optionalInteger)
                || position.isExactly(unit.getStringType()) || nullableString(position, unit)) ? positions : null;
    }

    private static boolean openIterableElement(Type type, Unit unit) {
        return type.resolveAliases().getDeclaration() == unit.getIterableDeclaration().getTypeParameters().getFirst();
    }

    private static boolean openIterableTuple(Type type, Unit unit) {
        return fixedTuplePositions(type, unit).stream().anyMatch(position -> openIterableElement(position, unit));
    }

    private static List<Type> fixedTuplePositions(Type type, Unit unit) {
        if (!hasTupleOwner(type, unit)) return List.of();
        var resolved = type.resolveAliases();
        if (unit.isTupleLengthUnbounded(resolved)) return List.of();
        var positions = unit.getTupleElementTypes(resolved);
        return resolved.isExactly(unit.getTupleType(positions, null, -1)) ? positions : List.of();
    }
    private static boolean pairStreamType(Type type, Unit unit) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        var declaration = resolved.getDeclaration();
        if (declaration != unit.getIterableDeclaration() && declaration != unit.getIteratorDeclaration()) return false;
        var arguments = resolved.getTypeArgumentList();
        return !arguments.isEmpty() && streamPairPositions(arguments.getFirst(), unit) != null;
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
        return boundedIntegerElement(element, unit) || taggedTupleElement(element, unit)
                || element.getDeclaration() instanceof TypeParameter parameter
                    && parameter.getContainer() instanceof ClassOrInterface owner
                    && owner.inherits(unit.getSequenceDeclaration())
                    && element.isExactly(unit.getSequentialElementType(owner.getType().getSupertype(unit.getSequenceDeclaration())))
                ? element : null;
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
        return positions.stream().allMatch(position -> position.resolveAliases().getDeclaration() == originalIterable
                && closedProjectionStream(position, checking)) ? positions : null;
    }

    private void checkProjectedPairs(List<CheckedUnit> units, List<Tree.Term> roots) {
        var checking = originalIterable.getUnit();
        var uses = new SequenceViewUses.BoundedStreamUses(type -> closedProjectionStream(type, checking),
                Set.of(originalIterable.getDirectMember("iterator", null, false)),
                originalIterator.getDirectMember("next", null, false), member -> false, Set.of(),
                Set.of(), value -> false,
                "A projected stream in a Tuple requires traversal, direct iteration or a direct typed helper");
        var proof = new SequenceViewUses(uses, diagnostics);
        proof.allowAppliedFunctions(this::requiresAppliedFunction);
        proof.requireExactStreamTransport();
        proof.checkStreamPairs(units, roots, type -> projectedStreamPair(type, checking) != null);
    }

    private boolean closedProjectionStream(Type type, Unit checking) {
        if (type == null || type.involvesTypeParameters()) return false;
        var exact = type.resolveAliases();
        var declaration = exact.getDeclaration();
        if (declaration != originalIterable && declaration != originalIterator || !exact.getVarianceOverrides().isEmpty())
            return false;
        if (declaration == originalIterator) return true;
        var absence = exact.getTypeArgumentList().getLast();
        return absence.isNothing() || absence.isExactly(checking.getNullType());
    }

    private boolean sameProjectedStream(Type source, Type expected) {
        var actual = specializedType(source).resolveAliases();
        var target = specializedType(expected).resolveAliases();
        if (actual.getDeclaration() != originalIterable || target.getDeclaration() != originalIterable) return false;
        return closedProjectionStream(actual, unit) && closedProjectionStream(target, unit)
                && normalizedStreamElement(actual.getTypeArgumentList().getFirst())
                        .isExactly(normalizedStreamElement(target.getTypeArgumentList().getFirst()))
                && actual.getTypeArgumentList().getLast().isExactly(target.getTypeArgumentList().getLast());
    }
    static boolean sequencePairFirst(Tree.QualifiedMemberExpression read) {
        if (!ReifiedIterableMembers.direct(read) || read.getDeclaration() == null) return false;
        var unit = read.getUnit();
        var positions = sequencePair(read.getPrimary().getTypeModel(), unit);
        if (positions == null || !read.getTypeModel().isExactly(positions.getFirst())) return false;
        var tuple = unit.getTupleDeclaration();
        var leadingType = tuple.getTypeParameters().get(1).getType();
        var candidates = tuple.getMembers().stream().filter(member -> member instanceof Value value
                && value.isShared() && !value.isVariable() && value.getType().isExactly(leadingType)).toList();
        return candidates.size() == 1 && read.getDeclaration() == candidates.getFirst();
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
        if (projectedStreamPair(type, unit) != null) {
            for (var position : positions) streamApplication(position.resolveAliases(), site);
        } else if (sequencePair(type, unit) == null) {
            for (var position : positions) tuplePositionKind(position, site);
        }
        return new TupleShape(positions, terminal);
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
        if (kind == Kind.ERASED && openIterableElement(type, unit)) return kind;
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
            if (frames.stream().anyMatch(frame -> frame.outer.contains(declaration)
                    && (!frame.callable || !fixedCallableTuple(specializedType(read.getTypeModel()), unit))))
                reject(read, "Fixed Tuple capture requires a closed fixed scalar shape and a callable scope");
            return localRead(declaration, read);
        }
        if (!(term instanceof Tree.Tuple tuple) || tuple.getSequencedArgument() == null)
            throw unsupportedTupleReceiver(term);
        var arguments = tuple.getSequencedArgument().getPositionalArguments();
        boolean spread = finalTupleSpread(arguments);
        var type = specializedType(term.getTypeModel());
        boolean pair = sequencePair(type, unit) != null;
        boolean streams = projectedStreamPair(type, unit) != null;
        if ((pair || streams) && spread) reject(term, "Collection-valued Tuple pairs require two listed expressions");
        int length = arguments.size() - (spread ? 1 : 0);
        if (length > shape.positions().size() || !spread && (shape.terminal() != null || length != shape.positions().size()))
            throw unsupportedTupleReceiver(term);
        var prefix = new ArrayList<Expr>();
        var nullable = new ArrayList<Expr>();
        for (int index = 0; index < length; index++) {
            if (!(arguments.get(index) instanceof Tree.ListedArgument listed)) throw unsupportedTupleReceiver(term);
            var expression = listed.getExpression();
            var position = shape.positions().get(index);
            if (!sameTuplePosition(position, expression.getTypeModel())) throw unsupportedTupleReceiver(expression);
            nullable.add(openIterableElement(position, unit)
                    ? new MemberCall(Kind.BOOLEAN, enclosingInstance(originalIterable, expression),
                        SEQUENCE_ADMITS_NULL, List.of(), loc(expression))
                    : new BooleanLiteral(admitsNull(position), loc(expression)));
            var kind = pair ? SEQUENTIAL : streams ? required(references.get(originalIterable))
                    : tuplePositionKind(position, expression);
            var value = lowerElement.apply(expression);
            if (streams) value = privateIterationSource(value, position, expression);
            prefix.add(tupleElement(value, expression, kind));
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
        if (value.type().equals(UpstreamIteration.PUBLIC_SEQUENTIAL) && integerSequential(type, unit)
                && upstreamScalarMembers.contains(LanguageRuntime.LIST, "getFromFirst", "(J)Ljava/lang/Object;")
                && upstreamScalarMembers.contains(LanguageRuntime.LIST, "getSize", "()J")) {
            publicTupleTailCursor = iterationBridge(new IterationBridgeKey(false, true, false, Kind.INTEGER)).binding();
            return value;
        }
        consume(value, SEQUENTIAL, expression);
        return convertResult(value, SEQUENTIAL, expression);
    }
    private Rejected unsupportedTupleReceiver(Node site) {
        reject(site, "Tuple requires a listed literal, one final spread, withLeading or a checked immutable value");
        throw new AssertionError();
    }
    private Expr tupleIndex(Tree.IndexExpression index) {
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
        if (receiver.type().equals(PUBLIC_LIST)) {
            if (streamPairPositions(index.getPrimary().getTypeModel(), unit) == null)
                reject(index, "Public Tuple reads require exact checked positions");
            return linkedIndexedRead(publicIndexedReceiver(receiver, index), argument, index.getTypeModel(), index);
        }
        var raw = tupleIndexedRead(receiver, argument, index);
        var type = specializedType(index.getPrimary().getTypeModel());
        var streams = projectedStreamPair(type, unit);
        if (streams != null) {
            var position = sequencePairIndex(index);
            if (position < 0 || !sameProjectedStream(index.getTypeModel(), streams.get(position)))
                reject(index, "Stream-valued Tuple pairs require a checked [0] or [1] read");
            return boundary(raw, required(references.get(originalIterable)), index);
        }
        var pair = sequencePair(type, unit);
        if (pair != null) {
            var position = sequencePairIndex(index);
            if (position < 0 || !sameTuplePosition(index.getTypeModel(), pair.get(position)))
                reject(index, "Sequence-valued Tuple pairs require a checked [0] or [1] read");
            return boundary(raw, SEQUENTIAL, index);
        }
        if (!(shape instanceof Tree.NaturalLiteral)) return sequenceValueBoundary(raw, scalar(index.getTypeModel(), index), index);
        var position = literalValue(argument);
        var tuple = tupleShape(index.getPrimary());
        var positions = tuple.positions();
        if (position >= positions.size() && tuple.terminal() != null)
            return sequenceValueBoundary(raw, scalar(index.getTypeModel(), index), index);
        var element = position < 0 || position >= positions.size() ? unit.getNullType() : positions.get((int) position);
        if (!sameTuplePosition(index.getTypeModel(), element))
            reject(index, "Fixed Tuple index requires its checked positional type");
        return sequenceValueBoundary(raw, tuplePositionKind(element, index), index);
    }
    private MemberCall tupleIndexedRead(Expr receiver, Expr index, Node site) {
        return new MemberCall(Kind.ERASED, receiver, sequenceReadBinding("getFromFirst"), List.of(index), loc(site));
    }
    private static org.eclipse.ceylon.model.typechecker.model.Function checkedSlice(Tree.IndexExpression index,
            Tree.ElementRange range) {
        var receiver = index.getPrimary().getTypeModel().resolveAliases();
        var protocol = index.getUnit().getRangedDeclaration();
        if (receiver.getSupertype(protocol) == null) return null;
        var name = range.getLowerBound() == null ? "spanTo" : range.getLength() != null ? "measure"
                : range.getUpperBound() == null ? "spanFrom" : "span";
        var selected = receiver.getDeclaration().getMember(name, null, false);
        var slot = protocol.getDirectMember(name, null, false);
        return selected instanceof org.eclipse.ceylon.model.typechecker.model.Function method && slot != null
                && method.getRefinedDeclaration() == slot ? method : null;
    }

    private boolean closedStoredRange(Type type) {
        return storedSpan != null && storedSpan.integerRange(specializedType(type).getSupertype(storedSpan.range()));
    }

    private boolean scopedSequenceReceiver(Tree.Term receiver) {
        var term = ungroup(receiver);
        return (scopedSequenceClasses.containsKey(owner) && term instanceof Tree.Outer
                || scopedViewDispatch && selectedSequenceBody() && term instanceof Tree.This)
                && receiver.getTypeModel().getSupertype(sequences.list().declaration()) != null;
    }

    private Expr sliceIndex(Tree.IndexExpression index, Tree.ElementRange range) {
        var type = specializedType(index.getPrimary().getTypeModel());
        var declaration = checkedSlice(index, range);
        boolean arrayRead = checkedArraySlice(declaration);
        boolean sequenceRead = declaration != null && materializedSequenceSlots.contains(declaration.getRefinedDeclaration())
                && (privateArraySequenceReceivers.contains(index.getPrimary()) || scopedSequenceReceiver(index.getPrimary()))
                && members.contains(declaration.getRefinedDeclaration());
        if (!arrayRead && !sequenceRead && (!closedStoredRange(type) || declaration == null
                || !members.contains(declaration) || !(type.getDeclaration() instanceof ClassOrInterface owner)
                || !hasAppliedClassDispatch(owner, declaration))) {
            validateBoundLiterals(range);
            reject(index, "Slicing requires a Sequential, Sequence or Empty receiver");
        }
        var receiver = expr(index.getPrimary());
        var args = new ArrayList<Expr>();
        for (var operand : new Tree.Expression[] {range.getLowerBound(), range.getLength(), range.getUpperBound()}) {
            if (operand == null) continue;
            var value = expr(operand);
            consume(value, Kind.INTEGER, operand);
            args.add(value);
        }
        if (arrayRead) return nativeArraySlice(declaration, receiver, args, index);
        if (sequenceRead) return arraySequenceSlice(declaration, receiver, args, index);
        var raw = new MemberCall(memberResult(declaration, index), receiver, memberBinding(declaration), args, loc(index));
        return adapt(raw, index.getTypeModel(), index);
    }

    private void validateBoundLiterals(Tree.ElementRange range) {
        range.visit(new Visitor() {
            @Override public void visit(Tree.AnnotationList ignored) {}
            @Override public void visit(Tree.Declaration ignored) {}
            @Override public void visit(Tree.NegativeOp sign) {
                if (sign.getTerm() instanceof Tree.NaturalLiteral literal) validate(literal, true);
                else super.visit(sign);
            }
            @Override public void visit(Tree.NaturalLiteral literal) { validate(literal, false); }
            private void validate(Tree.NaturalLiteral literal, boolean immediateNegative) {
                try {
                    integer(literal, immediateNegative);
                } catch (Rejected ignored) {
                    // Each written bound can have an independent numeric diagnostic.
                }
            }
        });
    }

    private Expr sequenceIndex(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element))
            reject(index, "Indexed reads require a Sequential, Sequence or Empty receiver and one Integer key");
        return sequenceIndex(index, expr(index.getPrimary()));
    }

    private Expr sequenceIndex(Tree.IndexExpression index, Expr receiver) {
        var type = index.getPrimary().getTypeModel();
        rejectPrivateIterableDispatch(receiver, index.getPrimary(), index);
        var stored = closedStoredRange(type) && receiver.type() instanceof Reference;
        if (!receiver.type().equals(ARRAY) && !stored && sequenceShape(type, receiver) == null)
            reject(index, "Indexed reads require a Sequential, Sequence or Empty receiver and one Integer key");
        var key = ((Tree.Element) index.getElementOrRange()).getExpression();
        if (!key.getTypeModel().isExactly(unit.getIntegerType()))
            reject(key, "Indexed reads require an Integer key");
        var argument = expr(key);
        consume(argument, Kind.INTEGER, key);
        if (UpstreamIteration.PUBLIC_SEQUENTIAL.equals(receiver.type()))
            return linkedIndexedRead(publicIndexedReceiver(receiver, index), argument, index.getTypeModel(), index);
        var lookup = originalIterable.getDirectMember("getFromFirst", null, false);
        var raw = receiver.type().equals(ARRAY)
                ? new RuntimeMemberCall(Kind.ERASED, receiver, "getFromFirst", List.of(argument), loc(index))
                : new MemberCall(Kind.ERASED, receiver, memberBinding(lookup), List.of(argument), loc(index));
        return sequenceValueBoundary(raw, scalar(index.getTypeModel(), index), index);
    }
    private Expr emptySequence(Node node) {
        return new CastExpr(SEQUENTIAL,new SingletonRead(EMPTY_SEQUENCE,loc(node)),loc(node));
    }

    private boolean publicCallableReference(Kind kind) {
        return kind instanceof Reference || kind == Kind.STRING || kind == Kind.NULLABLE_STRING;
    }

    private Expr indirectCall(Callable signature, Expr callee, List<Expr> arguments, Node site) {
        if (signature.binding().equals(PUBLIC_UNARY_CALLABLE)) {
            var boxed = arguments.stream().map(argument -> checkedArgumentBox(argument, site)).toList();
            var call = new RuntimeMemberCall(Kind.ERASED, callee, "$call$", boxed, loc(site));
            return checkedArgumentResult(call, signature.result().carrier(), site);
        }
        return new IndirectCall(signature.result().carrier(), callee, arguments, loc(site));
    }

    private Expr linkedOptionalNumeric(Expr boxed, Kind primitive, Node call) {
        if (sourceLibrary) return boxed;
        var result = optionalPrimitive(primitive);
        if (result.equals(boxed.type())) return boxed;
        var prelude = new ArrayList<Statement>();
        var snapshot = snapshotArgument(boxed, prelude);
        var present = boundary(boundary(snapshot, primitive, call), result, call);
        return region(prelude, new SelectExpr(result, new PresentExpr(snapshot, loc(call)), present,
                boundary(new NullLiteral(loc(call)), result, call), loc(call)), call);
    }

    private static final Reference PUBLIC_STRING = new Reference(LanguageRuntime.STRING);

    private static boolean exactString(Type type, Unit unit) {
        return type != null && type.resolveAliases().isExactly(unit.getStringType());
    }

    private Expr linkedStringBox(Expr text, Node site) {
        consume(text, Kind.STRING, site);
        return new RuntimeCall(PUBLIC_STRING, LanguageRuntime.STRING, "instance", List.of(text), loc(site));
    }

    private record IterationBridgeKey(boolean toPublic, boolean cursor, boolean nonempty, Kind element) {}

    private boolean iterableBoundary(Kind source, Kind target) {
        return iterationBoundary(source, target, originalIterable, UpstreamIteration.PUBLIC_ITERABLE);
    }

    private boolean cursorBoundary(Kind source, Kind target) {
        return iterationBoundary(source, target, originalIterator, UpstreamIteration.PUBLIC_CURSOR);
    }

    private Expr privateIterationSource(Expr value, Type checked, Node site) {
        var element = UpstreamIteration.element(checked, unit);
        if (value.type().equals(UpstreamIteration.PUBLIC_ITERABLE) && element != null
                && (element.isExactly(unit.getIntegerType()) || optionalInteger(element, unit))) {
            return iterationValue(value, required(references.get(originalIterable)), checked, checked, site);
        }
        return value;
    }

    private boolean iterationBoundary(Kind source, Kind target, ClassOrInterface protocol, Reference publicOwner) {
        if (!upstreamRuntime || reifiedIterableMembers == null || protocol == null) return false;
        var privateOwner = references.get(protocol);
        if (privateOwner == null) return false;
        if (publicOwner.equals(source) || upstreamIterationTransport(source, publicOwner)) return privateOwner.equals(target);
        if (!publicOwner.equals(target) || !(source instanceof Reference reference)) return false;
        var declaration = referenceModels.get(reference);
        return privateOwner.equals(source) || tupleWidening(source, privateOwner)
                || declaration != null && ancestry(declaration).contains(protocol);
    }

    private boolean publicIntegerWidening(Type actual, Type expected, Unit checking) {
        if (!actual.isSubtypeOf(expected)) return false;
        var iterable = expected.resolveAliases().getDeclaration() == checking.getIterableDeclaration();
        var iterator = expected.resolveAliases().getDeclaration() == checking.getIteratorDeclaration();
        if (iterable && !upstreamIterable(actual, checking) || iterator && !upstreamIterator(actual, checking)) return false;
        return (iterable || iterator) && optionalInteger(expected.resolveAliases().getTypeArgumentList().getFirst(), checking)
                && actual.resolveAliases().getTypeArgumentList().getFirst().isExactly(checking.getIntegerType());
    }

    private Expr iterationValue(Expr value, Kind target, Type actual, Type expected, Node site) {
        if (actual == null || expected == null) return value;
        boolean checkedSubtype = actual.isSubtypeOf(expected);
        actual = specializedType(actual);
        expected = specializedType(expected);
        if (!checkedSubtype && !actual.isSubtypeOf(expected)) return value;
        if (upstreamApplication() && !value.type().equals(target) && value.type() instanceof Callable
                && target instanceof Callable && (UpstreamCallable.accepts(value.type()) || UpstreamCallable.accepts(target))
                && actual.isExactly(expected)) return boundary(value, target, site);
        boolean cursor = cursorBoundary(value.type(), target);
        if (!cursor && !iterableBoundary(value.type(), target)) return value;
        boolean toPublic = target.equals(cursor ? UpstreamIteration.PUBLIC_CURSOR : UpstreamIteration.PUBLIC_ITERABLE);
        var protocol = cursor ? originalIterator : originalIterable;
        var applied = specializedType((toPublic ? actual : expected).resolveAliases().getSupertype(protocol));
        if (applied == null || !applied.getVarianceOverrides().isEmpty()) return value;
        var element = normalizedStreamElement(applied.getTypeArgumentList().getFirst());
        if (toPublic && !cursor && actual.resolveAliases().isEmpty()) {
            return region(List.of(stmt("discard", null, null, value, List.of(), List.of(), site)),
                    upstreamEmpty(site), site);
        }
        if (toPublic && element.isNothing()) {
            var targetApplication = expected.resolveAliases().getSupertype(protocol);
            if (targetApplication != null) element = normalizedStreamElement(targetApplication.getTypeArgumentList().getFirst());
        }
        Kind carrier;
        if (element.isExactly(unit.getIntegerType())) carrier = Kind.INTEGER;
        else if (element.isExactly(unit.getStringType())) carrier = Kind.STRING;
        else if (element.isExactly(unit.getOptionalType(unit.getStringType()))) carrier = Kind.NULLABLE_STRING;
        else if (optionalInteger(element, unit)) carrier = optionalPrimitive(Kind.INTEGER);
        else return value;
        var sourceApplication = specializedType(actual.resolveAliases().getSupertype(protocol));
        boolean nonempty = !cursor && nonemptyStream(sourceApplication);
        if (!cursor && !nonempty && !applied.getTypeArgumentList().getLast().isExactly(unit.getNullType())) return value;
        var key = new IterationBridgeKey(toPublic, cursor, nonempty, carrier);
        var adapter = iterationBridge(key);
        return new RuntimeCall(target, CeylonJvmCompiler.MAIN_CLASS, adapter.binding(), List.of(value), loc(site));
    }

    private IterationBridge iterationBridge(IterationBridgeKey key) {
        var bridge = iterationBridges.get(key);
        if (bridge != null) return bridge;
        var cursor = required(references.get(originalIterator));
        var owner = key.cursor() ? cursor : required(references.get(originalIterable));
        String nested = null;
        String slot;
        if (key.cursor()) {
            privateCursorDispatch = cursor;
            slot = memberBinding(originalIterator.getDirectMember("next", null, false));
        } else {
            privateIterationDispatch = owner;
            nested = iterationBridge(new IterationBridgeKey(key.toPublic(), true, false, key.element())).binding();
            slot = memberBinding(originalIterable.getDirectMember("iterator", null, false));
        }
        var reads = new ArrayList<IterationRead>();
        if (!key.cursor()) for (var body : streamBodies.get(originalIterable)) {
            var model = body.getDeclarationModel();
            if (!(model instanceof Value)) continue;
            var read = reifiedIterableMembers.resolveRead(model);
            if (read != null) reads.add(new IterationRead(read.name(), memberBinding(model), read.result()));
        }
        var empty = !key.cursor() && !key.nonempty() && sequences != null
                && upstreamScalarMembers.containsStatic(LanguageRuntime.EMPTY_SINGLETON, "get_", "()Lceylon/language/empty_;")
                ? EMPTY_SEQUENCE : null;
        bridge = new IterationBridge("$iterationView" + iterationBridges.size(), owner, cursor,
                slot, nested, key.toPublic(), key.cursor(), key.nonempty(), key.element(), reads, empty);
        iterationBridges.put(key, bridge);
        return bridge;
    }

    private Expr privateSequenceOperand(Tree.Term operand, Node site) {
        return privateSequenceOperand(expr(operand), operand, site);
    }

    private Expr privateSequenceOperand(Expr value, Tree.Term operand, Node site) {
        rejectPrivateIterableDispatch(value, operand, site);
        return value;
    }

    private void rejectPrivateIterableDispatch(Expr receiver, Tree.Term operand, Node site) {
        if (!upstreamRuntime || !UpstreamIteration.PUBLIC_ITERABLE.equals(receiver.type())) return;
        var primary = ungroup(operand);
        if (primary instanceof Tree.IndexExpression index && upstreamSliceBounds(index) != null)
            reject(index, "Slicing requires a Sequential, Sequence or Empty receiver");
        reject(site, "Operation is outside the linked upstream Iterable slots");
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

    private Expr optionalIntegerNextBoundary(Expr value, OptionalValue input, NextResult target, Node site) {
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(value, prelude);
        var at = loc(site);
        var finished = new FinishedTest(saved, finishedSingleton(site), false, at);
        var item = fixedOptionalBoundary(new CastExpr(input, saved, at), target.element(), site);
        return region(prelude, new SelectExpr(target, finished,
                new CastExpr(target, saved, at), new CastExpr(target, item, at), at), site);
    }

    private ObjectType sequenceInterface(Reference type, List<Reference> parents, List<Function> methods, Location at) {
        return new ObjectType(type, true, false, null, parents, null, List.of(), List.of(), List.of(), methods, StreamAbsence.NONE, at);
    }

    private Callable nothingInputSignature(Type type, Node site) {
        var arity = unit.getCallableArgumentTypes(type).size();
        if (!emptyInputCallback(type, arity)) throw new IllegalStateException("Unexpected verified Empty callback");
        return signature(closed(unit.getCallableReturnType(type), site),
                Collections.nCopies(arity, new Logical(Kind.BOTTOM, List.of())), site);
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

    private Declaration root(Declaration d) {
        var parent = required(memberRoots.get(d));
        if (parent == d) return d;
        var result = root(parent); memberRoots.put(d, result); return result;
    }
    private String memberBinding(Declaration d) {
        var slot = sourceLibrary ? null : publishedProtocolSlot(d);
        return slot == null ? bind(root(d)) : slot.name();
    }
    private boolean ordinarySourceSlot(Declaration slot) {
        return sourceOwners.contains(slot.getContainer()) && !protocolMember(slot);
    }
    private boolean sourceReferenceCarrier(Kind kind) {
        return kind instanceof Reference ref && sourceOwners.contains(referenceModels.get(ref));
    }
    private Kind memberParameterKind(org.eclipse.ceylon.model.typechecker.model.Function method, int index, Node site) {
        var slot = (org.eclipse.ceylon.model.typechecker.model.Function)root(method);
        var contract = (org.eclipse.ceylon.model.typechecker.model.Function) sequenceContracts.getOrDefault(slot, slot);
        return parameterKind(contract.getFirstParameterList().getParameters().get(index), site);
    }
    private Expr self(Node n) {
        if (incomingSuperParameters != null) reject(n, "Superclass arguments cannot access the uninitialized receiver");
        if (owner == null) { reject(n, "Unbound instance member"); throw new AssertionError(); }
        if (!frames.isEmpty() && !scopedSequenceClasses.containsKey(owner)
                && !(sequences != null && owner == sequences.sequence().declaration())
                && !sourceMemberClasses.containsKey(owner))
            closed(((ClassOrInterface)owner).getType(), n);
        for (var frame : frames) {
            if (frame.instance != null) break;
            frame.owner = true;
        }
        return new ThisExpr(instanceCarrier(owner), loc(n));
    }

    private Reference instanceCarrier(Declaration model) {
        return sequences != null && model == sequences.sequence().declaration() ? NONEMPTY_SEQUENCE : required(references.get(model));
    }

    private Expr enclosingInstance(Declaration target, Node site) {
        var receiver = self(site);
        var model = owner;
        while (model != target) {
            var frame = localObjectFrame(model);
            if (frame == null || frame.enclosingInstance == null) reject(site, "Outer receiver requires an executable enclosing object");
            frame.usesEnclosingInstance = true;
            model = frame.enclosingInstance;
            receiver = new FieldRead(enclosingCarrier(frame), "$outer", receiver, loc(site));
        }
        return receiver;
    }

    private Reference enclosingCarrier(Frame frame) {
        return frame.enclosingCarrier == null ? instanceCarrier(frame.enclosingInstance) : frame.enclosingCarrier;
    }

    private Frame localObjectFrame(Declaration instance) {
        return instance == null ? null : frames.stream().filter(frame -> frame.instance == instance).findFirst().orElse(null);
    }

    private ClassOrInterface memberInstance(Declaration member) {
        var current = (ClassOrInterface) owner;
        if (member == null || !(member.getContainer() instanceof ClassOrInterface declared)) return current;
        for (var instance = current; instance != null;) {
            if (instance == declared || instance.inherits(declared)) return instance;
            var frame = localObjectFrame(instance);
            instance = frame == null ? null : (ClassOrInterface) frame.enclosingInstance;
        }
        return current;
    }

    private Expr memberSelf(Declaration member, Node site) {
        var receiver = memberInstance(member);
        return receiver == owner ? self(site) : enclosingInstance(receiver, site);
    }
    private Expr receiver(Tree.QualifiedMemberExpression m) {
        if (!(m.getMemberOperator() instanceof Tree.MemberOp) || m.getStaticMethodReference()
                || m.getTypeArguments() instanceof Tree.TypeArgumentList && !(m.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function f && genericMember(f))) reject(m, "Only direct instance navigation is executable");
        var primary = m.getPrimary();
        var type = primary.getTypeModel();
        var value = expr(primary);
        if (sourceLibrary && publishedProtocolSlot(m.getDeclaration()) != null) return value;
        if (originalIterable != null && members.contains(m.getDeclaration())
                && root(m.getDeclaration()) == originalIterable.getDirectMember("iterator", null, false))
            value = nominalIterationReceiver(value, type, primary);
        if (members.contains(m.getDeclaration()) && streamMember(root(m.getDeclaration())))
            value = privateIterationSource(value, type, primary);
        value = privateSequenceOperand(value, primary, m);
        if (value.type().equals(SEQUENTIAL) && inheritedSequenceDefaults.contains(m.getDeclaration())
                && type.getSupertype(sequences.sequence().declaration()) != null)
            value = new CastExpr(NONEMPTY_SEQUENCE, value, loc(primary));
        if (members.contains(m.getDeclaration()) && sequenceContracts.containsKey(root(m.getDeclaration()))) {
            var shape = sequenceShape(type);
            if (shape != null && queryReceiver(shape) == QueryReceiver.EMPTY)
                value = new CastExpr(EMPTY_SEQUENCE, value, loc(primary));
            else if (shape != null && queryReceiver(shape) == QueryReceiver.NONEMPTY && nonemptyOnlyQuery(root(m.getDeclaration())))
                value = new CastExpr(NONEMPTY_SEQUENCE, value, loc(primary));
        }
        if ((value.type().equals(ARRAY) || value.type().equals(PUBLIC_LIST)) && array != null
                && m.getPrimary().getTypeModel().getDeclaration() == array.declaration() && !array.ownsMember(m.getDeclaration()))
            reject(m, "Array supports empty, size and iterator");
        if (!(value.type() instanceof Reference)) {
            if(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter p
                    && p.getSatisfiedTypes().size()==1 && numericProtocols.contains(p.getSatisfiedTypes().getFirst().getDeclaration())
                    && m.getDeclaration().getContainer() instanceof ClassOrInterface c && numericProtocols.contains(c)
                    && type.getSupertype(c)!=null) return new CastExpr(references.get(c), value, loc(m));
            reject(m, "Instance receiver must be an admitted source reference");
        }
        return value;
    }

    private Expr characterNativeCall(Tree.QualifiedMemberExpression member, UpstreamCharacter.Binding binding,
            List<Expr> arguments, Tree.Term site) {
        var operands = new ArrayList<Expr>();
        operands.add(characterReceiver(member));
        operands.addAll(arguments);
        var call = new RuntimeCall(scalar(site.getTypeModel(), site), LanguageRuntime.CHARACTER, binding.name(), operands, loc(site));
        return binding.widensInteger() ? new CastExpr(Kind.INTEGER, call, loc(site)) : call;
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
                ? boundary(argument, UpstreamCharacter.BOX, site) : argument).toList();
        var result = scalar(site.getTypeModel(), site);
        var call = new MemberCall(result == Kind.CHARACTER ? Kind.ERASED : result, receiver(member), method, inputs, loc(site));
        return boundary(call, result, site);
    }

    private Expr property(Declaration d, Expr receiver, Node n, Type semanticType) {
        if (d instanceof org.eclipse.ceylon.model.typechecker.model.Function f) return reference(f, receiver, (Tree.Term)n);
        var published = publishedProtocolSlot(d);
        if (published != null) {
            var value = publishedProtocolInvocation(published, receiver, List.of(), n);
            if (value.type().equals(new Reference("java.lang.Long")) && semanticType.isExactly(unit.getIntegerType()))
                return new RuntimeMemberCall(Kind.INTEGER, value, "longValue", List.of(), loc(n));
            if (value.type().equals(new Reference("java.lang.Double")) && semanticType.isExactly(unit.getFloatType()))
                return new RuntimeMemberCall(Kind.FLOAT, value, "doubleValue", List.of(), loc(n));
            return publishedProtocolResult(published, value, semanticType, n);
        }
        if (!(d instanceof org.eclipse.ceylon.model.typechecker.model.Value)) reject(n, "Unsupported member reference");
        var slot = d == objectString ? (Value)objectString : (Value)root(d);
        checkStreamSlotReceiver(d,receiver,n);
        if (slot == objectString && (!(receiver.type() instanceof Reference ref)
                || !stringReceivers.contains(referenceModels.get(ref))))
            reject(n, "Object.string requires an executable refinement on the receiver");
        var contract = sequenceContracts.getOrDefault(slot,
                ordinarySourceSlot(slot) || inheritedSequenceDefaults.contains(d) ? (Value) d : slot);
        var application = appliedMemberApplication(receiver, (TypedDeclaration)d);
        var physical = receiverElementResult(slot) ? required(references.get(originalIterable))
                : application != null && !elementAccess(d)
                ? scalar(application.getType(), n)
                : physicalMemberResult(receiver, contract, n);
        var binding = bind(slot);
        if (slot == objectString && receiver.type() instanceof Reference ref
                && LanguageRuntime.standaloneReference(ref.binding())) {
            var model = referenceModels.get(ref);
            var publicString = upstreamRuntime && ((ref.binding().equals(LanguageRuntime.FINISHED) || ref.binding().equals(LanguageRuntime.SINGLETON))
                    || model != null && ancestry(model).stream().anyMatch(ancestor -> {
                var physicalOwner = references.get(ancestor);
                return physicalOwner != null && upstreamScalarMembers.contains(
                        physicalOwner.binding(), "toString", "()Ljava/lang/String;");
            }));
            binding = publicString ? "toString" : "getString";
        }
        var raw = new MemberCall(physical, receiver, binding, List.of(), loc(n));
        if (n instanceof Tree.QualifiedMemberExpression qualified
                && qualified.getPrimary().getTypeModel().resolveAliases().isUnion()
                && receiver.type() instanceof Reference ref && classRepresentations.containsKey(ref)) {
            var applied = appliedReceiver(classRepresentations.get(ref));
            if (applied.getDeclaration().getMember(d.getName(), null, false) instanceof Value effective
                    && effective.getRefinedDeclaration() == slot) {
                var narrowed = applied.getTypedMember(effective, List.of()).getType();
                if (narrowed.isSubtypeOf(semanticType)) semanticType = narrowed;
            }
        }
        if (elementAccess(d) || sequenceContracts.containsKey(slot)) return memberResultBoundary(d, raw, scalar(semanticType, n), n);
        return adapt(raw, semanticType, n);
    }

    private Kind physicalMemberResult(Expr receiver, TypedDeclaration declaration, Node site) {
        if (typeActuals.isEmpty() || !(receiver.type() instanceof Reference reference)
                || !(declaration.getContainer() instanceof ClassOrInterface container)
                || container.getTypeParameters().isEmpty() || classRepresentations.containsKey(reference)
                || publishedIterationOwners.contains(container))
            return scalar(declaration.getType(), site);
        var saved = typeActuals;
        typeActuals = Map.of();
        try {
            return scalar(declaration.getType(), site);
        } finally {
            typeActuals = saved;
        }
    }

    private Type appliedReceiver(AppliedClass application) {
        return application.body().syntax().getDeclarationModel().appliedType(null, application.arguments());
    }

    private org.eclipse.ceylon.model.typechecker.model.TypedReference appliedMemberApplication(
            Expr receiver, TypedDeclaration declaration) {
        if (!(receiver.type() instanceof Reference reference) || !declaration.getTypeParameters().isEmpty()) return null;
        var memberApplication = memberClassRepresentations.get(reference);
        if (memberApplication != null && memberApplication.getDeclaration() == declaration.getContainer())
            return memberApplication.getTypedMember(declaration, List.of());
        if (!appliedClassBodies.containsKey(declaration.getContainer())) return null;
        var application = classRepresentations.get(reference);
        var owner = (ClassOrInterface) referenceModels.get(reference);
        if (owner == null) return null;
        var type = application != null ? appliedReceiver(application) : owner.getType();
        return type.involvesTypeParameters() || !usesAppliedSupertype(type, declaration.getContainer())
                ? null : type.getTypedMember(declaration, List.of());
    }

    private Kind appliedMemberResult(org.eclipse.ceylon.model.typechecker.model.Function method,
            org.eclipse.ceylon.model.typechecker.model.TypedReference application, Node site) {
        return application != null && !method.isDeclaredVoid() && !streamMember(root(method))
                ? scalar(application.getType(), site) : memberResult(method, site);
    }
    private void checkStreamSlotReceiver(Declaration declaration, Expr receiver, Node site) {
        if (receiver.type() instanceof Reference ref && classRepresentations.containsKey(ref)) {
            var model = (ClassOrInterface) referenceModels.get(ref);
            if (!hasAppliedClassDispatch(model, declaration))
                reject(site, "Applied class member requires its checked executable refinement");
            return;
        }
        if(originalIterable==null || !members.contains(declaration)) return;
        var slot=root(declaration);
        if(slot.getContainer()!=originalIterable) return;
        var type=memberReceiverType(site);
        if (sequenceShape(type, receiver) != null) return;
        if (selectedSequenceBody()) return;
        var application=required(type.getSupertype(originalIterable));
        if (nonemptyStream(application)
                && !(slot instanceof org.eclipse.ceylon.model.typechecker.model.Function method && sequenceMaterializer(method))
                && !(slot instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                        && (multipleTypeMember(method) || projectionResult(method) || elementPredicateResult(method)))
                && !receiverElementResult(slot)
                && !streamScalarSlot(slot)
                && slot != originalIterable.getDirectMember("iterator", null, false))
            reject(site, "Iterable defaults on nonempty receivers are unsupported");
        if (elementAccess(declaration))
            streamApplication(application, site);
    }

    private void checkSequenceProjectionTransport(List<CheckedUnit> units) {
        if (sequences == null || sequenceProjectionReceivers.isEmpty() && checkedSequenceViews.isEmpty()) return;
        var origins = new CheckedValueOrigins(units);
        var sources = new IdentityHashMap<Unit, String>();
        for (var unit : units) sources.put(unit.compilationUnit().getUnit(), unit.sourceName());
        var reported = Collections.newSetFromMap(new IdentityHashMap<Tree.Term, Boolean>());
        if (!checkedSequenceViews.isEmpty()) {
            var views = new Visitor() {
                @Override public void visit(Tree.AnnotationList ignored) {}
                @Override public void visit(Tree.QualifiedMemberExpression member) {
                    if (ReifiedIterableMembers.direct(member) && member.getDeclaration() != null
                            && member.getDeclaration().getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                            && sequenceProjectionResult(method)) {
                        var unsafe = origins.matching(member.getPrimary(), value -> unrepresentedViewProjection(value, method, origins));
                        if (unsafe != null && reported.add(unsafe))
                            diagnostics.add(diagnostic(sources.getOrDefault(unsafe.getUnit(), unsafe.getUnit().getFilename()), unsafe,
                                    Diagnostic.Origin.UNSUPPORTED, "Sequence transport requires the checked executable projection refinement"));
                    }
                    super.visit(member);
                }
            };
            for (var unit : units) visitDemand(unit, views);
        }
        for (var entry : sequenceProjectionReceivers.entrySet()) {
            var member = entry.getKey();
            var unsafe = origins.unproven(member.getPrimary(), value -> knownProjectionRefinement(value, entry.getValue()));
            if (unsafe != null && reported.add(unsafe))
                diagnostics.add(diagnostic(sources.getOrDefault(unsafe.getUnit(), unsafe.getUnit().getFilename()), unsafe,
                        Diagnostic.Origin.UNSUPPORTED, "Sequence transport requires the checked executable projection refinement"));
        }
    }

    private boolean unrepresentedViewProjection(Tree.Term value, org.eclipse.ceylon.model.typechecker.model.Function method,
            CheckedValueOrigins origins) {
        if (checkedSequenceViewResult(value)) return !knownProjectionRefinement(value, method);
        if (!(value instanceof Tree.InvocationExpression call)) return false;
        if (checkedSequenceIdentityCalls.contains(call)) {
            var receiver = ((Tree.QualifiedMemberExpression) call.getPrimary()).getPrimary();
            return origins.matching(receiver, origin -> unrepresentedViewProjection(origin, method, origins)) != null;
        }
        var retained = origins.matching(call.getPrimary(), checkedSequenceViews::contains);
        return retained != null && !checkedSequenceProjection(method);
    }

    private boolean checkedSequenceProjection(org.eclipse.ceylon.model.typechecker.model.Function method) {
        var owner = sequences.sequence();
        var actual = owner.declaration().getMember(method.getName(), null, false);
        return actual == method || actual != null && actual.getRefinedDeclaration() == method
                && sequenceDeclarations(owner).stream().anyMatch(body ->
                    selectedSequenceBodies.contains(body) && VerifiedSequences.declaration(body) == actual);
    }

    private boolean knownProjectionRefinement(Tree.Term value, org.eclipse.ceylon.model.typechecker.model.Function method) {
        if (value instanceof Tree.SequenceEnumeration listed && listed.getSequencedArgument() != null
                && listed.getSequencedArgument().getPositionalArguments().stream().noneMatch(Tree.SpreadArgument.class::isInstance)
                || value instanceof Tree.ObjectExpression) return true;
        var type = value.getTypeModel();
        if (type == null) return false;
        if (indexedProjectionSlots.contains(method) && materializedArraySequenceOrigin(value)) return true;
        var unit = value.getUnit();
        var stream = type.getSupertype(originalIterable);
        if (stream == null) return false;
        if (emptySequenceType(type, sequences)) return true;
        if (checkedSequenceViewResult(value)) return checkedSequenceProjection(method);
        if (materializedArrayOrigin(value, true)) {
            var owner = sequences.arraySequence();
            var actual = owner.declaration().getMember(method.getName(), null, false);
            if (actual != null && actual.getRefinedDeclaration() == method && sequenceDeclarations(owner).stream()
                    .anyMatch(body -> selectedSequenceBodies.contains(body) && VerifiedSequences.declaration(body) == actual))
                return true;
        }
        var element = stream.getTypeArgumentList().getFirst();
        if (element.isNothing()) return true;
        for (var concrete : List.of(sequences.arraySequence().declaration(), unit.getTupleDeclaration())) {
            var possible = concrete == unit.getTupleDeclaration()
                    ? concrete.appliedType(null, List.of(element, element, unit.getSequentialType(element)))
                    : concrete.appliedType(null, List.of(element));
            if (!(concrete == unit.getTupleDeclaration() && hasTupleOwner(type, unit))
                    && !possibleReceiver(possible, type)) continue;
            var target = concrete.getMember(method.getName(), null, false);
            if (target != method && (target == null || sequenceDeclarations(sequences.arraySequence()).stream()
                    .noneMatch(body -> selectedSequenceBodies.contains(body) && VerifiedSequences.declaration(body) == target)))
                return false;
        }
        return true;
    }

    private boolean possibleRangeReceiver(Type application, StreamReceiver receiver) {
        if (!possibleReceiver(application, receiver.type())) return false;
        if (receiver.origin() == null || sourceValueOrigins == null || storedSpan == null
                || application.getSupertype(storedSpan.range()) == null) return true;
        return sourceValueOrigins.unproven(receiver.origin(), producer ->
                nonRangeSource(producer, Collections.newSetFromMap(new IdentityHashMap<>()))) != null;
    }

    private boolean nonRangeSource(Tree.Term producer, Set<Tree.Term> visited) {
        if (producer instanceof Tree.SequenceEnumeration || producer instanceof Tree.Tuple
                || materializedArrayOrigin(producer, true)
                || sequences != null && materializedDerivedProjection(producer, sequences)) return true;
        if (!visited.add(producer)) return false;
        if (producer instanceof Tree.ObjectExpression || producer instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression target
                && target.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class)
            return producer.getTypeModel().getSupertype(storedSpan.range()) == null;

        try {
            var access = producer instanceof Tree.QualifiedMemberExpression read ? read
                    : producer instanceof Tree.InvocationExpression call
                        && call.getPrimary() instanceof Tree.QualifiedMemberExpression read ? read : null;
            if (access != null && (checkedSequenceViews.contains(access) || checkedSequenceIdentityCalls.contains(producer)))
                return sourceValueOrigins.unproven(access.getPrimary(), value -> nonRangeSource(value, visited)) == null;
            return producer instanceof Tree.IndexExpression index
                    && index.getElementOrRange() instanceof Tree.ElementRange bounds && checkedSlice(index, bounds) != null
                    && sourceValueOrigins.unproven(index.getPrimary(), value -> nonRangeSource(value, visited)) == null;
        } finally {
            visited.remove(producer);
        }
    }

    private void checkPartialIterableWidening(ClassOrInterface model, Type application, Node site) {
        if (!partialClassBody(model)) return;
        for (var use : streamDispatchReceivers.entrySet()) {
            if (hasAppliedClassDispatch(model, use.getKey())) continue;
            if (use.getValue().stream().anyMatch(receiver -> possibleRangeReceiver(application, receiver)))
                reject(site, "Applied class widening requires the checked executable Iterable refinement");
        }
    }

    private boolean hasAppliedClassDispatch(ClassOrInterface model, Declaration declaration) {
        if (appliedClassBodies.keySet().stream().noneMatch(owner ->
                partialClassBody(owner) && (model == owner || model.inherits(owner)))) return true;
        var slot = declaration.getRefinedDeclaration();
        var receivers = appliedClassBodies.keySet().stream()
                .filter(concrete -> !concrete.isAbstract() && (concrete == model || concrete.inherits(model)))
                .toList();
        return !receivers.isEmpty() && receivers.stream().allMatch(concrete -> {
            var effective = concrete.getMember(declaration.getName(), null, false);
            if (effective == null || effective.getRefinedDeclaration() != slot) return false;
            if (effective.getContainer() == originalIterable) return true;
            if (inheritedSequenceDefaults.contains(effective) && sequenceTransportOwners.contains(model)) return true;
            var body = appliedClassMembers.get(effective.getContainer());
            return body != null && body.stream().anyMatch(statement -> VerifiedSequences.declaration(statement) == effective);
        });
    }

    private void checkAppliedClassMember(Tree.QualifiedMemberExpression member) {
        if (appliedClassBodies.isEmpty() || !ReifiedIterableMembers.direct(member) || member.getDeclaration() == null) return;
        var type = member.getPrimary().getTypeModel();
        if (type != null && specializedType(type).resolveAliases().getDeclaration() instanceof ClassOrInterface model
                && !(member.getPrimary() instanceof Tree.Super && sequenceSuperDefaults.contains(member.getDeclaration()))
                && !hasAppliedClassDispatch(model, member.getDeclaration()))
            reject(member, "Applied class member requires its checked executable refinement");
    }
    private boolean checkedSequenceResult(MemberCall call, Node site) {
        var access = site instanceof Tree.QualifiedMemberExpression read ? read
                : site instanceof Tree.InvocationExpression invocation && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression read
                    ? read : null;
        if (sequences == null || access == null || access.getDeclaration() == null) return false;
        var target = access.getDeclaration();
        if (arraySequenceStorage && target instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getContainer() == originalIterable && method.getName().equals("sequence")
                && sequenceMaterializer(method) && emittedStreamSlot(method)) return true;
        var receiver = call.receiver();
        while (receiver instanceof CastExpr cast) receiver = cast.operand();
        if (!receiver.type().equals(EMPTY_SEQUENCE) && !(receiver.type().equals(SEQUENTIAL)
                && emptySequenceType(access.getPrimary().getTypeModel().resolveAliases(), sequences))) return false;
        var implementation = sequences.empty().declaration().getMember(target.getName(), null, false);
        return implementation instanceof TypedDeclaration typed && implementation.getRefinedDeclaration() == target.getRefinedDeclaration()
                && typed.getType().getSupertype(unit.getSequentialDeclaration()) != null
                && sequenceDeclarations(sequences.empty()).stream().anyMatch(statement -> selectedSequenceBodies.contains(statement)
                    && VerifiedSequences.declaration(statement) == implementation);
    }

    private Expr adapt(Expr raw, Type semanticType, Node n) {
        if (raw.type().equals(UpstreamIteration.PUBLIC_SEQUENTIAL) && integerSequential(semanticType, unit)) return raw;
        var target = scalar(semanticType, n);
        if (target.equals(SEQUENTIAL) && raw instanceof MemberCall member && raw.type().equals(references.get(originalIterable))
                && !checkedSequenceResult(member, n))
            reject(n, "A sequence result requires its checked executable refinement");
        if (raw.type() instanceof NextResult from && from.runtimeNumeric()
                && target instanceof NextResult next && from.element().equals(next.element())) return raw;
        if ((target.equals(SEQUENTIAL) || target == FIXED_TUPLE) && !raw.type().equals(target)) return boundary(raw,target,n);
        return raw.type() instanceof Callable || raw.type() instanceof Variable || raw.type() == Kind.ERASED || raw.type() instanceof NextResult
                || raw.type().equals(OPEN_STREAM_OPTIONAL)
                ? boundary(raw, target, n) : raw;
    }

    private Expr memberResultBoundary(Declaration method, Expr raw, Kind target, Node site) {
        return (elementAccess(method) || sequenceContracts.containsKey(root(method))) && raw.type().equals(OPEN_STREAM_OPTIONAL)
                ? sequenceValueBoundary(raw, target, site) : boundary(raw, target, site);
    }

    private Expr sequenceValueBoundary(Expr raw, Kind target, Node site) {
        return upstreamApplication() ? linkedScalarBoundary(raw, target, site) : boundary(raw, target, site);
    }

    private Expr linkedScalarBoundary(Expr raw, Kind target, Node site) {
        // Private storage and erased callback inputs can retain values from either cursor representation.
        // Preserve null and source references, translating only verified scalar boxes.
        var element = target instanceof OptionalValue absent ? absent.present() : target;
        var translated = target instanceof UnionValue union
                ? List.of(Kind.STRING, Kind.BOOLEAN, Kind.INTEGER, Kind.BYTE, Kind.FLOAT).stream()
                    .filter(kind -> kind != union.runtimeBox() && union.cases().contains(kind)).toList()
                : sequenceScalarBox(element) != null && !(target instanceof OptionalValue optional && optional.runtimeBox())
                    ? List.of(element) : List.<Kind>of();
        if (translated.isEmpty()) return boundary(raw, target, site);
        var at = loc(site);
        var prelude = new ArrayList<Statement>();
        var saved = snapshotArgument(raw, prelude);
        var converted = boundary(saved, target, site);
        for (var kind : translated) {
            var runtime = sequenceScalarBox(kind);
            var box = new CastExpr(runtime, saved, at);
            Expr value = kind == Kind.STRING || kind == Kind.NULLABLE_STRING
                    ? new RuntimeMemberCall(Kind.STRING, box, "toString", List.of(), at)
                    : new RuntimeMemberCall(kind, box, kind == Kind.BOOLEAN ? "booleanValue" : publicNumericRead(kind), List.of(), at);
            converted = new SelectExpr(target, new CaseTest(saved, runtime, false, at),
                    boundary(value, target, site), converted, at);
        }
        return region(prelude, converted, site);
    }

    private Reference sequenceScalarBox(Kind element) {
        if (element == Kind.STRING || element == Kind.NULLABLE_STRING) return PUBLIC_STRING;
        if (element == Kind.BOOLEAN) return new Reference(LanguageRuntime.BOOLEAN);
        return numeric(element) ? publicNumericBox(element) : null;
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

    private Expr boundary(Expr raw, Kind target, Node n) {
        return boundary(raw,target,n,false);
    }
    private Expr boundary(Expr raw,Kind target,Node n,boolean streamRefinement) {
        return boundary(raw, target, n, streamRefinement, null);
    }

    private Expr checkedCallableOperand(Expr value, Kind target, Type declared, Type applied, Node site) {
        Expr nullability = null;
        Expr descriptor = null;
        if (reifiedStreamNullability() && value.type() instanceof Callable source && target instanceof Callable
                && !UpstreamCallable.accepts(target) && declared.getDeclaration() == unit.getCallableDeclaration()
                && unit.getCallableReturnType(declared).getDeclaration() instanceof TypeParameter variable
                && variable.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && method.getType().getSupertype(originalIterable) instanceof Type stream
                && stream.getTypeArgumentList().getFirst().isExactly(variable.getType())) {
            var result = unit.getCallableReturnType(applied);
            nullability = result.getDeclaration() instanceof TypeParameter
                    ? callbackNullability(new LocalRead(source, "$target", loc(site)), site)
                    : new BooleanLiteral(admitsNull(result), loc(site));
            if (arraySequenceStorage) descriptor = result.getDeclaration() instanceof TypeParameter
                    ? callbackElementDescriptor(new LocalRead(source, "$target", loc(site)), site)
                    : knownElementDescriptor(result, site);
        }
        var streamInput = declared.getDeclaration() == unit.getCallableDeclaration()
                && unit.getCallableArgumentTypes(declared).stream().anyMatch(type ->
                    openIterableElement(type, unit) || openStreamPresent(type));
        return boundary(value, target, site, streamInput, nullability, descriptor);
    }

    private Expr boundary(Expr raw,Kind target,Node n,boolean streamRefinement,Expr resultNullability) {
        return boundary(raw, target, n, streamRefinement, resultNullability, null);
    }

    private Expr boundary(Expr raw,Kind target,Node n,boolean streamRefinement,Expr resultNullability,Expr resultDescriptor) {
        if (raw.type().equals(target) && resultNullability == null) return raw;
        if (upstreamIterationTransport(raw.type(), target)) return new CastExpr(target, raw, loc(n));
        if (upstreamApplication() && target instanceof NextResult next && objectTransport(raw.type())
                && next.element() != Kind.STRING && next.element() != Kind.NULLABLE_STRING
                && !(next.element() instanceof OptionalValue optional && !optional.runtimeBox()))
            return new CastExpr(target, upstreamBoxedObject(raw, n), loc(n));
        if (target == OBJECT) {
            consume(raw, target, n);
            return upstreamBoxedObject(raw, n);
        }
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
        if (target instanceof UnionValue || raw.type() instanceof UnionValue) {
            if (numeric(target) || numeric(raw.type())) return new NumericCastExpr(target, raw, loc(n));
            return new CastExpr(target, raw, loc(n));
        }
        if(raw.type()==Kind.NULL && (target instanceof OptionalValue || target instanceof OptionalReference))
            return new CastExpr(target,new CastExpr(Kind.ERASED,raw,loc(n)),loc(n));
        if (target == Kind.NULL && raw.type() instanceof OptionalValue)
            return new CastExpr(target, new CastExpr(Kind.ERASED, raw, loc(n)), loc(n));
        var adaptedOptional = fixedOptionalBoundary(raw, target, n);
        if (adaptedOptional != raw) return adaptedOptional;
        if(target instanceof NextResult next) {
            if (next.element() instanceof OptionalValue optional && optional.runtimeBox()
                    && (raw.type() == optional.present() || raw.type() instanceof OptionalValue value
                        && value.present() == optional.present()))
                return new CastExpr(target, boundary(fixedOptionalBoundary(raw, optional, n), optional, n), loc(n));
            if (raw.type() instanceof NextResult from) {
                if (from.element().equals(next.element()) && from.runtimeNumeric() != next.runtimeNumeric())
                    return numericNextBoundary(raw, next, n);
                if (from.element() instanceof OptionalValue actual && next.element() instanceof OptionalValue expected
                        && actual.present() == Kind.INTEGER && expected.present() == Kind.INTEGER
                        && actual.runtimeBox() != expected.runtimeBox())
                    return optionalIntegerNextBoundary(raw, actual, next, n);
            }
            if (next.runtimeNumeric() && next.element().equals(raw.type()))
                return new NumericCastExpr(target, raw, loc(n));
            if (numeric(raw.type())) return new NumericCastExpr(target, raw, loc(n));
            return new CastExpr(target,raw,loc(n));
        }
        if(raw.type() instanceof NextResult from) {
            if (numeric(target)) return new NumericCastExpr(target, raw, loc(n));
            return new CastExpr(target,raw,loc(n));
        }
        if(target instanceof OptionalValue || raw.type() instanceof OptionalValue) {
            return numeric(raw.type()) || numeric(target) ? new NumericCastExpr(target,raw,loc(n)) : new CastExpr(target,raw,loc(n));
        }
        if(target instanceof OptionalReference || raw.type() instanceof OptionalReference) return new CastExpr(target,raw,loc(n));
        if(raw.type()==Kind.BOOLEAN && (target==Kind.ERASED || target instanceof Variable)) return new CastExpr(target,raw,loc(n));
        if((raw.type()==Kind.ERASED || raw.type() instanceof Variable) && target==Kind.BOOLEAN) return new CastExpr(target,raw,loc(n));
        if (raw.type() instanceof Callable from && target instanceof Callable to) {
            if (sharedErasedCallback(from, to)) return new CastExpr(to, raw, loc(n));
            if (UpstreamCallable.accepts(from) && UpstreamCallable.accepts(to))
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
                else if (streamRefinement && upstreamRuntime && (k == Kind.ERASED || k instanceof Variable))
                    operands.add(linkedScalarBoundary(input, destination, n));
                else operands.add(boundary(input,destination,n));
            }
            var call = indirectCall(from, operands.getFirst(), operands.subList(1, operands.size()), n);
            var result = to.result().carrier() == Kind.VOID ? call : boundary(call, to.result().carrier(), n);
            if (resultNullability == null && streamRefinement && reifiedStreamNullability())
                resultNullability = callbackNullability(new LocalRead(from, "$target", loc(n)), n);
            closures.add(new Closure(name, to, List.of(new Parameter(from, "$target")),
                    new Function("$invoke", to.result().carrier(), parameters,
                        List.of(stmt(to.result().carrier()==Kind.VOID?"eval":"return", null, null, result, List.of(), List.of(), n)), loc(n)),
                    false, loc(n), null, List.of(), resultDescriptor, null, null, resultNullability));
            return new ConstructExpr(to, name, List.of(raw), loc(n));
        }
        if (numeric(raw.type()) && (target == Kind.ERASED || target instanceof Variable || target instanceof Reference)
                || (raw.type() == Kind.ERASED || raw.type() instanceof Variable) && numeric(target))
            return new NumericCastExpr(target, raw, loc(n));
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
            var checked = specializedType(member.getTarget().getTypedParameter(parameters.get(i)).getFullType());
            var expected = memberArgumentKind(method, checked, call);
            var entryInput = expected instanceof Callable && projectionResult(method) ? checkedEntryCallbackInput(checked) : null;
            var argument = ungroup(expression);
            if (argument instanceof Tree.FunctionArgument lambda && expected instanceof Callable context) {
                // Construct inline lambdas at their checked result; stored callable
                // values still pass exact logical consumption without variance.
                result.add(lambda(lambda, context, projectionResult(method), entryInput));
            } else if (entryInput != null && argument instanceof Tree.QualifiedMemberExpression qualified
                    && qualified.getStaticMethodReference()) {
                result.add(entryMemberArgument(expression, checked));
            } else result.add(expr(expression));
        }
        return result;
    }
    private Kind memberArgumentKind(org.eclipse.ceylon.model.typechecker.model.Function method, Type checked, Node site) {
        checked = specializedType(checked);
        if (projectionResult(method) && checked.getDeclaration() == unit.getCallableDeclaration()) {
            var input = checkedEntryCallbackInput(checked);
            if (input != null) return entryMemberSignature(checked, input, site);
        }
        return scalar(checked, site);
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
    private List<Expr> arguments(Tree.InvocationExpression c,Callable streamCallback) {
        if (c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
            reject(c, "Only required positional arguments are executable");
        var args = new ArrayList<Expr>();
        for (var a : c.getPositionalArgumentList().getPositionalArguments()) {
            if (!(a instanceof Tree.ListedArgument)) reject(a, "Only listed required arguments are executable");
            var expression=((Tree.ListedArgument)a).getExpression();
            var formal = a.getParameter();
            args.add(streamCallback!=null && ungroup(expression) instanceof Tree.FunctionArgument lambda
                    ? lambda(lambda,streamCallback,true) : valueForParameter(expression, formal));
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
            var input = args.get(i);
            var declaration = primary.getDeclaration();
            boolean specializedOwner = declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class
                    ? usesAppliedClass(specializedType(target.getType()))
                    : declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                        && method.getTypeParameters().isEmpty() && target.getQualifyingType() != null
                        && (sourceMemberClasses.containsKey(method.getContainer())
                            || usesAppliedSupertype(target.getQualifyingType(), method.getContainer()));
            var k = specializedOwner ? scalar(applied, argument) : parameterKind(parameter,call);
            var checked = specializedOwner || declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class
                    || array != null && declared.resolveAliases().getDeclaration() == array.declaration()
                    ? applied : declared;
            exactStreams(argument.getExpression(), checked, argument);
            input = upstreamEmptyBoundary(input, argument.getExpression(), k);
            input = upstreamIterableArgument(input, argument.getExpression(), k, applied);
            input = iterationValue(input, k, argument.getExpression().getTypeModel(), applied, argument.getExpression());
            if (!declared.isExactly(applied)) {
                exactStreams(argument.getExpression(), applied, argument, true);
                if (primary instanceof Tree.ExtendedTypeExpression) {
                    var appliedKind = appliedParameter(parameter, applied, argument);
                    consume(input, appliedKind, argument);
                    input = boundary(input, appliedKind, argument);
                    if (k instanceof Variable) input = boundary(input, k, argument);
                }
            }
            if (parameter.getModel() instanceof Value initializer && arrayStorageParameter(initializer)) k = PUBLIC_LIST;
            consume(input,k,call);
            if (!specializedOwner && parameter.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                    && members.contains(method) && ordinarySourceSlot(root(method)))
                k = sourceLibrary ? appliedParameter(parameter, applied, argument) : memberParameterKind(method, i, call);
            args.set(i,boundary(input,k,call));
        }
    }
    private Kind stateScalar(Type type, Node n) {
        var kind = scalar(type, n);
        if (kind != Kind.BYTE && kind != Kind.INTEGER && kind != Kind.FLOAT && kind != Kind.BOOLEAN && kind != Kind.STRING
                && kind != Kind.ERASED && !(kind instanceof Reference) && !(kind instanceof NextResult)
                && !(kind instanceof OptionalReference) && !(kind instanceof OptionalValue) && kind!=Kind.NULLABLE_STRING)
            reject(n, "Properties require admitted non-null scalar, source-reference or type-parameter state/results");
        return kind;
    }
    private boolean arrayStorageParameter(Value value) {
        return array != null && sequenceStorageClass((Declaration) value.getContainer())
                && value.getType().resolveAliases().getDeclaration() == array.declaration();
    }
    private Kind propertyScalar(Value value,Node site) {
        if (arrayStorageParameter(value)) return PUBLIC_LIST;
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
        var source = specifier.getExpression();
        exactStreams(source, value.getType(), n);
        var expression = iterationValue(lowerValue(source, kind), kind, source.getTypeModel(), value.getType(), source);
        consume(expression, kind, n);
        var result=resultCarrier(value,kind,n);
        return new Function(memberBinding(value), result, List.of(),
                List.of(stmt("return", null, result, convertMemberResult(expression,kind,value,n), List.of(), List.of(), source)),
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
            result = iterationValue(lowerValue(source, kind), kind, source.getTypeModel(), value.getType(), source);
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
        boolean appliedProperty = !typeActuals.isEmpty()
                && appliedClassMembers.getOrDefault(owner, List.of()).contains(getter);
        if(!(elementAccess(value) || appliedProperty || publishedIterationOwners.contains(owner)) || !value.isShared() || value.isVariable())
            reject(getter,"Block getters require a read-only exact Iterable element refinement");
        functionResult=scalar(value.getType(),getter);
        return new Function(memberBinding(value),resultCarrier(value,functionResult,getter),List.of(),block(getter.getBlock()),
            loc(getter),value.isDefault()?BodyKind.OVERRIDABLE:BodyKind.IMPLEMENTED,bind(value));
    }
    private boolean referenceResultRefinement(Type actual, Type inherited, Declaration slot, Node site) {
        if (!actual.isSubtypeOf(inherited) || actual.isNothing()) return false;
        if (publishedIterationOwners.contains(owner) && CheckedLibraryExports.optionalHostScalar(inherited) != null
                && (actual.isExactly(unit.getIntegerType()) || actual.isExactly(unit.getFloatType()) || actual.isExactly(unit.getNullType())))
            return true;
        var published = publishedProtocolSlot(slot);
        if (!ordinarySourceSlot(slot) && (published == null || published.result() != Kind.ERASED)) return false;
        var from = scalar(actual, site);
        if (published != null && published.result() == Kind.ERASED)
            return from == Kind.STRING || from == Kind.NULLABLE_STRING || from instanceof Reference;
        var to = scalar(inherited, site);
        return sourceReferenceCarrier(from) && sourceReferenceCarrier(to)
                && ancestry(referenceModels.get((Reference)from)).contains(referenceModels.get((Reference)to));
    }
    private void signatureCompatible(Declaration implementation, Node n) {
        var container = (org.eclipse.ceylon.model.typechecker.model.ClassOrInterface)implementation.getContainer();
        if (!implementation.isActual()) return;
        if (sequenceAggregateSlots.contains(implementation.getRefinedDeclaration())
                && verifiedSequenceStreamClass(container)
                && implementation instanceof org.eclipse.ceylon.model.typechecker.model.Function function
                && sequencePair(function.getType(), function.getUnit()) != null && integerBounds(function, container.getType()))
            return;
        if (materializedSequenceSlots.contains(implementation.getRefinedDeclaration())
                && implementation instanceof org.eclipse.ceylon.model.typechecker.model.Function method
                && (sequenceOwner(container) || scopedSequenceClasses.containsKey(container) || storedRangeOwner(container)
                    || verifiedSequenceStreamClass(container))
                && sequenceShape(specializedType(method.getType())) != null
                && (integerBounds(method, container.getType())
                    || indexedProjectionSlots.contains(implementation.getRefinedDeclaration()) && sequenceProjectionResult(method)
                    || implementation.getRefinedDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Function ordered
                        && orderingContract(ordered) != null)) return;
        var upstreamSlot = upstreamIterationSlot(implementation);
        if (upstreamSlot != null) {
            if (upstreamSlot.equals("next")) {
                var result = scalar(((TypedDeclaration)implementation).getType(), n);
                if (!(result instanceof NextResult) && !(result.equals(OBJECT)
                        && upstreamIterationBase(container, n.getUnit()).arguments().getFirst().equals(OBJECT)))
                    reject(n, "Upstream Iterator.next requires a checked element-or-Finished result");
            }
            return;
        }
        if (equalityRefinement(implementation) || upstreamBoundRefinement(implementation) != null
                || upstreamOrdinaryRefinement(implementation) != null) return;
        for (var inherited : container.getInheritedMembers(implementation.getName())) {
            if (inherited == objectString && stringRefinement(implementation, unit)
                    && memberRoots.get(implementation) == objectString) continue;
            if (inherited == objectString || !members.contains(inherited) && publishedProtocolSlot(inherited) == null) {
                if (publishedIterationOwners.contains(container) && inherited != objectString) continue;
                reject(n, "Refinement of inherited runtime members is unsupported");
            }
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
                if (a.getParameterLists().size() != 1 || b.getParameterLists().size() != 1) reject(n, "Refinement requires one parameter list");
                var ap = a.getFirstParameterList().getParameters(); var bp = b.getFirstParameterList().getParameters();
                same &= ap.size() == bp.size();
                for (int i = 0; same && i < ap.size(); i++) {
                    same &= implementationReference.getTypedParameter(ap.get(i)).getFullType()
                            .isExactly(inheritedReference.getTypedParameter(bp.get(i)).getFullType());
                    if (same && publishedProtocolSlot(inherited) == null && !protocolMember(inherited) && !streamMember(inherited)
                            && (!genericMember(b) || ordinaryGenericOwnerMember(b))) {
                        var actual = scalar(ap.get(i).getType(), n);
                        var parent = scalar(usesAppliedSupertype(container.getType(), b.getContainer())
                                ? inheritedReference.getTypedParameter(bp.get(i)).getFullType() : bp.get(i).getType(), n);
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
                && (sourceOwners.contains(klass) || streamClassBodies.containsKey(klass))
                && !klass.isAnonymous() && !enumerations.containsKey(klass);
    }
    private boolean sourceClass(Declaration declaration) {
        return ordinarySourceClass(declaration) || appliedClassBodies.containsKey(declaration);
    }
    private void addAppliedSequenceContracts(ClassOrInterface model, List<Function> lowered, Node site) {
        var selected = new LinkedHashSet<Declaration>();
        for (var entry : appliedClassMembers.entrySet()) {
            if (!(entry.getKey() instanceof ClassOrInterface child) || child.isAbstract() || !child.inherits(model)) continue;
            for (var statement : entry.getValue()) {
                var declaration = VerifiedSequences.declaration(statement);
                if (declaration == null || !declaration.isShared()) continue;
                var inherited = model.getMember(declaration.getName(), null, false);
                if (inherited == null || inherited.getRefinedDeclaration() != declaration.getRefinedDeclaration()
                        || !hasAppliedClassDispatch(model, inherited)) continue;
                selected.add(inherited);
            }
        }
        for (var inherited : selected) {
            if (!(inherited instanceof org.eclipse.ceylon.model.typechecker.model.Function method)
                    || specializedType(method.getType()).getSupertype(unit.getSequentialDeclaration()) == null) continue;
            var binding = memberBinding(method);
            if (lowered.stream().anyMatch(function -> function.binding().equals(binding))) continue;
            var inputs = new ArrayList<Parameter>();
            for (var parameter : method.getFirstParameterList().getParameters())
                inputs.add(new Parameter(parameterKind(parameter, site), bind(parameter.getModel())));
            lowered.add(new Function(binding, memberResult(method, site), inputs, List.of(), loc(site), BodyKind.ABSTRACT, binding));
        }
    }

    private String sequenceSuperBinding(Declaration declaration) {
        return "$inherited" + memberBinding(declaration);
    }

    private void addSequenceSuperBridges(List<Function> lowered, Node site) {
        for (var body : sequenceDeclarations(sequences.sequence())) {
            var declaration = VerifiedSequences.declaration(body);
            if (!sequenceSuperDefaults.contains(declaration) || !(declaration instanceof Value value)) continue;
            var kind = scalar(specializedType(value.getType()), site);
            var bridge = sequenceSuperBinding(value);
            var inherited = new SuperCall(kind, NONEMPTY_SEQUENCE, memberBinding(value), List.of(), loc(site));
            lowered.add(new Function(bridge, kind, List.of(), List.of(collectReturn(inherited, site)), loc(site)));
        }
    }

    private boolean partialClassBody(ClassOrInterface model) {
        var body = appliedClassBodies.get(model);
        return body != null && appliedClassMembers.get(model).size() < body.syntax().getClassBody().getStatements().size();
    }
    private final Set<ClassOrInterface> sequenceTransportOwners = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean partialIterableInterface(ClassOrInterface model, Type satisfied) {
        var shape = sequenceShape(satisfied);
        return shape != null && shape.absence() == StreamAbsence.NONEMPTY && partialClassBody(model)
                && !sequenceTransportOwners.contains(model);
    }
    private boolean concreteNongenericSourceClass(Declaration declaration) {
        return declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && ordinarySourceClass(klass) && !klass.isAbstract() && klass.getTypeParameters().isEmpty();
    }
    private boolean abstractSourceClass(Declaration declaration) {
        return declaration instanceof org.eclipse.ceylon.model.typechecker.model.Class klass
                && ordinarySourceClass(klass) && klass.isAbstract();
    }
    private boolean executableAbstractClass(Declaration declaration) {
        return declaration instanceof ClassOrInterface owner && owner.isAbstract() && sourceClass(owner);
    }
    private Reference ordinarySuperclass(Tree.ClassDefinition syntax) {
        var extended = syntax.getExtendedType();
        var base = syntax.getDeclarationModel().getExtendedType().getDeclaration();
        var invocation = extended.getInvocationExpression();
        if (publishedNativeConstructorArities.containsKey(base) && libraryUnits.contains(current)) {
            if (invocation == null || !(invocation.getPrimary() instanceof Tree.ExtendedTypeExpression primary)
                    || primary.getDeclaration() != base) reject(extended, "The checked native parent requires positional construction");
            return required(references.get(base));
        }
        if (!sourceClass(owner) || !sourceClass(base)
                || invocation == null || !(invocation.getPrimary() instanceof Tree.ExtendedTypeExpression primary)
                || primary.getDeclaration() != base
                || ((org.eclipse.ceylon.model.typechecker.model.Class)base).getParameterList() == null)
            reject(extended, "Inheritance requires a nongeneric concrete source child and an ordinary source parent with a positional initializer");
        var applied = specializedType(required(((Tree.ExtendedTypeExpression)invocation.getPrimary()).getTarget()).getType());
        if (usesAppliedClass(applied)) return classApplication(applied, extended);
        validateApplication(applied, extended);
        return required(references.get(base));
    }
    private SuperInvocation superInvocation(Reference superclass, Tree.InvocationExpression invocation,
            Set<Declaration> incoming) {
        var base = (org.eclipse.ceylon.model.typechecker.model.Class)referenceModels.get(superclass);
        incomingSuperParameters = incoming;
        try {
            var args = arguments(invocation);
            var arity = publishedNativeConstructorArities.get(base);
            if (arity == null) consumeArguments(args, base.getParameterList().getParameters(), invocation);
            else {
                var formals = base.getParameterList().getParameters();
                if (args.size() != arity || formals.subList(arity, formals.size()).stream().anyMatch(parameter -> !parameter.isDefaulted()))
                    reject(invocation, "The checked native constructor requires its published positional arity");
                for (int i = 0; i < arity; i++) consume(args.get(i), scalar(formals.get(i).getType(), invocation), invocation);
            }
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
    private void addScopedViewContracts(ClassOrInterface model, List<Function> lowered, Node syntax,
            Set<Declaration> inheritedSlots) {
        for (var slot : materializedSequenceSlots) {
            if (!inheritedSlots.contains(slot) || !scopedViewDefaults.contains(slot) && emittedStreamSlot(slot)) continue;
            var binding = bind(slot);
            if (lowered.stream().anyMatch(method -> method.binding().equals(binding))) continue;
            var actual = model.getMember(slot.getName(), null, false);
            var declaration = sequenceContracts.get(slot);
            if (!scopedViewDefaults.contains(slot) || actual == null
                    || actual.getRefinedDeclaration() != slot
                    || actual.getContainer() != sequences.sequence().declaration()
                        && actual.getContainer() != sequences.sequential().declaration()
                    || !(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function))
                reject(syntax, "Sequence view requires its checked executable refinement of " + slot.getName());
            var contract = (org.eclipse.ceylon.model.typechecker.model.Function) declaration;
            var parameters = contract.getFirstParameterList().getParameters().stream()
                    .map(formal -> new Parameter(parameterKind(formal, syntax), bind(formal.getModel()))).toList();
            var inputs = parameters.stream().<Expr>map(parameter ->
                    new LocalRead(parameter.type(), parameter.binding(), loc(syntax))).toList();
            var invoke = new SuperCall(SEQUENTIAL, NONEMPTY_SEQUENCE, binding, inputs, loc(syntax));
            lowered.add(new Function(binding, SEQUENTIAL, parameters, List.of(collectReturn(invoke, syntax)), loc(syntax)));
        }
    }

    private Expr constructMemberClass(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression use,
            org.eclipse.ceylon.model.typechecker.model.Class model) {
        var lexical = (ClassOrInterface) model.getContainer();
        Expr receiver;
        if (use instanceof Tree.QualifiedTypeExpression qualified)
            receiver = expr(qualified.getPrimary());
        else receiver = enclosingInstance(lexical, use);
        if (!(receiver.type() instanceof Reference actual)) reject(call, "Member class requires a checked owning receiver");
        var at = loc(call);
        var prelude = new ArrayList<Statement>();
        receiver = snapshotArgument(receiver, prelude);
        var formals = model.getParameterList().getParameters();
        var written = CheckedArguments.written(call, formals);
        if (written == null || written.size() != formals.size()) reject(call, "Member class requires its checked initializer");
        var values = new Expr[formals.size()];
        for (var entry : written.entrySet()) {
            var expression = entry.getValue();
            var expected = use.getTarget().getTypedParameter(entry.getKey()).getFullType();
            var kind = scalar(expected, expression);
            var evaluated = lowerValue(expression, kind);
            consume(evaluated, kind, expression);
            values[formals.indexOf(entry.getKey())] = snapshotArgument(boundary(evaluated, kind, expression), prelude);
        }
        var arguments = new ArrayList<>(List.of(values));
        var application = specializedType(call.getTypeModel()).resolveAliases();
        var physical = (Reference) receiver.type();
        var representations = memberClassApplications.computeIfAbsent(model, ignored -> new ArrayList<>());
        var existing = representations.stream().filter(candidate -> candidate.receiver().equals(physical)
                && candidate.application().isExactly(application)).findFirst().orElse(null);
        if (existing != null) {
            arguments.add(receiver);
            return region(prelude, new ConstructExpr(existing.instance(), existing.instance().binding(), arguments, at), call);
        }
        var reference = new Reference("$localObject" + nextLocalObject++);
        representations.add(new MemberClassApplication(application, physical, reference));
        memberClassRepresentations.put(reference, application);
        var source = sourceMemberClasses.get(model);
        var syntax = source == null ? scopedSequenceClasses.get(model) : source.syntax();
        var previousUnit = unit;
        var previousSource = current;
        var previousActuals = typeActuals;
        try {
            if (source == null) {
                current = sequences.sequence().unit();
                unit = current.compilationUnit().getUnit();
            } else {
                current = source.unit();
                unit = current.compilationUnit().getUnit();
                var substitution = new IdentityHashMap<TypeParameter, Type>(typeActuals);
                for (var qualification = application; qualification != null; qualification = qualification.getQualifyingType())
                    substitution.putAll(qualification.getTypeArguments());
                typeActuals = substitution;
            }
            var result = constructLocalObject(syntax, model, syntax.getClassBody(), reference, arguments, receiver, lexical);
            return new RegionExpr(new Region(prelude, result), at);
        } finally {
            unit = previousUnit;
            current = previousSource;
            typeActuals = previousActuals;
        }
    }

    private Expr constructLocalObject(Node syntax, ClassOrInterface model, Tree.ClassBody body) {
        return constructLocalObject(syntax, model, body, new Reference("$localObject" + nextLocalObject++), List.of(), null, owner);
    }

    private Expr constructLocalObject(Node syntax, ClassOrInterface model, Tree.ClassBody body,
            Reference reference, List<Expr> initializer, Expr receiver, Declaration lexical) {
        references.put(model, reference);
        referenceModels.put(reference, model);
        parents.put(model, model.getSatisfiedTypes().stream().<Declaration>map(type -> type.resolveAliases().getDeclaration()).toList());
        if (objectString == null) objectString = required(unit.getObjectDeclaration().getDirectMember("string", null, false));
        if (!libraryUnits.contains(current)) sourceOwners.add(model);
        registerObjectMembers(model, body);
        model.getMembers().forEach(this::registerReferenceRefinement);
        registerGenericMemberVariables(model.getMembers());
        var enclosing = owner;
        var savedFormal = formalOwner;
        var savedInitializer = initializerContext;
        var savedResult = functionResult;
        var savedKinds = bindingKinds;
        var savedDefaults = memberDefaultExpressions.remove(model);
        var savedLoops = new ArrayDeque<>(loops);
        var frame = new Frame(true, model, lexical);
        if (receiver == null) frame.outer.addAll(bindingKinds.keySet());
        else {
            frame.usesEnclosingInstance = true;
            frame.enclosingCarrier = (Reference) receiver.type();
        }
        frames.push(frame);
        bindingKinds = new IdentityHashMap<>(bindingKinds);
        initializerContext = false;
        loops.clear();
        ObjectType object;
        try {
            object = objectType(syntax, frame);
        } finally {
            frames.pop();
            owner = enclosing;
            formalOwner = savedFormal;
            initializerContext = savedInitializer;
            functionResult = savedResult;
            bindingKinds = savedKinds;
            if (savedDefaults == null) memberDefaultExpressions.remove(model);
            else memberDefaultExpressions.put(model, savedDefaults);
            loops.clear();
            loops.addAll(savedLoops);
        }
        var arguments = new ArrayList<Expr>(initializer);
        arguments.addAll(captureArguments(frame.captureOrder.stream().map(frame.captured::get).toList(), loc(syntax)));
        if (frame.usesEnclosingInstance) arguments.add(receiver == null ? self(syntax) : receiver);
        streamObjects.add(object);
        return new ConstructExpr(reference, reference.binding(), arguments, loc(syntax));
    }

    private ObjectType objectType(Tree.Declaration syntax) {
        return objectType(syntax, null);
    }

    private ObjectType objectType(Node syntax, Frame local) {
        var singleton = syntax instanceof Tree.ObjectDefinition object ? object : null;
        var anonymous = syntax instanceof Tree.ObjectExpression object ? object : null;
        owner = local != null ? local.instance : singleton != null ? required(singleton.getAnonymousClass())
                : required(((Tree.Declaration) syntax).getDeclarationModel());
        formalOwner = syntax instanceof Tree.InterfaceDefinition;
        try {
            if (enumerations.containsKey(owner)) return enumerationType(enumerations.get(owner));
            boolean abstractClass = executableAbstractClass(owner);
            if (syntax instanceof Tree.Declaration declaration)
                annotations(declaration, local != null && !sourceMemberClasses.containsKey(declaration.getDeclarationModel()) ? Set.of() : abstractClass ? Set.of("shared", "abstract") : Set.of("shared"));
            var model = (ClassOrInterface)owner;
            var explicit = singleton != null ? singleton.getExtendedType() : anonymous != null ? anonymous.getExtendedType() : null;
            if (local != null && explicit != null
                    && !(model.getExtendedType().getDeclaration() == unit.getObjectDeclaration()
                        && explicit.getInvocationExpression() != null
                        && explicit.getInvocationExpression().getPositionalArgumentList() != null
                        && explicit.getInvocationExpression().getPositionalArgumentList().getPositionalArguments().isEmpty()))
                reject(syntax, "Local objects require Object construction without arguments");
            boolean ordinaryObject = local == null && singleton != null && singleton.getExtendedType() == null;
            boolean enumeratedCase = local == null && singleton != null && !ordinaryObject;
            var nativeObject = nativeObjects.get(model);
            if (ordinaryObject && !publishedSingletons.contains(model)
                    && (!sourceOwners.contains(owner) && nativeObject == null || singleton.getSatisfiedTypes() != null
                    || model.getExtendedType().getDeclaration() != unit.getBasicDeclaration()))
                reject(singleton, "Ordinary objects require an implicit Basic superclass and no interfaces");
            Reference superclass = null;
            var upstreamBase = upstreamIterationBase(model, unit);
            if (enumeratedCase) superclass = singletonSuperclass(singleton);
            else if (syntax instanceof Tree.ClassDefinition klass && klass.getExtendedType() != null
                    && !(model.getExtendedType().getDeclaration() == unit.getObjectDeclaration()
                        && klass.getExtendedType().getInvocationExpression() != null
                        && klass.getExtendedType().getInvocationExpression().getPositionalArgumentList() != null
                        && klass.getExtendedType().getInvocationExpression().getPositionalArgumentList().getPositionalArguments().isEmpty()))
                superclass = ordinarySuperclass(klass);
            if (upstreamBase != null) superclass = upstreamBase;
            validateTypeParameters(model, syntax);
            var stream=originalIterable==null?null:specializedType(model.getType().getSupertype(originalIterable));
            boolean publicFloatStream = false;
            var streamAbsence=model==originalIterable?StreamAbsence.OPEN
                    :(publishedAbstractOwners.contains(model) || !formalOwner) && nonemptyStream(stream)?StreamAbsence.NONEMPTY:StreamAbsence.NONE;
            if(!formalOwner && originalIterator!=null) {
                var cursor=model.getType().getSupertype(originalIterator);
                if(cursor!=null && stream!=null && !cursor.getTypeArgumentList().getFirst().isExactly(stream.getTypeArgumentList().getFirst()))
                    reject(syntax,"Classes satisfying both stream protocols require exactly matching element arguments");
            }
            if (formalOwner && model.getSatisfiedTypes().size() > 1 && !numericProtocols.contains(model) && !publishedIterationOwners.contains(model))
                reject(syntax, "Executable interfaces require at most one source-interface parent");
            var interfaces = new ArrayList<Reference>();
            var seen = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            if (superclass != null && upstreamBase == null) seen.addAll(ancestry(referenceModels.get(superclass)));
            for (var satisfied : streamProtocol(model) || upstreamBase != null ? List.<Type>of() : model.getSatisfiedTypes()) {
                var type = specializedType(satisfied).resolveAliases();
                if (pairStreamType(type, unit) && local == null) reject(syntax, "Fixed-pair producers require a listed stream");
                if (entryStreamType(type) && local == null) reject(syntax, "Entry producers require a listed stream");
                var ref = references.get(type.getDeclaration());
                if (ref == null || !(type.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Interface)
                        ) reject(syntax, "Satisfaction requires admitted source interfaces");
                var sequence = sequenceShape(type);
                if (sequence != null && sequence.absence() == StreamAbsence.NONEMPTY) {
                    element(sequence.element(), syntax);
                    // A checked class with a partial executable body exposes its
                    // iteration slots without inheriting unrelated collection obligations.
                    ref = partialIterableInterface(model, type) ? required(references.get(originalIterable)) : NONEMPTY_SEQUENCE;
                } else validateApplication(type, syntax);
                if (!sourceLibrary && publishedProtocols != null
                        && (publishedProtocols.owner(type.getDeclaration()) != null
                            || historicalSelfInterface((ClassOrInterface) type.getDeclaration()))) {
                    var arguments = type.getTypeArgumentList().stream().map(argument -> {
                        if (historicalSelfInterface(model) && argument.isExactly(model.getSelfType())) return PROTOCOL_SELF;
                        var carrier = scalar(argument, syntax);
                        return numeric(carrier) ? publicNumericBox(carrier) : carrier;
                    }).toList();
                    ref = new Reference(ref.binding(), arguments);
                }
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
            var initializerParameters = new IdentityHashMap<Declaration, State>();
            SuperInvocation superInvocation = null;
            if (singleton != null) {
                body = singleton.getClassBody();
                if (enumeratedCase)
                    superInvocation = superInvocation(superclass, singleton.getExtendedType().getInvocationExpression(), Set.of());
            } else if (anonymous != null) {
                body = anonymous.getClassBody();
            } else if (syntax instanceof Tree.ClassDefinition klass) {
                var cm = klass.getDeclarationModel();
                boolean appliedClass = appliedClassBodies.containsKey(cm);
                if (cm.isAbstract() && !abstractClass || !appliedClass && (klass.getCaseTypes() != null
                        || klass.getTypeConstraintList() != null) || klass.getParameterList() == null)
                    reject(klass, "Source classes require one positional initializer");
                body = klass.getClassBody();
                var incoming = superclass == null ? Set.<Declaration>of()
                        : Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
                for (var p : klass.getParameterList().getParameters()) {
                    var pm = required(p.getParameterModel());
                    if (p instanceof Tree.ValueParameterDeclaration value) annotations(value.getTypedDeclaration(), Set.of("shared", "actual"));
                    else if (!(p instanceof Tree.InitializerParameter)) reject(p, "State requires typed immutable constructor parameters");
                    if (!(pm.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Value v)
                            || v.isVariable() || pm.isDefaulted() || pm.isSequenced())
                        reject(p, "State requires immutable required constructor parameters");
                    signatureCompatible(pm.getModel(), p);
                    var kind = propertyScalar((Value)pm.getModel(),p);
                    var stored = stored(pm.getModel(), kind, false, p);
                    state.add(stored);
                    var parameter = new Parameter(kind, bind(pm.getModel())); parameters.add(parameter);
                    if (superclass != null) incoming.add(pm.getModel());
                    if (p instanceof Tree.InitializerParameter) initializerParameters.put(pm.getModel(), stored);
                    else initializer.add(stmt("store", stored.field(), null, new LocalRead(kind, parameter.binding(), loc(p)), List.of(), List.of(), p));
                }
                if(parameters.stream().mapToInt(p -> numeric(p.type())?2:1).sum()>254)
                    reject(klass.getParameterList(),"Constructor exceeds JVM parameter-slot limit (254 explicit slots)");
                if (upstreamBase != null) {
                    var at = loc(klass);
                    var descriptors = upstreamBase.arguments().stream().<Expr>map(kind ->
                            new NominalDescriptor(kind.equals(OBJECT) ? UpstreamIteration.OBJECT_DESCRIPTOR_OWNER
                                    : ((Reference)kind).binding(), at)).toList();
                    superInvocation = new SuperInvocation(descriptors, List.of(), at);
                } else if (superclass != null)
                    superInvocation = superInvocation(superclass, klass.getExtendedType().getInvocationExpression(), incoming);
            } else {
                var iface = (Tree.InterfaceDefinition)syntax;
                if (iface.getCaseTypes() != null && !numericProtocols.contains(model) && !publishedIterationOwners.contains(model)
                        && !(originalResources != null && originalResources.owns(model))
                        || iface.getTypeConstraintList() != null && !selfProtocols.contains(model) && !streamProtocol(model) || iface.getDynamic())
                    reject(iface, "Only plain direct interfaces are executable");
                body = iface.getInterfaceBody();
            }
            if (body.getImportList() != null && nativeObject == null) reject(body, "Object body imports are unsupported");
            var selected = appliedClassMembers.get(model);
            List<? extends Tree.Statement> statements = nativeObject != null ? nativeObject.properties()
                    : selected == null ? body.getStatements()
                    : body.getStatements().stream().filter(selected::contains).toList();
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
                if (statement instanceof Tree.ClassDefinition nested && sourceMemberClasses.containsKey(nested.getDeclarationModel())) continue;
                if (unselectedStreamBodies.contains(statement)) continue;
                var deferred = local == null || sourceMemberClasses.containsKey(model) ? null : deferredObjectMember(statement);
                if (deferred != null && !localObjectMembers.contains(deferred)) continue;
                if(streamProtocol(model) && !streamBodies.get(model).contains(statement)) continue;
                if (selectedSequenceBody() && !scopedSequenceClasses.containsKey(model) && !verifiedSequenceStreamClass(model)
                        && VerifiedSequences.declaration(statement) instanceof Declaration member
                        && member.isShared() && !selectedSequenceBodies.contains(statement)
                        && !initializerParameters.containsKey(member) && !storage.containsKey(member)) continue;
                try {
                    if (statement instanceof Tree.SpecifierStatement refinement && refinement.getRefinement()
                            && selectedSequenceBodies.contains(statement)) {
                        lowered.add(memberShortcut(refinement));
                        continue;
                    }
                    if (local != null && statement instanceof Tree.SpecifierStatement refinement
                            && refinement.getRefinement() && refinement.getSpecifierExpression() instanceof Tree.LazySpecifierExpression) {
                        var member = refinement.getDeclaration();
                        signatureCompatible(member, refinement);
                        lowered.add(memberShortcut(refinement));
                        continue;
                    }
                    if (statement instanceof Tree.SpecifierStatement refinement && refinement.getRefinement()
                            && (local != null || appliedClassBodies.containsKey(model) || streamClassBodies.containsKey(model))) {
                        var declaration = refinement.getDeclaration();
                        signatureCompatible(declaration, refinement);
                        var specifier = refinement.getSpecifierExpression();
                        if (declaration instanceof org.eclipse.ceylon.model.typechecker.model.Function) {
                            lowered.add(memberShortcut(refinement));
                            continue;
                        }
                        var value = (Value) declaration;
                        var kind = propertyScalar(value, refinement);
                        if (specifier instanceof Tree.LazySpecifierExpression) {
                            lowered.add(computedGetter(value, specifier, refinement, kind));
                        } else {
                            var field = stored(value, kind, false, refinement);
                            state.add(field);
                            var source = specifier.getExpression();
                            var expression = lowerValue(source, kind);
                            consume(expression, kind, source);
                            initializer.add(stmt("store", field.field(), null, boundary(expression, kind, source),
                                    List.of(), List.of(), refinement));
                        }
                        continue;
                    }
                    if (statement instanceof Tree.SpecifierStatement spec && !formalOwner
                            && (stringShortcut(spec) || spec.getRefinement() && (enumerationRefinement(spec.getDeclaration()) || elementAccess(spec.getDeclaration()))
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
                    if (publishedAbstractSlots.contains(member) && member instanceof TypedDeclaration formal) {
                        lowered.add(publishedFormal(formal, declaration));
                        continue;
                    }
                    signatureCompatible(member, declaration);
                    var parameter = initializerParameters.remove(member);
                    if (parameter != null) {
                        var read = new LocalRead(parameter.type(), bind(member), loc(declaration));
                        initializer.add(stmt("store", parameter.field(), null, read, List.of(), List.of(), declaration));
                        continue;
                    }
                    if (formalOwner && member.isActual() && member.isFormal())
                        reject(declaration, "Interface re-abstraction is unsupported");
                    if (formalOwner && !member.isShared()) reject(declaration, "Interface members must be shared declarations");
                    if (!formalOwner && member.isFormal()
                            && (!abstractClass || !member.isShared() || member.isActual()))
                        reject(declaration, "Class formal members require plain shared declarations in an abstract source class");
                    if (declaration instanceof Tree.AnyMethod method) {
                        var implementation = function(method);
                        lowered.add(implementation);
                        var reifiedOverride = upstreamReifiedOverride(method, implementation);
                        if (reifiedOverride != null) lowered.add(reifiedOverride);
                        var predicateOverride = upstreamOrdinaryOverride(model, method, implementation);
                        if (predicateOverride != null) lowered.add(predicateOverride);
                    } else if (declaration instanceof Tree.AttributeGetterDefinition getter) {
                        lowered.add(blockGetter(getter));
                    } else if (declaration instanceof Tree.AttributeDeclaration attribute) {
                        var specifier = attribute.getSpecifierOrInitializerExpression();
                        annotations(attribute, formalOwner ? Set.of("shared", "formal", "default", "actual")
                                : abstractClass && member.isFormal() ? Set.of("shared", "formal")
                                : ordinarySourceClass(owner) && specifier instanceof Tree.LazySpecifierExpression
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
                            var source = specifier.getExpression();
                            exactStreams(source, value.getType(), attribute);
                            var expression = iterationValue(lowerValue(source, kind), kind, source.getTypeModel(), value.getType(), source);
                            consume(expression, kind, attribute);
                            initializer.add(stmt("store", stored.field(), null, boundary(expression,kind,attribute), List.of(), List.of(), attribute));
                        } else {
                            if (value.isVariable()) reject(attribute, "Computed variable properties are unsupported");
                            if (!(specifier instanceof Tree.LazySpecifierExpression)) reject(attribute, "Only expression-bodied computed properties are executable");
                            lowered.add(computedGetter(value, specifier, attribute, kind));
                        }
                    } else reject(declaration, "Unsupported object member declaration");
                } catch (Rejected ignored) {}
                finally { loops.clear(); }
            }
            if (!initializerParameters.isEmpty()) reject(syntax, "Initializer parameters require a checked field declaration");
            var receiver = required(references.get(owner));
            lowered.addAll(memberDefaultExpressions.getOrDefault(owner, List.of()));
            if (owner == originalIterable) {
                if (reifiedStreamNullability()) lowered.add(elementNullabilityMethod(new BooleanLiteral(false, loc(syntax)), syntax));
                if (arraySequenceStorage) {
                    var at = loc(syntax);
                    var nullable = new MemberCall(Kind.BOOLEAN, new ThisExpr(receiver, at),
                            SEQUENCE_ADMITS_NULL, List.of(), at);
                    lowered.add(elementDescriptorMethod(new SelectExpr(NominalDescriptor.TYPE, nullable,
                            new NominalDescriptor(LanguageRuntime.ANYTHING, at),
                            new NominalDescriptor(UpstreamIteration.OBJECT_DESCRIPTOR_OWNER, at), at), syntax));
                }
                for (var member : streamBodies.get(originalIterable)) {
                    var slot = member.getDeclarationModel();
                    if (privateIterationOverrides.contains(slot)) lowered.add(iterationOverrideMarker(slot, false, syntax));
                }
            } else {
                if (observesPrivateStreamDescriptors && local != null && stream != null
                        && openVirtualAbsence(stream.getTypeArgumentList().getLast())) {
                    var absence = absenceValue(stream.getTypeArgumentList().getLast(), syntax);
                    lowered.add(new Function(STREAM_PERMITS_EMPTY, Kind.BOOLEAN, List.of(),
                            List.of(collectReturn(absence, syntax)), loc(syntax)));
                }
                if (reifiedStreamNullability() && stream != null) {
                    var element = stream.getTypeArgumentList().getFirst();
                    var at = loc(syntax);
                    Expr nullable = new BooleanLiteral(admitsNull(element), at);
                    Expr descriptor = arraySequenceStorage ? knownElementDescriptor(element, syntax) : null;
                    if (element.getDeclaration() instanceof TypeParameter && sequenceStorageClass(model)) {
                        var field = state.stream().filter(storage -> storage.type().equals(PUBLIC_LIST)).findFirst().orElseThrow();
                        var source = new FieldRead(field.type(), field.field(), at);
                        descriptor = runtimeElementDescriptor(source, syntax);
                        nullable = runtimeElementAdmitsNull(source, syntax);
                    } else if (element.getDeclaration() instanceof TypeParameter parameter && parameter.getContainer() == model
                            && verifiedSequenceStreamClass(model) && syntax instanceof Tree.ClassDefinition definition) {
                        for (var input : definition.getParameterList().getParameters()) {
                            var declaration = input.getParameterModel().getModel();
                            var type = sequenceShape(parameterType(input.getParameterModel()));
                            var field = storage.get(declaration);
                            if (type == null || !type.element().isExactly(element) || field == null) continue;
                            var value = new FieldRead(SEQUENTIAL, field, at);
                            var marker = new MemberCall(Kind.BOOLEAN, value, SEQUENCE_ADMITS_NULL, List.of(), at);
                            nullable = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.OR, nullable, marker, at);
                            if (descriptor == null && arraySequenceStorage) descriptor = privateElementDescriptor(value, syntax);
                        }
                    } else if (local != null && element.getDeclaration() instanceof TypeParameter parameter
                            && (sequenceElement(parameter) && scopedSequenceClasses.containsKey(model)
                                || originalIterable != null && parameter == originalIterable.getTypeParameters().getFirst()
                                    && libraryUnits.contains(current))) {
                        var source = enclosingInstance((Declaration) parameter.getContainer(), syntax);
                        nullable = new MemberCall(Kind.BOOLEAN, source, SEQUENCE_ADMITS_NULL, List.of(), at);
                        if (arraySequenceStorage) descriptor = privateElementDescriptor(source, syntax);
                    } else if (local != null && projectionParameter(element.getDeclaration())) {
                        var projected = producerElementNullability(element, syntax);
                        if (projected != null) nullable = projected;
                        if (arraySequenceStorage) descriptor = producerElementDescriptor(element, syntax);
                    } else if (observesPrivateStreamDescriptors && local != null && (openVirtualUnion(element)
                            || element.getDeclaration() instanceof TypeParameter parameter
                                    && bindingKinds.get(parameter) == Kind.BOOLEAN)) {
                        nullable = elementNullabilityValue(element, syntax, true);
                    }
                    lowered.add(elementNullabilityMethod(nullable, syntax));
                    if (descriptor != null) lowered.add(elementDescriptorMethod(descriptor, syntax));
                }
                for (var slot : privateIterationImplementations.getOrDefault(owner, List.of()))
                    lowered.add(iterationOverrideMarker(slot, true, syntax));
            }
            if(owner==arithmeticOwners.get("Integral")) lowered.add(new Function(bind(objectString),Kind.STRING,List.of(),List.of(),loc(syntax),BodyKind.ABSTRACT,bind(objectString)));
            if (local != null) {
                var captured = new ArrayList<>(local.captureOrder.stream().map(local.captured::get).toList());
                if (local.usesEnclosingInstance) captured.add(new Parameter(enclosingCarrier(local), "$outer"));
                if (captured.stream().mapToInt(parameter -> numeric(parameter.type()) && parameter.type() != Kind.BYTE ? 2 : 1).sum() > 254)
                    reject(syntax, "Local object capture exceeds JVM constructor parameter-slot limit");
                var initializeCaptures = new ArrayList<Statement>();
                for (var capture : captured) {
                    state.add(new State(capture.binding(), capture.type(), false, loc(syntax), null));
                    initializeCaptures.add(stmt("store", capture.binding(), null,
                            new LocalRead(capture.type(), capture.binding(), loc(syntax)), List.of(), List.of(), syntax));
                }
                parameters.addAll(captured);
                initializer.addAll(0, initializeCaptures);
            }
            SingletonOwnership ownership = ordinaryObject ? new FirstAccessObject(singleton.getDeclarationModel().getName())
                    : enumeratedCase ? SingletonHolder.INSTANCE : null;
            if (rangeSequenceSurface && !abstractClass && storedRangeOwner(model))
                for (var slot : rangeSequenceSlots) {
                    if (!materializedSequenceSlots.contains(slot)) continue;
                    var actual = model.getMember(slot.getName(), null, false);
                    boolean inherited = sequenceOrderDefaults.contains(slot) && actual != null
                            && actual.getRefinedDeclaration() == slot
                            && actual.getContainer() == sequences.sequence().declaration()
                            && sequenceDeclarations(sequences.sequence()).stream().anyMatch(statement ->
                                selectedSequenceBodies.contains(statement) && VerifiedSequences.declaration(statement) == actual);
                    if (!inherited && lowered.stream().noneMatch(method -> method.binding().equals(bind(slot))))
                        reject(syntax, "Range view requires its checked executable refinement of " + slot.getName());
                }
            if (abstractClass && sequenceTransportOwners.contains(model) && !typeActuals.isEmpty()) {
                if (rangeSequenceSurface) interfaces.addAll(sequenceSlotCarriers(rangeSequenceSlots));
                addAppliedSequenceContracts(model, lowered, syntax);
                if (interfaces.contains(NONEMPTY_SEQUENCE)) addSequenceSuperBridges(lowered, syntax);
            }
            if (sequences != null && !materializedSequenceSlots.isEmpty()) {
                if (model == sequences.arraySequence().declaration()) {
                    if (scopedViewDispatch) addScopedViewContracts(model, lowered, syntax, scopedViewDefaults);
                    interfaces.addAll(sequenceSlotCarriers(materializedSequenceSlots));
                } else if (scopedViewDispatch && (scopedSequenceClasses.containsKey(model)
                        || composedViewDispatch && verifiedSequenceStreamClass(model))) {
                    addScopedViewContracts(model, lowered, syntax, materializedSequenceSlots);
                    interfaces.addAll(sequenceSlotCarriers(materializedSequenceSlots));
                }
            }
            return new ObjectType(required(references.get(owner)), formalOwner, abstractClass, superclass, interfaces, superInvocation,
                    state, parameters, initializer, lowered, streamAbsence, loc(syntax), ownership,
                    formalOwner || sourceLibrary ? List.of() : runtimeProtocolDefaults(model));
        } finally { owner = null; formalOwner = false; }
    }

    private List<PublishedProtocols.Companion> runtimeProtocolDefaults(ClassOrInterface model) {
        if (publishedProtocols == null) return List.of();
        var companions = new LinkedHashSet<PublishedProtocols.Companion>();
        collectProtocolDefaults(model, companions);
        return List.copyOf(companions);
    }

    private boolean historicalSelfInterface(ClassOrInterface model) {
        return upstreamRuntime && numericRoles.getOrDefault(model, 0) == 4;
    }

    private void collectProtocolDefaults(ClassOrInterface model, Set<PublishedProtocols.Companion> companions) {
        for (var type : model.getSatisfiedTypes()) if (type.getDeclaration() instanceof ClassOrInterface parent) {
            var companion = publishedProtocols.companion(publishedProtocols.owner(parent));
            if (companion != null) companions.add(companion);
            collectProtocolDefaults(parent, companions);
        }
    }

}
