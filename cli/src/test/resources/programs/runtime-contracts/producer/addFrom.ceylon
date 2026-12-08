shared T addFrom<T>(T first, T second) given T satisfies Summable<T> => plus(first, second);
