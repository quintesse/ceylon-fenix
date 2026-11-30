package org.eclipse.ceylon.fenix.runtime;

import ceylon.language.Character;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.OverflowException;
import ceylon.language.finished_;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.SecureClassLoader;
import java.security.cert.Certificate;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.zip.ZipInputStream;

public final class UpstreamSpans {
    private static final String[] NAMES = {
            "ceylon.language-1.3.4-SNAPSHOT.jar", "org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar",
            "org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"
    };
    private static final String[] DIGESTS = {"@LANGUAGE_SHA@", "@COMMON_SHA@", "@MODEL_SHA@"};

    private UpstreamSpans() {}

    public static Iterable<Character, Void> characters(int first, int last) {
        var upstream = Bootstrap.ABI;
        try {
            var range = upstream.span.invoke(upstream.characterType,
                    upstream.box.invoke(first), upstream.box.invoke(last));
            return () -> upstream.iterator(range);
        } catch (Throwable failure) {
            throw upstream.translate(failure);
        }
    }

    private static final class Bootstrap {
        private static final Abi ABI = open();

        private static Abi open() {
            var configured = System.getenv("FENIX_BOOTSTRAP_LIB");
            if (configured == null || configured.isBlank())
                throw new IllegalStateException("Set FENIX_BOOTSTRAP_LIB to the supplied upstream bootstrap JAR directory");
            try {
                return new Abi(new SpanLoader(Path.of(configured).toRealPath()));
            } catch (java.lang.Exception failure) {
                throw new IllegalStateException("Cannot link the verified upstream Character span", failure);
            }
        }
    }

    // These archives share package names with the containing slice. Pin and retain their
    // class bytes under the platform parent, with their supplied locations as code sources.
    private static final class SpanLoader extends SecureClassLoader {
        private final HashMap<String, byte[]> classes = new HashMap<>();
        private final HashMap<String, CodeSource> origins = new HashMap<>();

        private SpanLoader(Path directory) throws java.security.NoSuchAlgorithmException, IOException {
            super("fenix-upstream-spans", ClassLoader.getPlatformClassLoader());
            var digest = MessageDigest.getInstance("SHA-256");
            for (int index = 0; index < NAMES.length; index++) {
                var jar = directory.resolve(NAMES[index]);
                var raw = Files.readAllBytes(jar);
                if (!HexFormat.of().formatHex(digest.digest(raw)).equals(DIGESTS[index]))
                    throw new IOException("Upstream bootstrap fingerprint mismatch: " + NAMES[index]);
                var origin = new CodeSource(jar.toUri().toURL(), (Certificate[]) null);
                try (var archive = new ZipInputStream(new ByteArrayInputStream(raw))) {
                    for (var entry = archive.getNextEntry(); entry != null; entry = archive.getNextEntry()) {
                        var file = entry.getName();
                        if (!file.endsWith(".class") || file.startsWith("META-INF/")) continue;
                        var name = file.substring(0, file.length() - ".class".length()).replace('/', '.');
                        if (classes.putIfAbsent(name, archive.readAllBytes()) != null)
                            throw new IOException("Duplicate upstream bootstrap class: " + name);
                        origins.put(name, origin);
                    }
                }
            }
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            var bytes = classes.remove(name);
            if (bytes == null) throw new ClassNotFoundException(name);
            return defineClass(name, bytes, 0, bytes.length, origins.remove(name));
        }
    }

    private static final class Abi {
        private final Object characterType;
        private final Object finished;
        private final Class<?> overflow;
        private final MethodHandle box;
        private final MethodHandle span;
        private final MethodHandle open;
        private final MethodHandle next;
        private final MethodHandle codePoint;

        private Abi(SpanLoader loader) throws ReflectiveOperationException {
            var lookup = MethodHandles.publicLookup();
            var character = loader.loadClass("ceylon.language.Character");
            var enumerable = loader.loadClass("ceylon.language.Enumerable");
            var range = loader.loadClass("ceylon.language.Range");
            var iterable = loader.loadClass("ceylon.language.Iterable");
            var iterator = loader.loadClass("ceylon.language.Iterator");
            var descriptor = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor");
            overflow = loader.loadClass("ceylon.language.OverflowException");
            characterType = character.getField("$TypeDescriptor$").get(null);
            finished = loader.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
            box = lookup.findStatic(character, "instance", MethodType.methodType(character, int.class));
            span = lookup.findStatic(loader.loadClass("ceylon.language.span_"), "span",
                    MethodType.methodType(range, descriptor, enumerable, enumerable));
            open = lookup.findVirtual(iterable, "iterator", MethodType.methodType(iterator));
            next = lookup.findVirtual(iterator, "next", MethodType.methodType(Object.class));
            codePoint = lookup.findVirtual(character, "intValue", MethodType.methodType(int.class));
        }

        private Iterator<Character> iterator(Object range) {
            try {
                var cursor = open.invoke(range);
                return () -> pull(cursor);
            } catch (Throwable failure) {
                throw translate(failure);
            }
        }

        private Object pull(Object cursor) {
            try {
                var item = next.invoke(cursor);
                return item == finished ? finished_.get_() : Character.instance((int) codePoint.invoke(item));
            } catch (Throwable failure) {
                throw translate(failure);
            }
        }

        private RuntimeException translate(Throwable failure) {
            if (overflow.isInstance(failure)) return new OverflowException(failure.getMessage());
            if (failure instanceof RuntimeException runtime) return runtime;
            if (failure instanceof Error error) throw error;
            return new IllegalStateException("Upstream Character span invocation failed", failure);
        }
    }
}
