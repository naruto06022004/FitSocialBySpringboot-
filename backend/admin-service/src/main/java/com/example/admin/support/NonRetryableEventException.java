package com.example.admin.support;

/** Poison / malformed event payloads — must not be retried. */
public class NonRetryableEventException extends RuntimeException {
    public NonRetryableEventException(Throwable cause) {
        super(cause);
    }
}
