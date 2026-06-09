package com.sgt;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.sgt.common.mapper")
public class SGTApplication {

    public static void main(String[] args) {
        SpringApplication.run(SGTApplication.class, args);
    }
}
