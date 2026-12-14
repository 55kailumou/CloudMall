package com.cloudmall.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.cloudmall.common.dto.internal.UserCouponOverviewDTO;
import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.common.util.JwtUtils;
import com.cloudmall.common.util.PasswordUtils;
import com.cloudmall.user.dto.LoginRequest;
import com.cloudmall.user.dto.RegisterRequest;
import com.cloudmall.user.entity.Address;
import com.cloudmall.user.entity.ServiceTicket;
import com.cloudmall.user.entity.User;
import com.cloudmall.user.feign.OperationFeignClient;
import com.cloudmall.user.feign.OrderFeignClient;
import com.cloudmall.user.mapper.AddressMapper;
import com.cloudmall.user.mapper.ServiceTicketMapper;
import com.cloudmall.user.mapper.UserMapper;
import com.cloudmall.user.service.impl.UserServiceImpl;
import com.cloudmall.user.vo.LoginVO;
import com.cloudmall.user.vo.UserOverviewVO;
import com.cloudmall.user.vo.UserVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private AddressMapper addressMapper;
    @Mock
    private ServiceTicketMapper serviceTicketMapper;
    @Mock
    private OrderFeignClient orderFeignClient;
    @Mock
    private OperationFeignClient operationFeignClient;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, Address.class);
        TableInfoHelper.initTableInfo(assistant, ServiceTicket.class);
    }

    @Test
    void testRegisterSuccessAndPhoneDesensitized() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(10L);
            return 1;
        });

        RegisterRequest req = new RegisterRequest();
        req.setUsername("charlie");
        req.setPassword("123456");
        req.setNickname("查理");
        req.setPhone("13912345678");

        UserVO vo = userService.register(req);

        assertEquals(10L, vo.getId());
        assertEquals("charlie", vo.getUsername());
        assertEquals("139****5678", vo.getPhone());
        assertEquals("USER", vo.getRole());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertTrue(PasswordUtils.matches("123456", captor.getValue().getPasswordHash()));
    }

    @Test
    void testRegisterDuplicateUsernameRejected() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setPassword("123456");
        req.setNickname("爱丽丝");

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.register(req));
        assertEquals(ErrorCode.USER_ALREADY_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void testLoginSuccessWrongPasswordAndDisabledUser() {
        User dbUser = new User(2L, "alice", PasswordUtils.encode("123456"),
                "爱丽丝", "13800138001", "USER", 1, LocalDateTime.now(), LocalDateTime.now());
        when(userMapper.selectOne(any())).thenReturn(dbUser);

        LoginRequest okReq = new LoginRequest();
        okReq.setUsername("alice");
        okReq.setPassword("123456");
        LoginVO loginVO = userService.login(okReq);
        assertTrue(JwtUtils.isValid(loginVO.getToken()));
        assertEquals("138****8001", loginVO.getUser().getPhone());

        LoginRequest badPwd = new LoginRequest();
        badPwd.setUsername("alice");
        badPwd.setPassword("wrong");
        BusinessException pwdEx = assertThrows(BusinessException.class, () -> userService.login(badPwd));
        assertEquals(ErrorCode.INVALID_CREDENTIALS.getCode(), pwdEx.getCode());

        dbUser.setStatus(0);
        BusinessException disEx = assertThrows(BusinessException.class, () -> userService.login(okReq));
        assertEquals(ErrorCode.USER_DISABLED.getCode(), disEx.getCode());
    }

    @Test
    void testAdminCannotDisableSelf() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.updateUserStatus(1L, 1L, 0));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), ex.getCode());
    }

    @Test
    void testOverviewAggregationNormalAndGracefulDegradation() {
        User dbUser = new User(2L, "alice", "hash", "爱丽丝", "13800138001", "USER", 1,
                LocalDateTime.now(), LocalDateTime.now());
        when(userMapper.selectById(2L)).thenReturn(dbUser);
        when(addressMapper.selectCount(any())).thenReturn(2L);
        when(serviceTicketMapper.selectCount(any())).thenReturn(1L);

        // 1. 正常跨服务聚合
        when(orderFeignClient.getUserOverview(2L))
                .thenReturn(Result.ok(new UserOrderOverviewDTO(3L, 1L, 8L)));
        when(operationFeignClient.getUserCouponOverview(2L))
                .thenReturn(Result.ok(new UserCouponOverviewDTO(4L)));

        UserOverviewVO normal = userService.getUserOverview(2L);
        assertFalse(normal.isDegraded());
        assertEquals(3L, normal.getUnpaidOrderCount());
        assertEquals(4L, normal.getAvailableCouponCount());

        // 2. 下游不可用时自动降级返回 0，不抛异常
        when(orderFeignClient.getUserOverview(2L)).thenThrow(new RuntimeException("Connection refused"));
        UserOverviewVO degraded = userService.getUserOverview(2L);
        assertTrue(degraded.isDegraded());
        assertEquals(0L, degraded.getUnpaidOrderCount());
        assertEquals(4L, degraded.getAvailableCouponCount());
        assertEquals(2L, degraded.getAddressCount());
    }
}
