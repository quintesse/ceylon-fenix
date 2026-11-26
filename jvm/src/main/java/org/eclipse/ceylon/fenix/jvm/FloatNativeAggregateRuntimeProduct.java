package org.eclipse.ceylon.fenix.jvm;

final class FloatNativeAggregateRuntimeProduct {
    static final String SOURCE = "Float.native-aggregates";
    static final String SOURCE_DIGEST = "5499dbf4c5fde5da9d54eebba7564d2d72f372b0d8566f4a625a1bbec9dd3374";
    static final String BINDINGS = "float-native-aggregate-bindings.tsv";
    static final String RECORD = """
            source	lines	selection	owner	member	descriptor
            language/runtime/ceylon/language/Float.java	51-96	pinned native body	ceylon.language.Float	sum	(Lceylon/language/Iterable;)D
            language/runtime/ceylon/language/Float.java	98-143	pinned native body	ceylon.language.Float	product	(Lceylon/language/Iterable;)D
            """;

    private FloatNativeAggregateRuntimeProduct() {}

    static String omissions(String record) {
        return record.replace("Float native Array and List aggregate fast paths, native stream extrema fast paths, parsing and formatting",
                        "Float native stream extrema fast paths, parsing and formatting")
                .replace("Float-precision Array accumulation\tThe linked checked loops work on the admitted public Float streams",
                        "Reference-backed Array aggregate dispatch\tThe original loops fall through to the List path for reference backing. This Array projection supplies primitive storage.");
    }
}
