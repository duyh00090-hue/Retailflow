package com.hust.project2.retail_tax_management.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.hust.project2.retail_tax_management.entity.AuditLog;
import com.hust.project2.retail_tax_management.service.AuditLogService;

@Controller
public class AuditLogController {

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping("/audit")
    public String audit(

            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,

            Model model) {

        LocalDate from = null;
        LocalDate to = null;

        if (fromDate != null && !fromDate.isBlank()) {
            from = LocalDate.parse(fromDate);
        }

        if (toDate != null && !toDate.isBlank()) {
            to = LocalDate.parse(toDate);
        }

        Pageable pageable = PageRequest.of(page, 10);

        Page<AuditLog> logPage =
                auditLogService.filter(
                        username,
                        action,
                        from,
                        to,
                        pageable);

        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());

        model.addAttribute("username", username);
        model.addAttribute("action", action);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);

        return "audit-list";
    }

}