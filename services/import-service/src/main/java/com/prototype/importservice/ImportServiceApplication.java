package com.prototype.importservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

@SpringBootApplication
@EnableRetry
public class ImportServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ImportServiceApplication.class, args);
    }
}
