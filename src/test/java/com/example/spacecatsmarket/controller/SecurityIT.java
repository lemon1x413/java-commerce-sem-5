package com.example.spacecatsmarket.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.spacecatsmarket.TestcontainersConfig;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@Import(TestcontainersConfig.class)
@AutoConfigureMockMvc
@DisplayName("Security IT")
class SecurityIT {

    private static final String URL = "/api/v1/products";
    private static final String MISSING = URL + "/99999999-9999-9999-9999-999999999999";

    /** Accepts any bearer value as a token with roles=[ADMIN], so the real roles-claim converter is exercised. */
    @TestConfiguration
    static class FakeTokenServer {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token).header("alg", "none").claim("roles", List.of("ADMIN")).build();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void withoutCredentialsReturns401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongApiKeyReturns401() throws Exception {
        mockMvc.perform(get(URL).header("X-API-KEY", "nope")).andExpect(status().isUnauthorized());
    }

    @Test
    void validApiKeyIsAccepted() throws Exception {
        mockMvc.perform(get(URL).header("X-API-KEY", "test-key")).andExpect(status().isOk());
    }

    @Test
    void validJwtIsAccepted() throws Exception {
        mockMvc.perform(get(URL).with(jwt())).andExpect(status().isOk());
    }

    @Test
    void methodSecurityRejectsJwtWithoutAdminRole() throws Exception {
        mockMvc.perform(delete(MISSING).with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void methodSecurityLetsAdminJwtThrough() throws Exception {
        mockMvc.perform(delete(MISSING).with(jwt().authorities(() -> "ROLE_ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void rolesClaimInRealBearerTokenGrantsAdmin() throws Exception {
        mockMvc.perform(delete(MISSING).header("Authorization", "Bearer any"))
                .andExpect(status().isNotFound());
    }

    @Test
    void wrongApiKeyBodyIsProblemJson() throws Exception {
        mockMvc.perform(get(URL).header("X-API-KEY", "nope"))
                .andExpect(content().contentType("application/problem+json"));
    }
}
