package com.wiswanath.ewallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
public class WalletResponse {
    private String walletNumber;
    private String ownerName;
    private BigDecimal balance;
}