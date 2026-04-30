package org.example.session15_5.controller;

import lombok.RequiredArgsConstructor;
import org.example.session15_5.dto.ApplyVoucherResult;
import org.example.session15_5.exception.VoucherException;
import org.example.session15_5.service.IVoucherService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class VoucherController {
    private final IVoucherService voucherService;

    @GetMapping({"/", "/cart"})
    public String cart(Model model) {
        addCartData(model);
        return "cart";
    }

    @PostMapping("/apply-voucher")
    public String applyVoucher(
            @RequestParam(name = "userId") Long userId,
            @RequestParam(name = "voucherCode") String voucherCode,
            Model model
    ) {
        try {
            ApplyVoucherResult result = voucherService.applyVoucher(userId, voucherCode);
            model.addAttribute("success", true);
            model.addAttribute(
                    "message",
                    "Áp dụng mã " + result.getVoucherCode()
                            + " thành công cho " + result.getUserName()
                            + ". Còn lại " + result.getRemainingQuantity() + " lượt."
            );
        } catch (VoucherException e) {
            model.addAttribute("success", false);
            model.addAttribute("message", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("success", false);
            model.addAttribute("message", "Bạn đã sử dụng mã giảm giá này rồi.");
        } catch (ObjectOptimisticLockingFailureException | PessimisticLockingFailureException e) {
            model.addAttribute("success", false);
            model.addAttribute("message", "Hệ thống đang có nhiều người áp mã cùng lúc, vui lòng thử lại.");
        } catch (Exception e) {
            model.addAttribute("success", false);
            model.addAttribute("message", "Không thể áp dụng mã giảm giá lúc này. Vui lòng thử lại sau.");
        }

        model.addAttribute("selectedUserId", userId);
        model.addAttribute("voucherCode", voucherCode);
        addCartData(model);
        return "cart";
    }

    private void addCartData(Model model) {
        model.addAttribute("users", voucherService.getAllUsers());
        model.addAttribute("vouchers", voucherService.getAllVouchers());
        model.addAttribute("histories", voucherService.getAllHistories());
    }
}
