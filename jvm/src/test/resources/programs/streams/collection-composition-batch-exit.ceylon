{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
[Integer+] join([Integer+] left, Integer[] right) => left.append(right);
Integer[] cutJoin(Integer[] items, Integer from, Integer to) => items.sublist(from,to);
Integer[] spanJoin(Integer[] items, Integer from, Integer to) => items[from..to];
void queryRequired({Integer+} items) {
    print(items.empty);
    print(items.size);
    print(items.any((Integer n) => n == 1));
    print(items.every((Integer n) => n > 0));
    print(items.count((Integer n) => n > 1));
    print(items.find((Integer n) => n % 2 == 0) else -1);
    print(items.findLast((Integer n) => n % 2 == 0) else -1);
}
void showSlice(Integer[] xs) { for (x in xs) { print(x); } }
Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
Integer[] headBox([Integer[],Integer[]] pair) => pair.first;
Integer[] tailBox(Integer[][2] pair) => pair[1];
Integer[][2] splitSequence(Integer[] xs, Integer index) => xs.slice(index);
Integer firstTupleSuffix([Integer,Integer] xs) => xs.first;
void joinedSplitStage() {
    value left = {1,2}.sequence();
    value right = {3,4}.sequence();
    value xs = left.append(right);
    value seam = splitSequence(xs,2);
    showSlice(seam.first);
    showSlice(seam[1]);
    value off = splitSequence(xs,1);
    print(off.first.size);
    showSlice(off[1]);
    value low = splitSequence(xs,-9223372036854775808);
    print(low.first.size);
    print(low[1].size);
    value emptyPair = splitSequence([],0);
    print(emptyPair.first.size);
    print(emptyPair[1].size);
}
void joinedSlicingStage() {
    value left = {1,2}.sequence();
    value right = {3,4}.sequence();
    value xs = join(left,right);
    for (x in Array(xs.sublist(1,2).reversed)) { print(x); }
    showSlice(xs[2..1]);
    showSlice(xs[...1]);
    showSlice(xs[2...]);
    showSlice(xs[1:2]);
    print(xs[7:2].size);
}
shared void run() {
    joinedSlicingStage();
    value items = together({1,2}, {3,4});
    print(items.empty);
    print(items.size);
    print(items.any((Integer n) => n == 2));
    print(items.every((Integer n) => n > 0));
    print(items.count((Integer n) => n > 2));
    print(items.find((Integer n) => n % 2 == 0) else -1);
    print(items.findLast((Integer n) => n % 2 == 0) else -1);
    for (x in items) { print(x); }
    value material = { for (x in items) x }.sequence();
    value joined = join({0}.sequence(), material);
    value result = ["tag", *joined].append({5}.sequence());
    String head = result.first;
    print(head);
    for (x in result.rest) {
        if (is String x) { print(x); } else { print(x); }
    }
    print({1}.chain({2,3}).empty);
    print({1}.chain({2,3}).count((Integer n) => n > 1));
    print({1}.chain({2,3}).findLast((Integer n) => n > 1) else -1);
    value required = {1}.chain({2,3});
    print(required.size);
    queryRequired(required);
    queryRequired({4});
    value cut = cutJoin(join({1,2}.sequence(), {3,4}.sequence()), 1, 2);
    for (x in Array(cut.reversed)) { print(x); }
    print(Array(cutJoin([], 1, 2).reversed).size);
    value spanInput = join({1,2}.sequence(), {3,4}.sequence());
    for (x in spanJoin(spanInput, 2, 1)) { print(x); }
    for (x in spanInput.span(-4,1)) { print(x); }
    print(spanJoin(spanInput, 8, 6).size);
    value pair = boxes(join(spanInput,{5}.sequence()), []);
    showSlice(headBox(pair));
    print(tailBox(pair).size);
    value ordinaryPair = boxes([], {6}.sequence());
    print(headBox(ordinaryPair).size);
    showSlice(tailBox(ordinaryPair));
    value materialSplit = splitSequence({1,2,3,4}.sequence(),2);
    showSlice(materialSplit.first);
    showSlice(materialSplit[1]);
    value emptySplit = splitSequence([],0);
    print(emptySplit.first.size);
    print(emptySplit[1].size);
    joinedSplitStage();
    value closedTuple = ["tag",1,2];
    for (part in closedTuple[2..0]) {
        if (is String part) { print(part); } else { print(part); }
    }
    print(closedTuple.span(7,9).size);
    [Integer,Integer] suffix = closedTuple[1...];
    print(firstTupleSuffix(suffix));
    for (part in closedTuple[...1]) {
        if (is String part) { print(part); } else { print(part); }
    }
    print(closedTuple.spanFrom(2147483648).size);
    value measuredTuple = [7,8,9];
    showSlice(measuredTuple[-1:3]);
    print(measuredTuple.measure(7,1).size);
    print(measuredTuple.measure(-1,-9223372036854775808).size);
    value tuple = [0,1,*{2,3}.sequence()];
    value reverse = tuple.reversed;
    showSlice(reverse);
    showSlice(reverse);
    showSlice(reverse.reversed);
    value terminal = {2,3}.sequence().append({4,5}.sequence());
    value openTuple = [0,1,*terminal];
    showSlice(openTuple[2..3]);
    showSlice(openTuple[5..4]);
    showSlice(openTuple[1..3]);
    showSlice(openTuple[3..1]);
    print(openTuple[2...].first);
    showSlice(openTuple[2:2]);
    showSlice(openTuple[1:3]);
    showSlice(openTuple[4:99]);
    showSlice(openTuple.measure(0,2));
    print(openTuple[0:0].size);
    value tupleSplit = splitSequence(openTuple,2);
    showSlice(tupleSplit.first);
    showSlice(tupleSplit[1]);
    value taggedSplit = ["tag",1,2].slice(1);
    if (is String label = taggedSplit.first.first) { print(label); }
    if (is Integer n = taggedSplit[1].first) { print(n); }
}
