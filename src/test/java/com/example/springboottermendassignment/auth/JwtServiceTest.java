package com.example.springboottermendassignment.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

// Spring を起動せず、JwtService だけを new して確かめる
class JwtServiceTest {

    private static final long ONE_HOUR = 3_600_000L;
    private static final String SECRET = base64("test-only-jwt-secret-key-32bytes");
    private static final String OTHER_SECRET = base64("other-key-for-jwt-test-32-bytes!");

    private final JwtService jwtService = new JwtService(SECRET, ONE_HOUR);

    private static String base64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes());
    }

    @Test
    @DisplayName("トークンから、作ったときのメールアドレスを取り出せる")
    void getMailFromTokenReturnsSubject() {
        String token = jwtService.generateToken("alice@example.com");

        assertThat(jwtService.getMailFromToken(token)).isEqualTo("alice@example.com");
    }

    @Test
    @DisplayName("期限は、渡した有効期間（1 時間）だけ先になる")
    void expirationDateIsAboutOneHourLater() {
        String token = jwtService.generateToken("alice@example.com");

        assertThat(jwtService.getExpirationDateFromToken(token).toInstant())
                .isCloseTo(Instant.now().plusMillis(ONE_HOUR), within(5, ChronoUnit.SECONDS));
    }

    @Test
    @DisplayName("メールアドレスが一致し、期限内なら true")
    void isValidTokenWithSameMailIsTrue() {
        String token = jwtService.generateToken("alice@example.com");

        assertThat(jwtService.isValidToken(token, "alice@example.com")).isTrue();
    }

    @Test
    @DisplayName("別の人のメールアドレスなら false")
    void isValidTokenWithOtherMailIsFalse() {
        String token = jwtService.generateToken("alice@example.com");

        assertThat(jwtService.isValidToken(token, "bob@example.com")).isFalse();
    }

    @Test
    @DisplayName("署名を書き換えたトークンは JwtException になる")
    void tamperedTokenThrowsJwtException() {
        String token = jwtService.generateToken("alice@example.com");
        int signatureStart = token.lastIndexOf('.') + 1;
        char replaced = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, signatureStart) + replaced + token.substring(signatureStart + 1);

        assertThatThrownBy(() -> jwtService.getMailFromToken(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("期限切れのトークンは ExpiredJwtException になる")
    void expiredTokenThrowsExpiredJwtException() {
        String expired = new JwtService(SECRET, -1000L).generateToken("alice@example.com");

        assertThatThrownBy(() -> jwtService.getMailFromToken(expired)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("別の鍵で署名したトークンは JwtException になる")
    void tokenSignedWithOtherKeyThrowsJwtException() {
        String token = new JwtService(OTHER_SECRET, ONE_HOUR).generateToken("alice@example.com");

        assertThatThrownBy(() -> jwtService.getMailFromToken(token)).isInstanceOf(JwtException.class);
    }
}
