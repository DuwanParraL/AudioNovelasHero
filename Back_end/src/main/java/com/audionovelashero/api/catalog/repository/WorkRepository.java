package com.audionovelashero.api.catalog.repository;

import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.Work;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WorkRepository extends JpaRepository<Work, UUID>, JpaSpecificationExecutor<Work> {

    @Override
    @EntityGraph(attributePaths = "author")
    Page<Work> findAll(Specification<Work> spec, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Optional<Work> findWithAuthorById(UUID id);

    boolean existsBySlug(String slug);

    List<Work> findByFeaturedSlot(FeaturedSlot slot);

    @EntityGraph(attributePaths = "author")
    Optional<Work> findFirstByFeaturedSlotAndStatusAndFormat(
            FeaturedSlot slot,
            WorkStatus status,
            WorkFormat format
    );

    @EntityGraph(attributePaths = "author")
    Optional<Work> findFirstByFeaturedSlotAndStatusAndFormatAndNsfwFalse(
            FeaturedSlot slot,
            WorkStatus status,
            WorkFormat format
    );
}
