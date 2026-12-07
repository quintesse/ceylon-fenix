/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.compiler.java.runtime.tools;

import org.eclipse.ceylon.compiler.java.runtime.tools.impl.JavaCompilerImpl;

/** Public entry point for embedding the Fenix JVM compiler; no repository services. */
public final class CeylonToolProvider {
    private CeylonToolProvider() {}
    public static Compiler getCompiler() { return getCompiler(Backend.Java); }
    public static Compiler getCompiler(Backend backend) {
        if (backend != Backend.Java) throw new IllegalArgumentException("Unsupported backend: " + backend);
        return new JavaCompilerImpl();
    }
}
