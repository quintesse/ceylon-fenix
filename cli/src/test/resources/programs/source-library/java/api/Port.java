package api;
public interface Port<I,O> {
    O send(I input);
    O getItem();
    default O forward(I input) { return send(input); }
}
