package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 内部跨服务收货地址快照 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressSnapshotDTO implements Serializable {

    private Long id;
    private Long userId;
    private String receiverName;
    private String receiverPhone;
    private String provinceCityArea;
    private String detailAddress;
}
