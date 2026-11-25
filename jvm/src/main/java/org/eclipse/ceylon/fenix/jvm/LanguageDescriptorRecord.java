package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageDescriptors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageDescriptors.Annotation;

/** Writes the UTF-8 properties record carried by the descriptor-bearing runtime. */
final class LanguageDescriptorRecord {
    static final String PATH = "META-INF/ceylon-fenix/language-descriptors.properties";

    private final StringBuilder text = new StringBuilder();

    static byte[] encode(VerifiedLanguageDescriptors descriptors) {
        var out = new LanguageDescriptorRecord();
        out.property("format", "1");
        var module = descriptors.module();
        out.property("module.name", module.name());
        out.property("module.version", module.version());
        out.property("module.namespace", module.namespace());
        out.property("module.group", module.group());
        out.annotations("module", module.annotations());
        var dependency = module.jvmImport();
        out.property("import.name", dependency.name());
        out.property("import.declaredVersion", dependency.declaredVersion());
        out.property("import.systemModule", dependency.systemModule());
        out.annotations("import", dependency.annotations());
        out.property("package.count", Integer.toString(descriptors.packages().size()));
        for (int i = 0; i < descriptors.packages().size(); i++) {
            var pkg = descriptors.packages().get(i);
            var key = "package." + i;
            out.property(key + ".name", pkg.name());
            out.property(key + ".shared", Boolean.toString(pkg.shared()));
            out.annotations(key, pkg.annotations());
        }
        return out.text.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void annotations(String owner, List<Annotation> annotations) {
        for (var annotation : annotations) {
            var key = owner + ".annotation." + annotation.name();
            var arguments = annotation.arguments();
            property(key + ".count", Integer.toString(arguments.size()));
            for (int i = 0; i < arguments.size(); i++) property(key + "." + i, arguments.get(i));
        }
    }

    private void property(String key, String value) {
        text.append(key).append('=');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '\\' -> text.append("\\\\");
                case '\n' -> text.append("\\n");
                case '\r' -> text.append("\\r");
                case '\t' -> text.append("\\t");
                case '\f' -> text.append("\\f");
                case ' ' -> text.append(i == 0 ? "\\ " : " ");
                default -> text.append(ch);
            }
        }
        text.append('\n');
    }
}
