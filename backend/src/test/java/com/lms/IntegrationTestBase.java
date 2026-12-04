package com.lms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boots the full application against in-memory H2 using the real Flyway migrations.
 * The JWT secret and bootstrap admin password are random per run, so no credential is stored in the repo.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegrationTestBase {
    static final String ADMIN_EMAIL = "bootstrap-admin@test.local";
    static final String ADMIN_PASSWORD = "Adm1n-" + UUID.randomUUID();
    private static final String SIGNING_SECRET = "secret-" + UUID.randomUUID() + UUID.randomUUID();

    @DynamicPropertySource
    static void generatedCredentials(DynamicPropertyRegistry registry) {
        registry.add("lms.bootstrap.admin-email", () -> ADMIN_EMAIL);
        registry.add("lms.bootstrap.admin-password", () -> ADMIN_PASSWORD);
        registry.add("app.auth.secret", () -> SIGNING_SECRET);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    String body(Object value) throws Exception { return json.writeValueAsString(value); }

    MvcResult loginResult(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("email", email, "password", password)))).andReturn();
    }

    String login(String email, String password) throws Exception {
        MvcResult result = loginResult(email, password);
        org.junit.jupiter.api.Assertions.assertEquals(200, result.getResponse().getStatus());
        return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    /** Registers a new student and returns {token, id}. */
    Registered registerStudent() throws Exception {
        String email = "student-" + UUID.randomUUID() + "@test.local";
        String password = "Pw-" + UUID.randomUUID();
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Test Student", "email", email, "password", password))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode node = json.readTree(result.getResponse().getContentAsString());
        return new Registered(node.get("token").asText(), node.get("user").get("id").asLong(), email, password);
    }

    String adminToken() throws Exception { return login(ADMIN_EMAIL, ADMIN_PASSWORD); }

    static String bearer(String token) { return "Bearer " + token; }

    record Registered(String token, long id, String email, String password) {}
}
