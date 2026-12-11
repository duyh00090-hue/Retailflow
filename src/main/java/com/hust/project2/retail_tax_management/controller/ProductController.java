package com.hust.project2.retail_tax_management.controller;

import java.util.List;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.hust.project2.retail_tax_management.entity.Product;
import com.hust.project2.retail_tax_management.service.AuditLogService;
import com.hust.project2.retail_tax_management.service.CategoryService;
import com.hust.project2.retail_tax_management.service.ProductService;

import jakarta.servlet.http.HttpServletResponse;
@Controller
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private AuditLogService auditLogService;

    // Danh sách sản phẩm
    @GetMapping("/products")
    public String listProducts(Model model) {

        model.addAttribute("products", productService.getAllProducts());

        return "product-list";
    }

    // Mở form thêm
    @GetMapping("/products/new")
    public String showNewProductForm(Model model) {

        Product product = new Product();

        model.addAttribute("product", product);
        model.addAttribute("categories", categoryService.getAllCategories());

        return "product-form";
    }

    // Lưu sản phẩm
    @PostMapping("/products/save")
    public String saveProduct(
            @ModelAttribute Product product,
            Authentication authentication) {


        boolean isNew =
                product.getId()==null;


        productService.saveProduct(product);



        auditLogService.save(

            authentication.getName(),

            isNew?
            "TẠO SẢN PHẨM":
            "SỬA SẢN PHẨM",

            isNew?
            "Thêm sản phẩm "+product.getName():
            "Sửa sản phẩm "+product.getName()

        );


        return "redirect:/products";
    }

    // Mở form sửa
    @GetMapping("/products/edit/{id}")
    public String editProduct(
            @PathVariable Long id,
            Model model) {

        model.addAttribute(
                "product",
                productService.getProductById(id));

        model.addAttribute(
                "categories",
                categoryService.getAllCategories());

        return "product-form";
    }

    // Xóa
    @GetMapping("/products/delete/{id}")
    public String deleteProduct(
            @PathVariable Long id,
            Authentication authentication){


        Product p =
        productService.getProductById(id);


        productService.deleteProduct(id);



        auditLogService.save(

            authentication.getName(),

            "XÓA SẢN PHẨM",

            "Xóa sản phẩm "+p.getName()

        );


        return "redirect:/products";
    }

    // Tìm kiếm
    @GetMapping("/products/search-page")
    public String searchProduct(
            @RequestParam String keyword,
            Model model) {

        model.addAttribute(
                "products",
                productService.searchProduct(keyword));

        return "product-list";
    }
 // API tìm kiếm sản phẩm
    @GetMapping("/products/search")
    @ResponseBody
    public List<Product> searchProducts(
            @RequestParam String keyword){

        return productService
                .searchProducts(keyword);

    }
    @PostMapping("/products/delete-all")
    public String deleteAll(
            @RequestParam String password,
            Authentication authentication) {

        UserDetails user =
                (UserDetails) authentication.getPrincipal();

        if (!passwordEncoder.matches(password, user.getPassword())) {
            return "redirect:/products?error";
        }

        productService.deleteAll();

        return "redirect:/products";
    }
    @PostMapping("/products/import")
    public String importExcel(
            @RequestParam("file") MultipartFile file,
            Model model){

        try{

            productService.importExcel(file);

            return "redirect:/products";

        }catch (Exception e){

            model.addAttribute(
                    "products",
                    productService.getAllProducts());

            model.addAttribute(
                    "error",
                    e.getMessage());

            return "product-list";
        }

    }
    @GetMapping("/products/export")
    public void exportExcel(HttpServletResponse response) throws Exception{

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=products.xlsx");

        Workbook workbook = productService.exportExcel();

        workbook.write(response.getOutputStream());

        workbook.close();

    }
    @GetMapping("/products/template")
    public void downloadTemplate(HttpServletResponse response) throws Exception {

        Workbook workbook = new XSSFWorkbook();

        Sheet sheet = workbook.createSheet("Template");

        Row row = sheet.createRow(0);

        row.createCell(0).setCellValue("ID");
        row.createCell(1).setCellValue("Tên");
        row.createCell(2).setCellValue("Danh mục");
        row.createCell(3).setCellValue("Giá bán");
        row.createCell(4).setCellValue("Giá nhập");
        row.createCell(5).setCellValue("Ngày nhập");
        row.createCell(6).setCellValue("Hạn sử dụng");
        row.createCell(7).setCellValue("Số lượng");

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(
                "Content-Disposition",
                "attachment; filename=Template_Products.xlsx");

        workbook.write(response.getOutputStream());
        workbook.close();
    }

}