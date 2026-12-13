package com.wiswanath.ewallet.service;

import com.wiswanath.ewallet.dto.TopUpRequest;
import com.wiswanath.ewallet.dto.TransactionResponse;
import com.wiswanath.ewallet.dto.TransferRequest;
import com.wiswanath.ewallet.entity.Transaction;
import com.wiswanath.ewallet.entity.TransactionType;
import com.wiswanath.ewallet.entity.User;
import com.wiswanath.ewallet.entity.Wallet;
import com.wiswanath.ewallet.exception.BusinessException;
import com.wiswanath.ewallet.repository.TransactionRepository;
import com.wiswanath.ewallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private WalletService walletService;

    private User sender;
    private User receiver;
    private Wallet senderWallet;
    private Wallet receiverWallet;

    @BeforeEach
    void setUp() {
        sender = User.builder()
                .id(1L)
                .fullName("Wiswa Nath")
                .email("wiswa@test.com")
                .build();

        receiver = User.builder()
                .id(2L)
                .fullName("Budi Santoso")
                .email("budi@test.com")
                .build();

        senderWallet = Wallet.builder()
                .id(10L)
                .user(sender)
                .walletNumber("881000000001")
                .balance(new BigDecimal("500000.00"))
                .build();

        receiverWallet = Wallet.builder()
                .id(20L)
                .user(receiver)
                .walletNumber("881000000002")
                .balance(new BigDecimal("100000.00"))
                .build();
    }

    @Test
    @DisplayName("Top-Up berhasil menambah saldo dan mencatat transaksi IN")
    void topUp_Success_ShouldIncreaseBalance() {
        TopUpRequest request = new TopUpRequest();
        request.setAmount(new BigDecimal("250000.00"));
        request.setIdempotencyKey("key-topup-1");

        when(transactionRepository.findByIdempotencyKey("key-topup-1")).thenReturn(Optional.empty());
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(senderWallet));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            tx.setId(1L);
            tx.setCreatedAt(LocalDateTime.now());
            return tx;
        });

        TransactionResponse response = walletService.topUp(sender, request);

        assertEquals(new BigDecimal("750000.00"), senderWallet.getBalance());
        assertEquals("TOPUP", response.getType());
        assertEquals("IN", response.getDirection());
        assertEquals("SYSTEM", response.getSenderWalletNumber());
        verify(walletRepository, times(1)).save(senderWallet);
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Transfer berhasil memotong saldo pengirim dan menambah saldo penerima")
    void transfer_Success_ShouldUpdateBothWallets() {
        TransferRequest request = new TransferRequest();
        request.setTargetWalletNumber("881000000002");
        request.setAmount(new BigDecimal("150000.00"));
        request.setIdempotencyKey("key-tf-1");
        request.setNotes("Bayar kopi");

        when(transactionRepository.findByIdempotencyKey("key-tf-1")).thenReturn(Optional.empty());
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByWalletNumber("881000000002")).thenReturn(Optional.of(receiverWallet));
        when(walletRepository.findById(10L)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findById(20L)).thenReturn(Optional.of(receiverWallet));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction tx = invocation.getArgument(0);
            tx.setId(2L);
            tx.setCreatedAt(LocalDateTime.now());
            return tx;
        });

        TransactionResponse response = walletService.transfer(sender, request);

        assertEquals(new BigDecimal("350000.00"), senderWallet.getBalance());
        assertEquals(new BigDecimal("250000.00"), receiverWallet.getBalance());
        assertEquals("TRANSFER", response.getType());
        assertEquals("OUT", response.getDirection());
        assertEquals(new BigDecimal("150000.00"), response.getAmount());
        verify(walletRepository, times(1)).save(senderWallet);
        verify(walletRepository, times(1)).save(receiverWallet);
    }

    @Test
    @DisplayName("Transfer gagal jika saldo tidak mencukupi")
    void transfer_InsufficientBalance_ShouldThrowException() {
        TransferRequest request = new TransferRequest();
        request.setTargetWalletNumber("881000000002");
        request.setAmount(new BigDecimal("900000.00"));
        request.setIdempotencyKey("key-tf-fail");

        when(transactionRepository.findByIdempotencyKey("key-tf-fail")).thenReturn(Optional.empty());
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByWalletNumber("881000000002")).thenReturn(Optional.of(receiverWallet));
        when(walletRepository.findById(10L)).thenReturn(Optional.of(senderWallet));
        when(walletRepository.findById(20L)).thenReturn(Optional.of(receiverWallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transfer(sender, request)
        );

        assertEquals("Saldo tidak mencukupi", exception.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals(new BigDecimal("500000.00"), senderWallet.getBalance());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Transfer gagal jika dikirim ke nomor wallet sendiri")
    void transfer_ToOwnWallet_ShouldThrowException() {
        TransferRequest request = new TransferRequest();
        request.setTargetWalletNumber("881000000001");
        request.setAmount(new BigDecimal("50000.00"));
        request.setIdempotencyKey("key-tf-self");

        when(transactionRepository.findByIdempotencyKey("key-tf-self")).thenReturn(Optional.empty());
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(senderWallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.transfer(sender, request)
        );

        assertEquals("Tidak dapat transfer ke nomor wallet sendiri", exception.getMessage());
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Idempotency mencegah pemotongan saldo ganda untuk key yang sama")
    void transfer_DuplicateIdempotencyKey_ShouldReturnExistingTransaction() {
        TransferRequest request = new TransferRequest();
        request.setTargetWalletNumber("881000000002");
        request.setAmount(new BigDecimal("150000.00"));
        request.setIdempotencyKey("key-duplicate");

        Transaction existingTx = Transaction.builder()
                .id(99L)
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .amount(new BigDecimal("150000.00"))
                .type(TransactionType.TRANSFER)
                .idempotencyKey("key-duplicate")
                .notes("Transfer sebelumnya")
                .createdAt(LocalDateTime.now())
                .build();

        when(transactionRepository.findByIdempotencyKey("key-duplicate")).thenReturn(Optional.of(existingTx));
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(senderWallet));

        TransactionResponse response = walletService.transfer(sender, request);

        assertEquals(99L, response.getId());
        assertEquals(new BigDecimal("500000.00"), senderWallet.getBalance());
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }
}