package com.hust.project2.retail_tax_management.payment;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Xác thực request webhook gọi từ Casso. Hỗ trợ 2 kiểu tích hợp:
 *
 *  - Webhook V2: header X-Casso-Signature = "t=<timestamp>,v1=<hex>"
 *                v1 = HMAC-SHA512( key, t + "." + JSON_đã_sắp_xếp_key ), hex.
 *  - Webhook (cũ): header secure-token == chuỗi bí mật cấu hình trên Casso.
 *
 * Chưa cấu hình khóa nào => từ chối mọi request (an toàn mặc định).
 * Khi xác thực thất bại, lý do được ghi vào log (không in ra key) để dễ gỡ lỗi.
 */
@Component
public class CassoVerifier {

    private static final Logger log = LoggerFactory.getLogger(CassoVerifier.class);

    @Value("${casso.secure-key:}")
    private String secureKey;      // Key bảo mật của Webhook V2

    @Value("${casso.secure-token:}")
    private String secureToken;    // Key bảo mật của Webhook cũ

    public boolean verify(Map<String, Object> body, String signatureHeader, String tokenHeader) {
        // trim(): file .properties giữ nguyên dấu cách thừa ở cuối dòng
        String key = secureKey == null ? "" : secureKey.trim();
        String token = secureToken == null ? "" : secureToken.trim();

        if (signatureHeader != null && !signatureHeader.isBlank()) {
            if (key.isEmpty()) {
                log.warn("Casso V2: casso.secure-key đang TRỐNG, ứng dụng chưa nạp được key "
                        + "(kiểm tra application.properties / biến môi trường CASSO_SECURE_KEY và chạy lại ứng dụng)");
                return false;
            }
            boolean ok = verifyV2(body, signatureHeader, key);
            if (!ok) {
                logMismatch(body, signatureHeader, key);
            }
            return ok;
        }
        if (tokenHeader != null && !tokenHeader.isBlank()) {
            if (token.isEmpty()) {
                log.warn("Casso (cũ): casso.secure-token đang TRỐNG");
                return false;
            }
            boolean ok = constantTimeEquals(token, tokenHeader.trim());
            if (!ok) log.warn("Casso (cũ): secure-token không khớp");
            return ok;
        }
        log.warn("Webhook không có header X-Casso-Signature lẫn secure-token");
        return false;
    }

    /** Public static để dễ kiểm thử bằng bộ dữ liệu mẫu của Casso. */
    public static boolean verifyV2(Map<String, Object> body, String signatureHeader, String key) {
        try {
            String[] tv = parseHeader(signatureHeader);
            if (tv[0] == null || tv[1] == null) return false;
            return constantTimeEquals(computeHex(body, tv[0], key), tv[1].toLowerCase());
        } catch (Exception e) {
            return false;
        }
    }

    private static String[] parseHeader(String header) {
        String t = null, v1 = null;
        for (String part : header.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            String name = part.substring(0, eq).trim();
            String val = part.substring(eq + 1).trim();
            if (name.equals("t")) t = val;
            else if (name.equals("v1")) v1 = val;
        }
        return new String[] { t, v1 };
    }

    private static String computeHex(Map<String, Object> body, String t, String key) throws Exception {
        String message = t + "." + JsonLite.canonical(body);
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        byte[] hash = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    /** Ghi log chẩn đoán, KHÔNG in key (chỉ in độ dài). Xóa đoạn này khi chạy thật. */
    private void logMismatch(Map<String, Object> body, String header, String key) {
        try {
            String[] tv = parseHeader(header);
            String expected = tv[0] == null ? "?" : computeHex(body, tv[0], key);
            log.warn("Casso V2: chữ ký KHÔNG khớp. độ dài key đang dùng={}, t={}, "
                            + "chữ ký nhận (10 ký tự đầu)={}, chữ ký tính lại (10 ký tự đầu)={}",
                    key.length(), tv[0],
                    tv[1] == null ? "?" : tv[1].substring(0, Math.min(10, tv[1].length())),
                    expected.substring(0, Math.min(10, expected.length())));
            log.warn("Casso V2: chuỗi JSON đã chuẩn hóa dùng để ký = {}", JsonLite.canonical(body));
        } catch (Exception e) {
            log.warn("Casso V2: không ghi được log chẩn đoán: {}", e.toString());
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}