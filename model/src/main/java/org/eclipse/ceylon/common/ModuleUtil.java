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
    /** Fenix: injective Java-source name for module-import annotation carriers. */
    public static String importAnnotationFieldName(String name) {
        String legacy = name.replace('.', '$');
        boolean legal = !legacy.isEmpty() && Character.isJavaIdentifierStart(legacy.codePointAt(0));
        for (int i = 0; legal && i < legacy.length();) {
            int cp = legacy.codePointAt(i);
            legal = Character.isJavaIdentifierPart(cp);
            i += Character.charCount(cp);
        }
        // Encode single-segment names too, avoiding Java keywords and reserved names.
        if (legal && name.indexOf('$') < 0 && name.indexOf('.') >= 0) return legacy;
        StringBuilder encoded = new StringBuilder("$fenix$import$");
        for (int i = 0; i < name.length(); i++) {
            String hex = Integer.toHexString(name.charAt(i));
            encoded.append("0000", 0, 4 - hex.length()).append(hex);
        }
        return encoded.toString();
    }

    public static String[] getMavenCoordinates(String moduleName){
        String groupId;
        String artifactId;
        String classifier;
        int lastColon = moduleName.lastIndexOf(":");
        if (lastColon == -1) {
            int lastDot = moduleName.lastIndexOf(".");
            if (lastDot == -1) {
                groupId = artifactId = moduleName;
            }
            else {
                groupId = moduleName.substring(0, lastDot);
                artifactId = moduleName.substring(lastDot+1);
            }
            classifier = null;
        }
        else {
            int secondLastColon = moduleName.substring(0, lastColon).lastIndexOf(":");
            if (secondLastColon == -1) {
                groupId = moduleName.substring(0, lastColon);
                artifactId = moduleName.substring(lastColon+1);
                classifier = null;
            }
            else {
                groupId = moduleName.substring(0, secondLastColon);
                artifactId = moduleName.substring(secondLastColon+1, lastColon);
                classifier = moduleName.substring(lastColon);
            }
        }
        return new String[]{groupId, artifactId, classifier};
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
