package com.audionovelashero.api.catalog.repository;

import com.audionovelashero.api.catalog.domain.Author;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorRepository extends JpaRepository<Author, UUID> {

    boolean existsBySlug(String slug);

    Optional<Author> findByNameIgnoreCase(String name);
}
