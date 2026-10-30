package org.eclipse.ceylon.compiler.typechecker.parser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.antlr.runtime.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;

/** Syntax-only entry point. No compilation context, module resolution, or semantic visitors. */
public final class CeylonParserFacade {
    private CeylonParserFacade() {}

    public static ParseResult parse(Path path) throws IOException {
        return parse(path.toString(), Files.readString(path, StandardCharsets.UTF_8));
    }

    public static ParseResult parse(String sourceName, String source) {
        Objects.requireNonNull(sourceName);
        var input = new ANTLRStringStream(Objects.requireNonNull(source));
        input.name = sourceName;
        var lexer = new CeylonLexer(input);
        var tokens = new CommonTokenStream(new CeylonInterpolatingLexer(lexer));
        var parser = new CeylonParser(tokens);
        Tree.CompilationUnit root = null;
        try {
            root = parser.compilationUnit();
        } catch (RecognitionException e) {
            parser.reportError(e);
        }
        tokens.fill();
        var diagnostics = new ArrayList<Diagnostic>();
        Set<Message> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var error : lexer.getErrors()) add(diagnostics, seen, sourceName, error, null);
        for (var error : parser.getErrors()) add(diagnostics, seen, sourceName, error, null);
        if (root != null) root.visit(new Visitor() {
            @Override public void handleException(Exception e, Node node) {
                throw new IllegalStateException("Failed to collect grammar diagnostics", e);
            }
            @Override public void visitAny(Node node) {
                for (var message : node.getErrors()) add(diagnostics, seen, sourceName, message, node);
                super.visitAny(node);
            }
        });
        diagnostics.sort(Comparator.comparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column));
        return new ParseResult(root, diagnostics);
    }

    private static void add(List<Diagnostic> diagnostics, Set<Message> seen, String name, Message message, Node node) {
        if (!seen.add(message)) return;
        int line = Math.max(0, message.getLine());
        int column = 0;
        Diagnostic.Origin origin;
        if (message instanceof RecognitionError error) {
            origin = error instanceof LexError ? Diagnostic.Origin.LEXER : Diagnostic.Origin.PARSER;
            if (line > 0 && error.getCharacterInLine() >= 0) column = error.getCharacterInLine() + 1;
        } else {
            origin = Diagnostic.Origin.GRAMMAR;
            if (message instanceof AnalysisMessage analysis) node = analysis.getTreeNode();
            Token token = node == null ? null : node.getToken();
            if (line > 0 && token != null && token.getCharPositionInLine() >= 0) column = token.getCharPositionInLine() + 1;
        }
        diagnostics.add(new Diagnostic(name, message.isWarning() ? Diagnostic.Severity.WARNING : Diagnostic.Severity.ERROR,
                origin, line, column, message.getMessage(), message.getCode()));
    }
}
