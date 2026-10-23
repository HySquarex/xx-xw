package com.xx.i18n.translation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 独立运行的内存翻译中心。
 */
@SpringBootApplication
public class TranslationApplication {

    /**
     * 启动翻译中心。
     *
     * @param args 服务启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(TranslationApplication.class, args);
    }
}
