Exception ordinaryThrowable(String text, Throwable cause, Throwable side, void output(String line)) {
    value error = Exception { description=text; cause=cause; };
    error.addSuppressed(side);
    try { throw error; }
    catch (Exception caught) {
        if (exists item = caught.suppressed.first) {
            if (item === side) {
                value emit = (String line) => output(line);
                printStackTrace(caught, emit);
                return caught;
            }
        }
        throw caught;
    }
}

