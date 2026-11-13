Integer initialized(Integer n) { print("init"); return n + 1; }
class Cached(Integer n) { shared Integer result = initialized(n); }
shared void run() {
    value cached = Cached(2);
    print(cached.result);
    print(cached.result);
}
