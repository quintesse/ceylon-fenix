package org.eclipse.ceylon.model.loader;

import org.eclipse.ceylon.model.typechecker.util.JdkModules;
import java.util.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Fenix: immutable facts from javac's target JDK; no repository or alternate JDK. */
public final class JdkProvider {
    private static final Map<String, Set<String>> PACKAGES;
    static {
        var packages = new TreeMap<String, Set<String>>();
        JdkModules.platform().forEach((name, module) -> packages.put(name, module.packages()));
        PACKAGES = Collections.unmodifiableMap(packages);
    }
    public boolean isJDKModule(String name) { return PACKAGES.containsKey(name); }
    public boolean isJDKPackage(String name) { return getJDKModuleNameForPackage(name) != null; }
    public boolean isJDKPackage(String module, String name) { return PACKAGES.getOrDefault(module, Set.of()).contains(name); }
    public String getJDKModuleNameForPackage(String name) {
        for (var entry : PACKAGES.entrySet()) if (entry.getValue().contains(name)) return entry.getKey();
        return null;
    }
    public Set<String> getJDKExports(String name) { return JdkModules.platform().get(name).exports(); }
    public Set<String> getJDKModuleNames() { return PACKAGES.keySet(); }
    public Set<String> getJDKPackages(String name) { return PACKAGES.getOrDefault(name, Set.of()); }
    public List<String> getJDKPackageList() { return PACKAGES.values().stream().flatMap(Set::stream).sorted().toList(); }
    public String getJDKVersion() { return "25"; }
    public Module getJdkContainerModule() { return null; }
    public String getJdkContainerModuleName() { return null; }
    public boolean isAlternateJdk() { return false; }
}
