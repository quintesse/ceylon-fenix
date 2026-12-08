shared class VariadicCallableProvider() {
    shared Integer(Integer*) escape(Integer captured) {
        value target=(Integer* tail)=>captured+(tail[0] else 100);
        return target;
    }

    shared Integer(Integer,Integer,Integer,Integer,Integer*) escapeFour(Integer captured) {
        value target=(Integer a,Integer b,Integer c,Integer d,Integer* tail)=>captured+a+b+c+d+(tail[0] else 100);
        return target;
    }

    shared Integer(Integer+) escapeNonempty(Integer captured) {
        value target=(Integer+ tail)=>captured+tail[0];
        return target;
    }
}
