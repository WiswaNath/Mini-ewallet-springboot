package com.wiswanath.ewallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TransferRequest {
    @NotBlank(message = "Nomor wallet tujuan wajib diisi")
    private String targetWalletNumber;

    @NotNull(message = "Nominal transfer wajib diisi")
    @DecimalMin(value = "1000.00", message = "Minimal transfer Rp 1.000")
    private BigDecimal amount;

    @NotBlank(message = "Idempotency key wajib diisi")
    private String idempotencyKey;

    private String notes;
}