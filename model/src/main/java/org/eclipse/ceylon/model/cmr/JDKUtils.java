/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.model.cmr;

import java.io.IOException;
import java.lang.module.ModuleFinder;
import java.util.*;

/**
 * Hide JDK impl details here.
 *
 * @author Stéphane Épardaud <stef@epardaud.fr>
 * @author <a href="mailto:ales.justin@jboss.org">Ales Justin</a>
 */
public class JDKUtils {
    
    public enum JDK {
        JDK7("7"), JDK8("8"), JDK9("9"), CURRENT(Integer.toString(Runtime.version().feature()));
        public final String version;
        private JDK(String version) { this.version = version; }
        // Fenix: numeric versions cover the running JDK and historical imports.
        public boolean providesVersion(String requested) {
            try { int n = Integer.parseInt(requested); return n >= 7 && n <= Integer.parseInt(version); }
            catch (RuntimeException invalid) { return false; }
        }
        public boolean isLowerVersion(String requested) {
            return providesVersion(requested) && !version.equals(requested);
        }
    }
    // Fenix: the runtime uses actual system module descriptors, never package-list resources.
    public static final JDK jdk = JDK.CURRENT;

    private static Map<String, Tuple> jdkModules;
    private static Map<String, Tuple> jdkOracleModules;
    private static HashMap<String, String> jdkPackageToModule;
    private static Map<String,String> java8To9ModuleAliases = new HashMap<>();
    
    static{
        java8To9ModuleAliases.put("java.auth", "java.security.sasl");
        java8To9ModuleAliases.put("java.auth.kerberos", "java.security.jgss");
        java8To9ModuleAliases.put("java.jdbc", "java.sql");
        java8To9ModuleAliases.put("java.jdbc.rowset", "java.sql.rowset");
        java8To9ModuleAliases.put("javax.script", "java.scripting");
        java8To9ModuleAliases.put("javax.xml", "java.xml");
        java8To9ModuleAliases.put("javax.xmldsig", "java.xml.crypto");
        java8To9ModuleAliases.put("javax.jaxws", "java.xml.ws");
        java8To9ModuleAliases.put("java.tls", "java.base");
        // This is not true, but jdk.base is just gone, parts of which are in jdk.unsupported
        java8To9ModuleAliases.put("oracle.jdk.base", "jdk.unsupported");
        java8To9ModuleAliases.put("oracle.jdk.httpserver", "jdk.httpserver");
        java8To9ModuleAliases.put("oracle.jdk.sctp", "jdk.sctp");
    }

    private static class Tuple {
        private Set<String> packages;
        private Set<String> paths;
        private Set<String> exports = new HashSet<>();

        private Tuple() {
            packages = new HashSet<String>();
            paths = new HashSet<String>();
        }

        boolean isEmpty() {
            return packages.isEmpty();
        }

        Tuple finish() {
            packages = Collections.unmodifiableSet(packages);
            paths = Collections.unmodifiableSet(paths);
            exports = Collections.unmodifiableSet(exports);
            return this;
        }
    }

    private static synchronized void loadPackageList() {
        if (jdkModules != null)
            return;
        jdkModules = new TreeMap<>();
        jdkOracleModules = new TreeMap<>();
        jdkPackageToModule = new HashMap<>();
        var descriptors = new TreeMap<String, java.lang.module.ModuleDescriptor>();
        ModuleFinder.ofSystem().findAll().forEach(m -> descriptors.put(m.descriptor().name(), m.descriptor()));
        ModuleLayer.boot().modules().forEach(m -> {
            if (descriptors.containsKey(m.getName())) descriptors.put(m.getName(), m.getDescriptor());
        });
        descriptors.forEach((name, descriptor) -> {
            var tuple = new Tuple();
            // Fenix: preserve both package inventory and unqualified exports from the JVM.
            tuple.packages.addAll(descriptor.packages());
            descriptor.packages().forEach(pkg -> tuple.paths.add(pkg.replace('.', '/')));
            descriptor.exports().stream().filter(e -> !e.isQualified()).forEach(e -> tuple.exports.add(e.source()));
            (name.startsWith("java.") ? jdkModules : jdkOracleModules).put(name, tuple.finish());
            descriptor.packages().forEach(pkg -> jdkPackageToModule.put(pkg, name));
        });
    }

