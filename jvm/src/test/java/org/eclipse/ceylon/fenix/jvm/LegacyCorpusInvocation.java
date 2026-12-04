package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.*;
import java.nio.file.*;

/** Fresh-process equivalent of CompilerTests.run: invoke a function or construct a class. */
public final class LegacyCorpusInvocation {
    public static void main(String[] args) throws Throwable {
        try {
            String entry = args[0], name = entry.substring(entry.lastIndexOf('.') + 1);
            Object result;
            if (Character.isLowerCase(name.codePointAt(0))) {
                Class<?> owner = Class.forName(entry + "_");
                String method = name.equals("main") || name.equals("finalize") ? "$" + name : name;
                Method m = owner.getDeclaredMethod(method); m.setAccessible(true); result = m.invoke(null);
            } else {
                Constructor<?> constructor = Class.forName(entry).getDeclaredConstructor();
                constructor.setAccessible(true); result = constructor.newInstance();
            }
            Files.writeString(Path.of(args[1]), String.valueOf(result));
        } catch (InvocationTargetException e) { throw e.getCause(); }
    }
}
