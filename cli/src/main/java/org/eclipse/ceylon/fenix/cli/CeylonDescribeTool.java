package org.eclipse.ceylon.fenix.cli;

import java.io.File;
import java.nio.charset.Charset;
import java.util.*;
import org.eclipse.ceylon.common.tool.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.ModuleDescriptors;

@Summary("Describes module declarations without typechecking or resolving imports")
@Description("Read module descriptors from local files or source trees. Print names, versions, Maven coordinates, "
        + "native backends and imports with shared/optional flags and Ceylon-name/coordinate spelling. "
        + "The public ModuleDescriptors Java API returns the same immutable data.")
public final class CeylonDescribeTool extends CeylonBaseTool {
    private List<File> source = List.of(new File("source"));
    private List<File> operands = List.of();
    private String encoding = "UTF-8";
    private boolean json;
    @OptionArgument(argumentName="directory")
    @Description("Source roots to scan when no file/directory operands are given. Default: source.")
    public void setSource(List<File> value) { source = value; }
    @OptionArgument(argumentName="charset")
    @Description("Descriptor encoding. Default: UTF-8.")
    public void setEncoding(String value) { encoding = value; }
    @Option @Description("Print a JSON array, with stable field and descriptor ordering.")
    public void setJson(boolean value) { json = value; }
    @Argument(argumentName="descriptor-or-directory", multiplicity="*")
    public void setOperands(List<File> value) { operands = value; }
    @Override public void run() throws Exception {
        var inputs = applyCwd(operands.isEmpty() ? source : operands).stream().map(File::toPath).toList();
        var descriptions = ModuleDescriptors.scan(inputs, Charset.forName(encoding));
        if (json) {
            System.out.println("[" + String.join(",", descriptions.stream().map(CeylonDescribeTool::json).toList()) + "]");
        } else for (var module : descriptions) {
            System.out.println("module " + module.name() + "/" + module.version() + " (" + module.coordinates() + ")" + backends(module.nativeBackends()));
            for (var dependency : module.imports())
                System.out.println("  " + (dependency.shared() ? "shared " : "") + (dependency.optional() ? "optional " : "")
                        + "import " + dependency.name() + "/" + dependency.version() + " ["
                        + dependency.kind().name().toLowerCase(Locale.ROOT) + "]" + backends(dependency.nativeBackends()));
        }
    }
    private static String backends(List<String> value) { return value.isEmpty() ? "" : " native(" + String.join(",", value) + ")"; }
    private static String json(ModuleDescriptors.Description module) {
        return "{\"name\":" + quote(module.name()) + ",\"version\":" + quote(module.version())
                + ",\"groupId\":" + quote(module.groupId()) + ",\"artifactId\":" + quote(module.artifactId())
                + ",\"nativeBackends\":" + array(module.nativeBackends()) + ",\"imports\":["
                + String.join(",", module.imports().stream().map(i -> "{\"name\":" + quote(i.name()) + ",\"version\":" + quote(i.version())
                    + ",\"kind\":" + quote(i.kind().name().toLowerCase(Locale.ROOT)) + ",\"shared\":" + i.shared()
                    + ",\"optional\":" + i.optional() + ",\"nativeBackends\":" + array(i.nativeBackends()) + "}").toList()) + "]}";
    }
    private static String array(List<String> values) { return "[" + String.join(",", values.stream().map(CeylonDescribeTool::quote).toList()) + "]"; }
    private static String quote(String value) {
        var result = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') result.append('\\').append(c);
            else if (c < 32 || Character.isSurrogate(c)) result.append(String.format(Locale.ROOT, "\\u%04x", (int)c));
            else result.append(c);
        }
        return result.append('"').toString();
    }
}
