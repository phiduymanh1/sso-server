package org.example.ssoserver;

import org.example.ssoserver.security.TestRsaKeys;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
class SsoServerApplicationTests {

    @DynamicPropertySource
    static void registerJwtKeyProperties(DynamicPropertyRegistry registry) {
        TestRsaKeys.registerProperties(registry);
    }

    @Test
    void contextLoads() {}
}
