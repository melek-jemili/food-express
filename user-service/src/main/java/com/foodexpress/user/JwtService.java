package com.foodexpress.user;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** Emet des JWT signes HS256 avec le secret partage par tous les services. */
@Service
public class JwtService {
  public record Token(String accessToken, long expiresIn) {}

  private final NimbusJwtEncoder encoder;
  private final String issuer;
  private final String audience;
  private final long ttlMinutes;

  public JwtService(@Value("${app.jwt.secret}") String secret,
                    @Value("${app.jwt.issuer}") String issuer,
                    @Value("${app.jwt.audience}") String audience,
                    @Value("${app.jwt.ttl-minutes}") long ttlMinutes) {
    if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
      throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 caracteres");
    SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    this.issuer = issuer;
    this.audience = audience;
    this.ttlMinutes = ttlMinutes;
  }

  public Token issue(UserProfile u) {
    Instant now = Instant.now();
    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(issuer).subject(u.subject).audience(List.of(audience))
        .issuedAt(now).expiresAt(now.plus(ttlMinutes, ChronoUnit.MINUTES))
        .claim("roles", List.of(u.role.name())).claim("email", u.email)
        .build();
    String jwt = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    return new Token(jwt, ttlMinutes * 60);
  }
}
