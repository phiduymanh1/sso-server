package org.example.ssoserver.security;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.test.context.DynamicPropertyRegistry;

public final class TestRsaKeys {

    private static final int DEFAULT_KEY_SIZE_BITS = 2048;
    private static final String DEFAULT_TEST_KEY_ID = "test-rsa-key-1";

    private TestRsaKeys() {}

    public static GeneratedKeyPair generate() {
        return generate(DEFAULT_KEY_SIZE_BITS);
    }

    public static GeneratedKeyPair generate(int keySizeBits) {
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

    public static void registerProperties(DynamicPropertyRegistry registry) {
        TempKeyFiles files = TempKeyFilesHolder.INSTANCE;
        registry.add(
                "sso.security.jwt.private-key-location",
                () -> files.privateKeyPath().toUri().toString());
        registry.add(
                "sso.security.jwt.public-key-location",
                () -> files.publicKeyPath().toUri().toString());
        registry.add("sso.security.jwt.key-id", () -> DEFAULT_TEST_KEY_ID);
    }

    private static String toPem(String type, byte[] derBytes) {
        String encoded = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(derBytes);
        return "-----BEGIN " + type + "-----\n" + encoded + "\n-----END " + type + "-----\n";
    }

    public record GeneratedKeyPair(String privateKeyPem, String publicKeyPem) {

        public Resource privateKeyResource() {
            return new ByteArrayResource(privateKeyPem.getBytes(StandardCharsets.UTF_8));
        }

        public Resource publicKeyResource() {
            return new ByteArrayResource(publicKeyPem.getBytes(StandardCharsets.UTF_8));
        }
    }

    private record TempKeyFiles(Path privateKeyPath, Path publicKeyPath) {}

    private static final class TempKeyFilesHolder {

        private static final TempKeyFiles INSTANCE = createTempKeyFiles();

        private static TempKeyFiles createTempKeyFiles() {
            try {
                Path tempDir = Files.createTempDirectory("sso-test-keys-");
                tempDir.toFile().deleteOnExit();

                GeneratedKeyPair keyPair = generate();
                Path privateKeyPath = tempDir.resolve("test-private.pem");
                Path publicKeyPath = tempDir.resolve("test-public.pem");

                Files.writeString(privateKeyPath, keyPair.privateKeyPem(), StandardCharsets.UTF_8);
                Files.writeString(publicKeyPath, keyPair.publicKeyPem(), StandardCharsets.UTF_8);
                privateKeyPath.toFile().deleteOnExit();
                publicKeyPath.toFile().deleteOnExit();

                return new TempKeyFiles(privateKeyPath, publicKeyPath);
            } catch (IOException ex) {
                throw new UncheckedIOException("Failed to create temporary RSA key files for tests", ex);
            }
        }
    }
}
