package com.cloudmall.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.TicketCreateRequest;
import com.cloudmall.user.entity.ServiceTicket;
import com.cloudmall.user.entity.User;
import com.cloudmall.user.feign.OrderFeignClient;
import com.cloudmall.user.mapper.ServiceTicketMapper;
import com.cloudmall.user.mapper.UserMapper;
import com.cloudmall.user.service.impl.ServiceTicketServiceImpl;
import com.cloudmall.user.vo.TicketVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceTicketServiceImplTest {

    @Mock
    private ServiceTicketMapper serviceTicketMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private OrderFeignClient orderFeignClient;

    @InjectMocks
    private ServiceTicketServiceImpl ticketService;

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, ServiceTicket.class);
    }

    @Test
    void testCreateTicketWithOrderOwnershipAndDegradation() {
        User alice = new User(2L, "alice", "h", "爱丽丝", "13800138001", "USER", 1,
                LocalDateTime.now(), LocalDateTime.now());
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(alice));
        when(serviceTicketMapper.insert(any(ServiceTicket.class))).thenAnswer(inv -> {
            ServiceTicket t = inv.getArgument(0);
            t.setId(100L);
            return 1;
        });

        TicketCreateRequest req = new TicketCreateRequest();
        req.setType("咨询");
        req.setTitle("发货进度");
        req.setContent("请问何时发出");
        req.setOrderNo("CM202612140001");

        // 1. 订单不属于本人 -> 拒绝提交
        when(orderFeignClient.checkOrderOwner("CM202612140001", 2L)).thenReturn(Result.ok(false));
        BusinessException forbidden = assertThrows(BusinessException.class,
                () -> ticketService.createTicket(2L, req));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), forbidden.getCode());

        // 2. 订单属于本人 -> 创建成功
        when(orderFeignClient.checkOrderOwner("CM202612140001", 2L)).thenReturn(Result.ok(true));
        TicketVO created = ticketService.createTicket(2L, req);
        assertEquals(100L, created.getId());
        assertEquals(0, created.getStatus());
        assertEquals("待处理", created.getStatusDesc());

        // 3. 订单服务暂未上线 -> 降级放行不报错
        when(orderFeignClient.checkOrderOwner("CM202612140001", 2L))
                .thenThrow(new RuntimeException("Service down"));
        TicketVO degradedCreated = ticketService.createTicket(2L, req);
        assertEquals(0, degradedCreated.getStatus());
    }

    @Test
    void testTicketFullLifecycleAndIllegalJump() {
        User admin = new User(1L, "admin", "h", "系统管理员", "13800000001", "ADMIN", 1,
                LocalDateTime.now(), LocalDateTime.now());
        User alice = new User(2L, "alice", "h", "爱丽丝", "13800138001", "USER", 1,
                LocalDateTime.now(), LocalDateTime.now());
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(admin, alice));

        ServiceTicket ticket = new ServiceTicket(5L, "TK001", 2L, null, "投诉", "包装破损", "外盒挤压",
                0, null, null, LocalDateTime.now(), LocalDateTime.now());
        when(serviceTicketMapper.selectById(5L)).thenReturn(ticket);

        // 待处理(0) 不允许直接回复解决(2)
        BusinessException illegal = assertThrows(BusinessException.class,
                () -> ticketService.resolveTicket(1L, 5L, "直接解决"));
        assertEquals(ErrorCode.INVALID_TICKET_STATE.getCode(), illegal.getCode());

        // 0 -> 1 -> 2 -> 3 完整合法状态机流转
        TicketVO accepted = ticketService.acceptTicket(1L, 5L);
        assertEquals(1, accepted.getStatus());

        TicketVO resolved = ticketService.resolveTicket(1L, 5L, "已安排补发赠品");
        assertEquals(2, resolved.getStatus());
        assertEquals("已安排补发赠品", resolved.getReplyContent());

        TicketVO closed = ticketService.closeTicketByUser(2L, 5L);
        assertEquals(3, closed.getStatus());

        // 已关闭(3) 禁止重复关闭
        assertThrows(BusinessException.class, () -> ticketService.closeTicketByAdmin(1L, 5L));
    }
}
