shared void run() {
    print("A🚀BC".containsEvery("🚀A"));
    print("A🚀BC".containsEvery("CZ"));
    print("A🚀BC".containsEvery(""));
    print("".containsEvery("A"));
}
