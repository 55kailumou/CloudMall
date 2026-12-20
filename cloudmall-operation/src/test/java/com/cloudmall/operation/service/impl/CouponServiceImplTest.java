package com.cloudmall.operation.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.operation.entity.Coupon;
import com.cloudmall.operation.entity.CouponRecord;
import com.cloudmall.operation.mapper.CouponMapper;
import com.cloudmall.operation.mapper.CouponRecordMapper;
import com.cloudmall.operation.vo.CouponRecordVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceImplTest {

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Coupon.class);
        assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, CouponRecord.class);
    }

    @Mock
    private CouponMapper couponMapper;

    @Mock
    private CouponRecordMapper couponRecordMapper;

    @InjectMocks
    private CouponServiceImpl couponService;

    private Coupon coupon(Long id, String threshold, String discount, int remaining, int status) {
        LocalDateTime now = LocalDateTime.now();
        return new Coupon(id, "满减券", new BigDecimal(threshold), new BigDecimal(discount),
                100, remaining, now.minusDays(1), now.plusDays(7), status);
    }

    @Test
    @DisplayName("领取优惠券成功并原子扣减库存")
    void receiveCouponSuccess() {
        when(couponMapper.selectById(8L)).thenReturn(coupon(8L, "100", "10", 5, 1));
        when(couponRecordMapper.selectOne(any())).thenReturn(null);
        when(couponMapper.decreaseRemaining(8L)).thenReturn(1);
        when(couponRecordMapper.insert(any(CouponRecord.class))).thenAnswer(invocation -> {
            CouponRecord record = invocation.getArgument(0);
            record.setId(1L);
            return 1;
        });

        CouponRecordVO vo = couponService.receiveCoupon(2L, 8L);

        assertEquals(8L, vo.getCouponId());
        assertEquals("满减券", vo.getCouponName());
        verify(couponMapper).decreaseRemaining(8L);
    }

    @Test
    @DisplayName("重复领取同一张券被拒绝")
    void receiveCouponDuplicateRejected() {
        when(couponMapper.selectById(8L)).thenReturn(coupon(8L, "100", "10", 5, 1));
        when(couponRecordMapper.selectOne(any())).thenReturn(new CouponRecord(1L, 8L, 2L, null, 0,
                LocalDateTime.now(), null));

        BusinessException ex = assertThrows(BusinessException.class, () -> couponService.receiveCoupon(2L, 8L));

        assertTrue(ex.getMessage().contains("已领取"));
        verify(couponMapper, never()).decreaseRemaining(any());
    }

    @Test
    @DisplayName("库存耗尽时领取失败")
    void receiveCouponSoldOut() {
        when(couponMapper.selectById(8L)).thenReturn(coupon(8L, "100", "10", 1, 1));
        when(couponRecordMapper.selectOne(any())).thenReturn(null);
        when(couponMapper.decreaseRemaining(8L)).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> couponService.receiveCoupon(2L, 8L));

        assertEquals(ErrorCode.COUPON_UNAVAILABLE.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("未达满减门槛不可用")
    void useCouponBelowThreshold() {
        CouponRecord record = new CouponRecord(1L, 8L, 2L, null, 0, LocalDateTime.now(), null);
        when(couponRecordMapper.selectById(1L)).thenReturn(record);
        when(couponMapper.selectById(8L)).thenReturn(coupon(8L, "100", "10", 5, 1));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> couponService.useCoupon(1L, 2L, "CM20261214001", new BigDecimal("88.00")));

        assertEquals(ErrorCode.COUPON_UNAVAILABLE.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("核销成功返回抵扣金额")
    void useCouponSuccess() {
        CouponRecord record = new CouponRecord(1L, 8L, 2L, null, 0, LocalDateTime.now(), null);
        when(couponRecordMapper.selectById(1L)).thenReturn(record);
        when(couponMapper.selectById(8L)).thenReturn(coupon(8L, "100", "10", 5, 1));
        when(couponRecordMapper.update(any(), any())).thenReturn(1);

        BigDecimal discount = couponService.useCoupon(1L, 2L, "CM20261214001", new BigDecimal("199.00"));

        assertEquals(new BigDecimal("10"), discount);
    }

    @Test
    @DisplayName("已使用的券不可重复核销")
    void useCouponAlreadyUsed() {
        CouponRecord record = new CouponRecord(1L, 8L, 2L, "CM001", 1, LocalDateTime.now(), LocalDateTime.now());
        when(couponRecordMapper.selectById(1L)).thenReturn(record);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> couponService.useCoupon(1L, 2L, "CM002", new BigDecimal("199.00")));

        assertEquals(ErrorCode.COUPON_UNAVAILABLE.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("返还非已使用状态的券为幂等跳过")
    void refundCouponIdempotent() {
        when(couponRecordMapper.selectById(1L))
                .thenReturn(new CouponRecord(1L, 8L, 2L, null, 0, LocalDateTime.now(), null));

        couponService.refundCoupon(1L, "CM001");

        verify(couponRecordMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("我的优惠券列表将过期的未使用券展示为已过期")
    void listMyCouponsMarksExpired() {
        CouponRecord record = new CouponRecord(1L, 8L, 2L, null, 0, LocalDateTime.now().minusDays(30), null);
        Coupon expired = new Coupon(8L, "过期券", new BigDecimal("100"), new BigDecimal("10"), 100, 0,
                LocalDateTime.now().minusDays(60), LocalDateTime.now().minusDays(1), 1);
        when(couponRecordMapper.selectList(any())).thenReturn(List.of(record));
        when(couponMapper.selectBatchIds(any())).thenReturn(List.of(expired));

        List<CouponRecordVO> list = couponService.listMyCoupons(2L, 2);

        assertEquals(1, list.size());
        assertEquals(2, list.get(0).getStatus());
        assertEquals("已过期", list.get(0).getStatusDesc());
    }
}
