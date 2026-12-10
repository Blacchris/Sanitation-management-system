package com.sanitation.management.common.exception;

/** Wrong current password when changing contact details. Deliberately not a 401, so the app doesn't treat it as an expired session. */
public class IncorrectPasswordException extends RuntimeException {
    public IncorrectPasswordException() {
        super("Your password is incorrect");
    }
}
