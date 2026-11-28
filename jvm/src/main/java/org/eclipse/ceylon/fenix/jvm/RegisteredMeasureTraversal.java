package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Opcode;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedMeasure;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Primitive cursor specialization of the same checked Measure used by application lowering. */
final class RegisteredMeasureTraversal {
    static final String OWNER = "ceylon.language.IntegerMeasureCursor$";
    static final String TYPE = "Lceylon/language/IntegerMeasureCursor$;";
    static final Slot OPEN = new Slot(OWNER, "open", "(JJZ)" + TYPE);
    static final Slot HAS_NEXT = new Slot(OWNER, "hasNext", "()Z");
    static final Slot NEXT = new Slot(OWNER, "next", "()J");
    private static final Slot FORWARD = new Slot(OWNER, "nextForward", "()J");
    private static final Slot REVERSE = new Slot(OWNER, "nextReverse", "()J");

    record Binding(CheckedRuntimeAllocation.SourceUnit source, VerifiedMeasure measure, VerifiedSequences.Reversal reversal) {}

    static Binding emit(CheckedRuntimeAllocation allocation, VerifiedLanguageSourceSet.Result selection) throws IOException {
        var measure = VerifiedMeasure.verifiedExport(selection);
        var reversal = VerifiedSequences.verifiedExportReversal(selection);
        var source = allocation.reserveDerivedSource(measure.owner().getDeclarationModel(), OWNER);
        var indexing = (Tree.SpecifierStatement) measure.collectionBody("getFromFirst");
        var caller = indexing.getSpecifierExpression().getExpression().getTerm();
        if (!(caller instanceof Tree.DefaultOp optional) || !(optional.getLeftTerm() instanceof Tree.ThenOp bounds)
                || !(bounds.getRightTerm() instanceof Tree.InvocationExpression lookup)
                || !(lookup.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getDeclaration() != measure.neighbour().getDeclaration())
            throw new IOException("Unexpected checked Measure indexed neighbour");
        var integer = measure.owner().getUnit().getIntegerDeclaration();
        var successor = integer.getMember("successor", null, false);
        if (successor == null || !successor.isNative()) throw new IOException("Missing native Integer successor");
        bind(allocation, source, measure.factory(), OPEN, "derived-integer-measure-factory");
        bind(allocation, source, measure.pull(), HAS_NEXT, "derived-integer-measure-exhaustion");
        bind(allocation, source, measure.pull(), NEXT, "derived-integer-measure-dispatch");
        bind(allocation, source, measure.pull(), FORWARD, "derived-integer-measure-forward");
        bind(allocation, source, reversal.next(), REVERSE, "derived-integer-measure-reverse");
        allocation.contributionCall(measure.pull(), measure.successor().getExpression().getTerm(), successor, FORWARD,
                new Slot(LanguageRuntime.INTEGER, "getSuccessor", "(J)J"), Opcode.INVOKESTATIC);
        allocation.contributionCall(indexing, lookup, member.getDeclaration(), REVERSE,
                new Slot(LanguageRuntime.INTEGER, "neighbour", "(JJ)J"), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(NEXT, FORWARD, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(NEXT, REVERSE, Opcode.INVOKEVIRTUAL);
        allocation.define(source, JAVA);
        return new Binding(source, measure, reversal);
    }

    private static void bind(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit unit,
            org.eclipse.ceylon.compiler.typechecker.tree.Node node, Slot slot, String role) {
        allocation.contribution(node, slot, role);
        allocation.requireDerived(node, slot);
        allocation.requireSlot(unit, slot);
    }

    private static final String JAVA = """
            package ceylon.language;

            final class IntegerMeasureCursor$ {
                private final long first;
                private final long size;
                private final boolean reverse;
                private long remaining;
                private long current;

                private IntegerMeasureCursor$(long first, long size, boolean reverse) {
                    this.first = first;
                    this.size = size;
                    this.reverse = reverse;
                    this.remaining = size;
                    this.current = first;
                }

                static IntegerMeasureCursor$ open(long first, long size, boolean reverse) {
                    return new IntegerMeasureCursor$(first, size <= 0L ? 0L : size, reverse);
                }

                boolean hasNext() { return remaining > 0; }

                long next() { return reverse ? nextReverse() : nextForward(); }

                private long nextForward() {
                    if (remaining-- != size) current = Integer.getSuccessor(current);
                    return current;
                }

                private long nextReverse() { return Integer.neighbour(first, --remaining); }
            }
            """;
}
