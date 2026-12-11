package com.example.springboottermendassignment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.example.springboottermendassignment.entity.User;
import com.example.springboottermendassignment.mapper.UserMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegisterTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private ResultActions register(String mail, String name, String password) throws Exception {
        String body = "{\"mail\":\"" + mail + "\",\"name\":\"" + name + "\",\"password\":\"" + password + "\"}";
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // ローカル部 64 文字 + "@" + ドメイン（63 文字のラベル 2 つ + 残りのラベル + ".com"）で、ちょうど length 文字にする
    private static String mailOfLength(int length) {
        String local = "a".repeat(64);
        int lastLabel = length - local.length() - 1 - (63 + 1 + 63 + 1) - ".com".length();
        String mail = local + "@" + "d".repeat(63) + "." + "d".repeat(63) + "." + "d".repeat(lastLabel) + ".com";
        if (mail.length() != length || lastLabel < 1 || lastLabel > 63) {
            throw new IllegalStateException("テスト用メールアドレスを " + length + " 文字に組み立てられない");
        }
        return mail;
    }

    @Test
    @DisplayName("正しい入力で登録すると 201 と、ID・メールアドレス・名前を返す")
    void registerReturns201AndUser() throws Exception {
        register("alice@example.com", "アリス", "password123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mail").value("alice@example.com"))
                .andExpect(jsonPath("$.name").value("アリス"))
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    @DisplayName("使用済みのメールアドレスで登録すると 409 を返す")
    void duplicateMailReturns409() throws Exception {
        register("alice@example.com", "アリス", "password123")
                .andExpect(status().isCreated());

        register("alice@example.com", "ボブ", "otherpass456")
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("メールアドレスは前後の空白を除き小文字にそろえて扱い、そろえた値で重複を判定する")
    void mailIsNormalized() throws Exception {
        register("  Alice@Example.COM ", "アリス", "password123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mail").value("alice@example.com"));

        register("alice@example.com", "アリス", "password123")
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("名前が同じでもメールアドレスが違えば登録できる")
    void sameNameIsAllowed() throws Exception {
        register("tanaka1@example.com", "田中", "password123")
                .andExpect(status().isCreated());

        register("tanaka2@example.com", "田中", "password123")
                .andExpect(status().isCreated());
    }

    static Stream<Arguments> invalidInputs() {
        return Stream.of(
                Arguments.of("メールアドレスが空", "", "アリス", "password123"),
                Arguments.of("メールアドレスに @ がない", "aliceexample.com", "アリス", "password123"),
                Arguments.of("メールアドレスに @ が 2 つ", "alice@exa@mple.com", "アリス", "password123"),
                Arguments.of("メールアドレスの @ の前が空", "@example.com", "アリス", "password123"),
                Arguments.of("メールアドレスのドメインに . がない", "alice@example", "アリス", "password123"),
                Arguments.of("メールアドレスに空白を含む", "ali ce@example.com", "アリス", "password123"),
                Arguments.of("メールアドレスが 255 文字", mailOfLength(255), "アリス", "password123"),
                Arguments.of("名前が空", "alice@example.com", "", "password123"),
                Arguments.of("名前が空白だけ", "alice@example.com", "   ", "password123"),
                Arguments.of("名前が 33 文字", "alice@example.com", "あ".repeat(33), "password123"),
                Arguments.of("パスワードが空", "alice@example.com", "アリス", ""),
                Arguments.of("パスワードが 7 文字", "alice@example.com", "アリス", "a".repeat(7)),
                Arguments.of("パスワードが 73 文字", "alice@example.com", "アリス", "a".repeat(73)),
                Arguments.of("パスワードに日本語を含む", "alice@example.com", "アリス", "passwordあ"),
                Arguments.of("パスワードに全角英数字を含む", "alice@example.com", "アリス", "password１"),
                Arguments.of("パスワードに記号を含む", "alice@example.com", "アリス", "password!"),
                Arguments.of("パスワードに空白を含む", "alice@example.com", "アリス", "pass word1"));
    }

    @ParameterizedTest(name = "{0} は 400")
    @MethodSource("invalidInputs")
    @DisplayName("メールアドレス・名前・パスワードが決まりに合わないと 400 と、理由の文言を返す")
    void invalidInputReturns400(String caseName, String mail, String name, String password) throws Exception {
        register(mail, name, password)
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    static Stream<Arguments> validBoundaryInputs() {
        return Stream.of(
                Arguments.of("名前が 1 文字", "name1@example.com", "あ", "password123"),
                Arguments.of("名前が 32 文字", "name32@example.com", "あ".repeat(32), "password123"),
                Arguments.of("パスワードが 8 文字", "pass8@example.com", "アリス", "a".repeat(8)),
                Arguments.of("パスワードが 72 文字", "pass72@example.com", "アリス", "a".repeat(72)),
                Arguments.of("パスワードに大文字・小文字・数字を含む", "passmix@example.com", "アリス", "Password123"),
                Arguments.of("メールアドレスが 254 文字", mailOfLength(254), "アリス", "password123"));
    }

    @ParameterizedTest(name = "{0} は 201")
    @MethodSource("validBoundaryInputs")
    @DisplayName("メールアドレス・名前・パスワードが境界ちょうどなら 201 で登録できる")
    void boundaryValueReturns201(String caseName, String mail, String name, String password) throws Exception {
        register(mail, name, password)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mail").value(mail))
                .andExpect(jsonPath("$.name").value(name));
    }

    @Test
    @DisplayName("パスワードは平文ではなく、照合できるハッシュとして保存される")
    void passwordIsStoredHashed() throws Exception {
        register("alice@example.com", "アリス", "password123")
                .andExpect(status().isCreated());

        User saved = userMapper.selectUserByMail("alice@example.com");

        assertThat(saved).isNotNull();
        assertThat(saved.getPassword()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.getPassword())).isTrue();
    }

    @Test
    @DisplayName("メールアドレスは小文字にそろえて保存される")
    void mailIsStoredNormalized() throws Exception {
        register("Bob@Example.com", "ボブ", "password123")
                .andExpect(status().isCreated());

        assertThat(userMapper.selectUserByMail("bob@example.com")).isNotNull();
    }
}
