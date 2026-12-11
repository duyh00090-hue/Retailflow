package com.hust.project2.retail_tax_management.service;


import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.hust.project2.retail_tax_management.entity.AuditLog;
import com.hust.project2.retail_tax_management.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


@Service
public class AuditLogService {


@Autowired
private AuditLogRepository repository;



public void save(
        String username,
        String action,
        String description){


    repository.save(
        new AuditLog(
            username,
            action,
            description
        )
    );

}



public List<AuditLog> getLatest(){

    return repository
            .findTop10ByOrderByCreatedAtDesc();

}



public List<AuditLog> search(String keyword){

    return repository
            .findByUsernameContaining(keyword);

}
public Page<AuditLog> filter(
        String username,
        String action,
        LocalDate fromDate,
        LocalDate toDate,
        Pageable pageable){

    if(username == null) username = "";
    if(action == null) action = "";

    LocalDateTime from =
            fromDate == null
                    ? LocalDateTime.of(2000,1,1,0,0)
                    : fromDate.atStartOfDay();

    LocalDateTime to =
            toDate == null
                    ? LocalDateTime.now()
                    : toDate.atTime(LocalTime.MAX);

    return repository
            .findByUsernameContainingIgnoreCaseAndActionContainingIgnoreCaseAndCreatedAtBetweenOrderByCreatedAtDesc(
                    username,
                    action,
                    from,
                    to,
                    pageable
            );
}

}