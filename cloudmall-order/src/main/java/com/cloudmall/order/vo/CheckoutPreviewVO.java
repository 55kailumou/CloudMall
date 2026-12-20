package com.cloudmall.order.vo;

import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 结算确认页预览数据
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutPreviewVO {

    private AddressSnapshotDTO address;
    private List<CartItemVO> items;
    private BigDecimal totalAmount;
}
