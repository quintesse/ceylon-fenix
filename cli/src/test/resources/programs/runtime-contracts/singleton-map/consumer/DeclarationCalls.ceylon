import ceylon.language.meta { modules }
import ceylon.language.meta.declaration { Module, Package, Import }

shared class DeclarationCalls() {
    shared Module[] installed() => modules.list;
    shared Module? lookup(String name, String version) => modules.find(name, version);
    shared Module? defaultModule() => modules.\idefault;
    shared Package? direct(Module root, String name) => root.findPackage(name);
    shared Package? imported(Module root, String name) => root.findImportedPackage(name);
    shared Package[] packages(Module root) => root.members;
    shared Import[] dependencies(Module root) => root.dependencies;
    shared Package? indexed(Package[] input, Integer index) => input[index];
    shared Module packageModule(Package pkg) => pkg.container;
    shared Module importModule(Import dependency) => dependency.container;
    shared Boolean optional(Import dependency) => dependency.optional;
    shared Boolean exported(Import dependency) => dependency.\ishared;
    shared Boolean visible(Package pkg) => pkg.\ishared;
    shared String packageName(Package pkg) => pkg.name;
    shared Boolean same(Module root, Module other) => root===other;
    shared Boolean equal(Module root, Module other) => root==other;
    shared Boolean unequal(Import root, Import other) => root!=other;
    shared Integer dependencyHash(Import dependency) => dependency.hash;
    shared String coordinate(Module root) => root.name + "/" + root.version;
    shared Boolean annotated(Module root) => root.annotated<Annotation>();
    shared String firstPackage(Module root) {
        for (pkg in root.members) { return pkg.qualifiedName; }
        return "empty";
    }
}
