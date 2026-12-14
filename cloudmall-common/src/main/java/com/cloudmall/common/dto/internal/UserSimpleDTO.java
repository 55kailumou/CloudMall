package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 内部跨服务用户精简 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSimpleDTO implements Serializable {

    private Long id;
    private String username;
    private String nickname;
    private String phone;
    private String role;
    private Integer status;
}
