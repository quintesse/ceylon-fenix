shared class FixedCallableProvider() {
    shared Integer(Integer,String,Character,Integer,Integer) captured(Integer offset)
            => (Integer a,String text,Character letter,Integer b,Integer c) => offset + a*100 + b*10 + c;
    shared [Integer,String,Character,Integer,Integer] arguments(Integer first)
            => [first, "payload", 'x', 2, 3];
}
