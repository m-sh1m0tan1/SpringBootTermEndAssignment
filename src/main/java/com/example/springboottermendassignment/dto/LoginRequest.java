package com.example.springboottermendassignment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class LoginRequest {
    private String mail;
    @JsonProperty("password")
    private String plainPassword;
}
