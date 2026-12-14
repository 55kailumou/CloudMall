package com.cloudmall.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 客服与售后工单实体，映射 cloudmall_user.t_service_ticket
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_service_ticket")
public class ServiceTicket {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ticketNo;

    private Long userId;

    private String orderNo;

    private String type;

    private String title;

    private String content;

    private Integer status;

    private String replyContent;

    private Long handlerId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
