shared void withFloatExtrema() {
    withFloatDirect();
    print(Float.min(empty) else -1.0);
    print(Float.max(Singleton<Float>(-0.0)));
    print((Float.min<Null>(Singleton<Float>(0.0)) else -1.0).strictlyPositive);
}
