package com.lms;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorizationTests extends IntegrationTestBase {

    @Test
    void onlyAdministratorsCanListUsers() throws Exception {
        Registered student = registerStudent();
        mvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, bearer(adminToken()))).andExpect(status().isOk());
    }

    @Test
    void studentsCannotCreateCoursesOrReadAnalytics() throws Exception {
        Registered student = registerStudent();
        mvc.perform(post("/api/courses").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))
                .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("title", "Nope", "instructorId", student.id()))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/analytics/overview").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/courses").header(HttpHeaders.AUTHORIZATION, bearer(student.token()))).andExpect(status().isForbidden());
    }

    @Test
    void studentsCanOnlyReadTheirOwnLearningData() throws Exception {
        Registered alice = registerStudent();
        Registered bob = registerStudent();
        String aliceAuth = bearer(alice.token());

        mvc.perform(get("/api/students/" + alice.id() + "/enrollments").header(HttpHeaders.AUTHORIZATION, aliceAuth)).andExpect(status().isOk());
        mvc.perform(get("/api/students/" + bob.id() + "/enrollments").header(HttpHeaders.AUTHORIZATION, aliceAuth)).andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/students/" + alice.id() + "/progress").header(HttpHeaders.AUTHORIZATION, aliceAuth)).andExpect(status().isOk());
        mvc.perform(get("/api/reports/students/" + bob.id() + "/progress").header(HttpHeaders.AUTHORIZATION, aliceAuth)).andExpect(status().isForbidden());
    }

    @Test
    void enrollmentUsesTheAuthenticatedStudentNotTheRequestBody() throws Exception {
        String admin = bearer(adminToken());
        Registered alice = registerStudent();
        Registered bob = registerStudent();

        MvcResult course = mvc.perform(post("/api/courses").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("title", "Security 101", "instructorId", 1, "instructorName", "Admin"))))
                .andExpect(status().isOk()).andReturn();
        long courseId = json.readTree(course.getResponse().getContentAsString()).get("id").asLong();

        // Alice tries to enrol Bob by putting his id in the body.
        MvcResult enrolled = mvc.perform(post("/api/enrollments").header(HttpHeaders.AUTHORIZATION, bearer(alice.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("studentId", bob.id(), "courseId", courseId))))
                .andExpect(status().isOk()).andReturn();
        JsonNode enrollment = json.readTree(enrolled.getResponse().getContentAsString());
        assertThat(enrollment.get("studentId").asLong()).isEqualTo(alice.id());
    }

    @Test
    void instructorAnalyticsAreAlwaysScopedToTheCaller() throws Exception {
        String admin = bearer(adminToken());
        String email = "instructor-" + java.util.UUID.randomUUID() + "@test.local";
        String password = "Pw-" + java.util.UUID.randomUUID();
        mvc.perform(post("/api/users").header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Inst", "email", email, "password", password, "role", "INSTRUCTOR"))))
                .andExpect(status().isOk());

        String instructor = bearer(login(email, password));
        MvcResult result = mvc.perform(get("/api/analytics/overview?instructorId=1").header(HttpHeaders.AUTHORIZATION, instructor))
                .andExpect(status().isOk()).andReturn();
        // A brand-new instructor owns no courses, regardless of the instructorId they asked for.
        assertThat(json.readTree(result.getResponse().getContentAsString()).get("courses").asLong()).isZero();
    }
}
