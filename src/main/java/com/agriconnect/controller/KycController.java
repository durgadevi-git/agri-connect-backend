package com.agriconnect.controller;

import com.agriconnect.entity.User;
import com.agriconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

@RestController
@RequestMapping("/api/kyc")
@RequiredArgsConstructor
public class KycController {

    private final UserRepository userRepo;

    /**
     * POST /api/kyc/send-otp
     * Body: { "aadhaarNumber": "123456789012" }
     * Generates a 5-digit OTP, saves it to DB, returns it in response (simulated SMS).
     */
    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOtp(@AuthenticationPrincipal User principal,
                                     @RequestBody Map<String, String> body) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        String aadhaar = body.get("aadhaarNumber");
        if (aadhaar == null || !aadhaar.matches("\\d{12}")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Aadhaar number must be exactly 12 digits"));
        }

        User user = userRepo.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (Boolean.TRUE.equals(user.getKycVerified())) {
            return ResponseEntity.badRequest().body(Map.of("error", "KYC already verified"));
        }

        // Generate 5-digit OTP
        String otp = String.format("%05d", new Random().nextInt(100000));

        user.setAadhaarNumber(aadhaar);
        user.setKycOtp(otp);
        user.setKycOtpExpiry(LocalDateTime.now().plusMinutes(10)); // OTP valid for 10 minutes
        userRepo.save(user);

        // In a real application, OTP would be sent via SMS.
        // For academic demonstration, it is returned in the response.
        return ResponseEntity.ok(Map.of(
                "message", "OTP generated successfully (simulated). Use the OTP below to verify.",
                "otp", otp,  // ← Simulated: returned in response for demo
                "expiresInMinutes", 10
        ));
    }

    /**
     * POST /api/kyc/verify-otp
     * Body: { "otp": "12345" }
     * Verifies the OTP and marks KYC as verified.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@AuthenticationPrincipal User principal,
                                       @RequestBody Map<String, String> body) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        String inputOtp = body.get("otp");
        if (inputOtp == null || inputOtp.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "OTP is required"));
        }

        User user = userRepo.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (Boolean.TRUE.equals(user.getKycVerified())) {
            return ResponseEntity.badRequest().body(Map.of("error", "KYC already verified"));
        }

        if (user.getKycOtp() == null || user.getKycOtpExpiry() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No OTP found. Please request a new OTP."));
        }

        if (LocalDateTime.now().isAfter(user.getKycOtpExpiry())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "OTP has expired. Please request a new OTP."));
        }

        if (!user.getKycOtp().equals(inputOtp.trim())) {
            return ResponseEntity.status(400).body(Map.of("error", "Invalid OTP. Please try again."));
        }

        // OTP matched — mark KYC as verified
        user.setKycVerified(true);
        user.setKycOtp(null);         // Clear OTP after successful verification
        user.setKycOtpExpiry(null);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of(
                "message", "KYC verified successfully!",
                "kycVerified", true
        ));
    }

    /**
     * GET /api/kyc/status
     * Returns current KYC status of the logged-in user.
     */
    @GetMapping("/status")
    public ResponseEntity<?> kycStatus(@AuthenticationPrincipal User principal) {
        if (principal == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }
        User user = userRepo.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(Map.of(
                "kycVerified", Boolean.TRUE.equals(user.getKycVerified()),
                "aadhaarNumber", user.getAadhaarNumber() != null ? user.getAadhaarNumber() : ""
        ));
    }
}
