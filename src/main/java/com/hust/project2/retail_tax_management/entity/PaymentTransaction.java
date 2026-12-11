package com.hust.project2.retail_tax_management.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long cassoId;            

    private String reference;        

    @Column(length = 500)
    private String description;      

    private Long amount;             

    private Long invoiceId;         

    @Column(length = 255)
    private String note;             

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
