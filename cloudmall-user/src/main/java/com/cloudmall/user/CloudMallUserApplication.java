package com.cloudmall.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 用户与客服微服务启动类
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudmall.user.feign")
@MapperScan("com.cloudmall.user.mapper")
public class CloudMallUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudMallUserApplication.class, args);
    }
}
