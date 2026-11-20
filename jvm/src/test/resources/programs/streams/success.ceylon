import ceylon.language { NativeArray=Array }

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
    heterogeneousReductions();
    lazyBasic();lazyTrace();lazyLifetimes();lazyCarriers();lazyDispatch();lazyReviewedAdmissions();
    mapTrace();mapComposition();mapDispatch();streamLengthBounds();nullableMapperResults();
    streamElementAccess();streamAccessEffects();streamSearch();
    coalescedNumbers();coalescedCarriers();coalescedDispatch();coalescedPulls();
    listedStreamDefaults();
    nullOnlyStreamOperations();virtualNullStreamOperations();heterogeneousElementRefinements();
    nullableTextStreamRefinements();
    nonemptyTransport();
    nonemptyFirst();
    nonemptyReductions();
    arrayMaterialization();
    sequenceMaterialization();
    inheritedSequenceMaterialization();
    indexedSequences50();
    eagerSelection51();
    oneEndedSlices52();
    unionSliceMethods52();
    inclusiveSpans53();
    measuredSlices54();
    sequencePositions55();
    arrayProjection56();
    sequenceProjection57();
    nonemptyProjection58();
    streamProjection59();
    sequenceBoundaries60();
    matchingIndices61();
    lazyMatchingIndices62();
    oneSidedTrims63();
    twoEndedTrim64();
    sequenceSort65();
    lazySlices66();
    sequenceTails67();
    viewNavigation68();
    reverseTraversal69();
    reverseNavigation70();
}
{Integer*} lazySource() {print("source");return Numbers(4);}
void lazyBasic() {
    value selected=Numbers(5).filter((Integer n)=>n%2==1);
    print("created");print(selected.fold<Integer>(0,(Integer sum,Integer n)=>sum+n));print(selected.size);
    value retained=Numbers(3).filter;print(retained((Integer n)=>n>1).size);
    value values={for(n in lazySource()) if(n%2==0) n*10};
    print("created");for(n in values){print(n);}for(n in values){print(n);}
    for(text in {for(n in Numbers(2)) n.string}) {print(text);}
}

class LazyTraceCursor() satisfies Iterator<Integer> {
    variable Integer i=0;
    shared actual Integer|Finished next(){print("next");i++;if(i>3){return finished;}return i;}
}
class LazyTraceValues() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator(){print("iterator");return LazyTraceCursor();}
}
{Integer*} lazyTraceSource(){print("factory");return LazyTraceValues();}
Boolean lazyGuard(Integer n){print("guard");return n%2==0;}
Integer lazyYield(Integer n){print("yield");return n*10;}
void lazyTrace(){
    value values={for(n in lazyTraceSource()) if(lazyGuard(n)) lazyYield(n)};
    print("packaged");value cursor=values.iterator();print("acquired");
    if(!is Finished n=cursor.next()){print(n);}
    print(cursor.next() is Finished);print(cursor.next() is Finished);
    print(LazyTraceValues().filter((Integer n)=>false).empty);
    print(Numbers(0).filter((Integer n){print("bad empty guard");return true;}).size);
}
Integer lazyEvaluate(Integer() getter)=>getter();
Boolean lazyCheck(Boolean() getter)=>getter();
{Integer*} lazyReturned(Integer amount){value extra=10;return {for(n in Numbers(amount)) if(lazyCheck(()=>n>0)) lazyEvaluate(()=>n+extra)};}
class LazyOwner(){
    variable Integer limit=1;variable Integer offset=10;
    shared void change(){limit=2;offset=20;}
    shared {Integer*} stream()=>{for(n in Numbers(limit)) n+offset};
}
class LazyShared() satisfies {Integer*}{value cursor=NumberCursor(3);shared actual Iterator<Integer> iterator()=>cursor;}
{Integer*} lazyRelay({Integer*} source)=>source;
void lazyLifetimes(){
    value returned=lazyReturned(2);for(n in returned){print(n);}for(n in returned){print(n);}
    value a=returned.iterator();value b=returned.iterator();
    if(!is Finished n=a.next()){print(n);}if(!is Finished n=b.next()){print(n);}
    if(!is Finished n=a.next()){print(n);}if(!is Finished n=b.next()){print(n);}
    value owner=LazyOwner();value values=owner.stream();owner.change();for(n in values){print(n);}
    value laterOwner=LazyOwner();value later=laterOwner.stream().iterator();laterOwner.change();
    if(!is Finished n=later.next()){print(n);}print(later.next() is Finished);
    value sharedSource=LazyShared();value stage={for(n in sharedSource) n};
    value first=stage.iterator();value second=stage.iterator();
    if(!is Finished n=first.next()){print(n);}if(!is Finished n=second.next()){print(n);}
    if(!is Finished n=first.next()){print(n);}print(second.next() is Finished);
    value composed={for(n in lazyRelay({for(n in Numbers(5)) if(n>1) n*2}).filter((Integer n)=>n<9)) n.string};
    for(text in composed){print(text);}
    value captured=()=>returned;print(captured().size);
}
class LazyFloats() satisfies Iterator<Float> & {Float*}{
    variable Integer i=0;shared actual Iterator<Float> iterator()=>this;
    shared actual Float|Finished next(){i++;if(i==1){return -0.0;}if(i==2){return 0.0/0.0;}return finished;}
}
void lazyCarriers(){
    for(b in {for(n in Numbers(2)) n%2==0}.filter((Boolean b)=>true)){print(b);}
    for(b in {for(n in Numbers(1)) 255.byte}.filter((Byte b)=>true)){print(b.unsigned);}
    for(n in {for(n in Numbers(1)) 9007199254740993}.filter((Integer n)=>true)){print(n);}
    for(f in {for(f in LazyFloats()) f}.filter((Float f)=>true)){print(f);print(f==f);}
    for(text in {for(n in Numbers(2)) if(n==1) then null else "tail"}.filter((String? text)=>true)){
        if(exists text){print(text);}else{print("null yield");}
    }
    value item=Item(9);
    for(next in {for(n in Numbers(2)) item}.filter((Item next)=>true)){print(next===item);}
    for(next in {for(next in Items(item)) next}.filter((Item? next)=>true)){
        if(exists next){print(next===item);}else{print("null reference");}
    }
    for(n in {for(next in Items(item)) if(exists next) then next.id else 0}){print(n);}
    for(text in Texts().filter((String? text)=>if(exists text) then false else true)) {print(if(exists text) then true else false);}
}
class LazyOverride({Integer*} supplied) satisfies {Integer*}{
    shared actual Iterator<Integer> iterator(){print("bad override iterator");return NumberCursor(0);}
    shared actual {Integer*} filter(Boolean selecting(Integer n)){print("actual filter");return supplied;}
}
{Integer*} lazyMarked(){print("receiver");return LazyOverride(Numbers(2));}
Boolean(Integer) lazyPredicate(){print("callback argument");return (Integer n){print("bad override predicate");return false;};}
void lazyDispatch(){
    value retained=lazyMarked().filter;print("retained");print(retained(lazyPredicate()).size);
    print(lazyMarked().filter(lazyPredicate()).size);
    value withValues=LazyValueOverride(Numbers(1)).filter;print(withValues((Integer n)=>false).size);
    print(Numbers(5).filter((Integer n)=>n>1).filter((Integer n)=>n<4).size);
    {Integer*} actual=LazyOverride(Numbers(1));print(actual.filter((Integer n)=>false).size);
    Boolean(Integer) callback=(Integer n)=>n>1;
    {Integer*} exact=Numbers(3);value stored=exact.filter;print(stored(callback).size);
}

class LazyValueOverride({Integer*} supplied) satisfies {Integer*}{
    shared actual Iterator<Integer> iterator()=>NumberCursor(0);
    shared actual {Integer*} filter(Boolean(Integer) selecting){print("actual value filter");return supplied;}
}

void lazyConcreteReferences(Numbers? item,Numbers expected){
    value selected={for(n in Numbers(1)) item}.filter((Numbers? candidate)=>true);
    for(candidate in {for(candidate in selected) candidate}){
        if(exists candidate){print(candidate===expected);}else{print("null concrete stream");}
    }
}
{Integer*} lazyNestedSource(Integer length){print("inner source");return Numbers(length);}
Integer lazyNestedYield(Integer n){print("inner yield");return n;}
class LazyNestedOwner(){
    variable Integer amount=1;
    shared void change(){amount=2;}
    shared {Integer*} stream(Integer extra)=>{for(n in Numbers(2))
        if(n==1) then {for(m in lazyNestedSource(n+amount+extra)) lazyNestedYield(m)}.size
        else lazyEvaluate(()=>{for(m in lazyNestedSource(n+amount+extra)) lazyNestedYield(m)}.size)};
}
void lazyReviewedAdmissions(){
    value concrete=Numbers(2);
    for(item in {for(n in Numbers(2)) concrete}.filter((Numbers item)=>true)){print(item===concrete);}
    lazyConcreteReferences(concrete,concrete);lazyConcreteReferences(null,concrete);
    value nestedCounts={for(n in Numbers(2)) {for(m in Numbers(n)) m}.size};
    for(n in nestedCounts){print(n);}
    value guarded={for(n in Numbers(2)) if({for(m in Numbers(n)) m}.size==n) n};
    for(n in guarded){print(n);}
    value owner=LazyNestedOwner();value deferred=owner.stream(1);print("nested packaged");
    value cursor=deferred.iterator();print("outer acquired");owner.change();
    if(!is Finished n=cursor.next()){print(n);}
    if(!is Finished n=cursor.next()){print(n);}
    print(cursor.next() is Finished);
}

String(Integer) mapCallback(){print("mapper factory");return (Integer n){print("mapper");return n.string;};}
void mapTrace(){
    value values=lazyTraceSource().map<String>(mapCallback());print("mapped");
    value cursor=values.iterator();print("mapped iterator acquired");
    if(!is Finished text=cursor.next()){print(text);}
    if(!is Finished text=cursor.next()){print(text);}
    if(!is Finished text=cursor.next()){print(text);}
    print(cursor.next() is Finished);print(cursor.next() is Finished);
    print(values.fold<String>("again",(String total,String text)=>total+text));
    print(Numbers(0).map<String>((Integer n){print("bad empty map");return n.string;}).size);
    value sharedSource=LazyShared().map((Integer n)=>n.string);
    value first=sharedSource.iterator();value second=sharedSource.iterator();
    if(!is Finished text=first.next()){print(text);}
    if(!is Finished text=second.next()){print(text);}
    if(!is Finished text=first.next()){print(text);}
    print(second.next() is Finished);
}
void mapComposition(){
    value source=Numbers(4);
    for(text in source.filter((Integer n)=>n%2==0).map((Integer n)=>n.string)){print(text);}
    print(source.map((Integer n)=>n%2==0).filter((Boolean b)=>b).map((Boolean b)=>"hit").size);
    value texts=Texts().map<String?>((String? text)=>if(exists text) then text+"!" else null);
    for(text in texts){print(if(exists text) then text else "mapped null text");}
    value item=Item(4);
    for(next in Items(item).map<Item?>((Item? next)=>next)){
        if(exists next){print(next===item);}else{print("mapped null reference");}
    }
    for(duplicate in Numbers(2).map<Item>((Integer n)=>item)){print(duplicate===item);}
    for(b in Numbers(1).map<Byte>((Integer n)=>255.byte)){print(b.unsigned);}
    for(n in Numbers(1).map<Integer>((Integer n)=>9007199254740993)){print(n);}
    for(f in LazyFloats().map<Float>((Float f)=>f)){print(f);print(f==f);}
}
interface Projector{shared formal {T*} project<T>(T(Integer) convert);}
class MapProjector({Integer*} source) satisfies Projector{
    shared actual {R*} project<R>(R(Integer) convert)=>{for(n in source) if(n>1) convert(n)};
}
interface DefaultProjector{
    shared default {T*} project<T>(T convert(Integer n))=>{for(n in Numbers(1)) convert(n)};
}
class InheritedProjector() satisfies DefaultProjector{}
class MapOverride() satisfies {Integer*}{
    shared actual Iterator<Integer> iterator(){print("bad map override iterator");return NumberCursor(0);}
    shared actual {T*} map<T>(T collecting(Integer n)){
        print("actual map");return {for(n in Numbers(1)) collecting(n)};
    }
}
MapOverride mapMarked(){print("map receiver");return MapOverride();}
{Integer*} mapView(){return mapMarked();}
{String*}(String(Integer)) passMap({String*}(String(Integer)) project)=>project;
void mapDispatch(){
    Projector projector=MapProjector(Numbers(3));
    print(projector.project<String>((Integer n)=>n.string).size);
    value bound=projector.project<String>;
    for(text in bound((Integer n)=>n.string)){print(text);}
    for(text in InheritedProjector().project((Integer n)=>"default project "+n.string)){print(text);}
    value concrete=mapMarked();
    for(text in concrete.map((Integer n)=>n.string)){print(text);}
    {Integer*} stream=concrete;
    for(text in stream.map((Integer n)=>n.string)){print(text);}
    value retained=passMap(mapView().map<String>);
    value invoke=()=>retained((Integer n)=>n.string);print("map retained");
    for(text in invoke()){print(text);}
}
class LengthCursor() satisfies Iterator<String?>{
    variable Integer index=0;
    shared actual String?|Finished next(){
        index++;print(index);if(index==1){return null;}if(index==2){return "text";}return finished;
    }
}
class LengthValues() satisfies {String?*}{
    shared actual Iterator<String?> iterator(){print("length iterator");return LengthCursor();}
}
class LengthOverride() satisfies {String?*}{
    shared actual Iterator<String?> iterator(){print("bad length override iterator");return LengthCursor();}
    shared actual Boolean longerThan(Integer length){print("actual longer");return false;}
    shared actual Boolean shorterThan(Integer length){print("actual shorter");return true;}
}
{String?*} lengthMarked(){print("length receiver");return LengthOverride();}
void streamLengthBounds(){
    value stream=LengthValues();print("length fast paths");
    print(stream.longerThan(-1));print(stream.shorterThan(0));
    print("length greater than zero");print(stream.longerThan(0));
    print("length equal");print(stream.longerThan(2));print(stream.shorterThan(2));
    print("length less than");print(stream.shorterThan(3));
    print(Numbers(0).longerThan(0));print(Numbers(0).shorterThan(1));
    print(LengthOverride().longerThan(-1));print(LengthOverride().shorterThan(0));
    {String?*} actual=LengthOverride();print(actual.longerThan(-1));print(actual.shorterThan(0));
    value longer=lengthMarked().longerThan;print("longer retained");print(longer(-1));
    value shorter=lengthMarked().shorterThan;print("shorter retained");print(shorter(0));
    value retainedLonger=stream.longerThan;value retainedShorter=stream.shorterThan;
    print(retainedLonger(-1));print(retainedShorter(0));
}

