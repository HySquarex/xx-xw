package com.base.designmodel.singleton;

/**
 * 饿汉式
 * 提前创建对象，如果创建出来的对象不需要，则造成内存浪费
 * @author hanyangyang
 * @since 2026/3/9
 **/
public class SingletonDemo1 {
    private static SingletonDemo1 instance = new SingletonDemo1();
    private SingletonDemo1(){}
    public static SingletonDemo1 getInstance(){
        return instance;
    }
}
