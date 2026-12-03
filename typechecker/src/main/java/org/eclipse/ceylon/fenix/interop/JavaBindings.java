package org.eclipse.ceylon.fenix.interop;
import java.nio.file.Path;
import java.util.*;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

/** Invocation-owned identity bindings; mutable maps never escape. */
public final class JavaBindings {
    private final List<Path> roots;
    private final Set<Declaration> owners;
    private final IdentityHashMap<Declaration, JavaStaticTarget> targets;
    JavaBindings(List<Path> roots, Set<Declaration> owners, IdentityHashMap<Declaration, JavaStaticTarget> targets) {
        this.roots = List.copyOf(roots);
        this.owners = Collections.newSetFromMap(new IdentityHashMap<>()); this.owners.addAll(owners);
        this.targets = new IdentityHashMap<>(targets);
    }
    public static JavaBindings empty() { return new JavaBindings(List.of(), Set.of(), new IdentityHashMap<>()); }
    public List<Path> classPath() { return roots; }
    public boolean isOwner(Declaration declaration) { return owners.contains(declaration); }
    public Optional<JavaStaticTarget> staticTarget(Declaration declaration) { return Optional.ofNullable(targets.get(declaration)); }
}
