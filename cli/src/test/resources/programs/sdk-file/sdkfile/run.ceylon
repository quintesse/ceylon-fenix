import ceylon.file { parsePath }

shared void run() {
    value path = parsePath("alpha").childPath("beta").childPath("..").normalizedPath;
    assert (path.elements == ["alpha"], !path.absolute);
    value child = path.childPath("gamma");
    assert (child.parent == path, child.elements == ["alpha", "gamma"]);
    print("file: alpha / gamma");
}
