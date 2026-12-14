package com.cloudmall.operation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 营销优惠券与经营统计微服务启动类（成员 B 负责）
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudmall.operation.feign")
@MapperScan("com.cloudmall.operation.mapper")
public class CloudMallOperationApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudMallOperationApplication.class, args);
    }
}
