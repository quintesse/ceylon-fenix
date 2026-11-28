package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.Instruction;
import java.lang.classfile.Label;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.BranchInstruction;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.ExceptionCatch;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LabelTarget;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.classfile.instruction.LookupSwitchInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.lang.classfile.instruction.TableSwitchInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.DynamicConstantDesc;
import java.lang.reflect.AccessFlag;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Checks paths from a staged companion body to its public virtual slot. */
final class CompanionDispatchProof {
    private sealed interface Value permits Origin, Fresh {}
    private enum Origin implements Value { SELF, OTHER, UNKNOWN }
    private record Fresh(String owner) implements Value {}

    private record Call(int index, InvokeInstruction instruction, Slot target) {
        boolean instance() { return instruction.opcode() != Opcode.INVOKESTATIC; }
        int argumentCount() { return instruction.typeSymbol().parameterCount(); }
    }
    private record Body(List<CodeElement> code, List<Call> calls, Set<Label> joins) {}
    private record Route(Slot slot, Map<Integer, Value> inputs) {}

    private final Path classes;
    private final Map<String, ClassModel> models;
    private final String member;
    private final Set<String> descriptors;
    private final String fieldOwner;
    private final String receiverDescriptor;
    private final Map<Slot, Body> bodies = new HashMap<>();
    private final Set<String> platformOwners = new HashSet<>();

    private CompanionDispatchProof(Path classes, Map<String, ClassModel> models, String member, Set<String> descriptors,
            String fieldOwner, String receiverDescriptor) {
        this.classes = classes;
        this.models = models;
        this.member = member;
        this.descriptors = descriptors;
        this.fieldOwner = fieldOwner;
        this.receiverDescriptor = receiverDescriptor;
    }

    static String field(String opcode, String owner, String name, String descriptor) {
        return opcode + " " + owner.replace('.', '/') + "." + name + ":" + descriptor;
    }

    static void verifyRoute(Path classes, Map<String, ClassModel> models, Slot slot, List<String> expected) throws IOException {
        var method = CheckedOrderingRuntimeProduct.verify(classes, models, slot);
        var actual = method.code().orElseThrow().elementStream().filter(Instruction.class::isInstance)
                .map(Instruction.class::cast).map(CompanionDispatchProof::describe).toList();
        if (!actual.equals(expected)) throw new IOException("Unexpected companion route at " + slot.symbol());
    }

    private static String describe(Instruction instruction) {
        return switch (instruction) {
            case FieldInstruction field -> field(field.opcode().name(), field.owner().asInternalName(),
                    field.name().stringValue(), field.type().stringValue());
            case InvokeInstruction call -> call.opcode() + " " + call.owner().asInternalName() + "."
                    + call.name().stringValue() + call.type().stringValue();
            case java.lang.classfile.instruction.InvokeDynamicInstruction call -> "INVOKEDYNAMIC " + call.type().stringValue();
            case LoadInstruction load -> "load " + load.slot();
            case NewObjectInstruction created -> "NEW " + created.className().asInternalName();
            case TypeCheckInstruction test -> test.opcode() + " " + test.type().asInternalName();
            default -> instruction.opcode().name();
        };
    }

    static void verifyBranchTail(Path classes, Map<String, ClassModel> models, Slot slot,
            List<String> condition, List<String> tail) throws IOException {
        var code = CheckedOrderingRuntimeProduct.verify(classes, models, slot).code().orElseThrow();
        var instructions = new ArrayList<Instruction>();
        var labels = new HashMap<Label, Integer>();
        for (var element : code.elementList()) {
            if (element instanceof Instruction instruction) instructions.add(instruction);
            else if (element instanceof LabelTarget target) labels.put(target.label(), instructions.size());
        }
        var names = instructions.stream().map(CompanionDispatchProof::describe).toList();
        int start = java.util.Collections.indexOfSubList(names, condition);
        int branch = start + condition.size() - 1;
        int destination = names.size() - tail.size();
        if (start < 0 || start != java.util.Collections.lastIndexOfSubList(names, condition)
                || !(instructions.get(branch) instanceof BranchInstruction jump)
                || !java.util.Objects.equals(labels.get(jump.target()), destination)
                || destination <= branch || !names.subList(destination, names.size()).equals(tail))
            throw new IOException("Unproven companion branch receiver at " + slot.symbol());
    }

