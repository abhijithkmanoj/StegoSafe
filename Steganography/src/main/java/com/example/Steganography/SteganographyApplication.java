package com.example.Steganography;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication // This is the tag that tells Spring to scan for your Controller and Service
public class SteganographyApplication {

    public static void main(String[] args) {
        // This single line starts the entire web server (Tomcat) and your app
        SpringApplication.run(SteganographyApplication.class, args);
    }
}