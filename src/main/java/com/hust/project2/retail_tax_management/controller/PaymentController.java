package com.hust.project2.retail_tax_management.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.hust.project2.retail_tax_management.entity.Invoice;
import com.hust.project2.retail_tax_management.payment.CassoVerifier;
import com.hust.project2.retail_tax_management.payment.JsonLite;
import com.hust.project2.retail_tax_management.service.InvoiceService;
import com.hust.project2.retail_tax_management.service.PaymentService;

@RestController
public class PaymentController {

    @Autowired private CassoVerifier verifier;
    @Autowired private PaymentService paymentService;
    @Autowired private InvoiceService invoiceService;

    /**
     * Endpoint Casso gọi mỗi khi tài khoản ngân hàng có giao dịch mới.
     * Phải public (không đăng nhập) nhưng được bảo vệ bằng chữ ký / secure-token.
     * Trả 200 để Casso hiểu là đã nhận; trả 401 nếu xác thực thất bại.
     */
    @PostMapping("/api/casso/webhook")
    public ResponseEntity<Map<String, Object>> webhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Casso-Signature", required = false) String signature,
            @RequestHeader(value = "secure-token", required = false) String secureToken) {

        Map<String, Object> body;
        try {
            body = JsonLite.parseObject(rawBody);
        } catch (RuntimeException e) {
            return reply(HttpStatus.BAD_REQUEST, false, "JSON không hợp lệ", null);
        }

        if (!verifier.verify(body, signature, secureToken)) {
            return reply(HttpStatus.UNAUTHORIZED, false, "Sai chữ ký / secure-token", null);
        }

        Object error = body.get("error");
        if (error != null && !"0".equals(error.toString())) {
            return reply(HttpStatus.OK, true, "Casso báo error, bỏ qua", null);
        }

        List<String> results = paymentService.processWebhook(body);
        return reply(HttpStatus.OK, true, "OK", results);
    }

    /** Trang hóa đơn gọi định kỳ để biết khách đã thanh toán chưa (cần đăng nhập). */
    @GetMapping("/invoices/{id}/payment-status")
    public Map<String, Object> paymentStatus(@PathVariable Long id) {
        Invoice invoice = invoiceService.getInvoiceById(id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("paid", invoice != null && invoice.isPaid());
        m.put("status", invoice == null ? null : invoice.getPaymentStatus());
        m.put("paidAmount", invoice == null ? 0 : Math.round(invoice.getPaidAmount()));
        return m;
    }

    private static ResponseEntity<Map<String, Object>> reply(
            HttpStatus status, boolean success, String message, List<String> results) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", success);   // Casso "Strict mode" đọc trường này
        m.put("message", message);
        if (results != null) m.put("results", results);
        return ResponseEntity.status(status).body(m);
    }
}
