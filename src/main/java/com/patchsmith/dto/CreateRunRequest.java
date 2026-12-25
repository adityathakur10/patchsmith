package com.patchsmith.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateRunRequest(@NotBlank String issueUrl) {
}
