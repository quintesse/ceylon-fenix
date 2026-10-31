import demo { Reports }

shared void run() {
    Integer total = 6 * 7;
    Reports.store("build/java-text-example/report.txt", "total: ``total``");
}
