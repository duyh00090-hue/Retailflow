package com.hust.project2.retail_tax_management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "tax_config")
public class TaxConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double taxRate;

    public TaxConfig() {
    }

    public Long getId() {
        return id;
    }

    public Double getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(Double taxRate) {
        this.taxRate = taxRate;
    }

}