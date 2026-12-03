package org.eclipse.ceylon.fenix.javatree;

public final class Position {
    private Position() {}
    public static final int NOPOS = -1, FIRSTPOS = 0;
    public interface LineMap extends com.sun.source.tree.LineMap {
        int getStartPosition(int line);
        int getPosition(int line, int column);
        int getLineNumber(int position);
        int getColumnNumber(int position);
    }
    public static LineMap makeLineMap(char[] input, int length, boolean expandTabs) {
        String text = new String(input, 0, length);
        var starts = new java.util.ArrayList<Integer>(); starts.add(0);
        for (int i = 0; i < length; i++) {
            if (input[i] == '\r') { if (i + 1 < length && input[i + 1] == '\n') i++; starts.add(i + 1); }
            else if (input[i] == '\n') starts.add(i + 1);
        }
        return new LineMap() {
            public int getStartPosition(int line) { return starts.get(line - 1); }
            public long getStartPosition(long line) { return getStartPosition(Math.toIntExact(line)); }
            public int getPosition(int line, int column) {
                int p = getStartPosition(line), c = 1;
                while (c < column && p < length) { c = advance(c, text.charAt(p++)); }
                return p + column - c;
            }
            public long getPosition(long line, long column) { return getPosition(Math.toIntExact(line), Math.toIntExact(column)); }
            public int getLineNumber(int position) {
                int index = java.util.Collections.binarySearch(starts, position);
                return index >= 0 ? index + 1 : -index - 1;
            }
            public long getLineNumber(long position) { return getLineNumber(Math.toIntExact(position)); }
            public int getColumnNumber(int position) {
                int start = getStartPosition(getLineNumber(position)), column = 1;
                for (int i = start; i < position; i++) column = advance(column, text.charAt(i));
                return column;
            }
            public long getColumnNumber(long position) { return getColumnNumber(Math.toIntExact(position)); }
            private int advance(int column, char ch) { return expandTabs && ch == '\t' ? ((column - 1) / 8 + 1) * 8 + 1 : column + 1; }
        };
    }
}
