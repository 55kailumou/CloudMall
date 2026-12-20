package com.cloudmall.user.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.TicketCreateRequest;
import com.cloudmall.user.service.ServiceTicketService;
import com.cloudmall.user.vo.TicketVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "CloudMall-Ticket", description = "买家客服与售后工单")
@RestController
@RequestMapping("/api/user/tickets")
@RequiredArgsConstructor
public class ServiceTicketController {

    private final ServiceTicketService ticketService;

    @Operation(summary = "分页查询我的工单")
    @GetMapping
    public Result<PageResult<TicketVO>> listMine(
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(ticketService.pageMyTickets(requireUid(), pageNum, pageSize, status));
    }

    @Operation(summary = "查看工单详情")
    @GetMapping("/{id}")
    public Result<TicketVO> inspectTicket(@PathVariable("id") Long id) {
        return Result.ok(ticketService.getTicketDetail(requireUid(), UserContext.isAdmin(), id));
    }

    @Operation(summary = "提交新客服工单")
    @OperationLog(module = "客服工单", action = "买家提交工单")
    @PostMapping
    public Result<TicketVO> submitTicket(@Valid @RequestBody TicketCreateRequest req) {
        return Result.ok(ticketService.createTicket(requireUid(), req));
    }

    @Operation(summary = "买家确认关闭已解决工单")
    @OperationLog(module = "客服工单", action = "买家关闭工单")
    @PutMapping("/{id}/close")
    public Result<TicketVO> confirmClose(@PathVariable("id") Long id) {
        return Result.ok(ticketService.closeTicketByUser(requireUid(), id));
    }

    private Long requireUid() {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return uid;
    }
}
