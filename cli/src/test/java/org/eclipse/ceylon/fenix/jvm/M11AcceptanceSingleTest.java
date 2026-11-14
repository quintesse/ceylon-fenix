package org.eclipse.ceylon.fenix.jvm;

/** Isolated process partition; coverage is validated by the aggregate coordinator. */
class M11AcceptanceSingleTest extends M11AcceptanceTest {
    @Override int shardIndex() { return 0; }
}
