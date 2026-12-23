package com.audionovelashero.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.catalog.dto.AuthorResponse;
import com.audionovelashero.api.catalog.dto.CreateAuthorRequest;
import com.audionovelashero.api.catalog.dto.CreateWorkRequest;
import com.audionovelashero.api.catalog.dto.UpdateWorkRequest;
import com.audionovelashero.api.catalog.dto.WorkSummaryResponse;
import com.audionovelashero.api.catalog.service.CatalogCacheService;
import com.audionovelashero.api.chapters.dto.ChapterResponse;
import com.audionovelashero.api.chapters.dto.CreateChapterRequest;
import com.audionovelashero.api.chapters.dto.UpdateChapterRequest;
import java.net.URI;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.storage.s3.auto-create-buckets=false",
        "app.auth.admin-seed.enabled=false",
        "app.rate-limit.auth.enabled=false"
})
class CatalogAndChaptersIntegrationTest {

    private static final String AGE_VERIFIED_PROBLEM_TYPE =
            "https://audionovelas.hero/problems/age-verification-required";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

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

    private final List<UUID> createdChapterIds = new ArrayList<>();
    private final List<UUID> createdWorkIds = new ArrayList<>();
    private final List<UUID> createdAuthorIds = new ArrayList<>();
    private final List<UUID> createdUserIds = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        redisTemplate.delete(List.of(
                CatalogCacheService.KEY_FEATURED_TRUE,
                CatalogCacheService.KEY_FEATURED_FALSE
        ));
        stubPresignedGetUrl("http://localhost:8333/audionovelas-audio/presigned-stream.mp3");
    }

    @AfterEach
    void cleanup() {
        deleteByColumn("moderation_reports", "chapter_id", createdChapterIds);
        deleteByColumn("moderation_reports", "work_id", createdWorkIds);
        deleteByColumn("moderation_reports", "reporter_id", createdUserIds);
        deleteByColumn("playback_progress", "chapter_id", createdChapterIds);
        deleteByColumn("playback_progress", "work_id", createdWorkIds);
        deleteByColumn("playback_progress", "user_id", createdUserIds);
        deleteByColumn("chapters", "id", createdChapterIds);
        deleteByColumn("chapters", "work_id", createdWorkIds);
        deleteByColumn("author_follows", "author_id", createdAuthorIds);
        deleteByColumn("author_follows", "user_id", createdUserIds);
        deleteByColumn("works", "id", createdWorkIds);
        deleteByColumn("authors", "id", createdAuthorIds);
        deleteByColumn("media_assets", "uploaded_by", createdUserIds);
        deleteByColumn("users", "id", createdUserIds);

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
    void adminManagesAuthorsAndUserFollowsIdempotently() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User user = createUser(UserRole.USER);
        String adminToken = jwtService.issueToken(admin).token();
        String userToken = jwtService.issueToken(user).token();

        AuthorResponse author = createAuthor(adminToken, "Autor Prueba " + shortTag());

        mockMvc.perform(get("/api/v1/authors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("page", "1")
                        .param("pageSize", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.items[?(@.id == '" + author.id() + "')]").exists());

        // Follow twice (idempotent)
        mockMvc.perform(post("/api/v1/authors/{authorId}/follow", author.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorId").value(author.id().toString()))
                .andExpect(jsonPath("$.following").value(true))
                .andExpect(jsonPath("$.followersCount").value(1));

        mockMvc.perform(post("/api/v1/authors/{authorId}/follow", author.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.following").value(true))
                .andExpect(jsonPath("$.followersCount").value(1));

        // Appears in followed list
        mockMvc.perform(get("/api/v1/authors/followed")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + author.id() + "')]").exists());

        // Unfollow twice (idempotent)
        mockMvc.perform(delete("/api/v1/authors/{authorId}/follow", author.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.following").value(false))
                .andExpect(jsonPath("$.followersCount").value(0));

        mockMvc.perform(delete("/api/v1/authors/{authorId}/follow", author.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.following").value(false))
                .andExpect(jsonPath("$.followersCount").value(0));
    }

    @Test
    void createWorkRejectsNonAudiobookFormatWith422() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String adminToken = jwtService.issueToken(admin).token();
        AuthorResponse author = createAuthor(adminToken, "Autor Novela " + shortTag());

        CreateWorkRequest request = new CreateWorkRequest(
                "Obra Rechazada " + shortTag(),
                author.id(),
                null,
                null,
                null,
                WorkFormat.NOVEL,
                WorkGenre.FANTASIA,
                "Sinopsis corta.",
                "Sinopsis completa.",
                "Narrador",
                null,
                null,
                null,
                false,
                null,
                WorkStatus.PUBLISHED
        );

        mockMvc.perform(post("/api/v1/works")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().is(HttpStatus.UNPROCESSABLE_CONTENT.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void featuredWorksAreCachedInRedisByNsfwFlagAndEvictedOnUpdate() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String adminToken = jwtService.issueToken(admin).token();
        AuthorResponse author = createAuthor(adminToken, "Autor Destacados " + shortTag());

        WorkSummaryResponse sfwWork = createWork(
                adminToken,
                author.id(),
                "Destacada SFW " + shortTag(),
                WorkGenre.SCIFI,
                false,
                FeaturedSlot.WEEK
        );
        WorkSummaryResponse nsfwWork = createWork(
                adminToken,
                author.id(),
                "Destacada NSFW " + shortTag(),
                WorkGenre.TERROR,
                true,
                FeaturedSlot.DAY
        );

        // Anonymous without header -> caches catalog:featured:false without NSFW
        mockMvc.perform(get("/api/v1/works/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.week.id").value(sfwWork.id().toString()))
                .andExpect(jsonPath("$.day").doesNotExist());

        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isTrue();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isFalse();

        // Anonymous with header -> caches catalog:featured:true with NSFW
        mockMvc.perform(get("/api/v1/works/featured")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.week.id").value(sfwWork.id().toString()))
                .andExpect(jsonPath("$.day.id").value(nsfwWork.id().toString()));

        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isTrue();

        // PUT /api/v1/works/{id} evicts Redis cache keys
        UpdateWorkRequest updateRequest = new UpdateWorkRequest(
                sfwWork.title() + " v2",
                null,
                null,
                null,
                null,
                WorkFormat.AUDIOBOOK,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false
        );

        mockMvc.perform(put("/api/v1/works/{workId}", sfwWork.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(sfwWork.title() + " v2"));

        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_FALSE)).isFalse();
        assertThat(redisTemplate.hasKey(CatalogCacheService.KEY_FEATURED_TRUE)).isFalse();
    }

    @Test
    void searchSupportsOneIndexedPaginationClampingQueryGenreAndSort() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String adminToken = jwtService.issueToken(admin).token();
        AuthorResponse author = createAuthor(adminToken, "Autor Busqueda " + shortTag());
        String tag = "tag" + shortTag();

        WorkSummaryResponse w1 = createWork(adminToken, author.id(), "Terror Uno " + tag, WorkGenre.TERROR, false, null);
        WorkSummaryResponse w2 = createWork(adminToken, author.id(), "Terror Dos " + tag, WorkGenre.TERROR, false, null);
        WorkSummaryResponse w3 = createWork(adminToken, author.id(), "Terror Tres " + tag, WorkGenre.TERROR, false, null);
        createWork(adminToken, author.id(), "Comedia " + tag, WorkGenre.COMEDIA, false, null);

        jdbcTemplate.update("UPDATE works SET views_count = ? WHERE id = ?", 100L, w1.id());
        jdbcTemplate.update("UPDATE works SET views_count = ? WHERE id = ?", 500L, w2.id());
        jdbcTemplate.update("UPDATE works SET views_count = ? WHERE id = ?", 250L, w3.id());

        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("genre", "terror")
                        .param("sort", "popular")
                        .param("page", "1")
                        .param("pageSize", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.pageSize").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(w2.id().toString()))
                .andExpect(jsonPath("$.items[1].id").value(w3.id().toString()));

        // pageSize=200 clamped to 50
        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("page", "1")
                        .param("pageSize", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(50))
                .andExpect(jsonPath("$.total").value(4));
    }

    @Test
    void nsfwSqlFilterAndAgeVerificationPrecedenceWorkCorrectly() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        User user = createUser(UserRole.USER);
        String adminToken = jwtService.issueToken(admin).token();
        String userToken = jwtService.issueToken(user).token();

        String tag = "nsfw" + shortTag();
        AuthorResponse author = createAuthor(adminToken, "Autor NSFW " + tag);
        WorkSummaryResponse nsfwWork = createWork(
                adminToken,
                author.id(),
                "Obra Adulta " + tag,
                WorkGenre.SUSPENSO,
                true,
                null
        );
        ChapterResponse nsfwChapter = createChapter(
                adminToken,
                nsfwWork.id(),
                1,
                "Capitulo Adulto",
                "chapters/audio/nsfw-1.mp3"
        );

        // 1. Anonymous without header -> blocked & excluded
        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("includeNsfw", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        mockMvc.perform(get("/api/v1/works/{workId}", nsfwWork.id()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(AGE_VERIFIED_PROBLEM_TYPE));

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", nsfwChapter.id()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(AGE_VERIFIED_PROBLEM_TYPE));

        // 2. Anonymous WITH X-Age-Verified: true -> allowed & included
        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("includeNsfw", "true")
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].id").value(nsfwWork.id().toString()));

        mockMvc.perform(get("/api/v1/works/{workId}", nsfwWork.id())
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(nsfwWork.id().toString()));

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", nsfwChapter.id())
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.streamUrl").value("http://localhost:8333/audionovelas-audio/presigned-stream.mp3"));

        // 3. Authenticated unverified USER WITH X-Age-Verified: true -> STILL blocked (DB prevails!)
        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("includeNsfw", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        mockMvc.perform(get("/api/v1/works/{workId}", nsfwWork.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(AGE_VERIFIED_PROBLEM_TYPE));

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", nsfwChapter.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .header("X-Age-Verified", "true"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(AGE_VERIFIED_PROBLEM_TYPE));

        // 4. Same USER after POST /api/v1/auth/verify-age -> allowed WITHOUT header
        mockMvc.perform(post("/api/v1/auth/verify-age")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ageVerified").value(true));

        mockMvc.perform(get("/api/v1/works")
                        .param("query", tag)
                        .param("includeNsfw", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].id").value(nsfwWork.id().toString()));

        mockMvc.perform(get("/api/v1/works/{workId}", nsfwWork.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(nsfwWork.id().toString()));

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", nsfwChapter.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.streamUrl").value("http://localhost:8333/audionovelas-audio/presigned-stream.mp3"));
    }

    @Test
    void adminCrudOnChaptersEnforcesFreeFlagUniqueOrderAndPresignedStream() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String adminToken = jwtService.issueToken(admin).token();
        AuthorResponse author = createAuthor(adminToken, "Autor Caps " + shortTag());
        WorkSummaryResponse work = createWork(
                adminToken,
                author.id(),
                "Obra Capitulos " + shortTag(),
                WorkGenre.FANTASIA,
                false,
                null
        );

        ChapterResponse chapter = createChapter(
                adminToken,
                work.id(),
                1,
                "Capitulo Inicial",
                "chapters/audio/test-1.mp3"
        );
        assertThat(chapter.isPremium()).isFalse();

        // Duplicate order returns 409 Conflict
        CreateChapterRequest duplicateRequest = new CreateChapterRequest(
                1,
                "Capitulo Duplicado",
                "Resumen",
                300,
                null,
                "chapters/audio/dup.mp3",
                "audio/mpeg",
                1024L,
                true
        );

        mockMvc.perform(post("/api/v1/works/{workId}/chapters", work.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(duplicateRequest)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        // Update chapter
        UpdateChapterRequest updateRequest = new UpdateChapterRequest(
                2,
                "Capitulo Actualizado",
                "Nuevo resumen",
                450,
                null,
                "chapters/audio/test-updated.mp3",
                "audio/mpeg",
                2048L,
                true
        );

        mockMvc.perform(put("/api/v1/works/{workId}/chapters/{chapterId}", work.id(), chapter.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order").value(2))
                .andExpect(jsonPath("$.title").value("Capitulo Actualizado"))
                .andExpect(jsonPath("$.isPremium").value(false));

        // Stream URL via mocked S3Presigner
        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", chapter.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapterId").value(chapter.id().toString()))
                .andExpect(jsonPath("$.workId").value(work.id().toString()))
                .andExpect(jsonPath("$.streamUrl").value("http://localhost:8333/audionovelas-audio/presigned-stream.mp3"))
                .andExpect(jsonPath("$.durationSec").value(450));

        // Delete chapter
        mockMvc.perform(delete("/api/v1/works/{workId}/chapters/{chapterId}", work.id(), chapter.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/chapters/{chapterId}/stream", chapter.id()))
                .andExpect(status().isNotFound());
    }

    private AuthorResponse createAuthor(String adminToken, String name) throws Exception {
        CreateAuthorRequest request = new CreateAuthorRequest(name, "Bio de prueba", "Madrid");
        MvcResult result = mockMvc.perform(post("/api/v1/authors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        AuthorResponse response = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                AuthorResponse.class
        );
        createdAuthorIds.add(response.id());
        return response;
    }

    private WorkSummaryResponse createWork(
            String adminToken,
            UUID authorId,
            String title,
            WorkGenre genre,
            boolean nsfw,
            FeaturedSlot featuredSlot
    ) throws Exception {
        CreateWorkRequest request = new CreateWorkRequest(
                title,
                authorId,
                null,
                null,
                null,
                WorkFormat.AUDIOBOOK,
                genre,
                "Sinopsis corta para " + title,
                "Sinopsis completa para " + title,
                "Narrador Prueba",
                null,
                null,
                null,
                nsfw,
                featuredSlot,
                WorkStatus.PUBLISHED
        );

        MvcResult result = mockMvc.perform(post("/api/v1/works")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        WorkSummaryResponse response = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                WorkSummaryResponse.class
        );
        createdWorkIds.add(response.id());
        return response;
    }

    private ChapterResponse createChapter(
            String adminToken,
            UUID workId,
            int order,
            String title,
            String audioObjectKey
    ) throws Exception {
        CreateChapterRequest request = new CreateChapterRequest(
                order,
                title,
                "Resumen de prueba",
                300,
                null,
                audioObjectKey,
                "audio/mpeg",
                4096L,
                true
        );

        MvcResult result = mockMvc.perform(post("/api/v1/works/{workId}/chapters", workId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isPremium").value(false))
                .andReturn();

        JsonNode json = jsonMapper.readTree(result.getResponse().getContentAsString());
        assertThat(json.get("isPremium").asBoolean()).isFalse();

        ChapterResponse response = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                ChapterResponse.class
        );
        createdChapterIds.add(response.id());
        return response;
    }

    private void stubPresignedGetUrl(String url) throws Exception {
        PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create(url).toURL());
        when(presigned.expiration()).thenReturn(Instant.now().plusSeconds(1800));
        when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presigned);
    }

    private User createUser(UserRole role) {
        String username = "cat_" + role.name().toLowerCase() + "_" + shortTag();
        User user = new User();
        user.setUsername(username);
        user.setDisplayName("Test " + role.name());
        user.setPasswordHash(passwordEncoder.encode("StrongPassword123!"));
        user.setRole(role);
        user.setActive(true);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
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
