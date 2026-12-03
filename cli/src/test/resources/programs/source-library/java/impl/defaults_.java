package impl;
public final class defaults_ {
    private final Label seed;
    private defaults_() { System.out.println("object-init"); seed = new Label("held"); }
    public Label getSeed() { return seed; }
    public static defaults_ get_() { return State.value; }
    private static final class State { static final defaults_ value = new defaults_(); }
}
