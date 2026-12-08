import ceylon.language { Fill=Iterator }

shared class Ribbon(String text) satisfies Fill<String?> {
    shared actual String next() => text;
    shared String direct() => next();
}
