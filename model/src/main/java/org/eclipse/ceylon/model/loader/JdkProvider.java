/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.model.loader;

import org.eclipse.ceylon.model.typechecker.util.JdkModules;
import java.util.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Fenix: immutable target-JDK or running-JVM facts; no repository or alternate JDK. */
public final class JdkProvider {
    private static class Target {
        static final Map<String, Set<String>> PACKAGES;
        static {
            var packages = new TreeMap<String, Set<String>>();
            JdkModules.platform().forEach((name, module) -> packages.put(name, module.packages()));
            PACKAGES = Collections.unmodifiableMap(packages);
        }
    }
    private final Map<String, Set<String>> packages;
    private final Map<String, Set<String>> exports;
    private final String version;
    public JdkProvider() {
        this.version = "25";
        this.packages = Target.PACKAGES;
        var exports = new TreeMap<String, Set<String>>();
        JdkModules.platform().forEach((name, module) -> exports.put(name, module.exports()));
        this.exports = Collections.unmodifiableMap(exports);
    }
    private JdkProvider(String runtimeVersion) {
        this.version = runtimeVersion;
        var packages = new TreeMap<String, Set<String>>();
        var exports = new TreeMap<String, Set<String>>();
        java.lang.module.ModuleFinder.ofSystem().findAll().forEach(reference -> {
            var descriptor = reference.descriptor();
            packages.put(descriptor.name(), descriptor.packages());
            exports.put(descriptor.name(), descriptor.exports().stream().filter(e -> !e.isQualified())
                    .map(java.lang.module.ModuleDescriptor.Exports::source).collect(java.util.stream.Collectors.toUnmodifiableSet()));
        });
        this.packages = Collections.unmodifiableMap(packages);
        this.exports = Collections.unmodifiableMap(exports);
    }
    /** Running JVM facts, without initializing javac's target model. */
    public static JdkProvider forRuntime() { return new JdkProvider(Integer.toString(Runtime.version().feature())); }
    public boolean isJDKModule(String name) { return packages.containsKey(name); }
    public boolean isJDKPackage(String name) { return getJDKModuleNameForPackage(name) != null; }
    public boolean isJDKPackage(String module, String name) { return packages.getOrDefault(module, Set.of()).contains(name); }
    public String getJDKModuleNameForPackage(String name) {
        for (var entry : packages.entrySet()) if (entry.getValue().contains(name)) return entry.getKey();
        return null;
    }
    public Set<String> getJDKExports(String name) { return exports.getOrDefault(name, Set.of()); }
    public Set<String> getJDKModuleNames() { return packages.keySet(); }
    public Set<String> getJDKPackages(String name) { return packages.getOrDefault(name, Set.of()); }
    public List<String> getJDKPackageList() { return packages.values().stream().flatMap(Set::stream).sorted().toList(); }
    public String getJDKVersion() { return version; }
    public Module getJdkContainerModule() { return null; }
    public String getJdkContainerModuleName() { return null; }
    public boolean isAlternateJdk() { return false; }
}
