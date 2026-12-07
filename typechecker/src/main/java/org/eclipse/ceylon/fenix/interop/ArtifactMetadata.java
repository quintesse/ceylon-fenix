package org.eclipse.ceylon.fenix.interop;

import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.model.loader.LocalArtifactMetadata;

/** Compiler view of the artifact facts shared with runtime discovery. */
public record ArtifactMetadata(List<JavaDependencyInputs.ModuleIdentity> identities,
                               List<JavaDependencyInputs.ModuleIdentity> ceylonModules,
                               ModuleDescriptor descriptor, List<Requirement> requirements) {
    public ArtifactMetadata {
        identities = List.copyOf(identities); ceylonModules = List.copyOf(ceylonModules);
        requirements = List.copyOf(requirements);
    }
    public record Requirement(String name, String version, boolean shared, boolean optional) {}
    public static String normalize(String name) { return LocalArtifactMetadata.normalize(name); }
    static ArtifactMetadata read(Path root, JavaDependencyInputs.ModuleIdentity supplied) throws IOException {
        var facts = LocalArtifactMetadata.read(root, supplied == null ? null
                : new LocalArtifactMetadata.Identity(supplied.name(), supplied.version()));
        return new ArtifactMetadata(facts.identities().stream().map(ArtifactMetadata::identity).toList(),
                facts.ceylonModules().stream().map(ArtifactMetadata::identity).toList(), facts.descriptor(),
                facts.requirements().stream().map(r -> new Requirement(r.name(), r.version(), r.shared(), r.optional())).toList());
    }
    private static JavaDependencyInputs.ModuleIdentity identity(LocalArtifactMetadata.Identity value) {
        return new JavaDependencyInputs.ModuleIdentity(value.name(), value.version());
    }
}
