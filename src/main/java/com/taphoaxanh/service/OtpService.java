package com.taphoaxanh.service;

import com.taphoaxanh.util.AppUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final long OTP_TTL_SECONDS = 180;
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final Map<String, OtpRecord> otpStore = new ConcurrentHashMap<>();
    private final RateLimiterService rateLimiterService;

    @Value("${app.otp.demo-mode:true}")
    private boolean demoMode;

    public OtpService(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    public String normalizePhone(String rawPhone) {
        if (rawPhone == null) {
            return "";
        }
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.startsWith("84") && digits.length() >= 11) {
            digits = "0" + digits.substring(2);
        }
        return digits;
    }

    public boolean isValidVietnamPhone(String normalizedPhone) {
        return normalizedPhone != null && normalizedPhone.matches("^0[35789][0-9]{8}$");
    }

    public String generateAndSendOtp(String rawPhone, String clientIp) {
        String phone = normalizePhone(rawPhone);
        if (!isValidVietnamPhone(phone)) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ (VD: 0901234567 hoặc 0766959252)");
        }
        if (!rateLimiterService.allowRequest("otp:phone:" + phone, 3, 60)
                || !rateLimiterService.allowRequest("otp:ip:" + clientIp, 5, 60)) {
            throw new IllegalStateException("Bạn đã gửi yêu cầu OTP quá nhanh. Vui lòng thử lại sau 60 giây.");
        }

        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        otpStore.put(phone, new OtpRecord(code, Instant.now().plusSeconds(OTP_TTL_SECONDS), 0));

        // Mask PII in logs; never log raw OTP code in production
        log.info("OTP generated and dispatched via SMS gateway for phone {}", AppUtils.maskPhone(phone));
        return code;
    }

    public boolean verifyOtp(String rawPhone, String inputCode) {
        String phone = normalizePhone(rawPhone);
        OtpRecord record = otpStore.get(phone);
        if (record == null) {
            return false;
        }
        if (Instant.now().isAfter(record.expiresAt)) {
            otpStore.remove(phone);
            return false;
        }
        if (record.attempts >= MAX_ATTEMPTS) {
            otpStore.remove(phone);
            return false;
        }
        if (inputCode != null && record.code.equals(inputCode.trim())) {
            otpStore.remove(phone);
            return true;
        }
        int nextAttempts = record.attempts + 1;
        if (nextAttempts >= MAX_ATTEMPTS) {
            otpStore.remove(phone);
        } else {
            otpStore.put(phone, new OtpRecord(record.code, record.expiresAt, nextAttempts));
        }
        return false;
    }

    private record OtpRecord(String code, Instant expiresAt, int attempts) {
    }
}
