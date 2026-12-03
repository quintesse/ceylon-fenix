package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.util.*;
import javax.tools.*;

/** Protect canonical type references in generated source from Java package/type ambiguity. */
final class GeneratedJavaFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
    private final Set<String> hidden;

    GeneratedJavaFileManager(StandardJavaFileManager delegate, String generatedPackage, Set<String> referencedTypes) {
        this(delegate, prefixHazards(generatedPackage, referencedTypes));
    }
    GeneratedJavaFileManager(StandardJavaFileManager delegate, Set<String> hidden) {
        super(delegate);
        this.hidden = Set.copyOf(hidden);
    }

    static Set<String> prefixHazards(String generatedPackage, Set<String> referencedTypes) {
        var hidden = new TreeSet<String>();
        for (String type : referencedTypes) {
            int first = type.indexOf('.');
            if (first < 0) throw new IllegalArgumentException("Expected a canonical type name: " + type);
            // A lexical same-package type can capture the first component.
            hidden.add(generatedPackage + "." + type.substring(0, first));
            // A class can also obstruct a package at any canonical prefix.
            for (int dot = first; dot >= 0; dot = type.indexOf('.', dot + 1))
                hidden.add(type.substring(0, dot));
        }
        // Under the admitted naming subset package components start lowercase,
        // owners uppercase: no admitted owner can be one of these hidden types.
        // This is only javac's symbol view. Roots remain fully indexed/validated,
        // fingerprinted, and available unchanged to dependency bytecode at runtime.
        return hidden;
    }

    @Override public Iterable<JavaFileObject> list(Location location, String packageName,
            Set<JavaFileObject.Kind> kinds, boolean recurse) throws IOException {
        var files = super.list(location, packageName, kinds, recurse);
        if (location != StandardLocation.CLASS_PATH) return files;
        var visible = new ArrayList<JavaFileObject>();
        for (var file : files)
            if (!hidden.contains(super.inferBinaryName(location, file))) visible.add(file);
        return visible;
    }

    @Override public JavaFileObject getJavaFileForInput(Location location, String className,
            JavaFileObject.Kind kind) throws IOException {
        if (location == StandardLocation.CLASS_PATH && hidden.contains(className)) return null;
        return super.getJavaFileForInput(location, className, kind);
    }
}
