shared void run() {
    print("A🚀BC".containsEvery("🚀A"));
    print("A🚀BC".containsEvery("CZ"));
    print("A🚀BC".containsEvery(""));
    print("".containsEvery("A"));
    print("A🚀BC".containsAny("Z🚀"));
    print("A🚀BC".containsAny("ZY"));
    print("A🚀BC".containsAny(""));
}
