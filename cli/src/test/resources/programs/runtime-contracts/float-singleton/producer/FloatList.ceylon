shared class FloatList(Float middle, Integer length) extends Object() satisfies List<Float> {
    variable Integer sizes=0;
    variable Integer reads=0;
    variable Integer openCount=0;
    variable Integer changed=0;
    variable Integer width=length;
    shared Integer sizeReads => sizes;
    shared Integer indexedReads => reads;
    shared Integer iteratorOpens => openCount;
    shared Integer change() { changed=1; return changed; }
    shared Integer shrink() { width=1; return width; }
    shared actual Integer? lastIndex { if (width>0) { return width-1; } return null; }
    shared actual Integer size { sizes=sizes+1; return width; }
    shared actual Float? getFromFirst(Integer index) {
        reads=reads*10+index+1;
        if (index<0) { return null; }
        if (index>=width) { return null; }
        if (index==0) { return -0.0; }
        if (index==1) { if (changed==0) { return middle; } return 4.5; }
        return -2.0;
    }
    shared actual Iterator<Float> iterator() {
        openCount=openCount+1;
        value failure = 1/(length-length);
        return Singleton(middle).iterator();
    }
    shared List<Float> list => this;
    shared {Float*} iterable => this;
}

shared class SizedByLast(Float item) extends Object() satisfies List<Float> {
    variable Integer calls=0;
    shared Integer lastIndexReads => calls;
    shared actual Integer? lastIndex { calls=calls+1; return 0; }
    shared actual Float? getFromFirst(Integer index) {
        if (index==0) { return item; }
        return null;
    }
    shared actual Iterator<Float> iterator() => Singleton(item).iterator();
}
