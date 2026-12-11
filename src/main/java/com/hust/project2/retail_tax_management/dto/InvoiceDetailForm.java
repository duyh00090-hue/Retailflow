package com.hust.project2.retail_tax_management.dto;

public class InvoiceDetailForm {

    private Long productId;

    private Integer quantity;

    public InvoiceDetailForm() {
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

}