    static void verifyReceiverOperands(Path classes, Map<String, ClassModel> models, Slot from, Slot target,
            Opcode opcode, int originalLocal, int count) throws IOException {
        var proof = new CompanionDispatchProof(classes, models, target.member(), Set.of(target.descriptor()), "", "");
        var body = proof.body(from);
        var operands = body.calls().stream().filter(call -> call.target().equals(target) && call.instruction().opcode() == opcode)
                .toList();
        var incoming = Map.<Integer, Value>of(originalLocal, Origin.SELF);
        if (operands.size() != count || operands.stream().anyMatch(call ->
                proof.origin(body, call.index(), call.argumentCount(), incoming) != Origin.SELF))
            throw new IOException("Unproven companion dispatch receiver at " + from.symbol() + " through " + target.symbol());
    }

    static void verify(Path classes, Map<String, ClassModel> models, Slot entry, String member, Set<String> descriptors)
            throws IOException {
        new CompanionDispatchProof(classes, models, member, descriptors, "", "").verify(entry, null, 0);
    }

    static void verifyBound(Path classes, Map<String, ClassModel> models, Slot entry, String member, Set<String> descriptors,
            Slot implementation, int receiverArgument, String receiverDescriptor) throws IOException {
        new CompanionDispatchProof(classes, models, member, descriptors, entry.owner().replace('.', '/'), receiverDescriptor)
                .verify(entry, implementation, receiverArgument);
    }

    private void verify(Slot entry, Slot implementation, int receiverArgument) throws IOException {
        var initial = new Route(entry, Map.of(0, Origin.SELF));
        if (implementation != null) verifyBoundReceiver(body(entry), initial, implementation, receiverArgument);
        var routes = new ArrayDeque<Route>();
        routes.add(initial);
        var seen = new HashSet<Route>();
        while (!routes.isEmpty()) {
            var route = routes.removeFirst();
            if (!seen.add(route)) continue;
            var body = body(route.slot());
            for (var call : body.calls()) {
                var receiver = call.instance() ? origin(body, call.index(), call.argumentCount(), route.inputs()) : Origin.OTHER;
                var exact = exactTarget(call, receiver);
                boolean operation = call.target().member().equals(member) && descriptors.contains(call.target().descriptor());
                if (operation && (call.instruction().opcode() == Opcode.INVOKEINTERFACE
                        || call.instruction().opcode() == Opcode.INVOKEVIRTUAL))
                    requireDistinct(route, call, receiver);
                if (exact != null) {
                    var locals = helperInputs(body, route, call, receiver);
                    if (exact.equals(entry)) requireDistinct(route, call, locals.getOrDefault(0, Origin.UNKNOWN));
                    else routes.addLast(new Route(exact, locals));
                } else if (operation && call.instruction().opcode() == Opcode.INVOKESPECIAL) {
                    throw new IOException("Unresolved nonvirtual Iterable companion dispatch at " + route.slot().symbol()
                            + " through " + call.target().symbol());
                }
            }
        }
    }

    private static void requireDistinct(Route route, Call call, Value receiver) throws IOException {
        if (receiver == Origin.SELF || receiver == Origin.UNKNOWN) {
            var reason = receiver == Origin.SELF ? "Iterable companion dispatch cycle" : "Unproven Iterable companion receiver";
            throw new IOException(reason + " at " + route.slot().symbol() + " through " + call.target().symbol());
        }
    }

    private Map<Integer, Value> helperInputs(Body body, Route route, Call call, Value receiver) {
        var locals = new HashMap<Integer, Value>();
        if (call.instance()) locals.put(0, receiver);
        int local = call.instance() ? 1 : 0;
        var type = call.instruction().typeSymbol();
        for (int i = 0; i < type.parameterCount(); i++) {
            var parameter = type.parameterType(i);
            if (!parameter.isPrimitive())
                locals.put(local, origin(body, call.index(), type.parameterCount() - i - 1, route.inputs()));
            local += parameter.descriptorString().equals("J") || parameter.descriptorString().equals("D") ? 2 : 1;
        }
        return Map.copyOf(locals);
    }

