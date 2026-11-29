package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Retain the exact checked clauses and terminal expression used by the cursor emitters. */
record CheckedProducerSyntax(Tree.Comprehension comprehension, Tree.ForComprehensionClause generator,
                             Tree.ValueIterator iterator, Tree.IfComprehensionClause guard,
                             Tree.ExpressionComprehensionClause yield) {
    record Nested(Tree.Comprehension comprehension, Tree.ForComprehensionClause outer, Tree.ValueIterator outerIterator,
                  Tree.ForComprehensionClause inner, Tree.ValueIterator innerIterator, Tree.ExpressionComprehensionClause yield) {}

    private static Tree.Comprehension comprehension(Tree.SequenceEnumeration producer) {
        var arguments = producer.getSequencedArgument();
        return arguments != null && arguments.getPositionalArguments().size() == 1
                && arguments.getPositionalArguments().getFirst() instanceof Tree.Comprehension comprehension ? comprehension : null;
    }

    static CheckedProducerSyntax from(Tree.SequenceEnumeration producer) {
        var comprehension = comprehension(producer);
        if (comprehension == null
                || !(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause generator)
                || !(generator.getForIterator() instanceof Tree.ValueIterator iterator)) return null;
        var result = generator.getComprehensionClause();
        var guard = result instanceof Tree.IfComprehensionClause condition ? condition : null;
        if (guard != null) result = guard.getComprehensionClause();
        return result instanceof Tree.ExpressionComprehensionClause yield
                ? new CheckedProducerSyntax(comprehension, generator, iterator, guard, yield) : null;
    }

    static Nested nested(Tree.SequenceEnumeration producer) {
        var comprehension = comprehension(producer);
        if (comprehension == null || !(comprehension.getInitialComprehensionClause() instanceof Tree.ForComprehensionClause outer)
                || !(outer.getForIterator() instanceof Tree.ValueIterator outerIterator)
                || !(outer.getComprehensionClause() instanceof Tree.ForComprehensionClause inner)
                || !(inner.getForIterator() instanceof Tree.ValueIterator innerIterator)
                || !(inner.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause yield)) return null;
        return new Nested(comprehension, outer, outerIterator, inner, innerIterator, yield);
    }
}

