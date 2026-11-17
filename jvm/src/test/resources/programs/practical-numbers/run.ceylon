import ceylon.language { add=plus, multiply=times }
Float accumulate(Float x, Integer steps) {
    variable Float total=x;
    variable Integer remaining=steps;
    while (remaining>0) { total+=0.5; remaining--; }
    return total;
}
Float applyTwice(Float(Float,Float) op, Float start) => op(op(start,2.0),2.0);
shared void run() {
    print(accumulate(1.5,3));
    print(add<Integer>(40,2));
    value product=multiply<Float>;
    print(applyTwice(product,1.5));
    print(multiply<Integer>(6,7));
    print(add(1.25,0.75));
    variable Integer i=4;
    print(i++); print(++i); print(i-=2);
    print((-7).modulo(3)); print((-7)%3);
    print(2^10); print(2.0^(-3)); print(4^0.5);
    print(1+0.25); print(2.5*3);
    print(3==3.0 && 3.hash==3.0.hash);
    print(9007199254740992==9007199254740992.0);
    print((3.0<=>4.0)===smaller);
    value nan=0.0/0.0;
    print(nan.undefined && !nan.finite && !(nan==nan) && !(nan<0.0));
    print(infinity.infinite && !infinity.finite);
    print((-0.0).strictlyNegative && (-0.0)==0.0);
    print((-1.5).integer); print(4.float+0.25);
    print((-5.5).string);
}
