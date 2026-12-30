package org.example.ssoserver.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKMatcher;
import com.nimbusds.jose.jwk.JWKSelector;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.ResolvableType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtConfigTests {

    private static final String TEST_KEY_ID = "test-rsa-key-1";

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(JwtConfig.class, RsaKeyLoader.class);

    @Test
    void shouldSignAndVerifyJwtWithConfiguredRsaKeyAndKid(@TempDir Path tempDir) throws IOException {
        ApplicationContextRunner configuredRunner = withGeneratedKeyFiles(tempDir);

        configuredRunner.run(context -> {
            assertThat(context).hasNotFailed();

            JWKSource<SecurityContext> jwkSource = getJwkSource(context);
            JwtDecoder jwtDecoder = context.getBean(JwtDecoder.class);
            JwtEncoder jwtEncoder = new NimbusJwtEncoder(jwkSource);

            Instant now = Instant.now();
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .issuer("http://localhost:9000")
                    .subject("alice")
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(300))
                    .build();

            String tokenValue = jwtEncoder
                    .encode(JwtEncoderParameters.from(
                            JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                    .getTokenValue();

            Jwt decoded = jwtDecoder.decode(tokenValue);

            assertThat(decoded.getHeaders().get("alg")).isEqualTo("RS256");
            assertThat(decoded.getHeaders().get("kid")).isEqualTo(TEST_KEY_ID);
            assertThat(decoded.getSubject()).isEqualTo("alice");
            assertThat(decoded.getIssuer()).hasToString("http://localhost:9000");
        });
    }

    @Test
    void shouldRejectJwtWhenPayloadIsTampered(@TempDir Path tempDir) throws IOException {
        ApplicationContextRunner configuredRunner = withGeneratedKeyFiles(tempDir);

        configuredRunner.run(context -> {
            JWKSource<SecurityContext> jwkSource = getJwkSource(context);
            JwtDecoder jwtDecoder = context.getBean(JwtDecoder.class);
            JwtEncoder jwtEncoder = new NimbusJwtEncoder(jwkSource);

            Instant now = Instant.now();
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .subject("alice")
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(300))
                    .build();

            String tokenValue = jwtEncoder
                    .encode(JwtEncoderParameters.from(
                            JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                    .getTokenValue();

            String[] parts = tokenValue.split("\\.");
            String tamperedPayload = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString("{\"sub\":\"admin\"}".getBytes(StandardCharsets.UTF_8));
            String tamperedToken = parts[0] + "." + tamperedPayload + "." + parts[2];

            assertThatThrownBy(() -> jwtDecoder.decode(tamperedToken)).isInstanceOf(JwtException.class);
        });
    }

    @Test
    void shouldRejectJwtSignedWithUnknownKey(@TempDir Path tempDir) throws IOException {
        ApplicationContextRunner configuredRunner = withGeneratedKeyFiles(tempDir);

        configuredRunner.run(context -> {
            JwtDecoder jwtDecoder = context.getBean(JwtDecoder.class);

            TestRsaKeys.GeneratedKeyPair otherPair = TestRsaKeys.generate();
            RSAKey unknownKey = new RsaKeyLoader()
                    .load(new RsaKeyProperties(
                            otherPair.privateKeyResource(), otherPair.publicKeyResource(), "unknown-key-id"));
            JwtEncoder unknownEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(unknownKey)));

            Instant now = Instant.now();
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .subject("alice")
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(300))
                    .build();

            String tokenSignedByUnknownKey = unknownEncoder
                    .encode(JwtEncoderParameters.from(
                            JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                    .getTokenValue();

            assertThatThrownBy(() -> jwtDecoder.decode(tokenSignedByUnknownKey)).isInstanceOf(JwtException.class);
        });
    }

    @Test
    void shouldRejectExpiredJwt(@TempDir Path tempDir) throws IOException {
        ApplicationContextRunner configuredRunner = withGeneratedKeyFiles(tempDir);

        configuredRunner.run(context -> {
            JWKSource<SecurityContext> jwkSource = getJwkSource(context);
            JwtDecoder jwtDecoder = context.getBean(JwtDecoder.class);
            JwtEncoder jwtEncoder = new NimbusJwtEncoder(jwkSource);

            Instant now = Instant.now();
            JwtClaimsSet expiredClaims = JwtClaimsSet.builder()
                    .subject("alice")
                    .issuedAt(now.minusSeconds(600))
                    .expiresAt(now.minusSeconds(300))
                    .build();

            String expiredToken = jwtEncoder
                    .encode(JwtEncoderParameters.from(
                            JwsHeader.with(SignatureAlgorithm.RS256).build(), expiredClaims))
                    .getTokenValue();

            assertThatThrownBy(() -> jwtDecoder.decode(expiredToken)).isInstanceOf(JwtValidationException.class);
        });
    }

    @Test
    void shouldExposeOnlyPublicKeyParametersInPublicJwkSet(@TempDir Path tempDir) throws IOException {
        ApplicationContextRunner configuredRunner = withGeneratedKeyFiles(tempDir);

        configuredRunner.run(context -> {
            JWKSource<SecurityContext> jwkSource = getJwkSource(context);
            List<JWK> jwks = jwkSource.get(new JWKSelector(new JWKMatcher.Builder().build()), null);

            Map<String, Object> publicJwkSetJson =
                    new JWKSet(jwks).toPublicJWKSet().toJSONObject();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> keys = (List<Map<String, Object>>) publicJwkSetJson.get("keys");

            assertThat(keys).hasSize(1);
            Map<String, Object> jwkJson = keys.getFirst();
            assertThat(jwkJson)
                    .containsEntry("kty", "RSA")
                    .containsEntry("kid", TEST_KEY_ID)
                    .containsEntry("alg", "RS256")
                    .containsEntry("use", "sig")
                    .containsKeys("n", "e")
                    .doesNotContainKeys("d", "p", "q", "dp", "dq", "qi");
        });
    }

    @Test
    void shouldFailContextStartupWhenJwtKeyPropertiesAreMissing() {
        contextRunner.run(context -> assertThat(context).hasFailed());
    }

    private ApplicationContextRunner withGeneratedKeyFiles(Path tempDir) throws IOException {
        TestRsaKeys.GeneratedKeyPair keyPair = TestRsaKeys.generate();
        Path privateKeyPath = tempDir.resolve("private.pem");
        Path publicKeyPath = tempDir.resolve("public.pem");

        Files.writeString(privateKeyPath, keyPair.privateKeyPem(), StandardCharsets.UTF_8);
        Files.writeString(publicKeyPath, keyPair.publicKeyPem(), StandardCharsets.UTF_8);

        return contextRunner.withPropertyValues(
                "sso.security.jwt.private-key-location=" + privateKeyPath.toUri(),
                "sso.security.jwt.public-key-location=" + publicKeyPath.toUri(),
                "sso.security.jwt.key-id=" + TEST_KEY_ID);
    }

    @SuppressWarnings("unchecked")
    private static JWKSource<SecurityContext> getJwkSource(ConfigurableApplicationContext context) {
        String[] beanNames = context.getBeanNamesForType(
                ResolvableType.forClassWithGenerics(JWKSource.class, SecurityContext.class));
        assertThat(beanNames).hasSize(1);
        return (JWKSource<SecurityContext>) context.getBean(beanNames[0]);
    }
}
