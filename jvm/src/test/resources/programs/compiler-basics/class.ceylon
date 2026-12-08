shared class Greeting(shared String name) { shared String greeting = "Hello, ``name``!"; shared String message() => greeting; }
shared void run() { print(Greeting("Ceylon").message()); }