import ceylon.language.Finished;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import consumer.Consumer;
import producer.Exhausted;
import producer.Producer;

public final class IterationObserver {
    private static void require(boolean condition) {
        if (!condition) throw new AssertionError();
    }

    private static final class JavaProducer implements Iterator<Integer> {
        private final Integer element;
        private int pulls;
        private boolean pending = true;

        JavaProducer(Integer element) { this.element = element; }

        @Override public Object next() {
            pulls++;
            if (!pending) return finished_.get_();
            pending = false;
            return element;
        }
    }

    public static void main(String[] args) throws Exception {
        var consumer = new Consumer();
        var producer = new Producer();
        for (int i = 0; i < 4; i++) System.out.println(consumer.classify(producer));
        require(producer.count() == 4);

        var sentinel = finished_.get_();
        var exhausted = new Exhausted();
        require(exhausted.next() == sentinel && exhausted.next() == sentinel);
        require(consumer.classify(exhausted).equals("finished"));
        var raw = new Producer();
        require(raw.next() instanceof Integer value && value.longValue() == 42);
        require(raw.next() == null && raw.next() == sentinel && raw.next() == sentinel && raw.count() == 4);

        var signed = Integer.instance(Long.MIN_VALUE + 42L);
        var same = Integer.instance(Long.MIN_VALUE + 42L);
        var other = Integer.instance(Long.MIN_VALUE + 43L);
        require(signed != same && signed.equals(same) && same.equals(signed) && !signed.equals(other));
        require(signed.hashCode() == same.hashCode() && signed.hashCode() == Long.hashCode(Long.MIN_VALUE + 42L));
        require(!signed.equals(java.lang.Long.valueOf(Long.MIN_VALUE + 42L)));
        var javaSource = new JavaProducer(signed);
        require(consumer.classify(javaSource).equals("-9223372036854775766"));
        require(consumer.classify(javaSource).equals("finished") && javaSource.pulls == 2);
        var lhs = new JavaProducer(signed);
        var rhs = new JavaProducer(same);
        require(consumer.same(lhs, rhs) && lhs.pulls == 1 && rhs.pulls == 1);
        require(!consumer.same(new JavaProducer(same), new JavaProducer(other)));
        require(consumer.same(new Producer(), new JavaProducer(Integer.instance(42))));
        require(!consumer.same(new JavaProducer(null), new JavaProducer(Integer.instance(42))));
        for (var owner : new Class<?>[] {Iterator.class, Integer.class, Finished.class, finished_.class})
            require(args.length == 0 ? owner.getProtectionDomain().getCodeSource().getLocation().toString().endsWith("/relocated/iterator.jar")
                    : java.nio.file.Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath().normalize().equals(java.nio.file.Path.of(args[0]).toAbsolutePath().normalize()));
    }
}
