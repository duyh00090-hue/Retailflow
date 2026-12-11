package com.hust.project2.retail_tax_management.controller;

import com.hust.project2.retail_tax_management.entity.ImportDetail;
import com.hust.project2.retail_tax_management.entity.ImportReceipt;
import com.hust.project2.retail_tax_management.entity.Product;
import com.hust.project2.retail_tax_management.service.AuditLogService;
import com.hust.project2.retail_tax_management.service.ImportDetailService;
import com.hust.project2.retail_tax_management.service.ImportReceiptService;
import com.hust.project2.retail_tax_management.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/imports")
public class ImportController {

    @Autowired
    private ImportReceiptService importReceiptService;

    @Autowired
    private ImportDetailService importDetailService;

    @Autowired
    private ProductService productService;
    @Autowired
    private AuditLogService auditLogService;

    @GetMapping
    public String list(Model model) {

        model.addAttribute("receipts",
                importReceiptService.getAll());

        return "import-list";
    }
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {

        ImportReceipt receipt = importReceiptService.getById(id);

        model.addAttribute("receipt", receipt);

        return "import-detail";
    }

    @GetMapping("/delete/{id}")
    public String delete(@PathVariable Long id) {

        importReceiptService.delete(id);

        return "redirect:/imports";
    }

    @GetMapping("/new")
    public String newForm(Model model) {

        model.addAttribute("receipt", new ImportReceipt());

        model.addAttribute("products",
                productService.getAllProducts());

        return "import-form";
    }

    @PostMapping("/save")
    public String save(

            @ModelAttribute ImportReceipt receipt,

            @RequestParam("productId") java.util.List<Long> productIds,

            @RequestParam("quantity") java.util.List<Integer> quantities,

            @RequestParam("importPrice") java.util.List<Double> importPrices,
            Authentication authentication) {

        // Lưu phiếu trước
        importReceiptService.save(receipt);

        double total = 0;

        for (int i = 0; i < productIds.size(); i++) {

            Product product = productService.getProductById(productIds.get(i));

            if (product == null) {
                continue;
            }

            ImportDetail detail = new ImportDetail();

            detail.setReceipt(receipt);

            detail.setProduct(product);

            detail.setQuantity(quantities.get(i));

            detail.setImportPrice(importPrices.get(i));

            double amount = quantities.get(i) * importPrices.get(i);

            detail.setAmount(amount);

            importDetailService.save(detail);

            total += amount;

            // Cập nhật tồn kho

            product.setQuantity(
                    product.getQuantity() + quantities.get(i));

            product.setImportPrice(importPrices.get(i));

            product.setImportDate(receipt.getImportDate());

            productService.saveProduct(product);
        }

        receipt.setTotal(total);

        importReceiptService.save(receipt);
        auditLogService.save(

        		authentication.getName(),

        		"NHẬP KHO",


        		"Nhập kho mã phiếu: " + receipt.getId()

        		);

        return "redirect:/imports";
    }

}