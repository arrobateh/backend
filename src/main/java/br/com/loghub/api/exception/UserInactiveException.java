package br.com.loghub.api.exception;

public class UserInactiveException extends RuntimeException {

    public UserInactiveException() {
        super("Sua conta está desativada. Entre em contato com o administrador.");
    }
}