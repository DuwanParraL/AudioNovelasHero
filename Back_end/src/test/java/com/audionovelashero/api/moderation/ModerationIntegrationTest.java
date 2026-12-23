package com.audionovelashero.api.moderation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.catalog.domain.Author;
import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.catalog.repository.AuthorRepository;
import com.audionovelashero.api.catalog.repository.WorkRepository;
import com.audionovelashero.api.catalog.service.CatalogCacheService;
import com.audionovelashero.api.chapters.domain.Chapter;
import com.audionovelashero.api.chapters.repository.ChapterRepository;
import com.audionovelashero.api.moderation.domain.ReportReason;
import com.audionovelashero.api.moderation.domain.ReportStatus;
import com.audionovelashero.api.moderation.dto.CreateModerationReportRequest;
import com.audionovelashero.api.moderation.dto.ModerateWorkRequest;
import com.audionovelashero.api.moderation.dto.ModerationReportResponse;
import com.audionovelashero.api.moderation.dto.ResolveModerationReportRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.storage.s3.auto-create-buckets=false",
        "app.auth.admin-seed.enabled=false",
        "app.rate-limit.auth.enabled=false"
})
class ModerationIntegrationTest {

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

    @MockitoBean
    private S3Client s3Client;

    @MockitoBean
    private S3Presigner s3Presigner;

    private final List<UUID> createdReportIds = new ArrayList<>();
    private final List<UUID> createdChapterIds = new ArrayList<>();
    private final List<UUID> createdWorkIds = new ArrayList<>();
    private final List<UUID> createdAuthorIds = new ArrayList<>();
    private final List<UUID> createdUserIds = new ArrayList<>();

    @BeforeEach
    void clearCacheBefore() {
        redisTemplate.delete(List.of(
                CatalogCacheService.KEY_FEATURED_TRUE,
                CatalogCacheService.KEY_FEATURED_FALSE
        ));
    }

    @AfterEach
    void cleanup() {
        deleteByColumn("moderation_reports", "id", createdReportIds);
        deleteByColumn("moderation_reports", "work_id", createdWorkIds);
        deleteByColumn("chapters", "id", createdChapterIds);
        deleteByColumn("works", "id", createdWorkIds);
        deleteByColumn("authors", "id", createdAuthorIds);
        deleteByColumn("users", "id", createdUserIds);

        createdReportIds.clear();
        createdChapterIds.clear();
        createdWorkIds.clear();
        createdAuthorIds.clear();
        createdUserIds.clear();

        redisTemplate.delete(List.of(
                CatalogCacheService.KEY_FEATURED_TRUE,
                CatalogCacheService.KEY_FEATURED_FALSE
        ));
    }

    @Test
    void userCanCreateReportButCannotListReportsOrModerateWorks() throws Exception {
        User user = createUser(UserRole.USER);
        String userToken = jwtService.issueToken(user).token();
        Author author = createAuthor();
        Work work = createWork(author, "modrpt" + shortTag(), null);
        Chapter chapter = createChapter(work);

        CreateModerationReportRequest reportRequest = new CreateModerationReportRequest(
                work.getId(),
                chapter.getId(),
                ReportReason.UNMARKED_NSFW,
                "Contiene escenas adultas sin etiquetar."
        );

        MvcResult result = mockMvc.perform(post("/api/v1/moderation/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(reportRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reporterId").value(user.getId().toString()))
                .andExpect(jsonPath("$.workId").value(work.getId().toString()))
                .andExpect(jsonPath("$.chapterId").value(chapter.getId().toString()))
                .andExpect(jsonPath("$.reason").value("UNMARKED_NSFW"))
                .andReturn();

        ModerationReportResponse created = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                ModerationReportResponse.class
        );
        createdReportIds.add(created.id());

