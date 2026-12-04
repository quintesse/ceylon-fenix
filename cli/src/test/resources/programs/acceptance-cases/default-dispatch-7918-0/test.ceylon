interface I {shared formal String f(String s="x");} class C() satisfies I {shared actual String f(String s)=>s;}
shared void run(){I c=C(); print(c.f());}