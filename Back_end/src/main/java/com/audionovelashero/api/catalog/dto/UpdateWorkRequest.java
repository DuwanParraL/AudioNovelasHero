package com.audionovelashero.api.catalog.dto;

import com.audionovelashero.api.catalog.domain.FeaturedSlot;
import com.audionovelashero.api.catalog.domain.WorkFormat;
import com.audionovelashero.api.catalog.domain.WorkGenre;
import com.audionovelashero.api.catalog.domain.WorkStatus;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record UpdateWorkRequest(
        @Size(max = 255) String title,
        UUID authorId,
        @Size(max = 200) String authorName,
        @Size(max = 2000) String authorBio,
        @Size(max = 160) String authorLocation,
        WorkFormat format,
        WorkGenre genre,
        @Size(max = 500) String shortSynopsis,
        String fullSynopsis,
        @Size(max = 200) String narrator,
        @Size(max = 500) String coverObjectKey,
        @Size(max = 500) String heroObjectKey,
        @Size(max = 64) String coverVariant,
        Boolean nsfw,
        FeaturedSlot featuredSlot,
        WorkStatus status,
        boolean clearFeaturedSlot
) {
}
