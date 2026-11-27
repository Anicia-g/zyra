package com.zyra.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

        private final SecretKey secretKey;

        private final long expirationTime = 1000 * 60 * 60; // 1 hour

        public JwtService(@Value("${jwt.secret}") String jwtSecret) {
                this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes());
        }

        public String generateToken(String username) {

                Date now = new Date();
                Date expiry = new Date(now.getTime() + expirationTime);

                return Jwts.builder()
                                .subject(username)
                                .issuedAt(now)
                                .expiration(expiry)
                                .signWith(secretKey)
                                .compact();
        }

        public Claims extractClaims(String token) {

                return Jwts.parser()
                                .verifyWith(secretKey)
                                .build()
                                .parseSignedClaims(token)
                                .getPayload();
        }
}