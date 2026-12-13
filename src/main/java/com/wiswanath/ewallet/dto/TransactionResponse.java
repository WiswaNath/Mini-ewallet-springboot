package com.wiswanath.ewallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
public class TransactionResponse {
    private Long id;
    private String type;
    private String direction;
    private BigDecimal amount;
    private String senderWalletNumber;
    private String receiverWalletNumber;
    private String notes;
    private LocalDateTime createdAt;
}