import base { Token, mark, seed }
Token take(Token item) { print("store"); return item; }
shared Token stored = if (true) then take(seed) else mark("unselected");
shared Token computed => mark("computed");
shared Token untouched = mark("untouched");
String? noText() {print("null-attempt"); return null; }
shared String? absent = noText();
Integer readA() { print("aa-attempt"); return bb; }
Integer readB() { print("bb-attempt"); return aa; }
shared Integer aa = readA();
shared Integer bb = readB();
Integer fail() { print("fail-attempt"); value zero = 0; return 1 / zero; }
shared Integer failing = fail();
