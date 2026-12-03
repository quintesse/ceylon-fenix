package impl;
public final class Channel implements api.Port<Label,Label> {
    private final Label stored;
    public Channel(Label stored) { this.stored = stored; System.out.println("channel-init"); }
    @Override public Label send(Label input) { System.out.println(input.getText()); return input; }
    @Override public Label getItem() { return stored; }
}
