package com.hust.project2.retail_tax_management.entity;


import jakarta.persistence.*;
import java.time.LocalDateTime;


@Entity
@Table(name="audit_logs")
public class AuditLog {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    private String username;


    private String action;


    @Column(length = 500)
    private String description;


    private LocalDateTime createdAt;


    public AuditLog(){

    }


    public AuditLog(
            String username,
            String action,
            String description){

        this.username=username;
        this.action=action;
        this.description=description;
        this.createdAt=LocalDateTime.now();

    }



    public Long getId(){
        return id;
    }


    public String getUsername(){
        return username;
    }


    public String getAction(){
        return action;
    }


    public String getDescription(){
        return description;
    }


    public LocalDateTime getCreatedAt(){
        return createdAt;
    }

}
