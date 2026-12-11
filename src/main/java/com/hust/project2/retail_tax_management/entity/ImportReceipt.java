package com.hust.project2.retail_tax_management.entity;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "import_receipts")
public class ImportReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String supplierName;

    private LocalDate importDate;
    
    private Double total = 0.0;
    @OneToMany(
            mappedBy = "receipt",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ImportDetail> details = new ArrayList<>();

    public ImportReceipt() {
    }

    public Long getId() {
        return id;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public LocalDate getImportDate() {
        return importDate;
    }

    public void setImportDate(LocalDate importDate) {
        this.importDate = importDate;
    }
    public Double getTotal() {
        return total;
    }

    public void setTotal(Double total) {
        this.total = total;
    }

    public List<ImportDetail> getDetails() {
        return details;
    }

    public void setDetails(List<ImportDetail> details) {
        this.details = details;
    }
    public void addDetail(ImportDetail detail) {
        details.add(detail);
        detail.setReceipt(this);
    }

    public void removeDetail(ImportDetail detail) {
        details.remove(detail);
        detail.setReceipt(null);
    }
}