package org.eclipse.ceylon.fenix.interop;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Request;

/** Detached JDK signatures used by the descriptor-aware language frontend. */
public final class PlatformJavaGenericMembers {
    public sealed interface TypeRef permits Scalar, OwnerParameter, Applied {}
    public enum Scalar implements TypeRef { VOID, BOOLEAN, INT, OBJECT }
    public record OwnerParameter(int index) implements TypeRef {}
    public record Applied(String owner, List<TypeRef> arguments) implements TypeRef {
        public Applied { arguments = List.copyOf(arguments); }
    }
    public record Owner(String name, boolean isInterface, List<String> parameters, List<Applied> parents) {
        public Owner {
            parameters = List.copyOf(parameters);
            parents = List.copyOf(parents);
        }
    }
    public record Callable(Member member, List<TypeRef> parameters, TypeRef result) {
        public Callable { parameters = List.copyOf(parameters); }
        public boolean constructor() { return member.key().name().equals("<init>"); }
    }
    public record Surface(Map<Key, Member> staticMembers, List<Owner> owners, List<Callable> callables) {
        public Surface {
            staticMembers = Map.copyOf(staticMembers);
            owners = List.copyOf(owners);
            callables = List.copyOf(callables);
        }
    }

    private static final String THREAD_LOCAL = "java.lang.ThreadLocal";
    private static final String HASH_MAP = "java.util.HashMap";
    private static final String ARRAY_DEQUE = "java.util.ArrayDeque";
    private static final String DEQUE = "java.util.Deque";
    private static final String ITERATOR = "java.util.Iterator";
    private static final String COLLECTION = "java.util.Collection";
    private static final String SET = "java.util.Set";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final List<Key> MEMBERS = List.of(
            new Key(THREAD_LOCAL, "<init>", "()V"),
            new Key(THREAD_LOCAL, "get", "()" + OBJECT),
            new Key(THREAD_LOCAL, "set", "(" + OBJECT + ")V"),
            new Key(THREAD_LOCAL, "remove", "()V"),
            new Key(HASH_MAP, "<init>", "()V"),
            new Key(HASH_MAP, "get", "(" + OBJECT + ")" + OBJECT),
            new Key(HASH_MAP, "put", "(" + OBJECT + OBJECT + ")" + OBJECT),
            new Key(HASH_MAP, "containsKey", "(" + OBJECT + ")Z"),
            new Key(HASH_MAP, "size", "()I"),
            new Key(HASH_MAP, "values", "()Ljava/util/Collection;"),
            new Key(HASH_MAP, "keySet", "()Ljava/util/Set;"),
            new Key(ARRAY_DEQUE, "<init>", "()V"),
            new Key(DEQUE, "addFirst", "(" + OBJECT + ")V"),
            new Key(DEQUE, "addLast", "(" + OBJECT + ")V"),
            new Key(DEQUE, "pollFirst", "()" + OBJECT),
            new Key(DEQUE, "isEmpty", "()Z"),
            new Key(ITERATOR, "hasNext", "()Z"),
            new Key(ITERATOR, "next", "()" + OBJECT),
            new Key(COLLECTION, "iterator", "()Ljava/util/Iterator;"),
            new Key(SET, "iterator", "()Ljava/util/Iterator;"));

    private PlatformJavaGenericMembers() {}

    public static Surface resolve(List<Request> staticRequests) throws IOException {
        return JavaSymbolReader.analyze(List.of(), (task, diagnostics) -> {
            PlatformJavaMembers.requireSymbols(diagnostics);
            var elements = task.getElements();
            var types = task.getTypes();
            var symbols = new LinkedHashMap<String, TypeElement>();
            var javaBase = elements.getModuleElement("java.base");
            for (var name : MEMBERS.stream().map(Key::owner).distinct().toList()) {
                var owner = elements.getTypeElement(javaBase, name);
                if (owner == null || !elements.getBinaryName(owner).contentEquals(name)
                        || owner.getNestingKind() != NestingKind.TOP_LEVEL
                        || !owner.getModifiers().contains(Modifier.PUBLIC)
                        || owner.getKind() != ElementKind.CLASS && owner.getKind() != ElementKind.INTERFACE)
                    throw new IllegalStateException("Invalid java.base generic owner " + name);
                symbols.put(name, owner);
            }
            var owners = new ArrayList<Owner>();
            for (var entry : symbols.entrySet()) {
                var owner = entry.getValue();
                var object = elements.getTypeElement(javaBase, "java.lang.Object");
                var parameters = owner.getTypeParameters();
                if (parameters.isEmpty() || parameters.stream().anyMatch(parameter ->
                        parameter.getBounds().size() != 1
                                || !types.isSameType(parameter.getBounds().getFirst(), object.asType())))
                    throw new IllegalStateException("Unsupported java.base type parameters on " + entry.getKey());
                var parents = types.directSupertypes(owner.asType()).stream()
                        .filter(parent -> parent instanceof DeclaredType declared && symbols.containsValue(declared.asElement()))
                        .map(parent -> (Applied) detach(parent, owner, symbols)).toList();
                owners.add(new Owner(entry.getKey(), owner.getKind().isInterface(),
                        parameters.stream().map(parameter -> parameter.getSimpleName().toString()).toList(), parents));
            }
            var members = MEMBERS.stream().map(key -> readMember(key, symbols, elements, types)).toList();
            return new Surface(PlatformJavaMembers.resolveRequests(staticRequests, elements, types), owners, members);
        });
    }

