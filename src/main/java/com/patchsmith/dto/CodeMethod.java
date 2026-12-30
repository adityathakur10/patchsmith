package com.patchsmith.dto;

/** One method or constructor found in a Java file. */
public record CodeMethod(String className, String methodName, int startLine, int endLine, String text) {
}
