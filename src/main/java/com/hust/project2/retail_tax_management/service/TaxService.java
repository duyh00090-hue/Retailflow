package com.hust.project2.retail_tax_management.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.hust.project2.retail_tax_management.entity.TaxConfig;
import com.hust.project2.retail_tax_management.repository.TaxConfigRepository;

@Service
public class TaxService {

    @Autowired
    private TaxConfigRepository taxConfigRepository;

    public double calculateTax(double amount) {

        TaxConfig tax = taxConfigRepository.findById(1L).orElse(null);

        if (tax == null) {
            return amount * 0.015;
        }

        return amount * tax.getTaxRate() / 100;
    }

}