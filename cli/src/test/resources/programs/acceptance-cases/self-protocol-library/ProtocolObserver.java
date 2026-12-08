import protocolvalues.Counter;
import protocolvalues.Ledger;
import protocolvalues.Toggle;
import ceylon.language.Invertible;
import ceylon.language.Invertible$impl;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
public class ProtocolObserver {
    public static void main(String[] args) {
        var toggle = new Toggle(true);
        if (toggle.explicit(toggle).getSelected() || !toggle.inherited(toggle).getSelected())
            throw new AssertionError("Wrong explicit or default Boolean");
        var counter = new Counter(4);
        if (counter.step(counter).getStored() != 5)
            throw new AssertionError("Wrong Ordinal refinement");
        var ledger = new Ledger(9);
        if (ledger.through(ledger, ledger).getAmount() != 27
                || ledger.through(new Adjustment(), ledger).getAmount() != 34)
            throw new AssertionError("Wrong typed minus refinement");
    }
    private static final class Adjustment implements Invertible<Ledger> {
        private final Invertible$impl<Ledger> companion =
                new Invertible$impl<>(TypeDescriptor.klass(Ledger.class), this);
        public Invertible$impl<Ledger> $ceylon$language$Invertible$impl() { return companion; }
        public Ledger plus(Ledger other) { throw new AssertionError("Unexpected plus"); }
        public Ledger getNegated() { throw new AssertionError("Unexpected negated"); }
        @Override public Ledger minus(Ledger other) { return new Ledger(34); }
    }
}
