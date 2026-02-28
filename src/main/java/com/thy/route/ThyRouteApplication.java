package com.thy.route;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class ThyRouteApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThyRouteApplication.class, args);
    }
}
