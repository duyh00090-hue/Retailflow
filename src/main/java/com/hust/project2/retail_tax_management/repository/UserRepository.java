package com.hust.project2.retail_tax_management.repository;

import com.hust.project2.retail_tax_management.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    User findByUsername(String username);

}