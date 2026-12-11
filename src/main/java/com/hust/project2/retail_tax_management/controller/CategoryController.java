package com.hust.project2.retail_tax_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.hust.project2.retail_tax_management.entity.Category;
import com.hust.project2.retail_tax_management.service.AuditLogService;
import com.hust.project2.retail_tax_management.service.CategoryService;
import org.springframework.security.core.Authentication;
@Controller
public class CategoryController {

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private AuditLogService auditLogService;


    @GetMapping("/categories")
    public String listCategory(Model model){

        model.addAttribute("categories",
                categoryService.getAllCategories());

        return "category-list";
    }

    @GetMapping("/categories/new")
    public String newCategory(Model model){

        model.addAttribute("category",
                new Category());

        return "category-form";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@ModelAttribute Category category,
    		Authentication authentication){

        categoryService.saveCategory(category);
        auditLogService.save(
        		authentication.getName(),
        		"TẠO DANH MỤC",
        		
        		"Thêm danh mục "+category.getName()
        		);

        return "redirect:/categories";
    }

    @GetMapping("/categories/edit/{id}")
    public String editCategory(@PathVariable Long id, Model model, Authentication authentication){

        Category category = categoryService.getCategoryById(id);

        model.addAttribute("category", category);
        auditLogService.save(
        		authentication.getName(),
        		"SỬA DANH MỤC",
        		"Sửa danh mục "+category.getName()
        		);

        return "category-form";
    }

    @GetMapping("/categories/delete/{id}")
    public String deleteCategory(
            @PathVariable Long id,
            Authentication authentication){

        Category category = categoryService.getCategoryById(id);

        categoryService.deleteCategory(id);

        auditLogService.save(
                authentication.getName(),
                "XÓA DANH MỤC",
                "Xóa danh mục " + category.getName()
        );

        return "redirect:/categories";
    }
    

}