Boolean invert(Boolean input) => !input;
Integer fingerprint(Boolean input) => identityHash(input);
shared void run() {
    print(invert(false));
    print(invert(true));
    print(fingerprint(true) == identityHash(true));
    print(fingerprint(false) == identityHash(false));
}
