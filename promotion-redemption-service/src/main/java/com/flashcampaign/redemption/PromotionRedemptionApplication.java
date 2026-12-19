package com.flashcampaign.redemption;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.flashcampaign.redemption.integration.catalog.client")
@EnableScheduling
public class PromotionRedemptionApplication {

    public static void main(String[] args) {
        SpringApplication.run(PromotionRedemptionApplication.class, args);
    }
}
