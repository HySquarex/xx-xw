package com.base.designmodel.singleton;

/**
 * 枚举天然就是单例的，可以通过INSTANCE 调用这个类的所有方法，INSTANCE 就是一个可以代表SingletonDemo4的单例对象
 * @author hanyangyang
 * @since 2026/3/9
 **/
public enum SingletonDemo4 {
    INSTANCE;
    public void doSomething(){
        System.out.println("doSomething");
    }
}
