package com.audionovelashero.api.chapters.repository;

import com.audionovelashero.api.chapters.domain.Chapter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChapterRepository extends JpaRepository<Chapter, UUID> {

    List<Chapter> findByWorkIdAndPublishedTrueOrderByChapterOrderAsc(UUID workId);

    Optional<Chapter> findByIdAndWorkId(UUID id, UUID workId);

    @EntityGraph(attributePaths = "work")
    Optional<Chapter> findWithWorkById(UUID id);

    boolean existsByWorkIdAndChapterOrder(UUID workId, int chapterOrder);

    boolean existsByWorkIdAndChapterOrderAndIdNot(UUID workId, int chapterOrder, UUID id);
}
