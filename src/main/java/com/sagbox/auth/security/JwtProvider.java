package com.sagbox.auth.security;

import com.sagbox.auth.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;

/**
 * Creates and verifies JWT access tokens.
 *
 * JWT structure: HEADER.PAYLOAD.SIGNATURE
 *   - Header:  {"alg": "RS256", "typ": "JWT"}
 *   - Payload: {"sub": "user-id", "role": "USER", "iat": 1234567890, "exp": 1234568790}
 *   - Signature: RS256(header + payload, privateKey)
 *
 * RS256 = RSA + SHA-256 (asymmetric)
 *   - Private key: kept secret, used to SIGN tokens (only auth-service has this)
 *   - Public key: shared freely, used to VERIFY tokens (any service can have this)
 *   - This means other services can verify tokens WITHOUT calling auth-service for REST tokens.
 *     (We still use gRPC for richer validation that includes user info lookup.)
 */
@Component
@Slf4j
public class JwtProvider {

    @Value("${jwt.access-token.expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.private-key}")
    private Resource privateKeyResource;

    @Value("${jwt.public-key}")
    private Resource publicKeyResource;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    /**
     * @PostConstruct runs once after Spring creates this bean.
     * Loads RSA keys from PEM files into Java key objects.
     */
    @PostConstruct
    public void init() throws Exception {
        this.privateKey = loadPrivateKey();
        this.publicKey = loadPublicKey();
        log.info("JWT RSA keys loaded successfully");
    }

    /**
     * Create a signed JWT access token for the given user.
     */
    public String generateAccessToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        return Jwts.builder()
                .subject(user.getId())           // "sub" claim = user ID
                .claim("role", user.getRole().name())  // custom claim
                .claim("email", user.getEmail())       // custom claim
                .issuedAt(now)                   // "iat" claim
                .expiration(expiry)              // "exp" claim
                .signWith(privateKey, Jwts.SIG.RS256)  // Sign with private key
                .compact();                      // Serialize to string
    }

    /**
     * Verify and parse a JWT token. Returns the claims if valid.
     * Throws an exception if the token is expired, malformed, or has invalid signature.
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)           // Verify with public key
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extract user ID from a token without full validation.
     */
    public String getUserIdFromToken(String token) {
        return parseToken(token).getSubject();
    }

    /**
     * Check if a token is valid (not expired, valid signature).
     */
    public boolean isTokenValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.debug("JWT expired: {}", e.getMessage());
        } catch (SignatureException e) {
            log.warn("Invalid JWT signature: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("Malformed JWT: {}", e.getMessage());
        } catch (Exception e) {
            log.warn("JWT validation failed: {}", e.getMessage());
        }
        return false;
    }

    public long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    // --- Key loading helpers ---

    private PrivateKey loadPrivateKey() throws Exception {
        String pem = new String(privateKeyResource.getInputStream().readAllBytes())
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] keyBytes = Base64.getDecoder().decode(pem);
        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }

    private PublicKey loadPublicKey() throws Exception {
        String pem = new String(publicKeyResource.getInputStream().readAllBytes())
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] keyBytes = Base64.getDecoder().decode(pem);
        return KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(keyBytes));
    }
}