Boolean mappedNullText(String? text)=>if(exists text) then false else true;
Boolean mappedNullItem(Item? item)=>if(exists item) then false else true;
void nullableMapperResults(){
    value source=Numbers(2);
    print(let ({String*} exact=source.map<String>((Integer n)=>n.string)) exact.size);
    value stringProjection=source.map<String?>;
    value itemProjection=source.map<Item?>;
    print(source.map<String?>((Integer n)=>null).count(mappedNullText));
    print(source.map<String?>((Integer n){return null;}).count(mappedNullText));
    print(stringProjection((Integer n)=>null).count(mappedNullText));
    print(stringProjection((Integer n){return null;}).count(mappedNullText));
    print(source.map<Item?>((Integer n)=>null).count(mappedNullItem));
    print(source.map<Item?>((Integer n){return null;}).count(mappedNullItem));
    print(itemProjection((Integer n)=>null).count(mappedNullItem));
    print(itemProjection((Integer n){return null;}).count(mappedNullItem));
    for(text in stringProjection((Integer n)=>n.string)){if(exists text){print(text);}}
    for(item in itemProjection((Integer n){return Item(n);})){if(exists item){print(item.id);}}
}

void showNumber(Integer? candidate){
    if(exists candidate){print(candidate);}else{print("absent");}
}
void showText(String? candidate){
    if(exists candidate){print(candidate);}else{print("absent");}
}
Integer? optionalNumber(Integer? candidate)=>candidate;
Boolean unexpectedPredicate(Integer n){print("unexpected predicate");return true;}
void streamElementAccess(){
    print("element access");
    {Integer*} mapped=Numbers(3).map((Integer n)=>n*10);
    showNumber(mapped.first);
    value at=mapped.getFromFirst;
    variable Integer? indexed=at(1);
    showNumber(indexed);showNumber(mapped.last);indexed=at(3);showNumber(indexed);
    showNumber(optionalNumber(0));
    print(if(exists n=mapped.first) then n+1 else 0);
    value empty=Numbers(0);
    showNumber(empty.first);showNumber(empty.last);showNumber(empty.getFromFirst(0));
    showNumber(empty.find(unexpectedPredicate));showNumber(empty.findLast(unexpectedPredicate));
    if(exists bit=Bits(2).last){print(bit);}else{print("missing Boolean");}
    if(exists f=LazyFloats().first){print(f);}else{print("missing Float");}
    if(exists b=Numbers(1).map((Integer n)=>0.byte).getFromFirst(0)){print(b.unsigned);}else{print("missing Byte");}
    showText(Numbers(1).map((Integer n)=>"non-null text").first);
    value item=Item(5);
    value items=Items(item);
    if(exists head=items.first){print("unexpected item");}else{print("null reference first");}
    if(exists tail=items.last){print(tail===item);}else{print("missing reference");}
    if(exists found=items.findLast((Item next)=>next.id==5)){print(found===item);}else{print("missing match");}
}

class AccessCursor() satisfies Iterator<String?>{
    variable Integer index=0;
    shared actual String?|Finished next(){
        index++;print("pull "+index.string);
        if(index==1 || index==3){return null;}
        if(index==2){return "early";}
        if(index==4){return "late";}
        return finished;
    }
}
class AccessValues() satisfies {String?*}{
    shared actual Iterator<String?> iterator(){print("access iterator");return AccessCursor();}
}
class AccessOne(String? item,Boolean present) satisfies Iterator<String?>{
    variable Boolean pulled=false;
    shared actual String?|Finished next(){
        print("changing pull");
        if(!present || pulled){return finished;}
        pulled=true;return item;
    }
}
class AccessChanging(Boolean secondItem,String? replacement) satisfies {String?*}{
    variable Integer opened=0;
    shared actual Iterator<String?> iterator(){
        opened++;print("changing iterator "+opened.string);
        if(opened==1){return AccessOne("first version",true);}
        return AccessOne(replacement,secondItem);
    }
}
class AccessActual() satisfies {Integer*}{
    shared actual Iterator<Integer> iterator(){print("actual iterator");return NumberCursor(0);}
    shared actual Integer? first {print("actual first");return 91;}
    shared actual Integer? getFromFirst(Integer index){print("actual index");return index+92;}
}
{Integer*} accessMarked(){print("access receiver");return AccessActual();}
void streamAccessEffects(){
    value values=AccessValues();
    print("null head");showText(values.first);
    print("indexed present");showText(values.getFromFirst(1));
    print("indexed null");showText(values.getFromFirst(0));
    print("indexed missing");showText(values.getFromFirst(4));
    print("indexed negative");showText(values.getFromFirst(-1));
    showText(AccessChanging(false,null).last);
    showText(AccessChanging(true,"second version").last);
    showText(AccessChanging(true,null).last);
    value actual=AccessActual();showNumber(actual.first);showNumber(actual.getFromFirst(0));
    {Integer*} through=actual;showNumber(through.last);
    value bound=accessMarked().getFromFirst;print("index retained");showNumber(bound(1));
}

Boolean accessMatch(String text){print("match "+text);return text=="early" || text=="late";}
Boolean accessMiss(String text){print("miss "+text);return text=="different";}
class SearchActual() satisfies {String?*}{
    shared actual Iterator<String?> iterator(){print("unexpected search iterator");return AccessCursor();}
    shared actual String? find(Boolean selecting(String text)){
        print("actual find");if(selecting("early")){return "actual hit";}return null;
    }
    shared actual String? findLast(Boolean(String) selecting){
        print("actual findLast");if(selecting("late")){return "actual last hit";}return null;
    }
}
{String?*} searchMarked(){print("search receiver");return SearchActual();}
void streamSearch(){
    value values=AccessValues();
    print("find first");showText(values.find(accessMatch));
    print("find last");value findLast=values.findLast;showText(findLast(accessMatch));
    print("find miss");showText(values.find(accessMiss));
    print("last miss");showText(findLast(accessMiss));
    print("source guard");
    for(text in Texts()){if(exists text, accessMiss(text)){print("unexpected guard");}}
    value actual=SearchActual();
    showText(actual.find(accessMatch));showText(actual.findLast(accessMatch));
    {String?*} through=actual;
    showText(through.find(accessMatch));showText(through.findLast(accessMatch));
    value bound=searchMarked().find;print("find retained");showText(bound(accessMatch));
    value lastBound=searchMarked().findLast;print("findLast retained");showText(lastBound(accessMatch));
    if(exists even=Numbers(4).findLast((Integer n)=>n%2==0)){print(even);}else{print("missing integer match");}
}

Integer? optionalOdd(Integer n){if(n==2){return null;}return n;}
Integer? keepOptional(Integer? previous,Integer? current){if(exists current){return current;}return previous;}
Boolean nullNumber(Integer? n)=>if(exists n) then false else true;
Boolean matchOptionalNumber(Integer n){print("search "+n.string);return true;}
void coalescedNumbers(){
    print("coalesced numbers");
    value numbers=Numbers(3);
    value optional=numbers.map<Integer?>(optionalOdd);
    print(optional.size);
    showNumber(optional.getFromFirst(1));
    value present=optional.coalesced;
    for(n in present){print(n);}
    print(present.fold<Integer>(0,(Integer a,Integer b)=>a+b));
    value fold=optional.fold<Integer?>;
    showNumber(fold(null,keepOptional));
    showNumber(optional.first);showNumber(optional.last);
    value at=optional.getFromFirst;showNumber(at(2));
    value nullFirst={for(n in optional) if(nullNumber(n)) n};
    showNumber(nullFirst.first);showNumber(nullFirst.last);
    // The predicate sees only present elements. The leading null must be skipped.
    value direct=OptionalNumbers();
    showNumber(direct.find(matchOptionalNumber));
    value findLast=direct.findLast;showNumber(findLast(matchOptionalNumber));
    print(direct.filter(nullNumber).size);
    showNumber(optional.fold<Integer?>(null,(Integer? a,Integer? n)=>n));
    showNumber(direct.fold<Integer?>(7,(Integer? a,Integer? n)=>n));
    print(Numbers(0).coalesced.empty);print(numbers.coalesced.size);
    value projection=numbers.map<Integer?>;
    print(projection((Integer n)=>null).coalesced.empty);
    print(numbers.map<Integer?>((Integer n){return null;}).count(nullNumber));
    for(n in numbers.map<Integer?>((Integer n)=>0).coalesced){print(n);break;}
    for(n in projection((Integer n)=>n).coalesced){print(n);break;}
}
class OptionalNumberCursor() satisfies Iterator<Integer?>{
    variable Integer i=0;
    shared actual Integer?|Finished next(){
        i++;
        if(i==1 || i==3){return null;}
        if(i==2){return 0;}
        return finished;
    }
}
class OptionalNumbers() satisfies {Integer?*}{
    shared actual Iterator<Integer?> iterator()=>OptionalNumberCursor();
}
void coalescedCarriers(){
    print("coalesced carriers");
    value numbers=Numbers(2);
    value bits=numbers.map<Boolean?>((Integer n){if(n==1){return null;}return false;});
    value floats=numbers.map<Float?>((Integer n){if(n==1){return null;}return -0.0;});
    value bytes=numbers.map<Byte?>((Integer n){if(n==1){return null;}return 255.byte;});
    for(b in bits.coalesced){print(b);}
    for(f in floats.coalesced){print(1.0/f);}
    for(b in bytes.coalesced){print(b.unsigned);}
    for(text in Texts().coalesced){print(text);}
    value item=Item(37);
    for(present in Items(item).coalesced){print(present===item);}
    value cursor=OptionalNumbers().iterator();
    if(!is Finished n=cursor.next()){showNumber(n);}
    if(!is Finished n=cursor.next()){showNumber(n);}
    if(!is Finished n=cursor.next()){showNumber(n);}
    print(cursor.next() is Finished);
}
class CoalescedActual() satisfies {Integer?*}{
    shared actual Iterator<Integer?> iterator(){print("unexpected override iterator");return OptionalNumberCursor();}
    shared actual {Integer*} coalesced {print("actual coalesced");return Numbers(1);}
}
class CoalescedShortcut() satisfies {Integer*}{
    shared actual Iterator<Integer> iterator()=>NumberCursor(0);
    coalesced=>Numbers(2);
}
CoalescedActual coalescedMarked(){print("coalesced receiver");return CoalescedActual();}
void coalescedDispatch(){
    print("coalesced dispatch");
    value concrete=coalescedMarked().coalesced;print("concrete read");print(concrete.size);
    {Integer?*} exact=coalescedMarked();
    value inheritedSlot=exact.coalesced;print("exact read");print(inheritedSlot.size);
    print(CoalescedShortcut().coalesced.size);
}
Integer? markPresence(Integer n){print("presence "+n.string);return optionalOdd(n);}
Integer markedTimesTen(Integer n){print("presence yield "+n.string);return n*10;}
void coalescedPulls(){
    value values={for(n in lazyTraceSource()) if(exists present=markPresence(n)) markedTimesTen(present)};
    print("presence constructed");
    value left=values.iterator();
    value right=values.iterator();
    print("presence acquired");
    if(!is Finished n=left.next()){print(n);}
    if(!is Finished n=right.next()){print(n);}
    if(!is Finished n=left.next()){print(n);}
    print(left.next() is Finished);print(left.next() is Finished);
    if(!is Finished n=right.next()){print(n);}
    print(right.next() is Finished);
    value view=LengthValues().coalesced;
    print("coalesced constructed");for(text in view){print(text);}for(text in view){print(text);}
    for(n in {for(n in OptionalNumbers()) if(exists n) n+5}){print(n);}
}

String joinReduction(String|Integer partial,Integer next) {
    print("step");
    if(is Integer partial){return partial.string+next.string;}
    else{return partial+next.string;}
}
void showReduction(String|Integer|Null result) {
    if(is Integer result){print(result);}
    else if(is String result){print(result);}
    else{print("empty");}
}
String joinNullSeed(String|Integer|Null partial,Integer? next) {
    if(is Null partial){return "null seed";}
    if(is String partial){return partial;}
    return partial.string;
}
class ReduceActual() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator(){print("unexpected reduce iterator");return NumberCursor(0);}
    shared actual R|Integer|Null reduce<R>(R accumulating(R|Integer partial,Integer next)) {
        print("actual reduce");
        return accumulating(4,5);
    }
}
{Integer*} markReduceReceiver(){print("reduce receiver");return ReduceActual();}
String(String|Integer,Integer) markReduceArgument(){print("reduce argument");return joinReduction;}
Item keepReduceItem(Item|Null partial,Item? next) {
    if(exists next){return next;}
    if(exists partial){return partial;}
    return Item(-1);
}
Other otherReduceItem(Other|Item|Null partial, Item? next)=>Other(19);
void distinguishReduceItem(Other|Item|Null result,Item original) {
    if(!is Item result) {
        if(is Other result){print(result.id);}
        else{print("no item");}
    } else {print(result===original);}
}
Float accumulatorFloat(Float|Integer partial,Integer next){
    if(is Integer partial){print("integer seed");return -0.0;}
    print("float partial");
    return partial;
}
Float|Integer markUnion(Float|Integer input){print("union operand");return input;}
void signedUnion(Float|Integer input){
    if(!is Float number=markUnion(input)){print(number);}
    else if(is Float input){print(1.0/input);}
}
Integer|Float chooseUnion(Boolean takeFloat)=>if(takeFloat) then -0.0 else 3;
Integer? dropReduceValue(Integer? partial,Integer next)=>null;
Integer|String|Null unionLocal()=>let (Integer|String|Null part=null) part;
Boolean|Integer chooseBooleanUnion(Boolean pick)=>if(pick) then false else 5;
Boolean|Integer chooseNestedBooleanUnion(Boolean pick,Boolean nested)=>
    if(pick) then (if(nested) then false else false) else 5;
