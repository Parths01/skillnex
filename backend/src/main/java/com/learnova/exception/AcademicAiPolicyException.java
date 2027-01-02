package com.learnova.exception;

/** A safe, fixed policy rejection. Never includes submitted prompts or private data. */
public final class AcademicAiPolicyException extends RuntimeException {
    public AcademicAiPolicyException() {
        super("Skillnex AI supports study material, explanations, and practice only. Remove personal data and do not request live exam answers.");
    }
}
