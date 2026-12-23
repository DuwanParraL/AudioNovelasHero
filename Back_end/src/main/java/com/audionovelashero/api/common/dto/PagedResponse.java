package com.audionovelashero.api.common.dto;

import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;

public record PagedResponse<T>(
        List<T> items,
        long total,
        int page,
        int pageSize,
        int totalPages
) {

    public PagedResponse {
        Objects.requireNonNull(items, "items must not be null");
        items = List.copyOf(items);
    }

    public static <T> PagedResponse<T> from(Page<T> springPage) {
        Objects.requireNonNull(springPage, "springPage must not be null");
        return new PagedResponse<>(
                springPage.getContent(),
                springPage.getTotalElements(),
                springPage.getNumber() + 1,
                springPage.getSize(),
                springPage.getTotalPages()
        );
    }
}
