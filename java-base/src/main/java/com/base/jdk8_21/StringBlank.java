package com.base.jdk8_21;

public class StringBlank {
    public static void main(String[] args) {
        String black = """
                不用再使用转移符号进行拼接了，
                直接就可以原样输出了，在写sql或者json字符串的时候就比较适合
                """;

        // 增加了一些api 可以直接判断是否为空之类的操作
        System.out.println(black.isBlank());
        System.out.println(black.isEmpty());
    }
}
