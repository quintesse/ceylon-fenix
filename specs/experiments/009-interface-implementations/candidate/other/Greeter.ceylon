shared interface Greeter { shared String render(String text) => "other:" + text; }
shared class Other() satisfies Greeter {}
