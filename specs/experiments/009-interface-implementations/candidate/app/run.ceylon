import api { G=Greeter }
import impl { Plain, Loud, Override }
import other { O=Other }
String argument(String text) { print("arg:" + text); return text; }
G receiver(G item) { print("receiver"); return item; }
String read(G item) => item.render("?");
shared void run() {
    value plain=Plain("a"); value loud=Loud("b");
    print(plain.render("!")); print(read(loud));
    print(receiver(loud).render(argument("#")));
    print(loud.self().name); print(plain.self().name);
    print(loud.self().decorate("self"));
    print(loud.twice()); print(read(Override("c")));
    print(O().render("x"));
}
