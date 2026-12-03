import api.Port;
import impl.*;
public final class Consumer {
    public static void main(String[] args) {
        System.out.println("start");
        Channel concrete = installed_.get_();
        Label input = new Label("sent");
        Port<Label,Label> port = concrete;
        System.out.println(concrete == installed_.get_());
        System.out.println(port.getItem() == defaults_.get_().getSeed());
        System.out.println(port.forward(input) == input);
        System.out.println(concrete.send(input) == input);
        System.out.println(port.send(input) == input);
        System.out.println(new Channel(input).getItem().getText());
    }
}
