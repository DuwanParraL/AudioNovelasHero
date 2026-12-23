package com.audionovelashero.api.moderation.dto;

import com.audionovelashero.api.catalog.domain.WorkStatus;

public record ModerateWorkRequest(
        Boolean nsfw,
        WorkStatus status
) {
}
