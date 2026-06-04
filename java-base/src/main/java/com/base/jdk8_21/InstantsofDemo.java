package com.base.jdk8_21;

import java.util.ArrayList;
import java.util.List;

public class InstantsofDemo {
    public static void main(String[] args) {
        List<Object> list = new ArrayList();
        list.add(1);
        list.add("abc");
        test( list);

    }

    public  static void  test(Object obj) {
        if (obj instanceof ArrayList<?> list) {
            for (Object o : list) {
                System.out.println(o);
            }
        }
    }
}
