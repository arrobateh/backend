package br.com.loghub.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;

@Service
public class JwtService {

    // Chave injetada via variáveis de ambiente
    private static final Logger logger = LoggerFactory.getLogger(JwtService.class);

    @Value("${api.security.token.secret}")
    private String secret;

    // Tempo de expiração: 2h
    @Value("${api.security.token.expiration}")
    private String expiration;

    private Key getSignInKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    public String generateToken(String email, String role) {

        return Jwts.builder()
                .setSubject(email)
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + Long.parseLong(expiration)))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    public boolean isValid(String token) {

        try {

            extractClaims(token);
            return true;

        } catch (SignatureException e) {
            logger.error("Tentativa de falsificação de assinatura JWT identificada.");
        } catch (ExpiredJwtException e) {
            logger.warn("Token JWT expirado.");
        } catch (Exception e) {
            logger.error("Erro na validação do token: {}", e.getMessage());
        }
        return false;
    }

    private Claims extractClaims(String token) {

        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
