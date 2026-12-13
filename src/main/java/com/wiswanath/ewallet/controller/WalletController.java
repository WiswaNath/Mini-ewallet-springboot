package com.wiswanath.ewallet.controller;

import com.wiswanath.ewallet.dto.*;
import com.wiswanath.ewallet.entity.User;
import com.wiswanath.ewallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/me")
    public ResponseEntity<WalletResponse> getMyWallet(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(walletService.getMyWallet(currentUser));
    }

    @PostMapping("/topup")
    public ResponseEntity<TransactionResponse> topUp(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody TopUpRequest request
    ) {
        return ResponseEntity.ok(walletService.topUp(currentUser, request));
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody TransferRequest request
    ) {
        return ResponseEntity.ok(walletService.transfer(currentUser, request));
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getHistory(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(walletService.getHistory(currentUser));
    }
}