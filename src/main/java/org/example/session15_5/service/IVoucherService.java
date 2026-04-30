package org.example.session15_5.service;

import org.example.session15_5.dto.ApplyVoucherResult;
import org.example.session15_5.model.User;
import org.example.session15_5.model.UserVoucher;
import org.example.session15_5.model.Voucher;

import java.util.List;

public interface IVoucherService {
    ApplyVoucherResult applyVoucher(Long userId, String voucherCode);

    List<User> getAllUsers();

    List<Voucher> getAllVouchers();

    List<UserVoucher> getAllHistories();
}
