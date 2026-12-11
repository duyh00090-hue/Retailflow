package com.hust.project2.retail_tax_management.service;

import com.hust.project2.retail_tax_management.entity.ImportDetail;
import com.hust.project2.retail_tax_management.repository.ImportDetailRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ImportDetailService {

    @Autowired
    private ImportDetailRepository repository;

    public ImportDetail save(ImportDetail detail){
        return repository.save(detail);
    }
}