package com.base.designmodel.singleton;

/**
 * @author hanyangyang
 * @since 2026/3/9
 **/
public class SingletonDemo3 {
    private SingletonDemo3(){}

    /**
     * 静态内部类只有在真正访问的时候才后被加载，加载之后才会初始化静态 变量，而线程安全由Jvm保证，也可以实现懒加载单利对象
     */
    private static class SingletonHolder{
        private static final SingletonDemo3 INSTANCE = new SingletonDemo3();
    }

    public SingletonDemo3 getInstance(){
        return SingletonHolder.INSTANCE;
    }
}
