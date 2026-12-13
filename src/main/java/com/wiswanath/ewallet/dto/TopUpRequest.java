package com.wiswanath.ewallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TopUpRequest {
    @NotNull(message = "Nominal top-up wajib diisi")
    @DecimalMin(value = "1000.00", message = "Minimal top-up Rp 1.000")
    private BigDecimal amount;

    @NotBlank(message = "Idempotency key wajib diisi")
    private String idempotencyKey;
}