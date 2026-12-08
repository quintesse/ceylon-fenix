shared class ArgumentSequenceCalls() {
    shared Integer zero(Integer() target) => apply(target, []);
    shared Integer one(Integer(Integer) target, [Integer] args) => target(*args);
    shared Integer two(Integer(Integer,String) target, [Integer,String] args) => apply(target,args);
    shared Integer three(Integer(Integer,String,Character) target, [Integer,String,Character] args) => target(*args);
    shared Integer four(Integer(Integer,String,Character,Integer) target, [Integer,String,Character,Integer] args)
            => apply(target,args);
    shared Integer five(Integer(Integer,String,Character,Integer,Integer) target, [Integer,String,Character,Integer,Integer] args) {
        value saved = args;
        value forwarded = target;
        return forwarded(*saved);
    }
    shared Integer wrapped(Integer(Integer,String) target, [Integer,String] args)
            => unflatten(target)(args);
    shared [Integer] nested([Integer]([Integer]) target, [[Integer]] args) => apply(target,args);
    shared Integer nestedRead([Integer]([Integer]) target, [[Integer]] args) {
        value result = apply(target,args);
        value savedResult = result;
        return savedResult[0];
    }
    shared Integer nestedParameter(Integer number) {
        value read = ([Integer] source) => source[0];
        return apply(read,[[number]]);
    }
    shared Integer? nestedNullable([Integer?] source, Boolean read) {
        value callback = ([Integer?] nested, Boolean take) {
            if (take) { return nested[0]; }
            return null;
        };
        value result = apply(callback,[source,read]);
        value saved = result;
        return saved;
    }
    Integer nestedSource([Integer] input) => input[0];
    shared Integer forwardedNested([Integer] source) {
        value callback = ([Integer] nested) => nestedSource(nested);
        return apply(callback,[source]);
    }
    shared Integer optional(Integer(Integer?) target, [Integer?] args) => target(*args);
    shared Integer listedInteger(Integer(Integer?) target, Integer?() supplier, Boolean packed) {
        if (packed) { return apply(target,[supplier()]); }
        return target(supplier());
    }
    Integer? keepOptional(Integer? valueInput) => valueInput;
    Integer readOptional(Integer? valueInput) {
        if (exists present=valueInput) { return present; }
        return -1;
    }
    shared Integer? forwardedOptional(Integer?() supplier) {
        value result = apply(supplier,[]);
        value saved = result;
        return keepOptional(saved);
    }
    shared Integer forwardedDefinite(Integer?() supplier) {
        value result = apply(supplier,[]);
        value saved = result;
        return readOptional(saved);
    }
    shared Integer wrappedOptional(Integer?(Integer) supplier, [Integer] args) {
        value adapted = unflatten(supplier);
        value saved = adapted(args);
        return readOptional(saved);
    }
    shared String? wrappedText(String?(String?) target, [String?] args) {
        value wrapped = unflatten(target);
        value forwarded = wrapped;
        return forwarded(args);
    }
    shared String? listedText(String?(String?) target, String?() input, Boolean spread) {
        if (spread) { return apply(target,[input()]); }
        return target(input());
    }
}
