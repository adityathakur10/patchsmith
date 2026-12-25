package com.patchsmith.dto;

import com.patchsmith.entity.RunStatus;

public record RunResponse(Long runId, RunStatus status, String error, Spec spec) {
}
