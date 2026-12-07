package com.example.insuranceobject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class InsuranceObjectApplication {
    public static void main(String[] a) {
        SpringApplication.run(InsuranceObjectApplication.class, a);
    }
}
