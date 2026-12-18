package com.example.springboottermendassignment.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class MemoResponse {
    private Integer id;
    private String title;
    private Instant createdAt;
}
