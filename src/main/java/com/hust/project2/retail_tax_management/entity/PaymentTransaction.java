package com.hust.project2.retail_tax_management.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

/**
 * Mỗi giao dịch "tiền vào" mà Casso báo về. Dùng để:
 *  - chống xử lý trùng (cassoId là duy nhất, Casso có thể gọi lại webhook nhiều lần)
 *  - lưu vết, kể cả giao dịch không khớp hóa đơn nào để đối soát thủ công
 */
@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long cassoId;            // id giao dịch do Casso cấp

    private String reference;        // mã giao dịch phía ngân hàng

    @Column(length = 500)
    private String description;      // nội dung chuyển khoản

    private Long amount;             // VND

    private Long invoiceId;          // hóa đơn khớp được (null nếu không khớp)

    @Column(length = 255)
    private String note;             // kết quả xử lý

    private LocalDateTime receivedAt = LocalDateTime.now();

    public PaymentTransaction() {
    }

    public Long getId() { return id; }
    public Long getCassoId() { return cassoId; }
    public void setCassoId(Long cassoId) { this.cassoId = cassoId; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description != null && description.length() > 500
                ? description.substring(0, 500) : description;
    }
    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }
    public Long getInvoiceId() { return invoiceId; }
    public void setInvoiceId(Long invoiceId) { this.invoiceId = invoiceId; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }
}
