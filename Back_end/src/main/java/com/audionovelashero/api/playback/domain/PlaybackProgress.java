package com.audionovelashero.api.playback.domain;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.chapters.domain.Chapter;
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
        name = "playback_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_playback_user_chapter",
                columnNames = {"user_id", "chapter_id"}
        ),
        indexes = @Index(name = "idx_playback_user_updated", columnList = "user_id, updated_at")
)
public class PlaybackProgress extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_id", nullable = false)
    private Work work;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chapter_id", nullable = false)
    private Chapter chapter;

    @Column(name = "position_sec", nullable = false)
    private int positionSec = 0;

    @Column(name = "duration_sec", nullable = false)
    private int durationSec = 0;

    @Column(name = "completed", nullable = false)
    private boolean completed = false;

    public PlaybackProgress() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Work getWork() {
        return work;
    }

    public void setWork(Work work) {
        this.work = work;
    }

    public Chapter getChapter() {
        return chapter;
    }

    public void setChapter(Chapter chapter) {
        this.chapter = chapter;
    }

    public int getPositionSec() {
        return positionSec;
    }

    public void setPositionSec(int positionSec) {
        this.positionSec = positionSec;
    }

    public int getDurationSec() {
        return durationSec;
    }

    public void setDurationSec(int durationSec) {
        this.durationSec = durationSec;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
