Range<Integer> route(Integer first, Integer last) => first..last;

void reportStops(Range<Integer> floors) {
    for (floor in floors[1..3]) {
        print(floor);
    }
}

shared void run() {
    value outbound = route(9, 5);
    reportStops(outbound);
    reportStops(route(5, 9));
}
