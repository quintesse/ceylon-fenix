Integer boundary(Integer valueToPrint) { print(valueToPrint); return valueToPrint; }
shared void run() {
    print(((9..5)[1..3]).size);
    print(((9..5)[1..3])[2..1]);
    print(((9..5)[1..3])[0]);
    print(((9..5)[1..3]).getFromFirst(0));
    print(((9..5)[1..3]).span(2, 1));
    print([].size);
    if (is [Integer+] part = (9..5)[1..3]) { print(8); } else { print(0); }
    if (nonempty part = (9..5)[1..3]) { print(8); } else { print(0); }
    if (is [Integer+] missing = (9..5)[boundary(8)..boundary(9)]) { print(8); } else { print(0); }
}
