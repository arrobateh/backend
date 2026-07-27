package br.com.loghub.api.exception;

public class PasswordResetRequiredException extends RuntimeException {
    
    public PasswordResetRequiredException() {
        super("Redefinição de senha obrigatória.");
    }
    
}
