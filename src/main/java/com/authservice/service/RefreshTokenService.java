package com.authservice.service;

import com.authservice.entities.RefreshToken;
import com.authservice.entities.UserInfo;
import com.authservice.repository.TokenRepository;
import com.authservice.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final TokenRepository tokenRepository;
    private final UserRepository userRepository;

    @Autowired
    public RefreshTokenService(TokenRepository tokenRepository,
                               UserRepository userRepository){
        this.tokenRepository=tokenRepository;
        this.userRepository=userRepository;
    }

    // Create a new refresh token
    public RefreshToken createRefreshToken(String username) {
        UserInfo extractUserInfo = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));;

        RefreshToken refreshToken = RefreshToken.builder()
                .userInfo(extractUserInfo)
                .token(UUID.randomUUID().toString())
                .expiryDate(Instant.now().plusMillis(600000)) // 10 minutes
                .build();

        return tokenRepository.save(refreshToken);
    }

    // Verify if the token is still valid (not expired)
    public RefreshToken verifyExpiration(RefreshToken refreshToken) {
        if (refreshToken.getExpiryDate().isBefore(Instant.now())) {
            tokenRepository.delete(refreshToken);
            throw new RuntimeException("Refresh token has expired. Please sign in again.");
        }
        return refreshToken;
    }

    // Find token by token string
    public Optional<RefreshToken> findByToken(String token) {
        return tokenRepository.findByToken(token);
    }
}
