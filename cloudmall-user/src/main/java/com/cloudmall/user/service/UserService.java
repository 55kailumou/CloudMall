package com.cloudmall.user.service;

import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.user.dto.LoginRequest;
import com.cloudmall.user.dto.ProfileUpdateRequest;
import com.cloudmall.user.dto.RegisterRequest;
import com.cloudmall.user.vo.LoginVO;
import com.cloudmall.user.vo.UserOverviewVO;
import com.cloudmall.user.vo.UserVO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 用户与认证业务接口
 */
public interface UserService {

    UserVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    UserVO getProfile(Long userId);

    UserVO updateProfile(Long userId, ProfileUpdateRequest request);

    UserOverviewVO getUserOverview(Long userId);

    PageResult<UserVO> pageUsers(long pageNum, long pageSize, String keyword, String role, Integer status);

    void updateUserStatus(Long operatorId, Long targetUserId, Integer status);

    Map<Long, UserSimpleDTO> batchGetUserSimple(List<Long> userIds);

    DailyUserStatsDTO getDailyUserStats(LocalDate statDate);
}
