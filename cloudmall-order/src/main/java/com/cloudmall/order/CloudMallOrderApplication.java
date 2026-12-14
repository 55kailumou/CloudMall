package com.cloudmall.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 购物车与订单交易微服务启动类（成员 B 负责）
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudmall.order.feign")
@MapperScan("com.cloudmall.order.mapper")
public class CloudMallOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudMallOrderApplication.class, args);
    }
}