Boolean|Integer chooseComposedUnion(Boolean pick,Boolean inner)=>
    if(pick) then (if(inner) then false else 5) else 6;
Boolean|Integer|Null chooseNullableComposedUnion(Boolean pick,Boolean inner,Boolean nullable)=>
    if(pick) then 7 else (if(inner) then (if(nullable) then true else null) else 8);
Boolean|Integer chooseBothUnions(Boolean pick,Boolean inner)=>
    if(pick) then (if(inner) then true else 9) else (if(inner) then false else 10);
void booleanUnionComplement(Boolean|Integer|Null input) {
    if(is Integer input) {print(input);}
    else if(!is Null input) {print(input);}
    else {print("boolean complement absent");}
}
void nonNullUnionComplement(Boolean|Integer|Null input) {
    if(is Null input) {print("null case");}
    else if(!is Boolean input) {print(input);}
    else {print(input);}
}
void heterogeneousReductions() {
    showReduction(Numbers(0).reduce<String>(joinReduction));
    showReduction(Numbers(1).reduce<String>(joinReduction));
    value bound=Numbers(3).reduce<String>;
    showReduction(bound(joinReduction));
    showNumber(Numbers(3).reduce((Integer a,Integer b)=>a+b));
    showReduction(OptionalNumbers().reduce<String>(joinNullSeed));
    value drops=Numbers(2).reduce<Integer?>;
    showNumber(drops(dropReduceValue));
    showNumber(Numbers(2).reduce<Integer?>((Integer? partial,Integer next)=>null));
    showNumber(drops((Integer? partial,Integer next)=>null));
    showReduction(markReduceReceiver().reduce<String>(markReduceArgument()));
    value actual=ReduceActual();
    showReduction(actual.reduce<String>(joinReduction));
    value virtual=markReduceReceiver().reduce<String>;
    print("retained reduce");
    showReduction(virtual(markReduceArgument()));
    value item=Item(17);
    if(is Item same=Items(item).reduce<Item>(keepReduceItem)){print(same===item);}
    distinguishReduceItem(Items(item).reduce<Other>(otherReduceItem),item);
    distinguishReduceItem(Items(item).coalesced.reduce<Other>((Other|Item a,Item b)=>Other(27)),item);
    value number=Numbers(3).reduce<Float>(accumulatorFloat);
    if(is Float number){print(1.0/number);}
    value send=signedUnion;send(chooseUnion(false));send(chooseUnion(true));
    variable Integer|String|Null local="before update";
    local=7;showReduction(local);
    local=null;showReduction(local);
    local="after update";showReduction(local);
    showReduction(unionLocal());
    Boolean|Integer flag=false;
    if(is Boolean flag){print(flag);}
    value choose=chooseBooleanUnion;
    booleanUnionComplement(choose(true));booleanUnionComplement(choose(false));booleanUnionComplement(null);
    nonNullUnionComplement(false);nonNullUnionComplement(9);nonNullUnionComplement(null);
    booleanUnionComplement(chooseNestedBooleanUnion(true,false));
    booleanUnionComplement(chooseNestedBooleanUnion(false,true));
    value composed=chooseComposedUnion;
    booleanUnionComplement(composed(true,true));
    booleanUnionComplement(composed(true,false));
    booleanUnionComplement(composed(false,true));
    nonNullUnionComplement(chooseNullableComposedUnion(true,false,false));
    nonNullUnionComplement(chooseNullableComposedUnion(false,true,true));
    nonNullUnionComplement(chooseNullableComposedUnion(false,true,false));
    nonNullUnionComplement(chooseNullableComposedUnion(false,false,true));
    booleanUnionComplement(chooseBothUnions(true,true));
    booleanUnionComplement(chooseBothUnions(false,true));
}

Integer? listedOdd(Integer x){if(x==2){return null;}return x;}
String listedFallback(){print("replacement");return "missing";}
{Integer?*} listedReceiver(){print("receiver");return Numbers(3).map<Integer?>(listedOdd);}
class ListedMapActual(Boolean listed) satisfies {Integer?*} {
    shared actual Iterator<Integer?> iterator(){print("map cursor");return OptionalNumberCursor();}
    shared actual {T*} map<T>(T collecting(Integer? element)){
        print("map override");
        if(listed){return {collecting(null),collecting(7)};}
        return {for(element in this) collecting(element)};
    }
}
class ListedReplacementActual() satisfies {Integer?*} {
    shared actual Iterator<Integer?> iterator()=>OptionalNumberCursor();
    shared actual {D|Integer*} defaultNullElements<D>(D fallback)
            given D satisfies Object {
        print("replacement override");
        return {for(element in this) element else fallback};
    }
}
Integer listedMark(Integer valueToPrint){print("listed "+valueToPrint.string);return valueToPrint;}
class ListedOwner(Integer seed){
    variable Integer index=seed;
    Integer increment(){index++;return index;}
    shared {Integer?*} items(Integer local)=>{listedMark(local),null,listedMark(increment())};
}
{Integer?*} keepListed({Integer?*} input)=>input;
void listedStreamDefaults(){
    value replace=listedReceiver().defaultNullElements<String>;
    value retained=replace(listedFallback());
    print("made");
    for(item in retained){showReduction(item);}
    for(item in retained){showReduction(item);}
    {Integer?*} virtual=ListedMapActual(false);
    value mapped=virtual.defaultNullElements(listedFallback());
    print("mapped");
    for(item in mapped){showReduction(item);}
    value listed=ListedMapActual(true).defaultNullElements<String>;
    value listedMapped=listed("listed map fallback");
    print("listed map constructed");
    for(item in listedMapped){showReduction(item);}
    {Integer?*} custom=ListedReplacementActual();
    value direct=custom.defaultNullElements("direct");
    value overriding=ListedReplacementActual().defaultNullElements<String>;
    value bound=overriding("bound");
    for(item in direct){showReduction(item);}
    for(item in bound){showReduction(item);}
    value input=ListedOwner(40).items(9);
    print("listed constructed");
    value a=input.iterator();
    value b=input.iterator();
    print("listed initialized");
    if(!is Finished first=a.next()){showNumber(first);}
    if(!is Finished other=b.next()){showNumber(other);}
    if(!is Finished nil=a.next()){showNumber(nil);}
    if(!is Finished third=a.next()){showNumber(third);}
    print(a.next() is Finished);print(a.next() is Finished);
    while(!is Finished item=b.next()){showNumber(item);}
    {Integer?*} contextual=keepListed({1,null,3});
    {Integer|String*} output=contextual.defaultNullElements("missing");
    for(item in output){showReduction(item);}
    print(contextual.defaultNullElements(2).fold(0,(Integer a,Integer b)=>a+b));
    {Null*} nulls={null,null};for(item in nulls.defaultNullElements("nil")){print(item);}
    {Integer|Boolean|Null*} mixed={7,true,false,null};
    for(item in mixed.defaultNullElements(12)){nonNullUnionComplement(item);}
    value original=Item(23);value fallback=Other(24);
    {Item|Other|Null*} objects={original,null,fallback};
    for(item in objects.defaultNullElements(fallback)){
        if(is Item item){print(item===original);}else{print(item===fallback);}
    }
}

Null observedNull(){print("nil coercion");return null;}
Integer? optionalizedNull()=>observedNull();
Item? optionalizedItem()=>observedNull();
void nullOnlyStreamOperations(){
    {Null*} values={null,null};
    values.each(void (Null n){print("direct nil");});
    value each=values.each;
    each(void (Null n){print("retained nil");});
    print(values.any((Null n)=>false));
    print(values.every((Null n)=>true));
    value count=values.count;
    print(count((Null n)=>true));
    print(values.filter((Null n)=>true).size);
    value map=values.map<Null>;
    value cursor=map((Null n)=>n).iterator();
    while(!is Finished nil=cursor.next()){print("mapped nil");}
    print(cursor.next() is Finished);
    print(values.fold(0,(Integer total,Null n)=>total+1));
    value reduce=values.reduce<Integer>;
    showNumber(reduce((Integer? partial,Null n)=>7));
    showNumber(optionalizedNull());
    if(exists absent=optionalizedItem()){print(absent.id);}else{print("absent item");}
}
class EmptyNullCursor() satisfies Iterator<Null>{
    shared actual Null|Finished next()=>finished;
}
class VirtualNullStream() satisfies {Null*}{
    shared actual Iterator<Null> iterator()=>EmptyNullCursor();
    shared actual {R*} map<R>(R collecting(Null n)){
        print("virtual null map");
        return {collecting(null),collecting(null)};
    }
    shared actual Boolean any(Boolean selecting(Null n)){
        print("virtual null any");
        return selecting(null);
    }
    shared actual R fold<R>(R initial,R accumulating(R partial,Null n)){
        print("virtual null fold");
        return accumulating(initial,null);
    }
}
void virtualNullStreamOperations(){
    {Null*} input=VirtualNullStream();
    for(item in input.defaultNullElements("direct replacement")){print(item);}
    value replace=input.defaultNullElements<Integer>;
    for(item in replace(9)){print(item);}
    print(input.any((Null n)=>true));
    value any=input.any;
    print(any((Null n)=>false));
    print(input.fold(3,(Integer partial,Null n)=>partial+1));
    value fold=input.fold<Integer>;
    print(fold(5,(Integer partial,Null n)=>partial+1));
}
class EmptyMixedCursor() satisfies Iterator<Integer|String>{
    shared actual Integer|String|Finished next()=>finished;
}
class MixedFirstActual() satisfies {Integer|String*}{
    shared actual Iterator<Integer|String> iterator(){
        print("empty mixed iterator");
        return EmptyMixedCursor();
    }
    shared actual Integer|String|Null first=>"declared first";
}
class MixedFirstShortcut() satisfies {Integer|String*}{
    shared actual Iterator<Integer|String> iterator(){
        print("empty mixed shortcut iterator");
        return EmptyMixedCursor();
    }
    first=>42;
}
Integer|String|Null markMixedFirst(String marker,Integer n){print(marker);return n;}
class MixedFirstStored() satisfies {Integer|String*}{
    shared actual Iterator<Integer|String> iterator()=>EmptyMixedCursor();
    shared actual Integer|String|Null first=markMixedFirst("stored first initialized",88);
}
class MixedFirstConstructor(shared actual Integer|String|Null first) satisfies {Integer|String*}{
    shared actual Iterator<Integer|String> iterator()=>EmptyMixedCursor();
}
void heterogeneousElementRefinements(){
    {Integer|String*} actual=MixedFirstActual();
    showReduction(actual.first);showReduction(actual.last);
    {Integer|String*} shortcut=MixedFirstShortcut();
    showReduction(shortcut.first);showReduction(shortcut.last);
    {Integer|String*} stored=MixedFirstStored();
    showReduction(stored.first);showReduction(stored.last);
    {Integer|String*} constructed=MixedFirstConstructor(markMixedFirst("constructor first initialized",99));
    showReduction(constructed.first);showReduction(constructed.last);
}

class NullableTextCursor() satisfies Iterator<String?>{
    variable Integer position=0;
    shared actual String?|Finished next(){
        position++;
        if(position==1){return null;}
        if(position==2){return "present";}
        return finished;
    }
}
class NullableTextMapActual() satisfies {String?*}{
    shared actual Iterator<String?> iterator()=>NullableTextCursor();
    shared actual {R*} map<R>(R collecting(String? item)){
        print("virtual text map");
        return {collecting(null),collecting("present")};
    }
}
class NullableTextReplacementActual() satisfies {String?*}{
    shared actual Iterator<String?> iterator()=>NullableTextCursor();
    shared actual {R|String*} defaultNullElements<R>(R replacement)
            given R satisfies Object {
        print("virtual text replacement");
        return {for(item in this) item else replacement};
    }
}
void nullableTextStreamRefinements(){
    {String?*} projected=NullableTextMapActual();
    for(item in projected.defaultNullElements("direct map fallback")){print(item);}
    value mapReplacement=projected.defaultNullElements<Integer>;
    for(item in mapReplacement(31)){showReduction(item);}
    {String?*} overridden=NullableTextReplacementActual();
    for(item in overridden.defaultNullElements("direct text fallback")){print(item);}
    value actualReplacement=overridden.defaultNullElements<Integer>;
    for(item in actualReplacement(32)){showReduction(item);}
}

Integer nonemptyItem(String marker, Integer item) {
    print(marker);
    return item;
}
{Integer+} nonemptyNumbers() => {nonemptyItem("pull one", 1), nonemptyItem("pull two", 2), nonemptyItem("pull three", 3)};
{Integer+} passNonempty({Integer+} input) {
    return input;
}
{Integer*} widenNonempty({Integer+} input) => input;
{Integer+} routeNonempty({Integer+}({Integer+}) relay, {Integer+} input) => relay(input);

