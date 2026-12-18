package com.example.springboottermendassignment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginTest {

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void registerAlice() throws Exception {
        send("/api/auth/register",
                "{\"mail\":\"alice@example.com\",\"name\":\"アリス\",\"password\":\"password123\"}")
                .andExpect(status().isCreated());
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String mail, String password) throws Exception {
        return send("/api/auth/login", "{\"mail\":\"" + mail + "\",\"password\":\"" + password + "\"}");
    }

    @Test
    @DisplayName("正しいメールアドレスとパスワードなら 200 と、トークンを返す")
    void loginReturnsToken() throws Exception {
        login("alice@example.com", "password123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("前後の空白や大文字があっても、そろえてログインできる")
    void mailIsNormalizedOnLogin() throws Exception {
        login("  Alice@Example.COM ", "password123")
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("メールアドレスが空なら 400 と、理由の文言を返す")
    void emptyMailReturns400() throws Exception {
        login("", "password123")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("パスワードが空なら 400 と、理由の文言を返す")
    void emptyPasswordReturns400() throws Exception {
        login("alice@example.com", "")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("項目そのものがなくても 500 にならず 400 を返す")
    void missingFieldsReturns400() throws Exception {
        send("/api/auth/login", "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("パスワード違いと、登録のないメールアドレスは、どちらも 401 で同じ文言を返す")
    void wrongPasswordAndUnknownUserReturnSame401() throws Exception {
        String wrongPassword = login("alice@example.com", "wrongpass123")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String unknownUser = login("nobody@example.com", "password123")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(wrongPassword).isEqualTo("メールアドレスまたはパスワードが違います");
        assertThat(unknownUser).isEqualTo(wrongPassword);
    }

    @Test
    @DisplayName("登録では使えない長さ（73 文字以上）のパスワードでも、500 にならず 401 を返す")
    void tooLongPasswordReturns401() throws Exception {
        login("alice@example.com", "a".repeat(100))
                .andExpect(status().isUnauthorized());
    }
}
