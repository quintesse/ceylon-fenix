import demo { Lines }
shared void run() {
    variable Integer selected = 0;
    while (exists line = Lines.next()) {
        if (line == "STOP") { break; }
        if (line.empty || line.startsWith("#")) { continue; }
        if (line.startsWith("ERROR ") && line.contains("disk") && !line.endsWith(" [retry]")) {
            Lines.write(line);
            selected = selected + 1;
        }
    }
    print("selected: ``selected``");
    print("reads: ``Lines.count()``");
}
