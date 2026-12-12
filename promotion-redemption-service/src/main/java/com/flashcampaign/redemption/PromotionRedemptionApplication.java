package com.flashcampaign.redemption;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class PromotionRedemptionApplication {

    public static void main(String[] args) {
        SpringApplication.run(PromotionRedemptionApplication.class, args);
    }
}
