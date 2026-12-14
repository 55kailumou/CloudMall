package com.cloudmall.common.config;

import com.cloudmall.common.aspect.OperationLogAspect;
import com.cloudmall.common.aspect.RequireAdminAspect;
import com.cloudmall.common.handler.GlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;

/**
 * 公共模块自动装配（仅对 Servlet Web 微服务生效，Gateway WebFlux 不加载）
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import({
        GlobalExceptionHandler.class,
        OperationLogAspect.class,
        RequireAdminAspect.class,
        CommonWebMvcConfig.class,
        MybatisPlusConfig.class
})
public class CommonServletAutoConfiguration {
}
