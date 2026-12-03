import ceylon.language { endless=infinity }
class Point(shared Float coordinate) {
    shared Float advance(Float n)=>coordinate+n;
    shared Float opposite=>-coordinate;
}
Float once(Float x){print("once");return x;}
Float(Float) capture(Float x)=>(Float y)=>x+y;
Float choose(Boolean b,Float x,Float y)=>if(b) then x else y;
shared void run(){
 print(1_000.0k==1000000.0 && 5.0m==0.005 && 1.25e+2==125.0);
 print(1.0e-320>0.0 && (1.0e308*10.0).infinite);
 print(Point(2.5).advance(1.5)==4.0 && Point(2.5).opposite== -2.5);
 print(capture(1.25)(2.75)==4.0 && choose(false,1.0,2.0)==2.0);
 print("value ``choose(true,-0.0,1.0)``");
 print(9223372036854775807+1== -9223372036854775808);
 print((-9223372036854775808)/(-1)== -9223372036854775808);
 print((-9223372036854775808).magnitude== -9223372036854775808);
 print((-7)/3== -2 && (-7)%3== -1 && (-7).modulo(3)==2 && 3.divides(12));
 print(1^(-2)==1 && (-1)^(-3)== -1 && 2.powerOfInteger(10)==1024);
 print(9007199254740991.float==9007199254740991.0 && (-9007199254740991).float== -9007199254740991.0);
 print(9007199254740992.nearestFloat==9007199254740992.0 && 9007199254740993.nearestFloat==9007199254740992.0);
 print(9007199254740991==9007199254740991.0 && !(9007199254740992==9007199254740992.0));
 print(!(9007199254740992.0==9007199254740992) && 3.0.equals(3) && 3.equals(3.0));
 print(0.hash==0.0.hash && (-0.0).hash==0.hash && (-3).hash==(-3.0).hash);
 print((-1).hash==0 && 4294967296.hash==1);
 print((-9223372036854775808).predecessor==9223372036854775807 && 9223372036854775807.successor== -9223372036854775808);
 print(0.zero && 1.unit && 2.even && !3.even && 5.positive && (-5).negative && (-5).sign== -1);
 print(5.wholePart==5 && 5.fractionalPart==0 && 5.negated== -5 && (-5).magnitude==5);
 value nan=0.0/0.0;
 print(nan.undefined && !nan.infinite && !nan.finite && nan.sign==0 && !nan.positive && !nan.negative);
 print(0.0.strictlyPositive && (-0.0).strictlyNegative && (-0.0).sign==0 && 0.0== -0.0);
 print((-0.5).wholePart.strictlyNegative && (-1.0).fractionalPart.strictlyNegative);
 print((-5.5).wholePart== -5.0 && (-5.5).fractionalPart== -0.5 && (-5.5).magnitude==5.5);
 print(!(nan==nan) && !(nan<0.0) && !(nan>0.0) && !(nan<=0.0) && !(nan>=0.0));
 print((nan^0.0)==1.0 && !((-2.0)^0.5).finite && ((-1.0)^endless)==1.0 && ((-1)^endless).undefined && (nan^0).finite);
 print(((-0.0)^(-3)).strictlyNegative && ((-0.0)^(-2)).strictlyPositive);
 print((2.0^63).integer==9223372036854775807 && (-(2.0^63)).integer== -9223372036854775808);
 print((-1.5).integer== -1 && 4.float==4.0 && endless.string=="Infinity" && (-endless).string=="-Infinity" && nan.string=="NaN");
 print(2.plus(3)==5 && 2.minus(3)== -1 && 2.times(3)==6 && 7.divided(3)==2 && 2.power(3)==8);
 print(2.0.plus(3.0)==5.0 && 2.0.minus(3.0)== -1.0 && 2.0.times(3.0)==6.0 && 7.0.divided(2.0)==3.5 && 2.0.power(3.0)==8.0);
 print(2.plusInteger(3)==5 && 2.timesInteger(3)==6 && 2.0.plusInteger(3)==5.0 && 2.0.timesInteger(3)==6.0);
 print(2.compare(3)===smaller && 3.compare(3)===equal && 4.0.compare(3.0)===larger);
 print(2.smallerThan(3) && 2.notLargerThan(2) && 3.largerThan(2) && 3.notSmallerThan(3));
 print(2.0.smallerThan(3.0) && 2.0.notLargerThan(2.0) && 3.0.largerThan(2.0) && 3.0.notSmallerThan(3.0));
 print(!nan.smallerThan(1.0) && !nan.largerThan(1.0) && !nan.notLargerThan(1.0) && !nan.notSmallerThan(1.0));
 print(once(1.0)+once(2.0));
 variable Float f=1.0;print(f+=2);print(f-=0.5);print(f*=2);print(f/=5);
 variable Integer i=3;print(i+=(i+=2));print(i--);print(--i);print(i*=3);print(i/=2);print(i%=4);
}
