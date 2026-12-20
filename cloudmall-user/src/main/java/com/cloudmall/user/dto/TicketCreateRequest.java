package com.cloudmall.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交客服工单请求 DTO
 */
@Data
public class TicketCreateRequest {

    @NotBlank(message = "工单类型不能为空")
    private String type;

    @NotBlank(message = "工单标题不能为空")
    @Size(max = 100, message = "工单标题不能超过100个字符")
    private String title;

    @NotBlank(message = "问题描述不能为空")
    @Size(max = 2000, message = "问题描述不能超过2000个字符")
    private String content;

    @Size(max = 32, message = "关联订单号长度不能超过32个字符")
    private String orderNo;
}
