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

import java.util.Map;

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
        return "7".equals(version) || "8".equals(version) ? ALIASES.getOrDefault(name, name) : name;
    }
    public static boolean supportedVersion(String version) {
        if (version == null) return true;
        try { int feature = Integer.parseInt(version); return feature >= 7 && feature <= Runtime.version().feature(); }
        catch (NumberFormatException ignored) { return false; }
    }
}
