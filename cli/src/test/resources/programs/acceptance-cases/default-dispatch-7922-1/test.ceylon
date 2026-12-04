shared void run(){I c=C(); print(c.f());}
interface I {shared default String f(String s="x")=>s;} class C() satisfies I {}