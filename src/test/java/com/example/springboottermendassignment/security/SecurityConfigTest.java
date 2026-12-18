package com.example.springboottermendassignment.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;

// MockMvc は /error への転送をしないので、実際にサーバーを起動して確かめる
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityConfigTest {

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private int status(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private HttpRequest.Builder to(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    @Test
    @DisplayName("ログインしていないと、/api の API は 401 を返す")
    void apiWithoutLoginReturns401() throws Exception {
        assertThat(status(to("/api/memos").GET())).isEqualTo(401);
    }

    @Test
    @DisplayName("/api 以外はログインなしで通る（ファイルがなければ 401 ではなく 404）")
    void pageWithoutLoginIsNotBlocked() throws Exception {
        assertThat(status(to("/no-such-page.html").GET())).isEqualTo(404);
    }

    @Test
    @DisplayName("壊れた JSON を送ると 400 を返す")
    void brokenJsonReturns400() throws Exception {
        assertThat(status(to("/api/auth/register")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{")))).isEqualTo(400);
    }
}
