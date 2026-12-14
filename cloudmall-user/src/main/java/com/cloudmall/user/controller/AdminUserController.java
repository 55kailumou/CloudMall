package com.cloudmall.user.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.TicketResolveRequest;
import com.cloudmall.user.dto.UserStatusUpdateRequest;
import com.cloudmall.user.service.ServiceTicketService;
import com.cloudmall.user.service.UserService;
import com.cloudmall.user.vo.TicketVO;
import com.cloudmall.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "CloudMall-Admin-User", description = "管理员用户与工单后台")
@RequireAdmin
@RestController
@RequestMapping("/api/user/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final ServiceTicketService ticketService;

    @Operation(summary = "后台分页检索用户")
    @GetMapping("/users")
    public Result<PageResult<UserVO>> queryUsers(
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(userService.pageUsers(pageNum, pageSize, keyword, role, status));
    }

    @Operation(summary = "启用或禁用指定用户")
    @OperationLog(module = "后台用户管理", action = "变更用户状态")
    @PutMapping("/users/{id}/status")
    public Result<Void> toggleUserStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody UserStatusUpdateRequest req) {
        userService.updateUserStatus(UserContext.getUserId(), id, req.getStatus());
        return Result.ok();
    }

    @Operation(summary = "后台分页检索全部工单")
    @GetMapping("/tickets")
    public Result<PageResult<TicketVO>> queryTickets(
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(ticketService.pageAdminTickets(pageNum, pageSize, status, type, keyword));
    }

    @Operation(summary = "管理员受理工单 (0->1)")
    @OperationLog(module = "后台工单处理", action = "受理工单")
    @PutMapping("/tickets/{id}/accept")
    public Result<TicketVO> acceptTicket(@PathVariable("id") Long id) {
        return Result.ok(ticketService.acceptTicket(UserContext.getUserId(), id));
    }

    @Operation(summary = "管理员回复并解决工单 (1->2)")
    @OperationLog(module = "后台工单处理", action = "回复解决工单")
    @PutMapping("/tickets/{id}/resolve")
    public Result<TicketVO> resolveTicket(
            @PathVariable("id") Long id,
            @Valid @RequestBody TicketResolveRequest req) {
        return Result.ok(ticketService.resolveTicket(UserContext.getUserId(), id, req.getReplyContent()));
    }

    @Operation(summary = "管理员归档关闭工单 (2->3)")
    @OperationLog(module = "后台工单处理", action = "归档关闭工单")
    @PutMapping("/tickets/{id}/close")
    public Result<TicketVO> closeTicket(@PathVariable("id") Long id) {
        return Result.ok(ticketService.closeTicketByAdmin(UserContext.getUserId(), id));
    }
}
