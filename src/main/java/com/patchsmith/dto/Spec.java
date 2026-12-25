package com.patchsmith.dto;

import java.util.List;

/** The shape we ask the model to answer in. */
public record Spec(String summary, List<String> acceptanceCriteria, List<String> openQuestions) {
}
