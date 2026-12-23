package com.audionovelashero.api.catalog.service;

import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.service.AgeVerificationService;
import com.audionovelashero.api.catalog.domain.Author;
import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import com.audionovelashero.api.catalog.dto.CreateWorkRequest;
import com.audionovelashero.api.catalog.dto.FeaturedWorksResponse;
import com.audionovelashero.api.catalog.dto.UpdateWorkRequest;
import com.audionovelashero.api.catalog.dto.WorkDetailResponse;
import com.audionovelashero.api.catalog.dto.WorkSummaryResponse;
import com.audionovelashero.api.catalog.repository.WorkRepository;
import com.audionovelashero.api.chapters.dto.ChapterResponse;
import com.audionovelashero.api.chapters.service.ChapterService;
import com.audionovelashero.api.common.dto.PagedResponse;
import com.audionovelashero.api.common.dto.PaginationUtils;
import com.audionovelashero.api.common.exception.BusinessRuleException;
import com.audionovelashero.api.common.exception.ResourceNotFoundException;
import com.audionovelashero.api.media.service.MediaService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkService {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final int MAX_SLUG_BASE_LENGTH = 180;

    private final WorkRepository workRepository;
    private final AuthorService authorService;
    private final ChapterService chapterService;
    private final MediaService mediaService;
    private final AgeVerificationService ageVerificationService;
    private final CatalogCacheService catalogCacheService;

    public WorkService(
            WorkRepository workRepository,
            AuthorService authorService,
            ChapterService chapterService,
            MediaService mediaService,
            AgeVerificationService ageVerificationService,
            CatalogCacheService catalogCacheService
    ) {
        this.workRepository = workRepository;
        this.authorService = authorService;
        this.chapterService = chapterService;
        this.mediaService = mediaService;
        this.ageVerificationService = ageVerificationService;
        this.catalogCacheService = catalogCacheService;
    }

    @Transactional(readOnly = true)
    public FeaturedWorksResponse getFeaturedWorks(AuthenticatedUser principal, String ageVerifiedHeader) {
        boolean canSeeNsfw = ageVerificationService.isAgeVerified(principal, ageVerifiedHeader);

        Optional<FeaturedWorksResponse> cached = catalogCacheService.getFeatured(canSeeNsfw);
        if (cached.isPresent()) {
            return cached.get();
        }

        WorkSummaryResponse week = findFeaturedWork(FeaturedSlot.WEEK, canSeeNsfw)
                .map(this::toSummaryResponse)
                .orElse(null);
        WorkSummaryResponse day = findFeaturedWork(FeaturedSlot.DAY, canSeeNsfw)
                .map(this::toSummaryResponse)
                .orElse(null);

        FeaturedWorksResponse response = new FeaturedWorksResponse(week, day);
        catalogCacheService.putFeatured(canSeeNsfw, response);
        return response;
    }

    @Transactional(readOnly = true)
    public PagedResponse<WorkSummaryResponse> searchWorks(
            String query,
            WorkGenre genre,
            String sort,
            int page,
            int pageSize,
            Boolean includeNsfw,
            AuthenticatedUser principal,
            String ageVerifiedHeader
    ) {
        boolean effectiveIncludeNsfw = Boolean.TRUE.equals(includeNsfw)
                && ageVerificationService.isAgeVerified(principal, ageVerifiedHeader);

        List<Specification<Work>> specs = new ArrayList<>();
        specs.add((root, cq, cb) -> cb.equal(root.get("status"), WorkStatus.PUBLISHED));
        specs.add((root, cq, cb) -> cb.equal(root.get("format"), WorkFormat.AUDIOBOOK));

        if (!effectiveIncludeNsfw) {
            specs.add((root, cq, cb) -> cb.isFalse(root.get("nsfw")));
        }

        if (genre != null) {
            specs.add((root, cq, cb) -> cb.equal(root.get("genre"), genre));
        }

        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            specs.add((root, cq, cb) -> {
                Join<Work, Author> authorJoin = root.join("author", JoinType.INNER);
                return cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("shortSynopsis"), "")), pattern),
                        cb.like(cb.lower(authorJoin.get("name")), pattern)
                );
            });
        }

        Specification<Work> specification = Specification.allOf(specs);
        Pageable pageable = PaginationUtils.toPageable(page, pageSize, resolveSort(sort));
        Page<WorkSummaryResponse> workPage = workRepository.findAll(specification, pageable)
                .map(this::toSummaryResponse);

        return PagedResponse.from(workPage);
    }

    @Transactional(readOnly = true)
    public WorkDetailResponse getWorkDetail(
            UUID workId,
            AuthenticatedUser principal,
            String ageVerifiedHeader
    ) {
        Work work = workRepository.findWithAuthorById(workId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra", workId));

        if (work.getStatus() != WorkStatus.PUBLISHED || work.getFormat() != WorkFormat.AUDIOBOOK) {
            throw new ResourceNotFoundException("Obra", workId);
        }

        if (work.isNsfw()) {
            ageVerificationService.requireAgeVerified(principal, ageVerifiedHeader);
        }

        List<ChapterResponse> chapters = chapterService.listPublishedChapters(workId);
        return toDetailResponse(work, chapters);
    }

    @Transactional
    public WorkSummaryResponse createWork(CreateWorkRequest request) {
        validateAudiobookFormat(request.format());

        Author author = authorService.resolveOrCreateAuthor(
                request.authorId(),
                request.authorName(),
                request.authorBio(),
                request.authorLocation()
        );

        WorkStatus status = request.status() != null ? request.status() : WorkStatus.PUBLISHED;
        FeaturedSlot featuredSlot = status == WorkStatus.SUSPENDED ? null : request.featuredSlot();
        if (featuredSlot != null) {
            clearFeaturedSlot(featuredSlot, null);
            workRepository.flush();
        }

        Work work = new Work();
        work.setTitle(request.title().trim());
        work.setSlug(generateUniqueSlug(request.title()));
        work.setAuthor(author);
        work.setFormat(WorkFormat.AUDIOBOOK);
        work.setGenre(request.genre());
        work.setShortSynopsis(request.shortSynopsis().trim());
        work.setFullSynopsis(request.fullSynopsis().trim());
        work.setNarrator(trimToNull(request.narrator()));
        work.setCoverObjectKey(trimToNull(request.coverObjectKey()));
        work.setHeroObjectKey(trimToNull(request.heroObjectKey()));
        work.setCoverVariant(trimToNull(request.coverVariant()));
        work.setNsfw(request.nsfw());
        work.setFeaturedSlot(featuredSlot);
        work.setStatus(status);
        if (status == WorkStatus.PUBLISHED) {
            work.setPublishedAt(Instant.now());
        }

        Work saved = workRepository.save(work);
        catalogCacheService.evictFeaturedCache();
        return toSummaryResponse(saved);
    }

    @Transactional
    public WorkSummaryResponse updateWork(UUID workId, UpdateWorkRequest request) {
        validateAudiobookFormat(request.format());

        Work work = workRepository.findWithAuthorById(workId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra", workId));

        if (request.authorId() != null || (request.authorName() != null && !request.authorName().isBlank())) {
            Author author = authorService.resolveOrCreateAuthor(
                    request.authorId(),
                    request.authorName(),
                    request.authorBio(),
                    request.authorLocation()
            );
            work.setAuthor(author);
        }

        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new BusinessRuleException("El título de la obra no puede estar vacío.");
            }
            work.setTitle(request.title().trim());
        }
        if (request.genre() != null) {
            work.setGenre(request.genre());
        }
        if (request.shortSynopsis() != null) {
            if (request.shortSynopsis().isBlank()) {
                throw new BusinessRuleException("La sinopsis corta no puede estar vacía.");
            }
            work.setShortSynopsis(request.shortSynopsis().trim());
        }
        if (request.fullSynopsis() != null) {
            if (request.fullSynopsis().isBlank()) {
                throw new BusinessRuleException("La sinopsis completa no puede estar vacía.");
            }
            work.setFullSynopsis(request.fullSynopsis().trim());
        }
        if (request.narrator() != null) {
            work.setNarrator(trimToNull(request.narrator()));
        }
        if (request.coverObjectKey() != null) {
            work.setCoverObjectKey(trimToNull(request.coverObjectKey()));
        }
        if (request.heroObjectKey() != null) {
            work.setHeroObjectKey(trimToNull(request.heroObjectKey()));
        }
        if (request.coverVariant() != null) {
            work.setCoverVariant(trimToNull(request.coverVariant()));
        }
        if (request.nsfw() != null) {
            work.setNsfw(request.nsfw());
        }

        if (request.clearFeaturedSlot()) {
            work.setFeaturedSlot(null);
        } else if (request.featuredSlot() != null) {
            clearFeaturedSlot(request.featuredSlot(), work.getId());
            workRepository.flush();
            work.setFeaturedSlot(request.featuredSlot());
        }

        if (request.status() != null) {
            work.setStatus(request.status());
            if (request.status() == WorkStatus.SUSPENDED) {
                work.setFeaturedSlot(null);
            } else if (request.status() == WorkStatus.PUBLISHED && work.getPublishedAt() == null) {
                work.setPublishedAt(Instant.now());
            }
        }

        Work saved = workRepository.save(work);
        catalogCacheService.evictFeaturedCache();
        return toSummaryResponse(saved);
    }

    @Transactional
    public WorkSummaryResponse applyModeration(UUID workId, Boolean nsfw, WorkStatus status) {
        Work work = workRepository.findWithAuthorById(workId)
                .orElseThrow(() -> new ResourceNotFoundException("Obra", workId));

        if (nsfw != null) {
            work.setNsfw(nsfw);
        }
        if (status != null) {
            work.setStatus(status);
            if (status == WorkStatus.SUSPENDED) {
                work.setFeaturedSlot(null);
            } else if (status == WorkStatus.PUBLISHED && work.getPublishedAt() == null) {
                work.setPublishedAt(Instant.now());
            }
        }

        Work saved = workRepository.save(work);
        catalogCacheService.evictFeaturedCache();
        return toSummaryResponse(saved);
    }

    private Optional<Work> findFeaturedWork(FeaturedSlot slot, boolean canSeeNsfw) {
        if (canSeeNsfw) {
            return workRepository.findFirstByFeaturedSlotAndStatusAndFormat(
                    slot,
                    WorkStatus.PUBLISHED,
                    WorkFormat.AUDIOBOOK
            );
        }
        return workRepository.findFirstByFeaturedSlotAndStatusAndFormatAndNsfwFalse(
                slot,
                WorkStatus.PUBLISHED,
                WorkFormat.AUDIOBOOK
        );
    }

    private void clearFeaturedSlot(FeaturedSlot slot, UUID excludeWorkId) {
        List<Work> existingFeatured = workRepository.findByFeaturedSlot(slot);
        for (Work existing : existingFeatured) {
            if (excludeWorkId == null || !excludeWorkId.equals(existing.getId())) {
                existing.setFeaturedSlot(null);
                workRepository.save(existing);
            }
        }
    }

    private void validateAudiobookFormat(WorkFormat format) {
        if (format != null && format != WorkFormat.AUDIOBOOK) {
            throw new BusinessRuleException(
                    "En V1 solo se admiten obras de formato AUDIOBOOK (recibido: %s).".formatted(format)
            );
        }
    }

    private Sort resolveSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.desc("viewsCount"), Sort.Order.desc("createdAt"));
        }
        return switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "recent" -> Sort.by(Sort.Order.desc("publishedAt"), Sort.Order.desc("createdAt"));
            case "rating" -> Sort.by(Sort.Order.desc("ratingAvg"), Sort.Order.desc("ratingCount"));
            default -> Sort.by(Sort.Order.desc("viewsCount"), Sort.Order.desc("createdAt"));
        };
    }

    private WorkSummaryResponse toSummaryResponse(Work work) {
        String coverUrl = mediaService.generateCoverUrl(work.getCoverObjectKey());
        String heroUrl = mediaService.generateCoverUrl(work.getHeroObjectKey());
        return WorkSummaryResponse.from(work, coverUrl, heroUrl);
    }

    private WorkDetailResponse toDetailResponse(Work work, List<ChapterResponse> chapters) {
        String coverUrl = mediaService.generateCoverUrl(work.getCoverObjectKey());
        String heroUrl = mediaService.generateCoverUrl(work.getHeroObjectKey());
        return WorkDetailResponse.from(work, coverUrl, heroUrl, chapters);
    }

    private String generateUniqueSlug(String input) {
        String base = slugify(input);
        String candidate = base;
        while (workRepository.existsBySlug(candidate)) {
            String suffix = UUID.randomUUID().toString().substring(0, 6);
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        String ascii = COMBINING_MARKS.matcher(normalized).replaceAll("");
        String slug = NON_ALPHANUMERIC.matcher(ascii.toLowerCase(Locale.ROOT))
                .replaceAll("-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "obra";
        }
        if (slug.length() > MAX_SLUG_BASE_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_BASE_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "obra" : slug;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
