package com.ecommerce.authservice.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.authservice.dto.AuthResponse;
import com.ecommerce.authservice.dto.ErrorResponse;
import com.ecommerce.authservice.dto.MfaChallengeRequest;
import com.ecommerce.authservice.dto.MfaCodeRequest;
import com.ecommerce.authservice.dto.MfaSetupCompleteResponse;
import com.ecommerce.authservice.dto.MfaSetupStartResponse;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.security.JwtUtil;
import com.ecommerce.authservice.service.MfaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth/2fa")
@RequiredArgsConstructor
public class MfaController {

    private final MfaService mfaService;
    private final JwtUtil jwtUtil;

    @PostMapping("/setup/start")
    public MfaSetupStartResponse startSetup(@Valid @RequestBody MfaChallengeRequest request) {
        return mfaService.startTotpSetup(request.getChallengeToken());
    }

    @PostMapping("/email/send")
    public Map<String, String> sendEmailCode(@Valid @RequestBody MfaChallengeRequest request) {
        mfaService.sendEmailCode(request.getChallengeToken());
        return Map.of("message", "We emailed you a 6-digit code.");
    }

    @PostMapping("/setup/confirm")
    public ResponseEntity<?> confirmSetup(@Valid @RequestBody MfaCodeRequest request) {
        return mfaService
                .completeSetup(request.getChallengeToken(), request.getMethod(), request.getCode())
                .<ResponseEntity<?>>map(result -> {
                    User user = result.user();
                    String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getId());
                    return ResponseEntity.ok(new MfaSetupCompleteResponse(
                            token, user.getId(), user.getRole(), result.backupCodes()));
                })
                .orElseGet(MfaController::wrongCode);
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(@Valid @RequestBody MfaCodeRequest request) {
        return mfaService
                .verifyLogin(request.getChallengeToken(), request.getMethod(), request.getCode())
                .<ResponseEntity<?>>map(user -> {
                    String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getId());
                    return ResponseEntity.ok(new AuthResponse(token, user.getId(), user.getRole()));
                })
                .orElseGet(MfaController::wrongCode);
    }

    private static ResponseEntity<ErrorResponse> wrongCode() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(
                "That code is not correct. Check it and try again.",
                HttpStatus.UNAUTHORIZED.value(), LocalDateTime.now()));
    }
}
