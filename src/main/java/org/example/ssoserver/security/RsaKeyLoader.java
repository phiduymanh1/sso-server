package org.example.ssoserver.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.stereotype.Component;

@Component
public class RsaKeyLoader {

    private static final Logger log = LoggerFactory.getLogger(RsaKeyLoader.class);
    private static final int MIN_KEY_SIZE_BITS = 2048;

    public RSAKey load(RsaKeyProperties properties) {
        Objects.requireNonNull(properties, "RsaKeyProperties must not be null");

        RSAPrivateKey privateKey = loadPrivateKey(properties.privateKeyLocation());
        RSAPublicKey publicKey = loadPublicKey(properties.publicKeyLocation());

        validateKeyPair(publicKey, privateKey);

        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(properties.keyId())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .build();

        log.info(
                "Loaded RSA signing key (kid={}, size={} bits)",
                properties.keyId(),
                publicKey.getModulus().bitLength());

        return rsaKey;
    }

    private RSAPrivateKey loadPrivateKey(Resource resource) {
        try (InputStream inputStream = resource.getInputStream()) {
            return RsaKeyConverters.pkcs8().convert(inputStream);
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load RSA private key from configured resource", ex);
        }
    }

    private RSAPublicKey loadPublicKey(Resource resource) {
        try (InputStream inputStream = resource.getInputStream()) {
            return RsaKeyConverters.x509().convert(inputStream);
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load RSA public key from configured resource", ex);
        }
    }

    private void validateKeyPair(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        int keySizeBits = publicKey.getModulus().bitLength();
        if (keySizeBits < MIN_KEY_SIZE_BITS) {
            throw new IllegalStateException(
                    "RSA key size must be at least " + MIN_KEY_SIZE_BITS + " bits, but was " + keySizeBits);
        }

        if (!publicKey.getModulus().equals(privateKey.getModulus())) {
            throw new IllegalStateException("Configured RSA public key and private key do not match");
        }

        if (privateKey instanceof RSAPrivateCrtKey crtKey
                && !publicKey.getPublicExponent().equals(crtKey.getPublicExponent())) {
            throw new IllegalStateException("Configured RSA public key and private key do not match");
        }
    }
}
