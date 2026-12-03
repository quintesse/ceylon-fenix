package org.eclipse.ceylon.compiler.typechecker.semantic;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection.*;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Disposition.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.PlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedLeaf;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedDeclaration;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedPlatformUse;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.SelectedRefinement;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.compiler.typechecker.util.NativeUtil;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;

final class LanguageJvmDeclarations {
    private record Candidate(Tree.Declaration node, Candidate parent, boolean topLevel,
                             BackendSelection declared, BackendSelection effective) {
        Declaration model() { return node.getDeclarationModel(); }

        int line() {
            var identifier = node.getIdentifier();
            return (identifier == null ? node.getToken() : identifier.getToken()).getLine();
        }
    }

    private record Shortcut(Candidate enclosing, Tree.SpecifierStatement syntax) {}

    private LanguageJvmDeclarations() {}

    static UnitResult select(CheckedUnit unit, List<String> counterparts, Map<Declaration, Member> symbols,
                             List<Diagnostic> diagnostics, VerifiedJvmLeaves.Body leaf, Set<Declaration> ownerRoots,
                             CheckedDeclarationGraph.Builder graph) throws IOException {
        var root = unit.compilationUnit();
        var declarations = new ArrayList<Candidate>();
        var sites = new IdentityHashMap<Declaration, Candidate>();
        var uses = new ArrayList<PlatformUse>();
        var leafUses = new ArrayList<PlatformUse>(1);
        boolean retainSelection = VerifiedLanguageSourceSet.retainsSelection(unit)
                || root.getDeclarations().stream().anyMatch(node -> ownerRoots.contains(node.getDeclarationModel()));
        List<SelectedPlatformUse> selectedUses = retainSelection ? new ArrayList<>() : List.of();
        var shortcuts = new ArrayList<Shortcut>();
        SemanticPipeline.visit(root, new Visitor() {
            private Candidate enclosing;
            private Node bodyOwner;
            private boolean metadata;

            @Override public void visit(Tree.Declaration node) {
                var previous = enclosing;
                var previousOwner = bodyOwner;
                var declared = backend(node);
                var effective = previous == null ? COMMON : previous.effective();
                // A whole JS subtree is excluded, including declarations without their own native annotation.
                if (effective != OTHER && declared != COMMON) effective = declared;
                var topLevel = root.getDeclarations().contains(node);
                var candidate = new Candidate(node, previous, topLevel, declared, effective);
                var model = node.getDeclarationModel();
                if (model != null && (topLevel || model.isClassOrInterfaceMember() || declared != COMMON)) {
                    declarations.add(candidate);
                    sites.put(model, candidate);
                    bodyOwner = node;
                }
                enclosing = candidate;
                super.visit(node);
                enclosing = previous;
                bodyOwner = previousOwner;
            }

            @Override public void visit(Tree.SpecifierStatement statement) {
                var previous = bodyOwner;
                if (enclosing != null && statement.getRefinement() && enclosing.effective() != OTHER) {
                    shortcuts.add(new Shortcut(enclosing, statement));
                    bodyOwner = statement;
                }
                super.visit(statement);
                bodyOwner = previous;
            }

            @Override public void visit(Tree.AnnotationList annotations) {
                var previous = metadata;
                metadata = true;
                super.visit(annotations);
                metadata = previous;
            }

            @Override public void visit(Tree.InvocationExpression expression) {
                record(expression);
                super.visit(expression);
            }

            @Override public void visit(Tree.OperatorExpression expression) {
                record(expression);
                super.visit(expression);
            }

            private void record(Tree.Term expression) {
                if (bodyOwner != null && enclosing.effective() != OTHER && counterparts.isEmpty())
                    graph.reference(bodyOwner, enclosing.model(), expression, metadata);
            }

            @Override public void visit(Tree.MemberOrTypeExpression expression) {
                record(expression);
                var declaration = expression.getDeclaration();
                var member = symbols.get(declaration);
                if (member != null && (enclosing == null || enclosing.effective() != OTHER) && counterparts.isEmpty()) {
                    var use = new PlatformUse(expression.getToken().getLine(), member, declaration.getUnit().getFullPath());
                    uses.add(use);
                    if (retainSelection) selectedUses.add(new SelectedPlatformUse(expression, use));
                    if (leaf != null && expression == leaf.member()) leafUses.add(use);
                }
                super.visit(expression);
            }
        });

        var headerLinks = new IdentityHashMap<Candidate, Candidate>();
        var inheritedStatements = new IdentityHashMap<Candidate, Set<Tree.Statement>>();
        for (var implementation : declarations) {
            if (implementation.declared() != JVM || implementation.effective() != JVM) continue;
            var header = ModelUtil.getNativeHeader(implementation.model());
            var headerSite = sites.get(header);
            if (headerSite == null || !header.isNativeHeader()
                    || ModelUtil.getNativeDeclaration(header, Backend.Java) != implementation.model()) continue;
            headerLinks.put(implementation, headerSite);
            var body = switch (implementation.node()) {
                case Tree.ClassDefinition definition -> definition.getClassBody();
                case Tree.InterfaceDefinition definition -> definition.getInterfaceBody();
                case Tree.ObjectDefinition definition -> definition.getClassBody();
                default -> null;
            };
            Set<Tree.Statement> inherited = Collections.newSetFromMap(new IdentityHashMap<>());
            if (body != null) inherited.addAll(NativeUtil.mergeStatements(body, headerSite.node(), Backend.Java));
            inheritedStatements.put(headerSite, inherited);
        }

        var branches = new ArrayList<Branch>();
        List<SelectedDeclaration> selectedDeclarations = retainSelection ? new ArrayList<>() : List.of();
        SelectedLeaf selection = null;
        for (var candidate : declarations) {
            var model = candidate.model();
            var disposition = CEYLON;
            if (candidate.effective() == OTHER) disposition = EXCLUDED;
            else if (!counterparts.isEmpty() || !selectedInHeader(candidate, inheritedStatements)
                    || candidate.declared() == HEADER && (!ModelUtil.isImplemented(model)
                       || ModelUtil.getNativeDeclaration(model, Backend.Java) != null))
                disposition = CONTRACT;
            var linkedHeader = headerLinks.get(candidate);
            var branch = new Branch(model.getName(), candidate.line(), candidate.node().getNodeType(),
                    candidate.topLevel(), candidate.declared(), candidate.effective(),
                    disposition, linkedHeader == null ? 0 : linkedHeader.line());
            branches.add(branch);
            graph.declaration(unit, candidate.node(), linkedHeader == null ? null : linkedHeader.node(), branch, counterparts);
            if (retainSelection && (disposition == CEYLON || disposition == CONTRACT && !counterparts.isEmpty()))
                selectedDeclarations.add(new SelectedDeclaration(candidate.node(),
                        linkedHeader == null ? null : linkedHeader.node(), branch));
            if (leaf != null && candidate.node() == leaf.implementation()
                    && linkedHeader != null && linkedHeader.node() == leaf.header() && disposition == CEYLON
                    && leafUses.size() == 1 && leafUses.getFirst().member().key().equals(leaf.platform()))
                selection = new SelectedLeaf(leaf, branch, leafUses.getFirst());
        }
        if (leaf != null && selection == null)
            throw new IOException("Verified JVM leaf is not selected with its native header and platform member: "
                    + unit.sourceName());
        var refinements = new ArrayList<SelectedRefinement>();
        if (counterparts.isEmpty()) for (var shortcut : shortcuts) {
            var enclosing = shortcut.enclosing();
            var statement = shortcut.syntax();
            var merged = inheritedStatements.get(enclosing);
            if (!selectedInHeader(enclosing, inheritedStatements) || merged != null && !merged.contains(statement))
                continue;
            var declaration = statement.getDeclaration();
            if (declaration != null && declaration.getContainer() instanceof ClassOrInterface owner
                    && statement.getRefined() != null && statement.getSpecifierExpression() != null) {
                var refinement = new SelectedRefinement(statement, owner, declaration, statement.getRefined(),
                        statement.getSpecifierExpression().getExpression(), enclosing.effective());
                graph.refinement(unit, refinement);
                if (retainSelection) refinements.add(refinement);
            }
        }
        return new UnitResult(unit, counterparts, diagnostics, branches, uses, selection, selectedDeclarations, selectedUses, refinements);
    }

    private static boolean selectedInHeader(Candidate candidate, Map<Candidate, Set<Tree.Statement>> inheritedStatements) {
        // Signatures and replaced statements belong to the header contract. Only merged body
        // statements and their descendants contribute code from the paired header.
        for (var child = candidate; child.parent() != null; child = child.parent()) {
            var inherited = inheritedStatements.get(child.parent());
            if (inherited != null) return inherited.contains(child.node());
        }
        return true;
    }

    private static BackendSelection backend(Tree.Declaration node) {
        var backends = TreeUtil.getNativeBackend(node.getAnnotationList(), null);
        if (backends.none()) return COMMON;
        if (backends.header()) return HEADER;
        return backends.supports(Backend.Java) ? JVM : OTHER;
    }
}
