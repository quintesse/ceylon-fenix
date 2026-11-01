import api { G=Greeter }
String observed(String text) { print("get:" + text); return text; }
shared class Plain(shared actual String name) satisfies G {
    shared actual String decorate(String text) => "P:" + text;
}
shared class Loud(shared String text) satisfies G {
    shared actual String name => observed(text);
    shared actual String decorate(String text) => "L:" + text;
}
shared class Override(shared actual String name) satisfies G {
    shared actual String decorate(String text) => text;
    shared actual String render(String prefix) => "override:" + prefix + name;
}
