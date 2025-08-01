package com.authservice.controller;

import com.authservice.dto.UserInfoDto;
import com.authservice.dto.response.JwtResponse;
import com.authservice.entities.RefreshToken;
import com.authservice.service.JwtService;
import com.authservice.service.RefreshTokenService;
import com.authservice.service.UserDetailsServiceImpl;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/auth")  // ✅ Correct way to define base URI
public class AuthController {

    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserDetailsServiceImpl userDetailsService;

    @Autowired
    public AuthController(JwtService jwtService,
                          RefreshTokenService refreshTokenService,
                          UserDetailsServiceImpl userDetailsService) {
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/v1/signup")
    public ResponseEntity<?> signUp(@Valid @RequestBody UserInfoDto userInfoDto) {
        try {
            boolean isSignUpSuccessful = userDetailsService.signupUser(userInfoDto);

            if (!isSignUpSuccessful) {
                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body("User already exists");
            }

            String username = userInfoDto.getUsername();
            RefreshToken refreshToken = refreshTokenService.createRefreshToken(username);
            String jwtToken = jwtService.generateToken(username);

            JwtResponse jwtResponse = JwtResponse.builder()
                    .accessToken(jwtToken)
                    .token(refreshToken.getToken())
                    .build();

            return ResponseEntity.ok(jwtResponse);

        } catch (Exception ex) {
            // ✅ Log the exception (recommended in real apps)
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Internal error occurred in user service");
        }
    }
}

