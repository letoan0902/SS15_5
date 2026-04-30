package org.example.session15_5.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ApplyVoucherResult {
    private String voucherCode;
    private String userName;
    private Integer remainingQuantity;
}
