package com.cloudmall.user.vo;

import com.cloudmall.common.util.DesensitizeUtils;
import com.cloudmall.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户脱敏视图对象（绝不包含密码哈希）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String role;
    private Integer status;
    private LocalDateTime createTime;

    public static UserVO fromEntity(User user) {
        if (user == null) {
            return null;
        }
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                DesensitizeUtils.maskPhone(user.getPhone()),
                user.getRole(),
                user.getStatus(),
                user.getCreateTime()
        );
    }
}
