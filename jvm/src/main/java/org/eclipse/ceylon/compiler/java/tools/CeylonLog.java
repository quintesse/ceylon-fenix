package org.eclipse.ceylon.compiler.java.tools;

import java.util.ArrayList;
import java.util.List;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.fenix.javatree.Context;
import org.eclipse.ceylon.fenix.javatree.Position;

/** Fenix: compilation-local diagnostics retained for the Java source pipeline. */
public final class CeylonLog {
    public record Error(JavaFileObject source, int position, String key, List<Object> arguments) {}
    private final List<Error> errors = new ArrayList<>();
    private JavaFileObject source;

    public static CeylonLog instance(Context context) {
        CeylonLog log = context.get(CeylonLog.class);
        if (log == null) { log = new CeylonLog(); context.put(CeylonLog.class, log); }
        return log;
    }
    public JavaFileObject useSource(JavaFileObject source) {
        JavaFileObject previous = this.source;
        this.source = source;
        return previous;
    }
    public void error(String key, Object... args) { error(Position.NOPOS, key, args); }
    public void error(int position, String key, Object... args) {
        errors.add(new Error(source, position, key, java.util.Arrays.asList(args.clone())));
    }
    public List<Error> errors() { return List.copyOf(errors); }
}