class StreamBox<T>(shared T stream) {}
interface StreamSource<out T> { shared formal T stream; }
class ListedSource(shared actual {Integer+} stream) satisfies StreamSource<{Integer+}> {}

void nonemptyTransport() {
    {Integer+} exact = routeNonempty(passNonempty, nonemptyNumbers());
    value widen = widenNonempty;
    {Integer*} wide = widen(exact);
    value replay = () => exact;
    print("before pulls");
    for (item in replay()) { print(item); }
    for (item in wide) { print(item); }
    value inferred = {4, 5};
    for (item in inferred) { print(item); }
    for (item in {6, 7}) { print(item); }
    {Integer?+} nullable = {null, 8};
    {Integer?*} widenedNullable = nullable;
    for (item in widenedNullable) {
        if (exists item) { print(item); } else { print("nonempty null"); }
    }
    {Null+} nullOnly = {null};
    for (item in nullOnly) { print("null-only payload"); }
    StreamBox<out {Integer+}> boxed = StreamBox<{Integer+}>({9});
    StreamSource<{Integer+}> source = ListedSource({10});
    for (item in boxed.stream) { print(item); }
    for (item in source.stream) { print(item); }
    for (item in StreamBox<{Integer*}>(source.stream).stream) { print(item); }
}

interface ExactNumbers satisfies {Integer+} {}
interface InheritedExactNumbers satisfies ExactNumbers {}
class OneCursor(Integer item) satisfies Iterator<Integer> {
    variable Boolean open=true;
    shared actual Integer|Finished next() {
        print("one pull");
        if (open) {
            open=false;
            return item;
        }
        return finished;
    }
}
class One(Integer item) satisfies InheritedExactNumbers {
    shared actual Iterator<Integer> iterator() {
        print("one iterator");
        return OneCursor(item);
    }
}
class OneFirst() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator()=>OneCursor(0);
    shared actual Integer first { print("virtual nonempty first"); return 31; }
}
class OneNullCursor() satisfies Iterator<String?> {
    variable Boolean open=true;
    shared actual String?|Finished next() {
        if (open) { open=false; return null; }
        return finished;
    }
}
class NonemptyTexts() satisfies {String?+} {
    shared actual Iterator<String?> iterator()=>OneNullCursor();
}
class NonemptyTextMap() satisfies {String?+} {
    shared actual Iterator<String?> iterator()=>TextIterator();
    shared actual {R+} map<R>(R collecting(String? item)) {
        print("virtual nonempty map");
        return {collecting(null)};
    }
}
void nonemptyFirst() {
    Integer listed=nonemptyNumbers().first;
    print(listed);
    Integer source=One(7).first;
    print(source);
    ExactNumbers chain=One(8);
    print(chain.first);
    {Integer*} wide=chain;
    Integer? mapped=wide.map((Integer item)=>item+1).first;
    if (exists mapped) { print(mapped); }
    {Integer+} refined=OneFirst();
    {Integer*} wideRefined=refined;
    print(refined.first);
    if (exists first=wideRefined.first) { print(first); }
    String? nullable=NonemptyTexts().first;
    print(nullable else "null payload");
    {Null+} nullOnly={null};
    assertNullFirst(nullOnly.first);
    {String?+} singletonNull=NonemptyTexts();
    {String?*} wideNull=singletonNull;
    print(wideNull.coalesced.first else "coalesced absent");
    if (exists dropped=wide.filter((Integer item)=>false).first) { print(dropped); }
    else { print("filter absent"); }
    {String?*} wideMapped=NonemptyTextMap();
    print(wideMapped.defaultNullElements("virtual replacement").first else "bad");
}
void assertNullFirst(Null item) { print("null-only first"); }

Integer appendDigit(Integer partial,Integer item) {
    print("append digit");
    return partial*10+item;
}
Integer digits({Integer+} values) => values.reduce<Integer>(appendDigit);
class NonemptyReduceActual() satisfies ExactNumbers {
    shared actual Iterator<Integer> iterator() {
        print("unexpected nonempty reduce iterator");
        return OneCursor(0);
    }
    shared actual R|Integer reduce<R>(R accumulating(R|Integer partial,Integer next)) {
        print("actual nonempty reduce");
        return accumulating(4,5);
    }
}
{Integer+} markNonemptyReduceReceiver() {
    print("nonempty reduce receiver");
    return NonemptyReduceActual();
}
String? joinNullable(String? partial,String? item) {
    print("join nullable");
    return (partial else "null")+(item else "null");
}
void showNonemptyReduction(String|Integer result) {
    if (is String result) { print(result); }
    else { print(result); }
}
void nonemptyReductions() {
    print(digits(nonemptyNumbers()));
    print(digits(One(7)));
    value retained=nonemptyNumbers().reduce<Integer>;
    print("retained nonempty reduce");
    print(retained(appendDigit));
    {Integer+} singleton={4};
    showNonemptyReduction(singleton.reduce<String>(joinReduction));
    value distinct=nonemptyNumbers().reduce<String>;
    showNonemptyReduction(distinct(joinReduction));
    showNonemptyReduction(markNonemptyReduceReceiver().reduce<String>(markReduceArgument()));
    value virtual=markNonemptyReduceReceiver().reduce<String>;
    print("retained nonempty virtual reduce");
    showNonemptyReduction(virtual(markReduceArgument()));
    {Integer*} widened=NonemptyReduceActual();
    showReduction(widened.reduce<String>(joinReduction));
    print(NonemptyTexts().reduce<String?>(joinNullable) else "null seed");
    {String?+} nullable={null,"text",null};
    print(nullable.reduce<String?>(joinNullable) else "bad");
    value nullableRetained=nullable.reduce<String?>;
    print(nullableRetained((String? partial,String? item)=>null) else "null result");
}

class Array(Integer item) {
    shared Integer size => item;
}
class EmptyArrayInput() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() => Numbers(0).iterator();
    shared NativeArray<Integer> snapshot() => NativeArray(this);
}
{Integer+} arrayInput() {
    print("array argument");
    return One(7);
}
NativeArray<Integer> sameArray(NativeArray<Integer> source) => source;
void arrayMaterialization() {
    value array = NativeArray(arrayInput());
    value keep = sameArray;
    print(array.empty);
    print(keep(array).size);
    for (item in array) { print(item); }
    for (item in keep(array)) { print(item); }
    value left = array.iterator();
    value right = array.iterator();
    print(left.next() is Finished);
    print(left.next() is Finished);
    print(left.next() is Finished);
    print(right.next() is Finished);
    print(NativeArray(Numbers(0)).empty);
    value absent = EmptyArrayInput().snapshot();
    print(absent.empty);
    print(absent.size);
    for (item in absent) { print("unexpected item"); }
    {Integer?*} maybe = {3, null, 4};
    for (item in NativeArray<Integer?>(maybe)) {
        if (exists item) { print(item); } else { print("array null"); }
    }
    value token = Item(5);
    value objects = NativeArray<Item>({token, token});
    for (item in objects) { print(item === token); }
    print(Array(42).size);
}

[] literalEmpty48() => [];
[] objectEmpty48() => empty;
[] refinedEmpty48() => empty.sequence();
Integer[] nativeEmpty48() => NativeArray<Integer>(Numbers(0)).sequence();
Integer[] copiedEmpty48(Integer[] values) => values.sequence();
{Integer*} projectedEmpty48() {
    {Integer*} values = [];
    return values.map<Integer>((Integer item) => item);
}
Iterator<Nothing> cursorEmpty48() => [].iterator();
Iterator<Integer> viewedCursorEmpty48(Integer[] values) => values.iterator();
Item snapshotItem48() => Item(48);
NativeArray<Item> arrayForSnapshot48(Item item) => NativeArray<Item>({item});
Item[] copiedSnapshot48(NativeArray<Item> values) => values.sequence();
Integer? firstSnapshot48(Integer[] values) => values.first;
Integer reduceSnapshot48([Integer+] values) => values.reduce<Integer>((Integer partial, Integer item) => partial);

void showSequenceItem(Integer? item) {
    if (exists item) { print(item); } else { print("sequence null"); }
}
Boolean chooseSequenceItem(Integer? item) {
    showSequenceItem(item);
    if (exists item) { return true; }
    return false;
}
Boolean reverseMatch48(Integer item) {
    print(item);
    return item == 3;
}

void observeSequence48({Integer?*} stream) { showSequenceItem(stream.first); }
void forwardSequence48({Integer?*} stream) { observeSequence48(stream); }
{Integer?*} relaySequence48({Integer?*} stream) => stream;
class SequenceHolder48(shared {Integer?*} stream) {}
{Integer?*}() captureSequence48({Integer?*} stream) => () => stream;

void consumeSequence48({Integer?*} stream) {
    print(stream.empty);
    print(stream.size);
    showSequenceItem(stream.first);
    showSequenceItem(stream.last);
    showSequenceItem(stream.getFromFirst(-1));
    showSequenceItem(stream.getFromFirst(1));
    showSequenceItem(stream.getFromFirst(9223372036854775807));
    stream.each(showSequenceItem);
    print(stream.count(chooseSequenceItem));
    print(stream.any(chooseSequenceItem));
    print(stream.every(chooseSequenceItem));
    showSequenceItem(stream.find(reverseMatch48));
    value findLast = stream.findLast;
    showSequenceItem(findLast(reverseMatch48));
    print(stream.longerThan(4));
    print(stream.longerThan(5));
    print(stream.shorterThan(5));
    print(stream.shorterThan(6));
    print(stream.fold<Integer>(0, (Integer count, Integer? item) => count+1));
    for (item in stream.filter((Integer? item) => true)) { showSequenceItem(item); }
    for (item in stream.map<Integer?>((Integer? item) => item)) { showSequenceItem(item); }
    for (item in stream.coalesced) { print(item); }
    for (item in stream.defaultNullElements(99)) { showSequenceItem(item); }
}

void sequenceMaterialization() {
    print("sequences");
    {Integer?+} listed = {7, 8, null};
    {Integer?*} input = {null, 3, null, 4, null};
    value snapshot = NativeArray(input).sequence;
    Integer?[] saved = snapshot();
    Integer?[] blank = [];
    if (nonempty saved) {
        value sequence = saved.sequence;
        [Integer?+] refined = sequence();
        print(refined.empty);
        showSequenceItem(refined.first);
    }
    forwardSequence48(listed);
    forwardSequence48(saved);
    forwardSequence48(relaySequence48(saved));
    forwardSequence48(SequenceHolder48(saved).stream);
    value captured = captureSequence48(saved);
    forwardSequence48(captured());
    consumeSequence48(saved);
    consumeSequence48(blank);
    showSequenceItem(blank.reduce<Integer?>((Integer? partial, Integer? item) {
        print("unexpected empty accumulator");
        return null;
    }));
    print(blank.longerThan(-1));
    print(blank.shorterThan(0));

    Integer[] numbers = NativeArray<Integer>({1, 2}).sequence();
    showSequenceItem(numbers.reduce<Integer?>((Integer? partial, Integer item) => null));
    value reduce = numbers.reduce<Integer?>;
    showSequenceItem(reduce((Integer? partial, Integer item) => null));
    String?[] singletonNull = NativeArray<String?>(NonemptyTexts()).sequence();
    print(singletonNull.reduce<String>((String? partial, String? item) => "unexpected") else "sequence null seed");
    Iterator<Integer> cursor = viewedCursorEmpty48(literalEmpty48());
    if (is Finished end = cursor.next()) {
        if (is Finished repeated = cursor.next()) { print(end === finished && repeated === end); }
    }
    for (item in blank) { print("unexpected item"); } else { print("sequence loop else"); }
}

[Integer+] freezeNonempty49({Integer+} source) => source.sequence();
Integer[] freezeMaybe49({Integer*} source) => source.sequence();
Integer[] inheritedEmpty49() => freezeMaybe49(Numbers(0));
[Integer+] passFrozen49([Integer+] source) => source;
Integer firstFromFrozen49({Integer+} source) => source.first;
Integer[] forwardFreeze49({Integer*} source) => freezeMaybe49(source);
void replayFrozen49({Integer*} source) { for (item in source) { print(item); } }

class FreezingCursor49() satisfies Iterator<Integer> {
    variable Integer index = 0;
    shared actual Integer|Finished next() {
        print("snapshot pull");
        index++;
        if (index == 1) { return 3; }
        if (index == 2) { return 4; }
        return finished;
    }
}
class FreezingSource49() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("snapshot iterator");
        return FreezingCursor49();
    }
}
class RefinedFreeze49() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("unexpected refined iterator");
        return FreezingCursor49();
    }
    shared actual [Integer+] sequence() {
        print("virtual snapshot");
        return {55,56}.sequence();
    }
}
class SequenceLookalike49() {
    shared Integer sequence() => 49;
}
{Integer*} markedFreezeReceiver49() {
    print("snapshot receiver");
    return RefinedFreeze49();
}
class FrozenHolder49(shared {Integer*} source) {}
{Integer*}() retainFrozen49({Integer*} source) => () => source;

void inheritedSequenceMaterialization() {
    print("inherited snapshot");
    [Integer+] saved = passFrozen49(freezeNonempty49(FreezingSource49()));
    print("first replay");
    replayFrozen49(saved);
    print("second replay");
    replayFrozen49(saved);
    print(firstFromFrozen49(saved));
    print(inheritedEmpty49().size);
    print(freezeMaybe49(Numbers(2)).size);

    print(forwardFreeze49({8,9}).size);
    print(forwardFreeze49(saved).size);
    print(forwardFreeze49(FrozenHolder49(saved).source).size);
    value held = retainFrozen49(saved);
    print(forwardFreeze49(held()).size);
    print(forwardFreeze49([]).empty);

    String?[] singleton = NonemptyTexts().sequence();
    print(singleton.empty);
    print(singleton.size);
    print(singleton.first else "null element");
    print({"text",null}.sequence().last else "inferred null element");

    value retained = markedFreezeReceiver49().sequence;
    print("bound snapshot");
    replayFrozen49(retained());
    replayFrozen49(forwardFreeze49(RefinedFreeze49()));
    print(SequenceLookalike49().sequence());
}

