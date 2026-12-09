package com.monitorx.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling        //updates det rahil api che for every 1minute
public class MonitorxBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MonitorxBackendApplication.class, args);
    }
}