{Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
{Integer+} after({Integer*} left, {Integer+} right) => left.chain(right);
shared void run() {
    value joined = together({1,null}, {null,3});
    for (item in joined) { print(item else -1); }
    for (item in { for (item in joined) item }) { print(item else -1); }
    for (item in after([], {4,5})) { print(item); }
    {Integer*} ordinary = {6};
    print(ordinary.size);
    [].chain([]);
}
