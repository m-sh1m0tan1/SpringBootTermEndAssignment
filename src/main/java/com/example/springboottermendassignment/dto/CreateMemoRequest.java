package com.example.springboottermendassignment.dto;

import lombok.Data;

@Data
public class CreateMemoRequest {
    private String title;
    private String text;
}
