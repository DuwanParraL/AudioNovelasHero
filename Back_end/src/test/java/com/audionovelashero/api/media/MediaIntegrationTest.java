package com.audionovelashero.api.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.domain.UserRole;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.media.config.S3StorageProperties;
import com.audionovelashero.api.media.domain.MediaAsset;
import com.audionovelashero.api.media.domain.MediaAssetStatus;
import com.audionovelashero.api.media.domain.MediaPurpose;
import com.audionovelashero.api.media.dto.PresignedUploadRequest;
import com.audionovelashero.api.media.dto.PresignedUploadResponse;
import com.audionovelashero.api.media.repository.MediaAssetRepository;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.storage.s3.auto-create-buckets=false",
        "app.auth.admin-seed.enabled=false",
        "app.rate-limit.auth.enabled=false"
})
class MediaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MediaAssetRepository mediaAssetRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private S3StorageProperties storageProperties;

    @MockitoBean
    private S3Client s3Client;

    @MockitoBean
    private S3Presigner s3Presigner;

    private final List<UUID> createdAssetIds = new ArrayList<>();
    private final List<UUID> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        if (!createdAssetIds.isEmpty()) {
            mediaAssetRepository.deleteAllById(createdAssetIds);
            createdAssetIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            userRepository.deleteAllById(createdUserIds);
            createdUserIds.clear();
        }
    }

    @Test
    void presignedUploadRequiresAuthentication() throws Exception {
        PresignedUploadRequest request = new PresignedUploadRequest(
                "chapter1.mp3",
                "audio/mpeg",
                1024L,
                MediaPurpose.CHAPTER_AUDIO
        );

        mockMvc.perform(post("/api/v1/media/presigned-upload")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void presignedUploadForbiddenForRegularUser() throws Exception {
        User user = createUser(UserRole.USER);
        String token = jwtService.issueToken(user).token();

        PresignedUploadRequest request = new PresignedUploadRequest(
                "chapter1.mp3",
                "audio/mpeg",
                1024L,
                MediaPurpose.CHAPTER_AUDIO
        );

        mockMvc.perform(post("/api/v1/media/presigned-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void presignedUploadRejectsInvalidMimeType() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String token = jwtService.issueToken(admin).token();

        PresignedUploadRequest request = new PresignedUploadRequest(
                "document.pdf",
                "application/pdf",
                1024L,
                MediaPurpose.CHAPTER_AUDIO
        );

        mockMvc.perform(post("/api/v1/media/presigned-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().is(HttpStatus.UNPROCESSABLE_CONTENT.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void presignedUploadRejectsOversizedAudio() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String token = jwtService.issueToken(admin).token();

        PresignedUploadRequest request = new PresignedUploadRequest(
                "huge.mp3",
                "audio/mpeg",
                storageProperties.maxAudioSizeBytes() + 1L,
                MediaPurpose.CHAPTER_AUDIO
        );

        mockMvc.perform(post("/api/v1/media/presigned-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().is(HttpStatus.UNPROCESSABLE_CONTENT.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void presignedUploadCreatesPendingAssetForAdmin() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String token = jwtService.issueToken(admin).token();
        String expectedUrl = "http://localhost:8333/audionovelas-audio/test-key";
        stubPresignedUrl(expectedUrl);

        PresignedUploadResponse response = requestPresignedUpload(token);

        assertThat(response.status()).isEqualTo(MediaAssetStatus.PENDING);
        assertThat(response.uploadUrl()).isEqualTo(expectedUrl);
        assertThat(response.contentType()).isEqualTo("audio/mpeg");

        MediaAsset persisted = mediaAssetRepository.findById(response.assetId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(MediaAssetStatus.PENDING);
    }

    @Test
    void confirmUploadReturns422WhenObjectMissingInS3() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String token = jwtService.issueToken(admin).token();
        stubPresignedUrl("http://localhost:8333/audionovelas-audio/test-key");
        PresignedUploadResponse upload = requestPresignedUpload(token);

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("Object not found").build());

        mockMvc.perform(post("/api/v1/media/{assetId}/confirm", upload.assetId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().is(HttpStatus.UNPROCESSABLE_CONTENT.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422));

        MediaAsset persisted = mediaAssetRepository.findById(upload.assetId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(MediaAssetStatus.PENDING);
        assertThat(persisted.getConfirmedAt()).isNull();
    }

    @Test
    void confirmUploadMarksAssetReadyWhenPresentInS3() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        String token = jwtService.issueToken(admin).token();
        stubPresignedUrl("http://localhost:8333/audionovelas-audio/test-key");
        PresignedUploadResponse upload = requestPresignedUpload(token);

        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder().contentLength(2048L).build());

        mockMvc.perform(post("/api/v1/media/{assetId}/confirm", upload.assetId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetId").value(upload.assetId().toString()))
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.sizeBytes").value(2048))
                .andExpect(jsonPath("$.confirmedAt").isNotEmpty());

        MediaAsset persisted = mediaAssetRepository.findById(upload.assetId()).orElseThrow();
        assertThat(persisted.getStatus()).isEqualTo(MediaAssetStatus.READY);
        assertThat(persisted.getSizeBytes()).isEqualTo(2048L);
        assertThat(persisted.getConfirmedAt()).isNotNull();
    }

    private PresignedUploadResponse requestPresignedUpload(String token) throws Exception {
        PresignedUploadRequest request = new PresignedUploadRequest(
                "chapter1.mp3",
                "audio/mpeg",
                1024L,
                MediaPurpose.CHAPTER_AUDIO
        );

        MvcResult result = mockMvc.perform(post("/api/v1/media/presigned-upload")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.uploadUrl").isNotEmpty())
                .andReturn();

        PresignedUploadResponse response = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                PresignedUploadResponse.class
        );
        createdAssetIds.add(response.assetId());
        return response;
    }

    private void stubPresignedUrl(String url) throws Exception {
        PresignedPutObjectRequest presigned = mock(PresignedPutObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create(url).toURL());
        when(presigned.expiration()).thenReturn(Instant.now().plusSeconds(900));
        when(s3Presigner.presignPutObject(any(PutObjectPresignRequest.class))).thenReturn(presigned);
    }

    private User createUser(UserRole role) {
        String shortId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String username = "m_" + role.name().toLowerCase() + "_" + shortId;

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
}
