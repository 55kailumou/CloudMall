package com.cloudmall.common.aspect;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.util.DesensitizeUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spring AOP 操作日志切面：记录耗时、操作人、请求路径、脱敏参数与执行结果
 */
@Slf4j
@Aspect
@RequiredArgsConstructor
public class OperationLogAspect {

    private final ObjectMapper objectMapper;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        String uri = "";
        String method = "";
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            uri = request.getRequestURI();
            method = request.getMethod();
        }

        Long userId = UserContext.getUserId();
        String username = UserContext.getUsername();
        String paramsJson = buildMaskedParams(joinPoint);

        try {
            Object result = joinPoint.proceed();
            long cost = System.currentTimeMillis() - start;
            log.info("[OperationLog] module={} action={} userId={} username={} {} {} params={} status=SUCCESS cost={}ms",
                    operationLog.module(), operationLog.action(), userId, username, method, uri, paramsJson, cost);
            return result;
        } catch (Throwable ex) {
            long cost = System.currentTimeMillis() - start;
            log.warn("[OperationLog] module={} action={} userId={} username={} {} {} params={} status=FAIL error={} cost={}ms",
                    operationLog.module(), operationLog.action(), userId, username, method, uri, paramsJson, ex.getMessage(), cost);
            throw ex;
        }
    }

    private String buildMaskedParams(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String[] paramNames = signature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return "{}";
        }
        Map<String, Object> masked = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg instanceof ServletRequest || arg instanceof ServletResponse
                    || arg instanceof MultipartFile || arg instanceof BindingResult) {
                continue;
            }
            String key = (paramNames != null && i < paramNames.length) ? paramNames[i] : "arg" + i;
            if (DesensitizeUtils.isSensitiveKey(key)) {
                masked.put(key, "******");
            } else {
                masked.put(key, maskObjectFields(arg));
            }
        }
        try {
            return objectMapper.writeValueAsString(masked);
        } catch (Exception ex) {
            return masked.toString();
        }
    }

    @SuppressWarnings("unchecked")
    private Object maskObjectFields(Object value) {
        if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean) {
            return value;
        }
        try {
            Map<String, Object> map = objectMapper.convertValue(value, LinkedHashMap.class);
            map.replaceAll((k, v) -> DesensitizeUtils.isSensitiveKey(k) ? "******" : v);
            return map;
        } catch (IllegalArgumentException ex) {
            return String.valueOf(value);
        }
    }
}
