/** Controls exposing where ordinary javac differs from Ceylon admission. */
public class JavaSemantics {
    interface Root { default String f(){return "root";} }
    interface Left extends Root { default String f(){return "left";} }
    interface Right extends Root {}
    static final class Diamond implements Left,Right {}
    interface UnrelatedLeft { default String f(){return "left";} }
    interface UnrelatedRight { default String f(){return "right";} }
    static final class Resolved implements UnrelatedLeft,UnrelatedRight { public String f(){return "class";} }
    interface Parent {} static final class Child implements Parent {}
    interface Factory { default Parent get(){return new Child();} }
    static final class Covariant implements Factory { public Child get(){return new Child();} }
    public static void main(String[] args){
        System.out.println(new Diamond().f());
        System.out.println(new Resolved().f());
        Factory f=new Covariant();System.out.println(f.get() instanceof Child);
    }
}
