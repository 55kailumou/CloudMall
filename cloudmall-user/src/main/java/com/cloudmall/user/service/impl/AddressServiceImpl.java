package com.cloudmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.user.dto.AddressSaveRequest;
import com.cloudmall.user.entity.Address;
import com.cloudmall.user.mapper.AddressMapper;
import com.cloudmall.user.service.AddressService;
import com.cloudmall.user.vo.AddressVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 收货地址管理业务实现
 */
@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressMapper addressMapper;

    @Override
    public List<AddressVO> listMyAddresses(Long userId) {
        List<Address> list = addressMapper.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getId));
        return list.stream().map(AddressVO::fromEntity).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AddressVO createAddress(Long userId, AddressSaveRequest request) {
        Long count = addressMapper.selectCount(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId));
        boolean shouldBeDefault = (count == null || count == 0) || Integer.valueOf(1).equals(request.getIsDefault());

        if (shouldBeDefault) {
            clearDefaultFlag(userId);
        }

        Address address = new Address();
        address.setUserId(userId);
        address.setReceiverName(request.getReceiverName().trim());
        address.setReceiverPhone(request.getReceiverPhone().trim());
        address.setProvinceCityArea(request.getProvinceCityArea().trim());
        address.setDetailAddress(request.getDetailAddress().trim());
        address.setIsDefault(shouldBeDefault ? 1 : 0);

        addressMapper.insert(address);
        return AddressVO.fromEntity(address);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AddressVO updateAddress(Long userId, Long addressId, AddressSaveRequest request) {
        Address address = requireOwnedAddress(addressId, userId);

        if (Integer.valueOf(1).equals(request.getIsDefault())) {
            clearDefaultFlag(userId);
            address.setIsDefault(1);
        } else if (Integer.valueOf(0).equals(request.getIsDefault())) {
            address.setIsDefault(0);
        }

        address.setReceiverName(request.getReceiverName().trim());
        address.setReceiverPhone(request.getReceiverPhone().trim());
        address.setProvinceCityArea(request.getProvinceCityArea().trim());
        address.setDetailAddress(request.getDetailAddress().trim());

        addressMapper.updateById(address);
        return AddressVO.fromEntity(address);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultAddress(Long userId, Long addressId) {
        Address address = requireOwnedAddress(addressId, userId);
        clearDefaultFlag(userId);
        address.setIsDefault(1);
        addressMapper.updateById(address);
    }

    @Override
    public void deleteAddress(Long userId, Long addressId) {
        requireOwnedAddress(addressId, userId);
        addressMapper.deleteById(addressId);
    }

    @Override
    public AddressSnapshotDTO getAddressSnapshot(Long addressId, Long userId) {
        Address address = requireOwnedAddress(addressId, userId);
        return new AddressSnapshotDTO(
                address.getId(),
                address.getUserId(),
                address.getReceiverName(),
                address.getReceiverPhone(),
                address.getProvinceCityArea(),
                address.getDetailAddress()
        );
    }

    private Address requireOwnedAddress(Long addressId, Long userId) {
        if (addressId == null || userId == null) {
            throw new BusinessException(ErrorCode.ADDRESS_NOT_FOUND);
        }
        Address address = addressMapper.selectById(addressId);
        if (address == null || !userId.equals(address.getUserId())) {
            throw new BusinessException(ErrorCode.ADDRESS_NOT_FOUND);
        }
        return address;
    }

    private void clearDefaultFlag(Long userId) {
        addressMapper.update(null, new LambdaUpdateWrapper<Address>()
                .eq(Address::getUserId, userId)
                .set(Address::getIsDefault, 0));
    }
}
