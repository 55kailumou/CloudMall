package com.cloudmall.user.vo;

import com.cloudmall.common.util.DesensitizeUtils;
import com.cloudmall.user.entity.Address;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收货地址视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressVO {

    private Long id;
    private Long userId;
    private String receiverName;
    private String receiverPhone;
    private String receiverPhoneMasked;
    private String provinceCityArea;
    private String detailAddress;
    private Integer isDefault;

    public static AddressVO fromEntity(Address address) {
        if (address == null) {
            return null;
        }
        return new AddressVO(
                address.getId(),
                address.getUserId(),
                address.getReceiverName(),
                address.getReceiverPhone(),
                DesensitizeUtils.maskPhone(address.getReceiverPhone()),
                address.getProvinceCityArea(),
                address.getDetailAddress(),
                address.getIsDefault()
        );
    }
}
