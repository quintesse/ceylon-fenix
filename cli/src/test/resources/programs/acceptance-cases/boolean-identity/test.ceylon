import ceylon.language { platformHash=identityHash }
Integer hashed(Boolean flag) => platformHash(flag);
shared void run() {
    print(platformHash(true) == hashed(true));
    print(platformHash(false) == hashed(false));
}
