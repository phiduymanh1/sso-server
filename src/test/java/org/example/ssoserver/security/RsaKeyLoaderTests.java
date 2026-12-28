package org.example.ssoserver.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

class RsaKeyLoaderTests {

    private final RsaKeyLoader loader = new RsaKeyLoader();

    @Test
    void shouldLoadValid2048BitRsaKeyPair() {
        TestRsaKeys.GeneratedKeyPair keyPair = TestRsaKeys.generate();
        RsaKeyProperties properties =
                new RsaKeyProperties(keyPair.privateKeyResource(), keyPair.publicKeyResource(), "test-key-1");

        RSAKey rsaKey = loader.load(properties);

        assertThat(rsaKey.getKeyID()).isEqualTo("test-key-1");
        assertThat(rsaKey.getAlgorithm()).isEqualTo(JWSAlgorithm.RS256);
        assertThat(rsaKey.getKeyUse()).isEqualTo(KeyUse.SIGNATURE);
        assertThat(rsaKey.isPrivate()).isTrue();
        assertThat(rsaKey.size()).isEqualTo(2048);
        assertThat(rsaKey.toPublicJWK().isPrivate()).isFalse();
    }

    @Test
    void shouldLoadRsaKeyPairLargerThan2048Bits() {
        TestRsaKeys.GeneratedKeyPair keyPair = TestRsaKeys.generate(3072);
        RsaKeyProperties properties =
                new RsaKeyProperties(keyPair.privateKeyResource(), keyPair.publicKeyResource(), "test-key-3072");

        RSAKey rsaKey = loader.load(properties);

        assertThat(rsaKey.getKeyID()).isEqualTo("test-key-3072");
        assertThat(rsaKey.size()).isEqualTo(3072);
    }

    @Test
    void shouldFailWhenPropertiesIsNull() {
        assertThatThrownBy(() -> loader.load(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("RsaKeyProperties");
    }

    @Test
    void shouldFailWhenPrivateKeyPemIsInvalid() {
        TestRsaKeys.GeneratedKeyPair keyPair = TestRsaKeys.generate();
        Resource invalidPrivateKey = new ByteArrayResource("not-a-valid-pem".getBytes(StandardCharsets.UTF_8));
        RsaKeyProperties properties =
                new RsaKeyProperties(invalidPrivateKey, keyPair.publicKeyResource(), "test-key-1");

        assertThatThrownBy(() -> loader.load(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("private key")
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldFailWhenPublicKeyPemIsInvalid() {
        TestRsaKeys.GeneratedKeyPair keyPair = TestRsaKeys.generate();
        Resource invalidPublicKey = new ByteArrayResource("not-a-valid-pem".getBytes(StandardCharsets.UTF_8));
        RsaKeyProperties properties =
                new RsaKeyProperties(keyPair.privateKeyResource(), invalidPublicKey, "test-key-1");

        assertThatThrownBy(() -> loader.load(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("public key")
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldFailWhenKeySizeIsSmallerThan2048Bits() {
        TestRsaKeys.GeneratedKeyPair weakKeyPair = TestRsaKeys.generate(1024);
        RsaKeyProperties properties =
                new RsaKeyProperties(weakKeyPair.privateKeyResource(), weakKeyPair.publicKeyResource(), "weak-key");

        assertThatThrownBy(() -> loader.load(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2048");
    }

    @Test
    void shouldFailWhenPublicKeyAndPrivateKeyDoNotMatch() {
        TestRsaKeys.GeneratedKeyPair pairA = TestRsaKeys.generate();
        TestRsaKeys.GeneratedKeyPair pairB = TestRsaKeys.generate();
        RsaKeyProperties properties =
                new RsaKeyProperties(pairA.privateKeyResource(), pairB.publicKeyResource(), "mismatched-key");

        assertThatThrownBy(() -> loader.load(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("do not match");
    }
}
