package org.example.ssoserver.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

@ConfigurationProperties(prefix = "sso.security.jwt")
public record RsaKeyProperties(
        Resource privateKeyLocation,
        Resource publicKeyLocation,
        String keyId
) {

    public RsaKeyProperties {
        validateKeyLocation(privateKeyLocation, "sso.security.jwt.private-key-location");
        validateKeyLocation(publicKeyLocation, "sso.security.jwt.public-key-location");
        if (keyId == null || keyId.isBlank()) {
            throw new IllegalArgumentException(
                    "Property 'sso.security.jwt.key-id' must not be null or blank"
            );
        }
    }

    private static void validateKeyLocation(Resource location, String propertyName) {
        if (location == null) {
            throw new IllegalArgumentException(
                    "Property '" + propertyName + "' must not be null"
            );
        }
        String filename = location.getFilename();
        if (filename != null && filename.isBlank()) {
            throw new IllegalArgumentException(
                    "Property '" + propertyName + "' must not be empty or blank"
            );
        }
        if (!location.exists() || !location.isReadable()) {
            throw new IllegalArgumentException(
                    "Property '" + propertyName + "' must point to an existing, readable resource"
            );
        }
    }
}
