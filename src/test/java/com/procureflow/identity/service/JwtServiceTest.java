package com.procureflow.identity.service;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

  private static final String SECRET = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
  private JwtService jwtService;

  @BeforeEach
  void setUp() {
    jwtService = new JwtService(SECRET, 900_000L);
  }

  @Test
  void generateToken_shouldCreateValidTokenWithSubjectAndRole() {
    String token = jwtService.generateToken("admin@procureflow.com", "ADMIN");
    Claims claims = jwtService.parseToken(token);
    assertEquals("admin@procureflow.com", claims.getSubject());
    assertEquals("ADMIN", claims.get("role", String.class));
    assertNotNull(claims.getExpiration());
    assertTrue(jwtService.isValid(token));
  }

  @Test
  void isValid_shouldReturnFalse_whenTokenTampered() {
    String token = jwtService.generateToken("admin@procureflow.com", "ADMIN");
    String tampered = token.substring(0, token.length() - 2) + "xy";
    assertFalse(jwtService.isValid(tampered));
  }

  @Test
  void parseToken_shouldThrow_whenTokenFromDifferentSecret() {
    JwtService other = new JwtService("ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff", 900_000L);
    String foreignToken = other.generateToken("hacker@x.com", "ADMIN");
    assertFalse(jwtService.isValid(foreignToken));
    assertThrows(Exception.class, () -> jwtService.parseToken(foreignToken));
  }

  @Test
  void isValid_shouldReturnFalse_whenTokenExpired() {
    JwtService shortLived = new JwtService(SECRET, -1000L);
    String expired = shortLived.generateToken("admin@procureflow.com", "ADMIN");
    assertFalse(jwtService.isValid(expired));
  }
}
