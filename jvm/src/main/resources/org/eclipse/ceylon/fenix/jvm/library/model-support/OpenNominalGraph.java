package org.eclipse.ceylon.fenix.runtime.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.NothingType;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.SiteVariance;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassOrInterfaceDeclarationImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.InterfaceDeclarationImpl;

/** Installs the checked hierarchy without expanding the physical class and initializer registries. */
final class OpenNominalGraph {
    private static final String DIGEST = "__OPEN_HIERARCHY_SHA256__";
    private static final Set<String> OBSERVED = Set.of("Anything", "Object", "Character", "Singleton", "Iterator", "Sequence");
    private static final Set<String> PHYSICAL = Set.of("Character", "Singleton", "Iterator");
    private final Map<String, ClassOrInterface> types = new HashMap<>();
    private final Map<Declaration, ClassOrInterfaceDeclarationImpl> wrappers = new IdentityHashMap<>();
    private final Type bottom;

    static OpenNominalGraph install(Package pkg, String facts, BiFunction<Package, String, Unit> unit) {
        if (facts == null || !DIGEST.equals(digest(facts)))
            throw new IllegalArgumentException("Unverified registered open hierarchy");
        return new OpenNominalGraph(pkg, facts, unit);
    }

    private OpenNominalGraph(Package pkg, String facts, BiFunction<Package, String, Unit> unit) {
        bottom = new NothingType(pkg.getUnit()).getType();
        var rows = facts.lines().skip(1).map(line -> line.split("\t", -1)).toList();
        for (var row : rows) {
            if (!row[0].equals("type")) continue;
            var existing = pkg.getDirectMember(row[1], null, false);
            var type = existing == null ? declare(pkg, row, unit) : (ClassOrInterface) existing;
            if (types.putIfAbsent(row[1], type) != null || type.getUnit().getPackage() != pkg
                    || !type.getUnit().getRelativePath().equals(row[3]) || type.getContainer() != pkg
                    || type.getScope() != pkg || (type instanceof Interface) != row[2].equals("interface"))
                throw wrong(row[1]);
        }
        if (!types.keySet().containsAll(OBSERVED)) throw wrong("roots");
        var fields = new HashMap<String, List<TypeParameter>>();
        for (var row : rows) {
            if (!row[0].equals("parameter")) continue;
            var type = types.get(row[1]);
            var parameters = fields.computeIfAbsent(row[1], key -> new ArrayList<>());
            int index = Integer.parseInt(row[2]);
            if (index != parameters.size()) throw wrong(row[1]);
            var previous = type.getTypeParameters();
            TypeParameter parameter;
            if (!previous.isEmpty()) {
                parameter = previous.get(index);
                if (!parameter.getName().equals(row[3]) || parameter.getDeclaration() != type
                        || parameter.getContainer() != type || parameter.getScope() != type || parameter.getUnit() != type.getUnit()
                        || parameter.isCovariant() != row[4].equals("out") || parameter.isContravariant() != row[4].equals("in"))
                    throw wrong(row[1] + "." + row[3]);
            } else {
                parameter = new TypeParameter();
                parameter.setName(row[3]);
                parameter.setDeclaration(type);
                parameter.setContainer(type);
                parameter.setScope(type);
                parameter.setUnit(type.getUnit());
                parameter.setCovariant(row[4].equals("out"));
                parameter.setContravariant(row[4].equals("in"));
            }
            parameters.add(parameter);
        }
        fields.forEach((name, parameters) -> {
            var type = types.get(name);
            if (!type.getTypeParameters().isEmpty() && type.getTypeParameters().size() != parameters.size()) throw wrong(name);
            type.setTypeParameters(List.copyOf(parameters));
        });
        for (var row : rows) {
            var type = types.get(row[1]);
            if (row[0].equals("type")) {
                type.setExtendedType(parse(type, row[8]));
                type.setSatisfiedTypes(list(type, row[9]));
            } else {
                var parameter = type.getTypeParameters().get(Integer.parseInt(row[2]));
                parameter.setExtendedType(parse(type, row[5]));
                parameter.setDefaultTypeArgument(parse(type, row[6]));
                parameter.setDefaulted(!row[6].equals("-"));
                parameter.setSatisfiedTypes(list(type, row[7]));
                parameter.setCaseTypes(row[8].equals("-") ? null : list(type, row[8]));
            }
        }
    }

