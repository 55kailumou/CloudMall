package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 按日新增用户与用户总数统计 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyUserStatsDTO implements Serializable {

    private LocalDate statDate;
    private long newUserCount;
    private long totalUserCount;
}
