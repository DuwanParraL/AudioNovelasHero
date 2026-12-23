package com.audionovelashero.api.moderation.repository;

import com.audionovelashero.api.moderation.domain.ModerationReport;
import com.audionovelashero.api.moderation.domain.ReportStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModerationReportRepository extends JpaRepository<ModerationReport, UUID> {

    @EntityGraph(attributePaths = {"reporter", "work", "chapter", "resolvedBy"})
    Page<ModerationReport> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"reporter", "work", "chapter", "resolvedBy"})
    Page<ModerationReport> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"reporter", "work", "chapter", "resolvedBy"})
    Optional<ModerationReport> findDetailedById(UUID id);
}
