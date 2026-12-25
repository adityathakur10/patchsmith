package com.patchsmith.exception;

public class RunNotFoundException extends RuntimeException {

    public RunNotFoundException(Long id) {
        super("No run with id " + id);
    }
}
