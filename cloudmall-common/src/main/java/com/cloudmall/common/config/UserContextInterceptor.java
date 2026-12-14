package com.cloudmall.common.config;

import com.cloudmall.common.constant.AuthConstants;
import com.cloudmall.common.context.LoginUser;
import com.cloudmall.common.context.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 从网关透传的请求头中提取当前登录用户并写入 UserContext
 */
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userIdHeader = request.getHeader(AuthConstants.HEADER_USER_ID);
        if (userIdHeader != null && !userIdHeader.isBlank()) {
            try {
                Long userId = Long.parseLong(userIdHeader.trim());
                String username = request.getHeader(AuthConstants.HEADER_USERNAME);
                String role = request.getHeader(AuthConstants.HEADER_USER_ROLE);
                UserContext.set(new LoginUser(userId, username, role));
            } catch (NumberFormatException ignored) {
                UserContext.clear();
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
