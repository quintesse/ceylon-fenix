package org.eclipse.ceylon.fenix.cli;

import java.io.File;
import java.nio.file.Path;
import java.util.*;
import org.eclipse.ceylon.common.tool.*;

/** Local path arguments shared by installed JVM tools. */
public abstract class LocalInputsTool extends CeylonBaseTool {
    protected List<String> classPaths = List.of(), modulePaths = List.of();
    @OptionArgument(longName="classpath", argumentName="path")
    @Description("Explicit local JARs or class directories, separated by the platform path separator. Alias: -cp.")
    public void setClassPath(List<String> value) { classPaths = value; }
    @OptionArgument(longName="module-path", shortName='p', argumentName="path")
    @Description("Explicit modular JARs, exploded modules or directories of JARs, separated by the platform path separator.")
    public void setModulePath(List<String> value) { modulePaths = value; }
    protected List<Path> paths(List<String> values) {
        var result = new ArrayList<Path>();
        for (String value : values) for (String part : value.split(java.util.regex.Pattern.quote(File.pathSeparator), -1)) {
            if (part.isEmpty()) throw new IllegalArgumentException("Empty dependency path element");
            result.add(applyCwd(new File(part)).toPath().toAbsolutePath().normalize());
        }
        return result;
    }
}
