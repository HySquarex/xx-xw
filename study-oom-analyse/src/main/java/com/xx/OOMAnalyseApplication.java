package com.xx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;

@ServletComponentScan(basePackages = "com.xx")
@SpringBootApplication
public class OOMAnalyseApplication {
    public static void main(String[] args) {
        SpringApplication.run(OOMAnalyseApplication.class);
    }
}