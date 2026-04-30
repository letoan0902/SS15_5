package org.example.session15_5.service.impl;

import lombok.RequiredArgsConstructor;
import org.example.session15_5.dto.ApplyVoucherResult;
import org.example.session15_5.exception.VoucherException;
import org.example.session15_5.model.User;
import org.example.session15_5.model.UserVoucher;
import org.example.session15_5.model.Voucher;
import org.example.session15_5.model.VoucherStatus;
import org.example.session15_5.repository.IUserRepository;
import org.example.session15_5.repository.IUserVoucherRepository;
import org.example.session15_5.repository.IVoucherRepository;
import org.example.session15_5.service.IVoucherService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements IVoucherService {
    private final IUserRepository userRepository;
    private final IVoucherRepository voucherRepository;
    private final IUserVoucherRepository userVoucherRepository;

    @Override
    @Transactional
    public ApplyVoucherResult applyVoucher(Long userId, String voucherCode) {
        if (userId == null) {
            throw new VoucherException("Vui lòng chọn người dùng.");
        }
        if (voucherCode == null || voucherCode.trim().isEmpty()) {
            throw new VoucherException("Vui lòng nhập mã giảm giá.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new VoucherException("Không tìm thấy người dùng."));

        String code = voucherCode.trim().toUpperCase();

        // PESSIMISTIC_WRITE khóa dòng voucher đến khi transaction kết thúc.
        Voucher voucher = voucherRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new VoucherException("Mã giảm giá không tồn tại."));

        LocalDateTime now = LocalDateTime.now();
        if (voucher.getStatus() != VoucherStatus.ACTIVE) {
            throw new VoucherException("Mã giảm giá đã bị vô hiệu hóa.");
        }
        if (voucher.getStartAt() != null && now.isBefore(voucher.getStartAt())) {
            throw new VoucherException("Mã giảm giá chưa đến thời gian sử dụng.");
        }
        if (voucher.getEndAt() != null && now.isAfter(voucher.getEndAt())) {
            throw new VoucherException("Mã giảm giá đã hết hạn sử dụng.");
        }
        if (userVoucherRepository.existsByUserIdAndVoucherId(user.getId(), voucher.getId())) {
            throw new VoucherException("Bạn đã sử dụng mã giảm giá này rồi.");
        }
        if (voucher.getUsedQuantity() >= voucher.getTotalQuantity()) {
            throw new VoucherException("Mã giảm giá đã hết lượt sử dụng.");
        }

        voucher.setUsedQuantity(voucher.getUsedQuantity() + 1);
        voucherRepository.save(voucher);

        UserVoucher userVoucher = new UserVoucher();
        userVoucher.setUser(user);
        userVoucher.setVoucher(voucher);
        userVoucherRepository.save(userVoucher);

        return new ApplyVoucherResult(
                voucher.getCode(),
                user.getFullName(),
                voucher.getRemainingQuantity()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Voucher> getAllVouchers() {
        return voucherRepository.findAllByOrderByIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserVoucher> getAllHistories() {
        return userVoucherRepository.findAllByOrderByUsedAtDesc();
    }
}
