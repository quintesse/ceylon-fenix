package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Float helpers checked in the same pinned export model as the mixed library. */
public record VerifiedMixedFloat(VerifiedNativeNumbers numbers, VerifiedFloatParser parser,
        VerifiedStringBuilder builder, VerifiedFormatHelpers formatter, VerifiedSpan span,
        List<VerifiedLanguageFunction> extrema) {
    static VerifiedMixedFloat verify(List<CheckedUnit> units, Module language, TrustedPlatformModel platform,
            Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members) {
        var numbers = VerifiedNativeNumbers.verified(units, language);
        var extrema = VerifiedLanguageFunction.DESCRIPTORS.stream()
                .filter(descriptor -> List.of("smallest", "largest").contains(descriptor.name()))
                .map(descriptor -> {
                    var unit = units.stream().filter(candidate -> VerifiedLanguageSourceSet.matchesSource(candidate, descriptor.source()))
                            .findFirst().orElseThrow();
                    return VerifiedLanguageFunction.verified(descriptor, unit, language);
                }).toList();
        return new VerifiedMixedFloat(numbers, VerifiedFloatParser.verify(units, platform, members),
                VerifiedStringBuilder.verify(units, platform, members), VerifiedFormatHelpers.verify(units, platform, members),
                VerifiedSpan.verified(units, numbers), extrema);
    }
}
