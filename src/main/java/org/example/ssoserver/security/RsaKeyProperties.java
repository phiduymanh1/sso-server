package org.example.ssoserver.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/**
 * Immutable configuration properties for the RSA key pair used to sign JWT access tokens.
 * Fails fast on construction if any key resource is missing/unreadable or if {@code keyId} is blank.
 */
@ConfigurationProperties(prefix = "sso.security.jwt")
public record RsaKeyProperties(Resource privateKeyLocation, Resource publicKeyLocation, String keyId) {

    public RsaKeyProperties {
        validateKeyLocation(privateKeyLocation, "sso.security.jwt.private-key-location");
        validateKeyLocation(publicKeyLocation, "sso.security.jwt.public-key-location");
        if (keyId == null || keyId.isBlank()) {
            throw new IllegalArgumentException("Property 'sso.security.jwt.key-id' must not be null or blank");
        }
    }

    private static void validateKeyLocation(Resource location, String propertyName) {
        if (location == null) {
            throw new IllegalArgumentException("Property '" + propertyName + "' must not be null");
        }
        // ClassPathResource("") resolves to the classpath root with exists() == true and filename == "",
        // whereas in-memory resources like ByteArrayResource have filename == null.
        String filename = location.getFilename();
        if (filename != null && filename.isBlank()) {
            throw new IllegalArgumentException("Property '" + propertyName + "' must not be empty or blank");
        }
        if (!location.exists() || !location.isReadable()) {
            throw new IllegalArgumentException(
                    "Property '" + propertyName + "' must point to an existing, readable resource");
        }
    }
}
