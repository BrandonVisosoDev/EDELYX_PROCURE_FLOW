package com.procureflow.identity.service;

import com.procureflow.enums.Role;
import com.procureflow.identity.dto.TokenResponse;
import com.procureflow.identity.entity.RefreshToken;
import com.procureflow.identity.entity.User;
import com.procureflow.identity.exception.InvalidRefreshTokenException;
import com.procureflow.identity.repository.RefreshTokenRepository;
import com.procureflow.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  @Mock
  AuthenticationManager authenticationManager;
  @Mock
  UserRepository userRepository;
  @Mock
  RefreshTokenRepository refreshTokenRepository;
  @Mock
  JwtService jwtService;
  @Mock
  Authentication authentication;

  @InjectMocks
  AuthService authService;

  private User buildUser() {
    User user = new User();
    user.setEmail("admin@procureflow.com");
    user.setPasswordHash("$2a$10$hash");
    user.setRole(Role.ADMIN);
    user.setActive(true);
    return user;
  }

  private String hashToken(String token) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256")
          .digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new AssertionError(exception);
    }
  }

  @Test
  void login_shouldReturnTokens_andPersistRefreshToken() {
    User user = buildUser();
    when(authenticationManager.authenticate(any())).thenReturn(authentication);
    when(authentication.getName()).thenReturn(user.getEmail());
    when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    when(jwtService.generateToken(user.getEmail(), "ADMIN")).thenReturn("access-jwt");
    when(jwtService.getExpirationSeconds()).thenReturn(300L);
    when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

    TokenResponse response = authService.login(new com.procureflow.identity.dto.LoginRequest(user.getEmail(), "pass"));

    assertEquals("access-jwt", response.accessToken());
    assertNotNull(response.refreshToken());
    assertEquals("Bearer", response.tokenType());
    assertEquals(300L, response.expiresIn());

    org.mockito.ArgumentCaptor<RefreshToken> tokenCaptor = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository).save(tokenCaptor.capture());
    assertEquals(hashToken(response.refreshToken()), tokenCaptor.getValue().getTokenHash());
    assertNotEquals(response.refreshToken(), tokenCaptor.getValue().getTokenHash());
  }

  @Test
  void refresh_shouldRotateToken_whenValid() {
    User user = buildUser();
    String oldRefreshToken = "old-refresh-token";
    RefreshToken stored = new RefreshToken();
    stored.setUser(user);
    stored.setTokenHash(hashToken(oldRefreshToken));
    stored.setExpiresAt(LocalDateTime.now(BUSINESS_ZONE).plusHours(1));
    stored.setRevoked(false);

    when(refreshTokenRepository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));
    when(jwtService.generateToken(user.getEmail(), "ADMIN")).thenReturn("new-access");
    when(jwtService.getExpirationSeconds()).thenReturn(300L);
    when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

    TokenResponse response = authService.refresh(oldRefreshToken);

    assertEquals("new-access", response.accessToken());
    assertNotNull(response.refreshToken());
    assertEquals(300L, response.expiresIn());
    assertTrue(stored.getRevoked());

    org.mockito.ArgumentCaptor<RefreshToken> tokenCaptor = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
    verify(refreshTokenRepository, times(2)).save(tokenCaptor.capture());
    assertSame(stored, tokenCaptor.getAllValues().get(0));
    RefreshToken rotated = tokenCaptor.getAllValues().get(1);
    assertEquals(user, rotated.getUser());
    assertEquals(hashToken(response.refreshToken()), rotated.getTokenHash());
    verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
  }

  @Test
  void refresh_shouldThrow401_whenTokenNotFound() {
    String rawToken = "missing";
    when(refreshTokenRepository.findByTokenHash(hashToken(rawToken))).thenReturn(Optional.empty());
    assertThrows(InvalidRefreshTokenException.class, () -> authService.refresh(rawToken));
  }

  @Test
  void refresh_shouldThrow401_whenExpired() {
    String rawToken = "expired-refresh-token";
    RefreshToken stored = new RefreshToken();
    stored.setTokenHash(hashToken(rawToken));
    stored.setExpiresAt(LocalDateTime.now(BUSINESS_ZONE).minusMinutes(1));
    stored.setRevoked(false);

    when(refreshTokenRepository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));
    assertThrows(InvalidRefreshTokenException.class, () -> authService.refresh(rawToken));
    verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
    verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
  }

  @Test
  void logout_shouldRevokeToken_ifPresent() {
    String rawToken = "raw-refresh-token";
    RefreshToken stored = new RefreshToken();
    stored.setTokenHash(hashToken(rawToken));
    stored.setRevoked(false);
    when(refreshTokenRepository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

    authService.logout(rawToken);

    assertTrue(stored.getRevoked());
    verify(refreshTokenRepository).save(stored);
    verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
  }
}
