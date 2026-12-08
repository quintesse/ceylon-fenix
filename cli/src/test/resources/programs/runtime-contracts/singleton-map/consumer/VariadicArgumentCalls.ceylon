shared class VariadicArgumentCalls() {
    shared Integer forward(Integer(Integer*) target,Integer[] arguments) {
        value saved=arguments;
        value forwarded=target;
        return forwarded(*saved);
    }

    shared Integer forwardFixed(Integer(Integer) target) => apply(target,[6]);

    shared Integer forwardFour(Integer(Integer,Integer,Integer,Integer,Integer*) target, [Integer,Integer,Integer,Integer,Integer*] arguments)
            => unflatten(target)(arguments);

    shared Integer forwardNonempty(Integer(Integer+) target, [Integer+] arguments)
            => apply(target,arguments);

    shared Integer inline(Integer captured) {
        value target=(Integer head, Integer* tail)=>head+captured+(tail[0] else 100);
        return unflatten(target)([11,12]);
    }

    shared Integer[] slice(Integer[] input,Integer start,Integer end) {
        value saved=input;
        return saved.span { to=end; from=start; };
    }

    shared Integer[] retained(Integer[] input,Integer start) {
        value tuple=[7,8,*input];
        return tuple[start...];
    }
}
