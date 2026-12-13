package com.wiswanath.ewallet.service;

import com.wiswanath.ewallet.dto.*;
import com.wiswanath.ewallet.entity.Transaction;
import com.wiswanath.ewallet.entity.TransactionType;
import com.wiswanath.ewallet.entity.User;
import com.wiswanath.ewallet.entity.Wallet;
import com.wiswanath.ewallet.exception.BusinessException;
import com.wiswanath.ewallet.repository.TransactionRepository;
import com.wiswanath.ewallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public WalletResponse getMyWallet(User currentUser) {
        Wallet wallet = walletRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("Wallet tidak ditemukan", HttpStatus.NOT_FOUND));

        return WalletResponse.builder()
                .walletNumber(wallet.getWalletNumber())
                .ownerName(currentUser.getFullName())
                .balance(wallet.getBalance())
                .build();
    }

    @Transactional
    public TransactionResponse topUp(User currentUser, TopUpRequest request) {
        Optional<Transaction> existingTx = transactionRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingTx.isPresent()) {
            Wallet myWallet = walletRepository.findByUserId(currentUser.getId()).orElseThrow();
            return mapToResponse(existingTx.get(), myWallet.getId());
        }

        Wallet userWallet = walletRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("Wallet tidak ditemukan", HttpStatus.NOT_FOUND));

        Wallet lockedWallet = walletRepository.findByIdForUpdate(userWallet.getId())
                .orElseThrow(() -> new BusinessException("Wallet tidak ditemukan", HttpStatus.NOT_FOUND));

        lockedWallet.setBalance(lockedWallet.getBalance().add(request.getAmount()));
        walletRepository.save(lockedWallet);

        Transaction tx = Transaction.builder()
                .senderWallet(null)
                .receiverWallet(lockedWallet)
                .amount(request.getAmount())
                .type(TransactionType.TOPUP)
                .idempotencyKey(request.getIdempotencyKey())
                .notes("Top Up Saldo")
                .build();
        tx = transactionRepository.save(tx);

        return mapToResponse(tx, lockedWallet.getId());
    }

    @Transactional
    public TransactionResponse transfer(User currentUser, TransferRequest request) {
        Optional<Transaction> existingTx = transactionRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingTx.isPresent()) {
            Wallet myWallet = walletRepository.findByUserId(currentUser.getId()).orElseThrow();
            return mapToResponse(existingTx.get(), myWallet.getId());
        }

        Wallet senderMeta = walletRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("Wallet pengirim tidak ditemukan", HttpStatus.NOT_FOUND));

        if (senderMeta.getWalletNumber().equals(request.getTargetWalletNumber())) {
            throw new BusinessException("Tidak dapat transfer ke nomor wallet sendiri", HttpStatus.BAD_REQUEST);
        }

        Wallet receiverMeta = walletRepository.findByWalletNumber(request.getTargetWalletNumber())
                .orElseThrow(() -> new BusinessException("Nomor wallet tujuan tidak ditemukan", HttpStatus.NOT_FOUND));

        Long firstLockId = Math.min(senderMeta.getId(), receiverMeta.getId());
        Long secondLockId = Math.max(senderMeta.getId(), receiverMeta.getId());

        walletRepository.findByIdForUpdate(firstLockId);
        walletRepository.findByIdForUpdate(secondLockId);

        Wallet senderWallet = walletRepository.findById(senderMeta.getId()).orElseThrow();
        Wallet receiverWallet = walletRepository.findById(receiverMeta.getId()).orElseThrow();

        if (senderWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new BusinessException("Saldo tidak mencukupi", HttpStatus.BAD_REQUEST);
        }

        senderWallet.setBalance(senderWallet.getBalance().subtract(request.getAmount()));
        receiverWallet.setBalance(receiverWallet.getBalance().add(request.getAmount()));

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);

        Transaction tx = Transaction.builder()
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .amount(request.getAmount())
                .type(TransactionType.TRANSFER)
                .idempotencyKey(request.getIdempotencyKey())
                .notes(request.getNotes() != null ? request.getNotes() : "Transfer Saldo")
                .build();
        tx = transactionRepository.save(tx);

        return mapToResponse(tx, senderWallet.getId());
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getHistory(User currentUser) {
        Wallet myWallet = walletRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new BusinessException("Wallet tidak ditemukan", HttpStatus.NOT_FOUND));

        return transactionRepository.findHistoryByWalletId(myWallet.getId())
                .stream()
                .map(tx -> mapToResponse(tx, myWallet.getId()))
                .toList();
    }

    private TransactionResponse mapToResponse(Transaction tx, Long currentWalletId) {
        String direction = tx.getReceiverWallet().getId().equals(currentWalletId) ? "IN" : "OUT";
        return TransactionResponse.builder()
                .id(tx.getId())
                .type(tx.getType().name())
                .direction(direction)
                .amount(tx.getAmount())
                .senderWalletNumber(tx.getSenderWallet() != null ? tx.getSenderWallet().getWalletNumber() : "SYSTEM")
                .receiverWalletNumber(tx.getReceiverWallet().getWalletNumber())
                .notes(tx.getNotes())
                .createdAt(tx.getCreatedAt())
                .build();
    }
}