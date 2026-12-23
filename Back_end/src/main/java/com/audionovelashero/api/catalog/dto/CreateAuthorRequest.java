package com.audionovelashero.api.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAuthorRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String bio,
        @Size(max = 160) String location
) {
}
