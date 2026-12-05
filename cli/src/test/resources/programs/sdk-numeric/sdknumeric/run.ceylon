import ceylon.numeric.integer { sum, product, min, max }
import ceylon.numeric.float { sqrt }

shared void run() {
    assert (sum {2, 3, 4} == 9, product {2, 3, 4} == 24,
            min {3, 1, 2} == 1, max {3, 1, 2} == 3,
            sqrt(81.0) == 9.0);
    print("numeric: 9 / 24 / 1 / 3");
}
