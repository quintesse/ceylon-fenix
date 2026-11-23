# M141 positional default arguments

The JVM compiler admits direct positional calls to ordinary non-generic
top-level application functions with one parameter list. A trailing default
belongs to a value parameter of type `Integer`, `Float`, `Byte`, `Boolean`
or non-null `String`. The expression may read earlier parameter values and
call effectful functions within the executable subset.
[Investigation and validation](../docs/history/milestone-141-positional-default-arguments.md)

~~~ceylon
Integer mark(String label, Integer n) {
    print(label);
    return n;
}
Integer report(Integer left, Integer right,
        Integer middle = mark("middle", left + right),
        Integer end = mark("end", middle + 1)) {
    print("body");
    return end;
}
shared void run() {
    print(report(mark("left", 2), mark("right", 3)));
    print(report(4, 5, 6));
    print(report(7, 8, 9, 10));
}
~~~

Each call evaluates supplied arguments once from left to right, then
evaluates omitted defaults once in formal parameter order, and then enters
the function body. Supplying a value bypasses its default. A failure in
an argument or default propagates before later arguments, later defaults
or the body can run.

Each admitted default is lowered in its declaration scope to a private
static helper that takes the earlier formal values. Calls that omit one or
more values snapshot arguments and defaults in the existing expression
sequencing region. Calls that supply every value use the existing full-arity
body. The implementation uses the existing scalar carriers and source-map
locations.

The maintained JVM callable family checks the exact effects and results
for multiple, single and zero omissions as well as failure in a supplied
argument and failure in a default. It also checks all admitted default
carriers and rejects nullable, generic, curried, member, constructor and
function reference forms. Named arguments and listed variadics are
follow-on milestones. Defaults on virtual members, constructors, generic
functions and callable values, and a source-library default ABI remain open.