    private static Callable readMember(Key key, Map<String, TypeElement> symbols, Elements elements, Types types) {
        var owner = symbols.get(key.owner());
        boolean constructor = key.name().equals("<init>");
        var candidates = constructor ? owner.getEnclosedElements() : elements.getAllMembers(owner);
        var matches = candidates.stream().filter(ExecutableElement.class::isInstance)
                .map(ExecutableElement.class::cast)
                .filter(element -> element.getKind() == (constructor ? ElementKind.CONSTRUCTOR : ElementKind.METHOD)
                        && element.getSimpleName().contentEquals(key.name())
                        && element.getModifiers().contains(Modifier.PUBLIC)
                        && !element.getModifiers().contains(Modifier.STATIC)
                        && element.getTypeParameters().isEmpty() && !element.isVarArgs()
                        && element.getThrownTypes().isEmpty()
                        && JavaSymbolReader.descriptor(element, types, elements).equals(key.descriptor())).toList();
        if (matches.size() != 1 || constructor && owner.getModifiers().contains(Modifier.ABSTRACT))
            throw new IllegalStateException("Missing or ambiguous java.base generic member " + key);
        var method = matches.getFirst();
        var receiverSignature = (ExecutableType) types.asMemberOf((DeclaredType) owner.asType(), method);
        var parameterTypes = receiverSignature.getParameterTypes();
        var resultType = receiverSignature.getReturnType();
        var declaring = elements.getBinaryName((TypeElement) method.getEnclosingElement()).toString();
        boolean bean = key.owner().equals(DEQUE) && key.name().equals("isEmpty") && declaring.equals(COLLECTION);
        if (key.name().equals("isEmpty") && !bean)
            throw new IllegalStateException("Unexpected declaring owner of " + key);
        var member = new Member(key, bean ? "empty" : key.name(), false, false, bean,
                parameterTypes.stream().map(type -> JavaSymbolReader.descriptor(type, types, elements)).toList(),
                JavaSymbolReader.descriptor(resultType, types, elements), List.of(), declaring);
        return new Callable(member, parameterTypes.stream().map(type -> detach(type, owner, symbols)).toList(),
                detach(resultType, owner, symbols));
    }

    private static TypeRef detach(TypeMirror type, TypeElement receiver, Map<String, TypeElement> symbols) {
        return switch (type.getKind()) {
            case VOID -> Scalar.VOID;
            case BOOLEAN -> Scalar.BOOLEAN;
            case INT -> Scalar.INT;
            case TYPEVAR -> {
                var slot = receiver.getTypeParameters().indexOf(((TypeVariable) type).asElement());
                if (slot < 0) throw new IllegalStateException("Unbound type variable " + type + " on " + receiver);
                yield new OwnerParameter(slot);
            }
            case DECLARED -> {
                var declared = (DeclaredType) type;
                var owner = (TypeElement) declared.asElement();
                var name = owner.getQualifiedName().toString();
                if (name.equals("java.lang.Object")) yield Scalar.OBJECT;
                if (!owner.equals(symbols.get(name)) || declared.getTypeArguments().size() != owner.getTypeParameters().size())
                    throw new IllegalStateException("Unsupported java.base generic type " + type);
                yield new Applied(name, declared.getTypeArguments().stream()
                        .map(argument -> detach(argument, receiver, symbols)).toList());
            }
            default -> throw new IllegalStateException("Unsupported java.base generic signature " + type);
        };
    }
}
