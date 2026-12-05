import ceylon.collection { HashMap, ArrayList, naturalOrderTreeSet }

shared void run() {
    value map = HashMap<String,Integer>();
    map.put("red", 2);
    map.put("blue", 3);
    assert ((map.put("red", 5) else 0) == 2, map.size == 2);
    value copy = map.clone();
    map.remove("blue");
    assert ((copy["blue"] else 0) == 3, (map["red"] else 0) == 5);
    value list = ArrayList<Integer> { elements = {3, 1, 2}; };
    list.sortInPlace((x, y) => x <=> y);
    assert (list.sequence() == [1, 2, 3]);
    value set = naturalOrderTreeSet {1, 3, 2, 3};
    assert (set.sequence() == [1, 2, 3]);
    print("collection: 5 / [1, 2, 3]");
}
