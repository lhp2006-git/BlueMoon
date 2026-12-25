package com.bluemoon;

import com.bluemoon.payment.provider.VnpaySandboxProperties;
import com.bluemoon.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, VnpaySandboxProperties.class})
public class BlueMoonApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlueMoonApplication.class, args);
    }
}
