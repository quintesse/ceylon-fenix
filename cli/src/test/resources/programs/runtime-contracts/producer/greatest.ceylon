shared Element greatest<Element>(Element right, Element left)
        given Element satisfies Comparable<Element> => largest<Element>(left, right);
