package com.example.springboottermendassignment.entity;

import lombok.Data;

import java.time.Instant;

@Data
public class Memo {
    private Integer id;
    private Integer ownerId;
    private String title;
    private String memoText;
    private Instant createdAt;
}
