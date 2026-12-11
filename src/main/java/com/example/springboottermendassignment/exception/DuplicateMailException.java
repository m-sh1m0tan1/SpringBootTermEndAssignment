package com.example.springboottermendassignment.exception;

public class DuplicateMailException extends RuntimeException {
    public DuplicateMailException(String message) {
        super(message);
    }
}
