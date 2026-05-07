package com.library;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.File;

@SpringBootApplication
@MapperScan("com.library.mapper")
public class LibraryApplication {

    public static void main(String[] args) {
        new File("./data").mkdirs();
        SpringApplication.run(LibraryApplication.class, args);
    }
}
