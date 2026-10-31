import demo { Records }

shared void run() {
    variable Integer written = 0;
    for (id in 1..6) {
        value raw = Records.read(id);
        if (exists raw) {
            if (raw == "STOP") { break; }
            if (raw == "") { continue; }
            Records.write("``id``:``raw``");
            written = written + 1;
        } else {
            continue;
        }
    }
    print("written: ``written``");
    print("reads: ``Records.calls()``");
}