    private Slot exactTarget(Call call, Value receiver) throws IOException {
        var opcode = call.instruction().opcode();
        var reference = call.target();
        var method = resolve(reference);
        boolean direct = opcode == Opcode.INVOKESTATIC || opcode == Opcode.INVOKESPECIAL
                || method != null && (method.flags().has(AccessFlag.PRIVATE) || method.flags().has(AccessFlag.FINAL)
                        || method.parent().orElseThrow().flags().has(AccessFlag.FINAL));
        if (!direct && receiver instanceof Fresh fresh) {
            reference = new Slot(fresh.owner(), reference.member(), reference.descriptor());
            method = resolve(reference);
            direct = true;
        }
        if (!direct || method == null || method.code().isEmpty()) return null;
        return new Slot(method.parent().orElseThrow().thisClass().asInternalName().replace('/', '.'),
                reference.member(), reference.descriptor());
    }

    private void verifyBoundReceiver(Body body, Route entry, Slot implementation, int receiverArgument)
            throws IOException {
        var exact = body.calls().stream().filter(call -> call.target().equals(implementation)
                && call.instruction().opcode() == Opcode.INVOKESTATIC).toList();
        if (exact.size() == 1) {
            var call = exact.getFirst();
            int depth = call.instruction().typeSymbol().parameterCount() - receiverArgument - 1;
            if (origin(body, call.index(), depth, entry.inputs()) == Origin.SELF) return;
        }
        throw new IOException("Unproven Iterable companion body receiver at " + entry.slot().symbol()
                + " through " + implementation.symbol());
    }

    private Body body(Slot slot) throws IOException {
        var known = bodies.get(slot);
        if (known != null) return known;
        var method = CheckedOrderingRuntimeProduct.verify(classes, models, slot);
        var code = method.code().orElseThrow().elementList();
        var calls = new ArrayList<Call>();
        for (int index = 0; index < code.size(); index++) if (code.get(index) instanceof InvokeInstruction invoke) {
            var target = new Slot(invoke.owner().asInternalName().replace('/', '.'),
                    invoke.name().stringValue(), invoke.type().stringValue());
            calls.add(new Call(index, invoke, target));
        }
        var joins = new HashSet<Label>();
        for (var element : code) switch (element) {
            case BranchInstruction branch -> joins.add(branch.target());
            case ExceptionCatch caught -> joins.add(caught.handler());
            case LookupSwitchInstruction select -> {
                joins.add(select.defaultTarget());
                select.cases().forEach(branch -> joins.add(branch.target()));
            }
            case TableSwitchInstruction select -> {
                joins.add(select.defaultTarget());
                select.cases().forEach(branch -> joins.add(branch.target()));
            }
            default -> { }
        }
        var body = new Body(code, List.copyOf(calls), joins);
        bodies.put(slot, body);
        return body;
    }

    private MethodModel resolve(Slot slot) throws IOException {
        var interfaces = new ArrayList<ClassModel>();
        for (var owner = model(slot.owner()); owner != null; owner = owner.superclass().isEmpty() ? null
                : model(owner.superclass().orElseThrow().asInternalName().replace('/', '.'))) {
            var declaration = declared(owner, slot);
            if (declaration != null) return declaration;
            if (slot.member().equals("<init>")) return null;
            interfaces.add(owner);
        }
        var candidates = new ArrayList<MethodModel>();
        var visited = new HashSet<String>();
        for (var owner : interfaces) collectInterfaceMethods(owner, slot, visited, candidates);
        var maximal = new ArrayList<MethodModel>();
        for (var candidate : candidates) {
            var parent = candidate.parent().orElseThrow();
            boolean overridden = false;
            for (var alternative : candidates) {
                if (candidate != alternative && extendsInterface(alternative.parent().orElseThrow(), name(parent), new HashSet<>())) {
                    overridden = true;
                    break;
                }
            }
            if (!overridden) maximal.add(candidate);
        }
        var defaults = maximal.stream().filter(method -> !method.flags().has(AccessFlag.ABSTRACT)).toList();
        if (defaults.size() > 1) throw new IOException("Ambiguous inherited Iterable companion dispatch at " + slot.symbol());
        if (!defaults.isEmpty()) return defaults.getFirst();
        return maximal.isEmpty() ? null : maximal.getFirst();
    }

    private void collectInterfaceMethods(ClassModel owner, Slot slot, Set<String> visited, List<MethodModel> candidates)
            throws IOException {
        for (var face : owner.interfaces()) {
            var name = face.asInternalName().replace('/', '.');
            if (!visited.add(name)) continue;
            var type = model(name);
            if (type == null) continue;
            var method = declared(type, slot);
            if (method != null && !method.flags().has(AccessFlag.PRIVATE) && !method.flags().has(AccessFlag.STATIC))
                candidates.add(method);
            collectInterfaceMethods(type, slot, visited, candidates);
        }
    }