    // Fenix: exports are distinct from the full package inventory.
    public static Set<String> getExports(String module) {
        loadPackageList();
        Tuple tuple = jdkModules.get(module);
        if (tuple == null) tuple = jdkOracleModules.get(module);
        return tuple == null ? Set.of() : tuple.exports;
    }

    public static boolean isJDKModule(String mod) {
        loadPackageList();
        return jdkModules.containsKey(mod);
    }

    public static boolean isJDKPackage(String mod, String pkg) {
        loadPackageList();
        Tuple tuple = jdkModules.get(mod);
        return tuple != null && tuple.packages.contains(pkg);
    }

    public static boolean isJDKAnyPackage(String pkg) {
        loadPackageList();
        for (Tuple tuple : jdkModules.values()) {
            if (tuple.packages.contains(pkg))
                return true;
        }
        return false;
    }

    public static Set<String> getJDKModuleNames() {
        loadPackageList();
        return jdkModules.keySet();
    }

    public static Set<String> getJDKPackagesByModule(String module) {
        loadPackageList();
        Tuple tuple = jdkModules.get(module);
        return tuple != null ? tuple.packages : null;
    }

    public static Set<String> getJDKPathsByModule(String module) {
        loadPackageList();
        Tuple tuple = jdkModules.get(module);
        return tuple != null ? tuple.paths : null;
    }

    public static boolean isOracleJDKModule(String pkg) {
        loadPackageList();
        return jdkOracleModules.containsKey(pkg);
    }

    public static boolean isOracleJDKPackage(String mod, String pkg) {
        loadPackageList();
        Tuple tuple = jdkOracleModules.get(mod);
        return tuple != null && tuple.packages.contains(pkg);
    }

    public static boolean isOracleJDKAnyPackage(String pkg) {
        loadPackageList();
        for (Tuple tuple : jdkOracleModules.values()) {
            if (tuple.packages.contains(pkg))
                return true;
        }
        return false;
    }

    public static Set<String> getOracleJDKModuleNames() {
        loadPackageList();
        return jdkOracleModules.keySet();
    }

    public static Set<String> getOracleJDKPackagesByModule(String module) {
        loadPackageList();
        Tuple tuple = jdkOracleModules.get(module);
        return tuple != null ? tuple.packages : null;
    }

    public static Set<String> getOracleJDKPathsByModule(String module) {
        loadPackageList();
        Tuple tuple = jdkOracleModules.get(module);
        return tuple != null ? tuple.paths : null;
    }

    public static String getJDKModuleNameForPackage(String pkgName) {
        loadPackageList();
        return jdkPackageToModule.get(pkgName);
    }
    
    public static String getJava9ModuleNameFromEarlier(String name) {
        return java8To9ModuleAliases.get(name);
    }

    public static String getJava9ModuleName(String name, String version) {
        // we can't check if it's a JDK module name because that'd only work for JDK<9, since
        // it's not a Java 9 module name, so when running on Java 9 it would not match
        if(JDK.JDK9.isLowerVersion(version)){
            String alias = getJava9ModuleNameFromEarlier(name);
            if(alias != null)
                return alias;
        }
        return name;
    }

    public static boolean isPreJava9ModuleNameOnJava9(String name, String version) {
        return jdk.providesVersion(JDK.JDK9.version)
                && isPreJava9ModuleName(name, version);
    }
    
    public static boolean isPreJava9ModuleName(String name, String version) {
        // we can't check if it's a JDK module name because that'd only work for JDK<9, since
        // it's not a Java 9 module name, so when running on Java 9 it would not match
        if(JDK.JDK9.isLowerVersion(version)){
            return getJava9ModuleNameFromEarlier(name) != null;
        }
        return false;
    }
}
