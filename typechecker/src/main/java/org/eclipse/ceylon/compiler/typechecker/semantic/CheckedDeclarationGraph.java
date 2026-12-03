package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Reference;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.*;

/** Identities belong to the one verified checker invocation that populated this index. */
public final class CheckedDeclarationGraph {
    public record Site(CheckedUnit unit, Node syntax, Declaration declaration, Branch branch,
                       Tree.Declaration nativeHeader, SelectedRefinement shortcut, List<String> nativeProviders) {
        public boolean executable() { return branch == null || branch.disposition() == Disposition.CEYLON; }
        public String location() { return unit.sourceName() + ":" + syntax.getToken().getLine(); }
    }

    public enum EdgeKind {
        CONTAINER, HEADER, REFINES, EXTENDS, SATISFIES, CASE, ALIAS, TYPE_PARAMETER, BOUND, RESULT, PARAMETER,
        TYPE_ARGUMENT, QUALIFIER, READ, CALL, DEFAULT_ARGUMENT, OPERATOR, METADATA, LOCAL
    }

    /** The checked type or reference carries applied arguments and qualifying types before JVM erasure. */
    public record Edge(Site source, Node syntax, Declaration lexicalOwner, EdgeKind kind,
                       Declaration target, Type type, Reference reference) {}
    private record Use(Tree.Term expression, Declaration lexicalOwner, boolean metadata) {}

    static final class Builder {
        private final Map<Node, List<Use>> uses = new IdentityHashMap<>();
        private final List<Site> sites = new ArrayList<>();

        void reference(Node owner, Declaration lexicalOwner, Tree.Term expression, boolean metadata) {
            uses.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(new Use(expression, lexicalOwner, metadata));
        }

        void declaration(CheckedUnit unit, Tree.Declaration syntax, Tree.Declaration header, Branch branch, List<String> providers) {
            sites.add(new Site(unit, syntax, syntax.getDeclarationModel(), branch, header, null, providers));
        }

        void refinement(CheckedUnit unit, SelectedRefinement refinement) {
            sites.add(new Site(unit, refinement.syntax(), refinement.declaration(), null, null, refinement, List.of()));
        }

        CheckedDeclarationGraph build(List<UnitResult> units) { return new CheckedDeclarationGraph(sites, uses, units); }
    }

    private final List<Site> sites;
    private final Map<Declaration, List<Site>> declarations = new IdentityHashMap<>();
    private final Map<Node, Site> syntax = new IdentityHashMap<>();
    private final Map<Node, Site> expressionSites = new IdentityHashMap<>();
    private final Map<Node, List<Use>> uses = new IdentityHashMap<>();
    private final Map<String, List<Use>> unitUses = new LinkedHashMap<>();
    private final Map<String, UnitResult> units;

    private CheckedDeclarationGraph(List<Site> sites, Map<Node, List<Use>> uses, List<UnitResult> units) {
        this.sites = List.copyOf(sites);
        var indexedUnits = new LinkedHashMap<String, UnitResult>();
        for (var unit : units) indexedUnits.put(unit.unit().sourceName(), unit);
        this.units = Collections.unmodifiableMap(indexedUnits);
        for (var site : sites) {
            if (syntax.put(site.syntax(), site) != null)
                throw new IllegalStateException("Duplicate checked syntax at " + site.location());
            declarations.computeIfAbsent(site.declaration(), ignored -> new ArrayList<>()).add(site);
            if (site.syntax() instanceof Tree.ObjectDefinition object)
                declarations.computeIfAbsent(object.getAnonymousClass(), ignored -> new ArrayList<>()).add(site);
            if (site.executable() && uses.containsKey(site.syntax())) {
                var references = List.copyOf(uses.get(site.syntax()));
                this.uses.put(site.syntax(), references);
                unitUses.computeIfAbsent(site.unit().sourceName(), ignored -> new ArrayList<>()).addAll(references);
                for (var use : references) expressionSites.put(use.expression(), site);
            }
        }
        declarations.replaceAll((ignored, group) -> List.copyOf(group));
        unitUses.replaceAll((ignored, group) -> List.copyOf(group));
    }

    public List<Site> sites() { return sites; }
    public List<Site> sites(Declaration declaration) { return declarations.getOrDefault(declaration, List.of()); }
    public Site site(Node node) { return Objects.requireNonNull(syntax.get(node), "Unchecked source site"); }
    public Site expressionSite(Node node) { return expressionSites.get(node); }
    public UnitResult unit(String path) { return Objects.requireNonNull(units.get(path), path); }

    public Site root(Declaration declaration) {
        return sites(declaration).stream().filter(site -> site.branch() != null && site.branch().topLevel())
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing verified declaration " + declaration));
    }

