package com.base.jdk8_21;

import java.awt.*;

public class SealedDemo {
}

final class Circle implements Shape {
    @Override
    public double area() {
        return 0;
    }
}

/**
 * 密封类，限制继承和实现的类
 */
sealed interface Shape permits Circle {
    double area();
}
