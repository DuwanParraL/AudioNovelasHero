package com.audionovelashero.api.catalog.repository;

import com.audionovelashero.api.catalog.domain.AuthorFollow;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorFollowRepository extends JpaRepository<AuthorFollow, UUID> {

    boolean existsByUserIdAndAuthorId(UUID userId, UUID authorId);

    Optional<AuthorFollow> findByUserIdAndAuthorId(UUID userId, UUID authorId);

    @EntityGraph(attributePaths = "author")
    Page<AuthorFollow> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
}
