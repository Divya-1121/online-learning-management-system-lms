package com.lms;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The context only starts if Hibernate's {@code ddl-auto=validate} accepts the schema produced by the
 * migrations, so every test in this suite already proves entities and migrations agree.
 */
class DatabaseMigrationTests extends IntegrationTestBase {
    @Autowired Flyway flyway;

    @Test
    void allMigrationsAreApplied() {
        assertThat(flyway.info().pending()).isEmpty();
        MigrationInfo latest = flyway.info().current();
        assertThat(latest).isNotNull();
        assertThat(latest.getVersion().getVersion()).isEqualTo("4");
    }

    @Test
    void jdbcHealthEndpointReportsDatabaseAndSchemaVersion() throws Exception {
        mvc.perform(get("/api/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.jdbcCheck").value(true))
                .andExpect(jsonPath("$.schemaVersion").value("4"));
    }

    @Test
    void quizTablesExist(@Autowired JdbcTemplate jdbc) {
        assertThat(jdbc.queryForObject("select count(*) from quiz", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from quiz_question", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from quiz_attempt", Integer.class)).isZero();
    }

    @Test
    void noAccountsExistExceptTheOnesCreatedFromConfiguration(@Autowired UserRepository users) {
        // The application ships without any built-in credentials: the only admin comes from properties.
        assertThat(users.findByRole(Role.ADMIN)).extracting(User::getEmail).containsExactly(ADMIN_EMAIL);
    }
}
