package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/** Installs the bridge for source-built slices that retain their own iteration ABI. */
final class UpstreamSpans {
    static final String OWNER = "org.eclipse.ceylon.fenix.runtime.UpstreamSpans";
    private static final String SOURCE = "/org/eclipse/ceylon/fenix/jvm/library/runtime/UpstreamSpans.java";

    private UpstreamSpans() {}

    static void emit(Map<String, String> generated) throws IOException {
        try (var input = Objects.requireNonNull(UpstreamSpans.class.getResourceAsStream(SOURCE), SOURCE)) {
            var source = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("@LANGUAGE_SHA@", LanguageRuntime.UPSTREAM_LANGUAGE_SHA)
                    .replace("@COMMON_SHA@", LanguageRuntime.UPSTREAM_COMMON_SHA)
                    .replace("@MODEL_SHA@", LanguageRuntime.UPSTREAM_MODEL_SHA);
            generated.put(OWNER.replace('.', '/') + ".java", source);
        }
    }
}
