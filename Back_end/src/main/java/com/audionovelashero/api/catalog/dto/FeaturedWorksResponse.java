package com.audionovelashero.api.catalog.dto;

public record FeaturedWorksResponse(
        WorkSummaryResponse week,
        WorkSummaryResponse day
) {
}
