package com.banking.userservice.config;

import io.jsonwebtoken.io.Decoders;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "jwt")
public class JwtConfig {

    private String secret;
    private long expirationMs;
    private long refreshExpirationDays;

    @PostConstruct
    public void validate() {
        byte[] decoded = Decoders.BASE64.decode(secret);
        if (decoded.length < 32) {
            throw new IllegalStateException(
                "JWT_SECRET must be Base64-encoded and at least 256 bits (32 bytes). " +
                "Decoded length was: " + decoded.length + " bytes.");
        }
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public void setExpirationMs(long expirationMs) {
        this.expirationMs = expirationMs;
    }

    public long getRefreshExpirationDays() {
        return refreshExpirationDays;
    }

    public void setRefreshExpirationDays(long refreshExpirationDays) {
        this.refreshExpirationDays = refreshExpirationDays;
    }
}
