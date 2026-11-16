// Synthetic prerequisite fixtures, not imported library implementations.
shared Boolean flip<in Item>(Boolean(Item) test)(Item item) => !test(item);
shared Boolean both<in Item>(Boolean(Item) first, Boolean(Item) second)(Item item)
        => first(item) && second(item);
shared Item() keep<Item>(Item item) => () => item;
shared Item apply<Item>(Item(Item) transform, Item item) => transform(item);
shared Boolean(Item) forward<Item>(Boolean(Item) test) => flip<Item>(test);
shared Item third<Item>(Item first)(Item second)(Item third) => third;
