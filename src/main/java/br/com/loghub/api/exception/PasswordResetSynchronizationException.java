package br.com.loghub.api.exception;

public class PasswordResetSynchronizationException extends RuntimeException {
    public PasswordResetSynchronizationException(String message) {
        super(message);
    }
}
