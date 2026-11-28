package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Shared checked generator, optional guard and yield of a single-cursor comprehension. */
record CheckedProducerSyntax(Tree.Comprehension comprehension, Tree.ForComprehensionClause generator,
                             Tree.ValueIterator iterator, Tree.IfComprehensionClause guard,
                             Tree.ExpressionComprehensionClause yield) {
    static CheckedProducerSyntax from(Tree.SequenceEnumeration producer) {
        var arguments = producer.getSequencedArgument();
        if (arguments == null || arguments.getPositionalArguments().size() != 1
                || !(arguments.getPositionalArguments().getFirst() instanceof Tree.Comprehension comprehension)
                || !(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause generator)
                || !(generator.getForIterator() instanceof Tree.ValueIterator iterator)) return null;
        var result = generator.getComprehensionClause();
        var guard = result instanceof Tree.IfComprehensionClause condition ? condition : null;
        if (guard != null) result = guard.getComprehensionClause();
        return result instanceof Tree.ExpressionComprehensionClause yield
                ? new CheckedProducerSyntax(comprehension, generator, iterator, guard, yield) : null;
    }
}

