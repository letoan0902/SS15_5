package org.example.session15_5.config;

import lombok.RequiredArgsConstructor;
import org.example.session15_5.model.User;
import org.example.session15_5.model.Voucher;
import org.example.session15_5.model.VoucherStatus;
import org.example.session15_5.repository.IUserRepository;
import org.example.session15_5.repository.IVoucherRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {
    private final IUserRepository userRepository;
    private final IVoucherRepository voucherRepository;

    @Bean
    public CommandLineRunner seedData() {
        return args -> {
            if (userRepository.count() == 0) {
                createUser("Nguyễn Văn An", "an@example.com");
                createUser("Trần Thị Bình", "binh@example.com");
                createUser("Lê Minh Cường", "cuong@example.com");
                createUser("Phạm Thu Dung", "dung@example.com");
            }

            if (!voucherRepository.existsByCode("IPHONE_1K")) {
                createVoucher(
                        "IPHONE_1K",
                        "Mua iPhone giá 1.000 VNĐ",
                        29999000.0,
                        10,
                        VoucherStatus.ACTIVE,
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(30)
                );
            }
            if (!voucherRepository.existsByCode("FREESHIP")) {
                createVoucher(
                        "FREESHIP",
                        "Miễn phí vận chuyển",
                        30000.0,
                        100,
                        VoucherStatus.ACTIVE,
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(60)
                );
            }
            if (!voucherRepository.existsByCode("DISABLED")) {
                createVoucher(
                        "DISABLED",
                        "Voucher đã khóa",
                        100000.0,
                        5,
                        VoucherStatus.INACTIVE,
                        LocalDateTime.now().minusDays(1),
                        LocalDateTime.now().plusDays(30)
                );
            }
            if (!voucherRepository.existsByCode("EXPIRED50")) {
                createVoucher(
                        "EXPIRED50",
                        "Voucher đã hết hạn",
                        50000.0,
                        5,
                        VoucherStatus.ACTIVE,
                        LocalDateTime.now().minusDays(30),
                        LocalDateTime.now().minusDays(1)
                );
            }
        };
    }

    private void createUser(String fullName, String email) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        userRepository.save(user);
    }

    private void createVoucher(
            String code,
            String name,
            Double discountAmount,
            Integer totalQuantity,
            VoucherStatus status,
            LocalDateTime startAt,
            LocalDateTime endAt
    ) {
        Voucher voucher = new Voucher();
        voucher.setCode(code);
        voucher.setName(name);
        voucher.setDiscountAmount(discountAmount);
        voucher.setTotalQuantity(totalQuantity);
        voucher.setUsedQuantity(0);
        voucher.setStatus(status);
        voucher.setStartAt(startAt);
        voucher.setEndAt(endAt);
        voucherRepository.save(voucher);
    }
}
