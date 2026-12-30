package com.patchsmith.dto;

/** What mapping one repository did. Files seen in an earlier run are not parsed again. */
public record MapSummary(int javaFiles, int parsedFiles, int unreadableFiles, int newMethods) {
}
