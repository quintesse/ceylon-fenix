import store { Label, source = store }
Label load() { print("value"); return source.label; }
shared Label cached = load();
