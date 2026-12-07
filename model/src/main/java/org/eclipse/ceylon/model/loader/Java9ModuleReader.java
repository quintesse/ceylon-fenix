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

import java.io.*;
import java.lang.module.ModuleDescriptor;
import java.util.*;
import java.util.zip.*;

// Fenix: public JDK module descriptors replace the forked classfile reader.
public class Java9ModuleReader {
    public static class Java9Module {
        public final String name, version, mainClass;
        public final Set<String> exports = new HashSet<>();
        public final List<Java9ModuleDependency> dependencies = new ArrayList<>();
        public Java9Module(ModuleDescriptor descriptor) {
            name = descriptor.name(); version = descriptor.rawVersion().orElse(null);
            mainClass = descriptor.mainClass().orElse(null);
            descriptor.exports().stream().filter(e -> !e.isQualified()).forEach(e -> exports.add(e.source()));
            descriptor.requires().forEach(r -> dependencies.add(new Java9ModuleDependency(r.name(),
                    r.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE))));
        }
    }
    public static class Java9ModuleDependency {
        public final String module;
        public final boolean shared;
        public Java9ModuleDependency(String module, boolean shared) { this.module = module; this.shared = shared; }
    }
    public static List<String> getExportedPackages(File jar) {
        var module = getJava9Module(jar); return module == null ? null : new ArrayList<>(module.exports);
    }
    public static Java9Module getJava9Module(ZipFile zip, ZipEntry entry) {
        try (var in = zip.getInputStream(entry)) { return getJava9Module(in); }
        catch (IOException e) { throw new RuntimeException(e); }
    }
    public static Java9Module getJava9Module(File jar) {
        if (!jar.isFile()) return null;
        try (var zip = new ZipFile(jar)) {
            var entry = zip.getEntry("module-info.class"); return entry == null ? null : getJava9Module(zip, entry);
        } catch (IOException e) { throw new RuntimeException(e); }
    }
    public static Java9Module getJava9Module(InputStream in) {
        try { return new Java9Module(ModuleDescriptor.read(in)); }
        catch (IOException e) { throw new RuntimeException(e); }
    }
}
