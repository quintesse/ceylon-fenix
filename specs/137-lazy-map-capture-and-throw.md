# M137 shared capture and typed failure in original lazy map

M137 is the capstone of the approved M135–M137 batch. An application
maps a finite source through the existing original `Iterable.map`. The
callback updates one [M135 local Integer](135-shared-integer-capture.md)
before calling a helper that can [throw an OverflowException](136-typed-catch-and-throw.md).
A typed handler around traversal observes how many callbacks ran.
[Investigation and implementor handoff](../docs/history/milestone-137-lazy-map-capture-and-throw.md)

## Application witness

~~~ceylon
Integer pull(Integer item) {
    print("pull ``item``");
    return item;
}
Integer project(Integer item) {
    if (item == 20) {
        throw OverflowException("second item");
    }
    return item + 1;
}
shared void run() {
    variable Integer visits = 0;
    {Integer*} source = { pull(10), pull(20), pull(30) };
    value mapped = source.map<Integer>((Integer item) {
        visits = visits + 1;
        return project(item);
    });
    print("mapped ``visits``");
    try {
        for (result in mapped) {
            print("yield ``result``");
        }
        print("completed");
    } catch (OverflowException failure) {
        print("caught ``visits``");
    }
    print("after ``visits``");
}
~~~

The application must exit 0 with empty stderr and these six stdout lines.

~~~text
mapped 0
pull 10
yield 11
pull 20
caught 2
after 2
~~~

The first line proves construction left the source and callback idle.
The first pull yields its mapped result before the second pull. During
the second callback the increment precedes the throw. Traversal unwinds
before yielding that result, requesting the third input or printing
`completed`. The handler and the statement after it observe both completed
increments. The source has three explicit effectful elements so a
premature request for the tail would appear in the trace.

## Completion

Use the existing application compiler and the pinned Ceylon body at
`Iterable.ceylon` line 409. Check the generated source map of this
application for the pinned resource path and body line. Reuse
`CompileCommandTest`'s stream fixture helper to launch the same program
in embedded and boxed-linked class directories and JARs with
`--limit-modules java.base`. Its exact stdout, stderr and process status
checks apply independently to every launch.

The mutable count belongs to the application's ordinary callback. The
original map comprehension retains the callback and invokes it during
iteration. This exercises the two approved compiler increments without
requiring mutable capture directly by a comprehension. The pinned
`Iterable.ceylon` bytes and original map implementation remain the source
of execution. Count this as a new composition of an already executable
library body. General exception hierarchies, additional map domains and
changes to the language library fall outside this milestone.
