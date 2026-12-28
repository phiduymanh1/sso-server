package org.example.ssoserver.security;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

final class TestRsaKeys {

    private static final int DEFAULT_KEY_SIZE_BITS = 2048;

    private TestRsaKeys() {}

    static GeneratedKeyPair generate() {
        return generate(DEFAULT_KEY_SIZE_BITS);
    }

    static GeneratedKeyPair generate(int keySizeBits) {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(keySizeBits);
            KeyPair keyPair = generator.generateKeyPair();

            String privateKeyPem = toPem("PRIVATE KEY", keyPair.getPrivate().getEncoded());
            String publicKeyPem = toPem("PUBLIC KEY", keyPair.getPublic().getEncoded());
            return new GeneratedKeyPair(privateKeyPem, publicKeyPem);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA algorithm is not available", ex);
        }
    }

    private static String toPem(String type, byte[] derBytes) {
        String encoded = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(derBytes);
        return "-----BEGIN " + type + "-----\n" + encoded + "\n-----END " + type + "-----\n";
    }

    record GeneratedKeyPair(String privateKeyPem, String publicKeyPem) {

        Resource privateKeyResource() {
            return new ByteArrayResource(privateKeyPem.getBytes(StandardCharsets.UTF_8));
        }

        Resource publicKeyResource() {
            return new ByteArrayResource(publicKeyPem.getBytes(StandardCharsets.UTF_8));
        }
    }
}
