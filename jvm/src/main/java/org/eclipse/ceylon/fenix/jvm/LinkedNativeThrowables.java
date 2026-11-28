package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** The registered checked Throwable boundary uses JDK references throughout. */
final class LinkedNativeThrowables {
    static ScalarIr.Callable writer(Type type, Unit unit) {
        var signature = LinkedIterableLoops.callback(type, unit, true);
        return signature != null && writer(signature) ? signature : null;
    }

    static boolean writer(ScalarIr.Kind kind) {
        return LinkedIterableLoops.callback(kind) && kind instanceof ScalarIr.Callable signature
                && signature.result().carrier() == ScalarIr.Kind.VOID
                && signature.parameters().size() == 1
                && signature.parameters().getFirst().carrier() == ScalarIr.Kind.STRING;
    }
    static final Reference SUPPRESSED = new Reference(LanguageRuntime.SEQUENTIAL, List.of(ThrowableValue.PRESENT));

    private LinkedNativeThrowables() {}

    static CaughtFailure concrete(Declaration declaration, Unit unit) {
        if (declaration == unit.getExceptionDeclaration()) return CaughtFailure.CEYLON_EXCEPTION;
        if (declaration == unit.getLanguageModuleDeclaration("AssertionError")) return CaughtFailure.ASSERTION;
        return null;
    }

    static boolean throwable(Type type, Unit unit) {
        return type != null && type.resolveAliases().getDeclaration() == unit.getLanguageModuleDeclaration("Throwable");
    }

    static boolean suppressed(Type type, Unit unit) {
        return type != null && type.isExactly(unit.getSequentialType(((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)
                unit.getLanguageModuleDeclaration("Throwable")).getType()));
    }

    static boolean trace(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == call.getUnit().getLanguageModuleDeclaration("printStackTrace");
    }

    static boolean member(Tree.QualifiedMemberExpression member, String name) {
        return member.getDeclaration() != null && !member.getStaticMethodReference()
                && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getDeclaration().getName().equals(name)
                && member.getDeclaration().getContainer() == member.getUnit().getLanguageModuleDeclaration("Throwable");
    }

    static boolean property(Tree.QualifiedMemberExpression member) {
        return member(member, "cause") || member(member, "message") || member(member, "string") || member(member, "suppressed");
    }

    static boolean suppressionProperty(Tree.QualifiedMemberExpression member) {
        return member.getDeclaration() != null && !member.getStaticMethodReference()
                && member.getMemberOperator() instanceof Tree.MemberOp
                && suppressed(member.getPrimary().getTypeModel(), member.getUnit())
                && (member.getDeclaration().getName().equals("size") || member.getDeclaration().getName().equals("first"));
    }

    static boolean optionalThrowable(Type type, Unit unit) {
        return type != null && type.isExactly(unit.getOptionalType(((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)
                unit.getLanguageModuleDeclaration("Throwable")).getType()));
    }
}
