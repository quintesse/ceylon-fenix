/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.common;

import java.util.regex.Pattern;

/** Fenix: module identity and metadata syntax only; filesystem/repository helpers omitted. */
public class ModuleUtil {
    private static final Pattern moduleIdPattern = Pattern.compile("[\\p{IsLowercase}_][\\p{IsAlphabetic}\\p{IsDigit}_]*");
    public static String toCeylonModuleName(String name){
        return getModuleNameFromUri(name).replace(':', '.');
    }
    public static boolean isMavenModule(String name){
        return name != null && name.indexOf(':') != -1;
    }
    public static String getModuleNameFromUri(String uri) {
        int p = uri.indexOf(':');
        if (p > 0) {
            String prefix = uri.substring(0, p);
            if (validNamespace(prefix)) {
                return uri.substring(p + 1);
            } else {
                // Prefix is invalid so it's considered a maven import
                return uri;
            }
        } else {
            return uri;
        }
    }
    public static boolean validNamespace(String namespace) {
        return namespace == null 
            || moduleIdPattern.matcher(namespace).matches();
    }
    public static boolean supportsImportsWithNamespaces(int majorBinVer, int minorBinVer) {
        return (majorBinVer > Versions.V1_3_0_JVM_BINARY_MAJOR_VERSION
            || (majorBinVer == Versions.V1_3_0_JVM_BINARY_MAJOR_VERSION
            && minorBinVer >= Versions.V1_3_0_JVM_BINARY_MINOR_VERSION));
    }
}