    private static ClassOrInterface declare(Package pkg, String[] row, BiFunction<Package, String, Unit> unit) {
        ClassOrInterface declaration;
        if (row[2].equals("interface")) declaration = new Interface();
        else {
            var model = new org.eclipse.ceylon.model.typechecker.model.Class();
            model.setAbstract(Boolean.parseBoolean(row[6]));
            model.setFinal(Boolean.parseBoolean(row[7]));
            declaration = model;
        }
        declaration.setName(row[1]);
        declaration.setShared(Boolean.parseBoolean(row[5]));
        declaration.setContainer(pkg);
        declaration.setScope(pkg);
        var declaringUnit = unit.apply(pkg, row[3]);
        declaration.setUnit(declaringUnit);
        declaringUnit.addDeclaration(declaration);
        pkg.addMember(declaration);
        return declaration;
    }

    boolean declarationOnly(Declaration declaration) {
        return OBSERVED.contains(declaration.getName()) && !PHYSICAL.contains(declaration.getName())
                && types.get(declaration.getName()) == declaration;
    }

    synchronized ClassOrInterfaceDeclarationImpl declaration(Declaration member) {
        if (!declarationOnly(member)) throw wrong(member.getName());
        return wrappers.computeIfAbsent(member, model -> model instanceof Interface face
                ? new InterfaceDeclarationImpl(face)
                : new ClassWithInitializerDeclarationImpl((org.eclipse.ceylon.model.typechecker.model.Class) model));
    }

    void check(Type type, boolean initialize) {
        if (type == null) throw wrong("missing type");
        var declaration = type.getDeclaration();
        if (declaration instanceof TypeParameter parameter) {
            verifyParameter(parameter);
            return;
        }
        if (types.get(declaration.getName()) != declaration || type.getQualifyingType() != null
                || initialize && !OBSERVED.contains(declaration.getName()))
            throw wrong(declaration.getName());
        var parameters = declaration.getTypeParameters();
        if (parameters.size() != type.getTypeArguments().size() || !parameters.containsAll(type.getVarianceOverrides().keySet()))
            throw wrong(declaration.getName());
        for (var formal : parameters) {
            var argument = type.getTypeArguments().get(formal);
            if (argument == null) throw wrong(formal.getName());
            if (initialize || !argument.isNothing()) {
                if (argument.isNothing()) throw wrong("declaration-side Nothing");
                check(argument, false);
            }
        }
    }

    void verifyParameter(TypeParameter parameter) {
        var declaration = parameter.getDeclaration();
        if (!(declaration instanceof TypeDeclaration owner) || types.get(owner.getName()) != owner
                || !OBSERVED.contains(owner.getName()) || owner.getTypeParameters().stream().noneMatch(p -> p == parameter)
                || parameter.getScope() != owner || parameter.getContainer() != owner || parameter.getUnit() != owner.getUnit())
            throw wrong(parameter.getName());
    }

    private List<Type> list(ClassOrInterface owner, String recipe) {
        return recipe.equals("-") ? List.of() : java.util.Arrays.stream(recipe.split(";", -1)).map(value -> parse(owner, value)).toList();
    }

    private Type parse(ClassOrInterface owner, String recipe) {
        if (recipe.equals("-")) return null;
        var cursor = new Cursor(recipe);
        var type = read(owner, cursor);
        if (cursor.offset != recipe.length()) throw wrong(recipe);
        return type;
    }

    private Type read(ClassOrInterface owner, Cursor cursor) {
        if (cursor.take('#')) return bottom;
        if (cursor.take('@')) return owner.getTypeParameters().get(Integer.parseInt(cursor.name())).getType();
        var name = cursor.name();
        var declaration = types.get(name);
        if (declaration == null) throw wrong(name);
        var arguments = new ArrayList<Type>();
        var variances = new ArrayList<SiteVariance>();
        if (cursor.take('(')) {
            do {
                variances.add(cursor.take('+') ? SiteVariance.OUT : cursor.take('-') ? SiteVariance.IN : null);
                arguments.add(read(owner, cursor));
            } while (cursor.take(','));
            if (!cursor.take(')')) throw wrong(cursor.recipe);
        }
        var parameters = declaration.getTypeParameters();
        if (arguments.size() != parameters.size()) throw wrong(cursor.recipe);
        var applied = declaration.appliedType(null, arguments);
        for (int i = 0; i < variances.size(); i++)
            if (variances.get(i) != null) applied.setVariance(parameters.get(i), variances.get(i));
        return applied;
    }

    private static final class Cursor {
        private final String recipe;
        private int offset;
        Cursor(String recipe) { this.recipe = recipe; }
        boolean take(char operator) {
            if (offset == recipe.length() || recipe.charAt(offset) != operator) return false;
            offset++;
            return true;
        }
        String name() {
            int start = offset;
            while (offset < recipe.length() && Character.isLetterOrDigit(recipe.charAt(offset))) offset++;
            if (start == offset) throw wrong(recipe);
            return recipe.substring(start, offset);
        }
    }

    private static IllegalArgumentException wrong(String name) {
        return new IllegalArgumentException("Unsupported registered open hierarchy: " + name);
    }

    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
