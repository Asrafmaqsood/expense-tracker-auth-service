package com.authservice.controller;

import com.authservice.dto.request.AuthRequest;
import com.authservice.dto.request.RefreshTokenRequest;
import com.authservice.dto.response.JwtResponse;
import com.authservice.entities.RefreshToken;
import com.authservice.service.JwtService;
import com.authservice.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class TokenController {

    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;

    @Autowired
    public TokenController(JwtService jwtService,
                           AuthenticationManager authenticationManager,
                           RefreshTokenService refreshTokenService) {
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/auth/v1/login")
    public ResponseEntity<?> authenticateAndGenerateToken(@Valid @RequestBody AuthRequest authRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            authRequest.getUsername(), authRequest.getPassword()
                    )
            );

            if (authentication.isAuthenticated()) {
                String jwtToken = jwtService.generateToken(authRequest.getUsername());
                RefreshToken refreshToken = refreshTokenService.createRefreshToken(authRequest.getUsername());

                JwtResponse jwtResponse = JwtResponse.builder()
                        .accessToken(jwtToken)
                        .token(refreshToken.getToken())
                        .build();

                return ResponseEntity.ok(jwtResponse);
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Invalid username or password");
            }

        } catch (Exception e) {
            // ✅ You should also log the exception
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Authentication failed: " + e.getMessage());
        }
    }

    @PostMapping("/auth/v1/refresh-token")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenRequest refreshTokenRequest) {
        try {
            JwtResponse jwtResponse = refreshTokenService.findByToken(refreshTokenRequest.getToken())
                    .map(refreshTokenService::verifyExpiration)
                    .map(RefreshToken::getUserInfo)
                    .map(userInfo -> {
                        String newAccessToken = jwtService.generateToken(userInfo.getUsername());
                        return JwtResponse.builder()
                                .accessToken(newAccessToken)
                                .token(refreshTokenRequest.getToken())
                                .build();
                    })
                    .orElseThrow(() -> new RuntimeException("Refresh Token not found in database."));

            return ResponseEntity.ok(jwtResponse);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Failed to refresh token: " + e.getMessage());
        }
    }
}

