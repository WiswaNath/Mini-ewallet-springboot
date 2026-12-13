package com.wiswanath.ewallet.service;

import com.wiswanath.ewallet.dto.AuthResponse;
import com.wiswanath.ewallet.dto.LoginRequest;
import com.wiswanath.ewallet.dto.RegisterRequest;
import com.wiswanath.ewallet.entity.User;
import com.wiswanath.ewallet.entity.Wallet;
import com.wiswanath.ewallet.exception.BusinessException;
import com.wiswanath.ewallet.repository.UserRepository;
import com.wiswanath.ewallet.repository.WalletRepository;
import com.wiswanath.ewallet.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email sudah terdaftar", HttpStatus.CONFLICT);
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();
        user = userRepository.save(user);

        Wallet wallet = Wallet.builder()
                .user(user)
                .walletNumber(generateUniqueWalletNumber())
                .balance(BigDecimal.ZERO)
                .build();
        walletRepository.save(wallet);

        String jwtToken = jwtService.generateToken(user);

        return AuthResponse.builder()
                .token(jwtToken)
                .email(user.getEmail())
                .fullName(user.getFullName())
                .walletNumber(wallet.getWalletNumber())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("User tidak ditemukan", HttpStatus.NOT_FOUND));

        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException("Wallet tidak ditemukan", HttpStatus.NOT_FOUND));

        String jwtToken = jwtService.generateToken(user);

        return AuthResponse.builder()
                .token(jwtToken)
                .email(user.getEmail())
                .fullName(user.getFullName())
                .walletNumber(wallet.getWalletNumber())
                .build();
    }

    private String generateUniqueWalletNumber() {
        String walletNumber;
        do {
            long number = 1_000_000_000L + (long) (random.nextDouble() * 9_000_000_000L);
            walletNumber = "88" + number;
        } while (walletRepository.findByWalletNumber(walletNumber).isPresent());
        return walletNumber;
    }
}