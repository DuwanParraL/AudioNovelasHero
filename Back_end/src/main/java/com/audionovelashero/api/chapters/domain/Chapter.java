package com.audionovelashero.api.chapters.domain;

import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(
        name = "chapters",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_chapters_work_order",
                columnNames = {"work_id", "chapter_order"}
        ),
        indexes = @Index(
                name = "idx_chapters_work_published_order",
                columnList = "work_id, is_published, chapter_order"
        )
)
public class Chapter extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_id", nullable = false)
    private Work work;

    @Column(name = "chapter_order", nullable = false)
    private int chapterOrder;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "summary", length = 1000)
    private String summary;

    @Column(name = "duration_sec", nullable = false)
    private int durationSec = 0;

    @Column(name = "audio_object_key", length = 500)
    private String audioObjectKey;

    @Column(name = "audio_mime_type", length = 100)
    private String audioMimeType;

    @Column(name = "audio_size_bytes")
    private Long audioSizeBytes;

    @Column(name = "is_published", nullable = false)
    private boolean published = false;

    public Chapter() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Work getWork() {
        return work;
    }

    public void setWork(Work work) {
        this.work = work;
    }

    public int getChapterOrder() {
        return chapterOrder;
    }

    public void setChapterOrder(int chapterOrder) {
        this.chapterOrder = chapterOrder;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public String getAudioObjectKey() {
        return audioObjectKey;
    }

    public void setAudioObjectKey(String audioObjectKey) {
        this.audioObjectKey = audioObjectKey;
    }

    public String getAudioMimeType() {
        return audioMimeType;
    }

    public void setAudioMimeType(String audioMimeType) {
        this.audioMimeType = audioMimeType;
    }

    public Long getAudioSizeBytes() {
        return audioSizeBytes;
    }

    public void setAudioSizeBytes(Long audioSizeBytes) {
        this.audioSizeBytes = audioSizeBytes;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }
}
