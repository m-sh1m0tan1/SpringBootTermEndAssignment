package com.example.springboottermendassignment.exception.handler;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class BadCredentialsExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<String>  handleBadCredentialsException(BadCredentialsException e) {
        return new ResponseEntity<>("メールアドレスまたはパスワードが違います", HttpStatus.UNAUTHORIZED); // 401
    }
}
