package com.example.springboottermendassignment.controller;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.example.springboottermendassignment.support.TestAuth;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MemoTest {

    @Autowired
    private MockMvc mockMvc;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void registerUsers() throws Exception {
        aliceToken = TestAuth.registerAndLogin(mockMvc, "alice@example.com");
        bobToken = TestAuth.registerAndLogin(mockMvc, "bob@example.com");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private ResultActions createMemo(String token, String body) throws Exception {
        return mockMvc.perform(post("/api/memos")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // メモを作り、その ID を返す
    private Integer createMemoAndGetId(String token, String title, String text) throws Exception {
        String body = createMemo(token, "{\"title\":\"" + title + "\",\"text\":\"" + text + "\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions getWithToken(String path, String token) throws Exception {
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    private ResultActions deleteWithToken(String path, String token) throws Exception {
        return mockMvc.perform(delete(path).header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    @Test
    @DisplayName("メモを作ると 201 で ID とタイトルを返し、その ID で取得できる（本文はレスポンスに含めない）")
    void createAndGetMemo() throws Exception {
        createMemo(aliceToken, "{\"title\":\"買い物\",\"text\":\"牛乳と卵\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("買い物"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.memoText").doesNotExist());

        Integer id = createMemoAndGetId(aliceToken, "Wi-Fi", "パスワードは abc123");

        getWithToken("/api/memos/" + id, aliceToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Wi-Fi"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.text").doesNotExist())
                .andExpect(jsonPath("$.memoText").doesNotExist());
    }

    @Test
    @DisplayName("本文は /content から text/plain（UTF-8）で取得できる")
    void memoContentIsReturnedAsText() throws Exception {
        Integer id = createMemoAndGetId(aliceToken, "Wi-Fi", "パスワードは abc123");

        getWithToken("/api/memos/" + id + "/content", aliceToken)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(content().string("パスワードは abc123"));
    }

    @Test
    @DisplayName("タイトルが空白だけなら「無題」として保存する")
    void blankTitleIsSavedAsUntitled() throws Exception {
        createMemo(aliceToken, "{\"title\":\"   \",\"text\":\"本文\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("無題"));
    }

    @Test
    @DisplayName("タイトルの項目が無ければ「無題」として保存する")
    void missingTitleIsSavedAsUntitled() throws Exception {
        createMemo(aliceToken, "{\"text\":\"本文\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("無題"));
    }

    @Test
    @DisplayName("タイトルは 100 文字ちょうどなら作れる")
    void title100CharsIsAccepted() throws Exception {
        createMemo(aliceToken, "{\"title\":\"" + "あ".repeat(100) + "\",\"text\":\"本文\"}")
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("タイトルが 101 文字なら 400 と、理由の文言を返す")
    void title101CharsReturns400() throws Exception {
        createMemo(aliceToken, "{\"title\":\"" + "あ".repeat(101) + "\",\"text\":\"本文\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("本文の項目が無くても、タイトルがあれば空の本文で保存する")
    void missingTextIsSavedAsEmpty() throws Exception {
        String body = createMemo(aliceToken, "{\"title\":\"買い物\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("買い物"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.id");

        getWithToken("/api/memos/" + id + "/content", aliceToken)
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("タイトルも本文も項目が無ければ 400 と、理由の文言を返す")
    void missingTitleAndTextReturns400() throws Exception {
        createMemo(aliceToken, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("タイトルが空白だけで本文の項目が無ければ 400 と、理由の文言を返す")
    void blankTitleAndMissingTextReturns400() throws Exception {
        createMemo(aliceToken, "{\"title\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("タイトルの項目が無く本文が空白だけなら 400 と、理由の文言を返す")
    void missingTitleAndBlankTextReturns400() throws Exception {
        createMemo(aliceToken, "{\"text\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("タイトルも本文も空白だけなら 400 と、理由の文言を返す")
    void blankTitleAndTextReturns400() throws Exception {
        createMemo(aliceToken, "{\"title\":\"   \",\"text\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("本文は 10000 文字ちょうどなら作れる")
    void text10000CharsIsAccepted() throws Exception {
        createMemo(aliceToken, "{\"title\":\"買い物\",\"text\":\"" + "あ".repeat(10000) + "\"}")
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("本文が 10001 文字なら 400 と、理由の文言を返す")
    void text10001CharsReturns400() throws Exception {
        createMemo(aliceToken, "{\"title\":\"買い物\",\"text\":\"" + "あ".repeat(10001) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(emptyString())));
    }

    @Test
    @DisplayName("一覧には自分のメモだけが出て、他人のメモは出ない")
    void listShowsOnlyOwnMemos() throws Exception {
        Integer aliceMemoId = createMemoAndGetId(aliceToken, "アリスのメモ", "A");
        createMemoAndGetId(bobToken, "ボブのメモ", "B");

        getWithToken("/api/memos", aliceToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(aliceMemoId))
                .andExpect(jsonPath("$[*].title", hasItem("アリスのメモ")))
                .andExpect(jsonPath("$[*].title", not(hasItem("ボブのメモ"))));
    }

    @Test
    @DisplayName("他人のメモは、取得・本文・削除のどれも 404 を返す（存在を知られないため）")
    void otherUsersMemoReturns404() throws Exception {
        Integer aliceMemoId = createMemoAndGetId(aliceToken, "アリスのメモ", "秘密");

        getWithToken("/api/memos/" + aliceMemoId, bobToken)
                .andExpect(status().isNotFound());
        getWithToken("/api/memos/" + aliceMemoId + "/content", bobToken)
                .andExpect(status().isNotFound());
        deleteWithToken("/api/memos/" + aliceMemoId, bobToken)
                .andExpect(status().isNotFound());

        // bob の削除が効いていないことも確かめる
        getWithToken("/api/memos/" + aliceMemoId, aliceToken)
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("削除すると 204 を返し、その後の取得は 404 になる")
    void deleteRemovesMemo() throws Exception {
        Integer id = createMemoAndGetId(aliceToken, "消すメモ", "x");

        deleteWithToken("/api/memos/" + id, aliceToken)
                .andExpect(status().isNoContent());

        getWithToken("/api/memos/" + id, aliceToken)
                .andExpect(status().isNotFound());
    }
}
