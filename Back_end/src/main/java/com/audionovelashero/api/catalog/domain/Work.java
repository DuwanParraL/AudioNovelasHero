package com.audionovelashero.api.catalog.domain;

import com.audionovelashero.api.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "works",
        uniqueConstraints = @UniqueConstraint(name = "uq_works_slug", columnNames = "slug"),
        indexes = {
                @Index(name = "idx_works_catalog_filter", columnList = "status, format, is_nsfw, genre"),
                @Index(name = "idx_works_popular", columnList = "views_count"),
                @Index(name = "idx_works_recent", columnList = "published_at"),
                @Index(name = "idx_works_rating", columnList = "rating_avg, rating_count"),
                @Index(name = "idx_works_featured_slot", columnList = "featured_slot")
        }
)
public class Work extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "slug", length = 200, nullable = false)
    private String slug;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", length = 32, nullable = false)
    private WorkFormat format = WorkFormat.AUDIOBOOK;

    @Enumerated(EnumType.STRING)
    @Column(name = "genre", length = 32, nullable = false)
    private WorkGenre genre;

    @Column(name = "short_synopsis", length = 500)
    private String shortSynopsis;

    @Column(name = "full_synopsis", columnDefinition = "TEXT")
    private String fullSynopsis;

    @Column(name = "narrator", length = 200)
    private String narrator;

    @Column(name = "cover_object_key", length = 500)
    private String coverObjectKey;

    @Column(name = "hero_object_key", length = 500)
    private String heroObjectKey;

    @Column(name = "cover_variant", length = 64)
    private String coverVariant;

    @Column(name = "is_nsfw", nullable = false)
    private boolean nsfw = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "featured_slot", length = 16, nullable = true)
    private FeaturedSlot featuredSlot;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 24, nullable = false)
    private WorkStatus status = WorkStatus.DRAFT;

    @Column(name = "rating_avg", precision = 3, scale = 2, nullable = false)
    private BigDecimal ratingAvg = new BigDecimal("0.00");

    @Column(name = "rating_count", nullable = false)
    private int ratingCount = 0;

    @Column(name = "views_count", nullable = false)
    private long viewsCount = 0L;

    @Column(name = "published_at", nullable = true)
    private Instant publishedAt;

    public Work() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Author getAuthor() {
        return author;
    }

    public void setAuthor(Author author) {
        this.author = author;
    }

    public WorkFormat getFormat() {
        return format;
    }

    public void setFormat(WorkFormat format) {
        this.format = format;
    }

    public WorkGenre getGenre() {
        return genre;
    }

    public void setGenre(WorkGenre genre) {
        this.genre = genre;
    }

    public String getShortSynopsis() {
        return shortSynopsis;
    }

    public void setShortSynopsis(String shortSynopsis) {
        this.shortSynopsis = shortSynopsis;
    }

    public String getFullSynopsis() {
        return fullSynopsis;
    }

    public void setFullSynopsis(String fullSynopsis) {
        this.fullSynopsis = fullSynopsis;
    }

    public String getNarrator() {
        return narrator;
    }

    public void setNarrator(String narrator) {
        this.narrator = narrator;
    }

    public String getCoverObjectKey() {
        return coverObjectKey;
    }

    public void setCoverObjectKey(String coverObjectKey) {
        this.coverObjectKey = coverObjectKey;
    }

    public String getHeroObjectKey() {
        return heroObjectKey;
    }

    public void setHeroObjectKey(String heroObjectKey) {
        this.heroObjectKey = heroObjectKey;
    }

    public String getCoverVariant() {
        return coverVariant;
    }

    public void setCoverVariant(String coverVariant) {
        this.coverVariant = coverVariant;
    }

    public boolean isNsfw() {
        return nsfw;
    }

    public void setNsfw(boolean nsfw) {
        this.nsfw = nsfw;
    }

    public FeaturedSlot getFeaturedSlot() {
        return featuredSlot;
    }

    public void setFeaturedSlot(FeaturedSlot featuredSlot) {
        this.featuredSlot = featuredSlot;
    }

    public WorkStatus getStatus() {
        return status;
    }

    public void setStatus(WorkStatus status) {
        this.status = status;
    }

    public BigDecimal getRatingAvg() {
        return ratingAvg;
    }

    public void setRatingAvg(BigDecimal ratingAvg) {
        this.ratingAvg = ratingAvg;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public void setRatingCount(int ratingCount) {
        this.ratingCount = ratingCount;
    }

    public long getViewsCount() {
        return viewsCount;
    }

    public void setViewsCount(long viewsCount) {
        this.viewsCount = viewsCount;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
