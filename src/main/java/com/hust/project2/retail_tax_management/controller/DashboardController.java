package com.hust.project2.retail_tax_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.hust.project2.retail_tax_management.service.AuditLogService;
import com.hust.project2.retail_tax_management.service.InvoiceService;
import com.hust.project2.retail_tax_management.service.ProductService;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import com.hust.project2.retail_tax_management.entity.Product;
import org.springframework.web.bind.annotation.RequestParam;
@Controller
public class DashboardController {

    @Autowired
    private ProductService productService;

    @Autowired
    private InvoiceService invoiceService;
    @Autowired
    private AuditLogService auditLogService;

    @GetMapping("/dashboard")
    public String dashboard(
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            Model model) {

        List<Product> products = productService.getAllProducts();

        var invoices = invoiceService.getAllInvoices();

        // ==========================
        // Lọc theo ngày
        // ==========================

        if (fromDate != null && !fromDate.isEmpty()
                && toDate != null && !toDate.isEmpty()) {

            LocalDate from = LocalDate.parse(fromDate);
            LocalDate to = LocalDate.parse(toDate);

            invoices = invoices.stream()
                    .filter(i -> i.getInvoiceDate() != null)
                    .filter(i -> !i.getInvoiceDate().isBefore(from)
                            && !i.getInvoiceDate().isAfter(to))
                    .collect(Collectors.toList());
        }

        // ==========================
        // Tổng quan
        // ==========================

        long productCount = products.size();

        long invoiceCount = invoices.stream()
                .filter(i -> "Đã lập".equals(i.getStatus()))
                .count();

        double revenue = invoices.stream()
        		.filter(i -> "Đã lập".equals(i.getStatus()))
                .mapToDouble(i -> i.getTotal() == null ? 0 : i.getTotal())
                .sum();

        double tax = revenue * 0.015;
        

        // =======================
        // Giá vốn hàng đã bán
        // =======================

        double importCost = 0;

        for (var invoice : invoices) {

            if (!"ACTIVE".equals(invoice.getStatus())) {
                continue;
            }

            if (invoice.getDetails() != null) {

                for (var detail : invoice.getDetails()) {

                    Product product = detail.getProduct();

                    if (product != null) {

                        double price = product.getImportPrice() == null
                                ? 0
                                : product.getImportPrice();

                        importCost += detail.getQuantity() * price;
                    }
                }
            }
        }

        // =======================
        // Doanh thu sau thuế
        // =======================

        double revenueAfterTax = revenue - tax;

        // =======================
        // Lợi nhuận
        // =======================

        double profit = revenue - tax - importCost;

        model.addAttribute("productCount", productCount);
        model.addAttribute("invoiceCount", invoiceCount);
        model.addAttribute("revenue", revenue);
        model.addAttribute("tax", tax);
        model.addAttribute("revenueAfterTax", revenueAfterTax);
        model.addAttribute("importCost", importCost);

        model.addAttribute("profit", profit);

        // ==========================
        // Danh sách sắp hết hàng
        // ==========================

        List<Product> lowStockProducts = products.stream()
                .filter(p -> p.getQuantity() <= 10)
                .collect(Collectors.toList());

        model.addAttribute("lowStockProducts", lowStockProducts);

        model.addAttribute("lowStockCount", lowStockProducts.size());

        // ==========================
        // Doanh thu theo tháng
        // ==========================

        Map<String, Double> monthlyRevenue = new LinkedHashMap<>();

        for (int i = 1; i <= 12; i++) {
            monthlyRevenue.put("T" + i, 0.0);
        }

        invoices.stream()
        .filter(i -> "Đã lập".equals(i.getStatus()))
        .forEach(invoice -> {

            if (invoice.getInvoiceDate() != null
                    && invoice.getTotal() != null) {

                String key = "T" + invoice.getInvoiceDate().getMonthValue();

                monthlyRevenue.put(
                        key,
                        monthlyRevenue.get(key) + invoice.getTotal());
            }

        });

        model.addAttribute("monthlyRevenue", monthlyRevenue);

        // ==========================
        // Top sản phẩm bán chạy
        // ==========================

        Map<String, Integer> bestProducts = new LinkedHashMap<>();

        invoices.stream()
        .filter(i -> "Đã lập".equals(i.getStatus()))
        .forEach(invoice -> {

            if (invoice.getDetails() != null) {

                invoice.getDetails().forEach(detail -> {

                    String name = detail.getProduct().getName();

                    bestProducts.put(
                            name,
                            bestProducts.getOrDefault(name, 0)
                                    + detail.getQuantity());

                });

            }

        });

        Map<String, Integer> top5 = bestProducts.entrySet()

                .stream()

                .sorted((a, b) -> b.getValue() - a.getValue())

                .limit(5)

                .collect(Collectors.toMap(

                        Map.Entry::getKey,

                        Map.Entry::getValue,

                        (a, b) -> a,

                        LinkedHashMap::new));

        model.addAttribute("bestProducts", top5);

        model.addAttribute("fromDate", fromDate);

        model.addAttribute("toDate", toDate);
        model.addAttribute(
        	    "logs",
        	    auditLogService.getLatest()
        	);

        return "dashboard";
    }
}