package com.hust.project2.retail_tax_management.service;

import org.apache.poi.ss.usermodel.*;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hust.project2.retail_tax_management.entity.Product;
import com.hust.project2.retail_tax_management.repository.CategoryRepository;
import com.hust.project2.retail_tax_management.repository.ProductRepository;
import com.hust.project2.retail_tax_management.entity.Category;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;
    
    @Autowired
    private CategoryRepository categoryRepository;

    // Danh sách sản phẩm
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // Lưu
    public Product saveProduct(Product product) {
        return productRepository.save(product);
    }

    // Theo ID
    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    // Xóa
    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }

    // Tìm kiếm
    public List<Product> searchProduct(String keyword) {
        return productRepository.findByNameContaining(keyword);
    }
 // Đếm sản phẩm sắp hết hàng
    public long lowStockCount(){

        return productRepository
                .countByQuantityLessThanEqual(10);

    }
 // Tìm kiếm sản phẩm
    public List<Product> searchProducts(String keyword){

        return productRepository
                .findByNameContaining(keyword);

    }
    public void deleteAll() {

        productRepository.deleteAll();

    }
    @Transactional
    public void importExcel(MultipartFile file) throws Exception {

        Workbook workbook = WorkbookFactory.create(file.getInputStream());

        Sheet sheet = workbook.getSheetAt(0);

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {

            Row row = sheet.getRow(i);

            if (row == null) continue;

            Product product = new Product();

            // Tên
            product.setName(row.getCell(1).getStringCellValue());

            // Danh mục
            String categoryName = row.getCell(2).getStringCellValue();

            Category category = categoryRepository.findByName(categoryName);

            if(category == null){

                workbook.close();

                throw new RuntimeException(
                        "Không tìm thấy danh mục: "
                        + categoryName);

            }

            product.setCategory(category);

            // Giá bán
            product.setPrice(row.getCell(3).getNumericCellValue());

            // Giá nhập
            product.setImportPrice(row.getCell(4).getNumericCellValue());

            // Ngày nhập
            if(row.getCell(5)!=null){

                product.setImportDate(
                        row.getCell(5)
                                .getLocalDateTimeCellValue()
                                .toLocalDate());

            }

            // Hạn sử dụng
            if(row.getCell(6)!=null){

                product.setExpiryDate(
                        row.getCell(6)
                                .getLocalDateTimeCellValue()
                                .toLocalDate());

            }

            // Số lượng
            product.setQuantity(
                    (int)row.getCell(7).getNumericCellValue());

            productRepository.save(product);

        }

        workbook.close();

    }
    public Workbook exportExcel() {

        Workbook workbook = new XSSFWorkbook();

        Sheet sheet = workbook.createSheet("Products");

        Row header = sheet.createRow(0);

        header.createCell(0).setCellValue("ID");
        header.createCell(1).setCellValue("Tên");
        header.createCell(2).setCellValue("Danh mục");
        header.createCell(3).setCellValue("Giá bán");
        header.createCell(4).setCellValue("Giá nhập");
        header.createCell(5).setCellValue("Ngày nhập");
        header.createCell(6).setCellValue("Hạn sử dụng");
        header.createCell(7).setCellValue("Số lượng");

        int rowNum = 1;

        for(Product p : productRepository.findAll()){

            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(p.getId());

            row.createCell(1).setCellValue(p.getName());

            row.createCell(2).setCellValue(
                    p.getCategory()==null ?
                            "" :
                            p.getCategory().getName());

            row.createCell(3).setCellValue(p.getPrice());

            row.createCell(4).setCellValue(p.getImportPrice());

            row.createCell(5).setCellValue(
                    p.getImportDate()==null ?
                            "" :
                            p.getImportDate().toString());

            row.createCell(6).setCellValue(
                    p.getExpiryDate()==null ?
                            "" :
                            p.getExpiryDate().toString());

            row.createCell(7).setCellValue(p.getQuantity());

        }

        for(int i=0;i<8;i++){

            sheet.autoSizeColumn(i);

        }

        return workbook;

    }

}