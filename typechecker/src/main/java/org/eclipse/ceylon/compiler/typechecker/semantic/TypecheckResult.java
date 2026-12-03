package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import java.util.Objects;
import org.eclipse.ceylon.fenix.interop.JavaBindings;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Lists are snapshots; contained ASTs/models remain mutable and invocation-owned. */
public final class TypecheckResult {
    private final List<CheckedUnit> units;
    private final List<Diagnostic> diagnostics;
    private final boolean analysisCompleted;
    private final JavaBindings javaBindings;
    private final List<CheckedUnit> libraryFunctionUnits;
    public List<CheckedUnit> libraryFunctionUnits() { return libraryFunctionUnits; }
    private final List<VerifiedLanguageFunction> executable;
    private final VerifiedFinishedUnit finished;
    private final VerifiedComparisonUnit comparison;
    private final VerifiedComparableUnit comparable;
    private final List<VerifiedNumericUnit> numeric;
    private final VerifiedNativeNumbers nativeNumbers;
    private final List<VerifiedStreamUnit> streams;
    private final VerifiedArray array;
    private final VerifiedSequences sequences;
    private final VerifiedSpan span;
    private final Function classNameHeader;
    private final VerifiedEntry entry;
    private final VerifiedInitializationError initializationError;
    private final VerifiedNothingGetter nothingGetter;
    private final VerifiedResourceProtocols resourceProtocols;
    public VerifiedResourceProtocols executableResourceProtocols() { return resourceProtocols; }
    public VerifiedNothingGetter executableNothingGetter() { return nothingGetter; }
    public VerifiedInitializationError executableInitializationError() { return initializationError; }
    public VerifiedEntry executableEntry() { return entry; }
    public Function classNameHeader() { return classNameHeader; }
    public List<VerifiedStreamUnit> executableStreamUnits() { return streams; }
    public VerifiedArray executableArray() { return array; }
    public VerifiedSequences executableSequences() { return sequences; }
    public VerifiedSpan executableSpan() { return span; }
    public VerifiedNativeNumbers executableNativeNumbers() { return nativeNumbers; }
    public List<VerifiedNumericUnit> executableNumericUnits() { return numeric; }
    public List<CheckedUnit> units() { return units; }
    public List<Diagnostic> diagnostics() { return diagnostics; }
    public boolean analysisCompleted() { return analysisCompleted; }
    public JavaBindings javaBindings() { return javaBindings; }
    /** Compiler-owned origin; public constructors never attach trusted library ASTs. */
    public VerifiedLanguageFunction executableLanguageFunction() { return executable.isEmpty() ? null : executable.getFirst(); }
    public List<VerifiedLanguageFunction> executableLanguageFunctions() { return executable; }
    public VerifiedFinishedUnit executableFinishedUnit() { return finished; }
    public VerifiedComparisonUnit executableComparisonUnit() { return comparison; }
    public VerifiedComparableUnit executableComparableUnit() { return comparable; }
    public TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted, JavaBindings javaBindings) {
        this(units, diagnostics, analysisCompleted, javaBindings, List.of(), List.of(), null, null, null, List.of(), null, List.of(), null, null, null, null, null, null, null, null);
    }
    TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted,
            JavaBindings javaBindings, List<CheckedUnit> libraryFunctionUnits, List<VerifiedLanguageFunction> executable, VerifiedFinishedUnit finished, VerifiedComparisonUnit comparison, VerifiedComparableUnit comparable, List<VerifiedNumericUnit> numeric, VerifiedNativeNumbers nativeNumbers, List<VerifiedStreamUnit> streams, VerifiedArray array, VerifiedSequences sequences, VerifiedSpan span, Function classNameHeader, VerifiedEntry entry, VerifiedInitializationError initializationError, VerifiedNothingGetter nothingGetter, VerifiedResourceProtocols resourceProtocols) {
        this.units = List.copyOf(units); this.diagnostics = List.copyOf(diagnostics);
        this.analysisCompleted = analysisCompleted; this.javaBindings = Objects.requireNonNull(javaBindings);
        this.executable = List.copyOf(executable);
        this.libraryFunctionUnits = List.copyOf(libraryFunctionUnits);
        this.finished = finished; this.comparison = comparison; this.comparable = comparable; this.numeric = List.copyOf(numeric); this.nativeNumbers=nativeNumbers; this.streams=List.copyOf(streams);
        this.array = array;
        this.sequences = sequences;
        this.span = span;
        this.classNameHeader = classNameHeader;
        this.entry = entry;
        this.initializationError = initializationError;
        this.nothingGetter = nothingGetter;
        this.resourceProtocols = resourceProtocols;
    }
    public TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted) {
        this(units, diagnostics, analysisCompleted, JavaBindings.empty());
    }
    public boolean successful() {
        return analysisCompleted && diagnostics.stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR);
    }
}
