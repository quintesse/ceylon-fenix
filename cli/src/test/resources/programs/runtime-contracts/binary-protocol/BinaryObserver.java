import ceylon.language.Binary;
import ceylon.language.Binary$impl;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import java.util.ArrayList;
import java.util.List;
import protocolvalues.Bit;

public final class BinaryObserver {
    public static void main(String[] args) throws Exception {
        var off = new Bit(false);
        var on = new Bit(true);
        var probe = new Probe(on);
        check(!on.clearSelf(0).getStored(), "implicit clear");
        check(off.setSelf(0).getStored(), "implicit omitted argument");
        check(!on.clearThrough(probe, 0).getStored(), "linked clear");
        check(on.omitted(probe, 0).getStored(), "linked omitted bit");
        check(!on.explicit(probe, 0, false).getStored(), "linked explicit bit");
        check(on.omitted(probe, 17).getStored(), "linked ignored bit index");
        check(on.selfSlot(probe, off).getStored(), "Object-erased input and result");
        check(on.readSlot(probe, 0) && !off.readSlot(probe, 17), "primitive argument and return");
        check(probe.events.equals(List.of("set:0:false", "provider:0", "set:0:true",
                "set:0:false", "provider:17", "set:17:true")), "dispatch order and counts: " + probe.events);
        Binary<Bit> direct = on;
        check(direct.set$bit(-1), "original default provider");
        check(!direct.clear(0).getStored(), "Java inherited clear");
        check(direct.set(0).getStored(), "Java inherited set overload");
        check(Bit.class.getMethod("clear", long.class).getDeclaringClass() == Bit.class, "default forwarder");
        check(!Binary.class.getProtectionDomain().getCodeSource().getLocation()
                .equals(Bit.class.getProtectionDomain().getCodeSource().getLocation()), "independent artifacts");
        check(Path.of(Binary.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(Path.of(args[0]).toRealPath()), "supplied Binary owner");
        System.out.println("independent Binary defaults");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Probe implements Binary<Bit> {
        private final Binary$impl<Bit> companion = new Binary$impl<>(TypeDescriptor.klass(Bit.class), this);
        private final Bit value;

        public Binary$impl<Bit> $ceylon$language$Binary$impl() { return companion; }
        public Bit clear(long index) { return companion.clear(index); }
        public Bit set(long index) { return set(index, set$bit(index)); }
        private final List<String> events = new ArrayList<>();

        Probe(Bit value) { this.value = value; }

        public Bit getNot() { return value.getNot(); }
        public Bit leftLogicalShift(long shift) { return value.leftLogicalShift(shift); }
        public Bit rightLogicalShift(long shift) { return value.rightLogicalShift(shift); }
        public Bit rightArithmeticShift(long shift) { return value.rightArithmeticShift(shift); }
        public Bit and(Bit other) { return value.and(other); }
        public Bit or(Bit other) { return value.or(other); }
        public Bit xor(Bit other) { return value.xor(other); }
        public boolean get(long index) { return value.get(index); }
        public Bit flip(long index) { return value.flip(index); }

        public Bit set(long index, boolean bit) {
            events.add("set:" + index + ":" + bit);
            return value.set(index, bit);
        }

        public boolean set$bit(long index) {
            events.add("provider:" + index);
            System.out.println("provider");
            return companion.set$bit(index);
        }
    }
}
