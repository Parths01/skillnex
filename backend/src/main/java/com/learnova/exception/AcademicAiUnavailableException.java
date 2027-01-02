package com.learnova.exception;

/** No fabricated education content is returned when the provider cannot produce an answer. */
public final class AcademicAiUnavailableException extends RuntimeException {
    public AcademicAiUnavailableException() {
        super("Study AI is temporarily unavailable. Please try again later.");
    }
}
