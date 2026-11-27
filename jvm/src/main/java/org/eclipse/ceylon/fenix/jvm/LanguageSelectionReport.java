package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedJvmLeaves;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;

/** Accounts for the pinned frontend inputs and their selection-driven JVM emissions. */
final class LanguageSelectionReport {
    record Binding(String owner, String member, String descriptor, String attribution) {
        Binding(String owner, String member, String descriptor) {
            this(owner, member, descriptor, "");
        }
    }

    private LanguageSelectionReport() {}

    static void write(Path report, VerifiedLanguageSourceSet.Result selection,
                      List<VerifiedJvmLeaves.Body> emitted,
                      ContextualRuntimeProduct.Emission contextual, CategoryRuntimeProduct.Emission category,
                      SelectedArrayRuntimeProduct.Emission array, SelectedSequenceRuntimeProduct.Emission sequence,
                      OperatingSystemRuntimeProduct.Emission operatingSystem, String primitiveArrayBindings, String primitiveViewBindings,
                      String ceylonViewBindings, String scalarBindings,
                      SerializationHelpersRuntimeProduct.Emission serialization, CheckedEmissionRuntimeProduct.Emission checkedEmission,
                      String checkedBindings, NativeSourceInventory.Bindings nativeBindings,
                      CheckedOrderingRuntimeProduct.Emission ordering, String orderingBindings,
                      CheckedNumericRuntimeProduct.Emission numeric, String numericBindings, String mixedFloatBindings, String integerParserBindings, String completeIntegerBindings, Path jar) throws IOException {
        var records = new StringBuilder();
        section(records, "build", "key", "value");
        row(records, "upstream_revision", VerifiedLanguageSourceSet.REVISION);
        row(records, "runtime_jar", jar.getFileName());
        row(records, "runtime_sha256", NativeNumbers.digest(Files.readAllBytes(jar)));
        row(records, "support_attribution", "Existing mixed-build inputs and JVM support projections");
        row(records, "support_sources", "META-INF/ceylon-fenix/library-sources.tsv");
        row(records, "leaf_bindings", "META-INF/ceylon-fenix/jvm-leaf-bindings.tsv");
        row(records, "leaf_source_map", "META-INF/ceylon-fenix/jvm-leaf-source-map.tsv");
        if (contextual != null) row(records, "contextual_source_map", "META-INF/ceylon-fenix/" + ContextualRuntimeProduct.SOURCE_MAP);
        if (category != null) row(records, "category_bindings", "META-INF/ceylon-fenix/" + CategoryRuntimeProduct.BINDINGS);
        if (array != null) row(records, "nullable_array_bindings", "META-INF/ceylon-fenix/" + SelectedArrayRuntimeProduct.BINDINGS);
        if (sequence != null) {
            row(records, "array_sequence_bindings", "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.BINDINGS);
            row(records, "iterable_map_bindings", "META-INF/ceylon-fenix/" + IterableMapRuntimeProduct.BINDINGS);
            row(records, "iterable_sequence_bindings", "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.ITERABLE_SEQUENCE_BINDINGS);
            row(records, "iterable_collect_bindings", "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.ITERABLE_COLLECT_BINDINGS);
            row(records, "array_sequence_slice_bindings", "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.SLICE_BINDINGS);
            row(records, "sequence_view_span_bindings", "META-INF/ceylon-fenix/" + SelectedSpanRuntimeProduct.BINDINGS);
        }
        if (operatingSystem != null) row(records, "operating_system_bindings", "META-INF/ceylon-fenix/" + OperatingSystemRuntimeProduct.BINDINGS);
        if (primitiveArrayBindings != null)
            row(records, "primitive_array_bindings", "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.BINDINGS);
        if (primitiveViewBindings != null)
            row(records, "primitive_array_view_bindings", "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.VIEW_BINDINGS);
        if (ceylonViewBindings != null)
            row(records, "ceylon_primitive_array_view_bindings", "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.CEYLON_VIEW_BINDINGS);
        if (scalarBindings != null)
            row(records, "selected_scalar_bindings", "META-INF/ceylon-fenix/" + SelectedScalarRuntimeProduct.BINDINGS);
        if (serialization != null) row(records, "primitive_array_iterable_bindings", "META-INF/ceylon-fenix/" + PrimitiveIterableRuntimeProduct.OWNERS);
        if (serialization != null) row(records, "serialization_helper_bindings", "META-INF/ceylon-fenix/" + SerializationHelpersRuntimeProduct.BINDINGS);
        if (checkedBindings != null) row(records, "checked_emission_bindings", "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.BINDINGS);
        if (checkedEmission != null) row(records, "checked_generic_interface_bindings",
                "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.GENERIC_BINDINGS);
        if (checkedEmission != null) row(records, "checked_annotation_protocol_bindings",
                "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.ANNOTATION_BINDINGS);
        if (checkedEmission != null) row(records, "checked_stream_body_bindings",
                "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.STREAM_BINDINGS);
        if (completeIntegerBindings != null) row(records, "complete_integer_bindings", "META-INF/ceylon-fenix/" + IntegerCompleteRuntimeProduct.BINDINGS);
        if (integerParserBindings != null) row(records, "checked_integer_parser_bindings", "META-INF/ceylon-fenix/" + IntegerParserRuntimeProduct.BINDINGS);
        if (mixedFloatBindings != null) row(records, "mixed_float_bindings", "META-INF/ceylon-fenix/" + MixedFloatRuntimeProduct.BINDINGS);
        if (numeric != null) row(records, "checked_numeric_bindings", "META-INF/ceylon-fenix/" + CheckedNumericRuntimeProduct.BINDINGS);
        if (ordering != null) row(records, "checked_ordering_bindings", "META-INF/ceylon-fenix/" + CheckedOrderingRuntimeProduct.BINDINGS);
        if (nativeBindings != null) {
            row(records, "native_source_inventory", "META-INF/ceylon-fenix/" + NativeSourceInventory.RECORD);
            row(records, "native_helper_bindings", "META-INF/ceylon-fenix/" + NativeSourceInventory.BINDINGS);
            row(records, "native_metamodel_bindings", "META-INF/ceylon-fenix/" + NativeSourceInventory.METAMODEL_BINDINGS);
            row(records, "native_metadata_bindings", "META-INF/ceylon-fenix/" + NativeSourceInventory.METADATA_BINDINGS);
        }
        row(records, "runtime_entries", "META-INF/ceylon-fenix/library-entries.tsv");
        row(records, "runtime_omissions", "META-INF/ceylon-fenix/library-omissions.tsv");

        var units = new TreeMap<String, VerifiedLanguageSourceSet.UnitResult>();
        var javaOwners = new TreeMap<String, String>();
        for (var unit : selection.units()) {
            var source = unit.unit().sourceName();
            units.put(source, unit);
            for (var java : unit.javaCounterparts()) javaOwners.put(java, source);
        }
        var descriptors = selection.descriptors().sourceDigests();
        section(records, "sources", "upstream_path", "sha256", "kind", "java_counterparts", "ceylon_declaration_unit");
        new TreeMap<>(selection.sourceDigests()).forEach((source, digest) -> {
            var unit = units.get(source);
            if (unit != null) row(records, source, digest, "declaration", String.join(", ", unit.javaCounterparts()), "");
            else if (descriptors.containsKey(source)) row(records, source, digest, "descriptor", "", "");
            else row(records, source, digest, "java_counterpart", "", javaOwners.get(source));
        });

        section(records, "branches", "upstream_path", "name", "line", "syntax", "top_level", "declared_backend",
                "effective_backend", "disposition", "header_line", "emission", "reason", "owner", "member", "descriptor");
        var bindings = new IdentityHashMap<VerifiedLanguageSourceSet.Branch, Binding>();
        if (contextual != null) bindings.putAll(contextual.branches());
        if (category != null) bindings.putAll(category.branches());
        if (array != null) bindings.putAll(array.branches());
        if (sequence != null) bindings.putAll(sequence.branches());
        if (operatingSystem != null) bindings.putAll(operatingSystem.branches());
        if (serialization != null) bindings.putAll(serialization.branches());
        if (checkedEmission != null) bindings.putAll(checkedEmission.branches());
        if (ordering != null) bindings.putAll(ordering.branches());
        if (scalarBindings != null) SelectedScalarRuntimeProduct.bindBranches(selection, bindings);
        if (numeric != null) bindings.putAll(numeric.branches());
        if (mixedFloatBindings != null) MixedFloatRuntimeProduct.bindBranches(selection, bindings);
        if (integerParserBindings != null) IntegerParserRuntimeProduct.bindBranches(selection, bindings);
        if (completeIntegerBindings != null) IntegerCompleteRuntimeProduct.bindBranches(selection, bindings);
        for (var unit : units.values()) {
            var leaf = unit.selectedLeaf();
            if (leaf != null && emitted.stream().anyMatch(body -> body == leaf.body())) {
                var binding = leaf.body().leaf();
                bindings.put(leaf.branch(), new Binding(binding.owner(), binding.member(), binding.descriptor()));
            }
        }
        for (var unit : units.values()) {
            for (var branch : unit.declarations()) {
                var binding = bindings.get(branch);
                var reason = switch (branch.disposition()) {
                    case CEYLON -> binding != null ? binding.attribution() : contextual == null
                            ? "Outside the two selected JVM bodies" : "Outside the selected JVM emission";
                    case CONTRACT -> binding == null ? "Declaration contract or Java counterpart supplies implementation"
                            : "Emitted from verified native counterpart";
                    case EXCLUDED -> "Outside the selected JVM backend";
                };
                row(records, unit.unit().sourceName(), branch.name(), branch.line(), branch.syntax(), branch.topLevel(),
                        branch.declaredBackend(), branch.effectiveBackend(), branch.disposition(), branch.headerLine(),
                        binding == null ? "omitted" : "emitted", reason, binding == null ? "" : binding.owner(),
                        binding == null ? "" : binding.member(), binding == null ? "" : binding.descriptor());
            }
        }

        section(records, "platform_uses", "upstream_path", "line", "owner", "member", "descriptor", "declaring_owner",
                "class_location", "static", "field", "property", "emitted");
        for (var unit : units.values()) {
            for (var use : unit.platformUses()) {
                var member = use.member();
                var key = member.key();
                var leaf = unit.selectedLeaf();
                row(records, unit.unit().sourceName(), use.line(), key.owner(), key.name(), key.descriptor(),
                        member.declaringOwner(), use.classLocation(), member.isStatic(), member.field(), member.property(),
                        leaf != null && leaf.platformUse() == use && bindings.containsKey(leaf.branch())
                        || contextual != null && contextual.platformUses().contains(use)
                        || operatingSystem != null && operatingSystem.platformUses().contains(use)
                        || serialization != null && serialization.platformUses().contains(use)
                        || mixedFloatBindings != null
                            && (unit.unit().sourceName().equals("language/src/ceylon/language/parseFloat.ceylon")
                                && key.equals(selection.mixedFloat().parser().leaf().key())
                                || unit.unit().sourceName().equals("language/src/ceylon/language/formatFloat.ceylon")
                                && key.equals(selection.mixedFloat().formatter().leaf().key())));
            }
        }
        if (category != null) records.append("[category_bindings]\n").append(category.bindings());
        if (array != null) records.append("[nullable_array_bindings]\n").append(array.bindings());
        if (sequence != null) {
            records.append("[array_sequence_bindings]\n").append(sequence.bindings());
            records.append("[iterable_sequence_bindings]\n").append(sequence.iterableBindings());
            records.append("[iterable_collect_bindings]\n").append(sequence.collectBindings());
            records.append("[array_sequence_slice_bindings]\n").append(sequence.sliceBindings());
            records.append("[sequence_view_span_bindings]\n").append(sequence.spanBindings());
        }
        if (operatingSystem != null) records.append("[operating_system_bindings]\n").append(operatingSystem.bindings());
        if (primitiveArrayBindings != null) records.append("[primitive_array_bindings]\n").append(primitiveArrayBindings);
        if (primitiveViewBindings != null) records.append("[primitive_array_view_bindings]\n").append(primitiveViewBindings);
        if (ceylonViewBindings != null) records.append("[ceylon_primitive_array_view_bindings]\n").append(ceylonViewBindings);
        if (scalarBindings != null) records.append("[selected_scalar_bindings]\n").append(scalarBindings);
        if (serialization != null) records.append("[primitive_array_iterable_bindings]\n").append(serialization.iterableBindings());
        if (serialization != null) records.append("[serialization_helper_bindings]\n").append(serialization.bindings());
        if (checkedBindings != null) records.append("[checked_emission_bindings]\n").append(checkedBindings);
        if (checkedEmission != null) records.append("[checked_generic_interface_bindings]\n").append(checkedEmission.genericBindings());
        if (checkedEmission != null) records.append("[checked_annotation_protocol_bindings]\n").append(checkedEmission.annotationBindings());
        if (checkedEmission != null) records.append("[checked_stream_body_bindings]\n").append(checkedEmission.streamBindings());
        if (mixedFloatBindings != null) records.append("[mixed_float_bindings]\n").append(mixedFloatBindings);
        if (completeIntegerBindings != null) records.append("[complete_integer_bindings]\n").append(completeIntegerBindings);
        if (integerParserBindings != null) records.append("[checked_integer_parser_bindings]\n").append(integerParserBindings);
        if (numeric != null) records.append("[checked_numeric_bindings]\n").append(numericBindings);
        if (ordering != null) records.append("[checked_ordering_bindings]\n").append(orderingBindings);
        if (nativeBindings != null) {
            records.append("[native_helper_bindings]\n").append(nativeBindings.helpers());
            records.append("[native_metamodel_bindings]\n").append(nativeBindings.metamodel());
            records.append("[native_metadata_bindings]\n").append(nativeBindings.metadata());
        }
        Files.writeString(report, records);
    }

    private static void section(StringBuilder records, String name, String... columns) {
        records.append('[').append(name).append("]\n").append(String.join("\t", columns)).append('\n');
    }

    private static void row(StringBuilder records, Object... fields) {
        var separator = "";
        for (var field : fields) {
            records.append(separator).append(field == null ? "" : field.toString()
                    .replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "\\r").replace("\n", "\\n"));
            separator = "\t";
        }
        records.append('\n');
    }
}
