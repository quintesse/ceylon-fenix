shared class Token(shared String label) {}
shared Token mark(String effect) { print(effect); return Token(effect); }
shared Token seed = mark("seed");
