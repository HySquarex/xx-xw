package com.study.esnotes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class EsNotesApplication {
    /**
     * 启动笔记学习应用。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(EsNotesApplication.class, args);
    }
}
