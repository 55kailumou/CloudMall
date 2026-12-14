package com.cloudmall.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员回复解决工单请求 DTO
 */
@Data
public class TicketResolveRequest {

    @NotBlank(message = "回复内容不能为空")
    @Size(max = 2000, message = "回复内容不能超过2000个字符")
    private String replyContent;
}
