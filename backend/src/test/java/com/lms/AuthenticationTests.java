package com.lms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationTests extends IntegrationTestBase {
    @Autowired UserRepository users;

    @Test
    void anonymousRequestsToProtectedEndpointsAreRejected() throws Exception {
        mvc.perform(get("/api/courses")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownUserAreRejected() throws Exception {
        assertThat(loginResult(ADMIN_EMAIL, "not-the-password").getResponse().getStatus()).isEqualTo(401);
        assertThat(loginResult("nobody-" + UUID.randomUUID() + "@test.local", "whatever-123").getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void loginIssuesBearerTokenAndCreatesNoServerSession() throws Exception {
        MvcResult result = loginResult(ADMIN_EMAIL, ADMIN_PASSWORD);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(result.getResponse().getCookie("JSESSIONID")).isNull();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void validTokenIsAccepted() throws Exception {
        mvc.perform(get("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))).andExpect(status().isOk());
    }

    @Test
    void tamperedAndMalformedTokensAreRejected() throws Exception {
        String token = adminToken();
        mvc.perform(get("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer(token + "x"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer("not.a.jwt"))).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        String stored = users.findByEmail(ADMIN_EMAIL).orElseThrow().getPassword();
        assertThat(stored).startsWith("$2").isNotEqualTo(ADMIN_PASSWORD);
    }

    @Test
    void registrationReturnsCreatedThenConflictForDuplicateEmail() throws Exception {
        Registered student = registerStudent();
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Again", "email", student.email(), "password", "Another-Pw-123"))))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationEnforcesMinimumPasswordLength() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Short", "email", "short-" + UUID.randomUUID() + "@test.local", "password", "short"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deactivatedAccountsLoseAccessImmediately() throws Exception {
        Registered student = registerStudent();
        mvc.perform(get("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))).andExpect(status().isOk());

        mvc.perform(put("/api/users/" + student.id()).header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))
                .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("active", false)))).andExpect(status().isOk());

        mvc.perform(get("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))).andExpect(status().isUnauthorized());
        assertThat(loginResult(student.email(), student.password()).getResponse().getStatus()).isEqualTo(401);
    }
}
