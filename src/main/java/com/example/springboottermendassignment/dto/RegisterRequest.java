package com.example.springboottermendassignment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class RegisterRequest {
    private String mail;
    private String name;
    @JsonProperty("password")
    private String plainPassword;
}
