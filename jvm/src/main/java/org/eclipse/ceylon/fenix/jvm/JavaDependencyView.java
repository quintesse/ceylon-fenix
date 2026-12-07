package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.util.*;
import javax.tools.*;

/** Javac's symbol view excludes unused class names that obstruct resolved packages. */
final class JavaDependencyView extends ForwardingJavaFileManager<StandardJavaFileManager> {
    private final Set<String> hidden;
    JavaDependencyView(StandardJavaFileManager delegate, Set<String> references, Set<String> packages) {
        super(delegate);
        hidden = new HashSet<>();
        for (String owner : references) {
            int first = owner.indexOf('.');
            if (first < 0) continue;
            for (String pkg : packages) hidden.add((pkg.isEmpty() ? "" : pkg + ".") + owner.substring(0, first));
            for (int dot = first; dot >= 0; dot = owner.indexOf('.', dot + 1)) hidden.add(owner.substring(0, dot));
        }
        hidden.removeAll(references);
    }
    private static boolean binaryLocation(Location location) {
        return location == StandardLocation.CLASS_PATH || location.getName().startsWith("MODULE_PATH[");
    }
    @Override public Iterable<JavaFileObject> list(Location location, String pkg,
            Set<JavaFileObject.Kind> kinds, boolean recurse) throws IOException {
        var files = super.list(location, pkg, kinds, recurse);
        if (!binaryLocation(location)) return files;
        var visible = new ArrayList<JavaFileObject>();
        for (var file : files) if (!hidden.contains(super.inferBinaryName(location, file))) visible.add(file);
        return visible;
    }
    @Override public JavaFileObject getJavaFileForInput(Location location, String name,
            JavaFileObject.Kind kind) throws IOException {
        return binaryLocation(location) && hidden.contains(name) ? null
                : super.getJavaFileForInput(location, name, kind);
    }
}
