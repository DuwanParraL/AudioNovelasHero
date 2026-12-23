package com.audionovelashero.api.playback.repository;

import com.audionovelashero.api.playback.domain.PlaybackProgress;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaybackProgressRepository extends JpaRepository<PlaybackProgress, UUID> {

    Optional<PlaybackProgress> findByUserIdAndChapterId(UUID userId, UUID chapterId);

    @EntityGraph(attributePaths = {"work", "chapter"})
    Page<PlaybackProgress> findByUserIdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);
}
