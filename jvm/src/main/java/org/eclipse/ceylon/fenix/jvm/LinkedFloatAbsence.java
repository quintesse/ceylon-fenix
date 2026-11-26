package org.eclipse.ceylon.fenix.jvm;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked application-local Float|Absent functions and direct polymorphic extrema references. */
final class LinkedFloatAbsence {
    record Generic(Function function, TypeParameter absent, boolean stream) {}

    private final Map<Declaration, Generic> functions = new IdentityHashMap<>();
    private final Set<TypeParameter> parameters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Declaration, Function> extrema = new IdentityHashMap<>();

    LinkedFloatAbsence(List<CheckedUnit> units) {
        for (var checked : units) {
            for (var declaration : checked.compilationUnit().getDeclarations()) {
                if (!(declaration instanceof Tree.AnyMethod method)) continue;
                var generic = generic(method.getDeclarationModel(), method.getUnit());
                if (generic == null) continue;
                functions.put(generic.function(), generic);
                parameters.add(generic.absent());
            }
            checked.compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.AttributeDeclaration attribute) {
                    var binding = attribute.getDeclarationModel();
                    if (!binding.isToplevel() && !binding.isClassOrInterfaceMember() && !binding.isVariable()
                            && attribute.getType() instanceof Tree.ValueModifier
                            && attribute.getSpecifierOrInitializerExpression() instanceof Tree.SpecifierExpression specifier
                            && !(specifier instanceof Tree.LazySpecifierExpression)
                            && ungroup(specifier.getExpression()) instanceof Tree.StaticMemberOrTypeExpression reference
                            && reference.getTypeModel().isTypeConstructor()) {
                        var target = FloatDirectRuntimeProduct.staticTarget(reference, true);
                        if (target != null && (target.getName().equals("min") || target.getName().equals("max")))
                            extrema.put(binding, target);
                    }
                    super.visit(attribute);
                }
            }.setExceptionHandler((failure, site) -> {
                throw new IllegalStateException("Checked reified Float selection failed", failure);
            }));
        }
    }

    Generic function(Declaration declaration) { return functions.get(declaration); }

    Function extrema(Declaration declaration) { return extrema.get(declaration); }

    TypeParameter openStream(Type type) {
        if (type == null) return null;
        var arguments = type.resolveAliases().getTypeArgumentList();
        return arguments.size() == 2 && arguments.getLast().resolveAliases().getDeclaration() instanceof TypeParameter parameter
                && parameters.contains(parameter) && openStream(type, parameter, parameter.getUnit()) ? parameter : null;
    }

    private static Generic generic(Function function, Unit unit) {
        if (!function.isToplevel() || function.getTypeParameters().size() != 1 || function.getParameterLists().size() != 1)
            return null;
        var absent = function.getTypeParameters().getFirst();
        if (absent.isCovariant() || absent.isContravariant() || absent.isDefaulted() || absent.isTypeConstructor()
                || absent.getCaseTypes() != null || absent.getSatisfiedTypes().size() != 1
                || !absent.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())
                || !openResult(function.getType(), absent, unit)) return null;
        var formals = function.getFirstParameterList().getParameters();
        if (formals.size() != 1 || formals.getFirst().isDefaulted() || formals.getFirst().isSequenced()
                || formals.getFirst().getModel() instanceof Function) return null;
        var input = formals.getFirst().getType();
        boolean stream = openStream(input, absent, unit);
        return stream || openResult(input, absent, unit) ? new Generic(function, absent, stream) : null;
    }

    static boolean openStream(Type source, TypeParameter absent, Unit unit) {
        if (source == null) return false;
        var type = source.resolveAliases();
        var arguments = type.getTypeArgumentList();
        return type.getDeclaration() == unit.getIterableDeclaration() && type.getVarianceOverrides().isEmpty()
                && arguments.size() == 2 && arguments.getFirst().isExactly(unit.getFloatType())
                && arguments.getLast().isExactly(absent.getType());
    }

    static boolean openResult(Type type, TypeParameter absent, Unit unit) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        if (!resolved.isUnion() || resolved.getCaseTypes().size() != 2) return false;
        return resolved.getCaseTypes().stream().anyMatch(part -> part.isExactly(unit.getFloatType()))
                && resolved.getCaseTypes().stream().anyMatch(part -> part.isExactly(absent.getType()));
    }

    static Type actual(Tree.StaticMemberOrTypeExpression member) {
        if (member.getTypeArguments() == null) return null;
        var types = member.getTypeArguments().getTypeModels();
        return types != null && types.size() == 1 ? types.getFirst().resolveAliases() : null;
    }

    boolean streamCall(Tree.InvocationExpression call) {
        if (!(ungroup(call.getPrimary()) instanceof Tree.BaseMemberExpression member)) return false;
        var generic = function(member.getDeclaration());
        return generic != null && generic.stream() || extrema(member.getDeclaration()) != null;
    }

    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }
}
