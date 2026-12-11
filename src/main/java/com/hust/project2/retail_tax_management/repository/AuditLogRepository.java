package com.hust.project2.retail_tax_management.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hust.project2.retail_tax_management.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogRepository 
extends JpaRepository<AuditLog,Long>{


    List<AuditLog> findTop10ByOrderByCreatedAtDesc();


    List<AuditLog> findByUsernameContaining(String username);
    List<AuditLog> findByUsernameContainingIgnoreCaseAndActionContainingIgnoreCaseAndCreatedAtBetweenOrderByCreatedAtDesc(
            String username,
            String action,
            LocalDateTime from,
            LocalDateTime to
            );
    Page<AuditLog>
    findByUsernameContainingIgnoreCaseAndActionContainingIgnoreCaseAndCreatedAtBetweenOrderByCreatedAtDesc(
            String username,
            String action,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    );

}