package com.cloudmall.user.service;

import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.user.dto.AddressSaveRequest;
import com.cloudmall.user.vo.AddressVO;

import java.util.List;

/**
 * 收货地址管理业务接口
 */
public interface AddressService {

    List<AddressVO> listMyAddresses(Long userId);

    AddressVO createAddress(Long userId, AddressSaveRequest request);

    AddressVO updateAddress(Long userId, Long addressId, AddressSaveRequest request);

    void setDefaultAddress(Long userId, Long addressId);

    void deleteAddress(Long userId, Long addressId);

    AddressSnapshotDTO getAddressSnapshot(Long addressId, Long userId);
}