Integer firstIndex50([Integer+] source) => source[0];
Integer? atIndex50(Integer?[] source, Integer index) => source[index];
Integer? atUnion50([Integer?+]|[] source, Integer index) => source.get(index);
[Integer?+] markedSequence50([Integer?+] source) {
    print("index receiver");
    return source;
}
[] markedEmpty50() {
    print("empty index receiver");
    return [];
}
Integer markedKey50(Integer index) {
    print("index key");
    return index;
}
Integer missingIndex50() {
    print("index fallback");
    return -1;
}
void indexedSequences50() {
    print("indexed snapshots");
    print(firstIndex50({4,7}.sequence()));
    [Integer?+] saved = {4, null, 7}.sequence();
    showSequenceItem(atIndex50(saved, 2));
    showSequenceItem(atIndex50(saved, 1));
    showSequenceItem(saved.get(2));
    showSequenceItem(saved.get(1));
    showSequenceItem(saved[-1]);
    showSequenceItem(saved[-9223372036854775808]);
    showSequenceItem(saved[9223372036854775807]);
    showSequenceItem(saved[4294967296]);
    showSequenceItem(saved[#1_0000_0000]);
    showSequenceItem(saved[#FFFF_FFFF_FFFF_FFFF]);
    showSequenceItem(saved[$10]);
    value wide = 4294967296;
    showSequenceItem(atIndex50(saved, wide));
    showSequenceItem(saved.get(wide));
    showSequenceItem(markedSequence50(saved)[markedKey50(0)]);
    showSequenceItem(markedSequence50(saved).get(markedKey50(2)));
    showSequenceItem(markedEmpty50()[markedKey50(0)]);
    showSequenceItem(markedEmpty50()[-1]);
    showSequenceItem(atUnion50(saved, 2));
    showSequenceItem(atUnion50([], 0));
    showSequenceItem(markedEmpty50().get(markedKey50(0)));
    value lookup = markedSequence50(saved).get;
    print("bound lookup");
    showSequenceItem(lookup(markedKey50(2)));
    showSequenceItem(lookup(markedKey50(wide)));
    value emptyLookup = markedEmpty50().get;
    showSequenceItem(emptyLookup(markedKey50(0)));
    print(atIndex50(saved, 0) else missingIndex50());
    print(atIndex50(saved, 1) else missingIndex50());
    print(atIndex50(saved, wide) else missingIndex50());
    value original = Item(50);
    Item[] items = {original}.sequence();
    if (exists found = items[0]) { print(found === original); }
    value findItem = items.get;
    if (exists found = findItem(0)) { print(found === original); }
}

Boolean keepSelection51(Integer item) { print(item); return item > 3; }
Boolean(Integer) markedPredicate51() { print("selection argument"); return keepSelection51; }
{Integer+} markedSelection51() {
    print("selection receiver");
    return FreezingSource49();
}
Integer[] noSelection51() => {1,2}.select((Integer item) => false);
[] emptySelection51() => empty.select((Integer item) => true);
Integer[] selectView51({Integer*} source) => source.select((Integer item) => true);
[] retainedEmptySelection51() {
    value retained = markedEmpty50().select;
    return retained(markedPredicate51());
}
class SelectedStream51() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() {
        print("unexpected returned stream iterator");
        return FreezingCursor49();
    }
    shared actual [Integer+]|[] sequence() {
        print("actual sequence after filter");
        return [];
    }
}
class FilterRefinement51() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("unexpected filter receiver iterator");
        return FreezingCursor49();
    }
    shared actual {Integer*} filter(Boolean selecting(Integer item)) {
        print("actual filter from select");
        return SelectedStream51();
    }
}
class SelectRefinement51() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("unexpected select receiver iterator");
        return FreezingCursor49();
    }
    shared actual Integer[] select(Boolean selecting(Integer item)) {
        print("actual select");
        print(selecting(51));
        return [];
    }
}
class SelectLookalike51() {
    shared Integer select(Integer item) => item;
}
Integer[] selectNonemptyView51({Integer+} source) => source.select(keepSelection51);
void eagerSelection51() {
    print("eager selection");
    value retained = markedSelection51().select;
    print("bound selection");
    Integer[] saved = retained(markedPredicate51());
    print("saved selection");
    for (item in saved) { print(item); }
    for (item in saved) { print(item); }
    print(saved[0] else -1);
    print(retained(markedPredicate51()).size);

    {String?+} nullable = NonemptyTexts();
    value selectNullable = nullable.select;
    String?[] selectedNull = selectNullable((String? item) => true);
    print(selectedNull.size);
    print(selectedNull.first else "selected null");
    print(selectedNull[0] else "indexed null");
    Item item = Item(51);
    Item[] result = {for (n in Numbers(2)) item}.select((Item candidate) => true);
    if (exists first = result[0]) { print(first === item); }
    Item[] reselected = result.select((Item candidate) => true);
    if (exists first = reselected[0]) { print(first === item); }

    print(noSelection51().empty);
    print(markedEmpty50().select(markedPredicate51()).empty);
    print(retainedEmptySelection51().empty);
    print(empty.select((Nothing item) {
        print("unexpected direct Empty predicate");
        return true;
    }).empty);
    value exactEmpty = empty.select;
    print(exactEmpty((Nothing item) {
        print("unexpected retained Empty predicate");
        return true;
    }).empty);
    print(selectView51([]).empty);
    print(selectNonemptyView51(FilterRefinement51()).empty);
    print(selectView51(SelectRefinement51()).empty);
    {Integer+} refined = SelectRefinement51();
    value refinedRetained = refined.select;
    print(refinedRetained(markedPredicate51()).empty);
    print(SelectLookalike51().select(51));
}

[Item?+] sliceItems52(Item first, Item last) => {first, null, last}.sequence();
Item?[] itemSuffix52(Item?[] xs, Integer from) => xs[from...];
Item?[] itemPrefix52([Item?+] xs, Integer to) => xs.spanTo(to);
[] emptySuffix52([] xs, Integer from) => xs.spanFrom(from);
[] emptyPrefix52([] xs, Integer to) => xs[...to];
Integer?[] unionSuffix52([Integer?+]|[] xs, Integer from) => xs[from...];
Integer?[] unionPrefix52([Integer?+]|[] xs, Integer to) => xs[...to];
Integer?[] markedWideSlice52(Integer?[] xs) {
    print("wide slice receiver");
    return xs;
}

