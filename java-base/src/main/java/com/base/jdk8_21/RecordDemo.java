package com.base.jdk8_21;

/**
 * 直接作用
 */
public class RecordDemo{
    public static void main(String[] args) {
        RecordPojo pojo = new RecordPojo(1, "张三");
        System.out.println(pojo.id());
        pojo.test();
        System.out.println(pojo);
    }
}

/**
 * 可以作为传输对象使用，不支持修改属性
 * @param id
 * @param name
 */
record RecordPojo(int id,String name){
    public void test(){
        System.out.println(name);
    }
}
