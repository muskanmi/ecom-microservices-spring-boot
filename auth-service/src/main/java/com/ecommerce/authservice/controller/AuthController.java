package com.ecommerce.authservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.authservice.dto.AuthResponse;
import com.ecommerce.authservice.dto.ChangePasswordRequest;
import com.ecommerce.authservice.dto.CreateSellerProfileRequest;
import com.ecommerce.authservice.dto.ForgotPasswordRequest;
import com.ecommerce.authservice.dto.ForgotPasswordResponse;
import com.ecommerce.authservice.dto.LoginRequest;
import com.ecommerce.authservice.dto.RegisterRequest;
import com.ecommerce.authservice.dto.ResetPasswordRequest;
import com.ecommerce.authservice.dto.ResetPasswordResponse;
import com.ecommerce.authservice.dto.SellerProfileResponse;
import com.ecommerce.authservice.dto.UpdateProfileRequest;
import com.ecommerce.authservice.dto.UserProfileResponse;
import com.ecommerce.authservice.entity.SellerProfile;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.security.JwtUtil;
import com.ecommerce.authservice.service.MfaService;
import com.ecommerce.authservice.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final MfaService mfaService;

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest request) {
        User user = authService.registerUser(request);

        if (mfaService.isMfaRequired(user)) {
            return new ResponseEntity<>(mfaService.startChallenge(user), HttpStatus.CREATED);
        }

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getId());

        AuthResponse response = new AuthResponse(token, user.getId(), user.getRole());

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest request) {
        User user = authService.loginUser(request);

        if (mfaService.isMfaRequired(user)) {
            return new ResponseEntity<>(mfaService.startChallenge(user), HttpStatus.OK);
        }
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getId());
        AuthResponse response = new AuthResponse(token, user.getId(), user.getRole());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = authService.getUserByEmail(email);

        UserProfileResponse response = new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getAvatarUrl(),
                user.getCreatedAt());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateUserProfile(@Valid @RequestBody UpdateProfileRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = authService.updateUserProfile(email, request);

        UserProfileResponse response = new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getAvatarUrl(),
                user.getCreatedAt());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/seller-profile")
    public ResponseEntity<SellerProfileResponse> getSellerProfile() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        SellerProfile sellerProfile = authService.getSellerProfile(email);

        SellerProfileResponse response = new SellerProfileResponse(
                sellerProfile.getId(),
                sellerProfile.getUserId(),
                sellerProfile.getShopName(),
                sellerProfile.getApprovalStatus());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/seller-profile")
    public ResponseEntity<SellerProfileResponse> createSellerProfile(
            @Valid @RequestBody CreateSellerProfileRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        SellerProfile sellerProfile = authService.createSellerProfile(email, request);

        SellerProfileResponse response = new SellerProfileResponse(sellerProfile.getId(), sellerProfile.getUserId(),
                sellerProfile.getShopName(), sellerProfile.getApprovalStatus());

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/seller-profile")
    public ResponseEntity<SellerProfileResponse> updateSellerProfile(
            @Valid @RequestBody CreateSellerProfileRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        SellerProfile sellerProfile = authService.updateSellerProfile(email, request);

        SellerProfileResponse response = new SellerProfileResponse(sellerProfile.getId(), sellerProfile.getUserId(),
                sellerProfile.getShopName(), sellerProfile.getApprovalStatus());

        return ResponseEntity.ok(response);
    }

    // Reset Passowrd
    @PostMapping("/reset-password")
    public ResponseEntity<ResetPasswordResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        ResetPasswordResponse response = authService.resetPassword(request);
        return ResponseEntity.ok(response);
    }

    // Forgot Password
    @PostMapping("/forgot-password")
    public ResponseEntity<ForgotPasswordResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        ForgotPasswordResponse response = authService.forgotPassword(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/me/avatar")
    public ResponseEntity<UserProfileResponse> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        User user = authService.uploadAvatar(email, file);

        UserProfileResponse userProfileResponse = new UserProfileResponse(
                user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getAvatarUrl(),
                user.getCreatedAt());

        return ResponseEntity.ok(userProfileResponse);
    }

    @PutMapping("me/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        authService.changePassword(email, request);

        return ResponseEntity.noContent().build();
    }

}
