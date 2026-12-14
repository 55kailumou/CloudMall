package com.cloudmall.common.aspect;

import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;

/**
 * 管理员角色校验切面
 */
@Aspect
public class RequireAdminAspect {

    @Before("@within(requireAdmin) || @annotation(requireAdmin)")
    public void checkAdminRole(RequireAdmin requireAdmin) {
        if (!UserContext.isAdmin()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "需要管理员权限");
        }
    }
}
