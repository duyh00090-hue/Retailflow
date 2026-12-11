package com.hust.project2.retail_tax_management.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.hust.project2.retail_tax_management.entity.InvoiceDetail;
import com.hust.project2.retail_tax_management.repository.InvoiceDetailRepository;

@Service
public class InvoiceDetailService {

    @Autowired
    private InvoiceDetailRepository invoiceDetailRepository;

    public List<InvoiceDetail> getAllDetails() {

        return invoiceDetailRepository.findAll();

    }

    public InvoiceDetail saveDetail(InvoiceDetail detail) {

        return invoiceDetailRepository.save(detail);

    }

}