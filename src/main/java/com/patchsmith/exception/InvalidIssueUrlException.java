package com.patchsmith.exception;

public class InvalidIssueUrlException extends RuntimeException {

    public InvalidIssueUrlException() {
        super("Expected a link like https://github.com/owner/repo/issues/1");
    }
}
