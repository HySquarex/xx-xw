package com.base.designmodel.singleton;

/**
 * 懒汉式
 * volatile 保证了可见性，并禁止指令重排，保证了双重检查锁的正确性
 * 创建对象的步骤
 * 1、分配空间
 * 2、初始化对象
 * 3、将对象指向空间
 * 指令重排之后会导致先执3再执行2，导致虽然instance不为空，但是对象还没有初始化完成，
 * 然后在使用对象的时候就会出现问题
 * @author hanyangyang
 * @since 2026/3/9
 **/
public class SingletonDemo2 {
    private static volatile SingletonDemo2 instance;
    private SingletonDemo2(){}

    public SingletonDemo2 getInstance(){
        if(instance == null){
            synchronized (SingletonDemo2.class){
                if(instance == null){
                    instance = new SingletonDemo2();
                }
            }
        }
        return instance;
    }
}
