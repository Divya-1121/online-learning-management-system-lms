package com.lms;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuizWorkflowTests extends IntegrationTestBase {
    @Test
    void instructorCreatesQuizAndEnrolledStudentCanSubmitAndReviewAttempt() throws Exception {
        String admin = bearer(adminToken());
        String email = "quiz-instructor-" + UUID.randomUUID() + "@test.local";
        String password = "Pw-" + UUID.randomUUID();
        mvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "Quiz Instructor", "email", email,
                                "password", password, "role", "INSTRUCTOR"))))
                .andExpect(status().isOk());
        String instructor = bearer(login(email, password));
        Registered student = registerStudent();

        MvcResult courseResult = mvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("title", "Quiz Course"))))
                .andExpect(status().isOk()).andReturn();
        long courseId = json.readTree(courseResult.getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("courseId", courseId))))
                .andExpect(status().isOk());

        MvcResult quizResult = mvc.perform(post("/api/courses/" + courseId + "/quizzes")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("title", "Basics"))))
                .andExpect(status().isOk()).andReturn();
        long quizId = json.readTree(quizResult.getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(post("/api/quizzes/" + quizId + "/questions")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("prompt", "Choose the correct option",
                                "options", List.of("Wrong", "Correct"), "correctOption", 1))))
                .andExpect(status().isOk());
        MvcResult managedQuestions = mvc.perform(get("/api/quizzes/" + quizId + "/questions/manage")
                        .header(HttpHeaders.AUTHORIZATION, instructor))
                .andExpect(status().isOk()).andReturn();
        JsonNode managedQuestion = json.readTree(managedQuestions.getResponse().getContentAsString()).get(0);
        assertThat(managedQuestion.get("correctOption").asInt()).isEqualTo(1);
        assertThat(managedQuestion.get("options").size()).isEqualTo(2);
        mvc.perform(post("/api/quizzes/" + quizId + "/questions")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("prompt", "Invalid options",
                                "options", List.of("", "B"), "correctOption", 0))))
                .andExpect(status().isBadRequest());

        MvcResult questionResult = mvc.perform(get("/api/quizzes/" + quizId + "/questions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(student.token())))
                .andExpect(status().isOk()).andReturn();
        JsonNode question = json.readTree(questionResult.getResponse().getContentAsString()).get(0);
        assertThat(question.has("correctOption")).isFalse();

        MvcResult attemptResult = mvc.perform(post("/api/quizzes/" + quizId + "/attempt")
                        .header(HttpHeaders.AUTHORIZATION, bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("answers", List.of(1)))))
                .andExpect(status().isOk()).andReturn();
        JsonNode attempt = json.readTree(attemptResult.getResponse().getContentAsString());
        assertThat(attempt.get("score").asInt()).isEqualTo(1);
        assertThat(attempt.get("totalQuestions").asInt()).isEqualTo(1);

        mvc.perform(get("/api/quizzes/" + quizId + "/attempts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(student.token())))
                .andExpect(status().isOk());
    }

    @Test
    void quizAttemptRejectsMissingAnswersAndUnenrolledStudents() throws Exception {
        QuizFixture fixture = createQuizFixture();
        Registered outsider = registerStudent();

        mvc.perform(get("/api/quizzes/" + fixture.quizId() + "/questions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsider.token())))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/quizzes/" + fixture.quizId() + "/attempt")
                        .header(HttpHeaders.AUTHORIZATION, bearer(fixture.student().token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("answers", List.of()))))
                .andExpect(status().isBadRequest());
    }

    private QuizFixture createQuizFixture() throws Exception {
        String admin = bearer(adminToken());
        String email = "quiz-owner-" + UUID.randomUUID() + "@test.local";
        String password = "Pw-" + UUID.randomUUID();
        mvc.perform(post("/api/users").header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "Owner", "email", email,
                                "password", password, "role", "INSTRUCTOR"))))
                .andExpect(status().isOk());
        String instructor = bearer(login(email, password));
        MvcResult courseResult = mvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("title", "Quiz Course"))))
                .andExpect(status().isOk()).andReturn();
        long courseId = json.readTree(courseResult.getResponse().getContentAsString())
                .get("id").asLong();
        Registered student = registerStudent();
        mvc.perform(post("/api/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("courseId", courseId))))
                .andExpect(status().isOk());
        MvcResult quizResult = mvc.perform(post("/api/courses/" + courseId + "/quizzes")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("title", "Basics"))))
                .andExpect(status().isOk()).andReturn();
        long quizId = json.readTree(quizResult.getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(post("/api/quizzes/" + quizId + "/questions")
                        .header(HttpHeaders.AUTHORIZATION, instructor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("prompt", "Question", "options", List.of("A", "B"),
                                "correctOption", 0))))
                .andExpect(status().isOk());
        return new QuizFixture(quizId, student);
    }

    private record QuizFixture(long quizId, Registered student) {}
}
