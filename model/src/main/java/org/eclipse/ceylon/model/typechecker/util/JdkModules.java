/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.model.typechecker.util;

import java.util.*;
import java.io.*;
import java.net.URI;
import javax.lang.model.element.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;

/** Fenix: legacy JDK module aliases, independent of repository/package-list infrastructure. */
public final class JdkModules {
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("java.auth", "java.security.sasl"),
            Map.entry("java.auth.kerberos", "java.security.jgss"),
            Map.entry("java.jdbc", "java.sql"),
            Map.entry("java.jdbc.rowset", "java.sql.rowset"),
            Map.entry("javax.script", "java.scripting"),
            Map.entry("javax.xml", "java.xml"),
            Map.entry("javax.xmldsig", "java.xml.crypto"),
            Map.entry("javax.jaxws", "java.xml.ws"),
            Map.entry("java.tls", "java.base"),
            Map.entry("oracle.jdk.base", "jdk.unsupported"),
            Map.entry("oracle.jdk.httpserver", "jdk.httpserver"),
            Map.entry("oracle.jdk.sctp", "jdk.sctp"));
    private JdkModules() {}
    public static String canonicalName(String name, String version) {
        try { return Integer.parseInt(version) < 9 ? ALIASES.getOrDefault(name, name) : name; }
        catch (RuntimeException invalid) { return name; }
    }
    public static boolean supportedVersion(String version) {
        if (version == null) return true;
        try { int feature = Integer.parseInt(version); return feature >= 7 && feature <= 25; }
        catch (NumberFormatException ignored) { return false; }
    }

    // Fenix: the same --release 25 public javac model as code compilation,
    // independent of java.version and of a host JDK's extra modules/packages.
    public record PlatformModule(Set<String> packages, Set<String> exports) {}
    private static class Platform {
        static final Map<String, PlatformModule> MODULES = readPlatform();
    }
    public static Map<String, PlatformModule> platform() { return Platform.MODULES; }
    private static Map<String, PlatformModule> readPlatform() {
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var files = compiler.getStandardFileManager(null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8)) {
            for (var location : List.of(StandardLocation.CLASS_PATH, StandardLocation.SOURCE_PATH,
                    StandardLocation.MODULE_PATH, StandardLocation.ANNOTATION_PROCESSOR_PATH))
                files.setLocationFromPaths(location, List.of());
            var anchor = new SimpleJavaFileObject(URI.create("string:///FenixPlatform.java"), JavaFileObject.Kind.SOURCE) {
                @Override public CharSequence getCharContent(boolean ignore) { return "final class FenixPlatform {}"; }
            };
            var task = (JavacTask) compiler.getTask(new StringWriter(), files, d -> {},
                    List.of("--release", "25", "--add-modules", "ALL-SYSTEM", "-proc:none"), null, List.of(anchor));
            task.parse(); task.analyze();
            var result = new TreeMap<String, PlatformModule>();
            for (var module : task.getElements().getAllModuleElements()) {
                if (module.isUnnamed()) continue;
                var packages = new TreeSet<String>(); var exports = new TreeSet<String>();
                for (var member : module.getEnclosedElements())
                    if (member instanceof PackageElement pkg) packages.add(pkg.getQualifiedName().toString());
                for (var directive : module.getDirectives())
                    if (directive instanceof ModuleElement.ExportsDirective export && export.getTargetModules() == null)
                        exports.add(export.getPackage().getQualifiedName().toString());
                result.put(module.getQualifiedName().toString(), new PlatformModule(Set.copyOf(packages), Set.copyOf(exports)));
            }
            if (!result.containsKey("java.base")) throw new IllegalStateException("javac has no java.base model");
            return Collections.unmodifiableMap(result);
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
