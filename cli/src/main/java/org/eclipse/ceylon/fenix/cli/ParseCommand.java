package org.eclipse.ceylon.fenix.cli;

import java.io.IOException;
import java.io.PrintStream;
import java.io.StringWriter;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.util.PrintVisitor;

public final class ParseCommand {
    private static final String USAGE = "Usage: java --class-path \"cli/build/parser/lib/*\" cli/parse.java [--ast] <file.ceylon>\n"
            + "  --ast  Print a human-readable syntax tree (including recovered trees); not a stable serialization format.\n"
            + "  --help Show this help.";
    private ParseCommand() {}
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && args[0].equals("--help")) { out.println(USAGE); return 0; }
        boolean ast = args.length == 2 && args[0].equals("--ast");
        int fileIndex = ast ? 1 : 0;
        if ((!ast && args.length != 1) || args[fileIndex].startsWith("--")) { err.println(USAGE); return 2; }
        String file = args[fileIndex];
        try {
            var result = CeylonParserFacade.parse(Path.of(file));
            for (var d : result.diagnostics()) {
                err.printf("%s:%s:%s: %s: %s%n", escape(d.sourceName()), position(d.line()), position(d.column()),
                        d.severity().name().toLowerCase(Locale.ROOT), escape(d.message()));
            }
            if (ast && result.compilationUnit() != null) {
                var tree = new StringWriter();
                result.compilationUnit().visit(new PrintVisitor(tree, false) {
                    @Override public void handleException(Exception e, Node node) {
                        throw new IllegalStateException("Failed to print syntax tree", e);
                    }
                });
                out.print(tree.toString());
            }
            if (!result.successful()) return 1;
            out.println("Parsed " + escape(file) + " successfully (syntax only).");
            return 0;
        } catch (IOException | InvalidPathException e) {
            err.println("Cannot read input " + escape(file) + ": " + escape(e.toString()));
            return 2;
        } catch (Exception e) {
            err.println("Internal parser failure: " + escape(e.toString()));
            e.printStackTrace(err);
            return 3;
        }
    }
    static String position(int value) { return value == 0 ? "?" : Integer.toString(value); }
    static String escape(String text) {
        var result = new StringBuilder();
        text.codePoints().forEach(c -> {
            if (Character.isISOControl(c) || c == 0x2028 || c == 0x2029)
                result.append(String.format("\\u%04x", c));
            else result.appendCodePoint(c);
        });
        return result.toString();
    }
}
