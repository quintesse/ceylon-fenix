package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.analyzer.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.*;

/** Phase barriers follow the ordinary legacy frontend; no module loader is involved. */
final class SemanticPipeline {
    private SemanticPipeline() {}

    static Visitor checked(Visitor visitor) {
        return visitor.setExceptionHandler((exception, node) -> {
            throw new IllegalStateException("Semantic visitor failed at " + node.getNodeType()
                    + " " + node.getLocation(), exception);
        });
    }

    static void visit(Tree.CompilationUnit root, Visitor visitor) { root.visit(checked(visitor)); }

    static void declarations(List<CheckedUnit> batch) {
        for (var unit : batch) {
            var root = unit.compilationUnit();
            visit(root, new Validator());
            // Descriptor literals were processed before the module visitor, as in PhasedUnit.
            if (!SourceModules.isDescriptor(root.getUnit().getFilename())) visit(root, new LiteralVisitor());
            visit(root, new DeclarationVisitor(root.getUnit()) {
                @Override protected boolean shouldIgnoreOverload(Declaration a, Declaration b) { return false; }
                @Override protected boolean isAllowedToChangeModel(Declaration d) { return true; }
            });
            visit(root, new LocalDeclarationVisitor());
        }
    }

    static void imports(List<CheckedUnit> batch) {
        for (var unit : batch) visit(unit.compilationUnit(), new ImportVisitor(null));
    }
    static void remaining(List<CheckedUnit> batch) { imports(batch); afterImports(batch); }
    static void remainingBundledBootstrap(List<CheckedUnit> batch) {
        imports(batch);
        refine(batch);
        TypeCache.doWithCaching(() -> expressionsAndFlow(batch));
    }
    static void afterImports(List<CheckedUnit> batch) {
        refine(batch);
        expressionsAndFlow(batch);
    }
    private static void refine(List<CheckedUnit> batch) {
        for (var unit : batch) {
            var root = unit.compilationUnit();
            visit(root, new DefaultTypeArgVisitor());
            visit(root, new SupertypeVisitor(false));
            visit(root, new TypeVisitor(null));
        }
        for (var unit : batch) {
            var root = unit.compilationUnit();
            Type.resetDepth(0);
            visit(root, new AliasVisitor());
            visit(root, new SupertypeVisitor(true));
            visit(root, new InheritanceVisitor());
            visit(root, new RefinementVisitor());
        }
    }
    private static void expressionsAndFlow(List<CheckedUnit> batch) {
        for (var unit : batch) {
            var root = unit.compilationUnit();
            Type.resetDepth(-100);
            visit(root, new ExpressionVisitor(null));
            visit(root, new VisibilityVisitor());
            visit(root, new AnnotationVisitor());
            visit(root, new TypeArgumentVisitor());
        }
        for (var unit : batch) {
            var root = unit.compilationUnit();
            visit(root, new TypeHierarchyVisitor());
            visit(root, new ControlFlowVisitor());
            try (var flowFacts = new SpecificationVisitor.FlowFacts(root)) {
                for (var declaration : root.getUnit().getDeclarations()) {
                    if (declaration.getName() != null || declaration instanceof Constructor) {
                        visit(root, new SpecificationVisitor(declaration, flowFacts));
                        if (declaration instanceof TypeDeclaration type) visit(root, new SelfReferenceVisitor(type));
                    }
                }
            }
        }
    }
}
