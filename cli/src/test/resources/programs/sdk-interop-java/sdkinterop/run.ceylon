import ceylon.interop.java { JavaList, CeylonList, CeylonMutableList, CeylonStringMutableList, createJavaIntArray }
import ceylon.collection { MutableList }
import java.lang { JavaString=String }
import java.util { ArrayList }

shared void run() {
    value java = JavaList<String>(["one", "two"]);
    assert (java.size() == 2, (java.get(1) else "") == "two");
    value ceylon = CeylonList<String>(java);
    assert (ceylon.sequence() == ["one", "two"]);
    value ints = createJavaIntArray {1, 2, 3};
    assert (ints.size == 3, ints[1] == 2);
    value backing = ArrayList<JavaString>();
    value mutable = CeylonStringMutableList(CeylonMutableList<JavaString>(backing));
    mutable.add("first");
    MutableList<String> view = mutable;
    view.add("second");
    assert (backing.size() == 2, (mutable[1] else "") == "second");
    print("interop: one / two / 2");
}