    public List<Edge> signature(Site site) {
        var edges = new ArrayList<Edge>();
        var visited = Collections.newSetFromMap(new IdentityHashMap<Type, Boolean>());
        var declaration = site.declaration();
        if (declaration.getContainer() instanceof Declaration container) add(edges, site, EdgeKind.CONTAINER, container);
        if (site.nativeHeader() != null) add(edges, site, EdgeKind.HEADER, site.nativeHeader().getDeclarationModel());
        var refined = site.shortcut() == null ? declaration.getRefinedDeclaration() : site.shortcut().inherited();
        if (refined != null && refined != declaration) add(edges, site, EdgeKind.REFINES, refined);
        var model = site.syntax() instanceof Tree.ObjectDefinition object
                ? object.getAnonymousClass() : declaration;
        if (model instanceof TypeDeclaration type) {
            type(edges, site, type.isAlias() ? EdgeKind.ALIAS : EdgeKind.EXTENDS, type.getExtendedType(), visited);
            for (var parent : type.getSatisfiedTypes()) type(edges, site, EdgeKind.SATISFIES, parent, visited);
            if (type.getCaseTypes() != null)
                for (var member : type.getCaseTypes()) type(edges, site, EdgeKind.CASE, member, visited);
            parameters(edges, site, type.getTypeParameters(), visited);
            if (type instanceof Class klass && klass.getParameterList() != null)
                for (var parameter : klass.getParameterList().getParameters())
                    type(edges, site, EdgeKind.PARAMETER, parameter.getType(), visited);
        }
        if (declaration instanceof TypedDeclaration typed) type(edges, site, EdgeKind.RESULT, typed.getType(), visited);
        if (declaration instanceof Function function) {
            parameters(edges, site, function.getTypeParameters(), visited);
            for (var list : function.getParameterLists())
                for (var parameter : list.getParameters())
                    type(edges, site, EdgeKind.PARAMETER, parameter.getType(), visited);
        }
        return List.copyOf(edges);
    }

    private static void parameters(List<Edge> edges, Site site,
            List<org.eclipse.ceylon.model.typechecker.model.TypeParameter> parameters, Set<Type> visited) {
        for (var parameter : parameters) {
            add(edges, site, EdgeKind.TYPE_PARAMETER, parameter);
            for (var bound : parameter.getSatisfiedTypes()) type(edges, site, EdgeKind.BOUND, bound, visited);
            if (parameter.getCaseTypes() != null)
                for (var member : parameter.getCaseTypes()) type(edges, site, EdgeKind.CASE, member, visited);
        }
    }

    private static void add(List<Edge> edges, Site site, EdgeKind kind, Declaration declaration) {
        edges.add(new Edge(site, site.syntax(), site.declaration(), kind, declaration, null, null));
    }

    private static void type(List<Edge> edges, Site site, EdgeKind kind, Type type, Set<Type> visited) {
        if (type == null) return;
        edges.add(new Edge(site, site.syntax(), site.declaration(), kind, type.getDeclaration(), type, null));
        if (!visited.add(type)) return;
        type(edges, site, EdgeKind.QUALIFIER, type.getQualifyingType(), visited);
        for (var argument : type.getTypeArgumentList()) type(edges, site, EdgeKind.TYPE_ARGUMENT, argument, visited);
        if (type.isUnion())
            for (var member : type.getCaseTypes()) type(edges, site, EdgeKind.CASE, member, visited);
        if (type.isIntersection())
            for (var member : type.getSatisfiedTypes()) type(edges, site, EdgeKind.SATISFIES, member, visited);
    }

    public List<Edge> expressions(Site site) {
        var edges = new ArrayList<Edge>();
        for (var use : uses.getOrDefault(site.syntax(), List.of())) {
            var expression = use.expression();
            var member = switch (expression) {
                case Tree.MemberOrTypeExpression read -> read;
                case Tree.InvocationExpression call when call.getPrimary() instanceof Tree.MemberOrTypeExpression read -> read;
                default -> null;
            };
            var target = member == null ? null : member.getDeclaration();
            var kind = use.metadata() ? EdgeKind.METADATA
                    : expression instanceof Tree.OperatorExpression ? EdgeKind.OPERATOR
                    : target != null && (target.isParameter() || !target.isToplevel() && !target.isClassOrInterfaceMember())
                            ? EdgeKind.LOCAL
                    : expression instanceof Tree.InvocationExpression ? EdgeKind.CALL : EdgeKind.READ;
            var owner = site.shortcut() == null ? use.lexicalOwner() : site.declaration();
            edges.add(new Edge(site, expression, owner, kind, target, expression.getTypeModel(), member == null ? null : member.getTarget()));
            if (kind == EdgeKind.CALL && target instanceof Function function && !function.getParameterLists().isEmpty()
                    && expression instanceof Tree.InvocationExpression call && call.getPositionalArgumentList() != null) {
                var parameters = function.getFirstParameterList().getParameters();
                for (int i = call.getPositionalArgumentList().getPositionalArguments().size(); i < parameters.size(); i++) {
                    var parameter = parameters.get(i);
                    if (parameter.isDefaulted()) edges.add(new Edge(site, expression, owner, EdgeKind.DEFAULT_ARGUMENT,
                            parameter.getModel(), parameter.getType(), member.getTarget()));
                }
            }
        }
        return List.copyOf(edges);
    }

    /** Existing artifact records include metadata and all nested reference sites in the attributed syntax range. */
    public Set<String> attributedReferences(String source, Node syntax) {
        var names = new java.util.TreeSet<String>();
        for (var use : unitUses.getOrDefault(source, List.of())) {
            if (use.expression() instanceof Tree.MemberOrTypeExpression read
                    && read.getStartIndex() >= syntax.getStartIndex() && read.getEndIndex() <= syntax.getEndIndex()) {
                var target = read.getDeclaration();
                if (target != null && !target.isParameter())
                    names.add(target.getRefinedDeclaration().getQualifiedNameString());
            }
        }
        return names;
    }
}
