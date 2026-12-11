package com.hust.project2.retail_tax_management.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.hust.project2.retail_tax_management.entity.InvoiceDetail;


public interface InvoiceDetailRepository 
        extends JpaRepository<InvoiceDetail, Long>{


}