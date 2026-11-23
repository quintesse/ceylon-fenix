package impl;
public final class installed_ {
    private installed_() {}
    public static Channel get_() { return State.value; }
    private static final class State { static final Channel value = new Channel(defaults_.get_().getSeed()); }
}
