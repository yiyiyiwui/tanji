package com.tanji;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.tanji.mapper")
public class TanjiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TanjiApplication.class, args);
    }

}
