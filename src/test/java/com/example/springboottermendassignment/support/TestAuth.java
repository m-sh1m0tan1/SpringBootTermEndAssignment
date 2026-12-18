package com.example.springboottermendassignment.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

// テストでログイン済みのユーザーを用意するための補助
public final class TestAuth {

    public static final String PASSWORD = "password123";

    private TestAuth() {
    }

    // 登録してログインし、トークンを返す（名前とパスワードは固定）
    public static String registerAndLogin(MockMvc mockMvc, String mail) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mail\":\"" + mail + "\",\"name\":\"テスト\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated());

        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mail\":\"" + mail + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
