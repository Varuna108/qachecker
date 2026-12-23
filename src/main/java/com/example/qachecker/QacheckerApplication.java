package com.example.qachecker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class QacheckerApplication {

    public static void main(String[] args) {
        SpringApplication.run(QacheckerApplication.class, args);
    }
}