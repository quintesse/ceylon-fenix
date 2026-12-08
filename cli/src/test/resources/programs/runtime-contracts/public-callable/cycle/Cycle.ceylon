import ceylon.language { Fn=Callable }

shared class Cycle() {
    shared String? run(String?(String?) step, String? input) => step(input);
    shared String? relayed(Fn<String?,[String?]> step, String? input) => run(step, input);
    shared String? expression(String? step(String? item), String? input) => step(input);
    shared Boolean test(Boolean(String?) predicate, String? input) => predicate(input);
}