    private boolean extendsInterface(ClassModel owner, String expected, Set<String> visited) throws IOException {
        for (var face : owner.interfaces()) {
            var name = face.asInternalName().replace('/', '.');
            if (name.equals(expected)) return true;
            if (!visited.add(name)) continue;
            var type = model(name);
            if (type != null && extendsInterface(type, expected, visited)) return true;
        }
        return false;
    }

    private static MethodModel declared(ClassModel owner, Slot slot) {
        for (var method : owner.methods()) {
            if (method.methodName().equalsString(slot.member()) && method.methodType().equalsString(slot.descriptor()))
                return method;
        }
        return null;
    }

    private static String name(ClassModel model) {
        return model.thisClass().asInternalName().replace('/', '.');
    }

    private ClassModel model(String owner) throws IOException {
        if (platformOwners.contains(owner)) return null;
        var type = models.get(owner);
        if (type == null) {
            var path = classes.resolve(owner.replace('.', '/') + ".class");
            if (!Files.isRegularFile(path)) {
                platformOwners.add(owner);
                return null;
            }
            type = ClassFile.of().parse(path);
            models.put(owner, type);
        }
        return type;
    }

    // Walk only operand expressions feeding a verified helper or potential cycle.
    // An unproved producer must not be mistaken for a distinct receiver.
    private Value origin(Body body, int from, int depth, Map<Integer, Value> inputs) {
        var code = body.code();
        for (int index = from - 1; index >= 0; index--) {
            var element = code.get(index);
            if (element instanceof LabelTarget label && body.joins().contains(label.label())) return Origin.UNKNOWN;
            if (!(element instanceof Instruction instruction)) continue;
            switch (instruction) {
                case LoadInstruction load -> {
                    if (depth-- == 0) return local(body, index, load.slot(), inputs);
                }
                case NewObjectInstruction created -> {
                    if (depth-- == 0) return created.className().asInternalName().equals(fieldOwner)
                            ? Origin.UNKNOWN : new Fresh(created.className().asInternalName().replace('/', '.'));
                }
                case ConstantInstruction constant -> {
                    if (depth-- == 0) return constant.constantValue() instanceof DynamicConstantDesc<?> ? Origin.UNKNOWN : Origin.OTHER;
                }
                case InvokeInstruction call -> {
                    if (!call.typeSymbol().returnType().descriptorString().equals("V") && depth-- == 0) return Origin.UNKNOWN;
                    depth += call.typeSymbol().parameterCount() + (call.opcode() == Opcode.INVOKESTATIC ? 0 : 1);
                }
                case FieldInstruction field when field.opcode() == Opcode.GETFIELD -> {
                    if (depth == 0) {
                        if (field.owner().asInternalName().equals(fieldOwner)
                                && field.name().equalsString("$this") && field.type().equalsString(receiverDescriptor))
                            return origin(body, index, depth, inputs) == Origin.SELF ? Origin.SELF : Origin.UNKNOWN;
                        return Origin.UNKNOWN;
                    }
                }
                case FieldInstruction field when field.opcode() == Opcode.GETSTATIC -> {
                    if (depth-- == 0) return Origin.UNKNOWN;
                }
                case StoreInstruction ignored -> depth++;
                default -> {
                    if (instruction.opcode() == Opcode.DUP) depth = Math.max(0, depth - 1);
                    else if (instruction.opcode() != Opcode.CHECKCAST && instruction.opcode() != Opcode.NOP) return Origin.UNKNOWN;
                }
            }
        }
        return Origin.UNKNOWN;
    }

    private Value local(Body body, int load, int slot, Map<Integer, Value> inputs) {
        var code = body.code();
        boolean sharedControl = !body.joins().isEmpty();
        for (int index = sharedControl ? code.size() - 1 : load - 1; index >= 0; index--) {
            if (code.get(index) instanceof StoreInstruction store && store.slot() == slot)
                return sharedControl ? Origin.UNKNOWN : origin(body, index, 0, inputs);
        }
        return inputs.getOrDefault(slot, Origin.UNKNOWN);
    }
}
