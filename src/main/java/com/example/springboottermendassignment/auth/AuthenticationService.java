package com.example.springboottermendassignment.auth;

import com.example.springboottermendassignment.dto.LoginRequest;
import com.example.springboottermendassignment.dto.LoginResponse;
import com.example.springboottermendassignment.dto.RegisterRequest;
import com.example.springboottermendassignment.dto.RegisterResponse;
import com.example.springboottermendassignment.entity.User;
import com.example.springboottermendassignment.exception.DuplicateMailException;
import com.example.springboottermendassignment.exception.InvalidInputException;
import com.example.springboottermendassignment.repository.UserRepository;
import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthenticationService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request == null
            || request.getMail() == null
            || request.getName() == null
            || request.getPlainPassword() == null
            || request.getMail().isBlank()
            || request.getName().isBlank()
            || request.getPlainPassword().isBlank()
        ) {
            throw new InvalidInputException("入力が不正です");
        }

        if (request.getPlainPassword().length() < 8
            || request.getName().length() > 32
            || request.getPlainPassword().length() > 72
        ) {
            throw new InvalidInputException("値の長さが不正です");
        }

        String mail = request.getMail().trim().toLowerCase(Locale.ROOT);

        if (!EmailValidator.getInstance().isValid(mail)
            || mail.length() > 254
        ) {
            throw new InvalidInputException("メールアドレスの値が不正です");
        }

        if (!request.getPlainPassword().matches("[a-zA-Z0-9]{8,72}")) {
            throw new InvalidInputException("パスワードの値が不正です");
        }

        if (userRepository.selectExistsUserByMail(mail)) {
            throw new DuplicateMailException("メールアドレスが重複しています");
        }

        String hashedPassword = passwordEncoder.encode(request.getPlainPassword()); // パスワード平文をハッシュする
        String name = request.getName();
        User user = new User();
        user.setMail(mail);
        user.setName(name);
        user.setPassword(hashedPassword);
        userRepository.insertUser(user);

        RegisterResponse response = new RegisterResponse();
        response.setId(user.getId());
        response.setMail(mail);
        response.setName(name);
        return response;
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null) {
            throw new InvalidInputException("リクエストがありません");
        }

        String plainMail = request.getMail();
        if (plainMail == null || plainMail.isBlank()) {
            throw new InvalidInputException("メールアドレスを入力してください");
        }

        if (request.getPlainPassword() == null || request.getPlainPassword().isBlank()) {
            throw new InvalidInputException("パスワードを入力してください");
        }

        String normalizedMail = plainMail.trim().toLowerCase(Locale.ROOT);
        if (!EmailValidator.getInstance().isValid(normalizedMail)) {
            throw new InvalidInputException("正しい形式でメールアドレスを入力してください");
        }
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(normalizedMail, request.getPlainPassword()));

        String token = jwtService.generateToken(normalizedMail);
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        return response;
    }
}
