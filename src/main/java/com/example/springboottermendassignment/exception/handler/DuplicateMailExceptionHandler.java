package com.example.springboottermendassignment.exception.handler;

import com.example.springboottermendassignment.exception.DuplicateMailException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class DuplicateMailExceptionHandler {

    @ExceptionHandler(DuplicateMailException.class)
    public ResponseEntity<String> handleDuplicateMailException(DuplicateMailException e) {
        return new ResponseEntity<>(e.getMessage(), HttpStatus.CONFLICT);
    }
}
