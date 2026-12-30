package com.patchsmith.exception;

/** The repository has more code than this app handles; trying again cannot help. */
public class RepositoryTooLargeException extends RuntimeException {

    public RepositoryTooLargeException(String message) {
        super(message);
    }
}
