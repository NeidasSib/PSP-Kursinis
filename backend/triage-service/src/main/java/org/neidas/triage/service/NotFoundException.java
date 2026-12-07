package org.neidas.triage.service;

/** The requested record does not exist, or it belongs to another tenant: both cases look the same to the caller. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
