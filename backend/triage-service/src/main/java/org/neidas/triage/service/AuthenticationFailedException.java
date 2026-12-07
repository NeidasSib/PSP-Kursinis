package org.neidas.triage.service;

/** Wrong email or password, or the logged-in user no longer exists. */
public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException(String message) {
        super(message);
    }
}
