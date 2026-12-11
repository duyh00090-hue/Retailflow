package com.hust.project2.retail_tax_management.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hust.project2.retail_tax_management.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
	Category findByName(String name);
}