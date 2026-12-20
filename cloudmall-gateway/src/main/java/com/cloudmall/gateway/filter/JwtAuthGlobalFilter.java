package com.cloudmall.gateway.filter;

import com.cloudmall.common.constant.AuthConstants;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.common.util.JwtUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 网关全局 JWT 鉴权、内部接口隔离与用户上下文透传过滤器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private static final List<String> AUTH_WHITELIST = List.of(
            "/api/user/auth/login",
            "/api/user/auth/register"
    );

    private static final List<String> DOC_WHITELIST = List.of(
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/*/v3/api-docs",
            "/*/v3/api-docs/**",
            "/swagger-resources/**",
            "/favicon.ico"
    );

    private static final List<String> PUBLIC_GET_WHITELIST = List.of(
            "/api/product/categories/**",
            "/api/product/products/**",
            "/api/product/ping",
            "/api/user/ping",
            "/api/order/ping",
            "/api/operation/ping"
    );

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // 1. 禁止外部通过网关访问内部 Feign 接口
        if (path.contains(AuthConstants.INTERNAL_PATH_PREFIX)) {
            return writeError(exchange.getResponse(), HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "禁止从外部访问内部接口");
        }

        // 2. 清除客户端可能伪造的下游透传请求头
        ServerHttpRequest sanitizedRequest = request.mutate()
                .headers(headers -> {
                    headers.remove(AuthConstants.HEADER_USER_ID);
                    headers.remove(AuthConstants.HEADER_USERNAME);
                    headers.remove(AuthConstants.HEADER_USER_ROLE);
                })
                .build();
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();

        // 3. 放行 CORS 预检请求与接口文档资源
        if (HttpMethod.OPTIONS.equals(method) || matchesAny(path, DOC_WHITELIST)) {
            return chain.filter(sanitizedExchange);
        }

        boolean isWhitelisted = matchesAny(path, AUTH_WHITELIST)
                || (HttpMethod.GET.equals(method) && matchesAny(path, PUBLIC_GET_WHITELIST));

        String authHeader = sanitizedRequest.getHeaders().getFirst(AuthConstants.HEADER_AUTHORIZATION);
        boolean hasBearerToken = authHeader != null && authHeader.startsWith(AuthConstants.BEARER_PREFIX);

        if (isWhitelisted && !hasBearerToken) {
            return chain.filter(sanitizedExchange);
        }

        if (!hasBearerToken) {
            return writeError(sanitizedExchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "请先登录后再访问");
        }

        String token = authHeader.substring(AuthConstants.BEARER_PREFIX.length()).trim();
        Claims claims;
        try {
            claims = JwtUtils.parseClaims(token);
        } catch (JwtException | IllegalArgumentException ex) {
            if (isWhitelisted) {
                return chain.filter(sanitizedExchange);
            }
            log.warn("网关 JWT 校验失败: path={}, reason={}", path, ex.getMessage());
            return writeError(sanitizedExchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "登录凭证无效或已过期");
        }

        Object userIdObj = claims.get(JwtUtils.CLAIM_USER_ID);
        String username = claims.get(JwtUtils.CLAIM_USERNAME, String.class);
        String role = claims.get(JwtUtils.CLAIM_ROLE, String.class);

        if (userIdObj == null) {
            return writeError(sanitizedExchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "登录凭证缺少用户标识");
        }

        // 4. 管理员路由统一拦截校验 ADMIN 角色
        if (path.contains("/admin/") && !AuthConstants.ROLE_ADMIN.equalsIgnoreCase(role)) {
            return writeError(sanitizedExchange.getResponse(), HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "仅管理员可访问该接口");
        }

        ServerHttpRequest authedRequest = sanitizedRequest.mutate()
                .header(AuthConstants.HEADER_USER_ID, String.valueOf(userIdObj))
                .header(AuthConstants.HEADER_USERNAME, username == null ? "" : username)
                .header(AuthConstants.HEADER_USER_ROLE, role == null ? AuthConstants.ROLE_USER : role)
                .build();

        return chain.filter(sanitizedExchange.mutate().request(authedRequest).build());
    }

    @Override
    public int getOrder() {
        return -100;
    }

    private boolean matchesAny(String path, List<String> patterns) {
        return patterns.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    private Mono<Void> writeError(ServerHttpResponse response, HttpStatus status, ErrorCode errorCode, String message) {
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-store");

        Result<Void> result = Result.fail(errorCode, message);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException ex) {
            bytes = ("{\"code\":" + errorCode.getCode() + ",\"message\":\"" + message + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
