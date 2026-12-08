import floatparser { NativeFailures }

shared void nativeCatch() {
    try { print(NativeFailures.bare()); }
    catch (failure) { print(failure.message.size); }
    try { print(NativeFailures.causeMessage()); }
    catch (failure) { print(failure.message); }
    try { print(NativeFailures.explicitMessage()); }
    catch (failure) { print(failure.message); }
    try { print(NativeFailures.error()); }
    catch (failure) { print("caught Error"); }
}
