package com.cloudmall.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.operation.dto.CouponCreateRequest;
import com.cloudmall.operation.entity.Coupon;
import com.cloudmall.operation.entity.CouponRecord;
import com.cloudmall.operation.enums.CouponRecordStatus;
import com.cloudmall.operation.mapper.CouponMapper;
import com.cloudmall.operation.mapper.CouponRecordMapper;
import com.cloudmall.operation.service.CouponService;
import com.cloudmall.operation.vo.CouponRecordVO;
import com.cloudmall.operation.vo.CouponVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 优惠券服务实现：领取防超发、核销与返还。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponMapper couponMapper;
    private final CouponRecordMapper couponRecordMapper;

    @Override
    public List<CouponVO> listAvailableCoupons(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Coupon> coupons = couponMapper.selectList(new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getStartTime, now)
                .ge(Coupon::getEndTime, now)
                .gt(Coupon::getRemainingCount, 0)
                .orderByAsc(Coupon::getThresholdAmount));
        if (coupons.isEmpty()) {
            return List.of();
        }
        Set<Long> receivedIds = loadReceivedCouponIds(userId);
        return coupons.stream().map(coupon -> {
            CouponVO vo = CouponVO.fromEntity(coupon);
            vo.setReceived(receivedIds.contains(coupon.getId()));
            return vo;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponRecordVO receiveCoupon(Long userId, Long couponId) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "优惠券不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已停用");
        }
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券不在领取时间内");
        }
        if (coupon.getRemainingCount() == null || coupon.getRemainingCount() <= 0) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已被领完");
        }
        CouponRecord exists = couponRecordMapper.selectOne(new LambdaQueryWrapper<CouponRecord>()
                .eq(CouponRecord::getUserId, userId)
                .eq(CouponRecord::getCouponId, couponId)
                .last("LIMIT 1"));
        if (exists != null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "您已领取过该优惠券，请勿重复领取");
        }
        // 原子扣减库存，防止并发超领
        if (couponMapper.decreaseRemaining(couponId) == 0) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已被领完");
        }
        CouponRecord record = new CouponRecord(null, couponId, userId, null,
                CouponRecordStatus.UNUSED.getCode(), now, null);
        try {
            couponRecordMapper.insert(record);
        } catch (RuntimeException ex) {
            // 唯一索引冲突等异常时回补库存
            couponMapper.increaseRemaining(couponId);
            log.warn("领取优惠券失败已回补库存，userId={}, couponId={}, reason={}", userId, couponId, ex.getMessage());
            throw new BusinessException(ErrorCode.BAD_REQUEST, "领取失败，请稍后重试");
        }
        return CouponRecordVO.fromEntity(record, coupon);
    }

    @Override
    public List<CouponRecordVO> listMyCoupons(Long userId, Integer status) {
        List<CouponRecord> records = couponRecordMapper.selectList(new LambdaQueryWrapper<CouponRecord>()
                .eq(CouponRecord::getUserId, userId)
                .orderByDesc(CouponRecord::getReceiveTime)
                .orderByDesc(CouponRecord::getId));
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Long, Coupon> couponMap = loadCoupons(records.stream().map(CouponRecord::getCouponId).distinct().toList());
        LocalDateTime now = LocalDateTime.now();
        List<CouponRecordVO> result = new ArrayList<>(records.size());
        for (CouponRecord record : records) {
            Coupon coupon = couponMap.get(record.getCouponId());
            // 未使用但券已过期的记录，展示为已过期（不落库，避免读接口产生写操作）
            Integer effectiveStatus = record.getStatus();
            if (effectiveStatus != null && effectiveStatus == CouponRecordStatus.UNUSED.getCode()
                    && coupon != null && coupon.getEndTime() != null && coupon.getEndTime().isBefore(now)) {
                effectiveStatus = CouponRecordStatus.EXPIRED.getCode();
            }
            if (status != null && !status.equals(effectiveStatus)) {
                continue;
            }
            CouponRecordVO vo = CouponRecordVO.fromEntity(record, coupon);
            vo.setStatus(effectiveStatus);
            vo.setStatusDesc(CouponRecordStatus.descOf(effectiveStatus));
            result.add(vo);
        }
        return result;
    }

    @Override
    public long getAvailableCouponCount(Long userId) {
        return couponRecordMapper.countAvailableByUser(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal useCoupon(Long recordId, Long userId, String orderNo, BigDecimal orderAmount) {
        CouponRecord record = couponRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券不存在");
        }
        if (userId != null && !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "无权使用他人的优惠券");
        }
        Coupon coupon = couponMapper.selectById(record.getCouponId());
        if (coupon == null) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券信息不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getStatus() != CouponRecordStatus.UNUSED.getCode()) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE,
                    "优惠券" + CouponRecordStatus.descOf(record.getStatus()) + "，不可使用");
        }
        if (coupon.getStatus() == null || coupon.getStatus() != 1) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已停用");
        }
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            markExpired(record.getId());
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已过期");
        }
        if (orderAmount == null || orderAmount.compareTo(coupon.getThresholdAmount()) < 0) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE,
                    "订单金额未达到使用门槛（满 " + coupon.getThresholdAmount().stripTrailingZeros().toPlainString() + " 元可用）");
        }
        // 乐观更新，保证同一张券只能核销一次
        int rows = couponRecordMapper.update(null, new LambdaUpdateWrapper<CouponRecord>()
                .eq(CouponRecord::getId, record.getId())
                .eq(CouponRecord::getStatus, CouponRecordStatus.UNUSED.getCode())
                .set(CouponRecord::getStatus, CouponRecordStatus.USED.getCode())
                .set(CouponRecord::getOrderNo, orderNo)
                .set(CouponRecord::getUseTime, now));
        if (rows == 0) {
            throw new BusinessException(ErrorCode.COUPON_UNAVAILABLE, "优惠券已被使用");
        }
        log.info("优惠券核销成功 recordId={}, userId={}, orderNo={}, discount={}",
                recordId, userId, orderNo, coupon.getDiscountAmount());
        return coupon.getDiscountAmount();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundCoupon(Long recordId, String orderNo) {
        CouponRecord record = couponRecordMapper.selectById(recordId);
        if (record == null) {
            log.warn("返还优惠券失败：记录不存在 recordId={}, orderNo={}", recordId, orderNo);
            return;
        }
        if (record.getStatus() == null || record.getStatus() != CouponRecordStatus.USED.getCode()) {
            log.warn("返还优惠券跳过：记录非已使用状态 recordId={}, status={}", recordId, record.getStatus());
            return;
        }
        if (StringUtils.hasText(record.getOrderNo()) && StringUtils.hasText(orderNo)
                && !orderNo.equals(record.getOrderNo())) {
            log.warn("返还优惠券跳过：订单号不匹配 recordId={}, orderNo={}, recordOrderNo={}",
                    recordId, orderNo, record.getOrderNo());
            return;
        }
        couponRecordMapper.update(null, new LambdaUpdateWrapper<CouponRecord>()
                .eq(CouponRecord::getId, recordId)
                .eq(CouponRecord::getStatus, CouponRecordStatus.USED.getCode())
                .set(CouponRecord::getStatus, CouponRecordStatus.UNUSED.getCode())
                .set(CouponRecord::getOrderNo, null)
                .set(CouponRecord::getUseTime, null));
        log.info("优惠券返还成功 recordId={}, orderNo={}", recordId, orderNo);
    }

    @Override
    public PageResult<CouponVO> pageAdminCoupons(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<Coupon>()
                .eq(status != null, Coupon::getStatus, status)
                .like(StringUtils.hasText(keyword), Coupon::getName, keyword)
                .orderByDesc(Coupon::getId);
        Page<Coupon> page = couponMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<CouponVO> records = page.getRecords().stream().map(CouponVO::fromEntity).toList();
        return PageResult.of(page.getTotal(), pageNum, pageSize, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponVO createCoupon(CouponCreateRequest request) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "失效时间必须晚于生效时间");
        }
        if (request.getDiscountAmount().compareTo(request.getThresholdAmount()) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "优惠金额不能大于使用门槛");
        }
        Coupon coupon = new Coupon(null, request.getName(), request.getThresholdAmount(), request.getDiscountAmount(),
                request.getTotalCount(), request.getTotalCount(), request.getStartTime(), request.getEndTime(), 1);
        couponMapper.insert(coupon);
        return CouponVO.fromEntity(coupon);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponVO updateCouponStatus(Long couponId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态仅支持 0-停用 / 1-启用");
        }
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "优惠券不存在");
        }
        coupon.setStatus(status);
        couponMapper.updateById(coupon);
        return CouponVO.fromEntity(coupon);
    }

    @Override
    public PageResult<CouponRecordVO> pageAdminRecords(long pageNum, long pageSize, Long userId,
                                                       Long couponId, Integer status) {
        LambdaQueryWrapper<CouponRecord> wrapper = new LambdaQueryWrapper<CouponRecord>()
                .eq(userId != null, CouponRecord::getUserId, userId)
                .eq(couponId != null, CouponRecord::getCouponId, couponId)
                .eq(status != null, CouponRecord::getStatus, status)
                .orderByDesc(CouponRecord::getReceiveTime)
                .orderByDesc(CouponRecord::getId);
        Page<CouponRecord> page = couponRecordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        if (page.getRecords().isEmpty()) {
            return PageResult.of(page.getTotal(), pageNum, pageSize, List.of());
        }
        Map<Long, Coupon> couponMap = loadCoupons(page.getRecords().stream().map(CouponRecord::getCouponId).distinct().toList());
        List<CouponRecordVO> records = page.getRecords().stream()
                .map(record -> CouponRecordVO.fromEntity(record, couponMap.get(record.getCouponId())))
                .toList();
        return PageResult.of(page.getTotal(), pageNum, pageSize, records);
    }

    private Set<Long> loadReceivedCouponIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return couponRecordMapper.selectList(new LambdaQueryWrapper<CouponRecord>()
                        .eq(CouponRecord::getUserId, userId))
                .stream()
                .map(CouponRecord::getCouponId)
                .collect(Collectors.toSet());
    }

    private Map<Long, Coupon> loadCoupons(List<Long> couponIds) {
        if (couponIds == null || couponIds.isEmpty()) {
            return Map.of();
        }
        return couponMapper.selectBatchIds(couponIds).stream()
                .collect(Collectors.toMap(Coupon::getId, Function.identity(), (a, b) -> a));
    }

    private void markExpired(Long recordId) {
        try {
            couponRecordMapper.update(null, new LambdaUpdateWrapper<CouponRecord>()
                    .eq(CouponRecord::getId, recordId)
                    .eq(CouponRecord::getStatus, CouponRecordStatus.UNUSED.getCode())
                    .set(CouponRecord::getStatus, CouponRecordStatus.EXPIRED.getCode()));
        } catch (Exception ex) {
            log.warn("标记优惠券过期失败 recordId={}, reason={}", recordId, ex.getMessage());
        }
    }
}
