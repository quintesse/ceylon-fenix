package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Links the original checked Integer formatter to the complete native owner. */
final class IntegerFormatRuntimeProduct {
    static final String SOURCE = "language/src/ceylon/language/formatInteger.ceylon";
    static final String SHA = "1196734c87e5d25069cc3ebd41b760dbcae5e9e0851cb71f2063a2a937ddacbf";
    static final String OWNER = "ceylon.language.formatInteger_";
    static final Reference STREAM = new Reference(LanguageRuntime.ITERABLE);

    private IntegerFormatRuntimeProduct() {}

    static String target(Tree.StaticMemberOrTypeExpression member, Unit unit) {
        if (member.getDeclaration() == unit.getLanguageModuleDeclaration("formatInteger") && member instanceof Tree.BaseMemberExpression)
            return OWNER;
        if (member.getDeclaration() == unit.getIntegerDeclaration().getDirectMember("format", null, false)
                && (member instanceof Tree.BaseMemberExpression || member instanceof Tree.QualifiedMemberExpression qualified
                && qualified.getPrimary() instanceof Tree.BaseTypeExpression owner && owner.getDeclaration() == unit.getIntegerDeclaration()
                && qualified.getMemberOperator() instanceof Tree.MemberOp))
            return LanguageRuntime.INTEGER;
        return null;
    }

    static boolean admittedDeclaration(Declaration declaration, Unit unit) {
        return declaration == unit.getLanguageModuleDeclaration("formatInteger")
                || declaration == unit.getIntegerDeclaration().getDirectMember("format", null, false);
    }

    static void emit(VerifiedLanguageSourceSet.Result selection, byte[] raw, Map<String, String> generated) {
        var source = SelectedArrayRuntimeProduct.unit(selection, SOURCE);
        var unit = source.unit().compilationUnit().getUnit();
        var format = unit.getLanguageModuleDeclaration("formatInteger");
        if (source.selectedDeclarations().size() != 1 || !SHA.equals(selection.sourceDigests().get(SOURCE))
                || !SHA.equals(NativeNumbers.digest(raw))
                || !(source.selectedDeclarations().getFirst().declaration() instanceof Tree.MethodDefinition method)
                || method.getDeclarationModel() != format || !format.isShared())
            throw new IllegalStateException("Incomplete pinned checked Integer formatter");
        var constants = new LinkedHashSet<Declaration>();
        for (var site : SelectedArrayRuntimeProduct.unit(selection, IntegerParserRuntimeProduct.SOURCE).selectedDeclarations()) {
            var model = site.declaration().getDeclarationModel();
            if (List.of("minRadix", "maxRadix", "zeroInt", "aIntLower").contains(model.getName())) constants.add(model);
        }
        if (constants.size() != 4) throw new IllegalStateException("Incomplete Integer formatter parser dependencies");
        var diagnostics = new ArrayList<Diagnostic>();
        var lower = new ScalarLowering(diagnostics, List.of(new SourceUnit(SOURCE, "ceylon.language", new String(raw, StandardCharsets.UTF_8))));
        var lowered = lower.lowerIntegerParser(new IntegerParserRuntimeProduct.Checked(source.unit(), List.of(method), java.util.Set.of(format), constants),
                selection.mixedFloat().numbers(), true);
        if (lowered == null) throw new IllegalStateException("Cannot lower checked Integer formatter: " + diagnostics);
        var full = lowered.methods().get(format);
        var defaults = lowered.defaults().get(format);
        if (defaults.size() != 2) throw new IllegalStateException("Incomplete checked Integer formatter defaults");
        var methods = new ArrayList<JavaEmitter.CheckedStaticMethod>();
        methods.add(new JavaEmitter.CheckedStaticMethod(full, true));
        for (var provider : defaults) {
            methods.add(new JavaEmitter.CheckedStaticMethod(provider, true));
            methods.add(new JavaEmitter.CheckedStaticMethod(IntegerParserRuntimeProduct.forward(OWNER, full, provider), true));
        }
        generated.put("ceylon/language/formatInteger_.java", JavaEmitter.emitCheckedHolder("ceylon.language", "formatInteger_", true, methods, List.of()));
        var iterable = SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/Iterable.ceylon");
        IterableFollowRuntimeProduct.emit((Tree.InterfaceDefinition) iterable.selectedDeclarations().getFirst().declaration(), generated);
    }
}
