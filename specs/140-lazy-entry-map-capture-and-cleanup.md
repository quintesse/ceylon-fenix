# M140 lazy Entry mapping with shared capture and cleanup

This capstone combines the [M138 inline Entry callback](138-inline-nullable-entry-map.md)
and the [M139 finalizer](139-typed-catch-finally.md) through the original
`Iterable.indexed`, `Entry` and `Iterable.map` bodies.
[Investigation and validation](../docs/history/milestone-140-lazy-entry-map-capture-and-cleanup.md)

## Application witness

~~~ceylon
String? pull(Integer key, String? item) {
    print("pull ``key``");
    return item;
}
shared void run() {
    variable Integer visits = 0;
    {String?*} items = {pull(0,null), pull(1,"present"), pull(2,"fails"), pull(3,"late")};
    value records = items.indexed;
    value mapped = records.map<String?>((Entry<Integer,String?> record) {
        visits = visits + 1;
        print("key ``record.key``");
        if (record.key == 2) { throw OverflowException("third"); }
        return record.item;
    });
    print("mapped ``visits``");
    try {
        for (item in mapped) { print(item else "null"); }
        print("completed");
    } catch (OverflowException caught) {
        print("caught ``visits``");
    } finally {
        print("finally ``visits``");
    }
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
pull 2
key 2
caught 3
finally 3
after 3
~~~

The trace proves construction leaves the source and callback idle and that
null is yielded before the second pull. The third callback records its
increment before throwing. Traversal skips the fourth input and `completed`.
The handler, cleanup and continuation each see all three increments.

## Completion

Use the packaged CLI stream family to run the identical program and stdout
oracle in embedded and boxed-linked class directories and JARs with
`--limit-modules java.base`. Check the original source mapping for the map
invocation, indexed producer, and Entry constructor and getters in both
compiled outputs. This capstone records a new composition of original
library bodies already executable in Fenix. Its scope is application
execution with the existing library bytes and runtime boundaries.
