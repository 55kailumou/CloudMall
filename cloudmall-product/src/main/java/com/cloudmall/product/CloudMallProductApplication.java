package com.cloudmall.product;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 商品与库存微服务启动类（支持双实例端口验证负载均衡）
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.cloudmall.product.feign")
@MapperScan("com.cloudmall.product.mapper")
public class CloudMallProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudMallProductApplication.class, args);
    }
}
