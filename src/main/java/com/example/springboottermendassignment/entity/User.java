package com.example.springboottermendassignment.entity;

import lombok.Data;

import java.time.Instant;

@Data
public class User {
    private Integer id;
    private String name;
    private String mail;
    private String password;
    private Instant createdAt;
}