        mockMvc.perform(get("/api/v1/moderation/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        ModerateWorkRequest moderateRequest = new ModerateWorkRequest(true, null);
        mockMvc.perform(patch("/api/v1/moderation/works/{workId}", work.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(moderateRequest)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void moderatorListsAndResolvesReport() throws Exception {
        User reporter = createUser(UserRole.USER);
        User moderator = createUser(UserRole.MODERATOR);
        String reporterToken = jwtService.issueToken(reporter).token();
        String moderatorToken = jwtService.issueToken(moderator).token();

        Author author = createAuthor();
        Work work = createWork(author, "modres" + shortTag(), null);

        CreateModerationReportRequest reportRequest = new CreateModerationReportRequest(
                work.getId(),
                null,
                ReportReason.CORRUPT_AUDIO,
                "Audio entrecortado."
        );

        MvcResult result = mockMvc.perform(post("/api/v1/moderation/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(reportRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        ModerationReportResponse created = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                ModerationReportResponse.class
        );
        createdReportIds.add(created.id());

        mockMvc.perform(get("/api/v1/moderation/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moderatorToken)
                        .param("status", "OPEN")
                        .param("page", "1")
                        .param("pageSize", "24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.items[?(@.id == '" + created.id() + "')]").exists());

        ResolveModerationReportRequest resolveRequest =
                new ResolveModerationReportRequest(ReportStatus.RESOLVED);

        mockMvc.perform(patch("/api/v1/moderation/reports/{id}", created.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moderatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(resolveRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id().toString()))
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedById").value(moderator.getId().toString()))
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty());
    }

    @Test
    void moderatorMarksWorkNsfwAndSuspendsEvictingCacheAndHidingWork() throws Exception {
        User moderator = createUser(UserRole.MODERATOR);
        String moderatorToken = jwtService.issueToken(moderator).token();

        String tag = "modsusp" + shortTag();
        Author author = createAuthor();
        Work work = createWork(author, tag, FeaturedSlot.DAY);
        Chapter chapter = createChapter(work);

        // Warm both featured cache keys
        mockMvc.perform(get("/api/v1/works/featured"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/works/featured")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isTrue();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isTrue();

        // Mark work NSFW -> evicts cache
        ModerateWorkRequest markNsfw = new ModerateWorkRequest(true, null);
        mockMvc.perform(patch("/api/v1/moderation/works/{workId}", work.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moderatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(markNsfw)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(work.getId().toString()))
                .andExpect(jsonPath("$.isNsfw").value(true));

        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isFalse();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isFalse();

        // Re-warm cache
        mockMvc.perform(get("/api/v1/works/featured"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/works/featured")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isTrue();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isTrue();

        // Suspend work -> evicts cache and hides work/chapter everywhere
        ModerateWorkRequest suspend = new ModerateWorkRequest(null, WorkStatus.SUSPENDED);
        mockMvc.perform(patch("/api/v1/moderation/works/{workId}", work.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + moderatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(suspend)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.featured").doesNotExist());

        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isFalse();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isFalse();

        // Disappears from /works and /works/featured
        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("includeNsfw", "true")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        mockMvc.perform(get("/api/v1/works/featured")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.day").doesNotExist());

        // Returns 404 on detail & stream
        mockMvc.perform(get("/api/v1/works/{workId}", work.getId())
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", chapter.getId())
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isNotFound());
    }

    private User createUser(UserRole role) {
        String username = "mod_" + role.name().toLowerCase() + "_" + shortTag();
        User user = new User();
        user.setUsername(username);
        user.setDisplayName("Mod " + role.name());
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
        author.setName("Autor Mod " + tag);
        author.setSlug("autor-mod-" + tag);
        author.setBio("Bio");
        author.setLocation("Bogota");
        Author saved = authorRepository.save(author);
        createdAuthorIds.add(saved.getId());
        return saved;
    }

    private Work createWork(Author author, String titleTag, FeaturedSlot featuredSlot) {
        if (featuredSlot != null) {
            jdbcTemplate.update(
                    "UPDATE works SET featured_slot = NULL WHERE featured_slot = ?",
                    featuredSlot.name()
            );
        }
        Work work = new Work();
        work.setTitle("Obra Mod " + titleTag);
        work.setSlug("obra-mod-" + titleTag);
        work.setAuthor(author);
        work.setFormat(WorkFormat.AUDIOBOOK);
        work.setGenre(WorkGenre.SUSPENSO);
        work.setShortSynopsis("Sinopsis corta");
        work.setFullSynopsis("Sinopsis completa");
        work.setNsfw(false);
        work.setFeaturedSlot(featuredSlot);
        work.setStatus(WorkStatus.PUBLISHED);
        work.setPublishedAt(Instant.now());
        Work saved = workRepository.save(work);
        createdWorkIds.add(saved.getId());
        return saved;
    }

    private Chapter createChapter(Work work) {
        Chapter chapter = new Chapter();
        chapter.setWork(work);
        chapter.setChapterOrder(1);
        chapter.setTitle("Capitulo 1");
        chapter.setDurationSec(300);
        chapter.setAudioObjectKey("chapters/audio/mod-" + shortTag() + ".mp3");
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
