/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.compiler.typechecker.util;
public final class SourceNames {
    private SourceNames() {}
    public static String capitalize(String str){
        return new StringBuilder().appendCodePoint(Character.toUpperCase(str.codePointAt(0))).append(str.substring(Character.isSurrogate(str.charAt(0)) ? 2 : 1)).toString();
    }
    public static String getJavaBeanName(String name) {
        // See https://github.com/ceylon/ceylon-compiler/issues/340
        // make it lowercase until the first non-uppercase
        
        int[] newName = new int[name.codePointCount(0, name.length())];
        // fill the code point array; String has no getCodePointArray()
        for(int charIndex=0,codePointIndex=0;charIndex<name.length();){
            int c = name.codePointAt(charIndex);
            newName[codePointIndex++] = c;
            charIndex += Character.charCount(c);
        }

        if(is_CONSTANT_CASE(newName))
            return constant_case_toCamelCase(newName);

        for(int i=0;i<newName.length;i++){
            int codepoint = newName[i];
            if(Character.isLowerCase(codepoint) || codepoint == '_'){
                // if we had more than one upper-case, we leave the last uppercase: getURLDecoder -> urlDecoder
                if(i > 1){
                    newName[i-1] = Character.toUpperCase(newName[i-1]);
                }
                break;
            }
            newName[i] = Character.toLowerCase(codepoint);
        }
        return new String(newName, 0, newName.length);
    }
    private static String constant_case_toCamelCase(int[] newName) {
        int j = 0;
        boolean capitaliseNext = false;
        for(int i=0;i<newName.length;i++){
            int codepoint = newName[i];
            if(codepoint == '_'){
                // skip underscore
                capitaliseNext = true;
            }else if(capitaliseNext){
                newName[j++] = codepoint;
                capitaliseNext = false;
            }else{
                newName[j++] = Character.toLowerCase(codepoint);
            }
        }
        return new String(newName, 0, j);
    }
    private static boolean is_CONSTANT_CASE(int[] newName) {
        // reject empty, "U" and "_"
        if(newName.length <= 1)
            return false;
        boolean hasOneUnderscore = false;
        for(int i=0;i<newName.length;i++){
            int codepoint = newName[i];
            if(Character.isLowerCase(codepoint) && codepoint != '_')
                return false;
            if(codepoint == '_')
                hasOneUnderscore = true;
        }
        return hasOneUnderscore;
    }
    public static boolean isInitialLowerCase(String name) {
        return !name.isEmpty() 
            && isLowerCase(name.codePointAt(0));
    }
    public static boolean isLowerCase(int codepoint) {
        return Character.isLowerCase(codepoint) 
            || codepoint == '_';
    }
}
