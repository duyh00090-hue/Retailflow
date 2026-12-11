package com.hust.project2.retail_tax_management.dto;

import java.util.ArrayList;
import java.util.List;

public class InvoiceForm {

    private Long customerId;

    private List<InvoiceDetailForm> details = new ArrayList<>();

    public InvoiceForm() {
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public List<InvoiceDetailForm> getDetails() {
        return details;
    }

    public void setDetails(List<InvoiceDetailForm> details) {
        this.details = details;
    }

}