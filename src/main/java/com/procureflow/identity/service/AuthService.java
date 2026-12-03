package com.procureflow.identity.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.procureflow.identity.dto.LoginRequest;
import com.procureflow.identity.dto.TokenResponse;
import com.procureflow.identity.entity.RefreshToken;
import com.procureflow.identity.entity.User;
import com.procureflow.identity.repository.RefreshTokenRepository;
import com.procureflow.identity.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  private final AuthenticationManager authenticationManager;
  private final UserRepository userRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtService jwtService;

  @Transactional
  public TokenResponse login(LoginRequest request) {
    Authentication authentication = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(request.email(), request.password()));

    String email = authentication.getName();
    User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
    String accessToken = jwtService.generateToken(user.getEmail(), user.getRole().name());
    String refreshToken = createRefreshToken(user);

    return new TokenResponse(accessToken, refreshToken, "Bearer", jwtService.getExpirationSeconds());
  }

  @Transactional
  public TokenResponse refresh(String refreshTokenValue) {
    RefreshToken stored = refreshTokenRepository.findByTokenHash(hashToken(refreshTokenValue))
        .orElseThrow(this::invalidRefreshToken);

    if (Boolean.TRUE.equals(stored.getRevoked())
        || !stored.getExpiresAt().isAfter(LocalDateTime.now(BUSINESS_ZONE))) {
      throw invalidRefreshToken();
    }

    User user = stored.getUser();
    stored.setRevoked(true);
    refreshTokenRepository.save(stored);

    String accessToken = jwtService.generateToken(user.getEmail(), user.getRole().name());
    String newRefreshToken = createRefreshToken(user);
    return new TokenResponse(accessToken, newRefreshToken, "Bearer", jwtService.getExpirationSeconds());
  }

  @Transactional
  public void logout(String refreshTokenValue) {
    refreshTokenRepository.findByTokenHash(hashToken(refreshTokenValue))
        .filter(token -> !Boolean.TRUE.equals(token.getRevoked()))
        .ifPresent(token -> {
          token.setRevoked(true);
          refreshTokenRepository.save(token);
        });
  }

  private String createRefreshToken(User user) {
    String tokenValue = UUID.randomUUID().toString();
    RefreshToken token = new RefreshToken();
    token.setUser(user);
    token.setTokenHash(hashToken(tokenValue));
    token.setExpiresAt(LocalDateTime.now(BUSINESS_ZONE).plusDays(7));
    token.setRevoked(false);
    refreshTokenRepository.save(token);
    return tokenValue;
  }

  private String hashToken(String tokenValue) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256")
          .digest(tokenValue.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is not available", exception);
    }
  }

  private ResponseStatusException invalidRefreshToken() {
    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
  }
}
