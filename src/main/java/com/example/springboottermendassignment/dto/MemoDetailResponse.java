package com.example.springboottermendassignment.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class MemoDetailResponse {
    private Integer id;
    private String title;
    private String text;
    private Instant createdAt;
}
