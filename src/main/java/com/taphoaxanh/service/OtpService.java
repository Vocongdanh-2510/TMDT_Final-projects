package com.taphoaxanh.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OtpService {

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private static final long OTP_TTL_SECONDS = 180; // 3 minutes
    private static final int MAX_ATTEMPTS = 5;

    private final Map<String, OtpRecord> otpStore = new ConcurrentHashMap<>();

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

    public String generateAndSendOtp(String rawPhone) {
        String phone = normalizePhone(rawPhone);
        if (!isValidVietnamPhone(phone)) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ (VD: 0901234567 hoặc 0766959252)");
        }
        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1_000_000));
        otpStore.put(phone, new OtpRecord(code, Instant.now().plusSeconds(OTP_TTL_SECONDS), 0));

        // Mô phỏng gửi SMS OTP (có thể thay bằng API eSMS / SpeedSMS / Twilio trong môi trường thật)
        log.info("==========================================================");
        log.info("  [SMS OTP] Gui toi SDT {}: Ma xac thuc Tap Hoa Xanh la {}", phone, code);
        log.info("  (Hieu luc trong 3 phut)");
        log.info("==========================================================");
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
        otpStore.put(phone, new OtpRecord(record.code, record.expiresAt, record.attempts + 1));
        return false;
    }

    private record OtpRecord(String code, Instant expiresAt, int attempts) {
    }
}
