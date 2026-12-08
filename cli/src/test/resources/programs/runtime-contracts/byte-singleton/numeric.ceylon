shared void numeric() {
    withByte();
    value wrapped = Singleton<Byte>(Byte(511)).first;
    Binary<Byte> bits = Singleton<Byte>(Byte(128)).first;
    print(bits.set(0).unsigned);
    print(bits.set(7, false).unsigned);
    print(bits.clear(7).unsigned);
    print(bits.xor(wrapped).unsigned);
    Invertible<Byte> subtraction = Byte(0);
    print(subtraction.minus(wrapped).unsigned);
    Ordinal<Byte> ordinal = wrapped;
    print(ordinal.successor.unsigned);
    print(ordinal.predecessor.unsigned);

    value real = Singleton<Float>(42.0).iterator();
    if (!is Finished item = real.next()) {
        print(item == 42 && 42 == item && item.hash == 42.hash);
        print(item.equals(42) && 42.equals(item));
        print(item.equals(Singleton<Float>(42.0).first));
    }
}
