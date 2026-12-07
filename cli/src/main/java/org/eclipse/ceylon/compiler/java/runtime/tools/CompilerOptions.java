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

import java.io.File;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

/** Invocation-local JVM compilation settings. All dependencies are explicit local inputs.
 * Repository, fetching, JavaScript and forked-javac settings have been removed.
 */
public class CompilerOptions {
    private List<String> modules = new ArrayList<>();
    private List<File> files = new ArrayList<>();
    private List<File> sourcePath = new ArrayList<>();
    private List<File> classPath = new ArrayList<>();
    private List<File> modulePath = new ArrayList<>();
    private File outputDirectory = new File("modules");
    private File workingDirectory = new File(".");
    private File runtimeDirectory;
    private String encoding = "UTF-8";
    private Writer outWriter;

    public List<String> getModules() { return modules; }
    public void setModules(List<String> value) { modules = new ArrayList<>(value); }
    public void addModule(String value) { modules.add(value); }
    public List<File> getFiles() { return files; }
    public void setFiles(List<File> value) { files = new ArrayList<>(value); }
    public void addFile(File value) { files.add(value); }
    public List<File> getSourcePath() { return sourcePath; }
    public void setSourcePath(List<File> value) { sourcePath = new ArrayList<>(value); }
    public void addSourcePath(File value) { sourcePath.add(value); }
    public List<File> getClassPath() { return classPath; }
    public void setClassPath(List<File> value) { classPath = new ArrayList<>(value); }
    public void addClassPath(File value) { classPath.add(value); }
    public List<File> getModulePath() { return modulePath; }
    public void setModulePath(List<File> value) { modulePath = new ArrayList<>(value); }
    public void addModulePath(File value) { modulePath.add(value); }
    public File getOutputDirectory() { return outputDirectory; }
    public void setOutputDirectory(File value) { outputDirectory = value; }
    public File getWorkingDirectory() { return workingDirectory; }
    public void setWorkingDirectory(File value) { workingDirectory = value; }
    /** Null uses the installed distribution's runtime. Hosts may supply a runtime directory. */
    public File getRuntimeDirectory() { return runtimeDirectory; }
    public void setRuntimeDirectory(File value) { runtimeDirectory = value; }
    public String getEncoding() { return encoding; }
    public void setEncoding(String value) { encoding = value; }
    public Writer getOutWriter() { return outWriter; }
    public void setOutWriter(Writer value) { outWriter = value; }
}
