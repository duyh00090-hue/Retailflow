package com.hust.project2.retail_tax_management.service;

import com.hust.project2.retail_tax_management.entity.User;
import com.hust.project2.retail_tax_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepository repository;

    public User findByUsername(String username) {
        return repository.findByUsername(username);
    }

    public void save(User user) {
        repository.save(user);
    }
}