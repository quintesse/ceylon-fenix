package fixture;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.*;
import org.eclipse.ceylon.model.cmr.ArtifactResult;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.AnnotationBearing;

/** Explicit registration adapter for module metadata and reflective access tests. */
public class RegistrationObserver {
    public static void main(String[] args) throws Exception {
        String[] names = {"sample.app", "sample.lib", "fixture:api", "ceylon.language", "org.eclipse.ceylon.common", "org.eclipse.ceylon.model"};
        for (int i = names.length - 1; i >= 0; i--) {
            String name = names[i], version = i >= 3 ? "1.3.4-SNAPSHOT" : "1";
            File file = new File(args[i]);
            ArtifactResult artifact = (ArtifactResult) Proxy.newProxyInstance(RegistrationObserver.class.getClassLoader(), new Class<?>[]{ArtifactResult.class}, (proxy, method, values) -> switch(method.getName()) {
                case "name" -> name; case "version" -> version; case "artifact" -> file;
                case "dependencies", "getExclusions" -> List.of(); case "optional", "exported" -> false;
                case "type", "moduleScope", "visibilityType" -> method.getReturnType().getEnumConstants()[0];
                case "hashCode" -> System.identityHashCode(proxy); case "equals" -> proxy == values[0]; default -> null;
            });
            Metamodel.loadModule(name, version, artifact, RegistrationObserver.class.getClassLoader());
        }
        var module = Metamodel.findLoadedModule("sample.app", "1");
        var pkg = module.findPackage("sample.app");
        Object secret = pkg.getValue("secret").get();
        if (!secret.toString().equals("hidden")) throw new AssertionError(secret);
        Set<String> docs = new HashSet<>();
        var imports = module.getDependencies();
        for (long i = 0; i < imports.getSize(); i++) {
            var imported = imports.getFromFirst(i);
            if (imported.getName().equals("sample.lib") || imported.getName().equals("fixture:api") || imported.getName().equals("java.sql"))
                for (var annotation : ((AnnotationBearing) imported).$getJavaAnnotations$()) docs.add(annotation.toString());
        }
        if (docs.stream().noneMatch(d -> d.contains("library docs")) || docs.stream().noneMatch(d -> d.contains("java docs")) || docs.stream().noneMatch(d -> d.contains("sql docs")))
            throw new AssertionError(docs);
        System.out.println("metamodel ok");
    }
}
