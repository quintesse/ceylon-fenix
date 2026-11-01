shared interface Greeter {
    shared formal String name;
    shared formal String decorate(String text);
    shared default String render(String prefix) {
        print("body");
        return this.decorate(prefix + name);
    }
    shared Greeter self() => this;
    shared String twice() => render("1") + render("2");
}
