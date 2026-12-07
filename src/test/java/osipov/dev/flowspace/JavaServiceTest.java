
package osipov.dev.flowspace;

import org.junit.jupiter.api.Test;

import osipov.dev.flowspace.auth.JwtService;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService createJwtService() {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);

        String encodedSecret = Base64.getEncoder()
                .encodeToString(secret);

        return new JwtService(encodedSecret, 3600000);
    }

    @Test
    void shouldGenerateAndExtractUserId() {
        JwtService jwtService = createJwtService();
        UUID userId = UUID.randomUUID();

        String token = jwtService.generateToken(userId);

        UUID extractedUserId = jwtService.extractUserId(token);

        assertEquals(userId, extractedUserId);
    }

    @Test
    void shouldValidateCorrectToken() {
        JwtService jwtService = createJwtService();

        String token = jwtService.generateToken(UUID.randomUUID());

        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void shouldRejectTokenWithInvalidSignature() {
        JwtService jwtService = createJwtService();

        String token = jwtService.generateToken(UUID.randomUUID());

        String[] parts = token.split("\\.");
        parts[1] = (parts[1].charAt(0) == 'A' ? "B" : "A")
                + parts[1].substring(1);

        String modifiedToken = String.join(".", parts);

        assertFalse(jwtService.isTokenValid(modifiedToken));
    }

    @Test
    void shouldRejectMalformedToken() {
        JwtService jwtService = createJwtService();

        assertFalse(jwtService.isTokenValid("not-a-jwt"));
    }
}
