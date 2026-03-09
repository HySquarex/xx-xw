package com.study.nativebatis;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.study.nativebatis.mapper")
public class NativeMybatisApplication {

    public static void main(String[] args) {
        SpringApplication.run(NativeMybatisApplication.class, args);
    }

}
