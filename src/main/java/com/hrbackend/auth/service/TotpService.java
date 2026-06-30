package com.hrbackend.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * TOTP (Time-based One-Time Password) service for MFA.
 * Implements RFC 6238 without external dependencies.
 */
@Service
public class TotpService {

    private static final Logger log = LoggerFactory.getLogger(TotpService.class);
    private static final int SECRET_LENGTH = 20; // 160 bits
    private static final int CODE_DIGITS = 6;
    private static final int TIME_STEP_SECONDS = 30;
    private static final int ALLOWED_TIME_DRIFT = 1; // ±1 window (±30s)
    private static final String ISSUER = "NexusHR";

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generate a new TOTP secret key (Base32 encoded).
     */
    public String generateSecret() {
        byte[] buffer = new byte[SECRET_LENGTH];
        secureRandom.nextBytes(buffer);
        return base32Encode(buffer);
    }

    /**
     * Verify a TOTP code against the secret.
     * Allows ±1 time window for clock drift.
     */
    public boolean verifyCode(String secret, String code) {
        if (secret == null || code == null || code.length() != CODE_DIGITS) {
            return false;
        }

        try {
            int codeInt = Integer.parseInt(code);
            long currentInterval = System.currentTimeMillis() / 1000 / TIME_STEP_SECONDS;

            // Check current window and ±1 for clock drift
            for (int i = -ALLOWED_TIME_DRIFT; i <= ALLOWED_TIME_DRIFT; i++) {
                int expectedCode = generateCode(secret, currentInterval + i);
                if (expectedCode == codeInt) {
                    return true;
                }
            }
        } catch (NumberFormatException e) {
            log.warn("Invalid TOTP code format");
        }

        return false;
    }

    /**
     * Generate the otpauth:// URI for QR code generation.
     */
    public String generateQrCodeUri(String secret, String email) {
        String encoded = URLEncoder.encode(ISSUER + ":" + email, StandardCharsets.UTF_8);
        String issuerEncoded = URLEncoder.encode(ISSUER, StandardCharsets.UTF_8);
        return String.format("otpauth://totp/%s?secret=%s&issuer=%s&digits=%d&period=%d",
                encoded, secret, issuerEncoded, CODE_DIGITS, TIME_STEP_SECONDS);
    }

    // ---- Private helpers ----

    private int generateCode(String base32Secret, long timeInterval) {
        byte[] key = base32Decode(base32Secret);
        byte[] data = new byte[8];
        for (int i = 7; i >= 0; i--) {
            data[i] = (byte) (timeInterval & 0xFF);
            timeInterval >>= 8;
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            return binary % (int) Math.pow(10, CODE_DIGITS);

        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("TOTP generation failed", e);
        }
    }

    // Base32 encoding/decoding (RFC 4648)
    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private String base32Encode(byte[] data) {
        StringBuilder result = new StringBuilder();
        int buffer = 0, bitsLeft = 0;

        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                result.append(BASE32_CHARS.charAt((buffer >> bitsLeft) & 0x1F));
            }
        }

        if (bitsLeft > 0) {
            result.append(BASE32_CHARS.charAt((buffer << (5 - bitsLeft)) & 0x1F));
        }

        return result.toString();
    }

    private byte[] base32Decode(String encoded) {
        encoded = encoded.toUpperCase().replaceAll("[^A-Z2-7]", "");
        int buffer = 0, bitsLeft = 0;
        byte[] result = new byte[encoded.length() * 5 / 8];
        int index = 0;

        for (char c : encoded.toCharArray()) {
            buffer = (buffer << 5) | BASE32_CHARS.indexOf(c);
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                result[index++] = (byte) (buffer >> bitsLeft);
            }
        }

        return result;
    }
}
