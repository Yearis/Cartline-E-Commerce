package com.yearis.e_commerce.service.user;

import com.yearis.e_commerce.entity.Address;
import com.yearis.e_commerce.entity.User;
import com.yearis.e_commerce.entity.UserAddress;
import com.yearis.e_commerce.exception.BadRequestException;
import com.yearis.e_commerce.exception.ResourceAlreadyExistsException;
import com.yearis.e_commerce.exception.ResourceAccessDeniedException;
import com.yearis.e_commerce.mapper.UserAddressMapper;
import com.yearis.e_commerce.payload.user.UserAddressRequest;
import com.yearis.e_commerce.payload.user.UserAddressResponse;
import com.yearis.e_commerce.payload.user.UserAddressUpdateRequest;
import com.yearis.e_commerce.repository.user.UserAddressRepository;
import com.yearis.e_commerce.security.Utils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAddressServiceImpl implements UserAddressService {

    private final UserAddressRepository userAddressRepository;
    private final UserAddressMapper userAddressMapper;
    private final Utils utils;

    @Override
    @Transactional
    public UserAddressResponse addAddress(UserAddressRequest request) {
        User currentUser = utils.currentUser();

        List<UserAddress> existingAddresses = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(currentUser.getId());
        
        findMatchingAddress(existingAddresses, request.getAddress()).ifPresent(match -> {
            throw new ResourceAlreadyExistsException("You have already saved this address as \"" + match.getLabel() + "\".");
        });

        UserAddress newAddress = userAddressMapper.toEntity(request);

        newAddress.setUser(currentUser);

        if (existingAddresses.isEmpty()) {
            newAddress.setDefault(true);
        } else if (Boolean.TRUE.equals(request.getIsDefault())) {
            clearDefaultAddress(currentUser.getId());

            newAddress.setDefault(true);
        }

        UserAddress saved = userAddressRepository.save(newAddress);

        return userAddressMapper.toResponse(saved);
    }

    @Override
    public List<UserAddressResponse> getMyAddresses() {
        User currentUser = utils.currentUser();
        
        return userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(currentUser.getId()).stream()
                .map(userAddressMapper::toResponse)
                .toList();
    }

    @Override
    public UserAddressResponse getAddressById(Long addressId) {
        User currentUser = utils.currentUser();

        UserAddress address = findAddressOrThrow(addressId, currentUser.getId());

        return userAddressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public UserAddressResponse updateAddress(Long addressId, UserAddressUpdateRequest request) {
        User currentUser = utils.currentUser();

        UserAddress existing = findAddressOrThrow(addressId, currentUser.getId());

        userAddressMapper.updateEntityFromRequest(request, existing);

        if (Boolean.TRUE.equals(request.getIsDefault()) && !existing.isDefault()) {
            clearDefaultAddress(currentUser.getId());

            existing.setDefault(true);
        }

        UserAddress saved = userAddressRepository.save(existing);

        return userAddressMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserAddressResponse setDefaultAddress(Long addressId) {
        User currentUser = utils.currentUser();

        UserAddress target = findAddressOrThrow(addressId, currentUser.getId());

        if (!target.isDefault()) {
            clearDefaultAddress(currentUser.getId());

            target.setDefault(true);

            target = userAddressRepository.save(target);
        }

        return userAddressMapper.toResponse(target);
    }

    @Override
    @Transactional
    public void deleteAddress(Long addressId) {
        User currentUser = utils.currentUser();

        UserAddress target = findAddressOrThrow(addressId, currentUser.getId());

        boolean wasDefault = target.isDefault();

        userAddressRepository.delete(target);

        if (wasDefault) {
            userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(currentUser.getId()).stream()
                    .findFirst()
                    .ifPresent(next -> {
                        next.setDefault(true);
                        userAddressRepository.save(next);
                    });
        }
    }

    @Override
    @Transactional
    public Address resolveShippingAddressForOrder(Address shippingAddress, String recipientName, String phoneNumber) {
        User currentUser = utils.currentUser();

        if (shippingAddress != null) {
            List<UserAddress> existing = userAddressRepository.findByUserIdOrderByIsDefaultDescIdDesc(currentUser.getId());

            Optional<UserAddress> match = findMatchingAddress(existing, shippingAddress);

            if (match.isEmpty()) {
                UserAddress autoSaved = new UserAddress();

                autoSaved.setUser(currentUser);

                autoSaved.setLabel("Temp-" + (existing.size() + 1));

                autoSaved.setRecipientName(
                        (recipientName != null && !recipientName.isBlank())
                                ? recipientName
                                : currentUser.getFirstName() + " " + currentUser.getLastName()
                );

                autoSaved.setPhoneNumber(
                        (phoneNumber != null && !phoneNumber.isBlank()) ? phoneNumber : "0000000000"
                );

                autoSaved.setAddress(copyAddress(shippingAddress));

                autoSaved.setDefault(existing.isEmpty());

                userAddressRepository.save(autoSaved);
            }

            return copyAddress(shippingAddress);
        }

        UserAddress defaultAddress = userAddressRepository.findByUserIdAndIsDefaultTrue(currentUser.getId())
                .orElseThrow(() -> new BadRequestException("No default shipping address found. Please provide or save an address."));

        return copyAddress(defaultAddress.getAddress());
    }

    private UserAddress findAddressOrThrow(Long addressId, Long userId) {
        return userAddressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceAccessDeniedException("Address not found with id: " + addressId));
    }

    private void clearDefaultAddress(Long userId) {
        userAddressRepository.findByUserIdAndIsDefaultTrue(userId).ifPresent(prev -> {
            prev.setDefault(false);
            
            userAddressRepository.save(prev);
        });
    }

    private Optional<UserAddress> findMatchingAddress(List<UserAddress> addresses, Address target) {
        return addresses.stream()
                .filter(ua -> isSameAddress(ua.getAddress(), target))
                .findFirst();
    }

    private boolean isSameAddress(Address a, Address b) {
        if (a == null || b == null) return false;

        return normalize(a.getAddressLine1()).equals(normalize(b.getAddressLine1()))
                && normalize(a.getAddressLine2()).equals(normalize(b.getAddressLine2()))
                && normalize(a.getLandmark()).equals(normalize(b.getLandmark()))
                && normalize(a.getCity()).equals(normalize(b.getCity()))
                && normalize(a.getState()).equals(normalize(b.getState()))
                && normalize(a.getCountry()).equals(normalize(b.getCountry()))
                && normalize(a.getZipCode()).equals(normalize(b.getZipCode()));
    }

    private String normalize(String value) {
        return Objects.requireNonNullElse(value, "").trim().toLowerCase();
    }

    private Address copyAddress(Address source) {
        return new Address(
                source.getAddressLine1(),
                source.getAddressLine2(),
                source.getLandmark(),
                source.getCity(),
                source.getState(),
                source.getCountry(),
                source.getZipCode()
        );
    }
}