void oneEndedSlices52() {
    print("one-ended slices");
    Integer[] selected = {4,7,9}.select((Integer n) => n > 0);
    for (n in selected[#1...]) { print(n); }
    for (n in selected[...$1]) { print(n); }
    print(selected[-9223372036854775808...].size);
    print(selected[...9223372036854775807].size);
    print(selected[4294967296...].empty);
    print(selected.spanFrom(#1_0000_0000).empty);
    print(selected[...-9223372036854775808].empty);
    print(selected.spanTo(#FFFF_FFFF_FFFF_FFFF).empty);

    [Integer?+] saved = {4, null, 7}.sequence();
    print(markedSequence50(saved)[markedKey50(1)...].size);
    print(markedSequence50(saved).spanTo(markedKey50(0)).size);
    value suffix = markedWideSlice52(saved).spanFrom;
    print("bound suffix");
    for (n in suffix(markedKey50(1))) { showSequenceItem(n); }
    print(suffix(markedKey50(-1)).size);
    value prefix = markedWideSlice52(saved).spanTo;
    print("bound prefix");
    for (n in prefix(markedKey50(1))) { showSequenceItem(n); }
    print(prefix(markedKey50(0))[0] else -1);
    print(unionSuffix52(saved, 2)[0] else -1);
    print(unionSuffix52([], 2).empty);
    print(unionPrefix52(saved, 1).size);
    print(unionPrefix52([], 1).empty);
    print(emptySuffix52(markedEmpty50(), markedKey50(0)).empty);
    print(emptyPrefix52(markedEmpty50(), markedKey50(0)).empty);
    value emptyPrefix = markedEmpty50().spanTo;
    print("bound empty prefix");
    print(emptyPrefix(markedKey50(0)).empty);

    Item head = Item(1);
    Item tail = Item(2);
    value items = sliceItems52(head, tail);
    value firstTwo = itemPrefix52(items, 1);
    value lastTwo = itemSuffix52(items, 1);
    if (exists item = firstTwo[0]) { print(item === head); }
    if (exists item = firstTwo[1]) { print(item === head); } else { print("prefix null"); }
    if (exists item = lastTwo[1]) { print(item === tail); }
    if (exists item = lastTwo[0]) { print(item === tail); } else { print("suffix null"); }
}

void replayUnionSlices52([Integer?+]|[] xs) {
    for (n in xs.spanTo(1)) { showSequenceItem(n); }
    value directSuffix = xs.spanFrom(1);
    for (n in directSuffix) { showSequenceItem(n); }
    print(directSuffix[0] else -1);
    value retainedSuffix = xs.spanFrom;
    value retainedPrefix = xs.spanTo;
    value tail = retainedSuffix(1);
    value head = retainedPrefix(1);
    for (n in head) { showSequenceItem(n); }
    for (n in tail) { showSequenceItem(n); }
    print(head[0] else -1);
    print(tail[1] else -1);
    print(retainedSuffix(4294967296).empty);
    print(retainedPrefix(9223372036854775807).size);
    print(head.spanTo(0)[0] else -1);
    value replay = () => (retainedPrefix(0)[0] else -1) + (head[0] else -1);
    print(replay());
}

void unionSliceMethods52() {
    print("union slice methods");
    replayUnionSlices52({4, null, 7}.sequence());
    replayUnionSlices52([]);
}

Item?[] spanItems53([Item?+] items, Integer from, Integer to) => items[from..to];
[] spanEmpty53([] xs, Integer from, Integer to) => xs.span(from, to);
[] spanEmptyBrackets53([] xs, Integer from, Integer to) => xs[from..to];

[Integer?+] markedSpan53([Integer?+] xs) {
    print("span receiver");
    return xs;
}

Integer markedEndpoint53(String marker, Integer index) {
    print(marker);
    return index;
}

void showSpan53(Integer?[] xs) {
    print(xs.size);
    for (n in xs) { showSequenceItem(n); }
}

void unionSpans53([Integer?+]|[] xs) {
    for (n in xs[1..2]) { showSequenceItem(n); }
    for (n in xs.span(2,1)) { showSequenceItem(n); }
    value retained = xs.span;
    value result = retained(1,2);
    value get = () => result[1] else -1;
    print(get());
    print(result.span(1,0).size);
}

void inclusiveSpans53() {
    print("inclusive spans");
    [Integer?+] saved = {4, null, 7}.sequence();
    Integer?[] wide = saved;
    showSpan53(wide[0..1]);
    showSpan53(wide[$10..#1]);
    showSpan53(wide.span(-8, 1));
    showSpan53(wide.span(20, 1));
    showSpan53(wide[1..1]);
    print(wide[4294967296..4294967297].empty);
    print(wide.span(4294967297, 4294967296).empty);
    print(wide[-10..-2].empty);
    print(wide[-2..-10].empty);
    showSpan53(wide[-9223372036854775808 .. 9223372036854775807]);
    showSpan53(wide[9223372036854775807 .. -9223372036854775808]);

    showSpan53(markedSpan53(saved)[markedEndpoint53("bracket from",2)..markedEndpoint53("bracket to",0)]);
    showSpan53(markedSpan53(saved).span(markedEndpoint53("direct from",0), markedEndpoint53("direct to",2)));
    value retained = markedSpan53(saved).span;
    print("bound span");
    showSpan53(retained(markedEndpoint53("retained from",1), markedEndpoint53("retained to",0)));
    showSpan53(retained(markedEndpoint53("second from",1), markedEndpoint53("second to",2)));
    value emptySpan = markedEmpty50().span;
    print("bound empty span");
    print(emptySpan(markedEndpoint53("empty from",514), markedEndpoint53("empty to",-514)).empty);
    unionSpans53(saved);
    unionSpans53([]);
}

Item?[] measureItems54([Item?+] items, Integer from, Integer length) => items[from:length];
[] measureEmpty54([] xs, Integer from, Integer length) => xs.measure(from, length);

void unionMeasures54([Integer?+]|[] xs) {
    showSpan53(xs[-1:3]);
    value direct = xs.measure(1,2);
    for (n in direct) { showSequenceItem(n); }
    value retained = xs.measure;
    value window = retained(1,2);
    for (n in window) { showSequenceItem(n); }
    print(window.measure(1,1)[0] else -1);
    value takeAgain = window.measure;
    print(takeAgain(0,1).size);
    value replay = () => window[1:1][0] else -1;
    print(replay());
}

void measuredSlices54() {
    print("measured slices");
    [Integer?+] saved = {4, null, 9}.sequence();
    Integer?[] wide = saved;
    showSpan53(wide[-1:3]);
    showSpan53(wide.measure(1,8));
    showSpan53(wide[-4294967296:4294967298]);
    showSpan53(wide.measure(0,9223372036854775807));
    print(wide.measure(1,9223372036854775807).empty);
    print(wide[-9223372036854775808:9223372036854775807].empty);
    print(wide[4294967296:1].empty);
    print(wide[-3:3].empty);
    print(wide[3:1].empty);
    print(wide.measure(1,0).empty);
    print(wide.measure(0,-9223372036854775808).empty);
    value singleton = {9}.sequence().measure(-1,2);
    print(singleton.size);
    print(singleton[0] else -1);
    print({9}.sequence()[0:0].empty);

    showSpan53(markedSpan53(saved)[markedEndpoint53("bracket start",-1):markedEndpoint53("bracket length",2)]);
    showSpan53(markedSpan53(saved).measure(markedEndpoint53("direct start",2), markedEndpoint53("direct length",2)));
    value retained = markedSpan53(saved).measure;
    print("bound measure");
    showSpan53(retained(markedEndpoint53("retained start",1), markedEndpoint53("retained length",1)));
    showSpan53(retained(markedEndpoint53("second start",1), markedEndpoint53("second length",2)));
    value emptyMeasure = markedEmpty50().measure;
    print("bound empty measure");
    print(emptyMeasure(markedEndpoint53("empty start",-1), markedEndpoint53("empty length",3)).empty);
    unionMeasures54(saved);
    unionMeasures54([]);
}

[Integer?+] markedPositionReceiver55([Integer?+] xs) {
    print("position receiver");
    return xs;
}

class OtherPositions55() {
    shared Boolean defines(Integer index) => index == 17;
    shared Integer getFromLast(Integer index) => index + 40;
}

void positionsInListView55([Integer?+]|[] xs) {
    value window = xs.measure(0,3);
    print(window.defines(1));
    print(window.getFromLast(0) else -1);
    value defined = window.defines;
    value back = window.getFromLast;
    print(defined(0));
    print(back(2) else -1);
}

void sequencePositions55() {
    print("sequence positions");
    [Integer?+] saved = {4,null,9}.sequence();
    Integer?[] window = saved[0:3];
    value defined = window.defines;
    value back = window.getFromLast;
    print(defined(1));
    print(back(1) else -1);
    print(defined(3));
    print(back(3) else -1);
    print(back(0) else -1);
    print(window.defines(0));
    print(window.defines(2));
    print(window.defines(-1));
    print(window.defines(4294967296));
    print(window.defines(-9223372036854775808));
    print(window.defines(9223372036854775807));
    print(window.getFromLast(2) else -1);
    print(window.getFromLast(-1) else -1);
    print(window.getFromLast(4294967296) else -1);
    print(window.getFromLast(-9223372036854775808) else -1);
    print(window.getFromLast(9223372036854775807) else -1);
    print(window.getFromFirst(0) else -1);
    print(window[2] else -1);
    value singleton = {5}.sequence();
    print(singleton.defines(0));
    print(singleton.getFromLast(0) else -1);
    print(singleton.getFromLast(1) else -1);

    value first = Item(1);
    value last = Item(2);
    value items = sliceItems52(first, last);
    if (exists found = items.getFromLast(0)) { print(found === last); }
    if (exists found = items.getFromLast(2)) { print(found === first); }

    print(markedPositionReceiver55(saved).defines(markedEndpoint53("direct defines key",1)));
    print(markedPositionReceiver55(saved).getFromLast(markedEndpoint53("direct reverse key",0)) else -1);
    value retainedDefines = markedPositionReceiver55(saved).defines;
    print("bound defines");
    print(retainedDefines(markedEndpoint53("retained defines key",1)));
    print(retainedDefines(markedEndpoint53("second defines key",3)));
    value retained = markedPositionReceiver55(saved).getFromLast;
    print("bound reverse");
    print(retained(markedEndpoint53("retained reverse key",1)) else -1);
    print(retained(markedEndpoint53("second reverse key",2)) else -1);
    print(markedEmpty50().defines(markedEndpoint53("empty defines key",0)));
    showSequenceItem(markedEmpty50().getFromLast(markedEndpoint53("empty reverse key",0)));
    value emptyBack = markedEmpty50().getFromLast;
    print("bound empty reverse");
    showSequenceItem(emptyBack(markedEndpoint53("retained empty key",0)));
    positionsInListView55(saved);
    positionsInListView55([]);
    value other = OtherPositions55();
    print(other.defines(17));
    value otherBack = other.getFromLast;
    print(otherBack(2));

    print("chained Integer comparisons");
    print(0 < 0 < 1);
    print(0 <= 0 < 1);
    print(0 < 1 < 1);
    print(0 < 1 <= 1);
    print(1 <= 1 <= 1);
    print(-9223372036854775808 <= -9223372036854775808 < 9223372036854775807);
    print(markedEndpoint53("lower",0) < markedEndpoint53("middle",1) <= markedEndpoint53("upper",1));
    print(markedEndpoint53("lower skipped",2) <= markedEndpoint53("middle skipped",1)
          < (let (Integer end=markedEndpoint53("unreached upper",3)) end));
    print(markedEndpoint53("lower reaches region",0) <= markedEndpoint53("middle reaches region",1)
          < (let (Integer end=markedEndpoint53("upper region",1)) end));
}

String? project56(Integer n) {
    print(n);
    if (n == 4) { return null; }
    return n.string;
}
String label56(Integer? n) {
    if (exists n) { return n.string; }
    return "input null";
}
NativeArray<Integer> collectArray56() => NativeArray({4,7});
NativeArray<Integer?> collectNullableArray56() {
    {Integer?*} numbers = {null,7};
    return NativeArray(numbers);
}
NativeArray<Integer> collectReceiver56(Integer n) {
    print("collect receiver");
    if (n==0) { return NativeArray(Numbers(0)); }
    return collectArray56();
}
String?(Integer) collectFactory56() {
    print("collect factory");
    return project56;
}
Item?[] collectReferences56(Item first, Item second)
    => NativeArray({first,second}).collect<Item?>((Item item) => item);
Item?[] collectReferencesWithNull56(Item first, Item second) {
    {Item?*} refs = {first,null,second};
    return NativeArray(refs).collect<Item?>((Item? item) => item);
}
String[] collectRequired56(NativeArray<Integer?> input) => input.collect(label56);
String[] collectAssert56(NativeArray<Integer> input, String(Integer) callback) => input.collect(callback);
String?[] emptyCollect56() {
    return NativeArray(Numbers(0)).collect<String?>(project56);
}

void arrayProjection56() {
    print("array collect");
    value result = collectReceiver56(2).collect<String?>(collectFactory56());
    print("saved");
    print(result.first else "null");
    print(result.getFromLast(0) else "missing");
    print(result.defines(0));
    print(result.defines(2));
    for (item in result) { print(item else "null"); }
    for (item in result) { print(item else "null"); }
    print(collectReceiver56(0).collect<String?>(collectFactory56()).empty);
    value bound = collectReceiver56(2).collect<String?>;
    print("bound collect");
    value allNull = bound((Integer n) => null);
    print(allNull.first else "first null");
    if (nonempty allNull) { print(allNull.last else "last null"); }
    print(allNull.size);
    print((bound)(collectFactory56()).size);
    for (label in collectRequired56(collectNullableArray56())) { print(label); }
    value first = Item(1);
    value second = Item(2);
    value refs = collectReferencesWithNull56(first, second);
    if (exists found = refs.first) { print(found === first); }
    print(refs.defines(1));
    if (exists found = refs.getFromLast(0)) { print(found === second); }
}

Integer[] collectInput57() => {4,7}.sequence();
Integer[] collectSequenceReceiver57(Boolean present) {
    print("sequence collect receiver");
    if (present) { return collectInput57(); }
    return [];
}
[] collectEmptyReceiver57() {
    print("empty collect receiver");
    return [];
}
[] collectEmptyDirect57([] xs) => xs.collect<String?>((Nothing item)=>null);
[] collectEmptyRetained57([] xs) {
    value saved = xs.collect<String?>;
    return saved((Integer item)=>null);
}
String?[] collectMaybe57(Integer[] xs) => xs.collect<String?>((Integer n)=>n.string);
void collectListWindow57([Integer+]|[] xs) {
    value slice = xs[1:2];
    value retain = slice.collect<String?>;
    for (item in retain(project56)) { print(item else "null"); }
    print(slice.collect((Integer n)=>n+1).size);
}
class OwnCollect57() {
    shared String collect(String text) => text + " member";
}
void sequenceProjection57() {
    print("sequence collect window");
    [Integer+] source = {0,4,7}.sequence();
    value window = source[1:2];
    value saved = window.collect<String?>;
    value result = (saved)(project56);
    print("saved");
    print(result.defines(0));
    print(result[0] else "null");
    for (item in result) { print(item else "null"); }
    for (item in result) { print(item else "null"); }

    print(collectSequenceReceiver57(true).collect<String?>(collectFactory56()).size);
    print(collectSequenceReceiver57(false).collect<String?>(collectFactory56()).empty);
    value bound = collectSequenceReceiver57(true).collect<String?>;
    print("bound sequence collect");
    print(bound(collectFactory56()).size);
    print(bound((Integer item)=>"again").size);
    value none = collectSequenceReceiver57(false).collect<String?>;
    print(none(collectFactory56()).empty);

    [String?+] allNull = (source.collect<String?>)((Integer item)=>null);
    print(allNull.first else "first null");
    print(allNull.last else "last null");
    print(allNull.size);
    print(collectEmptyReceiver57().collect<String?>(collectFactory56()).empty);
    value boundEmpty = collectEmptyReceiver57().collect<String?>;
    print("bound empty collect");
    value reuse = () => (boundEmpty)(collectFactory56()).empty;
    print(reuse());
    print(collectEmptyDirect57([]).empty);
    print(collectEmptyRetained57([]).empty);
    value boolCollect = empty.collect<Boolean>;
    print(boolCollect((Integer n)=>n>0).empty);
    value oldSelect = empty.select;
    print(oldSelect((Integer n)=>n>0).empty);
    collectListWindow57(source);
    collectListWindow57([]);
    value owned = OwnCollect57().collect;
    print(owned("source"));
}

class NonemptyPair58() satisfies {Integer+} {
    shared actual Iterator<Integer> iterator() {
        print("map iterator");
        return NumberCursor(2);
    }
}

String? project58(Integer n) {
    print(n);
    if (n == 1) { return null; }
    return n.string;
}

void nonemptyProjection58() {
    print("nonempty map");
    {Integer+} listed = {1,2};
    value mapped = listed.map(project58);
    print("listed mapped");
    [String?+] direct = mapped.sequence();
    print(direct.first else "null first");
    print(direct.last else "missing");
    for (item in mapped) { print(item else "null"); }

    value map = NonemptyPair58().map<String?>;
    print("bound map");
    value retained = (map)(project58);
    print("source mapped");
    for (item in retained) { print(item else "null"); }
    [String?+] saved = retained.sequence();
    print(saved.first else "null first");
    print(saved.last else "missing");

    {Integer*} emptySource = Numbers(0);
    String?[] none = emptySource.map(project58).sequence();
    print(none.empty);
}

{Integer+} exactCollectSource59() {
    print("exact collect receiver");
    return NonemptyPair58();
}

{Integer*} maybeCollectSource59(Boolean present) {
    print("maybe collect receiver");
    if (present) { return Numbers(2); }
    return Numbers(0);
}

String?(Integer) collectFactory59() {
    print("stream collect factory");
    return project58;
}

void widenedCollect59({Integer*} input) {
    String?[] direct = input.collect(collectFactory59());
    print(direct.size);
    value project = input.collect<String?>;
    String?[] retained = (project)(collectFactory59());
    print(retained.size);
}

void streamProjection59() {
    print("stream collect");
    [String?+] direct = exactCollectSource59().collect(collectFactory59());
    print("exact saved");
    for (item in direct) { print(item else "null"); }
    for (item in direct) { print(item else "null"); }
    value project = exactCollectSource59().collect<String?>;
    print("bound stream collect");
    [String?+] retained = (project)(collectFactory59());
    print(retained.first else "null first");

    String?[] maybe = maybeCollectSource59(true).collect(project58);
    print(maybe.size);
    value none = maybeCollectSource59(false).collect<String?>;
    print((none)(collectFactory59()).empty);

    print("widened ArraySequence");
    widenedCollect59({1,2}.sequence());
    print("widened Empty");
    widenedCollect59([]);

    Item first = Item(1);
    Item last = Item(2);
    {Item?+} items = {first,null,last};
    [Item?+] identity = items.collect((Item? item) => item);
    if (exists item = identity.first) { print(item === first); }
    if (exists item = identity[1]) { print("wrong item"); } else { print("reference null"); }
    if (exists item = identity.last) { print(item === last); }

    [String?+] overridden = NonemptyTextMap().collect<String?>((String? item) => item);
    print(overridden.first else "virtual null");
}

Integer? maybeLastIndex60(Integer?[] xs) => xs.lastIndex;
Null emptyLastIndex60([] xs) => xs.lastIndex;
void showEmptyIndex60(Null index) { print("empty index"); }
Item?[] initialItems60(Item?[] xs, Integer length) => xs.initial(length);
Item?[] terminalItems60(Item?[] xs, Integer length) => xs.terminal(length);
[] initialEmpty60([] xs, Integer length) => xs.initial(length);
[] terminalEmpty60([] xs, Integer length) => xs.terminal(length);

[Integer?+] markedWindowReceiver60([Integer?+] xs) {
    print("window receiver");
    return xs;
}

void listWindows60([Integer?+]|[] xs) {
    value slice = xs.measure(0,3);
    print(slice.lastIndex else -1);
    print(slice.terminal(1).size);
    value initial = slice.initial;
    value terminal = slice.terminal;
    print((initial)(2).size);
    print(terminal(2).size);
}

void sequenceBoundaries60() {
    print("sequence boundaries");
    [Integer?+] xs = {null,4,7}.sequence();
    Integer index = markedWindowReceiver60(xs).lastIndex;
    print(index);
    print(maybeLastIndex60(xs) else -1);
    print(maybeLastIndex60([]) else -1);
    showEmptyIndex60(emptyLastIndex60([]));
    print({7}.sequence().lastIndex);
    listWindows60(xs);
    listWindows60([]);

    showSpan53(markedWindowReceiver60(xs).initial(markedEndpoint53("initial length",2)));
    value terminal = markedWindowReceiver60(xs).terminal;
    print("bound terminal");
    showSpan53((terminal)(markedEndpoint53("terminal length",2)));
    for (length in {0,-1,3,8,-9223372036854775808,9223372036854775807}) {
        print(xs.initial(length).size);
        print(xs.terminal(length).size);
    }
    value initialEmpty = markedEmpty50().initial;
    print("bound empty initial");
    print(initialEmpty(markedEndpoint53("empty length",2)).empty);
    print(markedEmpty50().terminal(markedEndpoint53("direct empty length",2)).empty);
}

Boolean traceFour61(Integer item) {
    print(item);
    return item == 4;
}

class SecondMatch61() {
    variable Integer seen = 0;
    shared Boolean matching(Integer item) {
        print(item);
        seen++;
        return seen == 2;
    }
}

class OwnIndexSearch61() {
    shared Integer firstIndexWhere(String text) => 71;
    shared Integer lastIndexWhere(String text) => 72;
}

Boolean(Integer) emptyPredicateFactory61() {
    print("empty predicate factory");
    return (Integer n) { print("unexpected predicate"); return true; };
}

String emptyIndexMarker61(Null index) => "empty index";
Null(Boolean(Nothing)) retainLastIndex61([] xs) => xs.lastIndexWhere;

void listMatchingIndices61([Integer?+]|[] xs) {
    value view = xs.measure(0,5);
    print(view.firstIndexWhere(traceFour61) else -1);
    value last = view.lastIndexWhere;
    print(last(traceFour61) else -1);
}

void matchingIndices61() {
    print("matching indices");
    [Integer?+] xs = {null,4,7,4,null}.sequence();
    print(xs.firstIndexWhere(traceFour61) else -1);
    print(xs.lastIndexWhere(traceFour61) else -1);
    Integer?[] wide = xs;
    value first = wide.firstIndexWhere;
    value last = wide.lastIndexWhere;
    print((first)(traceFour61) else -1);
    print(last((Integer n) => n == 8) else -1);
    listMatchingIndices61(xs);
    listMatchingIndices61([]);

    [Integer?+] progress = {null,4,null,7,9,null}.sequence();
    print(progress.firstIndexWhere(SecondMatch61().matching) else -1);
    value reverse = progress.lastIndexWhere;
    print(reverse(SecondMatch61().matching) else -1);
    print(progress.firstIndexWhere((Integer n) => false) else -1);

    showEmptyIndex60(markedEmpty50().firstIndexWhere(emptyPredicateFactory61()));
    showEmptyIndex60(empty.lastIndexWhere((Nothing item) => false));
    Null(Boolean(Nothing)) emptyLast = markedEmpty50().lastIndexWhere;
    print("bound empty predicate");
    value useEmpty = () => emptyIndexMarker61((emptyLast)(emptyPredicateFactory61()));
    print(useEmpty());
    value transported = retainLastIndex61(markedEmpty50());
    print("returned empty predicate");
    showEmptyIndex60((transported)(emptyPredicateFactory61()));
    value own = OwnIndexSearch61();
    print(own.firstIndexWhere("direct"));
    value ownLast = own.lastIndexWhere;
    print(ownLast("retained"));
}

Boolean(Integer) indexFactory62() {
    print("index factory");
    return traceFour61;
}

[] emptyIndexes62([] xs) => xs.indexesWhere((Nothing item) => false);
[](Boolean(Nothing)) retainEmptyIndexes62([] xs) => xs.indexesWhere;

void lazyMatchingIndices62() {
    print("lazy matching indexes");
    [Integer?+] xs = {null,4,7,4,null}.sequence();
    {Integer*} indexes = markedWindowReceiver60(xs).indexesWhere(indexFactory62());
    print("indexes created");
    value cursor = indexes.iterator();
    print("indexes opened");
    if (!is Finished first=cursor.next()) { print(first); }
    print("prefix done");
    Integer[] saved = indexes.sequence();
    print("indexes saved");
    for (index in saved) { print(index); }
    for (index in saved) { print(index); }
    print("indexes replay");
    for (index in indexes) { print(index); }

    value retained = markedWindowReceiver60(xs).indexesWhere;
    print("bound indexes");
    value second = (retained)(indexFactory62());
    print("retained created");
    for (index in second) { print(index); }

    Integer?[] widened = [];
    print(widened.indexesWhere(emptyPredicateFactory61()).empty);
    print(markedEmpty50().indexesWhere(emptyPredicateFactory61()).empty);
    print(emptyIndexes62([]).empty);
    value emptyIndexes = retainEmptyIndexes62(markedEmpty50());
    print("returned empty indexes");
    [] exact = (emptyIndexes)(emptyPredicateFactory61());
    print(exact.empty);
}

Boolean traceZero63(Integer item) {
    print(item);
    return item == 0;
}

Boolean(Integer) trimFactory63() {
    print("trim factory");
    return traceZero63;
}

Integer?[] allLeading63() => {null,0,null}.sequence().trimLeading(traceZero63);
[] emptyTrailing63([] xs) => xs.trimTrailing((Nothing item) => true);
[](Boolean(Nothing)) retainedEmptyTrim63([] xs) => xs.trimLeading;

void carriedTrim63([Integer?+]|[] values) {
    value carried = values.measure(0,7);
    value trim = carried.trimLeading;
    value result = (trim)(traceZero63);
    print(result.size);
}

class OwnTrim63() {
    shared String trimLeading(String text) => text + " trim";
}

void oneSidedTrims63() {
    print("one-sided trims");
    [Integer?+] xs = {null,0,4,null,7,0,null}.sequence();
    value leading = markedWindowReceiver60(xs).trimLeading(trimFactory63());
    print("leading saved");
    showSpan53(leading);
    showSpan53(leading);
    value trailing = xs.trimTrailing(traceZero63);
    print("trailing saved");
    showSpan53(trailing);
    showSpan53(trailing);

    value retained = markedWindowReceiver60(xs).trimTrailing;
    print("bound trim");
    print((retained)(trimFactory63()).size);
    print(allLeading63().empty);
    print({null,0,null}.sequence().trimTrailing(traceZero63).empty);
    print({4}.sequence().trimLeading(traceZero63).size);
    print({0}.sequence().trimTrailing(traceZero63).empty);
    carriedTrim63(xs);
    carriedTrim63([]);

    Integer?[] widened = [];
    print(widened.trimLeading(emptyPredicateFactory61()).empty);
    print(emptyTrailing63(markedEmpty50()).empty);
    value emptyTrim = retainedEmptyTrim63(markedEmpty50());
    print("bound empty trim");
    print((emptyTrim)(emptyPredicateFactory61()).empty);
    print(OwnTrim63().trimLeading("source"));
}

Boolean traceAll64(Integer item) {
    print(item);
    return true;
}

class FirstOnlyTrim64() {
    variable Boolean first = true;
    shared Boolean strip(Integer item) {
        print(item);
        if (first) {
            first = false;
            return false;
        }
        return true;
    }
}

class CrossingTrim64() {
    variable Integer calls = 0;
    shared Boolean strip(Integer item) {
        print(item);
        calls++;
        return calls != 3 && calls != 6;
    }
}

Integer?[] exhaustFirstTrim64() => {null,4,7,null}.sequence().trim(traceAll64);
Integer?[] exhaustLastTrim64() => {4,null,7}.sequence().trim(FirstOnlyTrim64().strip);
[] emptyTrim64([] xs) => xs.trim((Nothing item) => true);
[](Boolean(Nothing)) retainEmptyTrim64([] xs) => xs.trim;

void twoEndedTrim64() {
    print("two-ended trim");
    [Integer?+] xs = {null,0,4,null,7,0,null}.sequence();
    value saved = xs.trim(traceZero63);
    print("two-ended saved");
    showSpan53(saved);
    showSpan53(saved);
    value retained = markedWindowReceiver60(xs).trim;
    print("bound two-ended trim");
    print((retained)(trimFactory63()).size);
    print({0,null,4,null,0}.sequence().trim(traceZero63).size);
    print({4}.sequence().trim(traceZero63).size);
    showSpan53({4,null,7}.sequence().trim((Integer item) => false));

    print("first exhausted");
    print(exhaustFirstTrim64().empty);
    print("second exhausted");
    print(exhaustLastTrim64().empty);
    print("crossed survivors");
    showSpan53({4,null,7,9}.sequence().trim(CrossingTrim64().strip));

    Integer?[] widened = [];
    print(widened.trim(emptyPredicateFactory61()).empty);
    print(emptyTrim64(markedEmpty50()).empty);
    value exact = retainEmptyTrim64(markedEmpty50());
    print("bound empty two-ended trim");
    print((exact)(emptyPredicateFactory61()).empty);
}

class SortProbe65() {
    variable Boolean visited = false;
    variable Boolean sawNull = false;
    shared Boolean called => visited;
    shared Boolean includedNull => sawNull;
    shared Comparison descending(Integer? x, Integer? y) {
        visited = true;
        if (exists x) {
            if (exists y) { return y <=> x; }
            sawNull = true;
            return smaller;
        }
        sawNull = true;
        if (exists y) { return larger; }
        return equal;
    }
}

Comparison(Integer?,Integer?) sortFactory65(SortProbe65 probe) {
    print("sort factory");
    return probe.descending;
}

class SortItem65(shared Integer key, shared String label) {}
Comparison sortByKey65(SortItem65 x, SortItem65 y) => x.key <=> y.key;
Comparison sortNullableByKey65(SortItem65? x, SortItem65? y) {
    if (exists x) {
        if (exists y) { return sortByKey65(x,y); }
        return smaller;
    }
    if (exists y) { return larger; }
    return equal;
}
Comparison broadSort65(Integer? x, Integer? y) => equal;
[Integer+](Comparison(Integer,Integer)) retainNarrowSort65([Integer+] xs) => xs.sort;
[SortItem65+] sortItems65([SortItem65+] xs) => xs.sort(sortByKey65);
[SortItem65+] failSort65([SortItem65+] xs) => xs.sort(FailingSort65().compare);
[SortItem65+] unsortedItems65()
        => {SortItem65(2, "first"), SortItem65(1, "lower"), SortItem65(2, "second")}.sequence();
class FailingSort65() {
    variable Integer remaining = 2;
    shared Comparison compare(SortItem65 x, SortItem65 y) {
        remaining--;
        if (remaining == 0) { print(1 / remaining); }
        return sortByKey65(x, y);
    }
}
Integer? nullSortItem65() => null;
[] emptySort65([] xs) => xs.sort((Nothing x, Nothing y) => equal);
[](Comparison(Nothing,Nothing)) retainEmptySort65([] xs) => xs.sort;
Integer?[](Comparison(Integer?,Integer?)) retainSort65(Integer?[] xs) => xs.sort;

class OwnSort65() {
    shared String sort(String valueToSort) => valueToSort + " sort";
}

void sequenceSort65() {
    print("stable sequence sort");
    [Integer?+] xs = {4,null,7}.sequence();
    value directProbe = SortProbe65();
    [Integer?+] direct = markedWindowReceiver60(xs).sort(sortFactory65(directProbe));
    print(directProbe.called);
    print(directProbe.includedNull);
    showSpan53(direct);
    showSpan53(xs);

    value retainedProbe = SortProbe65();
    value retained = retainSort65(markedWindowReceiver60(xs));
    print("bound sort");
    print(retainedProbe.called);
    Integer?[] saved = (retained)(sortFactory65(retainedProbe));
    print(retainedProbe.called);
    showSpan53(saved);
    showSpan53(saved);

    value singletonProbe = SortProbe65();
    [Integer?+] only = {nullSortItem65()}.sequence().sort(sortFactory65(singletonProbe));
    showSpan53(only);
    print(singletonProbe.called);

    value emptyProbe = SortProbe65();
    print(markedEmpty50().sort(sortFactory65(emptyProbe)).empty);
    value emptySort = retainEmptySort65(markedEmpty50());
    print("bound empty sort");
    [] untouched = (emptySort)(sortFactory65(emptyProbe));
    print(untouched.empty);
    print(emptyProbe.called);
    print(emptySort65([]).empty);

    value first = SortItem65(2, "first tie");
    value lower = SortItem65(1, "lower key");
    value second = SortItem65(2, "second tie");
    for (item in sortItems65({first,lower,second}.sequence())) {
        print(item.label);
        print(item === first || item === lower || item === second);
    }
    [SortItem65?+] nullable = {first,null,lower,second}.sequence().sort(sortNullableByKey65);
    for (item in nullable) {
        if (exists item) { print(item.label); }
        else { print("null reference"); }
    }
    [Integer+] narrow = {4,7}.sequence();
    print(narrow.sort(broadSort65).first);
    print((retainNarrowSort65(narrow))(broadSort65).last);
    print(OwnSort65().sort("source"));
}

{Integer?*} retainSlice66({Integer?*} xs, Integer count) {
    value take = xs.take;
    return (take)(count);
}
{Integer?*}(Integer) retainSkip66({Integer?*} xs) => xs.skip;
[](Integer) retainEmptyTake66([] xs) => xs.take;
[](Integer) retainEmptySkip66([] xs) => xs.skip;
{Integer?*} takeSlice66({Integer?*} xs, Integer count) => xs.take(count);
{Integer?*} skipSlice66({Integer?*} xs, Integer count) => xs.skip(count);
[] takeEmpty66([] xs, Integer count) => xs.take(count);
[] skipEmpty66([] xs, Integer count) => xs.skip(count);
[Integer?+] nullableSnapshot66() => {1,null,3}.sequence();
{Integer*} sliceTrace66() => LazyTraceValues();
{Integer*} retainTrace66({Integer*}(Integer) op, Integer count) => op(count);

void lazySlices66() {
    print("immutable lazy slices");
    value saved = {1,null,3}.sequence().take(3).skip(1);
    for (x in saved) { showNumber(x); }
    for (x in saved) { showNumber(x); }
    [Integer?+] seq = {1,null,3}.sequence();
    value leaveOut = retainSkip66(seq);
    for (x in retainSlice66((leaveOut)(1),1)) { showNumber(x); }
    [] empty = [];
    [] exact = (retainEmptyTake66(empty))(1).skip(-1);
    print(exact.empty);
    print((retainEmptySkip66(exact))(1).empty);
    print(takeSlice66(empty,5).empty);
    print(skipSlice66(empty,5).empty);
    print({1,2}.take(0).empty);
    print({1,2}.take(-1).empty);
    for (x in {1,2}.skip(0)) { print(x); }
    for (x in {1,2}.skip(-1)) { print(x); }

    print("take and skip timing");
    value take = sliceTrace66().take;
    value takeTwo = retainTrace66(take,2);
    value skipOne = takeTwo.skip(1);
    print("wrappers created");
    value taken = takeTwo.iterator();
    print("take iterator created");
    value skipped = skipOne.iterator();
    print("skip iterator created");
    if (!is Finished x=skipped.next()) { print(x); }
    print(skipped.next() is Finished);
    print(skipped.next() is Finished);
    if (!is Finished x=taken.next()) { print(x); }
    print("overskip");
    value pastEnd = sliceTrace66().skip(9223372036854775807).iterator();
    print("overskip iterator created");
    print(pastEnd.next() is Finished);
    print("take first");
    {Integer*} actual = AccessActual();
    showNumber(actual.take(1).first);
    showNumber(actual.take(0).first);
    for (x in actual.take(1)) { print(x); }
}

Integer?[] relayTail67(Integer?[] xs) => xs;
Integer?[] rest67(Integer?[] xs) => xs.rest;
Integer?[] exceptLast67(Integer?[] xs) => xs.exceptLast;
Integer?[] view67(Integer?[] xs) => relayTail67(rest67(xs)).exceptLast;
Integer?[] viewIdentity67(Integer?[] xs) => xs.sequence();
Iterator<Integer?> viewCursor67(Integer?[] xs) => xs.iterator();
Integer? firstView67(Integer?[] xs) => xs.first;
Integer? lastView67(Integer?[] xs) => xs.last;
[Integer?+] tailInput67() => {1,null,3,4}.sequence();
[Integer?+] tailSingleton67() => {nullSortItem65()}.sequence();

void sequenceTails67() {
    print("sequence tails");
    value input = tailInput67();
    value view = view67(input);
    value sorted = relayTail67(input).sort((Integer? a, Integer? b) => (a else -1) <=> (b else -1));
    showSpan53(view);
    showSpan53(viewIdentity67(view));
    showSpan53(sorted);
    showSpan53(input);
    print(view.size);
    print(view.empty);
    showNumber(view.lastIndex);
    showNumber(view[0]);
    showNumber(view[1]);
    showNumber(view[-1]);
    showNumber(view[2]);
    showNumber(view[9223372036854775807]);
    if (nonempty exact = view) {
        showNumber(firstView67(exact));
        showNumber(lastView67(exact));
    }
    if (is [Integer?+] exact = view) { print(exact.size); }
    value onlyFirst = exceptLast67(view);
    value onlyLast = rest67(view);
    showNumber(firstView67(onlyFirst));
    showNumber(lastView67(onlyFirst));
    showNumber(firstView67(onlyLast));
    showNumber(lastView67(onlyLast));
    print(rest67(onlyFirst).empty);
    print(exceptLast67(onlyLast).empty);
    print(rest67(tailSingleton67()).empty);
    print(exceptLast67(tailSingleton67()).empty);
    [] empty = [];
    print(empty.rest.exceptLast.empty);

    value left = viewCursor67(view);
    value right = viewCursor67(view);
    if (!is Finished first = left.next()) { showNumber(first); }
    if (!is Finished second = left.next()) { showNumber(second); }
    if (!is Finished first = right.next()) { showNumber(first); }
    print(left.next() is Finished);
    if (!is Finished second = right.next()) { showNumber(second); }
    print(right.next() is Finished);

    value ints = {3,1,2}.sequence().rest;
    if (nonempty ints) { print(ints.first); }
    else { print(-1); }
    print(if (nonempty ints) then ints.first else -1);
    if (!is [Integer+] ints) { print(-1); }
    else { print(ints.last); }
}

Integer?[] sublistView68(Integer?[] xs, Integer from, Integer to) => xs.sublist(from, to);
Integer?[] spanView68(Integer?[] xs, Integer from, Integer to) => xs.span(from, to);
Integer[] relayView68(Integer[] xs) => xs;
Integer[](Integer,Integer) retainViewSpan68(Integer[] xs) => xs.span;
void showView68(Integer[] xs) {
    print(xs.size);
    for (n in xs) { print(n); }
}
Boolean zero68(Integer n) => n == 0;
Boolean traceZero68(Integer n) {
    print(n);
    return n == 0;
}

void viewNavigation68() {
    print("view spans and sublists");
    value view = {9,0,4,0,8}.sequence().rest.exceptLast;
    showView68(view[2..0]);
    showView68(view[3..4]);
    showView68(view[-2..-1]);
    showView68(view[3:2]);
    showView68(view[3...]);
    showView68(view[...1]);
    showView68(view[1...]);
    showView68(view[...-1]);
    showView68(view[0:0]);
    showView68(view.sublist(3,4));
    showView68(view.sublist(2,0));
    showView68(view.sublist(-1,20));
    showView68(view.sublistFrom(1));
    showView68(view.sublistTo(1));
    showView68(view.sublistTo(-1));
    print([].sublist(0,3).size);
    showView68({9,2,7,3,8}.sequence().sublist(1,3).span(2,0));
    value asymmetric = {9,2,7,3,8}.sequence().rest.exceptLast;
    showView68((retainViewSpan68(asymmetric))(markedEndpoint53("view start",2), markedEndpoint53("view end",0)));
    showView68(relayView68(asymmetric[0..2]).sort((Integer a, Integer b) => a <=> b));
    showView68(view.initial(2));
    showView68(view.terminal(2));
    value retainedTerminal = view.terminal;
    showView68((retainedTerminal)(0));
    showView68((retainedTerminal)(9));
    showView68(view.trimLeading(zero68));
    showView68(view.trimTrailing(zero68));
    value retainedTrim = view.trim;
    showView68((retainedTrim)(zero68));
    showView68({0,0,0}.sequence().rest.trim(zero68));

    print("view nullable navigation and search");
    value nullable = {9,null,0,4,0,null,8}.sequence().rest.exceptLast;
    showSpan53(nullable[4..0]);
    print(nullable.defines(4));
    print(nullable.defines(5));
    print(nullable.defines(-1));
    showNumber(nullable.getFromLast(0));
    showNumber(nullable.getFromLast(1));
    showNumber(nullable.getFromLast(5));
    print("first match");
    showNumber(nullable.firstIndexWhere(traceZero68));
    print("last match");
    value lastMatch = nullable.lastIndexWhere;
    showNumber((lastMatch)(traceZero68));
    print("last element");
    showNumber(nullable.findLast(traceZero68));
    print("lazy matching indexes");
    value buildIndexes = nullable.indexesWhere;
    value matches = (buildIndexes)(traceZero68);
    print("indexes saved");
    for (index in matches) { print(index); }
    print("indexes replayed");
    for (index in matches) { print(index); }
    value narrowed = nullable.sublist(0,1);
    showSpan53(narrowed);
    showSpan53(narrowed.sequence());
    showNumber(sublistView68(nullable,0,1).last);
    showNumber(spanView68(nullable,0,1).last);

    value a = SortItem65(2,"view a");
    value b = SortItem65(3,"view b");
    value items = {b,a,null,b,a}.sequence().rest.exceptLast;
    for (item in items.sublist(0,1)) {
        if (exists item) { print(item === a); }
        else { print("view null"); }
    }
    for (item in items[2..0]) {
        if (exists item) { print(item === a || item === b); }
        else { print("view null"); }
    }
}


Integer?[] reverse69(Integer?[] xs) => xs.reversed;
[] reverseEmpty69([] xs) => xs.reversed;
Integer? readReverse69(Integer?[] xs, Integer index) => xs.getFromFirst(index);
Integer?|Finished pullReverse69(Iterator<Integer?> cursor) => cursor.next();

Integer[] reverseMeasure70(Integer[] xs) => relayView68(xs.rest.reversed)[0:1];
Integer[] reverseInitial70(Integer[] xs) => relayView68(xs.rest.reversed).initial(2);
Integer[] reverseSublist70(Integer[] xs) {
    value reversed = relayView68(xs.reversed);
    if (!is [Integer+] reversed) { return []; }
    else { return reversed.sublist(0, 1); }
}
Integer?[] reverseTail70(Integer?[] xs) => xs.reversed.rest.exceptLast;
Integer?[] reverseCut70(Integer?[] xs) => xs.reversed.sublist(1,2);
Integer?[] reverseSpan70(Integer?[] xs, Integer from, Integer to) => xs.reversed[from..to];

void reverseNavigation70() {
    print("reverse navigation");
    value input = {1,2,3,4}.sequence();
    value r = input.reversed;
    value min = -9223372036854775807-1;
    value max = 9223372036854775807;
    showView68(r[1..2]);
    showView68(r[2..1]);
    showView68(r[min..0]);
    showView68(r[0..min]);
    showView68(r[min..max]);
    value tail = r.rest;
    showView68(tail);
    value s = tail.exceptLast;
    showView68(s[-2..-1]);
    showView68(s[2..3]);
    showView68(r[...2]);
    showView68(r[2...]);
    showView68(r.measure(1,2));
    showView68(reverseMeasure70(input));
    showView68(reverseInitial70(input));
    showView68(reverseSublist70(input));
    showView68(r.sublistFrom(2));
    showView68(r.sublistTo(1));
    showView68(r.initial(2));
    showView68(r.terminal(2));
    showNumber(r.lastIndex);
    print(r.defines(3));
    print(r.defines(4));
    showNumber(r.getFromLast(1));
    showView68((retainViewSpan68(r))(markedEndpoint53("reverse start",1), markedEndpoint53("reverse end",2)));
    showView68(r[0..r.lastIndex].sort((Integer a, Integer b) => a <=> b));

    print("reversed subrange");
    value v = {9,0,4,7,0,8}.sequence().rest.exceptLast.reversed;
    showView68(v[4..5]);
    showView68(v.trim(zero68));
    showView68(v.trimLeading(zero68));
    showView68(v.trimTrailing(zero68));
    showNumber(v.firstIndexWhere(zero68));
    showNumber(v.lastIndexWhere(zero68));
    showNumber(v.findLast(zero68));
    for (index in v.indexesWhere(zero68)) { print(index); }
    showView68({0,0}.sequence().reversed.trim(zero68));
    Integer[] widenedEmpty = [];
    showView68(widenedEmpty.reversed[0..1]);

    print("nullable reverse captures");
    value nullable = tailInput67();
    value cut = reverseCut70(nullable);
    showSpan53(cut);
    showSpan53(cut);
    showSpan53(reverseTail70(nullable));
    showNumber(cut.first);
    showNumber(cut.last);
    showNumber(cut.reversed.first);
    showSpan53(reverseSpan70(nullable,0,2));
    showSpan53(cut.reversed.span(0,1));
    value a = SortItem65(2,"reverse slice a");
    value b = SortItem65(3,"reverse slice b");
    value refs = {a,null,b}.sequence().reversed;
    for (item in refs[0..2]) {
        if (exists item) { print(item === a || item === b); }
        else { print("reverse slice null"); }
    }
}

void reverseTraversal69() {
    print("reverse traversal");
    value input = {1,null,3}.sequence();
    value reverse = relayTail67(reverse69(input));
    print(reverse.size);
    print(reverse.empty);
    showNumber(reverse.first);
    showNumber(reverse.last);
    showNumber(readReverse69(reverse,0));
    showNumber(readReverse69(reverse,1));
    showNumber(reverse[2]);
    showNumber(reverse[-1]);
    showNumber(reverse[3]);
    showNumber(reverse[-9223372036854775807-1]);
    showNumber(reverse[9223372036854775807]);
    if (nonempty reverse) { print(reverse.size); }
    if (!is [Integer?+] reverse) { print("bad reverse type"); }
    else { showNumber(reverse.first); }
    showSpan53(reverse);
    showSpan53(reverse.sequence());
    showSpan53(reverse.reversed);

    value nested = {9,1,7,null,4,8}.sequence().rest.exceptLast.rest;
    value nestedReverse = reverse69(nested);
    showSpan53(nestedReverse);
    showSpan53(reverse69(nestedReverse));
    value left = nestedReverse.iterator();
    value right = nestedReverse.iterator();
    if (!is Finished n = left.next()) { showNumber(n); }
    if (!is Finished n = left.next()) { showNumber(n); }
    if (!is Finished n = right.next()) { showNumber(n); }
    if (!is Finished n = left.next()) { showNumber(n); }
    print(left.next() is Finished);
    print(left.next() is Finished);
    if (!is Finished n = right.next()) { showNumber(n); }
    if (!is Finished n = right.next()) { showNumber(n); }
    print(right.next() is Finished);

    showView68({9,2,7,3,8}.sequence().rest.exceptLast.reversed);
    value boundary = {nullSortItem65(),4}.sequence().reversed;
    showNumber(boundary.first);
    showNumber(boundary.last);
    showSpan53(tailSingleton67().reversed);
    [] empty = [];
    print(reverseEmpty69(empty).empty);
    print(reverse69(empty).empty);

    value a = SortItem65(2,"reverse a");
    value b = SortItem65(3,"reverse b");
    value items = {a,null,b}.sequence().reversed;
    if (exists first = items.first) { print(first === b); }
    if (exists last = items.last) { print(last === a); }
    for (item in items) {
        if (exists item) { print(item === a || item === b); }
        else { print("reverse null"); }
    }
}
