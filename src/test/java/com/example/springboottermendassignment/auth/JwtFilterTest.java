package com.example.springboottermendassignment.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.example.springboottermendassignment.support.TestAuth;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JwtFilterTest {

    // ログインが必要な API なら何でもよい。どのユーザーかの確認は、Task 5 以降の持ち主チェックのテストで行う
    private static final String PROTECTED = "/api/memos";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SqlSessionTemplate sqlSessionTemplate;

    @Value("${jwt.secret}")
    private String secret;

    private ResultActions requestWith(String authorization) throws Exception {
        return mockMvc.perform(get(PROTECTED).header("Authorization", authorization));
    }

    @Test
    @DisplayName("トークンがなければ 401")
    void noTokenReturns401() throws Exception {
        mockMvc.perform(get(PROTECTED))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("トークンの形が壊れていても 500 にならず 401")
    void malformedTokenReturns401() throws Exception {
        requestWith("Bearer abc")
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("期限切れのトークンは 500 にならず 401")
    void expiredTokenReturns401() throws Exception {
        TestAuth.registerAndLogin(mockMvc, "alice@example.com");
        String expired = new JwtService(secret, -1000L).generateToken("alice@example.com");

        requestWith("Bearer " + expired)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("正しいトークンなら、ログインが必要な API で 401 にならない")
    void validTokenIsAccepted() throws Exception {
        String token = TestAuth.registerAndLogin(mockMvc, "alice@example.com");

        requestWith("Bearer " + token)
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotEqualTo(401));
    }

    @Test
    @DisplayName("Bearer で始まらない Authorization は、トークンなしと同じ 401")
    void nonBearerHeaderReturns401() throws Exception {
        String token = TestAuth.registerAndLogin(mockMvc, "alice@example.com");

        requestWith("Basic " + token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ログイン後にユーザーが削除されたら、期限内のトークンでも 500 にならず 401")
    void deletedUserTokenReturns401() throws Exception {
        String token = TestAuth.registerAndLogin(mockMvc, "alice@example.com");
        jdbcTemplate.update("DELETE FROM users WHERE mail = ?", "alice@example.com");
        // テストは全体が 1 つのトランザクションなので、MyBatis がログイン時に読んだユーザーを覚えている。
        // MyBatis を通さずに消したので、その記憶を消す（本番ではリクエストごとに別なので不要）
        sqlSessionTemplate.clearCache();

        requestWith("Bearer " + token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("/api/auth はトークンなしで使える（入力が空なら 401 ではなく 400）")
    void authEndpointsDoNotNeedToken() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("壊れたトークンが付いていても、/api/auth は 401 にならない")
    void authEndpointsIgnoreBrokenToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .header("Authorization", "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
