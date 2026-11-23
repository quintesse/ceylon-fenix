# M138 inline callback for original nullable Entry map

The approved M138–M140 batch starts at M137 commit `42f30bf`. M138
lets the original `Iterable.map` on an exact `Entry<Integer,String?>`
stream take a directly supplied inline callback with one explicitly typed
required `Entry<Integer,String?>` parameter and checked `String?` result.
Use the stream's checked absence for the mapped result and the usual Entry
and scalar carriers. The callback may read the original `.key` and `.item`
and update an eagerly initialized captured `variable Integer` through the
same storage as its enclosing scope.
[Investigation and validation](../docs/history/milestone-138-inline-nullable-entry-map.md)

## Witness

~~~ceylon
String? pull(Integer key, String? item) {
    print("pull ``key``");
    return item;
}
shared void run() {
    variable Integer visits = 0;
    {String?*} items = {pull(0,null), pull(1,"present")};
    value records = items.indexed;
    value mapped = records.map<String?>((Entry<Integer,String?> record) {
        visits = visits + 1;
        print("key ``record.key``");
        return record.item;
    });
    print("mapped ``visits``");
    for (item in mapped) { print(item else "null"); }
    print("after ``visits``");
}
~~~

The application exits 0 with empty stderr and this stdout.

~~~text
mapped 0
pull 0
key 0
null
pull 1
key 1
present
after 2
~~~

Construction leaves the source and callback idle. Each pull invokes the
callback once, increments the shared count, and yields even when the item is
null. The second pull still reaches its callback and yields its non-null item.

## Admission and verification

Keep the exact receiver, checked result and absence, and listed-argument checks
from [M120](jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance).
At that direct call site, validate the inline callable's checked unary input
and result, then use the same logical signature and erased map slot as the
existing Entry member-reference path. Lower the body and captures using
ordinary required-lambda lowering. Keep the existing original member reference
admission, including the equivalent nullable spelling of indexed literals.

Saved callbacks, named functions supplied as callbacks, wider input types,
different callback results and other Entry lambda shapes stay outside the
increment. The M120 `String->Integer` inline callback case remains a located
unsupported diagnostic. The original library body, application carriers,
and callable ABI are reused. General exception and resource cleanup scopes
remain separate milestones.

Use the packaged CLI stream family for the witness, including embedded and
boxed-linked class directories and JARs. Check the original map callback
invocation at `Iterable.ceylon:409:37` in both source maps. Use the JVM Entry
family for focused admission checks and require no output on rejection.
