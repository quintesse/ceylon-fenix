/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.compiler.typechecker.treegen;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.PrintStream;
import org.antlr.runtime.*;

/** Build-only generator; recovered input errors are fatal. */
public final class Generate {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Expected node-definition file and output root");
        Path output = Path.of(args[1], "org/eclipse/ceylon/compiler/typechecker/tree");
        Files.createDirectories(output);
        try (var input = Files.newInputStream(Path.of(args[0]));
             var stream = new PrintStream(Files.newOutputStream(output.resolve("Tree.java")), false, StandardCharsets.UTF_8)) {
            int[] lexerErrors = {0};
            var lexer = new TreegenLexer(new ANTLRInputStream(input, "UTF-8")) {
                @Override public void displayRecognitionError(String[] names, RecognitionException e) {
                    lexerErrors[0]++;
                    super.displayRecognitionError(names, e);
                }
            };
            var tokens = new CommonTokenStream(lexer);
            var parser = new TreegenParser(tokens);
            Util.out = stream;
            parser.nodeList();
            tokens.fill();
            if (lexerErrors[0] != 0 || parser.getNumberOfSyntaxErrors() != 0)
                throw new IllegalArgumentException("Invalid node definitions: " + args[0]);
            if (stream.checkError()) throw new java.io.IOException("Could not write generated Tree");
        }
        try (var input = Files.newInputStream(Path.of(args[0]));
             var stream = new PrintStream(Files.newOutputStream(output.resolve("Walker.java")), false, StandardCharsets.UTF_8)) {
            int[] lexerErrors = {0};
            var lexer = new WalkergenLexer(new ANTLRInputStream(input, "UTF-8")) {
                @Override public void displayRecognitionError(String[] names, RecognitionException e) {
                    lexerErrors[0]++;
                    super.displayRecognitionError(names, e);
                }
            };
            var tokens = new CommonTokenStream(lexer);
            var parser = new WalkergenParser(tokens);
            Util.out = stream;
            parser.nodeList();
            tokens.fill();
            if (lexerErrors[0] != 0 || parser.getNumberOfSyntaxErrors() != 0)
                throw new IllegalArgumentException("Invalid node definitions: " + args[0]);
            if (stream.checkError()) throw new java.io.IOException("Could not write generated Walker");
        }
        try (var input = Files.newInputStream(Path.of(args[0]));
             var stream = new PrintStream(Files.newOutputStream(output.resolve("Visitor.java")), false, StandardCharsets.UTF_8)) {
            int[] lexerErrors = {0};
            var lexer = new VisitorgenLexer(new ANTLRInputStream(input, "UTF-8")) {
                @Override public void displayRecognitionError(String[] names, RecognitionException e) {
                    lexerErrors[0]++;
                    super.displayRecognitionError(names, e);
                }
            };
            var tokens = new CommonTokenStream(lexer);
            var parser = new VisitorgenParser(tokens);
            Util.out = stream;
            parser.nodeList();
            tokens.fill();
            if (lexerErrors[0] != 0 || parser.getNumberOfSyntaxErrors() != 0)
                throw new IllegalArgumentException("Invalid node definitions: " + args[0]);
            if (stream.checkError()) throw new java.io.IOException("Could not write generated Visitor");
        }
        try (var input = Files.newInputStream(Path.of(args[0]));
             var stream = new PrintStream(Files.newOutputStream(output.resolve("VisitorAdaptor.java")), false, StandardCharsets.UTF_8)) {
            int[] lexerErrors = {0};
            var lexer = new VisitorAdaptorgenLexer(new ANTLRInputStream(input, "UTF-8")) {
                @Override public void displayRecognitionError(String[] names, RecognitionException e) {
                    lexerErrors[0]++;
                    super.displayRecognitionError(names, e);
                }
            };
            var tokens = new CommonTokenStream(lexer);
            var parser = new VisitorAdaptorgenParser(tokens);
            Util.out = stream;
            parser.nodeList();
            tokens.fill();
            if (lexerErrors[0] != 0 || parser.getNumberOfSyntaxErrors() != 0)
                throw new IllegalArgumentException("Invalid node definitions: " + args[0]);
            if (stream.checkError()) throw new java.io.IOException("Could not write generated VisitorAdaptor");
        }
        try (var input = Files.newInputStream(Path.of(args[0]));
             var stream = new PrintStream(Files.newOutputStream(output.resolve("Validator.java")), false, StandardCharsets.UTF_8)) {
            int[] lexerErrors = {0};
            var lexer = new ValidatorgenLexer(new ANTLRInputStream(input, "UTF-8")) {
                @Override public void displayRecognitionError(String[] names, RecognitionException e) {
                    lexerErrors[0]++;
                    super.displayRecognitionError(names, e);
                }
            };
            var tokens = new CommonTokenStream(lexer);
            var parser = new ValidatorgenParser(tokens);
            Util.out = stream;
            parser.nodeList();
            tokens.fill();
            if (lexerErrors[0] != 0 || parser.getNumberOfSyntaxErrors() != 0)
                throw new IllegalArgumentException("Invalid node definitions: " + args[0]);
            if (stream.checkError()) throw new java.io.IOException("Could not write generated Validator");
        }
    }
}
