package com.audionovelashero.api.playback.service;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.service.AgeVerificationService;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.chapters.domain.Chapter;
import com.audionovelashero.api.chapters.service.ChapterService;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.common.dto.PaginationUtils;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import com.audionovelashero.api.playback.domain.PlaybackProgress;
import com.audionovelashero.api.playback.dto.PlaybackProgressResponse;
import com.audionovelashero.api.playback.dto.SavePlaybackProgressRequest;
import com.audionovelashero.api.playback.repository.PlaybackProgressRepository;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PlaybackService {

    public static final String CACHE_KEY_PREFIX = "playback:progress:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);
    private static final Logger log = LoggerFactory.getLogger(PlaybackService.class);

    private final PlaybackProgressRepository playbackProgressRepository;
    private final ChapterService chapterService;
    private final UserRepository userRepository;
    private final AgeVerificationService ageVerificationService;
    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;

    public PlaybackService(
            PlaybackProgressRepository playbackProgressRepository,
            ChapterService chapterService,
            UserRepository userRepository,
            AgeVerificationService ageVerificationService,
            StringRedisTemplate redisTemplate,
            JsonMapper jsonMapper
    ) {
        this.playbackProgressRepository = playbackProgressRepository;
        this.chapterService = chapterService;
        this.userRepository = userRepository;
        this.ageVerificationService = ageVerificationService;
        this.redisTemplate = redisTemplate;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public PagedResponse<PlaybackProgressResponse> getProgress(
            AuthenticatedUser principal,
            int page,
            int pageSize
    ) {
        Pageable pageable = PaginationUtils.toPageable(page, pageSize, Sort.unsorted());
        Page<PlaybackProgressResponse> result = playbackProgressRepository
                .findByUserIdOrderByUpdatedAtDesc(principal.userId(), pageable)
                .map(PlaybackProgressResponse::from);
        return PagedResponse.from(result);
    }

    @Transactional
    public PlaybackProgressResponse saveProgress(
            AuthenticatedUser principal,
            UUID chapterId,
            SavePlaybackProgressRequest request
    ) {
        Chapter chapter = chapterService.getChapterWithWorkOrThrow(chapterId);
        Work work = chapter.getWork();

        if (!chapter.isPublished()
                || work.getStatus() != WorkStatus.PUBLISHED
                || work.getFormat() != WorkFormat.AUDIOBOOK) {
            throw new ResourceNotFoundException("Capítulo", chapterId);
        }

        if (work.isNsfw()) {
            ageVerificationService.requireAgeVerified(principal, null);
        }

        int effectiveDuration = request.durationSec() > 0
                ? request.durationSec()
                : chapter.getDurationSec();
        int clampedPos = effectiveDuration > 0
                ? Math.min(request.positionSec(), effectiveDuration)
                : request.positionSec();
        boolean completed = request.completed()
                || "complete".equals(request.reason())
                || (effectiveDuration > 0 && clampedPos >= effectiveDuration);

        PlaybackProgress progress = playbackProgressRepository
                .findByUserIdAndChapterId(principal.userId(), chapterId)
                .orElseGet(() -> {
                    User user = userRepository.findById(principal.userId())
                            .orElseThrow(() -> new ResourceNotFoundException("Usuario", principal.userId()));
                    PlaybackProgress created = new PlaybackProgress();
                    created.setUser(user);
                    created.setWork(work);
                    created.setChapter(chapter);
                    return created;
                });

        progress.setWork(work);
        progress.setPositionSec(clampedPos);
        progress.setDurationSec(effectiveDuration);
        progress.setCompleted(completed);

        PlaybackProgress saved = playbackProgressRepository.saveAndFlush(progress);
        PlaybackProgressResponse response = PlaybackProgressResponse.from(saved);

        cacheProgress(principal.userId(), chapterId, response);
        return response;
    }

    private void cacheProgress(UUID userId, UUID chapterId, PlaybackProgressResponse response) {
        String key = CACHE_KEY_PREFIX + userId + ":" + chapterId;
        try {
            String payload = jsonMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, payload, CACHE_TTL);
        } catch (RuntimeException ex) {
            log.warn("Failed to cache playback progress in Redis for key '{}'; continuing fail-open.", key, ex);
        }
    }
}
