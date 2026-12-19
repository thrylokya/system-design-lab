package org.personalprojects.executionengine.service.exceptions;

public class InvalidJobRegistrationException extends RuntimeException {

    public InvalidJobRegistrationException(String message) {
        super(message);
    }

    public InvalidJobRegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
