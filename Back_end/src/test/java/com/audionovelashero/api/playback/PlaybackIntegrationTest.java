package com.audionovelashero.api.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.catalog.domain.Author;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.catalog.repository.AuthorRepository;
import com.audionovelashero.api.catalog.repository.WorkRepository;
import com.audionovelashero.api.chapters.domain.Chapter;
import com.audionovelashero.api.chapters.repository.ChapterRepository;
import com.audionovelashero.api.playback.dto.SavePlaybackProgressRequest;
import com.audionovelashero.api.playback.service.PlaybackService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.storage.s3.auto-create-buckets=false",
        "app.auth.admin-seed.enabled=false",
        "app.rate-limit.auth.enabled=false"
})
class PlaybackIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private WorkRepository workRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<UUID> createdChapterIds = new ArrayList<>();
    private final List<UUID> createdWorkIds = new ArrayList<>();
    private final List<UUID> createdAuthorIds = new ArrayList<>();
    private final List<UUID> createdUserIds = new ArrayList<>();
    private final List<String> createdRedisKeys = new ArrayList<>();

    @AfterEach
    void cleanup() {
        deleteByColumn("playback_progress", "chapter_id", createdChapterIds);
        deleteByColumn("playback_progress", "user_id", createdUserIds);
        deleteByColumn("chapters", "id", createdChapterIds);
        deleteByColumn("works", "id", createdWorkIds);
        deleteByColumn("authors", "id", createdAuthorIds);
        deleteByColumn("users", "id", createdUserIds);

        if (!createdRedisKeys.isEmpty()) {
            redisTemplate.delete(createdRedisKeys);
            createdRedisKeys.clear();
        }

        createdChapterIds.clear();
        createdWorkIds.clear();
        createdAuthorIds.clear();
        createdUserIds.clear();
    }

    @Test
    void getProgressRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/playback/progress"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void saveProgressPersistsInPostgresAndRedisUpsertsAndListsPaginated() throws Exception {
        User user = createUser(UserRole.USER);
        String token = jwtService.issueToken(user).token();
        Author author = createAuthor();
        Work work = createWork(author, false);
        Chapter chapter = createChapter(work, 600);

        String redisKey = PlaybackService.CACHE_KEY_PREFIX + user.getId() + ":" + chapter.getId();
        createdRedisKeys.add(redisKey);

        // First PUT (interval-30s, positionSec=90)
        SavePlaybackProgressRequest firstRequest = new SavePlaybackProgressRequest(
                90,
                600,
                false,
                "interval-30s"
        );

        mockMvc.perform(put("/api/v1/playback/progress/{chapterId}", chapter.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(firstRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workId").value(work.getId().toString()))
                .andExpect(jsonPath("$.chapterId").value(chapter.getId().toString()))
                .andExpect(jsonPath("$.positionSec").value(90))
                .andExpect(jsonPath("$.durationSec").value(600))
                .andExpect(jsonPath("$.completed").value(false));

        Integer countAfterFirst = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM playback_progress WHERE user_id = ? AND chapter_id = ?",
                Integer.class,
                user.getId(),
                chapter.getId()
        );
        assertThat(countAfterFirst).isEqualTo(1);

        assertThat(redisTemplate.hasKey(redisKey)).isTrue();
        Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
        assertThat(ttl).isNotNull().isGreaterThan(0L);

        // Second PUT (complete, positionSec=600, completed=true) -> upserts same row
        SavePlaybackProgressRequest secondRequest = new SavePlaybackProgressRequest(
                600,
                600,
                true,
                "complete"
        );

        mockMvc.perform(put("/api/v1/playback/progress/{chapterId}", chapter.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionSec").value(600))
                .andExpect(jsonPath("$.completed").value(true));

        Integer countAfterSecond = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM playback_progress WHERE user_id = ? AND chapter_id = ?",
                Integer.class,
                user.getId(),
                chapter.getId()
        );
        assertThat(countAfterSecond).isEqualTo(1);

        // GET /api/v1/playback/progress returns 1-indexed PagedResponse
        mockMvc.perform(get("/api/v1/playback/progress")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("page", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].chapterId").value(chapter.getId().toString()))
                .andExpect(jsonPath("$.items[0].positionSec").value(600))
                .andExpect(jsonPath("$.items[0].completed").value(true));
    }

    @Test
    void saveProgressBlockedForNsfwChapterWhenUserNotAgeVerified() throws Exception {
        User user = createUser(UserRole.USER);
        String token = jwtService.issueToken(user).token();
        Author author = createAuthor();
        Work nsfwWork = createWork(author, true);
        Chapter nsfwChapter = createChapter(nsfwWork, 300);

        SavePlaybackProgressRequest request = new SavePlaybackProgressRequest(
                30,
                300,
                false,
                "interval-30s"
        );

        mockMvc.perform(put("/api/v1/playback/progress/{chapterId}", nsfwChapter.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header("X-Age-Verified", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://audionovelas.hero/problems/age-verification-required"));
    }

    private User createUser(UserRole role) {
        String username = "pb_" + role.name().toLowerCase() + "_" + shortTag();
        User user = new User();
        user.setUsername(username);
        user.setDisplayName("Playback " + role.name());
        user.setPasswordHash(passwordEncoder.encode("StrongPassword123!"));
        user.setRole(role);
        user.setActive(true);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Author createAuthor() {
        String tag = shortTag();
        Author author = new Author();
        author.setName("Autor PB " + tag);
        author.setSlug("autor-pb-" + tag);
        author.setBio("Bio");
        author.setLocation("CDMX");
        Author saved = authorRepository.save(author);
        createdAuthorIds.add(saved.getId());
        return saved;
    }

    private Work createWork(Author author, boolean nsfw) {
        String tag = shortTag();
        Work work = new Work();
        work.setTitle("Obra PB " + tag);
        work.setSlug("obra-pb-" + tag);
        work.setAuthor(author);
        work.setFormat(WorkFormat.AUDIOBOOK);
        work.setGenre(WorkGenre.SCIFI);
        work.setShortSynopsis("Sinopsis corta");
        work.setFullSynopsis("Sinopsis completa");
        work.setNsfw(nsfw);
        work.setStatus(WorkStatus.PUBLISHED);
        work.setPublishedAt(Instant.now());
        Work saved = workRepository.save(work);
        createdWorkIds.add(saved.getId());
        return saved;
    }

    private Chapter createChapter(Work work, int durationSec) {
        Chapter chapter = new Chapter();
        chapter.setWork(work);
        chapter.setChapterOrder(1);
        chapter.setTitle("Capitulo 1");
        chapter.setDurationSec(durationSec);
        chapter.setAudioObjectKey("chapters/audio/pb-" + shortTag() + ".mp3");
        chapter.setAudioMimeType("audio/mpeg");
        chapter.setPublished(true);
        Chapter saved = chapterRepository.save(chapter);
        createdChapterIds.add(saved.getId());
        return saved;
    }

    private void deleteByColumn(String table, String column, List<UUID> ids) {
        if (ids.isEmpty()) {
            return;
        }
        String placeholders = String.join(",", ids.stream().map(id -> "?").toList());
        jdbcTemplate.update(
                "DELETE FROM " + table + " WHERE " + column + " IN (" + placeholders + ")",
                ids.toArray()
        );
    }

    private String shortTag() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
