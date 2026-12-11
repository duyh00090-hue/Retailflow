package com.hust.project2.retail_tax_management.service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hust.project2.retail_tax_management.entity.Invoice;
import com.hust.project2.retail_tax_management.entity.PaymentTransaction;
import com.hust.project2.retail_tax_management.repository.InvoiceRepository;
import com.hust.project2.retail_tax_management.repository.PaymentTransactionRepository;

/**
 * Nghiệp vụ thanh toán chuyển khoản qua Casso:
 *  1. Sinh mã QR VietQR kèm nội dung chuyển khoản "HD<id>"
 *  2. Nhận giao dịch từ webhook, tìm hóa đơn theo nội dung, cập nhật trạng thái thanh toán
 */
@Service
public class PaymentService {

    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentTransactionRepository txRepository;
    @Autowired private AuditLogService auditLogService;

    @Value("${payment.prefix:HD}")        private String prefix;
    @Value("${payment.bank-id:}")         private String bankId;       // vd: MBBank, VCB hoặc BIN 970422
    @Value("${payment.account-no:}")      private String accountNo;
    @Value("${payment.account-name:}")    private String accountName;

    /** Thông tin hiển thị trên trang hóa đơn. */
    public static class PaymentInfo {
        private final String code;
        private final String qrUrl;
        private final String bankId, accountNo, accountName;
        private final long amountDue;

        PaymentInfo(String code, String qrUrl, String bankId, String accountNo,
                    String accountName, long amountDue) {
            this.code = code; this.qrUrl = qrUrl; this.bankId = bankId;
            this.accountNo = accountNo; this.accountName = accountName;
            this.amountDue = amountDue;
        }
        public String getCode() { return code; }
        public String getQrUrl() { return qrUrl; }
        public String getBankId() { return bankId; }
        public String getAccountNo() { return accountNo; }
        public String getAccountName() { return accountName; }
        public long getAmountDue() { return amountDue; }
        public boolean isConfigured() { return qrUrl != null; }
    }

    public String paymentCode(Invoice invoice) {
        return prefix + invoice.getId();
    }

    public PaymentInfo info(Invoice invoice) {
        long due = Math.max(0, Math.round(invoice.getTotal() - invoice.getPaidAmount()));
        String code = paymentCode(invoice);
        String qr = null;
        if (!bankId.isBlank() && !accountNo.isBlank()) {
            qr = "https://img.vietqr.io/image/" + bankId + "-" + accountNo + "-compact2.png"
                    + "?amount=" + due
                    + "&addInfo=" + enc(code)
                    + "&accountName=" + enc(accountName);
        }
        return new PaymentInfo(code, qr, bankId, accountNo, accountName, due);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------ webhook

    /**
     * Xử lý body webhook đã được xác thực chữ ký.
     * Hỗ trợ cả 2 định dạng của Casso: data là object (Webhook V2) hoặc mảng (Webhook cũ).
     *
     * @return danh sách kết quả xử lý từng giao dịch (để log / trả về)
     */
    @Transactional
    public List<String> processWebhook(Map<String, Object> body) {
        List<Map<String, Object>> txs = new ArrayList<>();
        Object data = body.get("data");
        if (data instanceof List) {
            for (Object o : (List<?>) data) {
                if (o instanceof Map) txs.add(castMap(o));
            }
        } else if (data instanceof Map) {
            txs.add(castMap(data));
        }

        List<String> results = new ArrayList<>();
        for (Map<String, Object> t : txs) {
            results.add(processOne(t));
        }
        return results;
    }

    private String processOne(Map<String, Object> t) {
        Long cassoId = toLong(t.get("id"));
        long amount = toLong(t.get("amount")) == null ? 0 : toLong(t.get("amount"));
        String description = t.get("description") == null ? "" : t.get("description").toString();
        Object ref = t.get("reference") != null ? t.get("reference") : t.get("tid");

        // 1. Chống xử lý trùng
        if (cassoId != null && txRepository.existsByCassoId(cassoId)) {
            return "Bỏ qua giao dịch trùng id=" + cassoId;
        }

        PaymentTransaction tx = new PaymentTransaction();
        tx.setCassoId(cassoId);
        tx.setReference(ref == null ? null : ref.toString());
        tx.setDescription(description);
        tx.setAmount(amount);

        // 2. Chỉ xử lý tiền vào (tiền ra Casso gửi số âm)
        if (amount <= 0) {
            tx.setNote("Bỏ qua: không phải giao dịch tiền vào");
            txRepository.save(tx);
            return tx.getNote();
        }

        // 3. Tìm mã hóa đơn trong nội dung chuyển khoản, vd "NGUYEN VAN A HD12 FT2603"
        Matcher m = Pattern.compile(Pattern.quote(prefix) + "(\\d{1,9})",
                Pattern.CASE_INSENSITIVE).matcher(description);
        Invoice invoice = m.find()
                ? invoiceRepository.findById(Long.parseLong(m.group(1))).orElse(null)
                : null;

        if (invoice == null) {
            tx.setNote("Không khớp hóa đơn nào");
        } else if ("Đã hủy".equals(invoice.getStatus())) {
            tx.setInvoiceId(invoice.getId());
            tx.setNote("Hóa đơn đã hủy, cần hoàn tiền thủ công");
        } else {
            // 4. Cộng dồn tiền đã nhận; đủ tiền thì chuyển sang "Đã thanh toán"
            invoice.setPaidAmount(invoice.getPaidAmount() + amount);
            if (invoice.getPaidAmount() + 0.5 >= invoice.getTotal()) {
                invoice.setPaymentStatus(Invoice.PAID);
                invoice.setPaidAt(LocalDateTime.now());
            } else {
                invoice.setPaymentStatus(Invoice.PARTIAL);
            }
            invoiceRepository.save(invoice);

            tx.setInvoiceId(invoice.getId());
            tx.setNote("Đã ghi nhận vào hóa đơn → " + invoice.getPaymentStatus());
            auditLogService.save("CASSO", "THANH TOÁN",
                    "Hóa đơn " + paymentCode(invoice) + " nhận " + amount + "đ ("
                            + invoice.getPaymentStatus() + "), Casso id: " + cassoId);
        }
        txRepository.save(tx);
        return tx.getNote();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object o) {
        return (Map<String, Object>) o;
    }

    private static Long toLong(Object o) {
        if (o instanceof BigDecimal) return ((BigDecimal) o).longValue();
        if (o instanceof String) {
            try { return Long.parseLong(((String) o).trim()); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }
}
