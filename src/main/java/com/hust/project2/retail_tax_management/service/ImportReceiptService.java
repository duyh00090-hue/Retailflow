package com.hust.project2.retail_tax_management.service;

import com.hust.project2.retail_tax_management.entity.ImportReceipt;
import com.hust.project2.retail_tax_management.repository.ImportReceiptRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ImportReceiptService {

    @Autowired
    private ImportReceiptRepository repository;

    public List<ImportReceipt> getAll() {
        return repository.findAll();
    }

    public ImportReceipt getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public void save(ImportReceipt receipt) {
        repository.save(receipt);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}