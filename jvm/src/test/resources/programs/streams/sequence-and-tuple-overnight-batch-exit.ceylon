Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
void show(Integer[] xs) { for (x in xs) { print(x); } }
shared void run() {
    value left = {2,3}.sequence();
    value right = {4,5}.sequence();
    value t = [0,1,*left.append(right)];
    let ([before,after] = split(t,2));
    show(before);
    show(after);
    show(t[3..1]);
    show(t[2:2]);
    value tagged = ["tag",1,2];
    Integer n = tagged[1...].first;
    print(n);
}
