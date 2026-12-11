package com.hust.project2.retail_tax_management.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.hust.project2.retail_tax_management.entity.Invoice;
import com.hust.project2.retail_tax_management.entity.InvoiceDetail;
import com.hust.project2.retail_tax_management.service.AuditLogService;
import com.hust.project2.retail_tax_management.service.InvoiceService;
import com.hust.project2.retail_tax_management.service.PaymentService;
import com.hust.project2.retail_tax_management.service.ProductService;
import com.hust.project2.retail_tax_management.service.UserService;

@Controller
public class InvoiceController {
	
	@Autowired
	private UserService userService;
	
	@Autowired
	private PasswordEncoder passwordEncoder;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private ProductService productService;

    @Autowired
    private PaymentService paymentService;
    @Autowired
    private AuditLogService auditLogService;


    @GetMapping("/invoices")
    public String listInvoices(Model model) {

        model.addAttribute(
                "invoices",
                invoiceService.getAllInvoices());

        return "invoice-list";
    }

    @GetMapping("/invoices/new")
    public String createInvoice(Model model) {

        Invoice invoice = new Invoice();

        invoice.setInvoiceDate(LocalDate.now());

        invoice.getDetails().add(new InvoiceDetail());

        model.addAttribute("invoice", invoice);

        model.addAttribute(
                "products",
                productService.getAllProducts());

        return "invoice-form";
    }

    @PostMapping("/invoices/save")
    public String saveInvoice(
            @ModelAttribute Invoice invoice,
            Model model, Authentication authentication) {

        try {
        	if (invoice.getInvoiceDate() == null) {
        	    invoice.setInvoiceDate(LocalDate.now());
        	}

            invoiceService.saveInvoice(invoice);
            auditLogService.save(

            		authentication.getName(),

            		"TẠO HÓA ĐƠN",


            		"Tạo hóa đơn id: " + invoice.getId()

            		);

            return "redirect:/invoices";

        } catch (RuntimeException e) {

            if (invoice.getDetails().isEmpty()) {
                invoice.getDetails().add(new InvoiceDetail());
            }

            model.addAttribute("invoice", invoice);

            model.addAttribute(
                    "products",
                    productService.getAllProducts());

            model.addAttribute(
                    "error",
                    e.getMessage());

            return "invoice-form";
        }
    }
 // Xem chi tiết hóa đơn
    @GetMapping("/invoices/{id}")
    public String viewInvoice(
            @PathVariable Long id,
            Model model){

        Invoice invoice =
                invoiceService.getInvoiceById(id);


        model.addAttribute(
                "invoice",
                invoice
        );

        if (invoice != null) {
            model.addAttribute("pay", paymentService.info(invoice));
        }


        return "invoice-detail";
    }
    @PostMapping("/invoices/delete-all")
    public String deleteAllInvoices(
            @RequestParam String password,
            Authentication authentication) {

        String username = authentication.getName();

        com.hust.project2.retail_tax_management.entity.User currentUser =
                userService.findByUsername(username);

        if (!passwordEncoder.matches(password, currentUser.getPassword())) {
            return "redirect:/invoices?error";
        }

        invoiceService.deleteAll();

        return "redirect:/invoices";
    }
    @PostMapping("/invoices/cancel/{id}")
    public String cancelInvoice(
            @PathVariable Long id,
            Authentication authentication){

        Invoice invoice = invoiceService.getInvoiceById(id);

        try {
            invoiceService.cancelInvoice(id);
        } catch (RuntimeException e) {
            return "redirect:/invoices?cancelError";
        }

        auditLogService.save(

                authentication.getName(),

                "HỦY HÓA ĐƠN",

                "Hủy hóa đơn id: " + invoice.getId()

        );

        return "redirect:/invoices";

    }
    

}