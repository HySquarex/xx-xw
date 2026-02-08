package com.study.ss.rwsplit;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.study.ss.rwsplit.mapper")
public class RwSplitApplication {

    public static void main(String[] args) {
        SpringApplication.run(RwSplitApplication.class, args);
    }

}
