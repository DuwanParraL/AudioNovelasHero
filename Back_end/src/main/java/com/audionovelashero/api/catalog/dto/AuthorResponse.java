package com.audionovelashero.api.catalog.dto;

import com.audionovelashero.api.catalog.domain.Author;
import java.util.UUID;

public record AuthorResponse(
        UUID id,
        String slug,
        String name,
        String bio,
        String location,
        int followersCount
) {

    public static AuthorResponse from(Author author) {
        return new AuthorResponse(
                author.getId(),
                author.getSlug(),
                author.getName(),
                author.getBio(),
                author.getLocation(),
                author.getFollowersCount()
        );
    }
}
