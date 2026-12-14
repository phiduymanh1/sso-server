package org.example.ssoserver.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RsaKeyPropertiesTests {

    private static final Resource VALID_PRIVATE_KEY = new ByteArrayResource("private-key".getBytes());
    private static final Resource VALID_PUBLIC_KEY = new ByteArrayResource("public-key".getBytes());

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfiguration.class);

    @Test
    void shouldCreatePropertiesWhenAllValuesAreValid() {
        RsaKeyProperties properties = new RsaKeyProperties(
                VALID_PRIVATE_KEY,
                VALID_PUBLIC_KEY,
                "sso-key-2026"
        );

        assertThat(properties.privateKeyLocation()).isEqualTo(VALID_PRIVATE_KEY);
        assertThat(properties.publicKeyLocation()).isEqualTo(VALID_PUBLIC_KEY);
        assertThat(properties.keyId()).isEqualTo("sso-key-2026");
    }

    @Test
    void shouldFailWhenPrivateKeyLocationIsNull() {
        assertThatThrownBy(() -> new RsaKeyProperties(null, VALID_PUBLIC_KEY, "sso-key-2026"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.private-key-location");
    }

    @Test
    void shouldFailWhenPrivateKeyLocationIsEmptyPath() {
        Resource emptyPathResource = new ClassPathResource("");

        assertThatThrownBy(() -> new RsaKeyProperties(emptyPathResource, VALID_PUBLIC_KEY, "sso-key-2026"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.private-key-location");
    }

    @Test
    void shouldFailWhenPrivateKeyLocationDoesNotExist() {
        Resource missingResource = new ClassPathResource("non-existent-private.pem");

        assertThatThrownBy(() -> new RsaKeyProperties(missingResource, VALID_PUBLIC_KEY, "sso-key-2026"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.private-key-location");
    }

    @Test
    void shouldFailWhenPublicKeyLocationIsNull() {
        assertThatThrownBy(() -> new RsaKeyProperties(VALID_PRIVATE_KEY, null, "sso-key-2026"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.public-key-location");
    }

    @Test
    void shouldFailWhenPublicKeyLocationDoesNotExist() {
        Resource missingResource = new ClassPathResource("non-existent-public.pem");

        assertThatThrownBy(() -> new RsaKeyProperties(VALID_PRIVATE_KEY, missingResource, "sso-key-2026"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.public-key-location");
    }

    @Test
    void shouldFailWhenKeyIdIsNull() {
        assertThatThrownBy(() -> new RsaKeyProperties(VALID_PRIVATE_KEY, VALID_PUBLIC_KEY, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.key-id");
    }

    @Test
    void shouldFailWhenKeyIdIsEmpty() {
        assertThatThrownBy(() -> new RsaKeyProperties(VALID_PRIVATE_KEY, VALID_PUBLIC_KEY, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.key-id");
    }

    @Test
    void shouldFailWhenKeyIdIsBlank() {
        assertThatThrownBy(() -> new RsaKeyProperties(VALID_PRIVATE_KEY, VALID_PUBLIC_KEY, "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sso.security.jwt.key-id");
    }

    @Test
    void shouldBindPropertiesFromSpringEnvironment() {
        contextRunner
                .withPropertyValues(
                        "sso.security.jwt.private-key-location=classpath:application.yaml",
                        "sso.security.jwt.public-key-location=classpath:application.yaml",
                        "sso.security.jwt.key-id=dev-key-1"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    RsaKeyProperties properties = context.getBean(RsaKeyProperties.class);
                    assertThat(properties.keyId()).isEqualTo("dev-key-1");
                    assertThat(properties.privateKeyLocation().exists()).isTrue();
                    assertThat(properties.publicKeyLocation().exists()).isTrue();
                });
    }

    @Test
    void shouldFailContextStartupWhenRequiredPropertiesAreMissing() {
        contextRunner.run(context -> assertThat(context).hasFailed());
    }

    @Test
    void shouldFailContextStartupWhenKeyLocationIsBlank() {
        contextRunner
                .withPropertyValues(
                        "sso.security.jwt.private-key-location=   ",
                        "sso.security.jwt.public-key-location=classpath:application.yaml",
                        "sso.security.jwt.key-id=dev-key-1"
                )
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration
    @EnableConfigurationProperties(RsaKeyProperties.class)
    static class TestConfiguration {
    }
}
