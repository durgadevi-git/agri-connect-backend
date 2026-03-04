package com.agriconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AgriConnectApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgriConnectApplication.class, args);
        System.out.println("\n🌾 ====================================");
        System.out.println("   AGRI CONNECT HUB - SPRING BOOT");
        System.out.println("🌾 ====================================");
        System.out.println("🚀 Server: http://localhost:8080");
        System.out.println("🌾 ====================================\n");
    }
}
