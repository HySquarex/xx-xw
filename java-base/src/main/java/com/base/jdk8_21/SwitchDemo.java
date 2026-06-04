package com.base.jdk8_21;

public class SwitchDemo {
    public static void main(String[] args) {

    }

    public static void switch4(RecordPojo a) {
        switch (a) {
            // 对record类进行解构
            case RecordPojo(int id, String name) when (id==1 && name.equals("张三"))-> {
                System.out.println("是张三");
            }
            default-> {
                System.out.println("default");

            }
        };
    }


    public static void switch3(Object a) {
        switch (a) {
            // 判断类型，并直接强转
            case Integer i -> {
                System.out.println(i*10);
            }
            case String str -> {
                String repeat = str.repeat(2);
                System.out.println(repeat);
            }
            default-> {
                System.out.println("default");

            }
        };

    }

    /**
     *
     * @param a
     */
    public static void switch2(int a) {
        int b = switch (a) {
            case 1 -> {
                System.out.println("1");
                yield 1;
            }
            case 2->{
                System.out.println("2");

                yield 2;}
            default-> {
                System.out.println("default");
                yield 0;
            }
        };
        System.out.println( b);

        int c = switch (a){
            case 1:
                System.out.println("1");
                yield 1;
            default:
                System.out.println("default");
                yield 0;
        };
    }
    public static void switch1(int a) {
        int b = switch (a) {
            case 1,2,3-> 1;
            case 10-> 10;
            default -> 0;
        };
        System.out.println( b);
    }

    public static void jdk8Switch(int a) {
        int b = 0;
        switch (a) {
            case 1:
                System.out.println("1");
                b = 1;
                break;
            case 2:
                System.out.println("2");
                b = 2;
                break;
            default:
                System.out.println("default");
                break;
        }
    }
}
