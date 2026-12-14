package com.cloudmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.constant.AuthConstants;
import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.dto.internal.UserCouponOverviewDTO;
import com.cloudmall.common.dto.internal.UserOrderOverviewDTO;
import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.common.util.DesensitizeUtils;
import com.cloudmall.common.util.JwtUtils;
import com.cloudmall.common.util.PasswordUtils;
import com.cloudmall.user.dto.LoginRequest;
import com.cloudmall.user.dto.ProfileUpdateRequest;
import com.cloudmall.user.dto.RegisterRequest;
import com.cloudmall.user.entity.Address;
import com.cloudmall.user.entity.ServiceTicket;
import com.cloudmall.user.entity.User;
import com.cloudmall.user.enums.TicketStatus;
import com.cloudmall.user.feign.OperationFeignClient;
import com.cloudmall.user.feign.OrderFeignClient;
import com.cloudmall.user.mapper.AddressMapper;
import com.cloudmall.user.mapper.ServiceTicketMapper;
import com.cloudmall.user.mapper.UserMapper;
import com.cloudmall.user.service.UserService;
import com.cloudmall.user.vo.LoginVO;
import com.cloudmall.user.vo.UserOverviewVO;
import com.cloudmall.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户与认证业务实现（含跨服务个人中心聚合与降级容错）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final AddressMapper addressMapper;
    private final ServiceTicketMapper serviceTicketMapper;
    private final OrderFeignClient orderFeignClient;
    private final OperationFeignClient operationFeignClient;

    @Override
    public UserVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.USER_ALREADY_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(PasswordUtils.encode(request.getPassword()));
        user.setNickname(request.getNickname().trim());
        user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        user.setRole(AuthConstants.ROLE_USER);
        user.setStatus(1);
        user.setCreateTime(now);
        user.setUpdateTime(now);

        userMapper.insert(user);
        return UserVO.fromEntity(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String username = request.getUsername().trim();
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        if (!PasswordUtils.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String token = JwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new LoginVO(token, UserVO.fromEntity(user));
    }

    @Override
    public UserVO getProfile(Long userId) {
        return UserVO.fromEntity(requireUser(userId));
    }

    @Override
    public UserVO updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = requireUser(userId);

        if (StringUtils.hasText(request.getNickname())) {
            user.setNickname(request.getNickname().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        }
        if (StringUtils.hasText(request.getNewPassword())) {
            String newPwd = request.getNewPassword().trim();
            if (newPwd.length() < 6 || newPwd.length() > 32) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "新密码长度需在6~32个字符之间");
            }
            if (!StringUtils.hasText(request.getOldPassword())
                    || !PasswordUtils.matches(request.getOldPassword(), user.getPasswordHash())) {
                throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "原密码不正确");
            }
            user.setPasswordHash(PasswordUtils.encode(newPwd));
        }

        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        return UserVO.fromEntity(user);
    }

    @Override
    public UserOverviewVO getUserOverview(Long userId) {
        UserVO userVO = getProfile(userId);

        long addressCount = safeCount(addressMapper.selectCount(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId)));
        long openTicketCount = safeCount(serviceTicketMapper.selectCount(new LambdaQueryWrapper<ServiceTicket>()
                .eq(ServiceTicket::getUserId, userId)
                .in(ServiceTicket::getStatus,
                        TicketStatus.PENDING.getCode(),
                        TicketStatus.PROCESSING.getCode())));

        long unpaidOrderCount = 0;
        long toReceiveOrderCount = 0;
        long totalOrderCount = 0;
        long availableCouponCount = 0;
        boolean degraded = false;

        try {
            Result<UserOrderOverviewDTO> orderResult = orderFeignClient.getUserOverview(userId);
            if (orderResult != null && orderResult.getCode() == ErrorCode.SUCCESS.getCode() && orderResult.getData() != null) {
                UserOrderOverviewDTO dto = orderResult.getData();
                unpaidOrderCount = dto.getUnpaidCount();
                toReceiveOrderCount = dto.getToReceiveCount();
                totalOrderCount = dto.getTotalOrderCount();
            } else {
                degraded = true;
                log.warn("个人中心聚合订单概览返回异常结果，已触发降级: userId={}, result={}", userId, orderResult);
            }
        } catch (Exception ex) {
            degraded = true;
            log.warn("个人中心调用 cloudmall-order 失败，已降级返回0: userId={}, err={}", userId, ex.getMessage());
        }

        try {
            Result<UserCouponOverviewDTO> couponResult = operationFeignClient.getUserCouponOverview(userId);
            if (couponResult != null && couponResult.getCode() == ErrorCode.SUCCESS.getCode() && couponResult.getData() != null) {
                availableCouponCount = couponResult.getData().getAvailableCount();
            } else {
                degraded = true;
                log.warn("个人中心聚合优惠券概览返回异常结果，已触发降级: userId={}, result={}", userId, couponResult);
            }
        } catch (Exception ex) {
            degraded = true;
            log.warn("个人中心调用 cloudmall-operation 失败，已降级返回0: userId={}, err={}", userId, ex.getMessage());
        }

        return new UserOverviewVO(
                userVO,
                addressCount,
                openTicketCount,
                unpaidOrderCount,
                toReceiveOrderCount,
                totalOrderCount,
                availableCouponCount,
                degraded
        );
    }

    @Override
    public PageResult<UserVO> pageUsers(long pageNum, long pageSize, String keyword, String role, Integer status) {
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(User::getUsername, kw)
                    .or().like(User::getNickname, kw)
                    .or().like(User::getPhone, kw));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role.trim());
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getId);

        Page<User> resultPage = userMapper.selectPage(page, wrapper);
        List<UserVO> records = resultPage.getRecords().stream()
                .map(UserVO::fromEntity)
                .toList();
        return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(), records);
    }

    @Override
    public void updateUserStatus(Long operatorId, Long targetUserId, Integer status) {
        if (operatorId != null && operatorId.equals(targetUserId) && Integer.valueOf(0).equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "管理员不能禁用自己的账号");
        }
        User target = requireUser(targetUserId);
        target.setStatus(status);
        target.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(target);
    }

    @Override
    public Map<Long, UserSimpleDTO> batchGetUserSimple(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> distinctIds = userIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (distinctIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectBatchIds(distinctIds);
        return users.stream().collect(Collectors.toMap(
                User::getId,
                u -> new UserSimpleDTO(
                        u.getId(),
                        u.getUsername(),
                        u.getNickname(),
                        DesensitizeUtils.maskPhone(u.getPhone()),
                        u.getRole(),
                        u.getStatus()
                ),
                (a, b) -> a
        ));
    }

    @Override
    public DailyUserStatsDTO getDailyUserStats(LocalDate statDate) {
        LocalDate target = statDate == null ? LocalDate.now() : statDate;
        LocalDateTime start = target.atStartOfDay();
        LocalDateTime end = target.plusDays(1).atStartOfDay();
        long newUserCount = userMapper.countNewUsersBetween(start, end);
        long totalUserCount = safeCount(userMapper.selectCount(null));
        return new DailyUserStatsDTO(target, newUserCount, totalUserCount);
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private long safeCount(Long count) {
        return count == null ? 0L : count;
    }
}
