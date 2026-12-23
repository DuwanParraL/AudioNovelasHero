package com.audionovelashero.api.catalog.dto;

import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateWorkRequest(
        @NotBlank @Size(max = 255) String title,
        UUID authorId,
        @Size(max = 200) String authorName,
        @Size(max = 2000) String authorBio,
        @Size(max = 160) String authorLocation,
        WorkFormat format,
        @NotNull WorkGenre genre,
        @NotBlank @Size(max = 500) String shortSynopsis,
        @NotBlank String fullSynopsis,
        @Size(max = 200) String narrator,
        @Size(max = 500) String coverObjectKey,
        @Size(max = 500) String heroObjectKey,
        @Size(max = 64) String coverVariant,
        boolean nsfw,
        FeaturedSlot featuredSlot,
        WorkStatus status
) {
}
