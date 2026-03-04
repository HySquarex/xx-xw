package com.study.mpp;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.study.mpp.mapper")
@SpringBootApplication
public class MpProjectApplication {

    public static void main(String[] args) {
        SpringApplication.run(MpProjectApplication.class, args);
    }

}
