package com.base.jdk8_21;

import java.util.ArrayList;

public class VarDemo {
    public static void main(String[] args) {
        // 自动类型推断，不用再写前面的具体类型了
        var a = 1;
        var b = "String";
        var c = new ArrayList<>();

        c.add(a);
        c.add(b);

    }
}
