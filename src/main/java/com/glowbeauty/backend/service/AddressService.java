package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AddressDtos.*;
import com.glowbeauty.backend.entity.Address;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.AddressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for customer Address Book CRUD operations with strict user isolation.
 */
@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final AuthService authService;

    public AddressService(AddressRepository addressRepository, AuthService authService) {
        this.addressRepository = addressRepository;
        this.authService = authService;
    }

    public List<AddressResponse> listAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(userId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    public Address getOwnedAddress(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Address not found."));
    }

    @Transactional
    public AddressResponse createAddress(Long userId, SaveAddressRequest request) {
        User user = authService.getUserEntity(userId);
        boolean hasExisting = addressRepository.countByUserId(userId) > 0;
        boolean shouldBeDefault = request.defaultAddress() || !hasExisting;

        if (shouldBeDefault) {
            clearDefaultFlag(userId);
        }

        Address address = new Address();
        address.setUser(user);
        applyRequest(address, request, shouldBeDefault);

        Address saved = addressRepository.save(address);
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, SaveAddressRequest request) {
        Address address = getOwnedAddress(userId, addressId);
        boolean shouldBeDefault = request.defaultAddress() || address.isDefaultAddress();

        if (request.defaultAddress() && !address.isDefaultAddress()) {
            clearDefaultFlag(userId);
        }

        applyRequest(address, request, shouldBeDefault);
        Address saved = addressRepository.save(address);
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse setDefaultAddress(Long userId, Long addressId) {
        Address target = getOwnedAddress(userId, addressId);
        clearDefaultFlag(userId);
        target.setDefaultAddress(true);
        return toResponse(addressRepository.save(target));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = getOwnedAddress(userId, addressId);
        boolean wasDefault = address.isDefaultAddress();
        addressRepository.delete(address);

        if (wasDefault) {
            List<Address> remaining = addressRepository.findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(userId);
            if (!remaining.isEmpty()) {
                Address nextDefault = remaining.get(0);
                nextDefault.setDefaultAddress(true);
                addressRepository.save(nextDefault);
            }
        }
    }

    private void clearDefaultFlag(Long userId) {
        List<Address> existing = addressRepository.findByUserIdOrderByDefaultAddressDescUpdatedAtDesc(userId);
        for (Address a : existing) {
            if (a.isDefaultAddress()) {
                a.setDefaultAddress(false);
                addressRepository.save(a);
            }
        }
    }

    private void applyRequest(Address address, SaveAddressRequest req, boolean defaultFlag) {
        address.setFullName(req.fullName().trim());
        address.setCountryCode("+91");
        address.setMobileNumber(req.mobileNumber().trim());
        address.setPinCode(req.pinCode().trim());
        address.setHouseNumber(req.houseNumber().trim());
        address.setStreetArea(req.streetArea().trim());
        address.setPostOffice(req.postOffice() != null ? req.postOffice().trim() : null);
        address.setLandmark(req.landmark() != null && !req.landmark().isBlank() ? req.landmark().trim() : null);
        address.setCity(req.city().trim());
        address.setDistrict(req.district().trim());
        address.setState(req.state().trim());
        address.setAddressType(req.addressType().trim().toUpperCase());
        address.setDefaultAddress(defaultFlag);
        address.setLatitude(req.latitude());
        address.setLongitude(req.longitude());
        address.setMapDisplayName(
            req.mapDisplayName() != null && !req.mapDisplayName().isBlank()
                ? req.mapDisplayName().trim()
                : null
        );
    }

    public String formatFullAddress(Address a) {
        StringBuilder sb = new StringBuilder();
        sb.append(a.getHouseNumber()).append(", ").append(a.getStreetArea());
        if (a.getPostOffice() != null && !a.getPostOffice().isBlank()) {
            sb.append(", ").append(a.getPostOffice());
        }
        if (a.getLandmark() != null && !a.getLandmark().isBlank()) {
            sb.append(" (Near ").append(a.getLandmark()).append(")");
        }
        sb.append(", ").append(a.getCity())
          .append(", ").append(a.getDistrict())
          .append(", ").append(a.getState())
          .append(" - ").append(a.getPinCode());
        return sb.toString();
    }

    private AddressResponse toResponse(Address a) {
        return new AddressResponse(
            a.getId(),
            a.getFullName(),
            a.getCountryCode(),
            a.getMobileNumber(),
            a.getPinCode(),
            a.getHouseNumber(),
            a.getStreetArea(),
            a.getPostOffice(),
            a.getLandmark(),
            a.getCity(),
            a.getDistrict(),
            a.getState(),
            a.getAddressType(),
            a.isDefaultAddress(),
            a.getLatitude(),
            a.getLongitude(),
            a.getMapDisplayName(),
            a.getCreatedAt(),
            a.getUpdatedAt()
        );
    }
}
