package com.audionovelashero.api.catalog.dto;

import java.util.UUID;

public record AuthorFollowResponse(
        UUID authorId,
        boolean following,
        int followersCount
) {
}
