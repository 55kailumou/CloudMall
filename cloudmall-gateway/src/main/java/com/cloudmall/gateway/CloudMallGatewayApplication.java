package com.cloudmall.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * CloudMall 统一网关启动类
 */
@SpringBootApplication
@EnableDiscoveryClient
public class CloudMallGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudMallGatewayApplication.class, args);
    }
}
