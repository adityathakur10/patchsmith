package com.patchsmith.dto;

/** A file in a cloned repository: where it is, and git's hash of what is in it. */
public record SourceFile(String path, String hash) {
}
