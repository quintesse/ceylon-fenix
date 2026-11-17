class BitIterator(Integer length) satisfies Iterator<Boolean> {
    variable Integer index=0;
    shared actual Boolean|Finished next() {
        if (index>=length) { return finished; }
        value result=index%2==0;
        index++;
        return result;
    }
}
class Bits(Integer length) satisfies {Boolean*} {
    shared actual Iterator<Boolean> iterator() => BitIterator(length);
}
class TextIterator() satisfies Iterator<String?> {
    variable Integer index=0;
    shared actual String?|Finished next() {
        index++;
        if (index==1) { return null; }
        if (index==2) { return "tail"; }
        return finished;
    }
}
class Texts() satisfies {String?*} {
    shared actual Iterator<String?> iterator() => TextIterator();
}
class NumberCursor(Integer length) satisfies Iterator<Integer> {
    variable Integer i=0;
    shared actual Integer|Finished next(){if(i>=length){return finished;}return ++i;}
}
class Numbers(Integer length) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator()=>NumberCursor(length);
}
class Item(shared Integer id) {}
class ItemCursor(Item item) satisfies Iterator<Item?> {
    variable Integer i=0;
    shared actual Item?|Finished next(){i++;if(i==1){return null;}if(i==2){return item;}return finished;}
}
class Items(Item item) satisfies {Item?*} {shared actual Iterator<Item?> iterator()=>ItemCursor(item);}
class Other(shared Integer id) {}
shared void run() {
    value bits=Bits(4);
    print(any(bits)); print(every(bits)); print(count(bits));
    print(any(Bits(0))); print(every(Bits(0))); print(count(Bits(0)));
    print(bits.empty); print(Bits(0).empty); print(bits.size);
    print(bits.count((Boolean b)=>b));
    print(bits.any((Boolean b)=>!b)); print(bits.every((Boolean b)=>b));
    bits.each((Boolean b) { print(b); });
    for (text in Texts()) {
        if (exists text) { print(text); } else { print("null item"); }
    }
    print(Texts().size);
    value cursor=BitIterator(2);
    while (!is Finished item=cursor.next()) { print(item); }
    print(cursor.next() is Finished);
    value numbers=Numbers(3);
    print(numbers.fold<Integer>(0,(Integer total,Integer n)=>total+n));
    print(numbers.fold<String>("seed",(String total,Integer n)=>total+n.string));
    value retained=numbers.fold<Integer>;
    print(retained(10,(Integer total,Integer n)=>total+n));
    print(Numbers(0).fold<Integer>(17,(Integer total,Integer n)=>total+n));
    value nullable=numbers.fold<String?>(null,(String? previous,Integer n)=>n.string);
    if(exists nullable){print(nullable);}
    print(numbers.fold(20,(Integer a,Integer b)=>a-b));
    print(numbers.fold<Integer>(9007199254740993,(Integer a,Integer b)=>a+b));
    print(Numbers(1).fold<Integer>(9223372036854775807,(Integer a,Integer b)=>a+b));
    print(numbers.fold<Float>(-0.0,(Float a,Integer b)=>a*1.0));
    value nan=numbers.fold<Float>(0.0/0.0,(Float a,Integer b)=>a*1.0);print(nan!=nan);
    print(numbers.fold<Byte>(255.byte,(Byte a,Integer b)=>a).unsigned);
    print(numbers.fold<Boolean>(false,(Boolean a,Integer b)=>a));
    print(Texts().fold<Integer>(0,(Integer a,String? b)=>a+1));
    value item=Item(7);value other=Other(9);
    print(Items(item).fold<Integer>(0,(Integer a,Item? b)=>a+1));
    print(Items(item).fold<Other>(other,(Other a,Item? b)=>a)===other);
    print(Numbers(0).fold<Item>(item,(Item a,Integer b)=>Item(b))===item);
    value transition=Numbers(2).fold<String?>(null,(String? a,Integer b)=>if(b==1) then "present" else null);
    print(if(exists transition) then "bad" else "null result");
    value objectTransition=Numbers(2).fold<Item?>(null,(Item? a,Integer b){if(b==1){return item;}return null;});
    print(if(exists objectTransition) then "bad" else "null object result");
    value objectValue=Numbers(1).fold<Item?>(null,(Item? a,Integer b)=>item);
    if(exists objectValue){print(objectValue===item);}
    value emptyNull=Numbers(0).fold<String?>(null,(String? a,Integer b)=>"bad");
    print(if(exists emptyNull) then "bad" else "empty null");
    value strings=numbers.fold<String>;
    print(strings("x",(String a,Integer b)=>a+b.string));
    print(retained(0,(Integer a,Integer b)=>a+b));
}
