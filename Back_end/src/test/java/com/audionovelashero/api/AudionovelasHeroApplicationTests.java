package com.audionovelashero.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.storage.s3.auto-create-buckets=false")
class AudionovelasHeroApplicationTests {

    private static final List<String> EXPECTED_TABLES = List.of(
            "users",
            "authors",
            "author_follows",
            "works",
            "chapters",
            "media_assets",
            "playback_progress",
            "moderation_reports"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAndSchemaIsCreatedByHibernate() {
        List<String> actualTables = jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = 'public' AND table_type = 'BASE TABLE'
                """,
                String.class
        );

        assertThat(actualTables).containsAll(EXPECTED_TABLES);

        String emailNullable = jdbcTemplate.queryForObject(
                """
                SELECT is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'users' AND column_name = 'email'
                """,
                String.class
        );

        assertThat(emailNullable).isEqualTo("YES");
    }

    @Test
    void healthEndpointReportsPostgresAndRedisUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.postgres").value("UP"))
                .andExpect(jsonPath("$.components.redis").value("UP"));
    }
}
