package org.eclipse.ceylon.fenix.jvm;

final class FloatNativeExtremaRuntimeProduct {
    static final String SOURCE = "Float.native-extrema";
    static final String SOURCE_DIGEST = "c4bc3005dd215215967349c8ed1eaceb0ff1f7f661e19f1332852f7d67e72fc7";
    static final String BINDINGS = "float-native-extrema-bindings.tsv";
    static final String RECORD = """
            source	lines	selection	owner	member	descriptor
            language/runtime/ceylon/language/Float.java	145-215	pinned native body with iterator minimum correction at line 211	ceylon.language.Float	min	%s
            language/runtime/ceylon/language/Float.java	217-287	pinned native body	ceylon.language.Float	max	%s
            """.formatted(FloatExtremaRuntimeProduct.DESCRIPTOR, FloatExtremaRuntimeProduct.DESCRIPTOR);

    private FloatNativeExtremaRuntimeProduct() {}

    static String omissions(String record) {
        return record.replace("Float native stream extrema fast paths, parsing and formatting\tRequire collection or text owners beyond this projection\n", "");
    }
}
