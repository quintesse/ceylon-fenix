import lib { aliasStored = stored, computed, absent, aa, bb, failing }
import base { seed }
shared void run() {
    print("start");
    print(aliasStored === seed);
    print(aliasStored === seed);
    print(computed.label);
    print(computed.label);
    print(absent else "fallback");
    print(absent else "fallback");
}
