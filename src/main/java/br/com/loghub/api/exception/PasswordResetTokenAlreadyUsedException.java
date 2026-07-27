package br.com.loghub.api.exception;

public class PasswordResetTokenAlreadyUsedException extends RuntimeException {
    public PasswordResetTokenAlreadyUsedException(String message) {
        super(message);
    }
}
